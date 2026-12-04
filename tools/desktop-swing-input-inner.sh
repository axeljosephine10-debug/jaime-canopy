#!/bin/bash
set -u
log=/tmp/jaimecanopy-desktop-swing.log
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1g -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-swing-input-tools' DesktopSwingInputProbe > "$log" 2>&1 &
child=$!
window=''
for n in $(seq 1 200); do
 window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Swing Input 8623".*/\1/p' | head -1)
 if [ -n "$window" ] && rg -q SWING_INPUT_READY "$log"; then break; fi
 kill -0 "$child" 2>/dev/null || break
 sleep .2
done
if [ -z "$window" ] || ! rg -q SWING_INPUT_READY "$log"; then echo SWING_INPUT_FAIL_NOT_READY; kill "$child" 2>/dev/null || true; exit 1; fi
xdotool windowfocus --sync "$window"
sleep 1
xdotool key space
xdotool mousedown 3
xdotool keydown w
for n in $(seq 1 200); do
 if rg -q SWING_INPUT_RELEASE_NOW "$log"; then break; fi
 kill -0 "$child" 2>/dev/null || break
 sleep .03
done
xdotool mouseup 3
xdotool keyup w
for n in $(seq 1 120); do
 kill -0 "$child" 2>/dev/null || break
 sleep .1
done
if rg -q SWING_INPUT_PASS "$log"; then echo SWING_INPUT_HARNESS_PASS; else echo SWING_INPUT_HARNESS_FAIL; kill "$child" 2>/dev/null || true; fi
wait "$child" || true
