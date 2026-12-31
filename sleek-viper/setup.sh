#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p assets/fonts
[ -f assets/fonts/poppins_regular.ttf ] || curl -L -o assets/fonts/poppins_regular.ttf https://github.com/google/fonts/raw/main/ofl/poppins/Poppins-Regular.ttf
echo "Poppins ready. Run ./build.sh"
