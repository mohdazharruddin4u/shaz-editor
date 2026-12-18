#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -z "${ANDROID_HOME:-}" ]]; then
  export ANDROID_HOME="$HOME/Library/Android/sdk"
fi
if [[ ! -f "$ANDROID_HOME/platforms/android-36/android.jar" ]]; then
  echo "Install Android SDK Platform 36 and Android SDK Build-Tools 36 in Android Studio > Settings > Android SDK."
  exit 1
fi
if [[ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" && -z "${JAVA_HOME:-}" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
export PATH="$ANDROID_HOME/platform-tools:${JAVA_HOME:+$JAVA_HOME/bin:}$PATH"
if [[ -x "./gradlew" ]]; then GRADLE=(./gradlew); elif command -v gradle >/dev/null; then GRADLE=(gradle); else echo "Open project in Android Studio or install Gradle 8.13."; exit 1; fi
"${GRADLE[@]}" --no-daemon :app:assembleDebug :app:bundleRelease
echo "APK: app/build/outputs/apk/debug/app-debug.apk"
echo "Unsigned AAB: app/build/outputs/bundle/release/app-release.aab"
if [[ "${1:-}" == "--install" ]]; then
  adb devices
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  adb shell am start -n com.shazeditor.mobile/com.cutcap.studio.MainActivity
fi
