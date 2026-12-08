# Repository workflow

- After each completed implementation step, run the checks appropriate to that change, review the diff, and commit the step with a descriptive message.
- Push each completed step to the current branch's configured GitHub upstream before reporting it as finished. This is standing authorization to commit and push work requested for this repository; do not ask again for routine commits or pushes.
- Treat a step as an independently reviewable change, not each individual edit or tool call. Include relevant documentation, screenshots, and updated APK/checksum artifacts when they change.
- Stage only intended project changes. Keep local tools, caches, credentials, user databases, and chat attachments out of commits. Preserve unrelated work.
- If a required check, commit, or push fails, fix it where possible; otherwise report exactly what remains uncommitted or unpushed. Never claim a push succeeded without verifying it.
- For every completed feature set, bump the Android version, build and verify the APK, and include the APK, SHA-256 checksum, and release notes in the feature commit. After pushing, tag that commit with its app version (for example, `v1.3.0`) and publish a GitHub Release with the matching APK and checksum attached. This is standing authorization to publish each feature release.
- Verify that the tag resolves to the intended commit and that the APK downloaded from the release matches the recorded checksum. Give the user the direct release-asset download link. Preserve existing published tags and assets.
