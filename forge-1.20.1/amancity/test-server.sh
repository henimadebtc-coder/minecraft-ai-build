#!/bin/bash
# Runs the self test on real Forge 1.20.1 servers with the jar people download (needs $FORGE and Java 17):
#   city  - no other mod;  guns - the same world with TaCZ;  after - the same world with TaCZ removed;
#   mek - with Mekanism and its Generators: the industrial district, are the reactors real?
#   metro - the metropolis in the overworld; metro-again - loaded from disk; metro-old - as a world of 0.7 would see it;
#   mega - the vertical city (dimension); mega-again - loaded from disk; mega-world - a world of the type amancity:megacity;
#   mega-mek - the works level with Mekanism;
#   guns on a fresh world with an older TaCZ;  town - with Yuushya Townscape, to see which of its block ids do not exist.
set -eu
JAR=$(ls "$PWD"/build/libs/amancity-forge-*.jar | grep -v sources | head -1)
W=${RUNNER_TEMP:-/tmp}/city-server; rm -rf "$W"; mkdir -p "$W/mods" "$W/lib"; cd "$W"
curl --retry 6 --retry-all-errors --retry-delay 10 -fsSLo installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-$FORGE/forge-1.20.1-$FORGE-installer.jar"
java -jar installer.jar --installServer > install.log 2>&1 || { tail -20 install.log; exit 1; }
python3 - <<'P'
import json, urllib.parse, urllib.request
API = "https://api.modrinth.com/v2"
def get(url):
    import io, time
    for i in range(6):
        try: return io.BytesIO(urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "henimadebtc-coder/minecraft-ai-build CI"}), timeout=60).read())
        except OSError as e:
            if i == 5: raise
            print("download again:", e); time.sleep(10 * (i + 1))
def versions(p): return json.load(get(f"{API}/project/{p}/version?" + urllib.parse.urlencode({"game_versions": '["1.20.1"]', "loaders": '["forge"]'})))
def fetch(v, folder):
    import os
    os.makedirs("lib/" + folder, exist_ok=True)
    f = next((f for f in v["files"] if f["primary"]), v["files"][0])
    print(folder + ":", f["filename"], v["version_number"])
    open(f"lib/{folder}/" + f["filename"], "wb").write(get(f["url"]).read())
    for d in v["dependencies"]:
        if d["dependency_type"] == "required" and d["project_id"]:
            fetch(json.load(get(f"{API}/version/{d['version_id']}")) if d.get("version_id") else versions(d["project_id"])[0], folder)
t = versions("timeless-and-classics-zero")
fetch(t[0], "tacz")
old = [v for v in t if v["version_number"].startswith("1.1.6")] or [t[-1]]
fetch(old[0], "tacz-old")
for m in ("mekanism", "mekanism-generators"): fetch(versions(m)[0], "mek")
try: fetch(versions("yuushya-townscape")[0], "yuushya")
except Exception as e: print("no Yuushya:", e)
P
echo "eula=true" > eula.txt
printf 'level-seed=amancity\nonline-mode=false\nview-distance=4\nsimulation-distance=4\nspawn-protection=0\nmax-tick-time=-1\nsync-chunk-writes=false\n' > server.properties
bad=0
phase() { # log name, mode, folder with extra mods
	echo "=== $1"
	rm -rf mods; mkdir mods; cp "$JAR" mods/
	[ -z "$3" ] || cp lib/"$3"/*.jar mods/
	echo "-Xmx5G -Damancity.selftest=$2 -Dfml.queryResult=confirm" > user_jvm_args.txt
	timeout 900 bash run.sh --nogui > "$1.log" 2>&1 < /dev/null || true
	grep -a "\[selftest\]" "$1.log" | sed -E 's/^.*\[selftest\]/[selftest]/' | cut -c1-2000 || true
	grep -aE "\[amancity\]" "$1.log" | cut -c1-300 | head -5 || true
	if ! grep -aq "\[selftest\] RESULT PASS" "$1.log"; then
		[ "$1" = town ] || bad=1
		echo "--- $1 did not pass; errors and end of log:"
		grep -aiE "exception|error|caused by|^\s+at com\.(henima|tacz)" "$1.log" | grep -v DEBUG | head -50 | cut -c1-300
		tail -25 "$1.log" | cut -c1-300
	fi
}
if [ -n "${HEIGHTS:-}" ]; then phase heights heights ""; ls -la heights*; exit $bad; fi
phase city city ""
phase guns guns tacz
phase after after ""
rm -rf world
phase guns-old-tacz "guns -Damancity.selftest.old=1" tacz-old
rm -rf world
phase mek mek mek
rm -rf world
phase metro metro ""
phase metro-again metro ""
rm -f world/amancity_metropolis.txt
phase metro-old "metro -Damancity.selftest.old=true" ""
rm -rf world
phase metro-mek metro mek
rm -rf world
phase mega mega ""
phase mega-again mega ""
rm -rf world; echo 'level-type=amancity\:megacity' >> server.properties
phase mega-world mega ""
rm -rf world; sed -i '/^level-type/d' server.properties
phase mega-mek mega mek
if [ -d lib/yuushya ]; then rm -rf world; phase town city yuushya; fi
exit $bad
