#!/bin/bash
# cena.sh nome1,nome2 : roda as cenas e junta os videos em /tmp/v
cd /home/user/spacecraft; mkdir -p run/config /tmp/v; rm -rf run/saves/cena run/screenshots
[ -f run/options.txt ] || cp /home/user/harness/run/options.txt run/options.txt
timeout ${2:-600} xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Pcena=alien:$1 --console=plain > /tmp/cena.log 2>&1
for n in ${1//,/ }; do ls run/screenshots/${n}_0000.png >/dev/null 2>&1 && ffmpeg -y -loglevel error -framerate 20 -i run/screenshots/${n}_%04d.png -c:v libx264 -preset veryfast -crf 21 -pix_fmt yuv420p -movflags +faststart /tmp/v/$n.mp4; done
echo FIM >> /tmp/cena.log
