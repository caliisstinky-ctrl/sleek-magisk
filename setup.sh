#!/usr/bin/env bash
# Sleek Magisk setup: prepares local config only. No sudo, no network, no secrets
# are generated or printed. Edit .env with your own values afterwards.
set -euo pipefail
cd "$(dirname "$0")"
if [ -f .env.example ] && [ ! -f .env ]; then
  cp .env.example .env; chmod 600 .env; echo "Created .env from .env.example — edit it with your own values."
fi

cat <<'EOF'
Next steps:
  1. Install JDK 17 and the Android SDK (build-tools 34.0.0, platform android-34).
  2. Edit .env: set JAVA_HOME and ANDROID_HOME to your local paths.
  3. Build the debug APK:  ./build.sh   (output: dist/sleek-magisk.apk)
  4. Install on a device/emulator:  adb install -r dist/sleek-magisk.apk
Note: this is a companion UI only — it does not patch boot images or replace
official Magisk. Root actions require an already-rooted device with Magisk.
EOF

