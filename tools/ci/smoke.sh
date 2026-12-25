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
report() {
for f in world.log; do
  echo "=================== $f PROBLEMS ==================="
  grep -nE 'ERROR|WARN|Exception|^\s+at eightfold|Caused by|Missing|missing|Unable|Failed|joined the game' $f | grep -vE 'narrator|flite|Realms|realms|OpenAL|userProperties|Yggdrasil|401' | head -120
done
grep -A40 -E 'Crash Report|crash report' server.log world.log | head -80
}
if [ "${SUITE:-full}" = ride ]; then
  # step 1 of 3.0: hatch, feed, mount and climb a wall onto a ledge
  cmd "/tp @s 600 150 600 0 0"; sleep 8
  cmd "/fill 585 140 585 615 140 625 stone"; cmd "/fill 592 141 604 608 148 614 stone"
  cmd "/clear"; cmd "/tp @s 600 141 596 0 35"
  cmd "/item replace entity @s hotbar.0 with eightfold:spider_egg"
  cmd "/item replace entity @s hotbar.1 with minecraft:beef 16"
  press 1; xdotool click 3; sleep 3; cmd "/tp @e[type=eightfold:spider_partner] 600 141 598"; shot 40_hatched
  cmd "/data merge entity @e[type=eightfold:spider_partner,limit=1] {Fed:7}"
  press 2; xdotool click 3; sleep 3; shot 41_grown
  cmd "/tp @e[type=eightfold:spider_partner] 600 141 598"; press 9; xdotool click 3; sleep 3; shot 42_mounted
  press F5 2; shot 43_mounted_third
  cmd "/data get entity @s Pos"
  xdotool keydown w; sleep 2; shot 44_climbing; sleep 5; xdotool keyup w; sleep 2; shot 45_top
  cmd "/data get entity @s Pos"
  stop_client; grep -E 'CHAT' world.log | grep -iE 'entity data|spider' ; report; exit 0
fi
# talk to a townsperson
cmd "/execute at @e[type=eightfold:haven_npc,limit=1,name=\"Elder Orin\"] run tp @s ~ ~ ~2 180 10"
shot 13_npc; xdotool click 3; sleep 4; shot 14_dialogue; press Escape
# the new screens and a full glowing set with rings
for piece in helmet:head chestplate:chest leggings:legs boots:feet; do
  cmd "/item replace entity @s armor.${piece#*:} with eightfold:skystrider_${piece%:*}"
done
cmd "/item replace entity @s weapon.mainhand with eightfold:storm_staff[eightfold:tier=5]"
cmd "/gamemode survival"
press e 3; shot 16_inventory; press Escape
press k 3; shot 17_skills; press Escape
press g 3; shot 18_codex; press Escape
cmd "/gamemode creative"
press e 3; click 118 28; shot 19_tester; press Escape
# skills and effects with fully evolved weapons, on an open platform far from everything
cmd "/tp @s 600 150 600 0 0"; sleep 8; cmd "/fill 585 140 585 615 140 625 stone"; cmd "/tp @s 600 141 595 0 10"
press F5 1; press F5 3; shot 29_armor_glow; press F5 2
i=1
for w in silk_katana volcanic_hammer frost_halberd storm_staff rift_grimoire sun_chakram fang_scythe venom_spear shadow_daggers grapple_gauntlets; do
  cmd "/item replace entity @s weapon.mainhand with eightfold:$w[eightfold:tier=5]"
  cmd "/summon minecraft:husk 600 141 599 {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:generic.max_health\",base:500}]}"
  xdotool click 3; sleep 0.3; shot "$(printf 30_%02d $i)_$w"; sleep 1; cmd "/kill @e[type=minecraft:husk]"
  i=$((i+1))
done
# every Lord fights a real player for a while, to shake out combat errors
cmd "/gamemode survival"
for b in forest_fang sky_weaver volcano_crusher storm_runner frost_queen rift_hunter sand_pharaoh eclipse_empress hollow_scorpion; do
  cmd "/effect give @s minecraft:resistance infinite 4 true"; cmd "/effect give @s minecraft:regeneration infinite 3 true"
  cmd "/tp @s 600 141 595 0 5"; cmd "/summon eightfold:$b 600 141 607"; sleep 8; shot "31_fight_$b"
  cmd "/data merge entity @e[type=eightfold:$b,limit=1] {Health:30f}"; sleep 4; shot "33_task_$b"
  xdotool mousedown 1; sleep 3; xdotool mouseup 1; xdotool click 3; press v 1; press Alt_L 3
  shot "32_later_$b"; cmd "/kill @e[type=!player,type=!eightfold:haven_npc]"
done
stop_client
report
