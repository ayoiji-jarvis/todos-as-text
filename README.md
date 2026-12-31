# Todos as Text

A native, offline Android app for free-text todo lists with a Slack-style channel drawer and a chronological snapshot timeline. Android 8.0 (API 26) or later. No accounts, network permission, backend, or runtime library dependencies.

## Install

The built debug APK is provided at `dist/Todos-as-Text-debug.apk`. Copy it to your Android device, open it, and allow installation from that source when Android asks. This is a development-signed build, suitable for trying the app; publishing requires your own release signing key.

## Use

- In regular lists and Today, the editing toolbar stays directly below the list title while you scroll. Tap a task to place the cursor, then use the toolbar there.

- In a current note, tap **↑** or **↓** to swap the task at the cursor with the adjacent task at the same indentation under the same parent. Its nested tasks and indented notes travel with it. The cursor follows the task for repeated moves. A heading or prose line at the same indentation separates groups.

- **Today** is pinned between Dashboard and Search. In a regular list, place the cursor on a task and tap **Do Today** to append a copy, including its indented notes and subtasks. The copied task starts at the top indentation level. Edit, snapshot, clean up, or email Today like a regular list.
- Today’s day starts at 2 a.m. local time. On the first open or return to the app in a new day, Today saves its previous contents in history and opens an empty note. An empty Today rolls over without creating a snapshot. Today is searchable and travels with SQLite backups. The dashboard summaries use the original lists so copied tasks appear there only once.

- The count in parentheses after each drawer list name includes pending tasks and subtasks outside finished or canceled branches.
- Open **Search** in the drawer to find text in any current note, including archived lists. Check **Search history also** to include snapshots. For example, searching for **budget "next week"** finds versions containing the word **budget** anywhere and the exact substring **next week**, ignoring case. Each matching version has a preview with up to 30 characters around each term’s first match. Tap it to read the full version.

- Tap a dashboard section heading to expand or collapse it. **Critical Todos** and **Top Items** start expanded. **All lists** starts collapsed and shows the full current note for each active list in drawer order. Tap a list name to edit it. The dashboard remembers which sections you leave open on this device.

- **Today** appears first on the dashboard. It shows the full current Today note and starts expanded. Tap the heading to hide or show it.
- **Critical Todos** includes every pending task marked `-[p0]`, `-[critical]`, or `-[p1]`. A space after the dash is optional. You can combine directives as in `- [work, critical] Call the vendor` or `-[work][p0] Call the vendor`. Directives must precede the task text. Completed and canceled subtrees are excluded from both summaries.
- **Top Items** shows the first pending tasks from each active list, including subtasks. Choose **Top Items per list** in the workspace menu for a limit of 1–5 (default 2). Both summaries follow the drawer order.
- Open a list in the left drawer to read or edit it. Hold a list name, drag it onto the desired row, and release to change its position.
- Choose **Archive list** in an open list's menu. Use **Restore archived list** in the workspace menu to bring it back with its notes and snapshots. Archives and list order are included in SQLite backups. Older backups import as active lists in creation order.
- Dashboard **Clean All** and **Snapshot** apply to every active list in one transaction, including empty lists.
- Tap **Email note** in a list, or email either dashboard summary. The email app opens with the subject `{list name} todos - {YYYY-MM-DD}` and the plain-text body.
- Choose **History order** in the top-right menu to put the newest version at the top or bottom. The preference persists on this device and does not reorder lines within notes or change Top Items selection.

- Open the left drawer and tap **New list**. Give it a name, or leave the name blank for `YYYY-MM-DD Untitled`.
- Write any text in the **Current note**. Edits save automatically after a short pause, when changing lists, and when leaving the app. Editing never adds a version.
- Place the cursor in the current note and tap **p0** to insert `[p0]` there. To flag a task for Critical Todos, place the cursor immediately after its dash or after the space following its dash. The green **✔** changes the current pending task's dash to `x`. The red **✖** changes it to `o`. Both actions leave other lines alone.
- Use `- task`, indented `    - subtask`, `x finished`, and `o canceled`. Change the leading marker to mark an item; the app keeps the text freely editable.
- Tap **Clean Up** to freeze the current text in history and create an editable copy without completed or canceled items.
- Tap **Snapshot** to freeze the current text and continue in an identical editable copy.
- Scroll through earlier, immutable snapshots. Each shows the local date and time it was captured. To see only the current note in every list, open **Settings** (⋮) and check **Hide history**. Snapshots continue to be saved. Uncheck it to see them again in your chosen history order.
- In the top-right menu, enable **Automatic clean-up** for one sweep across every active list per local calendar day, on first open/foreground. Enabling runs today's sweep immediately if it has not already run. This uses foreground app entry, not a background alarm.
- Use **Export SQLite backup** and **Import SQLite backup** in the menu to move your workspace to another device through Android's file picker.

## Clean-up rules

A lowercase `x` or `o` after any indentation marks a closed task when followed by whitespace, the end of the line, or an opening directive bracket. For example, changing `-[p0] Call Sam` to `x[p0] Call Sam` marks it done.

Clean Up removes a finished or canceled task and the nonblank lines indented beneath it, including notes, headings, and subtasks. The next nonblank line at the same or lesser indentation ends that group. Blank lines are preserved throughout. Tabs use four-column tab stops. Top Items and Critical Todos skip headings, prose, and blank lines. Explicit clean-up and daily clean-up create a new version even when there is nothing to remove.

## Data and backup behavior

The app-private database is `todos-as-text.sqlite`. Tables are `channels`, `versions`, and `settings`. There is one editable head per channel; SQLite triggers reject updates or deletion of historical versions. Snapshot creation and daily sweeps run in transactions. A daily sweep and its date marker commit together.

Export saves current edits and closes the SQLite connection before copying the database, producing a standalone SQLite file. Import validates the app identifier, schema version, integrity, references, and exactly one current head per list. It copies data into the app-owned schema in one transaction, rather than running SQL from the imported database. Invalid or incompatible imports leave existing data intact. Imports are limited to 50 MiB and 100,000 versions.

**Import replaces all lists and their history.** The app asks you to confirm before choosing the file. Export first to preserve the existing workspace. Automatic clean-up remains a device-local preference; importing marks today as swept so imported heads are not immediately cleaned again. Backups contain readable, unencrypted text. Store them somewhere appropriate for your notes.

## Build

Open the project directory in Android Studio, select a JDK 17, install Android SDK Platform 35 and Build Tools 35.0.0, and let Gradle sync. The checked-in wrapper uses Gradle 8.11.1 with Android Gradle Plugin 8.9.3.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The normal build output is `app/build/outputs/apk/debug/app-debug.apk`. On Unix-like hosts, use `sh ./gradlew` instead.

## Verification

See [VERIFICATION.md](VERIFICATION.md) for the checks completed on this build and emulator screenshots.

Nineteen local unit tests cover toolbar cursor targeting, clean-up semantics, indentation, prose, empty lines, idempotence, and Top Items selection. Twenty-seven device integration checks exercise SQLite history protection, version creation, default naming, daily sweeps, export/import round trips, rejected imports, current-head queries, bulk clean-up/snapshot behavior, whole-workspace rollback, and history-order persistence against real Android SQLite.

Run the device checks only with an emulator or test device attached:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.todosastext.app.test/com.todosastext.app.StoreInstrumentation
```

The integration runner uses a separate database inside the app cache directory and does not modify the workspace database. It prints PASS or FAIL and an instrumentation result code. Manual QA should also check keyboard resizing, portrait/landscape, file picker permissions, large font settings, and importing on a second device.

The implementation uses Android's [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files) for file transfers. Build versions follow the [AGP 8.9 compatibility requirements](https://developer.android.com/build/releases/agp-8-9-0-release-notes).
