#!/bin/bash
# monta entregas/buracos: arquivos novos inteiros + um patch para os que ja existiam na fonte de base
B=/home/user/base; M=/home/user/mod; D=/mnt/project-files/spacecraft/entregas/buracos
rm -rf /tmp/ent; mkdir -p /tmp/ent/novos
cd $M; diff -rqN $B/src src | awk '{print $4}' > /tmp/mud.txt
while read f; do [ -f $B/$f ] || { mkdir -p /tmp/ent/novos/$(dirname $f); cp $f /tmp/ent/novos/$f; }; done < /tmp/mud.txt
( cd /home/user; for f in $(cat /tmp/mud.txt); do [ -f base/$f ] && diff -u base/$f mod/$f | sed "1s#--- base/#--- a/#;2s#+++ mod/#+++ b/#"; done ) > /tmp/ent/mudancas.patch
mkdir -p $D; rm -rf $D/novos; cp -r /tmp/ent/* $D/; find $D/novos -type f | wc -l; grep -c '^+++' $D/mudancas.patch
