import json,os,math,random
from PIL import Image
import numpy as np
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../../src/main/resources/'); A=R+'assets/spacecraft/'; D=R+'data/spacecraft/'
def w(p,o):
    os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),ensure_ascii=False,indent=1)
C='create:block/'
def auto(f,t,d):
    x0,y0,z0=f; x1,y1,z1=t
    return {'up':[x0,z0,x1,z1],'down':[x0,16-z1,x1,16-z0],'north':[16-x1,16-y1,16-x0,16-y0],'south':[x0,16-y1,x1,16-y0],'west':[z0,16-y1,z1,16-y0],'east':[16-z1,16-y1,16-z0,16-y0]}[d]
DIRS=['down','up','north','south','west','east']
def box(f,t,side,up=None,down=None,glow=False,skip=(),uv=None,rot=None,tint=False):
    faces={}
    for d in DIRS:
        if d in skip: continue
        tx=(up if d=='up' and up else down if d=='down' and down else side)
        if tx is None: continue
        q={'texture':'#'+tx,'uv':(uv or {}).get(d) or auto(f,t,d)}
        k={'down':1,'up':1,'north':2,'south':2,'west':0,'east':0}[d]
        edge={'down':f[1]==0,'up':t[1]==16,'north':f[2]==0,'south':t[2]==16,'west':f[0]==0,'east':t[0]==16}[d]
        if edge: q['cullface']=d
        if tint: q['tintindex']=0
        faces[d]=q
    e={'from':f,'to':t,'faces':faces}
    if glow: e['neoforge_data']={'block_light':15,'sky_light':15}; e['shade']=False
    if rot: e['rotation']=rot
    return e
def slab(y0,y1,side,up,down,a=0,b=16):
    """laje com a moldura inteira: metade de cima da textura em cima, metade de baixo embaixo"""
    m=(y0+y1)/2; h=(y1-y0)/2; o=[]
    for lo,hi,v in ((m,y1,(0,h)),(y0,m,(16-h,16))):
        uv={d:[0,v[0],16,v[1]] for d in ('north','south','west','east')}
        uv['up']=[0,0,16,16]; uv['down']=[0,0,16,16]
        o.append(box([a,lo,a],[b,hi,b],side,up,down,uv=uv,skip=('down',) if hi==y1 else ('up',)))
    return o
def model(id,tex,els,particle,item=True,**kw):
    t={k:v if ':' in v else C+v for k,v in tex.items()}; t['particle']=t[particle]
    w(A+f'models/block/{id}.json',{'parent':'block/block','render_type':'minecraft:cutout_mipped','textures':t,'elements':els,**kw})
    if item: w(A+f'models/item/{id}.json',{'parent':f'spacecraft:block/{id}'})
E='spacecraft:block/rift_ember'
corner=[(0,0),(13,0),(0,13),(13,13)]

# acionador, com a frente para cima
els=slab(0,5,'brass','iron','iron')+slab(11,16,'brass','hole','iron')+[box([2,5,2],[14,11,14],'shadow',skip=('up','down'))]
els+=[box([x,5,z],[x+3,11,z+3],'iron',skip=('up','down')) for x,z in [(.5,.5),(12.5,.5),(.5,12.5),(12.5,12.5)]]
els+=[box([5,6,1.5],[11,10,14.5],'ember',glow=True,skip=('up','down','west','east')),box([1.5,6,5],[14.5,10,11],'ember',glow=True,skip=('up','down','north','south'))]
model('resonance_drive',dict(brass='brass_casing',hole='brass_gearbox',iron='industrial_iron_block',shadow='shadow_steel_casing',ember=E),els,'brass')
w(A+'blockstates/resonance_drive.json',{'variants':{'facing='+f:dict(model='spacecraft:block/resonance_drive',**r) for f,r in dict(up={},down={'x':180},north={'x':90},south={'x':90,'y':180},west={'x':90,'y':270},east={'x':90,'y':90}).items()}})

# bobina
els=slab(0,4,'shadow','shadow','shadow')+slab(12,16,'shadow','shadow','shadow')
els+=[box([x,4,z],[x+3,12,z+3],'shadow',skip=('up','down')) for x,z in corner]
els+=[box([3,4,3],[13,12,13],'ember',glow=True,skip=('up','down'))]
els+=[box([2,y,2],[14,y+1,14],'brass',uv={d:[2,6,14,7] for d in('north','south','west','east')}) for y in (5.5,7.5,9.5)]
model('resonance_coil',dict(shadow='shadow_steel_casing',brass='brass_block',ember=E),els,'shadow')
# pedestal
els=slab(0,4,'brass','brass','brass')+[box([3,4,3],[13,10,13],'shadow',skip=('up','down')),box([4,5,2.5],[12,9,13.5],'ember',glow=True,skip=('up','down','west','east')),box([2.5,5,4],[13.5,9,12],'ember',glow=True,skip=('up','down','north','south'))]
els+=[box([x,4,z],[x+2,10,z+2],'metal',skip=('up','down')) for x,z in [(2,2),(12,2),(2,12),(12,12)]]
els+=slab(10,14,'iron','top','iron',1,15)
els+=[box([x,14,z],[x+3,16,z+3],'metal',uv={d:[1,1,4,3] for d in DIRS}) for x,z in [(1,1),(12,1),(1,12),(12,12)]]
model('heart_pedestal',dict(brass='brass_casing',shadow='shadow_steel_casing',metal='brass_block',iron='industrial_iron_block',top='mechanical_drill_top',ember=E),els,'brass')
# sifao
els=slab(10,16,'brass','hole','iron')+[box([2,5,2],[14,10,14],'shadow',down='iron',skip=('up',))]
els+=[box([5,6,1.6],[11,9,14.4],'ember',glow=True,skip=('up','down','west','east')),box([1.6,6,5],[14.4,9,11],'ember',glow=True,skip=('up','down','north','south'))]
els+=[box([x,0,z],[x+3,10,z+3],'iron',skip=('up',)) for x,z in corner]
els+=[box([5,2,5],[11,5,11],'iron',skip=('up',)),box([6.5,0,6.5],[9.5,2,9.5],'metal',skip=('up',))]
model('world_siphon',dict(brass='brass_casing',hole='brass_gearbox',iron='industrial_iron_block',shadow='shadow_steel_casing',metal='brass_block',ember=E),els,'brass')
# nucleos
def core(id,frame):
    els=[box([4,4,4],[12,12,12],'ember',glow=True)]
    for a in (2,11):
        for b in (2,11):
            els+=[box([a,b,2],[a+3,b+3,14],'f'),box([2,a,b],[14,a+3,b+3],'f'),box([a,2,b],[a+3,14,b+3],'f')]
    els+=[box([1.5,1.5,1.5],[1.5+4,1.5+4,1.5+4],'c')]*0
    for x in (1.5,10.5):
        for y in (1.5,10.5):
            for z in (1.5,10.5): els.append(box([x,y,z],[x+4,y+4,z+4],'c',uv={d:[0,0,4,4] for d in DIRS}))
    model(id,dict(f=frame,c='brass_casing',ember=E),els,'f')
core('cataclysm_incursor','shadow_steel_casing')
els=slab(0,5,'brass','brass','iron')+[box([1.5,5,1.5],[14.5,11,14.5],'rail',skip=('up','down'))]+slab(11,16,'brass','top','iron')
els+=[box([4,16,4],[12,17,12],'metal',uv={d:[2,2,10,3] for d in('north','south','west','east')}),box([5,17,5],[11,17.5,11],'ember',glow=True)]
model('world_displacer',dict(brass='brass_casing',rail='railway_casing_side',iron='industrial_iron_block',top='railway_casing',metal='brass_block',ember=E),els,'brass')
for b in ('resonance_coil','heart_pedestal','world_siphon','cataclysm_incursor','world_displacer'):
    w(A+f'blockstates/{b}.json',{'variants':{'':{'model':'spacecraft:block/'+b}}})
# coracao: mundo rachado dentro de um aro de latao
els=[box([4.06,4.06,4.06],[11.94,11.94,11.94],'ember',glow=True),box([4,4,4],[12,12,12],'crust',tint=True,uv={'up':[0,0,8,8],'down':[8,0,16,8],'north':[0,8,8,16],'south':[8,8,16,16],'west':[8,8,16,16],'east':[0,8,8,16]})]
b=dict(uv={d:[2,2,14,4] for d in('north','south','west','east')}|{d:[2,2,14,4] for d in('up','down')})
els+=[box([2,7,2],[14,9,4],'metal',**b),box([2,7,12],[14,9,14],'metal',**b),box([2,7,4],[4,9,12],'metal',**b),box([12,7,4],[14,9,12],'metal',**b)]
els+=[box([7,12,7],[9,15,9],'dark'),box([7,1,7],[9,4,9],'dark')]
w(A+'models/item/world_heart.json',{'parent':'block/block','render_type':'minecraft:cutout','gui_light':'side','textures':{'ember':E,'crust':'spacecraft:item/world_heart_crust','metal':C+'brass_block','dark':C+'industrial_iron_block','particle':C+'brass_block'},'elements':els,
 'display':{'gui':{'rotation':[30,225,0],'scale':[.78]*3},'ground':{'translation':[0,3,0],'scale':[.4]*3},'fixed':{'scale':[.7]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.4]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.45]*3},'firstperson_lefthand':{'rotation':[0,225,0],'scale':[.45]*3}}})

# texturas proprias
rng=np.random.default_rng(7)
def noise(n,g):  # ruido que se repete nas bordas
    a=rng.random((g,g)); i=np.arange(n)*g/n; i0=i.astype(int); f=i-i0; f=f*f*(3-2*f); i1=(i0+1)%g
    x=a[i0]*(1-f)[:,None]+a[i1]*f[:,None]; return x[:,i0]*(1-f)+x[:,i1]*f
pal=np.array([[54,10,16],[96,18,18],[158,34,20],[212,72,24],[242,132,42],[255,194,92],[255,238,186]],np.uint8)
a,b,c,d=[noise(16,g) for g in (2,4,4,4)]; F=16; im=np.zeros((16*F,16,4),np.uint8)
for k in range(F):
    t=2*math.pi*k/F; m=np.roll(a,k,0)*.55+np.roll(c,-k,1)*.45; n=np.roll(b,-k,0)*.55+np.roll(d,k,1)*.45
    r=np.abs(m-n); v=np.clip(1-r*3.4,0,1)**1.5; q=np.clip((v*7).astype(int),0,6)
    im[k*16:k*16+16,:,:3]=pal[q]; im[k*16:k*16+16,:,3]=255
os.makedirs(A+'textures/block',exist_ok=True); Image.fromarray(im).save(A+'textures/block/rift_ember.png')
w(A+'textures/block/rift_ember.png.mcmeta',{'animation':{'frametime':3,'interpolate':True}})
g=np.array([118,142,166,190,212,232],np.uint8); h=noise(16,4)*.6+noise(16,8)*.4; h=(h-h.min())/np.ptp(h); q=np.clip((h*6).astype(int),0,5)
z=np.zeros((16,16,4),np.uint8); z[...,:3]=g[q][...,None]; z[...,3]=255
def crack(ox,oy,pts):
    for x,y in pts: z[oy+y,ox+x,3]=0
crack(0,0,[(1,2),(2,2),(2,3),(5,1),(5,2),(6,2)]); crack(8,0,[(2,5),(3,5),(4,6),(5,5)])
crack(0,8,[(1,1),(2,2),(2,3),(3,4),(4,4),(5,5),(5,6)]); crack(8,8,[(6,1),(5,2),(4,2),(3,3),(3,4),(2,5),(5,5)])
Image.fromarray(z).save(A+'textures/item/world_heart_crust.png')

# tabelas de queda e etiquetas
B=['cataclysm_incursor','world_displacer','resonance_drive','resonance_coil','heart_pedestal','world_siphon']
for i in B: w(D+f'loot_table/blocks/{i}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'spacecraft:'+i}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
def tag(p):
    f=R+'data/minecraft/tags/block/'+p+'.json'; o=json.load(open(f)) if os.path.exists(f) else {'values':[]}
    for i in B:
        if 'spacecraft:'+i not in o['values']: o['values'].append('spacecraft:'+i)
    json.dump(o,open(f,'w'),indent=2)
tag('mineable/pickaxe'); tag('needs_diamond_tool')

# receitas
S='spacecraft:'
def it(x): return {'tag':x[1:]} if x[0]=='#' else {'item':x if ':' in x else S+x}
def rec(n,o,need=()):
    ids=set()
    def walk(x):
        if isinstance(x,dict):
            for k,v in x.items():
                if k in('item','id') and isinstance(v,str) and v.startswith(S): ids.add(v)
                else: walk(v)
        elif isinstance(x,list): [walk(i) for i in x]
    walk(o); w(D+f'recipe/rift/{n}.json',o); used.update(ids)
used=set()
def mix(n,ins,out,count=1,heat='superheated',kind='create:mixing',fluid=None):
    L=[]; [L.extend([it(k)]*c) for k,c in ins]
    if fluid: L.append({'type':'neoforge:single','amount':fluid[1],'fluid':fluid[0]})
    rec(n,{'type':kind,'heat_requirement':heat,'ingredients':L,'results':[{'id':out,'count':count}]})
def mech(n,pat,key,out,count=1): rec(n,{'type':'create:mechanical_crafting','accept_mirrored':False,'category':'misc','key':{k:it(v) for k,v in key.items()},'pattern':pat,'result':{'id':out if ':' in out else S+out,'count':count},'show_notification':True})
mix('chromatic_compound',[('neutron_matter',1),('event_dust',2),('star_carbon',2),('create:polished_rose_quartz',4)],'create:chromatic_compound')
mix('shadow_steel',[('create:chromatic_compound',1),('event_dust',2),('dark_ice',2),('minecraft:netherite_scrap',1),('raw_osmium',3)],'create:shadow_steel',4)
mix('refined_radiance',[('create:chromatic_compound',1),('solar_plasma',2),('light_thread',2),('minecraft:nether_star',1),('aurora_shard',2)],'create:refined_radiance',4)
for n,a,b,c in (('shadow_steel_casing','create:industrial_iron_block','create:shadow_steel','create:shadow_steel_casing'),('refined_radiance_casing','create:brass_casing','create:refined_radiance','create:refined_radiance_casing')):
    rec(n,{'type':'create:item_application','ingredients':[it(a),it(b)],'results':[{'id':c}]})
mech('resonance_coil',["SRS","WQW","WAW","WQW","SRS"],dict(S='create:shadow_steel',R='create:refined_radiance',W='copper_wire',Q='quantum_circuit',A='antimatter_trace'),'resonance_coil')
mech('resonance_drive',[" SPS ","SMGMS","PGFGP","SMGMS"," SPS "],dict(S='create:shadow_steel_casing',P='superalloy_plate',M='create:precision_mechanism',G='gyroscope',F='fusion_core'),'resonance_drive')
mech('heart_pedestal',["PTP","SCS","PCP","SSS"],dict(P='iridium_alloy_plate',T='echo_glass',S='create:shadow_steel_casing',C='resonance_coil'),'heart_pedestal')
mech('world_siphon',["PPGPP","PCMCP","SCFCS","S O S","S O S"],dict(P='superalloy_plate',G='create:brass_casing',C='resonance_coil',M='create:precision_mechanism',F='restless_core',S='create:shadow_steel_casing',O='neutron_matter'),'world_siphon')
mech('cataclysm_incursor',["SSNTNSS".center(9),"SRXCXRS".center(9),"NXVCVXN".center(9)," TCCHCCT "," TCCHCCT ".replace('H','Z'),"NXVCVXN".center(9),"SRXCXRS".center(9),"SSNTNSS".center(9)],dict(S='create:shadow_steel_casing',N='neutron_matter',T='antimatter_trace',R='create:refined_radiance_casing',X='singularity_shard',C='resonance_coil',V='verona_crystal',Z='restless_core',H='world_heart'),'cataclysm_incursor')
mech('world_displacer',["RRPTPRR","RQXCXQR","PXVNVXP","TCNHNCT","PXVNVXP","RQXCXQR","RRPTPRR"],dict(R='create:refined_radiance_casing',P='iridium_alloy_plate',T='light_thread',Q='quantum_circuit',X='exotic_glass',C='resonance_coil',V='aurora_shard',N='singularity_shard',H='world_heart'),'world_displacer')
known=set(os.path.basename(f)[:-5] for f in os.listdir(A+'models/item'))
print('sem modelo de item:',[u for u in used if u.split(':')[1] not in known])

# textos
T={'pt_br':{'block.spacecraft.cataclysm_incursor':'Incursor Cataclísmico','block.spacecraft.world_displacer':'Teleportador de Mundos','block.spacecraft.resonance_drive':'Acionador de Ressonância','block.spacecraft.resonance_coil':'Bobina de Ressonância','block.spacecraft.heart_pedestal':'Pedestal do Coração','block.spacecraft.world_siphon':'Sifão de Mundo','item.spacecraft.world_heart':'Coração de Mundo','itemGroup.spacecraft.rift':'SpaceCraft: Incursões',
'gui.spacecraft.rift.missing':'A estrutura ainda precisa de:','gui.spacecraft.rift.incomplete':'Estrutura incompleta','gui.spacecraft.rift.charge':'Ressonância: %s%%','gui.spacecraft.rift.drives':'Acionadores: %s de %s a %s RPM','gui.spacecraft.rift.hearts':'Corações de mundos diferentes: %s de %s',
'gui.spacecraft.rift.only_earth':'Só responde na Terra','gui.spacecraft.rift.sure':'Não há volta. Agache para confirmar','gui.spacecraft.rift.nothing_coming':'Nenhum mundo está vindo','gui.spacecraft.rift.too_close':'Outro teleportador está a menos de 1 milhão de blocos','gui.spacecraft.rift.armed':'Teleportadores ligados: %s de %s','gui.spacecraft.siphon':'Extração: %s%%','gui.spacecraft.siphon_nowhere':'Não há mundo embaixo'},
'en_us':{'block.spacecraft.cataclysm_incursor':'Cataclysmic Incursor','block.spacecraft.world_displacer':'World Displacer','block.spacecraft.resonance_drive':'Resonance Drive','block.spacecraft.resonance_coil':'Resonance Coil','block.spacecraft.heart_pedestal':'Heart Pedestal','block.spacecraft.world_siphon':'World Siphon','item.spacecraft.world_heart':'World Heart','itemGroup.spacecraft.rift':'SpaceCraft: Incursions',
'gui.spacecraft.rift.missing':'The structure still needs:','gui.spacecraft.rift.incomplete':'Incomplete structure','gui.spacecraft.rift.charge':'Resonance: %s%%','gui.spacecraft.rift.drives':'Drives: %s of %s at %s RPM','gui.spacecraft.rift.hearts':'Hearts of different worlds: %s of %s','gui.spacecraft.rift.only_earth':'It only answers on Earth','gui.spacecraft.rift.sure':'There is no way back. Sneak to confirm','gui.spacecraft.rift.nothing_coming':'No world is coming','gui.spacecraft.rift.too_close':'Another displacer is less than 1 million blocks away','gui.spacecraft.rift.armed':'Displacers running: %s of %s','gui.spacecraft.siphon':'Extraction: %s%%','gui.spacecraft.siphon_nowhere':'No world below'}}
for l,t in T.items():
    f=A+f'lang/{l}.json'; s=open(f,encoding='utf8').read(); o=json.loads(s); new={k:v for k,v in t.items() if k not in o}
    if new:
        body=s.rstrip()[:-1].rstrip(); ind='  ' if '\n  "' in s else ' '
        open(f,'w',encoding='utf8').write(body+',\n'+',\n'.join(f'{ind}{json.dumps(k)}: {json.dumps(v,ensure_ascii=False)}' for k,v in new.items())+'\n}\n'); json.load(open(f,encoding='utf8'))
