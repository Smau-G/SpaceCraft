#!/bin/bash
# entrega_bicho.sh id... : java + json + textures to the shared folder, after compiling the classes
set -e; cd /home/user/art/tools; rm -rf /tmp/javaout; python3 to_java.py /tmp/javaout "$@" >/dev/null
S=/tmp/javaout/dev/spacecraft/client/model; cp $S/*.java /home/user/harness/src/main/java/dev/spacecraft/client/model/
(cd /home/user/harness; timeout 250 gradle compileJava -q --console=plain >/tmp/gj.log 2>&1) || { grep error /tmp/gj.log; exit 1; }
D=/mnt/project-files/spacecraft/entregas/texturas; cp $S/*.java $D/java/dev/spacecraft/client/model/
cd ../resources/assets/spacecraft; for i in "$@"; do [ -f textures/entity/${i}_glow.png ] || python3 -c "from PIL import Image;a=Image.open('textures/entity/$i.png');Image.new('RGBA',a.size).save('textures/entity/${i}_glow.png')"; cp art_models/$i.json $D/assets/spacecraft/art_models/; cp textures/entity/$i*.png $D/assets/spacecraft/textures/entity/; done
tar czf /tmp/estudio.tgz -C /home/user --exclude=harness/run --exclude=harness/build --exclude=harness/.gradle --exclude=art/shots art harness; cp /tmp/estudio.tgz $D/ferramentas/; echo entregue "$@"
