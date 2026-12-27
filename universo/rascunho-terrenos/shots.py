import subprocess,sys
from PIL import Image,ImageDraw
# uso: shots.py saida "mundo marca up yaw pitch [dx dz] [alcance]" ...
out=sys.argv[1];ims=[]
marks={}
for a in sys.argv[2:]:
    w,m,up,yaw,pitch,*r=a.split()
    if w not in marks:
        marks[w]={}
        for l in subprocess.run(['bash','tools/preview.sh','marks',w],capture_output=True,text=True).stdout.splitlines():
            k,v=l.split(' ',1);marks[w][k]=[float(x) for x in v[1:v.index(']')].split(',')]
    if m not in marks[w]: print('sem',w,m,list(marks[w]));continue
    x,z=marks[w][m][:2];dx,dz=(float(r[0]),float(r[1])) if len(r)>1 else (0,0);rg=r[2] if len(r)>2 else '420'
    f=f'/tmp/t/s{len(ims)}.png'
    p=subprocess.run(['bash','tools/preview.sh','view',w,str(x+dx),up,str(z+dz),yaw,pitch,'75',rg,f],capture_output=True,text=True)
    if p.returncode:print(p.stderr[-300:]);continue
    im=Image.open(f).resize((800,451));ImageDraw.Draw(im).text((6,4),a,fill=(255,255,255));ims.append(im.copy())
n=(len(ims)+1)//2;o=Image.new('RGB',(1600,451*n))
for i,im in enumerate(ims):o.paste(im,((i%2)*800,(i//2)*451))
o.save(out)
