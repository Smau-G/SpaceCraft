#!/bin/bash
# rodar.sh <roteiro> : abre o jogo; desiste se ficar 75 s sem avancar
pgrep -f "Xvfb :77" >/dev/null || { rm -f /tmp/.X77-lock; setsid Xvfb :77 -screen 0 1280x720x24 +extension GLX >/dev/null 2>&1 & sleep 2; }
cd ~/teste/${PASTA:-jogo}; export DISPLAY=:77 LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null
N=${1//:/_}; L=~/teste/log-$N.txt; : > $L; if [ -f ~/teste/roteiros/$1.txt ]; then ARGS="-Proteiro=$HOME/teste/roteiros/$1.txt"; else ARGS="-Pcena=$1"; fi
setsid gradle --no-daemon --console=plain runClient $ARGS $EXTRA > $L 2>&1 & P=$!
while kill -0 $P 2>/dev/null; do sleep 2
 if [ $(( $(date +%s) - $(stat -c %Y $L) )) -gt ${ESPERA:-75} ]; then echo "[TESTE] TRAVADO" >> $L; kill -- -$P; break; fi
done
