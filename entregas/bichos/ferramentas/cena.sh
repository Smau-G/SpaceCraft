#!/bin/bash
# uso: cena.sh pasta lista segundos
cd /home/user/mod3; rm -rf $1/screenshots $1/saves/cena
timeout ${3:-240} xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Pdir=$1 -Pcena=bichos:$2 --console=plain > /tmp/$1.log 2>&1
grep "BICHO" /tmp/$1.log > /tmp/$1.b; ls $1/screenshots 2>/dev/null | sed 's/_[0-9]*.png//' | sort | uniq -c
grep -iE "Exception|Couldn't (parse|load)|ERROR\]" /tmp/$1.log | grep -viE "mojang|yggdrasil|sound|openal|session|minecraftservices|Unable to load model" | head -15
for s in ${2//,/ }; do ls $1/screenshots/${s}_*.png >/dev/null 2>&1 && ffmpeg -v error -y -pattern_type glob -i "$1/screenshots/${s}_*.png" -vf "select='not(mod(n,20))',scale=480:-1,tile=4x3" -frames:v 1 /tmp/s_$s.png; done
