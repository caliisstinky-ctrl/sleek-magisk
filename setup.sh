#!/usr/bin/env bash
# SleekGisk setup: no sudo, no network, no secrets.
set -euo pipefail
cd "$(dirname "$0")"
cat <<'MSG'
Next steps:
  1. Install JDK 17 + Android SDK (build-tools 34.0.0, platform android-34).
  2. Add Poppins Regular at assets/fonts/poppins_regular.ttf (OFL text included;
     font + hero/logo PNG binaries are not in the repo snapshot).
  3. Point JAVA_HOME / SDK paths in build.sh at your install, then ./build.sh
Companion only: does not patch boot images or replace official Magisk.
MSG
