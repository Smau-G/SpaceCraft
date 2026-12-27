"""Estruturas e textos das cenas do Ponder da nave habitavel."""
import gzip,struct,json,os
R='/home/user/spacecraft/src/main/resources/'; A=R+'assets/spacecraft/'
def s(t): b=t.encode(); return struct.pack('>H',len(b))+b
def pay(v):
    if isinstance(v,int): return 3,struct.pack('>i',v)
    if isinstance(v,str): return 8,s(v)
    if isinstance(v,dict): return 10,b''.join(bytes([pay(x)[0]])+s(k)+pay(x)[1] for k,x in v.items())+b'\0'
    if isinstance(v,list):
        if not v: return 9,b'\0'+struct.pack('>i',0)
        q=[pay(x) for x in v]; return 9,bytes([q[0][0]])+struct.pack('>i',len(v))+b''.join(x[1] for x in q)
def save(name,size,blocks):
    pal=[];out=[]
    for p,(n,pr) in blocks.items():
        k={'Name':n}|({'Properties':pr} if pr else {})
        if k not in pal: pal.append(k)
        out.append({'pos':list(p),'state':pal.index(k)})
    t,b=pay({'DataVersion':3955,'size':list(size),'palette':pal,'blocks':out,'entities':[]})
    f=A+f'ponder/{name}.nbt'; os.makedirs(os.path.dirname(f),exist_ok=True)
    with gzip.GzipFile(f,'wb',mtime=0) as g: g.write(b'\x0a\0\0'+b)
S='spacecraft:'
def armor(n,p): return (S+n,{'px':str(p[0]&3),'py':str(p[1]&3),'pz':str(p[2]&3)})
def base(n):
    return {(x,0,z):('minecraft:white_concrete' if (x+z)%2 else 'minecraft:snow_block',None) for x in range(n) for z in range(n)}
def ship():
    B=base(9)
    # casco 5 x 5 x 7, proa para o norte (z menor)
    for x in range(2,7):
        for y in range(1,6):
            for z in range(1,8):
                edge=x in(2,6) or y in(1,5) or z in(1,7)
                p=(x,y,z)
                if edge: B[p]=armor('ship_armor_white' if y==5 else 'ship_armor',p)
    for x in (3,4,5): B[(x,3,1)]=B[(x,4,1)]=(S+'hull_window',None)
    for z in (2,3): B[(2,3,z)]=B[(6,3,z)]=(S+'hull_window',None)
    for z in range(1,8): B[(2,2,z)]=B[(6,2,z)]=(S+('ship_lights' if z%3==0 else 'ship_ribs'),None)
    B[(4,2,2)]=(S+'ship_helm',{'facing':'north'})
    for x in (3,4,5):
        for y in (2,3): B[(x,y,7)]=(S+'ship_engine',{'facing':'south','lit':'false'})
    for p in ((3,1,2),(5,1,2),(3,1,6),(5,1,6)): B[p]=(S+'ship_engine',{'facing':'down','lit':'false'})
    # a nave fica um bloco acima do chao, para os motores de baixo aparecerem
    return {((x,y,z) if y==0 else (x,y+1,z)):b for (x,y,z),b in B.items()}
save('habitat/hull',(9,8,9),ship())
B=ship()
for y in (3,4): B[(3,y,5)]=('create:fluid_tank',{'bottom':str(y==3).lower(),'top':str(y==4).lower(),'shape':'window','light_level':'0'}); B[(3,y,6)]=('create:fluid_tank',{'bottom':str(y==3).lower(),'top':str(y==4).lower(),'shape':'window','light_level':'0'})
B[(5,3,6)]=(S+'ship_life_support',{'facing':'west'})
B[(5,3,4)]=('minecraft:farmland',{'moisture':'7'}); B[(5,4,4)]=('minecraft:wheat',{'age':'7'}); B[(5,3,5)]=('minecraft:farmland',{'moisture':'7'}); B[(5,4,5)]=('minecraft:carrots',{'age':'7'})
B[(1,5,5)]=(S+'ship_solar_wing',{'facing':'west'}); B[(7,5,5)]=(S+'ship_solar_wing',{'facing':'east'})
save('habitat/systems',(9,8,9),B)
T={
'habitat_hull':('Construindo uma nave habitável','Building a Habitable Ship',[
 ('A nave é feita de blocos: a forma e o tamanho são seus','The ship is made of blocks: its shape and size are up to you'),
 ('Comece pelo piso, com qualquer peça de casco','Start with the floor, using any hull part'),
 ('Ponha o Painel de Comando olhando para a frente da nave','Place the Helm facing the front of the ship'),
 ('Feche paredes e teto. Janelas também são casco','Close the walls and roof. Windows count as hull too'),
 ('Um único buraco já deixa o ar escapar','A single hole is enough to let the air out'),
 ('Use o painel: ele aponta onde o casco está aberto','Use the Helm: it tells you where the hull is open')]),
'habitat_systems':('Combustível, ar e energia','Fuel, Air and Power',[
 ('Tanques do Create a bordo guardam o combustível e o oxigênio','Create Fluid Tanks aboard store the fuel and the oxygen'),
 ('O Suporte de Vida enche a nave de ar e guarda a energia','Life Support fills the ship with air and stores its power'),
 ('As Asas Solares se abrem sozinhas no espaço e carregam a bateria','Solar Wings unfold by themselves in space and charge the battery'),
 ('A Asa Giratória acompanha o sol e rende bem mais','The Sun-Tracking Wing turns to face the sun and makes much more'),
 ('Plantas devolvem ar: 20 delas sustentam uma pessoa','Plants give air back: 20 of them keep one person breathing'),
 ('Cabos ligados ao Suporte de Vida usam a mesma bateria','Cables attached to Life Support share the same battery')]),
'habitat_flight':('Decolar e viajar','Taking Off',[
 ('Motores virados para baixo tiram a nave do chão','Engines facing down lift the ship off the ground'),
 ('Cada um levanta 200 toneladas na Terra. Tudo a bordo pesa','Each one lifts 200 tonnes on Earth. Everything aboard has weight'),
 ('Motores virados para trás levam a nave até outros mundos','Engines facing back carry the ship to other worlds'),
 ('No painel, escolha o destino no mapa e aperte o botão','At the Helm, pick a destination on the map and press the button'),
 ('Durante a viagem dá para andar, construir e plantar a bordo','During the trip you can walk, build and farm aboard')])}
for i,l in enumerate(('pt_br','en_us')):
    p=A+f'lang/{l}.json'; t=open(p).read(); c=json.loads(t); d={}
    for k,(a,b,tx) in T.items():
        d[f'spacecraft.ponder.{k}.header']=(a,b)[i]
        for n,q in enumerate(tx): d[f'spacecraft.ponder.{k}.text_{n+1}']=q[i]
    d={k:v for k,v in d.items() if k not in c}
    if d: t=t.rstrip()[:-1].rstrip()+',\n'+',\n'.join(' '+json.dumps(k)+': '+json.dumps(v,ensure_ascii=False) for k,v in d.items())+'\n}\n'; json.loads(t); open(p,'w').write(t)
