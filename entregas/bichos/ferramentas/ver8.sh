#!/bin/bash
# ver8.sh saida pasta especies... : cada linha uma especie, 5 momentos
o=$1; d=$2; shift 2; l=$(printf ",v.%s" "$@"); /home/user/cena.sh $d ${l:1} 560
/home/user/fita.sh $o $d "$@"
