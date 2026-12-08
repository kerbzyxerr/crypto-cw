#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
# Requires JDK 17+ (JDK 17 recommended), Android SDK 35, and internet for Gradle dependencies.
if [[ -z "${ANDROID_HOME:-}" ]]; then
  for d in "$HOME/Android/Sdk" /opt/android-sdk /usr/lib/android-sdk; do
    if [[ -d "$d/platforms" ]]; then export ANDROID_HOME="$d"; break; fi
  done
fi
if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" && ! -f local.properties ]]; then
  echo 'Android SDK not found. Install SDK Platform 35 and set ANDROID_HOME.' >&2; exit 1
fi
if command -v gradle >/dev/null 2>&1 && gradle --version | grep -q '^Gradle 8\.9$'; then
  G=gradle
else
  DIR="${XDG_CACHE_HOME:-$HOME/.cache}/monopop-build"; mkdir -p "$DIR"
  if [[ ! -x "$DIR/gradle-8.9/bin/gradle" ]]; then
    curl -fL https://services.gradle.org/distributions/gradle-8.9-bin.zip -o "$DIR/gradle.zip"
    unzip -qo "$DIR/gradle.zip" -d "$DIR"
  fi
  G="$DIR/gradle-8.9/bin/gradle"
fi
"$G" --no-daemon :app:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk MonoPop.apk
printf '\nAPK: %s/MonoPop.apk\n' "$PWD"
