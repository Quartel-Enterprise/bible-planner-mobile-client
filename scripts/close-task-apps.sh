#!/bin/bash

# Quits the Mac apps that were launched from a build of this checkout: every running process whose
# executable sits in an app bundle under the checkout's folder (the macOS app built into
# iosApp/build/DerivedData, say). An agent that launches the app to look at a screen leaves it in the
# Dock, and several sessions working at once fill the Dock with copies nobody is using.
#
# Usage: scripts/close-task-apps.sh [--all] [--dry-run]
#   (no option)  the checkout this is run from: one worktree, or the main checkout without its worktrees
#   --all        every checkout of this repository: the main one and each worktree, wherever it is
#   --dry-run    lists what would be closed and closes nothing
#
# A process belongs to the deepest checkout that holds its executable, so a worktree inside the main
# checkout keeps its own apps. Apps installed or built elsewhere (/Applications, Xcode's default
# ~/Library/Developer/Xcode/DerivedData) are never touched, which is why a build meant to be closed
# by this script goes into the checkout (-derivedDataPath iosApp/build/DerivedData). Simulators and
# emulators are left alone too: finish-task deletes a task's emulator.

set -euo pipefail

all=false
dry_run=false
for argument in "$@"; do
  case "$argument" in
    --all) all=true ;;
    --dry-run) dry_run=true ;;
    *)
      echo "Unknown option: $argument" >&2
      exit 2
      ;;
  esac
done

top=$(git rev-parse --path-format=absolute --show-toplevel)
checkouts=$(git worktree list --porcelain | sed -n 's/^worktree //p')

# Prints the deepest checkout that holds the given path, or nothing.
checkout_of() {
  local path=$1 checkout best=""
  while IFS= read -r checkout; do
    case "$path" in
      "$checkout"/*)
        if [ "${#checkout}" -gt "${#best}" ]; then
          best=$checkout
        fi
        ;;
    esac
  done <<< "$checkouts"
  printf '%s' "$best"
}

pids=()
# comm is the executable's full path on macOS, without the arguments.
while read -r pid executable; do
  case "$executable" in
    *.app/Contents/MacOS/*) ;;
    *) continue ;;
  esac
  owner=$(checkout_of "$executable")
  if [ -z "$owner" ]; then
    continue
  fi
  if ! $all && [ "$owner" != "$top" ]; then
    continue
  fi
  if $dry_run; then
    echo "Would close $pid: $executable"
  else
    echo "Closing $pid: $executable"
  fi
  pids+=("$pid")
done < <(ps -axo pid=,comm=)

if [ "${#pids[@]}" -eq 0 ]; then
  if $all; then
    echo "No app launched from a checkout of this repository is running."
  else
    echo "No app launched from this checkout is running."
  fi
  exit 0
fi
if $dry_run; then
  exit 0
fi

kill "${pids[@]}" 2> /dev/null || true

# A stuck launch ignores the first signal: whatever is still there five seconds later is killed.
for _ in $(seq 25); do
  left=()
  for pid in "${pids[@]}"; do
    if kill -0 "$pid" 2> /dev/null; then
      left+=("$pid")
    fi
  done
  if [ "${#left[@]}" -eq 0 ]; then
    exit 0
  fi
  pids=("${left[@]}")
  sleep 0.2
done

echo "Still running after five seconds, killing: ${pids[*]}"
kill -9 "${pids[@]}" 2> /dev/null || true
