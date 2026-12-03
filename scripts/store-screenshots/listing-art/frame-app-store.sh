#!/bin/bash

# Lays out the App Store's listing art and stages it where deliver uploads from (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-app-store.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-app-store.sh
#
# 1. Renders the shared Compose screens on the iOS simulator (./gradlew captureComposeAppleScreens), for the screens
#    the SwiftUI app isn't captured for yet. SKIP_COMPOSE_CAPTURES=true draws the captures already in build/.
# 2. compose.mjs draws each App Store device, taking a screen from the SwiftUI capture (capture-ios.sh) where there is
#    one and from the Compose one otherwise, into store_listings/listing-art/.
# 3. stage-app-store.mjs copies it to fastlane/screenshots/<locale>/.
#
# Needs a Mac with Xcode for the captures, Node 22 and a Chrome (../chrome.mjs finds it).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

if [ "${SKIP_COMPOSE_CAPTURES:-false}" != "true" ]; then
    "$ROOT/gradlew" -p "$ROOT" captureComposeAppleScreens
fi
ART_DEVICES=iphone_6_5,iphone_6_7,ipad_13,ipad_11 node "$ART/compose.mjs"
node "$ART/stage-app-store.mjs"
