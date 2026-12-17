#!/bin/bash
# For each simple class name, find it in the Minecraft / loader / API jars and print its signatures.
HERE=$(cd "$(dirname "$0")" && pwd)
mapfile -t JARS < <(find ~/.gradle .gradle build -name '*.jar' 2>/dev/null | grep -Ei 'minecraft|forge|fabric' | grep -Ev 'sources|javadoc|gradle-plugin|loom|moddev|intermediary' )
for j in "${JARS[@]}"; do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' | sed "s#^#$j|#"; done > /tmp/idx.txt
wc -l /tmp/idx.txt
while read -r C; do
  [ -z "$C" ] && continue
  grep -E "/$C\.class$" /tmp/idx.txt | grep -E '\|(net/minecraft|net/fabricmc|net/minecraftforge|com/mojang)/' | sort -t'|' -k2,2 -u | head -3 | while IFS='|' read -r J P; do
    echo "=== $P"
    javap -protected -cp "$J" "${P%.class}" 2>/dev/null | grep -v '^Compiled' | sed -E 's/java\.(lang|util)\.//g; s/net\.minecraft\.//g'
  done
done < "$HERE/classes.txt"
echo "=== DONE"
