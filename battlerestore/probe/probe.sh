#!/bin/bash
# For each simple class name, find it in the Minecraft / loader / API jars and print its signatures.
HERE=$(cd "$(dirname "$0")" && pwd)
mapfile -t JARS < <( (find .gradle/loom-cache -name 'minecraft-merged*.jar'; find build/moddev/artifacts -name 'forge-*-merged.jar'; [ -d .gradle/loom-cache ] && find ~/.gradle/caches/modules-2 -path '*fabric*api*' -name '*.jar') 2>/dev/null | grep -Ev 'sources|javadoc')
for j in "${JARS[@]}"; do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' | sed "s#^#$j|#"; done > /tmp/idx.txt
wc -l /tmp/idx.txt
while read -r C; do
  [ -z "$C" ] && continue
  grep -E "/$C\.class$" /tmp/idx.txt | grep -E '\|(net/minecraft|net/fabricmc|net/minecraftforge|com/mojang)/' | sort -t'|' -k2,2 -u | head -2 | while IFS='|' read -r J P; do
    echo "=== $P"
    javap -protected -cp "$J" "${P%.class}" 2>/dev/null | grep -v '^Compiled' | sed -E 's/java\.(lang|util)\.//g; s/net\.minecraft\.//g'
  done
done < "$HERE/classes.txt"
echo "=== DONE"
