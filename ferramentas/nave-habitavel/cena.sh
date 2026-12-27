#!/bin/bash
# cena.sh nome [segundos]
cd /home/user/spacecraft; rm -rf run/saves/cena run/screenshots
export LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
timeout ${2:-500} xvfb-run -a -s "-screen 0 1280x720x24" gradle $GOFF runClient -Pcena=$1 > /tmp/cena.log 2>&1
echo "fim $?" >> /tmp/cena.log
