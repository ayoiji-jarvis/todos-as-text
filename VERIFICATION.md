# Verification

## Version 1.8.1

On the Android 10 emulator, the editing toolbar stayed at the same screen coordinates while scrolling a 36-task list and opening the keyboard. Tapping the check mark completed the task at the cursor in the middle of the note. Today showed its own pinned actions, and returning to Dashboard removed the toolbar.

All 29 unit tests and the SQLite integration suite passed. Android lint reported zero errors and six warnings. The APK passed signature verification with the same signing certificate as v1.8.0.

[Editing a long note with the keyboard open](screenshots/current-note-toolbar.png)

## Version 1.8.0 — December 31, 2026

On the Android 10 emulator the dashboard showed the current Today note above Critical Todos. Collapsing Today and restarting preserved its closed state. On the regular note toolbar the up and down arrows appeared between cancel and Do Today. Moving a parent swapped its full branch with the adjacent task. Moving a child carried its grandchild and kept both under the same parent. The reverse move worked without repositioning the cursor. Today’s editor also showed both arrows.

All 29 unit tests and the Android SQLite integration suite passed. The movement tests cover closed tasks, headings, blank lines, tabs, CRLF line endings, and the beginning and end of a sibling group. Android lint reported zero errors and six warnings. The APK passed signature verification.

[Today on the dashboard](screenshots/dashboard.png) · [Reordering toolbar](screenshots/current-note-toolbar.png)

## Version 1.7.0 — December 31, 2026

Upgraded a v1.6.0 emulator workspace with existing lists and snapshots. The drawer placed Today between Dashboard and Search. Do Today appended a task and its indented child, preserved the source text, and showed two pending tasks in Today. Manual Snapshot created a read-only historical copy. Bringing the app to the foreground with an overdue Today date saved a Today reset snapshot and emptied the editor. A second reopen kept the same version count.

All 26 unit tests and the Android SQLite integration suite passed. Tests covered 1:59:59 and 2:00 a.m., empty and missed days, repeat foreground checks, and Today backup and restore. Android lint reported zero errors and six warnings. The APK passed signature verification.

[Do Today toolbar](screenshots/current-note-toolbar.png) · [Today history](screenshots/today.png)

## Version 1.6.0 — December 29, 2026

On the Android 10 emulator the drawer showed three pending tasks for Weekly reset and zero for Toolbar check. Searching for **week plan** returned the current Weekly reset note. Enabling **Search history also** added timestamped snapshots, and tapping one opened its full text.

All 25 unit tests and 30 Android SQLite integration checks passed, including quoted substrings, AND matching, 30-character Unicode context, archived notes, and snapshot retrieval. Android lint reported zero errors and seven warnings. The APK passed signature verification.

[Drawer counts](screenshots/drawer.png) · [Search results](screenshots/search.png)

## Version 1.5.0 — December 11, 2026

After upgrading on the Android 10 emulator, Critical Todos and Top Items started expanded and All lists started collapsed. Each summary hid its note and email action when collapsed. All lists displayed the full read-only current notes in drawer order, and tapping a list name opened its editor. All three choices persisted after a cold restart. All 21 unit tests passed. Android lint reported zero errors and six existing warnings. The APK passed signature verification.

[Default dashboard](screenshots/dashboard.png) · [All lists expanded](screenshots/dashboard-all-lists.png)

## Version 1.4.0 — December 8, 2026

On the Android 10 emulator, Hide history started unchecked. Enabling it on the dashboard showed the requested notice and one editable current note in each of two lists. Snapshot copied the note and Clean Up created a fresh version while history was hidden. The checkbox stayed checked after restarting the app. Changing history order moved the notice to the other side of the current note. Unchecking Hide history restored the snapshots.

All 19 unit tests and 27 Android SQLite integration checks passed. Android lint reported zero errors and six existing warnings. The APK passed signature verification.

[List with history hidden](screenshots/hidden-history.png)

## Version 1.3.1 — December 8, 2026

On the Android 10 emulator, the toolbar measured 146 dp across, with three 48 × 48 dp tap targets and two 1 dp dividers. Tapping each action in the editor inserted `[p0]`, marked a pending task done, or canceled it as expected. All 19 unit tests passed. Android lint reported zero errors and six warnings. The APK passed signature verification.

[Compact current note toolbar](screenshots/current-note-toolbar.png)

## Version 1.3.0 — December 8, 2026

All 19 unit tests passed, including cursor positions at line boundaries, invalid task lines, and clean-up of closed tasks with adjacent directives. Android lint reported zero errors and six localization warnings. On the Android 10 emulator, tapping p0 after the dash inserted the directive before the task text. The check changed the tagged task to done, the cross canceled an indented task, and both left a prose line untouched.

## Version 1.2.0 — November 28, 2026

The debug build and signature verification passed. All 16 unit tests and 27 Android SQLite integration checks passed. Lint reported zero errors and six warnings. The emulator upgraded an existing workspace and retained its lists. A long-press drag swapped two drawer rows. Archiving and restoring a flagged list through the menu removed and restored its critical summary. Setting Top Items to one reduced the summary and persisted through a cold restart. SQLite checks covered archive exclusion from bulk operations and archive/order/history preservation across a backup round trip.

[Dashboard with Critical Todos and Top Items](screenshots/dashboard.png)

## Version 1.1.4 — November 24, 2026

Doubled stacked-button top/bottom margins and dashboard action-row vertical padding from 3 dp to 6 dp. APK build and signature verification passed; lint reported 0 errors and 8 localization warnings. Refreshed the APK and checksum. Emulator visual checks and data-layer tests were not rerun for this spacing-only adjustment; screenshots below show their recorded versions.

## Version 1.1.3 — November 24, 2026

Added 3 dp top/bottom margins to vertically stacked buttons and matching spacing around dashboard action rows. Build and APK signature verification passed; lint reported 0 errors and 8 localization warnings. Installed over the existing emulator app and visually checked the dashboard: buttons are separated from adjacent note surfaces by a small visible gap. Updated the dashboard screenshot, APK, and checksum. Data-layer tests were not rerun for this layout-only change.

## Version 1.1.2 — November 24, 2026

Updated the shared email subject builder to use `{list name} todos - {YYYY-MM-DD}` with the device's local date at share time. All note and Top Items email actions use this same path; plain-text bodies are unchanged. APK build and signature verification passed; Android lint reported 0 errors and 8 localization warnings. Refreshed the distributed APK and SHA-256 checksum. Email delivery and the data-layer tests were not rerun for this formatting-only change.

## Version 1.1.1 — November 24, 2026

Button styling fix: disabled theme-provided elevation/state animations and used a rounded, masked ripple background in the shared button helper. The Android build passed, lint reported 0 errors and 8 localization warnings, and APK signature verification passed. The APK installed over the existing emulator app. Expanded and collapsed dashboard rows were visually checked for clean corners; tapping still expands/collapses notes. This visual-only change did not rerun the data-layer tests recorded below. The supplied physical device has not been retested.

[Collapsed dashboard with flat buttons](screenshots/dashboard-flat-buttons.png)

## Version 1.1.0 — November 23, 2026

Built and installed the updated development-signed APK on the existing Android 10 / API 29 emulator. The database format remains version 1, preserving existing workspace and backup compatibility.

| Check | Result |
| --- | --- |
| Debug app and test APK builds | Passed |
| Unit tests | 14 passed (8 clean-up, 6 Top Items) |
| SQLite integration checks | 22 passed, including current-head queries, both bulk operations, history preservation, whole-workspace rollback on failure, and ordering preference persistence |
| Android lint | 0 errors; 8 localization warnings |
| APK signature | Verified, APK Signature Scheme v2; installed over the existing app |
| Dashboard | Current notes shown read-only; empty notes handled; Top Items contains the first two pending task lines per list |
| Collapse and navigation | Card collapse hides note body/actions; Dashboard appears above Your lists in the drawer; Open list navigates to editing |
| Bulk actions | Dashboard Snapshot and Clean All exercised; per-list history shows the resulting versions |
| History ordering | Newest-first puts the current note before its frozen history; both options available; preference survives database reopen |
| Email | Test-only email receiver captured the exact subject and plain-text body for both a current note and Top Items; no email sent |
| Restart | App opens on Dashboard and retains current notes |

[Dashboard screenshot](screenshots/dashboard.png)

The test email receiver exists only in the separate test APK. Actual email delivery and every third-party email client's behavior have not been tested. The app opens the user's email app for review and sending. Physical-device testing remains outstanding.

## Original version 1.0 verification

Verified November 3, 2026, using the checked-in Gradle wrapper and an accelerated Android 10 / API 29 emulator at 412 × 892 pixels.

| Check | Result |
| --- | --- |
| Debug APK build | Passed |
| APK signature verification | Passed, APK Signature Scheme v2 |
| Clean-up unit tests | 8 passed, 0 failures |
| Android lint | 0 errors; 6 warnings about English UI strings not being localized |
| SQLite integration runner | 15 checks passed on Android SQLite |
| Create and switch between named lists | Passed |
| Clean Up in the UI | Original text retained in history; completed/canceled lines absent from the new head |
| Snapshot in the UI | Identical copy created; previous note read-only |
| Export through Android file picker | Passed; standalone 40,960-byte SQLite backup created |
| Import through Android file picker | Passed; current note and both historical snapshots restored |
| App force-stop and reopen | List selection, current text, and history retained |
| Portrait/landscape rotation | Current text retained, layout resized without a crash |
| Soft keyboard | Current note scrolls into view; Snapshot and Clean Up remain accessible |

The integration runner checks default naming; edits without new versions; immutable, timestamped snapshots; nested task clean-up; database-level update/delete protection; identical manual snapshots; automatic clean-up disabled by default; all-list daily sweeps; one sweep per day; next-day sweeps; SQLite export/import; rejection of invalid input without losing notes; editing imported heads; and reinstated immutability guards after import.

Screenshots from the app running in the emulator:

- [Snapshot timeline](screenshots/timeline.png)
- [Collapsible channel drawer](screenshots/drawer.png)

The distributed APK is a development-signed build for Android 8.0 and later. It has not been tested on a physical device or across all Android versions. Publishing requires a release signing key. The interface is English-only in this version.
