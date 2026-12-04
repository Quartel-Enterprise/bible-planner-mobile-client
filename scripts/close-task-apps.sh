#!/bin/bash

# Quits the Mac apps that were launched from a build of this checkout: every running process whose
# executable sits in an app bundle under the checkout's folder (the macOS app built into a worktree's
# DerivedData, say). An agent that launches the app to look at a screen leaves it in the Dock, and
# several sessions working at once fill the Dock with copies nobody is using.
#
# Usage: scripts/close-task-apps.sh [--all] [--dry-run]
#   (no option)  the checkout this is run from: one worktree, or the main checkout without its worktrees
#   --all        the main checkout and every worktree
#   --dry-run    lists what would be closed and closes nothing
#
# Apps installed elsewhere (/Applications, a build Xcode made in ~/Library/Developer) are never
# touched, nor are simulators and emulators: finish-task deletes a task's emulator.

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
main=$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")

closed=0
while read -r pid command; do
  case "$command" in
    *.app/Contents/MacOS/*) ;;
    *) continue ;;
  esac
  if $all; then
    case "$command" in
      "$main"/*) ;;
      *) continue ;;
    esac
  else
    case "$command" in
      "$top"/*) ;;
      *) continue ;;
    esac
    # Run from the main checkout, the worktrees under it belong to other tasks.
    if [ "$top" = "$main" ]; then
      case "$command" in
        "$main"/.claude/worktrees/*) continue ;;
      esac
    fi
  fi
  if $dry_run; then
    echo "Would close $pid: $command"
  else
    echo "Closing $pid: $command"
    kill "$pid" 2> /dev/null || true
  fi
  closed=$((closed + 1))
done < <(ps -axo pid=,command=)

if [ "$closed" -eq 0 ]; then
  echo "No app launched from this checkout is running."
fi
