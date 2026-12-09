#!/usr/bin/env bash
# Builds Karvo Test and serves it on this computer; Karvo Test on the phone (same hotspot/Wi-Fi) offers it on next start.
# Usage: scripts/test-update.sh [host:port]   (default 10.66.100.118:8765, must match the build's TEST_UPDATES)
set -euo pipefail
cd "$(dirname "$0")/.."
host="${1:-10.66.100.118:8765}"
stamp=$(( $(date +%s) / 60 ))
./gradlew -q assembleGithubDebug -PtestBuild="$stamp" -PtestUpdateHost="$host"
out=build/test-updates
mkdir -p "$out"
cp app/build/outputs/apk/github/debug/app-github-debug.apk "$out/karvo-test.apk"
# version.txt last: the phone only sees the new build once the APK is fully in place.
echo "$stamp $(stat -c %s "$out/karvo-test.apk")" > "$out/version.txt"
echo "Karvo Test build $stamp ready at http://$host/"
if ! curl -sf "http://$host/version.txt" >/dev/null; then
    echo "Starting the server (Ctrl+C stops it)…"
    exec python3 -m http.server "${host##*:}" --bind "${host%:*}" --directory "$out"
fi
