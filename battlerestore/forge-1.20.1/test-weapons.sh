#!/bin/bash
# Installs a real Forge server with real weapon mods from Modrinth and runs the self test on it.
set -eu
JAR=$(ls "$PWD"/build/libs/battlerestore-forge-*-selftest.jar)
REAL=$(ls "$PWD"/build/libs/battlerestore-forge-*.jar | grep -vE "sources|selftest")
[ -f "$JAR" ] && [ -f "$REAL" ] || { find "$PWD/build" -name '*.jar'; exit 1; }
W=${RUNNER_TEMP:-/tmp}/weapons; rm -rf "$W"; mkdir -p "$W/mods"; cd "$W"
FORGE=$(curl -fsS https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json | python3 -c "import json,sys;print(json.load(sys.stdin)['promos']['1.20.1-recommended'])")
echo "Forge 1.20.1-$FORGE"
curl -fsSLo installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-$FORGE/forge-1.20.1-$FORGE-installer.jar"
"$JAVA_HOME_17_X64/bin/java" -jar installer.jar --installServer > install.log 2>&1 || { tail -20 install.log; exit 1; }
python3 - "$@" <<'P'
import json, sys, urllib.parse, urllib.request
API = "https://api.modrinth.com/v2"
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "henimadebtc-coder/minecraft-ai-build CI"}))
done = set()
def add(project, version=None):
    if project in done: return
    done.add(project)
    q = urllib.parse.urlencode({"game_versions": '["1.20.1"]', "loaders": '["forge"]'})
    v = json.load(get(f"{API}/version/{version}")) if version else json.load(get(f"{API}/project/{project}/version?{q}"))[0]
    done.add(v["project_id"])
    f = next((f for f in v["files"] if f["primary"]), v["files"][0])
    print("mod:", f["filename"])
    open("mods/" + f["filename"], "wb").write(get(f["url"]).read())
    for d in v["dependencies"]:
        if d["dependency_type"] == "required" and d["project_id"]: add(d["project_id"], d.get("version_id"))
for p in sys.argv[1:]:
    try: add(p)
    except Exception as e: print("could not get", p, e)
P
echo "eula=true" > eula.txt
printf 'level-type=minecraft\\:flat\ngenerate-structures=false\nonline-mode=false\nspawn-monsters=false\nspawn-protection=0\nview-distance=6\nmax-tick-time=-1\n' > server.properties
ok=0
start() { # name, jar, jvm argument, console commands
	cp "$2" mods/battlerestore.jar
	echo "-Xmx4G $3" > user_jvm_args.txt
	( eval "$4" ) | PATH="$JAVA_HOME_17_X64/bin:$PATH" timeout 900 bash run.sh --nogui > "$1.log" 2>&1 || true
}
for phase in weapons; do
	rm -rf world
	start "$phase" "$JAR" "-Dbattlerestore.selftest=$phase" "sleep 900"  &
	P=$!
	for i in $(seq 450); do grep -qE "RESULT phase|Failed to start|Missing or unsupported|crash report" "$phase.log" 2>/dev/null && break; sleep 2; done
	sleep 8; pkill -f forge_server || pkill -f "nogui" || true; pkill sleep || true; wait $P || true
	grep "\[selftest\]" "$phase.log" | sed -E 's/^.*\[selftest\]/[selftest]/' | cut -c1-1800
	grep -q "RESULT phase $phase: .* 0 failures" "$phase.log" || { ok=1; grep -vE "selftest" "$phase.log" | tail -60 | cut -c1-300; }
done
# the jar people download, on the same server: loads, knows its commands, places its block
rm -rf world
start release "$REAL" "" "sleep 75; echo br; echo 'setblock 0 -60 0 battlerestore:restore_core'; echo 'execute if block 0 -60 0 battlerestore:restore_core run say core is there'; sleep 3; echo stop"
grep -E "Done \(|还没有战区|No zones|battlerestore\.cmd|core is there" release.log | cut -c1-200
grep -q "core is there" release.log || { ok=1; tail -40 release.log | cut -c1-300; }
# and on NeoForge for 1.20.1, which is a separate server
N=$(mktemp -d); cp eula.txt server.properties "$N/"; mkdir "$N/mods"; cd "$N"
V=$(curl -fsS https://maven.neoforged.net/releases/net/neoforged/forge/maven-metadata.xml | grep -o '<version>1.20.1-[^<]*' | sed 's/<version>//' | sort -V | tail -1)
echo "NeoForge $V"
curl -fsSLo installer.jar "https://maven.neoforged.net/releases/net/neoforged/forge/$V/forge-$V-installer.jar"
"$JAVA_HOME_17_X64/bin/java" -jar installer.jar --installServer > install.log 2>&1 || { tail -20 install.log; exit 1; }
start neoforge "$REAL" "" "sleep 60; echo br; echo 'setblock 0 -60 0 battlerestore:restore_core'; echo 'execute if block 0 -60 0 battlerestore:restore_core run say core is there'; sleep 3; echo stop"
grep -E "Done \(|core is there" neoforge.log | cut -c1-200
grep -q "core is there" neoforge.log || { ok=1; tail -40 neoforge.log | cut -c1-300; }
exit $ok
