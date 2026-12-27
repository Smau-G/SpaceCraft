# sheet.sh saida mundo:bpp ... -- vistas...
o=$1; shift; W=(); while [ $# -gt 0 ] && [ "$1" != "--" ]; do W+=($1); shift; done; shift
for q in ${W[@]}; do w=${q%:*}; bash tools/preview.sh map $w 0 0 800 400 ${q#*:} /tmp/t/m_$w.png | tail -1; echo "== $w"; bash tools/preview.sh scan $w 2>&1| tail -9 | grep -v ' ms 1\| ms 0' ; bash tools/preview.sh scan $w 2>&1| tail -1; done
python3 shots.py /tmp/t/v.png "$@"
python3 - $o ${W[@]} <<'P'
import sys
from PIL import Image
o=sys.argv[1];W=[q.split(':')[0] for q in sys.argv[2:]];v=Image.open('/tmp/t/v.png');n=(len(W)+1)//2
im=Image.new('RGB',(1600,400*n+v.height))
for i,w in enumerate(W):im.paste(Image.open(f'/tmp/t/m_{w}.png'),((i%2)*800,(i//2)*400))
im.paste(v,(0,400*n));im=im.resize((1200,im.height*3//4));im.save(o,quality=88)
P
