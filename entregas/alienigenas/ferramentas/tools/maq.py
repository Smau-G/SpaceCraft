"""SpaceCraft items, metals and machines. python3 maq.py writes textures, models and blockstates."""
from maq_blocks import *
import json
def dump(path,obj):
    p=ROOT+path+'.json'; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(obj,open(p,'w'),separators=(',',':') if 'models/block' in path else (',',': '),indent=None if 'models/block' in path else 1)
S='spacecraft:block/'
for k,im in ITEMS.items():
    save(im,'item/'+k); dump('models/item/'+k,{"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/"+k}})
for k,im in TEX.items(): save(im,'block/'+k)
def itemblock(k): dump('models/item/'+k,{"parent":S+k})
for k in [m+'_block' for m in M]+['raw_'+m+'_block' for m in M]+['machine_casing','ship_hull','ship_hull_panel']:
    dump('models/block/'+k,{"parent":"minecraft:block/cube_all","textures":{"all":S+k}}); dump('blockstates/'+k,{"variants":{"":{"model":S+k}}}); itemblock(k)
k='landing_pad'; dump('models/block/'+k,{"parent":"minecraft:block/cube_bottom_top","textures":{"top":S+k,"side":S+k+'_side',"bottom":S+k+'_bottom'}}); dump('blockstates/'+k,{"variants":{"":{"model":S+k}}}); itemblock(k)
# ---------------------------------------------------------------- model builder: UVs always 1 px = 1 unit
N=dict(n='north',s='south',e='east',w='west',u='up',d='down')
def auto(f,a,b):
    x1,y1,z1=a; x2,y2,z2=b
    return dict(n=[16-x2,16-y2,16-x1,16-y1],s=[x1,16-y2,x2,16-y1],w=[z1,16-y2,z2,16-y1],e=[16-z2,16-y2,16-z1,16-y1],u=[x1,z1,x2,z2],d=[x1,16-z2,x2,16-z1])[f]
def box(a,b,tex,uv={},glow=False,rot=None,shade=True):
    """tex: {'n':'front',...}; faces left out are not drawn. uv: {'n':(u,v)} = top-left corner, size follows the face."""
    F={}
    for f,t in tex.items():
        q=auto(f,a,b)
        if f in uv: u,v=uv[f]; q=[u,v,u+q[2]-q[0],v+q[3]-q[1]]
        assert min(q)>=0 and max(q)<=16,(a,b,f,q)
        c={'uv':q,'texture':'#'+t}
        edge=dict(n=a[2]==0,s=b[2]==16,w=a[0]==0,e=b[0]==16,d=a[1]==0,u=b[1]==16)[f]
        if edge and not rot: c['cullface']=N[f]
        F[N[f]]=c
    el={'from':list(a),'to':list(b),'faces':F}
    if rot: el['rotation']=rot
    if glow: el['shade']=False; el['neoforge_data']={'block_light':15,'sky_light':15,'ambient_occlusion':False}
    return el
def rects(cells):
    cells=set(cells); out=[]
    while cells:
        x,y=min(cells,key=lambda c:(c[1],c[0])); x2=x
        while (x2+1,y) in cells: x2+=1
        y2=y
        while all((i,y2+1) in cells for i in range(x,x2+1)): y2+=1
        for i in range(x,x2+1):
            for j in range(y,y2+1): cells.discard((i,j))
        out.append((x,y,x2+1,y2+1))
    return out
def relief(rec,depth,z,row0,row1,lit,inner='side'):
    """front plate from pixel row row0 to row1 whose rec pixels sit `depth` deeper; they glow when lit."""
    els=[]
    for x,y,X,Y in rects({(i,j) for i in range(16) for j in range(row0,row1)}-rec):
        t={'n':'front','e':'side','w':'side','u':'top','d':'bottom'}
        els.append(box((16-X,16-Y,z),(16-x,16-y,z+depth),t))
    for x,y,X,Y in rects(rec): els.append(box((16-X,16-Y,z+depth),(16-x,16-y,z+depth+.01),{'n':'front'},glow=lit))
    return els
def cube(a,b,north=None,**k):
    t=dict(s='side',e='side',w='side',u='top',d='bottom')
    if north: t['n']=north
    return box(a,b,t,**k)
P_=lambda *f: {c:'parts' for c in f}
def oxygen_generator(lit):
    rec,d=REC['oxygen_generator']
    return [cube((0,0,d),(16,16,16))]+relief(rec,d,0,0,16,lit)
def electric_furnace(lit):
    rec,d=REC['electric_furnace']
    return [cube((0,0,d),(16,16,16))]+relief(rec,d,0,0,16,lit)
def metal_press(lit):
    dark={'e':(0,9),'w':(0,9),'n':(3,9),'d':(0,9)}
    e=[cube((0,0,0),(16,6,16),'front'), box((0,11,0),(16,16,16),dict(n='front',s='side',e='side',w='side',u='top')),
       box((3,11,0),(13,11.01,7),{'d':'parts'},uv=dark), box((3,11,7),(13,11.01,13),{'d':'parts'},uv=dark),
       box((0,6,0),(3,11,16),dict(n='front',w='side',s='side')), box((13,6,0),(16,11,16),dict(n='front',e='side',s='side')),
       box((2.99,6,0),(3,11,13),{'e':'parts'},uv=dark), box((13,6,0),(13.01,11,13),{'w':'parts'},uv=dark),
       box((3,6,13),(13,11,16),{'n':'parts','s':'side'},uv={'n':(3,9)})]
    y=7 if lit else 9; h=11-y; r={f:(1,8-h) for f in 'nsew'}; r['d']=(1,1)
    e.append(box((5,y,3),(11,11,9),P_(*'nsewd'),uv=r))
    if lit: e.append(box((4,6,2),(12,7,10),P_(*'nsewu'),uv={'n':(8,5),'s':(8,5),'e':(8,5),'w':(8,5),'u':(8,0)},glow=True))
    return e
def ship_assembler(lit):
    rec={(x,y) for x in range(2,14) for y in range(6,12)}
    e=[cube((0,0,1),(16,11,16))]+relief(rec,1,0,5,16,lit)
    R={'origin':[12.5,13,12.5],'axis':'y','angle':-45}
    g=lambda v:{f:(0,v) for f in 'nsewud'}
    e+=[box((10,11,10),(15,12,15),P_(*'nsew')|{'u':'parts'},uv=g(8)|{'u':(0,8)}) if 0 else box((10.5,11,10.5),(14.5,12,14.5),P_(*'nsewu'),uv=g(8)),
        box((11.5,12,11.5),(13.5,14,13.5),P_(*'nsew'),uv=g(0)), box((11,14,11),(14,16,14),P_(*'nsewud'),uv=g(4)|{'u':(0,4),'d':(0,4)}),
        box((4,14.5,11.5),(11.2,15.5,13.5),P_(*'nsewud'),uv=g(0),rot=R), box((3,13,11.5),(5,16,13.5),P_(*'nsewud'),uv=g(4),rot=R), box((3.5,12,12),(4.5,13,13),P_(*'nsewd'),uv=g(8),rot=R)]
    if lit: e.append(box((3,11.8,2),(13,11.81,12),{'u':'holo','d':'holo'},uv={'u':(3,6),'d':(3,6)},glow=True))
    return e
def solar_generator(lit):
    R={'origin':[8,12.5,8],'axis':'x','angle':-22.5}
    return [cube((0,0,0),(16,8,16),'front'), box((6,8,6),(10,9,10),P_(*'nsewu'),uv={f:(6,8) for f in 'nsewu'}), box((6.5,9,6.5),(9.5,12.5,9.5),P_(*'nsew'),uv={f:(2,5) for f in 'nsew'}),
        box((0,12.5,0),(16,13.5,16),{'u':'panel','d':'parts','n':'parts','s':'parts','e':'parts','w':'parts'},uv={'d':(0,0),'n':(0,0),'s':(0,0),'e':(0,0),'w':(0,0)},rot=R)]
def navigation_computer(lit):
    rec={(x,y) for x in range(2,14) for y in range(1,9)}
    e=[cube((0,0,0),(16,6,16),'front')]
    e+=[box((0,6,8),(16,16,11),dict(s='side',e='side',w='side',u='top'))]+relief(rec,1,7,0,10,lit)
    e+=[box((2,6,11),(14,12,14),dict(s='side',e='side',w='side',u='bottom')), box((3,12,12),(4,16,13),dict(n='side',s='side',e='side',w='side',u='side'),uv={f:(13,2) for f in 'nsew'}|{'u':(2,11)})]
    return e
EXTRA=dict(metal_press=['parts'],ship_assembler=['parts','holo'],solar_generator=['parts','panel'])
for id in ('oxygen_generator','electric_furnace','metal_press','ship_assembler','solar_generator','navigation_computer'):
    for lit in (False,True):
        t={k:S+id+'_'+k for k in ['side','top','bottom']+EXTRA.get(id,[])}; t['front']=S+id+('_front_on' if lit else '_front'); t['particle']=S+id+'_side'
        dump('models/block/'+id+('_on' if lit else ''),{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":t,"elements":globals()[id](lit)})
    dump('blockstates/'+id,{"variants":{f"facing={f},lit={str(l).lower()}":{"model":S+id+('_on' if l else ''),**({"y":r} if r else {})} for f,r in (('north',0),('east',90),('south',180),('west',270)) for l in (False,True)}})
    itemblock(id)
if __name__=='__main__':
    reg=json.load(open('/home/user/art/registry.json'))['items']; print('faltam',set(reg)-set(ITEMS),'extra',set(ITEMS)-set(reg))
