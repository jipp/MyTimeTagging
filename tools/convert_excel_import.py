#!/usr/bin/env python3
"""
Convert an Excel timesheet export into MyTimeTagging import format (JSON or CSV).

Reads columns: Workdate, Clock in, Clock out, Att/Abs Type & Text
Maps entries to MyTimeTagging actions: clock-in, clock-out, ONCL, ILL, VAC

Usage:
    python convert_excel_import.py <input.xlsx> [--format json|csv] [--output <output_file>]

If no output file is specified, writes to the same directory as the input file.
"""

import argparse
import sys
from datetime import datetime, timedelta
from pathlib import Path

try:
    import openpyxl
except ImportError:
    print("Error: openpyxl is required. Install with: pip install openpyxl")
    sys.exit(1)


# Mapping from Excel Att/Abs types to MyTimeTagging actions
TYPE_MAPPING = {
    # Working time types -> generate clock-in/clock-out pairs
    "Working Time-1000": "work",
    "Management-ZMGT": "work",
    "Called on site-ONSI": "work",
    # Special types -> single-entry actions
    "On Call (Standby)-ONCL": "ONCL",
    "Ill/DrVisit noCert-XILX": "ILL",
    "Ill/DrVisit wCert-XILC": "ILL",
    "Urlaub-XURL": "VAC",
    "Langzeitkonto-XLZK": "VAC",
    "Travel (50%)-TRAV": "TRAV",
}

# Types that are conditionally mapped based on hours
# 7.6h (full day) = FLX, otherwise = work
CONDITIONAL_FLX_TYPES = {"Take out of flex-XFLX"}

# Threshold for half-day detection (hours < this value = 0.5 day)
# Full day is usually 7.6h or 8.0h.
HALF_DAY_THRESHOLD = 5.0


def parse_excel(filepath: str):
    """Parse the Excel file and return a list of (timestamp_ms, action) tuples and half-day dates."""
    wb = openpyxl.load_workbook(filepath, data_only=True)
    ws = wb.active

    # Find column indices from header
    header = [cell.value for cell in ws[1]]
    try:
        col_workdate = header.index("Workdate")
        col_clock_in = header.index("Clock in")
        col_clock_out = header.index("Clock out")
        col_att_type = header.index("Att/Abs Type & Text")
        col_hours = header.index("Hours") if "Hours" in header else None
    except ValueError as e:
        print(f"Error: Required column not found: {e}")
        sys.exit(1)

    entries = []  # list of (datetime, action_string)
    seen_special = {}  # track once-per-day special entries: (date, action) -> True
    half_day_dates = set()  # set of "MM-DD" strings

    for row in ws.iter_rows(min_row=2, values_only=True):
        workdate = row[col_workdate]
        clock_in = row[col_clock_in]
        clock_out = row[col_clock_out]
        att_type = row[col_att_type]

        if not workdate or not att_type:
            continue

        # Normalize workdate to a date object
        if isinstance(workdate, datetime):
            date = workdate.date()
        else:
            continue

        hours = row[col_hours] if col_hours is not None else None
        mapped = TYPE_MAPPING.get(str(att_type).strip())

        if not mapped:
            # Check conditional types
            att_str = str(att_type).strip()
            if att_str in CONDITIONAL_FLX_TYPES:
                if hours and float(hours) > 0:
                    mapped = "FLX"
                else:
                    continue  # zero hours, ignore
            else:
                print(f"  Warning: Unknown type '{att_type}' on {date}, skipping.")
                continue

        # Detect half-day for special actions
        if mapped in ("VAC", "FLX") and hours is not None:
            if float(hours) < HALF_DAY_THRESHOLD:
                half_day_dates.add(date.strftime("%m-%d"))

        if mapped == "work" or mapped == "TRAV":
            # Generate clock-in and clock-out from clock in/out times
            if clock_in is not None and clock_out is not None:
                # Parse clock_in time
                in_dt = _combine_date_time(date, clock_in)
                out_dt = _combine_date_time(date, clock_out)

                if in_dt and out_dt:
                    if mapped == "TRAV":
                        entries.append((in_dt, "TRAV-in"))
                        entries.append((out_dt, "TRAV-out"))
                    else:
                        entries.append((in_dt, "Clock-in"))
                        entries.append((out_dt, "Clock-out"))
        else:
            # Special types: ONCL, ILL, VAC, FLX - one entry per day
            day_key = (date, mapped)
            if day_key not in seen_special:
                seen_special[day_key] = True
                # Special actions are now normalized to midnight (00:00)
                special_dt = datetime(date.year, date.month, date.day, 0, 0)
                entries.append((special_dt, mapped))

    return entries, half_day_dates


def _combine_date_time(date, time_val):
    """Combine a date and a time value into a datetime."""
    if time_val is None:
        return None

    from datetime import time as dt_time, timedelta as td

    if isinstance(time_val, dt_time):
        if time_val == dt_time(0, 0):
            return None  # 00:00 means no clock time recorded
        return datetime(date.year, date.month, date.day,
                        time_val.hour, time_val.minute)
    elif isinstance(time_val, timedelta):
        # timedelta like "1 day, 0:00:00" means midnight next day
        # or could be a time represented as timedelta from midnight
        total_seconds = int(time_val.total_seconds())
        hours = total_seconds // 3600
        minutes = (total_seconds % 3600) // 60
        if hours >= 24:
            # Midnight next day or beyond - skip
            return None
        return datetime(date.year, date.month, date.day, hours, minutes)
    elif isinstance(time_val, datetime):
        return datetime(date.year, date.month, date.day,
                        time_val.hour, time_val.minute)
    else:
        return None


def format_timestamp(dt: datetime) -> str:
    """Format datetime as dd.MM.yyyy, HH:mm"""
    return dt.strftime("%d.%m.%Y, %H:%M")


def build_json_output(entries: list) -> str:
    """Build JSON import format for MyTimeTagging."""
    sorted_entries = sorted(entries, key=lambda x: x[0])
    items = []
    for dt, action in sorted_entries:
        ts = format_timestamp(dt)
        items.append(f'    {{"timestamp":"{ts}","action":"{action}"}}')
    return "[\n" + ",\n".join(items) + "\n]"


def build_csv_output(entries: list) -> str:
    """Build CSV import format for MyTimeTagging (semicolon-delimited)."""
    sorted_entries = sorted(entries, key=lambda x: x[0])
    lines = ["timestamp;action"]
    for dt, action in sorted_entries:
        ts = format_timestamp(dt)
        lines.append(f"{ts};{action}")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(
        description="Convert Excel timesheet to MyTimeTagging import format."
    )
    parser.add_argument("input", help="Path to the Excel (.xlsx) file")
    parser.add_argument("--format", choices=["json", "csv"], default="json",
                        help="Output format (default: json)")
    parser.add_argument("--output", "-o", help="Output file path (optional)")
    args = parser.parse_args()

    input_path = Path(args.input)
    if not input_path.exists():
        print(f"Error: File not found: {input_path}")
        sys.exit(1)

    print(f"Reading: {input_path}")
    entries, half_day_dates = parse_excel(str(input_path))
    print(f"Found {len(entries)} entries")

    # Deduplicate
    unique_entries = list(set(entries))
    unique_entries.sort(key=lambda x: x[0])
    print(f"After deduplication: {len(unique_entries)} entries")

    # Merge consecutive sessions within the same activity type.
    # At the same timestamp, "out" actions sort before "in" actions so that
    # same-type out/in pairs become adjacent and can be removed.
    # Activity groups: Clock (Clock-in/Clock-out), TRAV (TRAV-in/TRAV-out)
    def _sort_key(entry):
        dt, action = entry
        # Group: 0 = Clock, 1 = TRAV, 2 = other
        if action in ("Clock-in", "Clock-out"):
            group = 0
        elif action in ("TRAV-in", "TRAV-out"):
            group = 1
        else:
            group = 2
        # Within same timestamp and group, "out" before "in" so they pair up
        order = 0 if action.endswith("-out") or action == "Clock-out" else 1
        return (dt, group, order)

    unique_entries.sort(key=_sort_key)

    # Remove same-type out/in pairs at the same timestamp
    merged_entries = []
    skip_next = False
    for i in range(len(unique_entries)):
        if skip_next:
            skip_next = False
            continue
        if i < len(unique_entries) - 1 and unique_entries[i][0] == unique_entries[i + 1][0]:
            a = unique_entries[i][1]
            b = unique_entries[i + 1][1]
            # Clock-out then Clock-in at same time = merge work sessions
            if (a == "Clock-out" and b == "Clock-in") or (a == "Clock-in" and b == "Clock-out"):
                skip_next = True
                continue
            # TRAV-out then TRAV-in at same time = merge travel sessions
            if (a == "TRAV-out" and b == "TRAV-in") or (a == "TRAV-in" and b == "TRAV-out"):
                skip_next = True
                continue
        merged_entries.append(unique_entries[i])

    merged_count = len(unique_entries) - len(merged_entries)
    if merged_count > 0:
        print(f"Merged {merged_count // 2} consecutive sessions ({merged_count} entries removed)")
    unique_entries = sorted(merged_entries, key=lambda x: (x[0], 0 if "out" in x[1].lower() else 1))

    # Count by type
    actions = {}
    for _, action in unique_entries:
        actions[action] = actions.get(action, 0) + 1
    for action, count in sorted(actions.items()):
        print(f"  {action}: {count}")

    # Build output
    if args.format == "csv":
        output = build_csv_output(unique_entries)
        ext = "csv"
    else:
        output = build_json_output(unique_entries)
        ext = "json"

    # Determine output path
    if args.output:
        output_path = Path(args.output)
    else:
        # Derive from input: same directory, same stem + _import.json/.csv
        output_path = input_path.parent / f"{input_path.stem}_import.{ext}"

    output_path.write_text(output, encoding="utf-8")
    print(f"Written: {output_path}")

    if half_day_dates:
        sorted_half_days = sorted(list(half_day_dates))
        dates_str = ", ".join(sorted_half_days)
        print("\n" + "="*40)
        print("HALF-DAY DETECTION SUMMARY")
        print("="*40)
        print(f"Detected {len(half_day_dates)} half-day dates (Hours < {HALF_DAY_THRESHOLD}):")
        print(f"  {dates_str}")
        print("\nAction Required:")
        print("Copy the list above and paste it into the app's Settings under")
        print("'Half-day vacation dates' to ensure correct statistics.")
        print("="*40)


if __name__ == "__main__":
    main()
