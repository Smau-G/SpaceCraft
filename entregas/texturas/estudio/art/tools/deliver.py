"""deliver.py : copy finished items/machines to the shared folder, renaming to the catalogue ids."""
import os, shutil, re, sys
R='/home/user/art/resources/assets/spacecraft/'; D='/mnt/project-files/spacecraft/entregas/texturas/assets/spacecraft/'
AL={'oxygen_generator':'oxygen_distributor','electric_furnace':'arc_furnace','ship_assembler':'vehicle_assembler','ship_hull':'hull_plating','ship_hull_panel':'hull_panel'}
SKIP=('ship_pardal','navigation_computer','solar_generator','zz_')
def ren(s):
    for a in sorted(AL,key=len,reverse=True): s=re.sub(r'\b'+a+r'(?=$|\b|_(?!panel)|_)',AL[a],s) if a!='ship_hull' else re.sub(r'\bship_hull(?!_panel)',AL[a],s)
    return s
n=0; import json as _j; ST='/home/user/art/.entregue.json'; SE=_j.load(open(ST)) if os.path.exists(ST) else {}; import hashlib   # skip what already went out unchanged
for sub in('textures/block','textures/item','models/block','models/item','blockstates','textures/models/armor'):
    os.makedirs(D+sub,exist_ok=True)
    for f in os.listdir(R+sub):
        b=f.split('.')[0]
        if any(b.startswith(x) for x in SKIP): continue
        g=ren(b)+f[len(b):]; src=open(R+sub+'/'+f,'rb').read()
        if f.endswith('.json'): src=ren(src.decode()).encode()
        p=D+sub+'/'+g; h=hashlib.md5(src).hexdigest()
        if SE.get(p)==h: continue
        SE[p]=h
        if not os.path.exists(p) or open(p,'rb').read()!=src: open(p,'wb').write(src); n+=1
print('copiados',n)

_j.dump(SE,open(ST,'w'))
