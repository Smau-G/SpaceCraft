import sys,os
from PIL import Image,ImageDraw
out,c,w=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); fs=sys.argv[4:]; h=w*9//16
im=Image.new('RGB',(w*c,h*((len(fs)+c-1)//c))); d=ImageDraw.Draw(im)
for i,f in enumerate(fs):
    im.paste(Image.open(f).convert('RGB').resize((w,h)),(i%c*w,i//c*h)); d.text((i%c*w+5,i//c*h+5),os.path.basename(f),fill='yellow')
im.save(out,quality=90)
