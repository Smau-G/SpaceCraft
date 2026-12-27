import sys; sys.path.insert(0,'/tmp'); 
from a3 import *
cam=dict(pos=[0,-46,34],look=[0,-42,0],fov=70)
def duelo(n,a,b,secs,times,vel=(3,3),**k):
    play(n,[dict(commands=['execute in minecraft:overworld run tp @a 0 -50 34 180 0'],wait=60),dict(do=[f'drone {a[0]} 1;-24;0 -44 {vel[0]} {a[1]} {a[2]}',f'drone {b[0]} 1;24;-6 -42 {vel[1]} {b[1]} {b[2]}'],wait=6),{**cam,**k,'do':['film '+n],'wait':int(secs*20),'name':n+'_x'},dict(do=['cut'],wait=2)],first=K)
    return cena(n,times,crop='scale=640:360')
o=[duelo('d1',('hawk','swarm','{}'),('carcara','-','{}'),6,[.6,1,1.2,1.4,1.7,2]),duelo('d2',('uirapuru','torpedo','{slots:{wings:"delta"},paint:{hull:"teal",stripe:"white",detail:"copper",light:"green",pattern:"marajoara"}}'),('swallow','-','{}'),6,[.5,.8,.9,1,1.1,1.25,1.4,1.7,2.4]),duelo('d3',('harpy','laser','{}'),('macaw','tesla','{}'),6,[.3,.6,1,1.5,2,2.5])]
W=Image.new('RGB',(1920,sum(x.height for x in o))); y=0
for x in o: W.paste(x,(0,y)); y+=x.height
W.resize((1500,W.height*1500//1920)).save('/tmp/w.png')
