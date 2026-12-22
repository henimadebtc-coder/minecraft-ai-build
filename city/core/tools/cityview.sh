#!/bin/bash
# cityview.sh culture layout R amp seed outprefix  "cam args..."(each quoted)
cd "$(dirname "$0")/../test"; c=$1; l=$2; R=$3; a=$4; s=$5; o=$6; shift 6
mkdir -p /tmp/v; java -Xmx3g -cp /tmp/cc:/tmp/ct TestRun /tmp/v $s force $c $l $R $a 2>&1 | grep -v Picked | grep -vE "^village"; python3 voxprep.py /tmp/v
i=0; for q in "$@"; do /tmp/vox /tmp/v /tmp/q.ppm $q; python3 -c "from PIL import Image;Image.open('/tmp/q.ppm').save('$o$i.png')"; i=$((i+1)); done
