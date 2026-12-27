"""mundo_foto.py [world...]: register + one scene per world (ground, wall of every rock, ores, vanilla stone/iron/grass on the right) -> /tmp/mug.png"""
from mundo import *
import mundo2
from random import Random
import subprocess
ws=sys.argv[1:] or list(W)
p='/home/user/art/registry.json'; R=json.load(open(p)); have={b['id'] for b in R['blocks']}; n=0
for w in ws:
    for k in out(w):
        if k.startswith('mars_buried'): k='mars_buried_ice'
        if k.startswith('mars_sandstone'): k='mars_sandstone'
        if k not in have: R['blocks'].append(dict(id=k,type='block')); have.add(k); n+=1
json.dump(R,open(p,'w'),indent=1); print('novos',n)
if n: subprocess.run(['bash','restart.sh'],stdout=subprocess.DEVNULL)
S=[]; X=13000; Z=600
for wi,w in enumerate(ws):
    ks=[k for k in W[w]() if not any(t in k for t in('polished','bricks','sandstone','buried_ice_','cut_','chisel'))]
    g=[k for k in ks if not k.endswith('_ore') and k not in('helium3_regolith','lunar_glass')]; o=[ALIAS.get(k,k) for k in ks if k not in g]; x0=X+wi*40
    c=[f'fill {x0-8} -61 {Z-4} {x0+18} -48 {Z+14} air',f'fill {x0-8} -61 {Z-4} {x0+18} -61 {Z+14} spacecraft:{g[0]}']; wd=max(3,20//len(g))
    for i,k in enumerate(g): a=x0-6+i*wd; c+=[f'fill {a} -60 {Z+6} {a+wd-1} -54 {Z+8} spacecraft:{k}',f'fill {a} -61 {Z+1} {a+wd-1} -61 {Z+5} spacecraft:{k}']
    for i,k in enumerate(o):
        for dx,dy in((0,0),(1,0),(0,1)): c.append(f'setblock {x0-6+i*3+dx} {-60+dy} {Z+4} spacecraft:{k}')
    c+=[f'setblock {x0-8} -60 {Z+3} stone',f'setblock {x0-8} -59 {Z+3} iron_ore',f'setblock {x0-7} -60 {Z+2} grass_block']
    S+=[dict(name='w0',commands=[f'tp @a {x0+4} -50 {Z}'],pos=[x0+4,-52,Z],look=[x0+4,-59,Z+4],fov=70,wait=50),dict(name='w_'+w,commands=c,pos=[x0+4.5,-56.2,Z-4.5],look=[x0+4.5,-58,Z+6],fov=80,wait=70)]
json.dump({'commands':['effect clear @a','time set 5000'],'shots':S},open('/tmp/mu.json','w'))
print(subprocess.run(['python3','shoot.py','/tmp/mu.json'],capture_output=True,text=True).stdout[:8])
subprocess.run('cd ../shots; montage '+' '.join(f'w_{w}.png' for w in ws)+' -tile 2x -geometry 1000x562+3+3 /tmp/mug.png',shell=True)
