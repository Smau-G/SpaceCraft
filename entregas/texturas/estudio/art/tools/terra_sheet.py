import json,sys
from PIL import Image,ImageDraw
fs=[f for f in json.load(open('/tmp/terra_made.json')) if f.endswith('.png')]
import re
pat=sys.argv[1]; out=sys.argv[2]; W=int(sys.argv[3]) if len(sys.argv)>3 else 6
fs=[f for f in fs if re.search(pat,f.split('/')[-1])]
S=Image.new('RGB',(W*262,-(-len(fs)//W)*274),(40,40,46)); d=ImageDraw.Draw(S)
for n,f in enumerate(fs):
    i=Image.open(f).convert('RGBA').crop((0,0,16,16)); t=Image.new('RGBA',(32,32))
    for a in(0,16):
        for b in(0,16): t.paste(i,(a,b))
    t=t.resize((256,256),0); x,y=n%W*262,n//W*274; S.paste(t,(x,y),t); d.text((x+2,y+258),f.split('/')[-1][:-4],fill='white')
S.save(out)
