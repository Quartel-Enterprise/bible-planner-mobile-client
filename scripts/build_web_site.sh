#!/bin/bash

# Builds the public website: the React app in web/ over the shared JS library, ready to upload to
# any static host. It replaces the Compose web app's build (`:webApp:wasmJsBrowserDistribution`)
# as what the site serves. The output is web/dist: index.html, the hashed bundles in assets/ and
# the shared Compose resources in composeResources/.
#
# The keys the app reaches (Supabase, RevenueCat, analytics...) come from local.properties, which
# BuildKonfig bakes into the library as plain strings: anyone can read them in the published
# bundle. So the site only builds with keys a browser may see: the build stops when local.properties
# holds a server secret (SERVER_SECRET_KEYS), and `--write-properties` writes a local.properties
# from a full one on stdin, keeping only BROWSER_KEYS. The web-site workflow does that with the
# Production environment's secret before building. Without local.properties the site builds with
# empty keys and can't sign in or sync, which is all web.yml's checks need.
#
# Usage:
#   scripts/build_web_site.sh                                  build web/dist
#   scripts/build_web_site.sh --write-properties < full.props  write the browser-safe local.properties

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROPERTIES_FILE="$PROJECT_ROOT/local.properties"

# The BuildKonfig keys the web reaches and a browser may see: public client keys and links.
BROWSER_KEYS=(
  SUPABASE_URL
  SUPABASE_API_KEY
  SUPABASE_GOOGLE_WEB_CLIENT_ID
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK
  REVENUECAT_WEB_BILLING_SANDBOX_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK_SANDBOX
  GA_MEASUREMENT_ID
  SENTRY_DSN
  PIX_KEY
  BTC_ONCHAIN
  BTC_LIGHTNING
  USDT_ERC20
  USDT_TRC20
)

# Secrets that must never reach the bundle: a GitHub token (release notes) and the Measurement
# Protocol API secret (desktop analytics).
SERVER_SECRET_KEYS=(GH_TOKEN GA_MEASUREMENT_API_SECRET)

if [ "${1:-}" = "--write-properties" ]; then
  pattern="^[[:space:]]*($(IFS='|'; echo "${BROWSER_KEYS[*]}"))[[:space:]]*[=:]"
  grep -E "$pattern" > "$PROPERTIES_FILE" || true
  if [ ! -s "$PROPERTIES_FILE" ]; then
    echo "::error::No browser key found in the properties: the site would build without its keys." >&2
    exit 1
  fi
  exit 0
fi

if [ -f "$PROPERTIES_FILE" ]; then
  for key in "${SERVER_SECRET_KEYS[@]}"; do
    if grep -qE "^[[:space:]]*$key[[:space:]]*[=:][[:space:]]*[^[:space:]]" "$PROPERTIES_FILE"; then
      echo "::error::local.properties holds $key, which the site would publish. Build it with the" \
        "web-site workflow, or write a browser-safe local.properties with --write-properties." >&2
      exit 1
    fi
  done
elif [ -z "${GITHUB_ACTIONS:-}" ]; then
  echo "⚠️ local.properties not found: the site builds with empty keys and can't reach the backend." >&2
fi

cd "$PROJECT_ROOT/web"

# web/package.json depends on the library's folder (file:), so it has to exist before npm ci. The
# shared script runs the Gradle task that builds it, and needs no node_modules.
echo "::group::Build the shared JS library"
npm run shared
echo "::endgroup::"

echo "::group::Install the dependencies"
npm ci
echo "::endgroup::"

# The typecheck runs as part of the build (tsc -b && vite build).
echo "::group::Typecheck and bundle"
npm run build
echo "::endgroup::"

echo "The site is in $PROJECT_ROOT/web/dist"
