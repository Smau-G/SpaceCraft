#!/bin/bash
# Compila so o core e roda a previa: tools/preview.sh map moon 0 0 1536 768 4 /tmp/x.png ; view <corpo> x alturaSobreOChao z yaw pitch fov alcance saida ; scan <corpo>
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")/.." || exit 1
G=$(find ~/.gradle/caches -name "gson-2.10*.jar" | grep -v sources | head -1); J=$(find ~/.gradle/caches -name "joml-1*.jar" | grep -v sources | head -1)
O=build/preview; mkdir -p $O
if [ -z "$(ls $O 2>/dev/null)" ] || [ -n "$(find src/main/java/dev/spacecraft/core tools/Preview.java -newer $O/ok 2>/dev/null)" ]; then
  javac -nowarn -d $O -cp "$G:$J" $(find src/main/java/dev/spacecraft/core -name "*.java") tools/Preview.java && touch $O/ok || exit 1
fi
java -Djava.awt.headless=true -cp "$O:src/main/resources:$G:$J" Preview "$@"
