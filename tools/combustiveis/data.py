"""Fluidos (texturas animadas), receitas, textos e etiquetas."""
import numpy as np, math, os, json
from PIL import Image
# id: (nome pt, nome en, rampa escura->clara, tipo, gas?)
F={
 'crude_oil':('Petróleo bruto','Crude Oil',('0b0a0d','15131a','211d25','352d33','5a4a45'),'oil',0),
 'heavy_oil':('Óleo pesado','Heavy Oil',('16100c','221812','30221a','453124','6b4d36'),'oil',0),
 'diesel':('Diesel','Diesel',('7a5a18','93701f','a98429','c29c3b','e0c266'),'oil',0),
 'naphtha':('Nafta','Naphtha',('8c7a48','a49158','b8a66c','ccbc86','e6dbae'),'liquid',0),
 'kerosene':('Querosene','Kerosene',('8f5f3c','a87349','bd8858','d3a26f','ecc699'),'liquid',0),
 'rp1':('Querosene de foguete RP-1','RP-1 Rocket Kerosene',('94352b','b0463a','c55a49','d97a63','f0a98c'),'liquid',0),
 'ethanol':('Etanol','Ethanol',('a7b7a8','b8c7b8','c8d5c6','d8e2d5','eef4ea'),'liquid',0),
 'methane':('Gás metano','Methane',('6f8f86','82a298','95b4a9','adc8bd','cbe0d6'),'gas',1),
 'carbon_dioxide':('Gás carbônico','Carbon Dioxide',('84868c','96989e','a8abb0','bdc0c4','d8dadd'),'gas',1),
 'ammonia':('Amônia','Ammonia',('6d84a4','8098b6','94abc6','adc2d8','cddcea'),'liquid',0),
 'hydrazine':('Hidrazina','Hydrazine',('8a9150','9fa65e','b2b970','c8ce8a','e2e6b2'),'liquid',0),
 'nitrogen_tetroxide':('Tetróxido de nitrogênio','Nitrogen Tetroxide',('6b2413','853019','a04021','bd5a2f','dc874f'),'liquid',0),
 'liquid_oxygen':('Oxigênio líquido','Liquid Oxygen',('5c9fc4','74b3d3','8dc6df','abd9ea','d6eff6'),'cryo',0),
 'liquid_hydrogen':('Hidrogênio líquido','Liquid Hydrogen',('b4a9bd','c4bacc','d3cbd9','e2dce6','f6f2f7'),'cryo',0),
 'liquid_methane':('Metano líquido','Liquid Methane',('4f9187','63a69b','7abab0','98cec4','c4e6de'),'cryo',0),
 'liquid_nitrogen':('Nitrogênio líquido','Liquid Nitrogen',('8895bd','9ca8cb','b0bbd8','c8d1e5','e6eaf4'),'cryo',0),
 'ethanol_fuel':('Combustível de etanol','Ethanol Rocket Fuel',('8a9c4a','a0b35a','b4c66c','cbd98a','e6efb6'),'liquid',0),
 'hypergolic_fuel':('Combustível hipergólico','Hypergolic Fuel',('9c4a12','b96118','d27c22','e59c3a','f6c76c'),'liquid',0),
 'methalox':('Metalox','Methalox',('2f7f92','3f96a8','53adbc','78c5cf','ade0e4'),'cryo',0),
 'hydrolox':('Hidrolox','Hydrolox',('6d86c8','839bd6','9ab1e2','b7c9ec','dde6f7'),'cryo',0),
 'helium3_fuel':('Combustível de hélio-3','Helium-3 Fuel',('b08a2a','c8a238','dcb94c','ebd074','f8e8ae'),'cryo',0),
 'rocket_fuel':(None,None,('a03a10','c04f16','da6c20','ee9238','fcc266'),'liquid',0),
 'deuterium_fuel':(None,None,('1f8a72','2ca388','40bb9e','6ad2b8','a6e9d6'),'cryo',0),
 'antimatter_fuel':(None,None,('5a1f8c','7430aa','9148c6','b26fdf','dba9f4'),'cryo',0),
 'oxygen':(None,None,('8fb4c4','a2c4d2','b6d3de','cbe1e9','e4f0f4'),'gas',0),
 'hydrogen':(None,None,('b99eab','c8b0bb','d6c2cb','e4d5dc','f3eaee'),'gas',0),
}
def hx(h): return [int(h[i:i+2],16) for i in(0,2,4)]
def noise(n,frames,seed,waves,ax=1.0,ay=1.0,drift=0):
    """ruido que se repete no espaco e no tempo"""
    r=np.random.default_rng(seed); y,x=np.mgrid[0:n,0:n]/n; o=np.zeros((frames,n,n))
    for _ in range(waves):
        fx,fy=0,0
        while not(fx or fy): fx,fy=r.integers(-2,3)*(1 if ax<=1 else 2),r.integers(-2,3)*(1 if ay<=1 else 2)
        s=r.choice([-1,1]);p=r.uniform(0,1);a=1/(1+.45*math.hypot(fx,fy))
        for t in range(frames): o[t]+=a*np.sin(2*np.pi*(fx*x+fy*y+s*t/frames+p-drift*fy*0))
    # torce o ruido com ele mesmo: some o xadrez e as ondas ficam irregulares
    o=(o-o.mean())/o.std(); w=np.empty_like(o); a=1.5*n/16
    for t in range(frames):
        g=o[t]; h=np.roll(g.T,n//3,0); yy,xx=np.mgrid[0:n,0:n]; w[t]=g[(yy+np.rint(a*h).astype(int))%n,(xx+np.rint(a*np.roll(g,n//2,0)).astype(int))%n]
    w=(np.roll(w,1,2)+2*w+np.roll(w,-1,2)); return (w-w.mean())/w.std()
def paint(id,ramp,kind,OUT,k):
    C=np.array([hx(h) for h in ramp],np.uint8); fr={'oil':32,'liquid':24,'cryo':24,'gas':32}[kind]
    for n,name in((16,'still'),(32,'flow')):
        z=noise(n,fr,k*7+(n==32),{'oil':6,'liquid':9,'cryo':10,'gas':7}[kind])
        # escorrer: a textura de queda desce 1 volta por ciclo
        if n==32:
            z=noise(16,fr,k*7+3,9); z=np.tile(z,(1,2,2)); z=np.stack([np.roll(z[t],int(round(16*t/fr))%16,0) for t in range(fr)])
        lv={'oil':(-.9,.35,1.25,1.9),'liquid':(-1.3,-.4,.9,1.9),'cryo':(-1.3,-.45,.7,1.6),'gas':(-.9,-.2,.5,1.3)}[kind]
        q=np.digitize(z,lv)
        # brilho fino em cima das ondas claras, como a agua do jogo
        if kind!='gas':
            up=np.roll(q,1,1); q=np.where((q>=3)&(up<q)&(np.roll(q,1,2)>=2),4,np.minimum(q,3 if kind!='cryo' else 4))
        im=C[q].reshape(fr*n,n,3); a=np.full(im.shape[:2]+(1,),{'oil':255,'liquid':235,'cryo':220,'gas':150}[kind],np.uint8)
        p=f'{OUT}/assets/spacecraft/textures/block/fluid/{id}_{name}.png'; os.makedirs(os.path.dirname(p),exist_ok=True)
        Image.fromarray(np.concatenate([im,a],2)).save(p); json.dump({'animation':{'frametime':{'oil':4,'liquid':2,'cryo':2,'gas':3}[kind]}},open(p+'.mcmeta','w'))
M={'pumpjack':('Bomba de petróleo','Pumpjack'),'distillation_tower':('Torre de destilação','Distillation Tower'),'chemical_reactor':('Reator químico','Chemical Reactor'),
   'cryogenic_plant':('Usina criogênica','Cryogenic Plant'),'cryogenic_sphere':('Esfera criogênica','Cryogenic Sphere'),'fuel_tower':('Torre de abastecimento','Fueling Tower'),'combustion_engine':('Motor a combustão','Combustion Engine')}
TIP={
 'pumpjack':('Puxa petróleo do chão. Só rende em cima de um campo: ache um com o sismógrafo.','Pulls oil from the ground. Works only over a field: find one with the seismograph.'),
 'distillation_tower':('Separa o petróleo em quatro. Precisa de um queimador de blaze embaixo, no centro.','Splits crude oil in four. Needs a Blaze Burner below, in the centre.'),
 'chemical_reactor':('Transforma fluidos e itens. Eixo por cima; muitas reações pedem um queimador de blaze embaixo.','Turns fluids and items into others. Shaft on top; many reactions need a Blaze Burner below.'),
 'cryogenic_plant':('Sem nada na entrada, separa o ar do planeta. Com gás na entrada, transforma em líquido gelado.','With nothing at the inlet it separates the planet air. With gas at the inlet it makes a cold liquid.'),
 'cryogenic_sphere':('Guarda 256 baldes de um só fluido.','Holds 256 buckets of one fluid.'),
 'fuel_tower':('Mistura combustível com oxigênio líquido e abastece naves pousadas por perto.','Blends fuel with liquid oxygen and fills ships landed nearby.'),
 'combustion_engine':('Queima combustível e gera rotação.','Burns fuel and makes rotation.')}
T={ # chave: pt,en
 'itemGroup.spacecraft.fuel':('SpaceCraft: Combustíveis','SpaceCraft: Fuels'),
 'item.spacecraft.seismograph':('Sismógrafo','Seismograph'),'item.spacecraft.solid_propellant':('Propelente sólido','Solid Propellant'),
 'item.spacecraft.solid_booster':('Foguete auxiliar','Solid Booster'),'item.spacecraft.nuclear_engine':('Motor nuclear','Nuclear Engine'),
 'spacecraft.fuel.in':('Entrada','Inlet'),'spacecraft.fuel.out':('Saída','Outlet'),'spacecraft.fuel.stored':('Guardado','Stored'),'spacecraft.fuel.mixed':('Pronto para abastecer','Ready to fuel'),
 'spacecraft.fuel.empty':('vazio','empty'),'spacecraft.fuel.idle':('Parada: falta material','Idle: missing ingredients'),'spacecraft.fuel.full':('Parada: saída cheia','Idle: outlet is full'),
 'spacecraft.fuel.cold':('Parada: falta calor embaixo','Idle: needs heat below'),'spacecraft.fuel.cold_super':('Parada: precisa de calor de bolo de blaze','Idle: needs Blaze Cake heat'),
 'spacecraft.fuel.slow':('Parada: falta rotação','Idle: needs rotation'),'spacecraft.fuel.run':('Trabalhando','Working'),
 'spacecraft.fuel.oil':('Campo de petróleo: %s%%','Oil field: %s%%'),'spacecraft.fuel.dry':('Nada debaixo daqui','Nothing below here'),
 'spacecraft.fuel.ship':('Abastecendo nave: %s%%','Fueling ship: %s%%'),'spacecraft.fuel.no_ship':('Nenhuma nave por perto','No ship nearby'),'spacecraft.fuel.wrong':('A nave tem outro combustível no tanque','The ship holds another fuel'),
 'spacecraft.fuel.space':('Precisa de %s blocos livres','Needs %s free blocks'),
 'spacecraft.fuel.scan_none':('Nenhum campo de petróleo por perto','No oil field nearby'),'spacecraft.fuel.scan_here':('Petróleo aqui: %s%%','Oil here: %s%%'),
 'spacecraft.fuel.scan_far':('Petróleo a %s blocos, direção %s','Oil %s blocks away, heading %s'),
 'spacecraft.fuel.dir.north':('norte','north'),'spacecraft.fuel.dir.south':('sul','south'),'spacecraft.fuel.dir.east':('leste','east'),'spacecraft.fuel.dir.west':('oeste','west'),
 'item.spacecraft.seismograph.tip':('Use no chão para procurar petróleo num raio de 400 blocos.','Use it on the ground to look for oil within 400 blocks.'),
 'jei.spacecraft.fuel_process':('Produção de combustível','Fuel Production'),'spacecraft.fuel.air':('Ar do planeta: %s','Planet air: %s'),
 'spacecraft.fuel.air.breathable':('respirável','breathable'),'spacecraft.fuel.air.carbon_dioxide':('gás carbônico','carbon dioxide'),'spacecraft.fuel.air.methane':('nitrogênio e metano','nitrogen and methane'),'spacecraft.fuel.air.hydrogen':('hidrogênio','hydrogen'),'spacecraft.fuel.air.nitrogen':('nitrogênio','nitrogen'),
}
sf=lambda n:'spacecraft:'+n if ':' not in n else n
fl=lambda n,a:{'fluid':sf(n),'amount':a}
fo=lambda n,a:{'id':sf(n),'amount':a}
it=lambda n,c=1:({'tag':n[1:],'count':c} if n[0]=='#' else {'item':sf(n),'count':c})
def rec(m,t,fi=(),fo_=(),ii=(),io=(),heat='none',air=None):
    d={'type':'spacecraft:fuel_process','machine':m,'ticks':t,'heat':heat}
    if air: d['air']=air
    if fi: d['fluid_inputs']=[fl(*x) for x in fi]
    if ii: d['item_inputs']=[it(*x) for x in ii]
    if fo_: d['fluid_outputs']=[fo(*x) for x in fo_]
    if io: d['item_outputs']=[{'item':{'id':sf(n),'count':c},'chance':ch} for n,c,ch in io]
    return d
R={
 'distillation/crude_oil':rec('distillation_tower',20,[('crude_oil',100)],[('diesel',35),('heavy_oil',25),('kerosene',25),('naphtha',15)],heat='heated'),
 'reactor/rp1':rec('chemical_reactor',40,[('kerosene',100),('hydrogen',20)],[('rp1',100)],io=[('sulfur',1,.05)],heat='heated'),
 'reactor/cracking':rec('chemical_reactor',40,[('heavy_oil',100),('hydrogen',40)],[('kerosene',80),('naphtha',30)],heat='heated'),
 'reactor/polymer':rec('chemical_reactor',60,[('naphtha',250)],io=[('polymer',2,1)],heat='heated'),
 'reactor/sabatier':rec('chemical_reactor',40,[('carbon_dioxide',100),('hydrogen',400)],[('methane',100),('minecraft:water',200)],heat='heated'),
 'reactor/reforming':rec('chemical_reactor',40,[('methane',100),('minecraft:water',200)],[('hydrogen',400),('carbon_dioxide',100)],heat='heated'),
 'reactor/ammonia':rec('chemical_reactor',40,[('liquid_nitrogen',50),('hydrogen',150)],[('ammonia',100)],heat='heated'),
 'reactor/nitrogen_tetroxide':rec('chemical_reactor',40,[('ammonia',100),('oxygen',200)],[('nitrogen_tetroxide',100),('minecraft:water',100)],heat='heated'),
 'reactor/hydrazine':rec('chemical_reactor',40,[('ammonia',200)],[('hydrazine',100),('hydrogen',50)],ii=[('minecraft:glowstone_dust',1)]),
 'reactor/solid_propellant':rec('chemical_reactor',80,ii=[('#spacecraft:oxidizers',2),('aluminum_dust',1),('polymer',1)],io=[('solid_propellant',2,1)]),
 'reactor/deuterium_fuel':rec('chemical_reactor',100,[('hydrogen',250)],[('deuterium_fuel',250)],ii=[('deuterium_ice',1)],heat='heated'),
 'reactor/deuterium_fuel_from_canister':rec('chemical_reactor',200,[('hydrogen',500)],[('deuterium_fuel',1500)],ii=[('deuterium_canister',1)],heat='heated'),
 'reactor/helium3_fuel':rec('chemical_reactor',100,[('deuterium_fuel',250)],[('helium3_fuel',250)],ii=[('helium3_dust',1)],heat='superheated'),
 'reactor/antimatter_fuel':rec('chemical_reactor',400,[('liquid_hydrogen',250)],[('antimatter_fuel',250)],ii=[('antimatter_trace',1),('deuterium_ice',1)],heat='superheated'),
 'cryogenic/air':rec('cryogenic_plant',20,fo_=[('liquid_oxygen',20),('liquid_nitrogen',60)],air='breathable'),
 'cryogenic/air_carbon_dioxide':rec('cryogenic_plant',20,fo_=[('carbon_dioxide',60)],air='carbon_dioxide'),
 'cryogenic/air_methane':rec('cryogenic_plant',20,fo_=[('liquid_methane',20),('liquid_nitrogen',60)],air='methane'),
 'cryogenic/air_nitrogen':rec('cryogenic_plant',20,fo_=[('liquid_nitrogen',60)],air='nitrogen'),
 'cryogenic/air_hydrogen':rec('cryogenic_plant',20,fo_=[('liquid_hydrogen',40)],air='hydrogen'),
 'cryogenic/hydrogen':rec('cryogenic_plant',20,[('hydrogen',160)],[('liquid_hydrogen',40)]),
 'cryogenic/oxygen':rec('cryogenic_plant',20,[('oxygen',160)],[('liquid_oxygen',80)]),
 'cryogenic/methane':rec('cryogenic_plant',20,[('methane',160)],[('liquid_methane',80)]),
 'blending/ethanol_fuel':rec('fuel_tower',10,[('ethanol',50),('liquid_oxygen',50)],[('ethanol_fuel',100)]),
 'blending/rocket_fuel':rec('fuel_tower',10,[('rp1',35),('liquid_oxygen',65)],[('rocket_fuel',100)]),
 'blending/methalox':rec('fuel_tower',10,[('liquid_methane',40),('liquid_oxygen',60)],[('methalox',100)]),
 'blending/hydrolox':rec('fuel_tower',10,[('liquid_hydrogen',70),('liquid_oxygen',30)],[('hydrolox',100)]),
 'blending/hypergolic_fuel':rec('fuel_tower',10,[('hydrazine',50),('nitrogen_tetroxide',50)],[('hypergolic_fuel',100)]),
}
for n in('rocket_fuel','deuterium_fuel','helium3_fuel','antimatter_fuel','ethanol_fuel','methalox','hydrolox','hypergolic_fuel','liquid_hydrogen'):
    pass
mix=lambda ing,res,heat=None:{'type':'create:mixing',**({'heat_requirement':heat} if heat else {}),'ingredients':ing,'results':res}
mf=lambda n,a:{'type':'neoforge:single','amount':a,'fluid':sf(n)}
for n,i,c in(('wheat','minecraft:wheat',3),('sugar','minecraft:sugar',3),('potato','minecraft:potato',3),('beetroot','minecraft:beetroot',3),('algae','spacecraft:algae',2)):
    R['mixing/ethanol_from_'+n]=mix([{'item':i}]*c+[mf('minecraft:water',250)],[fo('ethanol',250)],'heated')
R['mixing/oxygen_from_liquid']=mix([mf('liquid_oxygen',100)],[fo('oxygen',200)],'heated')
R['mixing/ethanol_fuel']=mix([mf('ethanol',250),mf('liquid_oxygen',250)],[fo('ethanol_fuel',500)])
R['mixing/rocket_fuel']=mix([mf('rp1',175),mf('liquid_oxygen',325)],[fo('rocket_fuel',500)])
def craft(res,pat,**key): 
    return {'type':'create:mechanical_crafting','accept_mirrored':False,'category':'misc','key':{k:({'tag':v[1:]} if v[0]=='#' else {'item':v if ':' in v else 'create:'+v}) for k,v in key.items()},'pattern':pat,'result':{'count':1,'id':'spacecraft:'+res},'show_notification':False}
s='spacecraft:'
R['mechanical_crafting/pumpjack']=craft('pumpjack',['BGGG ','CG GS','R G W','P G A','PCAAA'],B='brass_block' if 0 else 'brass_casing',G='metal_girder',C='copper_casing',R='rope_pulley',S='large_cogwheel',W='shaft',P='fluid_pipe',A='andesite_casing')
R['mechanical_crafting/distillation_tower']=craft('distillation_tower',[' P ','TVT','TBT','TVT','CSC','G G'],P='fluid_pipe',T='fluid_tank',V='fluid_valve',B='brass_casing',S=s+'pressure_valve',C='copper_casing',G='metal_girder')
R['mechanical_crafting/chemical_reactor']=craft('chemical_reactor',[' M ','PVP','VEV','VSV','ACA','G G'],M='mechanical_mixer',P='fluid_pipe',V='item_vault',E='electron_tube',S=s+'pressure_valve',A='andesite_casing',C='copper_casing',G='metal_girder')
R['mechanical_crafting/cryogenic_plant']=craft('cryogenic_plant',['PPPV','PPPV','TTFV','BMXB'],P='fluid_pipe',V='item_vault',T='fluid_tank',F='encased_fan',B='brass_casing',M='precision_mechanism',X=s+'pump')
R['mechanical_crafting/cryogenic_sphere']=craft('cryogenic_sphere',['  P  ',' SSS ','SSVSS','SBBBS',' SSS ','G P G'],P='fluid_pipe',S=s+'steel_plate',V='fluid_valve',B='brass_casing',G='metal_girder')
R['mechanical_crafting/fuel_tower']=craft('fuel_tower',['HRRG','P  G','T LG','T LG','CMCG'],H='hose_pulley',R='railway_casing',G='metal_girder',P='spout',T='fluid_tank',L='brass_ladder' if 0 else 'fluid_pipe',C='copper_casing',M='precision_mechanism')
R['mechanical_crafting/combustion_engine']=craft('combustion_engine',['EPPPE','CPEPC','IIFII','RRSRR'],E='steam_engine',P='fluid_pipe',C=s+'combustion_chamber',I='industrial_iron_block',F='flywheel',R='railway_casing',S='shaft')
R['mechanical_crafting/nuclear_engine']=craft('nuclear_engine',[' L ','SRS','SRS','PNP'],L='fluid_tank',S=s+'radiation_shielding',R='rose_quartz' if 0 else s+'raw_thorium',P=s+'titanium_plate',N=s+'rocket_nozzle')
R['mechanical_crafting/solid_booster']=craft('solid_booster',['A','S','P','P','P','N'],A=s+'aluminum_plate',S=s+'steel_plate',P=s+'solid_propellant',N=s+'rocket_nozzle')
R['crafting/seismograph']={'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' N ','BEB','CCC'],'key':{'N':{'tag':'c:nuggets/iron'},'B':{'item':'create:brass_sheet'},'E':{'item':'create:electron_tube'},'C':{'item':'create:andesite_casing'}},'result':{'id':'spacecraft:seismograph','count':1}}
def run(w,OUT,ids,geo):
    for k,(n,(a,b,ramp,kind,g)) in enumerate(F.items()): paint(n,ramp,kind,OUT,k+1)
    pt,en={},{}
    for n,(a,b,_,kind,g) in F.items():
        if not a: continue
        for d,v in((pt,a),(en,b)): d[f'fluid_type.spacecraft.{n}']=v; d[f'fluid.spacecraft.{n}']=v
        pt[f'item.spacecraft.{n}_bucket']='Balde de '+(a if a[:2].isupper() else a[0].lower()+a[1:]); en[f'item.spacecraft.{n}_bucket']=b+' Bucket'
        w(f'assets/spacecraft/models/item/{n}_bucket.json',{'parent':'neoforge:item/bucket','loader':'neoforge:fluid_container','fluid':sf(n),'flip_gas':False})
        w(f'data/c/tags/fluid/{n}.json',{'values':[sf(n)]})
    for n,(a,b) in M.items(): pt[f'block.spacecraft.{n}']=a; en[f'block.spacecraft.{n}']=b; pt[f'block.spacecraft.{n}.tip']=TIP[n][0]; en[f'block.spacecraft.{n}.tip']=TIP[n][1]
    for n,(a,b) in T.items(): pt[n]=a; en[n]=b
    import ponder; ponder.run(OUT,geo,pt,en)
    w('assets/spacecraft_fuel/lang/pt_br.json',pt); w('assets/spacecraft_fuel/lang/en_us.json',en)
    for n,r in R.items(): w(f'data/spacecraft/recipe/fuel/{n}.json',r)
    import glob
    have=set(os.path.basename(f)[:-5] for f in glob.glob('/root/cr/assets/create/models/item/*.json'))|set(os.path.basename(f)[:-5] for f in glob.glob('/root/cr/assets/create/blockstates/*.json'))
    for n,r in R.items():
        for k in r.get('key',{}).values():
            i=k.get('item','')
            if i.startswith('create:') and i[7:] not in have: print('FALTA no Create',n,i)
        if 'pattern' in r: assert len({len(x) for x in r['pattern']})==1,n
    for n in('seismograph','solid_propellant','solid_booster','nuclear_engine'): w(f'assets/spacecraft/models/item/{n}.json',{'parent':'item/generated','textures':{'layer0':'spacecraft:item/'+n}})
    w('fuel_tags.json',{'minecraft/tags/block/mineable/pickaxe':[sf(i) for i in ids]})
