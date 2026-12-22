#!/bin/bash
# Compile the generator, its tests and the renderer into /tmp. Run once per session, and again after every code change.
set -e
cd "$(dirname "$0")/.."; mkdir -p /tmp/cc /tmp/ct
javac -d /tmp/cc --release 17 src/main/java/com/henima/amancity/core/*.java
javac -cp /tmp/cc -d /tmp/ct test/*.java
[ -x /tmp/vox ] && [ /tmp/vox -nt test/vox.c ] || gcc -O3 -march=native -ffast-math test/vox.c -o /tmp/vox -lm -lpthread
