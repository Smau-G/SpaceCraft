#!/bin/bash
# uso: fila.sh <pasta> <cena> [cena...]  roda em ordem no commit atual; log em /tmp/c-<cena>.log; mata o proprio jogo se ele cair na tela de erro
D=$1; shift
exec 9>$D.trava; flock 9
H=$(git -C /home/user/spacecraft rev-parse HEAD); git -C $D reset -q --hard $H
rm -f $D/fim
for c in "$@"; do
  L=/tmp/c-${c//:/_}.log; : > $L
  setsid /home/user/cena.sh $D $c > $L 2>&1 9>&- & P=$!
  while kill -0 $P 2>/dev/null; do sleep 3; if grep -q "Preparing crash report\|Crash report saved" $L; then sleep 2; J=$(pgrep -f "DevLaunch.*|modFolders=.*$D/build" | tr '\n' ' '); for j in $J; do grep -qz "$D" /proc/$j/cmdline && kill $j; done; sleep 2; kill -- -$P 2>/dev/null; fi; done
done
touch $D/fim
