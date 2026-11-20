# Manual Entry / Edit / Import – Fault Protection Analysis

Analysis date: 2026-11-20. Based on code reading plus the JVM test suite (`./gradlew :shared:jvmTest`); not verified on Android or iOS.

## Background

- Manual add (Edit Data → Add) calls `viewModel.insertEntry(action, ts, force = true)` → `DatabaseHelper.performSmartInsert`.
- `force = true` only skips the duplicate-sequence checks. All other logic still ran against the **newest** clock/travel entry (`selectLastClockAction` / `selectLastTravelAction`, ordered by timestamp), not against the neighbours of the entered time.
- Live stamps (buttons, CLI, Android shortcuts, iOS Shortcuts) use `force = false` and always land "now", after everything else.
- Sessions are built by a single linear pass in `TimeTaggingViewModel.mapEntriesToSessions`; a clock-out only pairs with a clock-in on the same day (`isSameDayForSession`).

## Open items

| # | Problem | Where | Trigger / effect | Severity | Applies to | Proposed fix |
|---|---------|-------|------------------|----------|------------|--------------|
| 1 | Midnight splitting on manual add | `performSmartInsert` | Newest entry is a clock-in, manual out on a later day → midnight in/out pairs are created. Consistent with the per-day session model (by design). With a stale clock-in this creates many full-day sessions. | Low (by design) | Manual + live | Optional: confirm "N splits will be created" |
| 2 | Back-filled pair without neighbour check | Manual add | In/out inside or across an existing session → nested/overlapping sessions, orphan in/out in `mapEntriesToSessions`, wrong durations, button state can flip. | **High** | Manual | Neighbour-based validator (see below) |
| 3 | `updateEntry` has no validation | `TimeTaggingViewModel.updateEntry` → `DatabaseHelper.updateEntry` | Only normalizes action/timestamp. Clock-out before its clock-in, changing action type, moving into another session; weekend / one-per-day / exclusivity rules bypassed. | **High** | Edit | Same validator, with `excludeId` |
| 6 | `force = true` allows illegal sequences | `performSmartInsert` | In after in, or out without in → orphan single-entry sessions. | Medium | Manual | Allow only if neighbour check shows the sequence stays valid |
| 7 | No guard against future timestamps | `selectLastClockAction` orders by timestamp | Future-dated clock-in becomes "last": live clock-out is clamped up to it, live clock-in is blocked. | Medium | Manual | Reject or warn on future timestamps |
| 8 | Same-second timestamp ties | `ORDER BY timestamp, id` | Only when a manual entry matches an existing entry's second; picker is minute-resolution so very unlikely. | Low | Manual | Drop, or reject exact duplicates |
| 9 | Add dialog default action is wrong | `EditDataScreen`: `allEntries.firstOrNull()` | `entries` is sorted **ascending**, so this is the *oldest* entry of the selected year, not the latest. Default action is effectively arbitrary. | Low | Manual | Use `lastOrNull()` or default to the opposite of the last clock action |
| 10 | Travel overlapping clock session may be double counted | `totalMillis` sums all sessions incl. travel | Follows README ("travel included in total duration"). Only an issue if overlap is considered simultaneous. | Low (product decision) | Manual + live | Decide intended semantics |
| 11 | Lunch deduction also applies to travel sessions | `effectiveDurationMillis`, `totalTravelMillis` | Travel over 12:00–12:45 loses 45 min in the travel total and the grand total. | Info | All | Decide whether intended |
| 12 | Import bypasses smart-insert guards | `importData` → `dedupeAndBulkInsert` → `bulkInsert` | Only weekend block for ILL/VAC/FLX and exact-duplicate dedupe. No once-per-day ONCL, no ILL/VAC/FLX exclusivity, no clock-sequence validation. | Medium | Import | Reuse validator / day rules during import |
| 13 | Delete leaves orphans | `deleteEntry`, `deleteEntriesInRange` | Deleting one half of an in/out pair, or a date-range delete cutting through a session, leaves an orphan entry. Arguably the user's call. | Low–Medium | Delete | Warn, or offer to delete the paired entry |
| 14 | `insertEntryBlocking` is unguarded | `DatabaseHelper.insertEntryBlocking` | Only normalizes action and truncates seconds, then inserts. Callers not checked; if any is user-facing it has the same exposure as #12. | Unverified | Blocking callers | Check callers; route through the validator or `performSmartInsert` |
| 15 | Last entries read outside the transaction | `performSmartInsert` | `lastClock` / `lastTravel` are read before `queries.transaction`. Two simultaneous inserts (e.g. CLI + UI) could both pass the duplicate check. Theoretical, not tested. | Low | Live | Read inside the transaction |

## Reviewed and not an issue

| Item | Reason |
|------|--------|
| Silent drop of ONCL / ILL / VAC / FLX (duplicates, weekends, exclusivity) | Intended behaviour. Optional UX: show a hint in the Add dialog when a manual special entry is rejected (the dialog currently closes as if saved). |
| Special actions snap to 00:00 | The dialog hides the time picker for special actions, so only the date is chosen. |

## Proposed design for #2, #3, #6 (not implemented)

One neighbour-based validator shared by manual add and edit (and possibly import):

- `validateClockSequence(action, timestamp, excludeId?)` in the database layer, run inside the same transaction as the insert/update. Returns `Ok` or `Rejected(reason)` (`OVERLAP`, `OUT_BEFORE_IN`, `DUPLICATE_SEQUENCE`, `FUTURE`).
- Clock and travel streams validated independently.
- Load the previous entry (newest at or before T) and next entry (oldest after T) in the stream, excluding `excludeId` for edits.
  - Clock-in valid if previous is out/none and next is out/none.
  - Clock-out valid if previous is in and next is in/none.
  - Equal timestamps: decide by id order or reject exact duplicates.
- Special actions keep their day-based rules; those rules must also run on edit.
- `force` then only skips the live guards (duplicate-press protection, clamp), not the sequence rules.
- Midnight splitting stays unchanged.
- UX: return a result through `insertEntry` / `updateEntry`; keep the dialog open and show the reason (new EN/DE strings). Optional "save anyway" for warnings, hard stop for impossible cases.
- Edge cases to decide: pre-existing broken data (validate only adjacent entries), moving an in/out pair needs two edits (maybe edit a session as a unit), deletion can leave orphans (left alone).
- Tests: parametrized overlap / nesting / orphan cases for clock and travel, edit cases, regression tests for the live clamp and for manual back-fill keeping the entered timestamp (already in `ManualEntryLogicTest`).

## Suggested order

1. #2 / #3 / #6 via the validator.
2. #12 reusing the validator and the day rules.
3. #7 future timestamp guard.
4. #9 one-line default fix.
5. #14 (check callers), then #13 and #15.
