app_id := "petal-launcher"
app_name := "Petal Launcher"
app_version := "0.8.16"
android_release_task := ":app:assembleRelease"
apk_output := "app/build/outputs/apk/release/app-release.apk"

# List available commands.
default:
    @just --list

# Build the debug APK.
build-debug:
    ./gradlew :app:assembleDebug

# Run unit tests.
test:
    ./gradlew :app:testDebugUnitTest

# Build and install the debug APK onto the connected ADB device.
install-debug: build-debug
    adb install -r app/build/outputs/apk/debug/app-debug.apk

# Build the production APK and stage it in _apk/.
stage-apk:
    ./gradlew {{android_release_task}}
    bash scripts/stage-artifact '{{apk_output}}' '{{app_id}}' '{{app_version}}' _apk

# Build and stage the production APK, then upload the staged copy.
build-apk: stage-apk
    #!/usr/bin/env bash
    set -euo pipefail
    staged="$(ls -t _apk/{{app_id}}-{{app_version}}_*.apk | head -1)"
    ~/docker/files/bin/share "$(pwd)/$staged"
