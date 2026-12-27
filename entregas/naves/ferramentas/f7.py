import sys; sys.path.insert(0,'/home/user/ship/tools')
import shoot,os
from PIL import Image
D='/mnt/project-files/spacecraft/entregas/naves/fotos/'; os.makedirs(D,exist_ok=True)
N=[('beija_flor',13.5,'cannon','none',2.4,1.0),('swallow',18,'laser','missile',2.8,1),('carcara',15,'cannon','missile',2.9,1),('hawk',21,'rail','swarm',4,1),('macaw',35,'cannon','torpedo',5,1),('harpy',52,'rail','torpedo',6.4,1),('uirapuru',24,'laser','missile',3.5,1)]
ims=[]
for i,(n,L,g,p,h,k) in enumerate(N):
    r=max(L,12)*.72; pos=(-r*.78,h*1.1+L*.09,-r*.84)
    c=dict(ship=n,parts=dict(slots=dict(gun=g,pod=p)),pose=dict(gear=1.0,lights=True,canopy=1.0))
    shoot.run('p7_'+n,[c],[(pos,(0,h,-L*.04))],fov=50,wait=20,extra=['kill @e[type=!player]'])
    f=D+f'{i+10}-{n.replace("_","-")}.png'; im=Image.open(f'/home/user/ship/shots/p7_{n}.png').convert('RGB'); im.save(f); ims.append(im.resize((720,405)))
W=Image.new('RGB',(1440,1620))
for i,m in enumerate(ims): W.paste(m,(i%2*720,i//2*405))
W.save('/tmp/w.png')
