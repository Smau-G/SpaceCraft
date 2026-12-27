import sys; sys.path.insert(0,'/home/user/ship/tools')
import shoot
n=sys.argv[1]; k=float(sys.argv[2]) if len(sys.argv)>2 else 1
P=dict(paint=dict(hull='gray',stripe='navy',detail='white',light='cyan')) if n=='carcara' else {}
g=dict(ship=n,parts=P,pose=dict(gear=1.0,lights=True,canopy=1.0)); f=dict(ship=n,parts=P,pose=dict(gear=0.0,main=1.0,air=1.0,lights=True,canopy=1.0),y=12)
V=lambda *v:[(tuple(q*k for q in p),tuple(q*k for q in l)) for p,l in v]
shoot.run('v1',[g],V(((-9,4.5,-12),(0,2.2,-.5)),((13,3,1),(0,2.4,0)),((8,6,12),(0,2.4,0)),((0,15,3),(0,2,0)),((-3.4,3.6,-8),(0,2.8,-3)),((0,2,-14),(0,2.6,0))),fov=60,extra=['kill @e[type=!player]'])
shoot.run('v2',[f],V(((-8,-4,-10),(0,2.2,0)),((9,4,11),(0,2.4,0))),fov=60)
from PIL import Image
a=Image.open('/home/user/ship/shots/v1.png'); b=Image.open('/home/user/ship/shots/v2.png').resize((1920,540)); o=Image.new('RGB',(1920,a.height+540)); o.paste(a,(0,0)); o.paste(b,(0,a.height)); o.save('/tmp/w.png')
