# Todos as Text v1.8.1

- The editing toolbar stays pinned below the title in regular lists and Today. Scroll to a task and use the toolbar there, including while the keyboard is open.

# Todos as Text v1.8.0

- The dashboard opens with the current **Today** note above Critical Todos. Tap the heading to collapse or expand it. The dashboard remembers your choice.
- In regular lists and Today, tap **↑** or **↓** to move the task at the cursor one place among its siblings. Its children and indented notes move with it, and the cursor follows the task.

# Todos as Text v1.7.0

- Open **Today** between Dashboard and Search. Use **Do Today** on a regular list’s toolbar to copy the task at the cursor and its indented contents to the bottom of Today.
- Today starts fresh on the first app open or return after the local 2 a.m. day boundary. Its previous contents are snapshotted if present. Today supports editing, history, manual snapshots, clean-up, email, search, and backup.

# Todos as Text v1.6.0

- The drawer shows the number of pending tasks and subtasks after each list name.
- Open **Search** in the drawer to search the full text of current notes, including archived lists. Check **Search history also** to include saved snapshots.
- Search is case-insensitive. All words must occur in the same note version, in any order. Double quotes match a literal substring. Each result includes up to 30 characters on either side of each matched term’s first occurrence. Tap a result to read its full text.

# Todos as Text v1.5.0

- Tap **Critical Todos**, **Top Items**, or **All lists** to expand or collapse that section. Each choice is remembered on this device.
- **All lists** starts collapsed. Expand it to read each active list’s current note in drawer order, or tap a list name to open it.

# Todos as Text v1.4.2

- Restored the cleanup behavior from v1.4.0. A finished or canceled task takes its indented notes, headings, and subtasks with it during Clean Up. Blank lines are preserved.

# Todos as Text v1.4.1

- Clean Up preserves headings, notes, and blank lines even when they are indented beneath a finished or canceled task. Top Items and Critical Todos skip those lines and continue to exclude subtasks of closed parents.

# Todos as Text v1.4.0

- Check **Hide history** in Settings (⋮) to show just the current note in each list. A message in place of the snapshots explains how to show them again. The setting starts off and persists on this device.
- Snapshot and Clean Up continue to save versions while history is hidden. Uncheck **Hide history** to see the full timeline again in your chosen order.

# Todos as Text v1.3.1

- The current note’s **p0**, **✔**, and **✖** actions now share a compact toolbar. The strip is 36 dp tall, with a 48 × 48 dp tap target for each action.

# Todos as Text v1.3.0

- The current note has three editing shortcuts. **p0** inserts `[p0]` at the cursor. **✔** marks the cursor's pending task done, and **✖** cancels it. Both preserve indentation and directives.

# Todos as Text v1.2.0

- Flag a task with `-[p0]`, `-[critical]`, or `-[p1]` to include it in Critical Todos. Tags can share a bracket or appear in consecutive brackets immediately after the dash.
- The dashboard shows Critical Todos and Top Items. Set Top Items to one through five tasks per active list in the workspace menu. The default is two.
- Hold and drag list names in the drawer to reorder them. The dashboard follows this order. The drawer scrollbar is hidden and the footer buttons have a wider gap.
- Archive a list from its menu and restore it from the workspace menu. Archived notes keep their history, skip clean-up and bulk snapshots, and travel with backups.

# Todos as Text v1.1.4

- Doubled the vertical spacing above and below stacked buttons and dashboard action rows from 3 dp to 6 dp.

# Todos as Text v1.1.3

- Added 3 dp above and below vertically stacked buttons, with matching vertical spacing around dashboard action rows, so rounded edges no longer touch adjacent content.

# Todos as Text v1.1.2

- Email subjects now use `{list name} todos - {YYYY-MM-DD}`, using the device's local date when sharing. This applies to dashboard notes, current notes, historical snapshots, and the Top Items summary.

# Todos as Text v1.1.1

- Removed native button elevation and elevation animations that produced clipped shadows and dirty-looking corners, especially on collapsed dashboard rows.
- Kept rounded button fills and borders, with press ripples masked to the rounded shape.
- Applied the fix through the shared button helper to dashboard, navigation, email, and footer buttons.

Validation: APK build and signature verification passed; lint reported 0 errors. Expanded and collapsed dashboard buttons were visually checked on the Android emulator. The update installed over the existing app.

# Todos as Text v1.1.0

- Added a Dashboard homepage with collapsible, read-only current notes and a link above Your lists in the drawer.
- Added Top Items: the first two pending task lines per list, combined into one read-only summary. Indented subtasks count; closed parents' children are excluded.
- Added Email note to dashboard cards and current/historical versions, plus Email Top Items. Email opens a composer with a plain-text body for the user to review and send.
- Added a persistent History order preference for newest at the top or bottom (default: bottom).
- Added Dashboard Clean All and Snapshot actions, each applied to all lists in one transaction.
- Existing SQLite workspaces and backups remain compatible. The APK is development-signed and supports Android 8.0 or later.

Validation: 14 unit tests and 22 Android SQLite integration checks passed. Android lint reported 0 errors and 8 localization warnings. Emulator checks covered the dashboard, collapse/navigation, bulk actions, history order, restart, and captured email bodies without sending a message.

See `VERIFICATION.md` for details.

# Todos as Text v1.0.0

The first release of Todos as Text: an offline Android app for free-text todo lists with immutable snapshot history.

- Write lists using `-` for pending tasks, indentation for subtasks, `x` for finished tasks, and `o` for canceled tasks.
- Organize named lists in a collapsible channel drawer. Unnamed lists receive a date-based title.
- Save edits automatically without creating additional versions.
- Use **Clean Up** to freeze the current note and start a fresh version without completed or canceled tasks and their indented children.
- Use **Snapshot** to freeze the current note and continue in an identical editable copy.
- Browse timestamped, read-only history for each list.
- Optionally clean all lists once per local calendar day when opening or returning to the app.
- Export and import the SQLite workspace through Android's file picker.

## Install

Download `Todos-as-Text-debug.apk` from the release assets and open it on Android 8.0 or later. Allow installation from the source when Android asks.

This release uses the existing development-signed APK. It is not a Play Store release and has not been tested on a physical device. Imports replace the current workspace; export a backup first.

## Verification

The packaged APK is the build verified on November 3, 2026:

- 8 clean-up unit tests passed.
- 15 SQLite integration checks passed on an Android 10 emulator.
- Android lint reported 0 errors and 6 localization warnings.
- File-picker export/import, snapshot history, restart persistence, rotation, and keyboard layout were checked in the emulator.

See `VERIFICATION.md` for the full verification record. `SHA256SUMS.txt` accompanies the APK in the release assets.
