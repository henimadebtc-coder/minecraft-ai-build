#!/bin/bash
# A dedicated server plus a real client on a virtual screen. The server's self test says what to do ("[act] …"),
# this script does it with the real mouse and keyboard and takes the screenshots.
set -u
export DISPLAY=:99
Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 &
mkdir -p run run-client screenshots
rm -rf run/world
echo "eula=true" > run/eula.txt
printf 'level-type=minecraft\\:flat\ngenerate-structures=false\nonline-mode=false\nspawn-monsters=false\nspawn-protection=0\nview-distance=8\nmax-tick-time=-1\nallow-flight=true\n' > run/server.properties
printf 'lang:zh_cn\nguiScale:3\nrenderDistance:8\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\npauseOnLostFocus:false\nfullscreen:false\nsoundCategory_master:0.0\n' > run-client/options.txt
./gradlew runServer -Pselftest=player > /tmp/server.log 2>&1 < /dev/null &
for i in $(seq 150); do grep -q "Done (" /tmp/server.log && break; sleep 2; done
./gradlew runClient > /tmp/client.log 2>&1 < /dev/null &
timeout 1700 tail -n +1 -F /tmp/server.log 2>/dev/null | grep --line-buffered -E "\[selftest\]" | while read -r line; do
	echo "${line##*\[selftest\]}"
	case "$line" in
	*"[act] "*)
		set -- ${line##*\[act\] }
		case "$1" in
		click) xdotool click "$2" ;;
		key) xdotool key "$2" ;;
		slot) xdotool mousemove $(((141 + $2 % 9 * 18) * 3)) $(((62 + $2 / 9 * 18) * 3)) ;;
		shot) sleep 0.7; import -window root "screenshots/$2.png" ;;
		done) break ;;
		esac ;;
	*RESULT*) break ;;
	esac
done
sleep 1
grep -E "battlerestore|ERROR|Exception" /tmp/client.log | grep -v "Assets URL" | head -20
pkill -f forgeclientuserdev; pkill -f forgeserveruserdev; sleep 3
grep "\[selftest\] FAIL" /tmp/server.log && exit 1
ls screenshots | grep -q 19_guard_menu
