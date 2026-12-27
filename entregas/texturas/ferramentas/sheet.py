"""sheet.py OUT.png SCALE COLS TILE file... : nearest-neighbour contact sheet, each texture tiled TILExTILE, name below."""
import sys
from PIL import Image, ImageDraw
out,scale,cols,tile=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]),int(sys.argv[4]); fs=sys.argv[5:]
ims=[Image.open(f).convert('RGBA') for f in fs]
w=max(i.width for i in ims)*tile*scale+8; h=max(i.height for i in ims)*tile*scale+20
rows=-(-len(ims)//cols); S=Image.new('RGBA',(cols*w,rows*h),(60,62,70,255)); d=ImageDraw.Draw(S)
for n,(f,i) in enumerate(zip(fs,ims)):
    x,y=n%cols*w+4,n//cols*h+4; t=Image.new('RGBA',(i.width*tile,i.height*tile))
    for a in range(tile):
        for b in range(tile): t.paste(i,(a*i.width,b*i.height))
    t=t.resize((t.width*scale,t.height*scale),Image.NEAREST); S.paste(t,(x,y),t); d.text((x,y+t.height+2),f.split('/')[-1][:-4],fill='white')
S.convert('RGB').save(out)
