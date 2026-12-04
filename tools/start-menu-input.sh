#!/bin/bash
set -u
save_dir=$(mktemp -d /tmp/jaimecanopy-start-pointer-XXXXXX)
log=/tmp/jaimecanopy-start-pointer.log
SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 timeout 75s /home/riccardobl/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2/bin/java -Xmx1g -Djaimecanopy.saveDir="$save_dir" -cp 'app/build/classes/java/main:app/build/resources/main:platform-desktop/build/install/platform-desktop/lib/*:/tmp/jaimecanopy-feedback-tools' StartMenuInputProbe > "$log" 2>&1 &
child=$!
trap 'kill "$child" 2>/dev/null || true' EXIT
window=''
for n in $(seq 1 100); do
 window=$(xwininfo -root -tree | sed -n 's/^ *\(0x[0-9a-f]*\) "Jaime'"'"'s Canopy Start Input 8625".*/\1/p' | head -1)
 if [ -n "$window" ] && rg -q '^START_BUTTON start-startNew' "$log"; then break; fi
 kill -0 "$child" 2>/dev/null || break
 sleep .2
done
if [ -z "$window" ] || ! rg -q '^START_BUTTON start-startNew' "$log"; then echo 'START_POINTER_UNAVAILABLE'; tail -15 "$log"; exit 1; fi
xdotool windowfocus --sync "$window"
wait_state() { for n in $(seq 1 50); do state=$(rg '^START_STATE ' "$log" | tail -1); if [[ "$state" =~ $1 ]]; then echo "OBSERVED $state"; return 0; fi; sleep .1; done; echo "FAILED $1 $state"; return 1; }
click_button() { read -r _ _ x y < <(rg "^START_BUTTON $1 " "$log" | tail -1); xdotool mousemove --window "$window" "$x" "$y"; sleep .3; xdotool click 1; }
wait_state 'opening=true guide=false cursor=true events=true look=false' || exit 1
click_button start-startContinue
sleep .5
wait_state 'opening=true guide=false.*busy=false' || exit 1
click_button start-help
wait_state 'opening=true guide=true cursor=true events=false look=false' || exit 1
xdotool key F1
wait_state 'opening=true guide=false cursor=true events=true look=false' || exit 1
click_button start-startNew
wait_state 'opening=false guide=false cursor=false events=false look=true bananas=5' || exit 1
sleep .4
wait_state 'opening=false guide=false cursor=false events=false look=true bananas=5' || exit 1
echo 'START_POINTER_PASS disabled slot, guide, new game and no accidental banana use'
kill "$child" 2>/dev/null || true
wait "$child" 2>/dev/null || true
