#!/usr/bin/env bash
#
# Trigger the Bible Planner release workflow for a full production release
# on every platform — no prompts, no menu.
#
# Version is taken from the release notes' fragments. Android rolls out to production,
# and iOS is submitted for App Store review.
#
# Requires the GitHub CLI (gh), installed and authenticated:
#   https://cli.github.com
#
# Usage: ./scripts/release/prod/release-prod-all.sh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../_common.sh
source "$SCRIPT_DIR/../_common.sh"

echo "Bible Planner — production release (android + ios)"
echo "=================================================="

dispatch_release "" "all" "production" "true" "true" "false"
