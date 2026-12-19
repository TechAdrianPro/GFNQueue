#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

cache="${XDG_CACHE_HOME:-$HOME/.cache}/pauza"
export JAVA_HOME="$cache/jdk17"
export ANDROID_HOME="$cache/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$PATH"

gradle="$cache/gradle-8.9/bin/gradle"
if [[ ! -x "$JAVA_HOME/bin/java" || ! -x "$gradle" || ! -f "$ANDROID_HOME/platforms/android-35/android.jar" ]]; then
    echo "Brakuje lokalnych narzędzi w $cache. Otwórz projekt w Android Studio lub uzupełnij cache Pauza." >&2
    exit 1
fi

"$gradle" :app:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk GFNQueueOverlay-debug.apk
echo "Gotowe: $PWD/GFNQueueOverlay-debug.apk"
