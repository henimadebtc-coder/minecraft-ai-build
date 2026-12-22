#!/bin/bash
# show.sh <out.png> <cols> <seed> "<cam/look/fov args>" W H night names...
out=$1; cols=$2; seed=$3; cam=$4; w=$5; h=$6; n=$7; shift 7
mkdir -p /tmp/s && cd "$(dirname "$0")/../test" && java -cp /tmp/cc:/tmp/ct Show /tmp/s $cols $seed "$@" 2>/dev/null && python3 voxprep.py /tmp/s && /tmp/vox /tmp/s /tmp/s.ppm $w $h $cam $n && python3 -c "from PIL import Image;Image.open('/tmp/s.ppm').save('$out')"
