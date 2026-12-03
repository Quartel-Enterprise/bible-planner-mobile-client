#!/bin/bash

# Captures the Mac App Store screenshots of the native Mac app (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/capture-mac.sh
#   STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-mac.sh
#
# It builds the Debug Mac app, then launches it once per language of locales.tsv and screen of screens.tsv that opens
# with no tab to tap (the tab column's "-"), seeded with the sample reading as on iOS, and photographs its window into
#   build/outputs/swiftui-screenshot-captures/<module>/mac/<locale>/<fileName>.png
# which listing-art/compose.mjs lays out. No UI test drives it, as one does on the simulators (capture-ios.sh): a Mac's
# test runner is sandboxed and can't write the captures out. The app sizes its window by itself, hides the other apps'
# windows and prints the window's number (StoreScreenshotsRun), and `screencapture` photographs that window alone,
# which takes the Screen Recording permission for whatever runs this script (System Settings > Privacy & Security).
#
# The app takes this Mac's screen for the whole run, about ten seconds per capture: leave the keyboard and mouse alone
# until it ends. The run stops at the first capture when the window is on a display that isn't Retina, whose captures
# the art would blur. The app's own defaults (its language and window frame, which the captures change) are put back
# once the run ends, however it ends.

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." > /dev/null && pwd)"
TABLES="$ROOT/scripts/store-screenshots"
OUTPUT="${STORE_SCREENSHOTS_OUTPUT:-$ROOT/build/outputs/swiftui-screenshot-captures}"
WORK="$ROOT/build/store-screenshots"
DERIVED_DATA="$WORK/DerivedData-mac"
LOGS="$WORK/logs"
APP="$DERIVED_DATA/Build/Products/Debug/BiblePlanner.app"
APP_OUTPUT="$WORK/mac-app-output.txt"
BUNDLE_ID="com.quare.bibleplanner.macos"
SAVED_DEFAULTS="$WORK/mac-app-defaults.plist"
LOCALES="${STORE_SCREENSHOTS_LOCALES:-}"
# Some screens of screens.tsv by file name (scripts/readme-hero takes the plan's two), or all of them.
SCREENS="${STORE_SCREENSHOTS_SCREENS:-}"
SLOT="mac"
# How long the app may take to open its window, and how long a screen takes to seed, open and settle after that.
WINDOW_TIMEOUT=30
SETTLE=4
# The art draws the 1440-point window from a 2880-pixel capture: a display that isn't Retina would blur it.
RETINA_WIDTH=2880
# The window's 900 points of content, under its title bar: a screen too short for it shrinks or cuts the window.
RETINA_MIN_HEIGHT=1800

# The rows of a table, without its comments.
rows() {
    grep -v '^#' "$TABLES/$1.tsv" | grep -v '^$'
}

# The app's processes, for pkill and pgrep, which read a regular expression: the path's own characters are escaped,
# or a "+" or a "(" in a folder's name would match nothing and leave every launch running.
app_process() {
    printf '%s' "$APP/Contents/MacOS/" | sed 's/[][\\.^$*+?(){}|]/\\&/g'
}

# Ends the app, and kills it if it is still there five seconds later, so a stuck launch can't hold the run.
quit_app() {
    local process
    process="$(app_process)"
    pkill -f "$process" 2> /dev/null || true
    for _ in $(seq 25); do
        pgrep -f "$process" > /dev/null || return 0
        sleep 0.2
    done
    pkill -9 -f "$process" 2> /dev/null || true
}

# The app's defaults, which the developer's installed Bible Planner reads too: the seed sets the app's language there
# (AppleLanguages), and AppKit the window's saved frame. They are kept before the first launch and put back once the
# captures end, whatever they stopped on, with the app quit first so it can't write them again after.
save_defaults() {
    mkdir -p "$WORK"
    # Why: an earlier run left it there when it couldn't import it back, and this run would overwrite or remove it.
    if [ -e "$SAVED_DEFAULTS" ]; then
        echo "❌ $SAVED_DEFAULTS holds the app's defaults an earlier run couldn't put back: import them" \
            "(defaults import $BUNDLE_ID $SAVED_DEFAULTS) or remove the file, then run this again"
        exit 1
    fi
    if ! defaults read "$BUNDLE_ID" > /dev/null 2>&1; then
        had_defaults=false
    elif defaults export "$BUNDLE_ID" "$SAVED_DEFAULTS"; then
        had_defaults=true
    else
        # Why: carrying on would wipe the app's defaults at the end with no copy to put back.
        echo "❌ Couldn't save the app's defaults ($BUNDLE_ID), so the run stops before it changes them"
        exit 1
    fi
}

restore_defaults() {
    quit_app
    # Why: `defaults import` only adds keys, so the domain is emptied first, or the window frame and AppleLanguages the
    # captures wrote stay. `defaults read` succeeds on an emptied domain too, so a saved export can hold no keys.
    defaults delete "$BUNDLE_ID" 2> /dev/null || true
    if [ "$had_defaults" != true ]; then
        echo "Removed the defaults the captures left: the app had none before"
    elif defaults import "$BUNDLE_ID" "$SAVED_DEFAULTS"; then
        rm -f "$SAVED_DEFAULTS"
        echo "Put the app's own defaults back"
    else
        # Why: the domain is already emptied, so the export is the only copy left of the app's own defaults.
        echo "❌ Couldn't put the app's own defaults back: they are kept in $SAVED_DEFAULTS" \
            "(defaults import $BUNDLE_ID $SAVED_DEFAULTS)"
    fi
}

wanted_locale() {
    [ -z "$LOCALES" ] && return 0
    case ",${LOCALES// /}," in
        *",$1,"*) return 0 ;;
        *) return 1 ;;
    esac
}

mkdir -p "$LOGS"
echo "Building the Mac app (log: $LOGS/build-mac.log)"
xcodebuild build \
    -project "$ROOT/iosApp/iosApp.xcodeproj" \
    -scheme macosApp \
    -configuration Debug \
    -destination 'platform=macOS,arch=arm64' \
    -derivedDataPath "$DERIVED_DATA" \
    > "$LOGS/build-mac.log" 2>&1 || {
    tail -40 "$LOGS/build-mac.log"
    echo "❌ The Mac app didn't build"
    exit 1
}
if [ ! -d "$APP" ]; then
    echo "❌ The build made no $APP"
    exit 1
fi

quit_app
save_defaults
trap restore_defaults EXIT

captured=0
while IFS=$'\t' read -r tag apple_language apple_locale _ _; do
    wanted_locale "$tag" || continue
    # Only this language's captures, so an earlier run's never mix with this one's. A run limited to some screens
    # removes each of their captures alone, below, and keeps the others'.
    if [ -z "$SCREENS" ]; then
        for module in $(rows screens | cut -f2 | sort -u); do
            rm -rf "${OUTPUT:?}/$module/$SLOT/$tag"
        done
    fi
    while IFS=$'\t' read -r code module file_name theme tab; do
        [ "$tab" = "-" ] || continue
        if [ -n "$SCREENS" ]; then
            case ",${SCREENS// /}," in
                *",$file_name,"*) ;;
                *) continue ;;
            esac
        fi
        capture="$OUTPUT/$module/$SLOT/$tag/$file_name.png"
        mkdir -p "$(dirname "$capture")"
        # Why: the size check below would otherwise pass on an earlier run's image when screencapture writes none.
        rm -f "$capture"
        : > "$APP_OUTPUT"
        open -n --stdout "$APP_OUTPUT" "$APP" --args \
            -StoreScreenshotsLanguage "$tag" -StoreScreenshotsTheme "$theme" -StoreScreenshotsScreen "$code" \
            -AppleLanguages "($apple_language)" -AppleLocale "$apple_locale" < /dev/null
        window=""
        for _ in $(seq $((WINDOW_TIMEOUT * 5))); do
            window="$(sed -n 's/^store-screenshots-window \([0-9][0-9]*\)$/\1/p' "$APP_OUTPUT" | tail -1)"
            [ -n "$window" ] && break
            sleep 0.2
        done
        if [ -z "$window" ]; then
            echo "❌ The app opened no window for $tag $file_name in $WINDOW_TIMEOUT seconds"
            exit 1
        fi
        sleep "$SETTLE"
        # The window alone, without its shadow: the art draws its own.
        screencapture -x -o -l "$window" "$capture" || true
        quit_app
        if [ ! -s "$capture" ]; then
            echo "❌ screencapture wrote no image of the window for $tag $file_name: whatever runs this script needs" \
                "the Screen Recording permission (System Settings > Privacy & Security)"
            exit 1
        fi
        # Checked on the first capture, which stays there to look at, not after a whole run of them.
        if [ "$captured" -eq 0 ]; then
            width="$(sips -g pixelWidth "$capture" | awk '/pixelWidth/ { print $2 }')"
            height="$(sips -g pixelHeight "$capture" | awk '/pixelHeight/ { print $2 }')"
            if [ "${width:-0}" -lt "$RETINA_WIDTH" ]; then
                echo "❌ The Mac capture is ${width:-no} px wide and the art takes $RETINA_WIDTH: its display isn't Retina"
                exit 1
            fi
            if [ "${height:-0}" -lt "$RETINA_MIN_HEIGHT" ]; then
                echo "❌ The Mac capture is ${height:-no} px tall and the window needs $RETINA_MIN_HEIGHT: its screen is" \
                    "too short for a 900-point window"
                exit 1
            fi
        fi
        captured=$((captured + 1))
    done < <(rows screens)
    echo "Captured $tag"
done < <(rows locales)

if [ "$captured" -eq 0 ]; then
    echo "❌ Nothing captured: no row of locales.tsv matches STORE_SCREENSHOTS_LOCALES, or no row of screens.tsv" \
        "with no tab matches STORE_SCREENSHOTS_SCREENS"
    exit 1
fi
echo "✅ $captured captures in $OUTPUT/*/$SLOT"
