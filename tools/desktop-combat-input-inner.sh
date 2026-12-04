#!/bin/bash
set -eu
log=${JAIME_CANOPY_INPUT_LOG:?}
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1500m -Djaimecanopy.saveDir="${JAIME_CANOPY_INPUT_SAVE:?}" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-input-tools' DesktopCombatInputProbe > "$log" 2>&1 &
child=$!
cleanup() { kill "$child" 2>/dev/null || true; }
trap cleanup EXIT
await_marker() {
    local marker=$1
    for n in $(seq 1 1600); do
        if rg -q "$marker" "$log"; then return 0; fi
        if ! kill -0 "$child" 2>/dev/null; then echo "COMBAT_HARNESS_EARLY_EXIT $marker"; return 1; fi
        sleep .05
    done
    echo "COMBAT_HARNESS_TIMEOUT $marker"
    return 1
}
await_marker COMBAT_INPUT_READY
window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Combat Input 8625".*/\1/p' | head -1)
if [ -z "$window" ]; then echo COMBAT_WINDOW_NOT_FOUND; xwininfo -root -tree; exit 1; fi
xdotool windowfocus --sync "$window"
sleep .2
xdotool click 1
await_marker 'COMBAT_HIT hp=2'
xdotool click 1
await_marker 'COMBAT_HIT hp=1'
xdotool click 1
await_marker COMBAT_DEFEAT_PASS
await_marker COMBAT_INPUT_PASS
wait "$child"
trap - EXIT
echo COMBAT_HARNESS_PASS
