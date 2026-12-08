#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to an SDK with Platform 35 and Build Tools 35.0.0}"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 17}"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$PWD/.gradle-cloud}"
export ANDROID_USER_HOME="${ANDROID_USER_HOME:-$PWD/.android-cloud}"
mkdir -p "$GRADLE_USER_HOME" "$ANDROID_USER_HOME"
python3 tools/check.py
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
