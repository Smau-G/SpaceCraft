#!/bin/bash
# instalar.sh PASTA_DO_MOD : poe o codigo e os recursos dos perigos numa copia do mod
set -e
J=$1/src/main/java/dev/spacecraft; R=$1/src/main/resources; T=/home/user/art/tools
mkdir -p $J/peril; cp -r /home/user/work/peril/java/* $J/
[ -d /home/user/work/peril/provisorio ] && [ ! -f $J/hangar/ShipDamage.java ] && { mkdir -p $J/hangar; cp /home/user/work/peril/provisorio/*.java $J/hangar/; }
grep -q peril.Peril.init $J/SpaceCraft.java || sed -i 's/^\( *\)dev.spacecraft.creature.ModCreatures.init(bus);/&\n\1dev.spacecraft.peril.Peril.init(bus);/' $J/SpaceCraft.java
sh $T/perigo_copiar.sh $R; python3 $T/perigo_dados.py $R
