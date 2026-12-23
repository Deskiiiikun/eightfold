#!/usr/bin/env bash
# Boots a real dedicated server and a real client (under Xvfb) and prints every problem found.
set -u
mkdir -p run shots
echo "eula=true" > run/eula.txt
printf 'gamemode=creative\nonline-mode=false\nlevel-seed=8\nspawn-protection=0\nmax-tick-time=-1\n' > run/server.properties

mkfifo /tmp/console
(sleep 100000 > /tmp/console) &
gradle runServer < /tmp/console > server.log 2>&1 &
SERVER=$!
for i in $(seq 1 180); do grep -q 'Done (' server.log && break; kill -0 $SERVER 2>/dev/null || break; sleep 2; done
say() { echo "$*" > /tmp/console; sleep 2; }
say "forceload add -16 -16 16 16"
for boss in forest_fang sky_weaver volcano_crusher storm_runner frost_queen rift_hunter sand_pharaoh eclipse_empress hollow_scorpion spider_partner haven_npc; do
  say "summon eightfold:$boss 0 150 0"
done
say "execute in eightfold:shifting_halls run forceload add 0 0"
say "execute in eightfold:shifting_halls run summon eightfold:forest_fang 0 80 0"
sleep 20
say "kill @e[type=!player]"
say "stop"
for i in $(seq 1 60); do kill -0 $SERVER 2>/dev/null || break; sleep 2; done
kill $SERVER 2>/dev/null
echo "=================== SERVER PROBLEMS ==================="
grep -nE 'ERROR|WARN|Exception|^\s+at eightfold|Caused by|Unknown|Couldn.t|Failed' server.log | head -150
grep -E 'Done \(|Summoned|Stopping' server.log | head -30

mkdir -p run/saves && cp -r run/world run/saves/world
printf 'pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\nguiScale:2\nrenderDistance:6\nsimulationDistance:5\nmaxFps:30\nsoundCategory_master:0.0\n' > run/options.txt
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 & export DISPLAY=:99
shot() { import -window root -resize 854x480 -quality 62 "shots/$1.jpg" 2>/dev/null; }
client() { # $1 = log name, rest = gradle args
  local log=$1; shift
  gradle runClient "$@" > "$log" 2>&1 &
  CLIENT=$!
}
stop_client() { kill $CLIENT 2>/dev/null; pkill -f KnotClient; pkill -f DevLaunchInjector; sleep 3; }
window() { xdotool search --name 'Minecraft' 2>/dev/null | head -1; }

client title.log
for i in $(seq 1 150); do grep -q 'Sound engine started' title.log && break; sleep 2; done
sleep 30; shot 1_title
stop_client

client world.log -Pquickplay=world
for i in $(seq 1 150); do grep -q 'Sound engine started' world.log && break; sleep 2; done
sleep 40; shot 2_loading
W=$(window); [ -n "$W" ] && xdotool windowsize "$W" 1280 720 windowmove "$W" 0 0; sleep 3
if ! grep -q 'joined the game' world.log; then
  # "experimental settings" confirmation: the left button proceeds
  xdotool mousemove 488 492 click 1; sleep 3; shot 3_confirm
  for i in $(seq 1 60); do grep -q 'joined the game' world.log && break; sleep 3; done
fi
sleep 45; shot 4_joined
xdotool key Escape; sleep 2; shot 5_escape; xdotool key Escape; sleep 1
xdotool key k; sleep 4; shot 6_character; xdotool key Escape; sleep 1
xdotool key g; sleep 4; shot 7_codex; xdotool key Escape; sleep 1
xdotool key e; sleep 4; shot 8_inventory; xdotool key Escape; sleep 1
sleep 10; shot 9_later
stop_client
for f in title.log world.log; do
  echo "=================== $f PROBLEMS ==================="
  grep -nE 'ERROR|WARN|Exception|^\s+at eightfold|Caused by|Missing|missing|Unable|Failed|joined the game' $f | grep -vE 'narrator|flite|Realms|realms|OpenAL|userProperties|Yggdrasil|401' | head -120
done
grep -A40 -E 'Crash Report|crash report' server.log title.log world.log | head -80
