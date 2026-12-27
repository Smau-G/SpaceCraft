#!/bin/bash
# folha.sh saida colunas largura img...
o=$1; c=$2; w=$3; shift 3
a=(); f=""; n=0; for i in "$@"; do a+=(-i "$i"); f+="[$n:v]scale=$w:-1[s$n];"; n=$((n+1)); done
h=$((w*9/16)); l=""; for ((k=0;k<n;k++)); do f+=""; l+="$((k%c*w))_$((k/c*h))|"; done
s=""; for ((k=0;k<n;k++)); do s+="[s$k]"; done
ffmpeg -y -loglevel error "${a[@]}" -filter_complex "${f}${s}xstack=inputs=$n:layout=${l%|}:fill=black" -frames:v 1 $o
