#!/bin/bash
set -eu
log=${JAIME_CANOPY_INPUT_LOG:?}
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1500m -Djaimecanopy.saveDir="${JAIME_CANOPY_INPUT_SAVE:?}" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-input-tools' DesktopContextInputProbe > "$log" 2>&1 &
child=$!
cleanup() { kill "$child" 2>/dev/null || true; }
trap cleanup EXIT
await_marker() {
    local marker=$1
    for n in $(seq 1 1200); do
        if rg -q "$marker" "$log"; then return 0; fi
        if ! kill -0 "$child" 2>/dev/null; then echo "CONTEXT_HARNESS_EARLY_EXIT $marker"; return 1; fi
        sleep .05
    done
    echo "CONTEXT_HARNESS_TIMEOUT $marker"
    return 1
}
await_marker CONTEXT_READY
window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Context Input 8624".*/\1/p' | head -1)
if [ -z "$window" ]; then echo CONTEXT_WINDOW_NOT_FOUND; xwininfo -root -tree; exit 1; fi
echo "CONTEXT_WINDOW $window"
xdotool windowfocus --sync "$window"
sleep .5
xdotool click 1
await_marker CONTEXT_SHOT_PASS
xdotool mousedown 3
await_marker CONTEXT_VINE_ATTACHED
xdotool mouseup 3
await_marker CONTEXT_VINE_RELEASED
for n in $(seq 1 8); do
    if rg -q CONTEXT_SLOT_PASS "$log"; then break; fi
    xdotool click 5
    sleep .5
done
if ! rg -q CONTEXT_SLOT_PASS "$log"; then echo CONTEXT_WHEEL_UNCONFIRMED; xdotool key 5; fi
await_marker CONTEXT_SLOT_PASS
xdotool mousedown 1
await_marker CONTEXT_SHORT_HELD
sleep .25
xdotool mouseup 1
await_marker CONTEXT_SHORT_PASS
xdotool mousedown 1
await_marker CONTEXT_CRACKS_VISIBLE
await_marker CONTEXT_MINE_PASS
xdotool mouseup 1
xdotool click 3
await_marker CONTEXT_PLACE_PASS
await_marker CONTEXT_WALK_READY
xdotool key space
xdotool keydown w
await_marker CONTEXT_MOVEMENT_PASS
xdotool keyup w
await_marker CONTEXT_INPUT_PASS
wait "$child"
trap - EXIT
echo CONTEXT_HARNESS_PASS
