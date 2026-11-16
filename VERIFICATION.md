# Verification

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
