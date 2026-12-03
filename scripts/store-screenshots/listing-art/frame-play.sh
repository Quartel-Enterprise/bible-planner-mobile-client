#!/bin/bash

# Draws Google Play's listing art and stages it where supply uploads from (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-play.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-play.sh
#
# 1. Robolectric draws the native screens bare (./gradlew capturePlayArt -PplayArt) into
#    build/outputs/play-art-captures/. SKIP_PLAY_CAPTURES=true draws the captures already there.
# 2. compose.mjs lays out Google Play's three devices into store_listings/listing-art/.
# 3. stage-play.mjs copies them to fastlane/metadata/android/<locale>/images/.
#
# Any machine: needs Node 22 and a Chrome (../chrome.mjs finds it), and the local files a debug build does.

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

if [ "${SKIP_PLAY_CAPTURES:-false}" != "true" ]; then
    # Wiped first, so a renamed or dropped screen leaves no capture behind.
    rm -rf "$ROOT/build/outputs/play-art-captures"
    "$ROOT/gradlew" -p "$ROOT" capturePlayArt -PplayArt
fi
ART_STORE=play node "$ART/compose.mjs"
node "$ART/stage-play.mjs"
