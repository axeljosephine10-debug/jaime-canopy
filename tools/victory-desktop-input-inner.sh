#!/bin/bash
set -eu
log=${JAIME_CANOPY_INPUT_LOG:?}
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1500m -Djaimecanopy.saveDir="${JAIME_CANOPY_INPUT_SAVE:?}" -Dvictory.width="${JAIME_CANOPY_INPUT_WIDTH:-960}" -Dvictory.height="${JAIME_CANOPY_INPUT_HEIGHT:-540}" -Dvictory.output="${JAIME_CANOPY_INPUT_CAPTURE:-victory-continue}" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-input-tools' VictoryResultDesktopProbe > "$log" 2>&1 &
child=$!
cleanup() { kill "$child" 2>/dev/null || true; }
trap cleanup EXIT
await_marker() {
    local marker=$1
    for n in $(seq 1 1400); do
        if rg -q "$marker" "$log"; then return 0; fi
        if ! kill -0 "$child" 2>/dev/null; then echo "VICTORY_HARNESS_EARLY_EXIT $marker"; return 1; fi
        sleep .05
    done
    echo "VICTORY_HARNESS_TIMEOUT $marker"
    return 1
}
await_marker VICTORY_DESKTOP_READY
window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Victory Input 8626".*/\1/p' | head -1)
if [ -z "$window" ]; then echo VICTORY_WINDOW_NOT_FOUND; exit 1; fi
xdotool windowfocus --sync "$window"
sleep .3
xdotool key Return
await_marker VICTORY_DESKTOP_RESUMED
xdotool keydown w
await_marker VICTORY_DESKTOP_PASS
xdotool keyup w
wait "$child"
trap - EXIT
echo VICTORY_HARNESS_PASS
