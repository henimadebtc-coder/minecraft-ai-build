#!/bin/bash
# Installs real NeoForge and Forge servers for 1.20.1, drops in the jar people download, starts a world of
# type 巨构星球 and runs /megastructure selftest in the overworld and in the planet dimension.
set -u
REAL=$(ls "$PWD"/build/libs/megastructure-forge-1.20.1-*.jar | grep -v sources | head -1)
[ -f "$REAL" ] || { find "$PWD/build" -name '*.jar'; exit 1; }
JAVA="$JAVA_HOME_17_X64/bin/java"
ok=0
run_one() { # name, installer url
	local D=${RUNNER_TEMP:-/tmp}/$1; rm -rf "$D"; mkdir -p "$D/mods"; cd "$D"
	curl -fsSLo installer.jar "$2" || { echo "$1: no installer"; return 1; }
	"$JAVA" -jar installer.jar --installServer > install.log 2>&1 || { tail -20 install.log; return 1; }
	cp "$REAL" mods/
	echo "eula=true" > eula.txt
	printf 'level-type=megastructure\\:planet\nonline-mode=false\nspawn-protection=0\nview-distance=6\nmax-tick-time=-1\n' > server.properties
	echo "-Xmx4G" > user_jvm_args.txt
	( for i in $(seq 300); do grep -qE "Done \(|Failed to start|crash report|Missing or unsupported" server.log 2>/dev/null && break; sleep 2; done
	  echo "megastructure selftest"; sleep 45
	  echo "execute in megastructure:planet run megastructure selftest"; sleep 45
	  echo "megastructure near"; sleep 5; echo stop; sleep 20 ) \
		| PATH="$(dirname "$JAVA"):$PATH" timeout 900 bash run.sh --nogui > server.log 2>&1 || true
	echo "===== $1"
	grep -E "Done \(|selftest|主巨构|unknown block|Exception|ERROR" server.log | grep -v "Exception in server tick loop" | cut -c1-260 | head -40
	grep -q "selftest colossus" server.log || { echo "--- $1 failed; end of the log:"; tail -60 server.log | cut -c1-300; return 1; }
	! grep -q "unknown block id" server.log
}
N=$(curl -fsS https://maven.neoforged.net/releases/net/neoforged/forge/maven-metadata.xml | grep -o '<version>1.20.1-[^<]*' | sed 's/<version>//' | sort -V | tail -1)
echo "NeoForge $N"
run_one neoforge "https://maven.neoforged.net/releases/net/neoforged/forge/$N/forge-$N-installer.jar" || ok=1
F=$(curl -fsS https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json | python3 -c "import json,sys;print(json.load(sys.stdin)['promos']['1.20.1-recommended'])")
echo "Forge 1.20.1-$F"
run_one forge "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-$F/forge-1.20.1-$F-installer.jar" || ok=1
exit $ok
