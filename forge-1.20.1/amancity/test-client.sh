#!/bin/bash
# TOUR=-Damancity.tour=metro takes the metropolis (default); -Damancity.tour=mega the vertical city; -Damancity.tour=true lift, food bank, flat, plants of 0.6.
# TOUR= ./test-client.sh starts with the gun pictures of 0.5; 
# A Forge server and a real client on a virtual screen, both with TaCZ. The server says what to do ("[act] shot name"), this script takes the picture.
set -u
TOUR=${TOUR--Damancity.tour=metro}; case "$TOUR" in *metro) TYPE=normal ;; *) TYPE=flat ;; esac
JAR=$(ls "$PWD"/build/libs/amancity-forge-*.jar | grep -v sources | head -1)
W=${RUNNER_TEMP:-/tmp}/city-client; rm -rf "$W"; mkdir -p "$W/server/mods" "$W/game/mods" "$W/shots"; cd "$W/server"
curl --retry 6 --retry-all-errors --retry-delay 10 -fsSLo installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-$FORGE/forge-1.20.1-$FORGE-installer.jar"
java -jar installer.jar --installServer > install.log 2>&1 || { tail -20 install.log; exit 1; }
URL=$(curl --retry 6 --retry-all-errors --retry-delay 10 -fsSL -G https://api.modrinth.com/v2/project/timeless-and-classics-zero/version --data-urlencode 'game_versions=["1.20.1"]' --data-urlencode 'loaders=["forge"]' | python3 -c "import json,sys;print(json.load(sys.stdin)[0]['files'][0]['url'])")
curl --retry 6 --retry-all-errors --retry-delay 10 -fsSLo mods/tacz.jar "$URL"
for m in mekanism mekanism-generators; do curl --retry 6 --retry-all-errors --retry-delay 10 -fsSLo "mods/$m.jar" "$(curl --retry 6 --retry-all-errors --retry-delay 10 -fsSL -G https://api.modrinth.com/v2/project/$m/version --data-urlencode 'game_versions=["1.20.1"]' --data-urlencode 'loaders=["forge"]' | python3 -c "import json,sys;v=json.load(sys.stdin)[0]['files'];print(next((f for f in v if f['primary']),v[0])['url'])")"; done
cp "$JAR" mods/; cp mods/*.jar ../game/mods/
echo "eula=true" > eula.txt
printf 'level-seed=5\nlevel-type=minecraft\\:%s\ngenerate-structures=false\nonline-mode=false\nspawn-monsters=false\nspawn-protection=0\nview-distance=9\nmax-tick-time=-1\nallow-flight=true\n' $TYPE > server.properties
echo "-Xmx5G -Damancity.selftest=play $TOUR" > user_jvm_args.txt
bash run.sh --nogui > ../server.log 2>&1 < /dev/null &
export DISPLAY=:99
Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 &
printf 'lang:zh_cn\nguiScale:2\nrenderDistance:9\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\npauseOnLostFocus:false\nfullscreen:false\nsoundCategory_master:0.0\nfov:-0.25\n' > ../game/options.txt
for i in $(seq 150); do grep -q "Done (" ../server.log && break; sleep 2; done
cd "$W"
portablemc --main-dir "$W/mc" --work-dir "$W/game" start --jvm "$(which java)" --jvm-args="-Xmx6G" --resolution 1280x720 -u Player -s localhost -p 25565 "forge:1.20.1-$FORGE" > client.log 2>&1 < /dev/null &
( for i in $(seq 300); do grep -q "Player joined the game" server.log && break; sleep 2; done; sleep 30; xdotool mousemove 640 360 key F1 ) &
timeout 2400 tail -n +1 -F server.log 2>/dev/null | grep --line-buffered -a "\[selftest\]" | while read -r line; do
	echo "${line##*\[selftest\]}"
	case "$line" in
	*"[act] shot "*) import -window root -quality 90 "shots/${line##*shot }.jpg" ;;
	*RESULT*) break ;;
	esac
done
[ -n "$(ls shots)" ] || { import -window root shots/00_stuck.jpg; tail -40 client.log | cut -c1-300; }
grep -aE "amancity|Exception|ERROR" client.log | head -20 | cut -c1-300
pkill -f nogui; pkill -f "username Player"; sleep 2
grep -aq "RESULT PASS" server.log
