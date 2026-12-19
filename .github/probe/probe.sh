#!/bin/bash
HERE=$(cd "$(dirname "$0")" && pwd)
mapfile -t JARS < <( (find .gradle/loom-cache ~/.gradle/caches/fabric-loom -name 'minecraft-merged*.jar' -o -name '*minecraft-client*.jar' 2>/dev/null; find build/moddev -name '*.jar' 2>/dev/null; find ~/.gradle/caches/modules-2 \( -path '*fabric*api*' -o -path '*minecraftforge*' -o -path '*net.neoforged*' \) -name '*.jar' 2>/dev/null) | grep -Ev 'sources|javadoc|gradle-plugin|installer|moddev-gradle' | sort -u)
printf '%s\n' "${JARS[@]}" | sed 's#.*/##' | head -40
for j in "${JARS[@]}"; do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' | sed "s#^#$j|#"; done > /tmp/idx.txt
wc -l /tmp/idx.txt
while read -r C; do
  [ -z "$C" ] && continue
  grep -E "[/\$]$C\.class$" /tmp/idx.txt | grep -E '\|(net/minecraft|net/fabricmc|net/minecraftforge|com/mojang)/' | sort -t'|' -k2,2 -u | head -4 | while IFS='|' read -r J P; do
    echo "=== $P"
    javap -protected -cp "$J" "${P%.class}" 2>/dev/null | grep -v '^Compiled' | sed -E 's/java\.(lang|util)\.//g; s/net\.minecraft\.//g'
  done
done < "$HERE/classes.txt"
while read -r C M; do
  grep -E "/$C\.class$" /tmp/idx.txt | grep -E '\|net/minecraft/' | sort -t'|' -k2,2 -u | head -1 | while IFS='|' read -r J P; do
    echo "=== BYTECODE $P [$M]"
    javap -c -p -cp "$J" "${P%.class}" 2>/dev/null | awk -v pat="$M" '
      /^  [a-z].*\(.*\).*;$/ || /^  [a-z].*\(.*\) throws/ || /^  (public|private|protected|static|final|abstract|synchronized|[a-zA-Z]).*\);$/ { on = ($0 ~ pat); if (on) print; next }
      on && /invoke|getstatic|getfield|putfield|ifeq|instanceof/ { print }' | sed -E 's/java\.(lang|util)\.//g; s/net\/minecraft\///g; s/net\.minecraft\.//g' | cut -c1-200
  done
done < "$HERE/bytecode.txt"
echo "=== DONE"
