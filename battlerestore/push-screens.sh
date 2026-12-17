#!/bin/bash
# Publishes the screenshots of a play-through as <name>/*.jpg on a throw-away branch, so they can be looked at.
set -e
# Only when asked for in the commit message
git log -1 --pretty=%B | grep -q '\[screens\]' || { echo "no [screens] in the commit message"; exit 0; }
NAME=$1
T=$(mktemp -d)
mkdir -p "$T/$NAME"
find . -name '*.png' -path '*screenshots*' -exec sh -c 'convert "$1" -quality 88 "$2/$(basename "$1" .png).jpg"' _ {} "$T/$NAME" \;
ls "$T/$NAME"
cd "$T"
git init -q .
git config user.name github-actions
git config user.email actions@github.com
git remote add origin "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}"
git add -A
git commit -qm "screenshots of $NAME (${GITHUB_SHA::7})"
git push -fq origin "HEAD:refs/heads/battlerestore-screens-$NAME"
