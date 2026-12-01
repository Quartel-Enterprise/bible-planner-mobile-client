#!/bin/bash

# Builds the public website: the React app in web/ over the shared JS library, ready to upload to
# any static host. It replaces the Compose web app's build (`:webApp:wasmJsBrowserDistribution`)
# as what the site serves. The output is web/dist: index.html, the hashed bundles in assets/ and
# the shared Compose resources in composeResources/.
#
# The keys the app reaches (Supabase, RevenueCat, analytics...) come from local.properties, which
# BuildKonfig bakes into the library: without it the site builds, but can't sign in or sync.
# The web-site workflow writes it from the Production environment before calling this.

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ ! -f "$PROJECT_ROOT/local.properties" ]; then
  echo "⚠️ local.properties not found: the site builds with empty keys and can't reach the backend." >&2
fi

cd "$PROJECT_ROOT/web"
# web/package.json depends on the library's folder (file:), so it has to exist before npm ci. The
# shared script runs the Gradle task that builds it, and needs no node_modules.
npm run shared
npm ci
# The typecheck runs as part of the build (tsc -b && vite build).
npm run build

echo "The site is in $PROJECT_ROOT/web/dist"
