#!/bin/bash
# folha.sh nome [colunas x linhas] : folha de quadros de uma cena
cd /home/user/spacecraft/run/screenshots; for n in $1; do c=$(ls | grep -c "^${n}_"); r=${2:-3x3}; k=$(( ${r%x*} * ${r#*x} )); s=$(( (c+k-1)/k )); ffmpeg -y -loglevel error -framerate 20 -i ${n}_%04d.png -vf "select='not(mod(n,$s))',scale=520:-1,tile=$r" -frames:v 1 /tmp/v/$n.jpg; echo $n $c; done
