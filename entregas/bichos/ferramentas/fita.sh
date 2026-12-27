#!/bin/bash
# fita.sh saida pasta especies...: monta a folha das cenas v. ja filmadas
o=$1; d=$2; shift 2; a=(); for s in "$@"; do ffmpeg -v error -y -pattern_type glob -i "/home/user/mod3/$d/screenshots/v.${s}_*.png" -vf "select='not(mod(n-8,24))',crop=ih:ih,scale=240:-1,tile=5x1" -frames:v 1 /tmp/v_$s.png </dev/null && a+=(-i /tmp/v_$s.png); done
ffmpeg -v error -y "${a[@]}" -filter_complex vstack=$((${#a[@]}/2)) $o </dev/null
