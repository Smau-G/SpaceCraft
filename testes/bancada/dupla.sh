cd ~/teste/jogoS; setsid timeout 420 gradle --no-daemon --offline --console=plain runServer > ../log-servidor.txt 2>&1 & S=$!
cd ~/teste; for k in $(seq 60); do grep -q 'RCON running' log-servidor.txt && break; sleep 1; done
PASTA=jogo2 EXTRA='-Plarg=854 -Palt=480 -Pnome=Ana' timeout 390 ./rodar.sh ana & 
PASTA=jogoB EXTRA='-Plarg=854 -Palt=480 -Pnome=Beto' timeout 390 ./rodar.sh beto &
python3 dupla.py; wait $S; wait
