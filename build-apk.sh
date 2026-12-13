#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
gradle --no-daemon :app:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk Vesper.apk
echo "APK criado: $PWD/Vesper.apk"
