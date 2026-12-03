#!/bin/bash

# Captures the Mac App Store's listing art, lays it out and stages it where deliver uploads from
# (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-mac.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-mac.sh
#
# 1. capture-mac.sh photographs the seeded Mac app's window, every screen of screens.tsv with no tab to tap, into
#    build/outputs/swiftui-screenshot-captures/. SKIP_MAC_CAPTURES=true draws the captures already there.
# 2. compose.mjs draws the Mac's canvas into store_listings/listing-art/mac/.
# 3. stage-mac.mjs copies it to fastlane/screenshots_mac/<locale>/.
#
# Needs a Mac with Xcode and a Retina display for the captures, Node 22 and a Chrome (../chrome.mjs finds it).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

if [ "${SKIP_MAC_CAPTURES:-false}" != "true" ]; then
    STORE_SCREENSHOTS_LOCALES="${ART_LOCALES:-}" "$ROOT/scripts/store-screenshots/capture-mac.sh"
fi
ART_STORE=mac node "$ART/compose.mjs"
node "$ART/stage-mac.mjs"
