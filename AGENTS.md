# Petal Launcher Agent Instructions

## Post-change verification and APK delivery

The user tests changes directly on their Android device. For every code or feature change:

1. Verify first: run `just test` (unit tests) and `just build-debug` (or relevant device/E2E verification when requested) and make sure everything passes before building a release.
2. Bump the app version in both `app/build.gradle.kts` (`versionCode` and `versionName`) and `justfile` (`app_version`) so the new build is clearly distinguishable from the previous one.
3. Commit the changes cleanly when appropriate, then run `just build-apk` to build, stage, and upload the release APK and share the link along with the new version number.
