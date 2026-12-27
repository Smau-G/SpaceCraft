#!/bin/bash
# servidor.sh <segundos> comandos... : servidor dedicado, comandos por rcon, grava log-servidor.txt
cd ~/teste/jogo; setsid timeout 280 gradle --no-daemon --console=plain runServer > ../log-servidor.txt 2>&1 & S=$!
for k in $(seq 100); do grep -q 'RCON running' ~/teste/log-servidor.txt && break; kill -0 $S 2>/dev/null || break; sleep 2; done; sleep 1; grep -q "RCON running" ~/teste/log-servidor.txt || { echo servidor nao abriu; exit; }
python3 ~/teste/rcon.py "$@"; 
wait $S; echo servidor saiu $?
