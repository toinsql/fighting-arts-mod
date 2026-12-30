#!/usr/bin/env bash
# Keep the game clock even when llvmpipe skips a frame.
set -eu
frames=$(mktemp -d)
trap 'rm -rf "$frames"' EXIT
last=
for tick in {85..225}; do
    file="$PWD/run/qa/screenshots/focus-$tick.png"
    if [[ -f "$file" ]]; then last=$file; fi
    if [[ -n "$last" ]]; then ln -s "$last" "$frames/$tick.png"; fi
done
ffmpeg -loglevel error -framerate 20 -start_number 85 -start_number_range 141 -i "$frames/%d.png" \
    -vf 'pad=ceil(iw/2)*2:ceil(ih/2)*2' -c:v libx264 -pix_fmt yuv420p -crf 16 -movflags +faststart out/highwood.mp4
