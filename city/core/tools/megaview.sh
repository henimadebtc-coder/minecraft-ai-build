#!/bin/bash
# megaview.sh out.png seed "x0 z0 x1 z1 y0 y1 step" W H "camx camy camz lookx looky lookz fov" [1 = night]   (camera in voxels inside the box)
cd "$(dirname "$0")/../test" && java -Xmx3g -cp /tmp/cc:/tmp/ct MegaRun view /tmp/m $2 $3 2>/dev/null; MEK=1 python3 voxprep.py /tmp/m | tail -1; /tmp/vox /tmp/m /tmp/m.ppm $4 $5 $6 ${7:-0} && python3 -c "import sys;from PIL import Image;Image.open('/tmp/m.ppm').save(sys.argv[1])" "$1"
