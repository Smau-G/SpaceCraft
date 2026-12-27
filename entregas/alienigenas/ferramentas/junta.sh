#!/bin/bash
# junta.sh "a b c" saida : empilha folhas
cd /tmp/v; python3 - "$1" "$2" <<'P'
import sys
from PIL import Image
I=[Image.open(n+'.jpg') for n in sys.argv[1].split()]
o=Image.new('RGB',(max(i.width for i in I),sum(i.height for i in I))); y=0
for i in I: o.paste(i,(0,y)); y+=i.height
o.save(sys.argv[2])
P
