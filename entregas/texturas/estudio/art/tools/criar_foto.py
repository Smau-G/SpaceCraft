"""criar_foto.py name:model[+model2][@yrot] ... : puts our machines between Create's own and shoots them from 4 sides -> /tmp/cf.png"""
import json,sys,subprocess
from px import ROOT
V=['andesite_casing','mechanical_press[facing=north]','brass_casing','fluid_tank','millstone','deployer[facing=down]','copper_casing','encased_fan[facing=north]','mechanical_mixer','rotation_speed_controller','item_drain','mechanical_crafter[facing=north]','spout','depot','basin','portable_storage_interface','sequenced_gearshift','steam_engine']
ms=sys.argv[1:]; X,Z=12000,600; n=0; cm=['kill @e[type=!player]',f'fill {X-6} -61 {Z-12} {X+34} -61 {Z+16} minecraft:stone_bricks',f'fill {X-6} -60 {Z-12} {X+34} -54 {Z+16} minecraft:air']
W=int(__import__("os").environ.get('W','9')); vi=0
for i in range(len(ms)*2):
    x=X+(i%W)*2; z=Z+(i//W)*4
    if i%2==0:
        mods=ms[i//2].split('+'); s=f'zz_c{i//2+1}'; json.dump({'multipart':[{'apply':{'model':'spacecraft:block/'+q if ':' not in q else q}} for q in mods]},open(ROOT+f'blockstates/{s}.json','w')); json.dump({'parent':'spacecraft:block/'+mods[0]},open(ROOT+f'models/item/{s}.json','w')); cm.append(f'setblock {x} -60 {z} spacecraft:{s}')
    else: cm.append(f'setblock {x} -60 {z} create:{V[vi%len(V)]}'); vi+=1
L=min(len(ms)*2,W); D=(len(ms)*2-1)//W*4; cx=X+L-1+.5
S=lambda n,cc,p,l,f,w:dict(name=n,commands=cc,pos=p,look=l,fov=f,wait=w)
N=len(ms)*2; sh=[S('cf0',[f'tp @a {cx} -50 {Z}'],[cx,-52,Z],[cx,-59,Z+1],70,50)]; first=True
for k in range(0,len(ms),2):   # one close pair of ours at a time, front then back
    x=X+k*4+2.5; z=Z
    sh+=[S(f'cf{k+1}',cm if first else [],[x+.3,-57.9,z-2.5],[x,-59.6,z+1],72,90 if first else 12),S(f'cf{k+2}',[],[x-1,-57.6,z+3.6],[x,-59.6,z],72,12)]; first=False
json.dump({'commands':['effect clear @a','time set 5000'],'shots':sh},open('/tmp/cf.json','w'))
print(subprocess.run(['python3','shoot.py','/tmp/cf.json'],capture_output=True,text=True).stdout[:200])
subprocess.run('cd ../shots; montage '+' '.join(x['name']+'.png' for x in sh[1:])+' -tile 2x -geometry 1000x562+3+3 /tmp/cf.png',shell=True)

subprocess.run(r"""tail -400 /tmp/mc.log | grep -i 'unable to load model\|missing texture\|blockstate def' | grep -v 'item/zz_c\|zz_v' | tail -4""",shell=True)