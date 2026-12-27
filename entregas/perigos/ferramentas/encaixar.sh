#!/bin/bash
# encaixar.sh PASTA_DO_MOD : copia codigo e recursos dos perigos e junta textos, tags e itens de saque sem apagar o que ja existe.
# Pode rodar de novo quantas vezes quiser. Precisa de dev.spacecraft.hangar.ShipDamage (entregas/naves).
set -e
A=$(cd "$(dirname "$0")/.." && pwd); M=$1
cp -r "$A/java/." "$M/src/main/java/dev/spacecraft/"
cp -r "$A/recursos/." "$M/src/main/resources/"
python3 "$A/ferramentas/perigo_dados.py" "$M/src/main/resources"
S=$M/src/main/java/dev/spacecraft/SpaceCraft.java
grep -q peril.Peril.init "$S" || sed -i 's/^\( *\)dev.spacecraft.creature.ModCreatures.init(bus);/&\n\1dev.spacecraft.peril.Peril.init(bus);/' "$S"
