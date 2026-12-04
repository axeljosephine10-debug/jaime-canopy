#!/bin/bash
set -u
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -XX:+UseCompactObjectHeaders -Xmx1g -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-input-tools' DesktopInputProbe > /tmp/jaimecanopy-nested-input.log 2>&1 &
child=$!
window=''
for n in $(seq 1 30); do
 window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Input Probe 8621".*/\1/p' | head -1)
 if [ -n "$window" ] && rg -q INPUT_STATE /tmp/jaimecanopy-nested-input.log; then break; fi
 sleep 1
done
if [ -z "$window" ]; then echo 'INPUT_WINDOW_NOT_FOUND'; kill "$child"; exit 1; fi
sleep 3
xdotool windowfocus --sync "$window"
xdotool mousemove --window "$window" 480 270
xdotool click 1
sleep 1
xdotool mousemove_relative -- 0 650
sleep 2
xdotool mousedown 3
sleep 2
xdotool mouseup 3
sleep 1
xdotool key 2
xdotool click 1
sleep 2
xdotool key f
sleep 2
xdotool key space
sleep 1
xdotool keydown w
sleep 1
xdotool keyup w
sleep 1
xdotool key Escape
for n in $(seq 1 5); do kill -0 "$child" 2>/dev/null || break; sleep 1; done
kill "$child" 2>/dev/null || true
wait "$child" || true
