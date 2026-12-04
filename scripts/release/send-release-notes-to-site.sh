#!/usr/bin/env bash
# Sends a stable version's release notes to the site (bibleplanner.app): writes
# release-notes/<language>/<version>.json in a checkout of its repository, from the fragments of the commit the
# version's plan read, and merges them through a pull request. The site deploys on that merge, which is what puts
# the notes in the feed the apps read. docs/release-notes.md#the-site has the format.
#
# Usage: scripts/release/send-release-notes-to-site.sh <version> <commit> <site checkout>
#   version        X.Y.Z, a stable version already tagged
#   commit         the commit the release's plan read the notes from (the merge-back pull request names it)
#   site checkout  a clone of the site's repository, whose `origin` can be pushed to. Whatever it was on, it ends
#                  on its main once the pull request merges, and on the branch release-notes/<version>, cut from
#                  origin's main, when the script stops before that
#
# Needs the GitHub CLI, signed in or with GH_TOKEN, as someone who can write to the site's repository (in the
# release, the SITE_RELEASE_NOTES_TOKEN secret: docs/release-process.md#the-sites-token). It can be run again: a
# version the site already has is left as it is, whether an earlier run sent it or someone wrote it by hand, and a
# pull request an earlier run left open is merged.
set -euo pipefail

version="${1:?version required (e.g. 2.16.0)}"
sha="${2:?the commit the plan of the release read the notes from}"
site="$(cd "${3:?path of the checkout of the site}" && pwd)"

cd "$(dirname "$0")/../.."

branch="release-notes/${version}"
# The version's files in the site, one per language: the only ones this script cleans, counts and commits, so what
# another version's failed run left in the checkout stays out of this one's pull request.
files="release-notes/*/${version}.json"

# Only a version that was released: finalize tags it. Notes sent for a version with no tag would be the ones the
# site keeps when the release is made after all, with other notes. The tag is asked of origin first: a clone this is
# run by hand from may be from before the release.
git fetch --quiet origin "refs/tags/${version}:refs/tags/${version}" 2> /dev/null || true
if ! git rev-parse --quiet --verify "refs/tags/${version}" > /dev/null; then
  echo "::error::${version} has no tag: it was never released. Re-run finalize first, then this job."
  exit 1
fi

# From the site's main as origin has it, not from what the checkout holds: a run that failed halfway leaves its
# files and its branch behind, and the next one must not read them as notes the site has.
git -C "$site" fetch --quiet origin main
git -C "$site" checkout --quiet -B "$branch" FETCH_HEAD
# Out of the index too: a run whose commit failed left them staged, and clean only takes what is untracked.
git -C "$site" reset --quiet -- "$files"
git -C "$site" clean --quiet -f -- "$files"

# A site from before its feed has nowhere to put the notes, and nothing to read them: not a failure of the release.
# Once the feed is there, running this again sends the version.
if [ ! -d "$site/release-notes" ]; then
  echo "::notice::The site has no release-notes/ folder yet, so the notes of ${version} were not sent. Run this again once its feed is merged."
  exit 0
fi

# The day the version was tagged, where the app is released from, so that sending it again later dates it the same.
date="$(TZ=America/Sao_Paulo git log -1 --format=%cd --date=format-local:%Y-%m-%d "refs/tags/${version}")"

# It writes nothing for a version the site already has, sent by an earlier run or written there by hand, and
# nothing for one with no note: the one place that decides either, and its line says which.
written="$(node scripts/release/release-notes.mjs collect "$version" --ref "$sha" --site "$site" --date "$date")"
echo "$written"

# In a variable first: inside the test a git that fails would read as "nothing changed".
changed="$(git -C "$site" status --porcelain --untracked-files=all -- "$files")"
if [ -z "$changed" ]; then
  echo "::notice::Nothing of ${version} to send to the site: ${written#*, }."
  exit 0
fi

# The site's own check, before anything is pushed: the same one its pull requests run. From its folder, so the
# files it reads are the site's whatever the script takes its paths from.
if [ -f "$site/scripts/build-release-notes.mjs" ]; then
  (cd "$site" && node scripts/build-release-notes.mjs --check)
else
  echo "::warning::The site has no scripts/build-release-notes.mjs: the notes are sent without its check."
fi

title="chore: release notes of ${version}"
git -C "$site" add -- "$files"
# The author for this commit alone: run by hand, the clone is someone's own and keeps its identity.
git -C "$site" -c user.name="github-actions[bot]" -c user.email="41898282+github-actions[bot]@users.noreply.github.com" commit -m "$title"
# Over a branch an earlier run left behind, unless it has these very files: pushing the same notes again would
# only restart the checks of its pull request.
pushed="$(git -C "$site" ls-remote origin "refs/heads/${branch}" | cut -f1)"
if [ -n "$pushed" ]; then
  git -C "$site" fetch --quiet origin "$pushed"
fi
if [ -z "$pushed" ] || [ "$(git -C "$site" rev-parse "${pushed}^{tree}")" != "$(git -C "$site" rev-parse "HEAD^{tree}")" ]; then
  git -C "$site" push --force origin "$branch"
fi

cd "$site"
body="What ${version} changed, in every language, written by the release of bible-planner-client from the fragments its pull requests left in \`release-notes/unreleased/\`. Merging it deploys the site, which puts the notes in the feed the apps read."
open="$(gh pr list --head "$branch" --state open --json number --jq '.[0].number // empty')"
if [ -z "$open" ]; then
  gh pr create --base main --head "$branch" --title "$title" --body "$body"
fi

# No --auto: the site's main asks for a pull request and for no check, so the merge goes through at once, and its
# repository doesn't allow auto-merge. Should it come to require a check, this is where to wait for it.
# GitHub recomputes mergeability asynchronously, so the merge right after the create can still read the pull
# request as blocked. Retry instead of failing on a race that resolves itself in seconds.
for _ in 1 2 3 4 5; do
  if gh pr merge "$branch" --squash --delete-branch; then
    exit 0
  fi
  sleep "${MERGE_RETRY_SECONDS:-10}"
done
echo "::error::The pull request of ${branch} is open on the site and didn't merge: merge it there, or run this again."
exit 1
