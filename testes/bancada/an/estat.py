import json,glob,os,collections
from PIL import Image
import numpy as np
A='/mnt/project-files/spacecraft/entregas/texturas/assets/spacecraft/'
tex={os.path.basename(f)[:-4]:f for f in glob.glob(A+'textures/block/*.png')}
van=lambda n:0
print('nome tam cores faixa viz emenda% info')
arr={}
for n,f in sorted(tex.items()):
    im=Image.open(f); info=list(im.info); a=np.asarray(im.convert('RGBA')).astype(int); arr[n]=a
    fr=a[:16]; L=(fr[...,:3]*[.299,.587,.114]).sum(-1)
    c=len({tuple(p) for p in fr.reshape(-1,4)})
    viz=(np.abs(np.diff(L,axis=0)).mean()+np.abs(np.diff(L,axis=1)).mean())/2
    em=(np.abs(L[0]-L[-1]).mean()+np.abs(L[:,0]-L[:,-1]).mean())/2
    al=set(np.unique(fr[...,3]))
    print(f'{n:28}{im.size} {c:3} {np.percentile(L,95)-np.percentile(L,5):5.0f} {viz:5.1f} {em/viz:5.2f} luz={L[:8,:8].mean()-L[8:,8:].mean():+.0f} alfa={al if al!={255} else ""}', info if info else '')
# recolor: mesmo desenho
ks=list(arr); 
def pat(a):
    L=(a[:16,:,:3]*[.299,.587,.114]).sum(-1); L=L-L.mean(); return L/ (np.linalg.norm(L)+1e-9)
for i,x in enumerate(ks):
    for y in ks[i+1:]:
        s=abs((pat(arr[x])*pat(arr[y])).sum())
        if s>.8: print('PARECIDAS',x,y,round(s,2))
used=set()
def ref(o):
    if isinstance(o,dict):
        for k,v in o.items():
            if k=='textures': used.update(str(t).split('/')[-1] for t in v.values())
            elif k in('model','parent') and v.startswith('spacecraft:') and not os.path.exists(A+'models/'+v[11:]+'.json'): print('MODELO FALTA',v)
            ref(v)
    elif isinstance(o,list): [ref(v) for v in o]
for f in glob.glob(A+'**/*.json',recursive=True): ref(json.load(open(f)))
print('textura citada sem existir',[u for u in used if u not in tex and not u.startswith('#')]); print('nao usada',set(tex)-used)
bs={os.path.basename(f)[:-5] for f in glob.glob(A+'blockstates/*.json')}
for w in('moon','mars'):
    d=json.load(open(f'/mnt/project-files/universo/mundos/{w}.json'))
    ids=[]
    for k in('blocks','ores','plants'):
        for b in d.get(k,[]) or []: ids.append((b.get('id'),b.get('family'))) if isinstance(b,dict) else ids.append((b,None))
    print(w,'faltam',[i for i in ids if i[0] and i[0].replace('spacecraft:','') not in bs and not i[0].startswith('minecraft')])
