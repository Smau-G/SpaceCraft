#!/bin/bash
# game.sh cena [fotos]   -> log em /tmp/run.log
cd /home/user/spacecraft
SPACECRAFT_FOTOS=$2 timeout 1500 xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Pcena=$1 --console=plain > /tmp/run.log 2>&1
echo fim; grep -E "error:|BUILD|RIFT" /tmp/run.log | head -40
