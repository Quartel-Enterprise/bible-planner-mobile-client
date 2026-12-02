#!/bin/bash

# Runs one shard of the Compose UI tests, with any Gradle arguments after the shard:
#   ./scripts/ui_test_shard.sh connected 0 3 --continue --max-workers=1
# The ui-tests workflow runs every Android shard on its own emulator. Modules are discovered by
# their src/androidDeviceTest directory, the same one that makes build-logic run their commonTest
# on a device, so a new module joins a shard without anyone editing the workflow.
#
# On Android (assemble, connected) shard 0 is :androidApp's: its end-to-end flows drive the native root
# from launch (src/androidTest) and are by far the longest module on the device, several times any
# screen module, so no layout can make the job finish sooner than they alone take. The screen
# modules are dealt round-robin over the other shards; together they take longer than the flows, so
# the layout pays off from three shards on. With a single shard, everything runs in it. On the JVM
# and on iOS every module is dealt round-robin. :shared joins the JVM ones: it has no
# src/androidDeviceTest, since its end-to-end flows drive the shared AppRoot, which Android no longer
# draws, but they still run on the JVM, the desktop app's root. iOS does not run them.
#
#   desktop    runs the shard's tests on the JVM; pass -PuiTests=only to keep only the UI ones
#   assemble   builds the test APKs of the shard, so it can run before the emulator exists
#   connected  runs the shard's tests on the connected device
#   ios        runs the shard's tests on the iOS simulator
#
# The script hands Gradle the tasks itself rather than printing them: a shard with no module is an
# error, and a command substitution around a printed list would hide it from ./gradlew, which then
# runs `help` and passes without a test. Add -m to see the tasks without running them.
#
# The task names end in AndroidDeviceTest on purpose: build-logic raises the minSdk of these
# modules only in a build that asks for such a task (see ComposeUiTests.kt). :androidApp's end in
# AndroidTest for the same reason (see its build.gradle.kts).

set -euo pipefail

usage() {
    echo "Usage: $0 <desktop|assemble|connected|ios> <shard-index> <shard-count> [gradle arguments]" >&2
    exit 1
}

[ "$#" -ge 3 ] || usage
case "$1" in desktop | assemble | connected | ios) ;; *) usage ;; esac
for NUMBER in "$2" "$3"; do
    case "$NUMBER" in *[!0-9]* | "") usage ;; esac
done
[ "$2" -lt "$3" ] || usage

MODE="$1"
SHARD_INDEX="$2"
SHARD_COUNT="$3"
shift 3
END_TO_END_DIR="shared"

# The search runs in a subshell at the project root, so the paths are relative and the folders
# above the checkout stay out of the filters. A fixed locale, so a shard holds the same modules on
# the runner and on a developer's machine.
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ALL_MODULE_DIRS=$(cd "$PROJECT_ROOT" && find . -type d -path '*/src/androidDeviceTest' -not -path '*/build/*' \
    -not -path './.claude/*' \
    | sed -E 's#^\./##; s#/src/androidDeviceTest$##' \
    | LC_ALL=C sort)

# :shared runs its end-to-end flows on the JVM only, so only the desktop mode adds it.
if [ "$MODE" = desktop ]; then
    ALL_MODULE_DIRS=$(printf '%s\n%s\n' "$ALL_MODULE_DIRS" "$END_TO_END_DIR" | LC_ALL=C sort -u)
fi

# On Android shard 0 is left to :androidApp's end-to-end flows, added below, and the modules are
# dealt over the other shards.
case "$MODE" in
    assemble | connected) APP_ALONE=1 ;;
    *) APP_ALONE=0 ;;
esac
MODULE_DIRS=$(awk -v alone="$APP_ALONE" -v shard="$SHARD_INDEX" -v count="$SHARD_COUNT" '
    count == 1 { print; next }
    alone { dealt++; if (shard > 0 && (dealt - 1) % (count - 1) == shard - 1) print; next }
    { dealt++; if ((dealt - 1) % count == shard) print }
' <<< "$ALL_MODULE_DIRS")

TASKS=""
for MODULE_DIR in $MODULE_DIRS; do
    MODULE=":${MODULE_DIR//\//:}"
    case "$MODE" in
        desktop) TASKS="$TASKS $MODULE:jvmTest" ;;
        assemble) TASKS="$TASKS $MODULE:assembleAndroidDeviceTest" ;;
        connected) TASKS="$TASKS $MODULE:connectedAndroidDeviceTest" ;;
        ios) TASKS="$TASKS $MODULE:iosSimulatorArm64Test" ;;
    esac
done

# :androidApp is an application module: its device tests are its androidTest source set, not an
# androidDeviceTest one, so the search above never finds it.
APP_DEVICE_TEST_DIR="androidApp/src/androidTest"
if [ "$SHARD_INDEX" -eq 0 ] && [ -d "$PROJECT_ROOT/$APP_DEVICE_TEST_DIR" ]; then
    case "$MODE" in
        assemble) TASKS="$TASKS :androidApp:assembleDebugAndroidTest" ;;
        connected) TASKS="$TASKS :androidApp:connectedDebugAndroidTest" ;;
    esac
fi

if [ -z "$TASKS" ]; then
    echo "Shard $SHARD_INDEX of $SHARD_COUNT has no module to run in mode $MODE" >&2
    exit 1
fi

# -p builds this checkout whatever the caller's directory. Gradle then reads a relative path among
# the arguments from the project root, as it would after a cd there.
# shellcheck disable=SC2086 # the tasks are meant to be split
exec "$PROJECT_ROOT/gradlew" -p "$PROJECT_ROOT" $TASKS "$@"
