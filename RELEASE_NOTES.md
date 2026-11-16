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
