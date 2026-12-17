#!/bin/bash
# Runs the self test on a development server: two starts of the same world. Called from one of the version folders.
# Usage: ../test-server.sh [extra gradle arguments]
set -u
rm -rf run/world
mkdir -p run
echo "eula=true" > run/eula.txt
cat > run/server.properties <<P
level-type=minecraft\:flat
generate-structures=false
online-mode=false
spawn-monsters=false
spawn-protection=0
view-distance=6
max-tick-time=-1
pause-when-empty-seconds=0
P
ok=0
for phase in 1 2; do
	timeout 900 ./gradlew runServer -Pselftest=$phase "$@" > /tmp/server-$phase.log 2>&1 < /dev/null
	grep -E "\[selftest\]|battlerestore" /tmp/server-$phase.log | sed -E 's/^.*\[selftest\]/[selftest]/' | cut -c1-1500
	grep -q "RESULT phase $phase: .* 0 failures" /tmp/server-$phase.log || { ok=1; echo "--- phase $phase failed; end of the log:"; grep -vE "\[selftest\]" /tmp/server-$phase.log | tail -60 | cut -c1-400; }
done
exit $ok
