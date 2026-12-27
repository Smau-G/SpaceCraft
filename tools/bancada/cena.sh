#!/bin/bash
# uso: cena.sh <pasta do projeto> <cena>   no maximo 2 jogos abertos ao mesmo tempo na maquina
cd "$1" || exit 1
rm -rf run/saves/cena  # mundo de teste, sempre novo
while :; do for n in 1 2; do exec 9>/tmp/spacecraft-client.$n.lock; if flock -n 9; then
  timeout ${T:-420} env LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5 xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Pcena="$2" --console=plain 9>&-
  exit $?; fi; done; sleep 2; done
