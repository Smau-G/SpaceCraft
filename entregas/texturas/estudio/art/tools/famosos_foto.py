"""register the famous worlds and shoot a wall + floor scene of each -> /tmp/fa.jpg"""
from mundo4 import *
import subprocess
ws=sys.argv[1:] or FAM; p='/home/user/art/registry.json'; R=json.load(open(p)); have={b['id'] for b in R['blocks']}; n=0; K={}
for w in ws:
    K[w]=out3(w)
    for k in K[w]:
        if k not in have: R['blocks'].append(dict(id=k,type='pillar') if k in LG else dict(id=k,type='block',solid=False,render='cutout') if k in LV else dict(id=k,type='glass',render='translucent') if k in TRL else dict(id=k,type='block')); n+=1
json.dump(R,open(p,'w'),indent=1); print('novos',n)
if n: print(subprocess.run(['bash','restart.sh'],capture_output=True,text=True).stdout[-200:])
X=20000; Z=600; S=[]
for wi,w in enumerate(ws):
    ks=K[w]; host={b['block'] for b in json.load(open(f'/mnt/project-files/universo/mundos/{w}.json'))['ores']}; o=[k for k in ks if k in host]; g=[k for k in ks if k not in host]; gg=[k for k in g if k in GR] or g[:1]
    x0=X+wi*48; c=[f'fill {x0-12} -61 {Z-6} {x0+20} -46 {Z+14} air',f'fill {x0-12} -61 {Z-6} {x0+20} -61 {Z+14} spacecraft:{gg[0]}']; wd=max(2,24//len(g))
    for i,k in enumerate(g): a=x0-8+i*wd; c+=[f'fill {a} -60 {Z+6} {a+wd-1} -55 {Z+7} spacecraft:{k}',f'fill {a} -61 {Z+2} {a+wd-1} -61 {Z+5} spacecraft:{k}']
    for i,k in enumerate(o):
        for dx,dy in((0,0),(1,0),(0,1)): c.append(f'setblock {x0-6+i*4+dx} {-60+dy} {Z+3} spacecraft:{k}')
    c+=[f'setblock {x0-9} -60 {Z+2} stone',f'setblock {x0-9} -59 {Z+2} iron_ore',f'setblock {x0-10} -60 {Z+2} grass_block']
    S+=[dict(name='w0',commands=[f'tp @a {x0+4} -50 {Z}'],pos=[x0+4,-52,Z],look=[x0+4,-59,Z+4],fov=70,wait=50),dict(name='f_'+w,commands=c,pos=[x0+3.5,-56.6,Z-5],look=[x0+3.5,-58,Z+6],fov=80,wait=70)]
json.dump({'commands':['effect clear @a','time set 5000'],'shots':S},open('/tmp/fa.json','w')); print(subprocess.run(['python3','shoot.py','/tmp/fa.json'],capture_output=True,text=True).stdout[:9])
subprocess.run('cd ../shots; montage '+' '.join(f'f_{w}.png' for w in ws)+' -tile 2x -geometry 900x506+2+2 -quality 88 /tmp/fa.jpg',shell=True)
