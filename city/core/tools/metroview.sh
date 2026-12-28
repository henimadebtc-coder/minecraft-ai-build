#!/bin/bash
# metroview.sh out.png seed "x0 z0 x1 z1 y0 y1 step" W H "camx camy camz lookx looky lookz fov" [1 = night]
# picture of the metropolis on real terrain; box relative to its centre, camera in voxels inside the box. KEEP=1: same volume again
cd "$(dirname "$0")/../test"; D=/tmp/m; [ -n "$KEEP" ] || { java -Xmx4g -cp /tmp/cc:/tmp/ct MetroRun view $2 $D $3 2>/dev/null | tail -1; MEK=1 python3 voxprep.py $D | tail -1; }; /tmp/vox $D /tmp/m.ppm $4 $5 $6 ${7:-0} && python3 -c "import sys;from PIL import Image;Image.open('/tmp/m.ppm').save(sys.argv[1])" "$1"
