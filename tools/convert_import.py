#!/usr/bin/env python3
"""
Convert and merge legacy time tagging files (YYYYMM.txt) into a single MyTimeTagging import file.

Source format (per line or JSON array):
    {"action":"Clock-in","timestamp":"Mo. 14. 09:00"}
    {"action":"Clock-out","timestamp":"Mo. 14. 17:30"}
    {"action":"Oncl","timestamp":"Di. 15. 08:00"}

Target format (single merged JSON array compatible with MyTimeTagging import):
    [
        {"action":"clock-in","timestamp":"14.07.2026, 09:00"},
        {"action":"clock-out","timestamp":"14.07.2026, 17:30"},
        {"action":"ONCL","timestamp":"15.07.2026, 08:00"}
    ]

Usage:
    python convert_import.py <input_folder> [output_file]

If output_file is not specified, writes to <input_folder>/mytimetagging_import.json
"""

import json
import os
import re
import sys
from pathlib import Path

# Map display action names to DB-compatible identifiers
ACTION_MAP = {
    "clock-in": "clock-in",
    "clockin": "clock-in",
    "clock in": "clock-in",
    "check-in": "clock-in",
    "checkin": "clock-in",
    "check in": "clock-in",
    "clock-out": "clock-out",
    "clockout": "clock-out",
    "clock out": "clock-out",
    "check-out": "clock-out",
    "checkout": "clock-out",
    "check out": "clock-out",
    "oncl": "ONCL",
    "on-call": "ONCL",
    "bereitschaft": "ONCL",
    "ill": "ILL",
    "krank": "ILL",
    "sick": "ILL",
    "vacation": "VAC",
    "vac": "VAC",
    "urlaub": "VAC",
    "flex": "FLX",
    "flx": "FLX",
    "zeitausgleich": "FLX",
    "trav": "TRAV-in",
    "trav-in": "TRAV-in",
    "travel": "TRAV-in",
    "trav-out": "TRAV-out",
}


def normalize_action(action: str) -> str:
    """Map an action name to the DB-compatible identifier."""
    key = action.strip().lower()
    if key in ACTION_MAP:
        return ACTION_MAP[key]
    # If not found, return as-is (import will reject invalid ones)
    print(f"  WARNING: Unknown action '{action}', keeping as-is")
    return action


def parse_timestamp(ts_str: str, year: int, month: int) -> str:
    """
    Parse a timestamp like "Mo. 14. 09:00" or "14. 09:00" and return "dd.MM.yyyy, HH:mm".
    
    Supports formats:
        - "Mo. 14. 09:00" (weekday abbreviation + day + time)
        - "14. 09:00" (day + time)
        - "14.07.2026, 09:00" (already in target format, pass through)
        - "2026-07-14 09:00" (ISO format)
    """
    ts_str = ts_str.strip()

    # Already in target format: dd.MM.yyyy, HH:mm
    if re.match(r"\d{2}\.\d{2}\.\d{4},\s*\d{2}:\d{2}", ts_str):
        return ts_str

    # ISO format: yyyy-MM-dd HH:mm
    iso_match = re.match(r"(\d{4})-(\d{2})-(\d{2})\s+(\d{2}:\d{2})", ts_str)
    if iso_match:
        y, m, d, time = iso_match.groups()
        return f"{d}.{m}.{y}, {time}"

    # Format: "Mo. 14. 09:00" or "14. 09:00"
    # Remove optional weekday abbreviation (2-3 chars followed by a dot and space)
    cleaned = re.sub(r"^[A-Za-zÄÖÜäöü]{2,3}\.\s*", "", ts_str)

    # Now expect: "14. 09:00" or "14 09:00"
    match = re.match(r"(\d{1,2})\.?\s+(\d{2}:\d{2})", cleaned)
    if match:
        day = int(match.group(1))
        time = match.group(2)
        return f"{day:02d}.{month:02d}.{year}, {time}"

    # Fallback: try "dd.MM. HH:mm" (day.month without year)
    match2 = re.match(r"(\d{1,2})\.(\d{1,2})\.?\s+(\d{2}:\d{2})", cleaned)
    if match2:
        day = int(match2.group(1))
        mon = int(match2.group(2))
        time = match2.group(3)
        return f"{day:02d}.{mon:02d}.{year}, {time}"

    print(f"  WARNING: Could not parse timestamp '{ts_str}', keeping as-is")
    return ts_str


def parse_file(input_path: Path) -> list[dict]:
    """Parse a single YYYYMM.txt file. Returns list of converted entries."""
    filename = input_path.stem  # e.g. "202607"

    # Extract year and month from filename
    match = re.match(r"(\d{4})(\d{2})", filename)
    if not match:
        print(f"  Skipping {input_path.name}: filename doesn't match YYYYMM pattern")
        return []

    year = int(match.group(1))
    month = int(match.group(2))

    print(f"  Processing {input_path.name} (year={year}, month={month:02d})")

    content = input_path.read_text(encoding="utf-8").strip()

    # Parse entries - support both JSON array and line-by-line format
    entries = []

    # Try as JSON array first
    try:
        data = json.loads(content)
        if isinstance(data, list):
            entries = data
    except json.JSONDecodeError:
        pass

    # If not a valid JSON array, try line-by-line JSON objects
    if not entries:
        entry_pattern = re.compile(
            r'\{"action"\s*:\s*"([^"]+)"\s*,\s*"timestamp"\s*:\s*"([^"]+)"\}',
            re.IGNORECASE,
        )
        for line in content.splitlines():
            line = line.strip().rstrip(",")
            if not line or line in ("[]", "[", "]"):
                continue
            m = entry_pattern.search(line)
            if m:
                entries.append({"action": m.group(1), "timestamp": m.group(2)})

    if not entries:
        print(f"  No entries found in {input_path.name}")
        return []

    # Convert entries to target format
    converted = []
    for entry in entries:
        action = normalize_action(entry.get("action", ""))
        timestamp = parse_timestamp(entry.get("timestamp", ""), year, month)
        converted.append({"action": action, "timestamp": timestamp})

    print(f"    {len(converted)} entries")
    return converted


def main():
    if len(sys.argv) < 2:
        print("Usage: python convert_import.py <input_folder> [output_file]")
        print()
        print("Merges all YYYYMM.txt files into a single MyTimeTagging-compatible JSON file.")
        sys.exit(1)

    input_folder = Path(sys.argv[1])
    if not input_folder.is_dir():
        print(f"Error: '{input_folder}' is not a directory")
        sys.exit(1)

    if len(sys.argv) >= 3:
        output_file = Path(sys.argv[2])
    else:
        output_file = input_folder / "mytimetagging_import.json"

    # Find all YYYYMM.txt files
    txt_files = sorted(input_folder.glob("[0-9][0-9][0-9][0-9][0-9][0-9].txt"))

    if not txt_files:
        print(f"No YYYYMM.txt files found in {input_folder}")
        sys.exit(1)

    print(f"Found {len(txt_files)} file(s) to convert")
    print(f"Output: {output_file}")
    print()

    all_entries = []
    for input_path in txt_files:
        all_entries.extend(parse_file(input_path))

    # Write merged output as JSON array (matching MyTimeTagging export format)
    output_content = "[\n    " + ",\n    ".join(
        json.dumps(e, ensure_ascii=False) for e in all_entries
    ) + "\n]"

    output_file.parent.mkdir(parents=True, exist_ok=True)
    output_file.write_text(output_content, encoding="utf-8")

    print(f"\nDone! Merged {len(all_entries)} entries from {len(txt_files)} files into {output_file.name}")
    print(f"Import via the app's Edit Data screen (Import button).")


if __name__ == "__main__":
    main()
