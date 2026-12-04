#!/bin/bash
set -eu
log=${JAIME_CANOPY_INPUT_LOG:?}
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1500m -Djaimecanopy.saveDir="${JAIME_CANOPY_INPUT_SAVE:?}" -Dbackup.width="${JAIME_CANOPY_INPUT_WIDTH:-960}" -Dbackup.height="${JAIME_CANOPY_INPUT_HEIGHT:-540}" -Dbackup.capture="${JAIME_CANOPY_INPUT_CAPTURE:-backup-menu}" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-input-tools' ExpansionBackupDesktopProbe > "$log" 2>&1 &
child=$!
cleanup() { kill "$child" 2>/dev/null || true; }
trap cleanup EXIT
await_marker() {
    local marker=$1
    for n in $(seq 1 1400); do
        if rg -q "$marker" "$log"; then return 0; fi
        if ! kill -0 "$child" 2>/dev/null; then echo "BACKUP_HARNESS_EARLY_EXIT $marker"; return 1; fi
        sleep .05
    done
    echo "BACKUP_HARNESS_TIMEOUT $marker"
    return 1
}
await_marker BACKUP_DESKTOP_READY
window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Backup Input 8628".*/\1/p' | head -1)
if [ -z "$window" ]; then echo BACKUP_WINDOW_NOT_FOUND; exit 1; fi
xdotool windowfocus --sync "$window"
sleep .3
xdotool key Down
xdotool key Down
xdotool key Return
await_marker BACKUP_DESKTOP_LOADING
await_marker BACKUP_DESKTOP_PASS
wait "$child"
trap - EXIT
echo BACKUP_HARNESS_PASS
