"""Cenarios e traducoes dos tutoriais (Ponder). Chamado pelo export.py."""
import gzip, os, re, struct
def _n(s): b=s.encode(); return struct.pack('>H',len(b))+b
def _t(v):
    if isinstance(v,int): return 3,struct.pack('>i',v)
    if isinstance(v,str): return 8,_n(v)
    if isinstance(v,dict): return 10,b''.join(bytes([t])+_n(k)+p for k,x in v.items() for t,p in [_t(x)])+b'\0'
    q=[_t(x) for x in v]; return 9,bytes([q[0][0] if q else 0])+struct.pack('>i',len(q))+b''.join(p for _,p in q)
def stage(OUT,geo,id,extra,size=8):
    f={(x,0,z):'minecraft:white_concrete' if (x+z)%2 else 'minecraft:snow_block' for x in range(size) for z in range(size)}
    for i,(x,y,z) in enumerate(geo[id]['cells']): f[2+x,1+y,2+z]=f'spacecraft:{id}[facing=north,part={i}]'
    f.update(extra); pal=sorted(set(f.values()))
    def e(b):
        i,_,p=b.partition('['); return {'Name':i,**({'Properties':dict(q.split('=') for q in p[:-1].split(','))} if p else {})}
    o={'size':[size,1+max(y for _,y,_ in f),size],'entities':[],'blocks':[{'pos':list(p),'state':pal.index(b)} for p,b in f.items()],'palette':[e(b) for b in pal],'DataVersion':3955}
    p=f'{OUT}/assets/spacecraft/ponder/{id}.nbt'; os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'wb').write(gzip.compress(b'\x0a\0\0'+_t(o)[1],mtime=0))
def pipe(*d): return 'create:fluid_pipe['+','.join(f'{s}={"true" if s in d else "false"}' for s in('down','east','north','south','up','west'))+',waterlogged=false]'
X=pipe('east','west'); Z=pipe('north','south'); M='create:creative_motor[facing=%s]'; B='create:blaze_burner[blaze=smouldering,facing=north]'
def run(OUT,geo,pt,en):
    stage(OUT,geo,'pumpjack',{(3,1,7):M%'north',(1,1,2):X,(5,1,2):X})
    stage(OUT,geo,'distillation_tower',{(3,1,3):B,(3,2,1):Z,(1,2,3):X,(5,2,3):X,(1,4,3):X,(3,4,5):Z})
    stage(OUT,geo,'chemical_reactor',{(3,1,3):B,(3,5,3):M%'down',(3,2,1):Z,(1,2,3):X,(5,2,3):X})
    stage(OUT,geo,'cryogenic_plant',{(3,1,5):M%'north',(1,2,3):X,(5,2,3):X,(3,1,1):Z})
    stage(OUT,geo,'fuel_tower',{(3,1,5):M%'north',(1,1,3):X,(5,1,3):X},10)
    stage(OUT,geo,'combustion_engine',{(3,1,5):'create:shaft[axis=z,waterlogged=false]',(3,1,6):'create:flywheel[axis=z]',(1,1,3):X})
    h=os.path.dirname(os.path.abspath(__file__))
    j=next(p for p in(h+'/../../src/main/java/dev/spacecraft/fuel/ponder/FuelPonder.java',h+'/../java/dev/spacecraft/fuel/ponder/FuelPonder.java',h+'/../w/src/main/java/dev/spacecraft/fuel/ponder/FuelPonder.java') if os.path.exists(p)); s=open(j).read()
    for c in re.split(r'(?=open\(b, u, m, ")',s)[1:]:
        i,t=re.match(r'open\(b, u, m, "(\w+)", "([^"]+)"',c).groups(); en[f'spacecraft.ponder.{i}.header']=t; pt[f'spacecraft.ponder.{i}.header']=PT[t]
        for k,x in enumerate(re.findall(r'say\(s, \d+, .*?, "([^"]+)"\);',c),1): en[f'spacecraft.ponder.{i}.text_{k}']=x; pt[f'spacecraft.ponder.{i}.text_{k}']=PT[x]
    for d,a,b in((pt,'Combustível de foguete','Do petróleo bruto à nave pronta para decolar'),(en,'Rocket Fuel','From crude oil to a ship ready for launch')): d['spacecraft.ponder.tag.fuel']=a; d['spacecraft.ponder.tag.fuel.description']=b
PT={
'Pumping oil':'Bombeando petróleo',
'Oil hides in fields underground. The Seismograph tells how far the nearest one is, and in which direction':'O petróleo fica em campos debaixo da terra. O Sismógrafo diz a que distância está o mais próximo e para que lado',
'The Pumpjack only works with its well over a field. Near the middle it yields more':'A Bomba de Petróleo só funciona com o poço em cima de um campo. Perto do meio ela rende mais',
'Give it Rotational Force from behind. The faster it turns, the more it pumps':'Ligue Força Rotacional por trás. Quanto mais rápido gira, mais ela bombeia',
'Crude oil comes out on one side of the well':'O petróleo bruto sai por um lado do poço',
'Natural gas comes out on the other. It is a good fuel too':'O gás natural sai pelo outro. Ele também é um bom combustível',
'Splitting crude oil':'Separando o petróleo',
'The Distillation Tower boils crude oil. Place a Blaze Burner below its centre':'A Torre de Destilação ferve o petróleo. Ponha um Queimador de Blaze embaixo do centro',
'Crude oil goes in at the front':'O petróleo bruto entra pela frente',
'The heavy parts stay low. Diesel leaves on one side and heavy oil on the other':'As partes pesadas ficam embaixo. O diesel sai por um lado e o óleo pesado pelo outro',
'The light parts rise. Kerosene and naphtha leave higher up':'As partes leves sobem. O querosene e a nafta saem mais no alto',
'With a Blaze Cake it works twice as fast':'Com um Bolo de Blaze ela trabalha em dobro',
'Making better fuels':'Fazendo combustíveis melhores',
'The Chemical Reactor is stirred from above':'O Reator Químico é girado por cima',
'Many reactions also need a Blaze Burner below':'Muitas reações também pedem um Queimador de Blaze embaixo',
'Fluids go in at the sides. Either side takes any ingredient':'Os fluidos entram pelos lados. Qualquer lado aceita qualquer ingrediente',
'Products come out at the front and at the back. Hydrogen turns kerosene into clean rocket kerosene':'Os produtos saem pela frente e por trás. O hidrogênio transforma o querosene em querosene de foguete, bem mais limpo',
'Solid ingredients go in by hand or by funnel, on any side':'Os ingredientes sólidos entram pela mão ou por funil, em qualquer lado',
'Making cold liquids':'Fazendo líquidos gelados',
'With nothing at its inlet, the Cryogenic Plant takes in the air around it':'Sem nada na entrada, a Usina Criogênica puxa o ar em volta',
'On Earth it makes liquid oxygen and liquid nitrogen. Most rocket fuels need that oxygen':'Na Terra ela faz oxigênio e nitrogênio líquidos. Quase todo combustível de foguete precisa desse oxigênio',
'Other worlds have other air, so they give other fluids':'Outros mundos têm outro ar, então dão outros fluidos',
'Pipe a gas in and it becomes a cold liquid, which takes far less room':'Ligue um cano com gás e ele vira líquido gelado, que ocupa bem menos espaço',
'Fueling a ship':'Abastecendo uma nave',
'Pipe a fuel into one side and liquid oxygen into the other':'Ligue o combustível de um lado e o oxigênio líquido do outro',
'Turned from behind, the Fueling Tower blends them in the small tank':'Girando por trás, a Torre de Abastecimento mistura os dois no tanque pequeno',
'Land within 12 blocks and leave the ship. The arm finds it and fills the tank':'Pouse a até 12 blocos e saia da nave. O braço encontra ela e enche o tanque',
'Better fuels take you farther with the same tank. Do not mix them: empty the ship before changing':'Combustíveis melhores levam mais longe com o mesmo tanque. Não dá para misturar: esvazie a nave antes de trocar',
'Rotation from fuel':'Rotação com combustível',
'The Combustion Engine takes fuel on either side':'O Motor a Combustão recebe combustível por qualquer lado',
'It turns the shaft behind it at 128 RPM':'Ele gira o eixo de trás a 128 RPM',
'Rocket kerosene and diesel give the most stress capacity. Gases and heavy oil give the least':'Querosene de foguete e diesel dão mais capacidade de esforço. Gases e óleo pesado dão menos',
'A redstone signal shuts it down and saves fuel':'Um sinal de redstone desliga o motor e poupa combustível'}
