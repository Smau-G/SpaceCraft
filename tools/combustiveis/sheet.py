import sys
from PIL import Image,ImageDraw
B='/root/cr/assets/create/textures/block/'
names=sys.argv[2:]; S=4
ims=[(n,Image.open(B+n+'.png').convert('RGBA')) for n in names]
W=1500;x=y=6;row=0;out=Image.new('RGB',(W,1500),(70,90,120));d=ImageDraw.Draw(out)
for n,i in ims:
    i=i.crop((0,0,i.width,min(i.height,128))); s=S if i.width<=64 else 2
    i=i.resize((i.width*s,i.height*s),0)
    w=max(i.width,len(n)*6)
    if x+w>W: x=6;y+=row+20;row=0
    d.text((x,y),n,fill='white'); out.paste(i,(x,y+12),i); x+=w+10; row=max(row,i.height)
out.crop((0,0,W,y+row+20)).save(sys.argv[1])
