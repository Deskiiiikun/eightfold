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

python3 - <<'PY'
import gzip
p='run/saves/world/level.dat'
d=gzip.open(p).read()
k=b'\x01\x00\x0dallowCommands'
d=d.replace(k+b'\x00', k+b'\x01')
open(p,'wb').write(gzip.compress(d))
PY
client world.log -Pquickplay=world
for i in $(seq 1 150); do grep -q 'Sound engine started' world.log && break; sleep 2; done
sleep 35
W=$(window); [ -n "$W" ] && xdotool windowsize "$W" 1280 720 windowmove "$W" 0 0; sleep 4
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep "${3:-3}"; }
press() { xdotool key "$1"; sleep "${2:-2}"; }
cmd() { press t 1; xdotool type --delay 40 "$1"; sleep 1; press Return 2; }
click 798 272 5          # "I know what I'm doing"
for i in $(seq 1 60); do grep -q 'joined the game' world.log && break; sleep 3; done
sleep 50; shot 01_haven
press F5 1; press F5 3; shot 02_haven_front; press F5 2
press e 3; shot 03_creative; click 118 28 3; shot 04_tester; press Escape
i=5
for w in minecraft:diamond_sword eightfold:silk_katana eightfold:volcanic_hammer eightfold:frost_halberd eightfold:shadow_daggers eightfold:rift_grimoire; do
  n=${w#*:}
  cmd "/item replace entity @s weapon.mainhand with $w"
  shot "$(printf %02d $i)_${n}_first"; press F5 1; press F5 2; shot "$(printf %02d $i)_${n}_front"; press F5 1
  # same item on an armour stand seen from the side, to check the grip
  cmd "/summon armor_stand ~ ~ ~-4 {ShowArms:1b,NoBasePlate:1b,NoGravity:1b,Rotation:[90f,0f],Pose:{RightArm:[-15f,0f,0f]},HandItems:[{id:\"$w\",count:1},{}]}"
  sleep 2; shot "$(printf %02d $i)_${n}_side"; cmd "/kill @e[type=armor_stand,distance=..8]"
  i=$((i+1))
done
cmd "/item replace entity @s weapon.mainhand with eightfold:dormant_manacle"
xdotool click 3; sleep 4; cmd "/execute at @e[type=eightfold:spider_partner,limit=1] run tp @s ^ ^1 ^3 facing entity @e[type=eightfold:spider_partner,limit=1]"; shot 12_partner
cmd "/execute at @e[type=eightfold:haven_npc,limit=1] run tp @s ~ ~ ~2.5 facing entity @e[type=eightfold:haven_npc,limit=1] eyes"
cmd "/item replace entity @s weapon.mainhand with air"
shot 13_npc; xdotool click 3; sleep 3; shot 14_dialogue; press Escape
press k 4; shot 16_character; press Escape
press g 4; shot 17_codex; press Escape
cmd "/gamemode survival"; press e 4; shot 18_inventory; press Escape; cmd "/gamemode creative"
for b in forest_fang frost_queen eclipse_empress spider_partner; do
  cmd "/kill @e[type=!player,type=!eightfold:haven_npc]"
  cmd "/tp @s 200 150 200 0 15"; cmd "/fill 190 140 190 210 140 215 stone"; cmd "/tp @s 200 141 195 0 5"
  cmd "/summon eightfold:$b 200 141 203 {NoAI:1b,Rotation:[180f,0f]}"; sleep 3; shot "20_$b"
done
tester() { press e 3; click 118 28 3; click "$1" "$2" "${3:-8}"; }
tester 956 292 12; shot 23_spire
tester 956 406 25; shot 24_halls
press F5 1; shot 25_halls_back; press F5 1; press F5 1
tester 956 444 25; shot 26_sanctuary
# skills and effects with tier 5 weapons
cmd "/execute in minecraft:overworld run tp @s 200 141 195 0 10"
tester 956 102 4
for slot in 1 2 3 4 5 6; do press $slot 1; xdotool click 3; sleep 0.4; shot "30_skill_$slot"; sleep 2; done
# every Lord fights a real player for a while, to shake out combat errors
cmd "/gamemode survival"
for b in forest_fang sky_weaver volcano_crusher storm_runner frost_queen rift_hunter sand_pharaoh eclipse_empress hollow_scorpion; do
  cmd "/effect give @s minecraft:resistance infinite 4 true"
  cmd "/tp @s 200 141 195 0 5"; cmd "/summon eightfold:$b 200 141 205"; sleep 12; shot "31_fight_$b"
  xdotool mousedown 1; sleep 3; xdotool mouseup 1; xdotool click 3; press v 1; press Alt_L 4
  cmd "/kill @e[type=!player,type=!eightfold:haven_npc,type=!eightfold:spider_partner]"
done
stop_client
for f in world.log; do
  echo "=================== $f PROBLEMS ==================="
  grep -nE 'ERROR|WARN|Exception|^\s+at eightfold|Caused by|Missing|missing|Unable|Failed|joined the game' $f | grep -vE 'narrator|flite|Realms|realms|OpenAL|userProperties|Yggdrasil|401' | head -120
done
grep -A40 -E 'Crash Report|crash report' server.log world.log | head -80
