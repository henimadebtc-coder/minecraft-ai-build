#!/bin/bash
# walk.sh "culture layout R amp seed" ... : how much of each city can be reached on foot, by stairs and lifts
for cfg in "$@"; do set -- $cfg; g=$(java -Xmx3g -cp /tmp/cc:/tmp/ct TestRun /tmp/v $5 force $1 $2 $3 $4 2>/dev/null | tee /tmp/tr.txt | grep -o "G=[0-9]*" | cut -c3-); echo "== $cfg: $(grep -o 'river.*\|no river.*' /tmp/tr.txt | head -1) $(grep ms /tmp/tr.txt)"; timeout 60 java -Xmx3g -cp /tmp/ct Walk /tmp/v 60 56 $g 2>/dev/null; done
