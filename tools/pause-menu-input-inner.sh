#!/bin/bash
set -u
save_dir=$(mktemp -d /tmp/jaimecanopy-pause-input-XXXXXX)
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -XX:+UseCompactObjectHeaders -Xmx1g -Djaimecanopy.saveDir="$save_dir" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-pause-tools' PauseMenuInputProbe > /tmp/jaimecanopy-pause-input-state.log 2>&1 &
child=$!
trap 'kill "$child" 2>/dev/null || true' EXIT
window=''
for n in $(seq 1 30); do
 window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Pause Input 8622".*/\1/p' | head -1)
 if [ -n "$window" ] && rg -q '^MENU_STATE ' /tmp/jaimecanopy-pause-input-state.log; then break; fi
 sleep 1
done
if [ -z "$window" ]; then echo 'MENU_INPUT_FAIL window'; exit 1; fi
wait_state() {
 pattern=$1
 for n in $(seq 1 50); do
  state=$(rg '^MENU_STATE ' /tmp/jaimecanopy-pause-input-state.log | tail -1)
  if [[ "$state" =~ $pattern ]]; then echo "OBSERVED $state"; return 0; fi
  sleep .2
 done
 echo "MENU_INPUT_FAIL expected=$pattern observed=$state"; return 1
}
sleep 3
xdotool windowfocus --sync "$window"
sleep 1
wait_state 'manual=false guide=false.*look=true' || exit 1
before=$state
xdotool key p
wait_state 'manual=true guide=false cursor=true events=true look=false' || exit 1
xdotool mousemove --window "$window" 480 291 click 1
wait_state 'manual=true guide=false.*audio=muted' || exit 1
xdotool mousemove --window "$window" 480 352 click 1
wait_state 'manual=true guide=false.*audio=80%' || exit 1
xdotool mousemove --window "$window" 480 260 click 1
wait_state 'manual=true guide=false.*busy=false.*message=Game.saved' || exit 1
if [ ! -s "$save_dir/world.save" ]; then echo 'MENU_INPUT_FAIL missing_save'; exit 1; fi
xdotool mousemove --window "$window" 480 229 click 1
wait_state 'manual=true guide=true cursor=true events=false look=false' || exit 1
xdotool key F1
wait_state 'manual=true guide=false cursor=true events=true look=false' || exit 1
xdotool mousemove --window "$window" 480 199 click 1
wait_state 'manual=false guide=false cursor=false events=false look=true bananas=5 wood=0' || exit 1
sleep 1
after=$(rg '^MENU_STATE ' /tmp/jaimecanopy-pause-input-state.log | tail -1)
python3 - "$before" "$after" <<'PYCODE' || exit 1
import math, re, sys

def vector(line):
    match = re.search(r'direction=\(([^)]+)\)', line)
    if not match:
        raise SystemExit('MENU_INPUT_FAIL missing camera direction')
    return [float(part.strip()) for part in match.group(1).split(',')]

if math.dist(vector(sys.argv[1]), vector(sys.argv[2])) > .001:
    raise SystemExit('MENU_INPUT_FAIL camera jumped while menu was open')
PYCODE
echo 'MENU_INPUT_PASS click mute, volume, save, guide, resume; no accidental use or camera jump'
xdotool key Escape
wait "$child" || true
