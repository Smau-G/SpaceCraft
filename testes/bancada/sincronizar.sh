#!/bin/sh
# traz a fonte e as entregas atuais para o ambiente de teste
set -e
cd ~/teste
rm -rf jogo/src/main jogo/src/entregas; mkdir -p jogo/src/entregas
cp -r /mnt/project-files/spacecraft/fonte/src/main jogo/src/main
cp -r /mnt/project-files/spacecraft/entregas/texturas/assets jogo/src/entregas/assets
rm -rf jogo/src/modelos; mkdir -p jogo/src/modelos; cp -r /mnt/project-files/spacecraft/entregas/texturas/java/. jogo/src/modelos/
# classes que a fonte ja tem ganham da entrega
(cd jogo/src/modelos && find . -name '*.java') | while read f; do [ -e "jogo/src/main/java/$f" ] && rm "jogo/src/modelos/$f"; done; true
sh ~/teste/ajuste.sh
