from PIL import Image,ImageDraw
import sys
n=sys.argv[1:]; W=8; im=Image.new('RGB',(W*150,170*((len(n)+W-1)//W)),(60,60,60)); d=ImageDraw.Draw(im)
for i,k in enumerate(n):
    t=Image.open('/home/user/lab/cr/assets/create/textures/block/'+k+'.png').convert('RGBA'); t=t.crop((0,0,min(t.width,32),min(t.height,32))); s=128//max(t.size); t=t.resize((t.width*s,t.height*s),0)
    im.paste(t,(i%W*150+5,i//W*170+5),t); d.text((i%W*150+5,i//W*170+138),k[-22:])
im.save('/home/user/lab/con.png')
