#!/bin/bash

# Captures the App Store's listing art, lays it out and stages it where deliver uploads from
# (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-app-store.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-app-store.sh
#
# 1. capture-ios.sh photographs the seeded iOS app on the simulator, every screen of screens.tsv, into
#    build/outputs/swiftui-screenshot-captures/. SKIP_IOS_CAPTURES=true draws the captures already there.
# 2. compose.mjs draws each App Store device into store_listings/listing-art/.
# 3. stage-app-store.mjs copies it to fastlane/screenshots/<locale>/.
#
# Needs a Mac with Xcode for the captures, Node 22 and a Chrome (../chrome.mjs finds it). Look at the captures before
# they go anywhere: a simulator can photograph a screen before it has loaded.

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

if [ "${SKIP_IOS_CAPTURES:-false}" != "true" ]; then
    STORE_SCREENSHOTS_LOCALES="${ART_LOCALES:-}" "$ROOT/scripts/store-screenshots/capture-ios.sh"
fi
ART_STORE=app-store node "$ART/compose.mjs"
node "$ART/stage-app-store.mjs"
