#!/usr/bin/env bash
# Resolves the version for a release run.
#
# Usage: scripts/suggest-version.sh [versionName]
#
# Resolution order:
#   1. The versionName argument, if provided: how a major version is declared.
#   2. Otherwise the version the release notes lead to
#      (scripts/release/release-notes.mjs next-version): the versionName of
#      version.xcconfig, the last stable version, a minor higher when a fragment
#      of release-notes/unreleased/ has a `new` or `improved` note, and a patch
#      higher when they only fix or there is none. See docs/release-notes.md.
#
# The current version is read from version.xcconfig, the single source of truth
# shared by Android, iOS and macOS. versionCode is always its value + 1.
#
# When PRERELEASE=true, also computes `display_version` as X.Y.Z-beta-N where N
# is the next number after the existing X.Y.Z-beta-* tags. Otherwise
# display_version equals version.
#
# Inside GitHub Actions, writes `version`, `display_version`, `version_code`,
# `branch`, `prerelease` and `notes_ref` (the commit whose fragments the version
# was resolved from, which every job of the release folds) to $GITHUB_OUTPUT and
# a human-readable plan to $GITHUB_STEP_SUMMARY.
set -euo pipefail

cd "$(dirname "$0")/.."

VERSION_FILE="version.xcconfig"

input_version="${1:-}"

if [[ -n "$input_version" && ! "$input_version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Error: version '$input_version' must be in X.Y.Z format (e.g. 1.14.0)" >&2
  exit 1
fi

current_version="$(grep -E '^versionName=' "$VERSION_FILE" | cut -d= -f2 || true)"
current_code="$(grep -E '^versionCode=' "$VERSION_FILE" | cut -d= -f2 || true)"

if [[ -z "$current_version" || -z "$current_code" ]]; then
  echo "Error: could not read versionName/versionCode from ${VERSION_FILE}" >&2
  exit 1
fi

next_code=$(( current_code + 1 ))

# Read even when the version is typed, so a fragment the release couldn't fold
# stops it here, before the approval gate.
notes_version="$(node scripts/release/release-notes.mjs next-version)"

if [[ -n "$input_version" ]]; then
  version="$input_version"
  source_desc="provided manually via the workflow input (the release notes' fragments lead to ${notes_version})"
else
  version="$notes_version"
  source_desc="taken from the release notes' fragments, counted from ${current_version}"
fi

prerelease="${PRERELEASE:-false}"
display_version="$version"
if [[ "$prerelease" == "true" ]]; then
  last_beta="$(git tag --list "${version}-beta-*" | sed "s/^${version}-beta-//" | grep -E '^[0-9]+$' | sort -n | tail -1 || true)"
  display_version="${version}-beta-$(( ${last_beta:-0} + 1 ))"
else
  prerelease="false"
fi

branch="release/${display_version}"

echo "Resolved version: ${display_version} (versionCode ${next_code}) — ${source_desc}"

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    echo "version=${version}"
    echo "display_version=${display_version}"
    echo "version_code=${next_code}"
    echo "branch=${branch}"
    echo "prerelease=${prerelease}"
    echo "notes_ref=$(git rev-parse HEAD)"
  } >> "$GITHUB_OUTPUT"
fi

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    echo "## Release plan"
    echo ""
    echo "| Field | Value |"
    echo "|---|---|"
    echo "| Release type | $([[ "$prerelease" == "true" ]] && echo "pre-release (beta)" || echo "stable") |"
    echo "| Version name | \`${display_version}\` |"
    echo "| Version code | \`${next_code}\` |"
    echo "| Release branch | \`${branch}\` |"
    echo "| Source | ${source_desc} |"
    echo ""
    echo "Review this plan, then **approve the \`Production\` environment** to continue."
    echo "To use a different version, reject this run and start a new one with the \`version\` input set."
  } >> "$GITHUB_STEP_SUMMARY"
fi
