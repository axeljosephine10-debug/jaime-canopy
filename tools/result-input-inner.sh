#!/bin/bash
set -u
mode=${1:-false}
log=/tmp/jaimecanopy-result-input-$mode.log
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1g -Dresult.victory="$mode" -cp 'platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-result-tools' ResultInputProbe > "$log" 2>&1 &
child=$!
window=''
for n in $(seq 1 200); do
 window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Result Input 8624".*/\1/p' | head -1)
 if [ -n "$window" ] && rg -q RESULT_READY "$log"; then break; fi
 kill -0 "$child" 2>/dev/null || break
 sleep .2
done
fail(){ echo "RESULT_INPUT_FAIL $1"; kill "$child" 2>/dev/null || true; exit 1; }
[ -n "$window" ] && rg -q RESULT_READY "$log" || fail not_ready
xdotool windowfocus --sync "$window"
sleep 1
wait_state(){ for n in $(seq 1 60); do state=$(rg '^RESULT_STATE ' "$log" | tail -1); if [[ "$state" =~ $1 ]]; then echo "OBSERVED $state"; return 0; fi; sleep .1; done; return 1; }
wait_state 'ended=true guide=false manual=false visible=true cursor=true events=true look=false' || fail result_state
read -r _ cx cy < <(rg '^RESULT_CONTROL ' "$log" | tail -1)
xdotool mousemove --window "$window" "$cx" "$cy"
sleep .3
xdotool click 1
wait_state 'ended=true guide=true manual=false visible=false cursor=true events=false look=false' || fail guide_open
xdotool key F1
wait_state 'ended=true guide=false manual=false visible=true cursor=true events=true look=false' || fail guide_close
xdotool key p
wait_state 'ended=true guide=false manual=true visible=false cursor=true events=true look=false' || fail pause_open
xdotool key p
wait_state 'ended=true guide=false manual=false visible=true cursor=true events=true look=false' || fail pause_close
read -r _ x y < <(rg '^RESULT_BUTTON ' "$log" | tail -1)
xdotool mousemove --window "$window" "$x" "$y"
sleep .5
xdotool click 1
wait_state 'ended=false guide=false manual=false visible=false cursor=false events=false look=true.*health=100 bananas=5' || fail restart
sleep 1
rg -q 'RESULT_RESTART_OBSERVED bananas=5 look=true events=false cursor=false' "$log" || fail restart_input
printf 'RESULT_INPUT_PASS mode=%s\n' "$mode"
kill "$child" 2>/dev/null || true
wait "$child" || true
