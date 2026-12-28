#!/bin/bash
set -eu
cd "$(dirname "$0")/slova"
for format in 9x16 1x1; do
 ffmpeg -hide_banner -loglevel error -y \
 -loop 1 -framerate 30 -t 3.2 -i "$format"/A01-*.jpg \
 -loop 1 -framerate 30 -t 3.4 -i "$format"/A04-*.jpg \
 -loop 1 -framerate 30 -t 3.4 -i "$format"/A03-*.jpg \
 -loop 1 -framerate 30 -t 3.2 -i "$format"/A06-*.jpg \
 -filter_complex "[0:v][1:v]xfade=transition=fade:duration=0.4:offset=2.8[a];[a][2:v]xfade=transition=fade:duration=0.4:offset=5.8[b];[b][3:v]xfade=transition=fade:duration=0.4:offset=8.8,format=yuv420p[v]" \
 -map '[v]' -an -t 12 -c:v libx264 -preset fast -crf 16 -movflags +faststart "video/slova-12s-$format.mp4"
done
