from comum import *
import sys
t=lambda n:'spacecraft:block/'+n
CY=[hx(c) for c in ('0c2430','145064','2a8fb0','6fe3f0')]
# folha 32x32: 0,0 corpo 16x16; 16,0 cilindro 5x11; 21,0 topo 5x5; 0,16 grade 16x16; 16,16 painel de medidores
m=Im(32,32,DARK[2]); g=Im(32,32,(0,0,0,0))
plate(m,DARK,0,0,16,16,3,'rd')
for x in range(5): # cilindro: claro no centro-esquerda
    m.r(16+x,0,1,11,WHITE[(3,5,6,4,2)[x]])
m.r(16,0,5,1,WHITE[2]); m.r(16,10,5,1,WHITE[1]); m.r(16,3,5,2,CY[2]); m.p(17,3,CY[3]); m.p(18,3,CY[3]); m.r(16,5,5,1,CY[1]); m.r(18,7,2,2,DARK[2]); m.p(18,7,WHITE[6])
m.r(21,0,5,5,WHITE[4]); m.r(21,0,5,1,WHITE[6]); m.r(21,4,5,1,WHITE[2]); m.r(22,1,3,3,DARK[3]); m.p(23,2,OR[2]); m.p(22,1,DARK[5])
m.r(26,0,3,3,DARK[5]); m.r(26,2,3,1,DARK[1]); m.p(26,0,DARK[6])
plate(m,DARK,0,16,16,16,3,'')
m.r(2,18,11,11,DARK[0])
for y in range(19,29,2): m.r(3,y,9,1,DARK[4]); m.r(3,y+1,9,1,DARK[1]); m.p(3,y,DARK[6])
m.r(7,18,1,11,DARK[2])
plate(m,DARK,16,16,16,16,3,'r')
m.r(18,19,12,5,DARK[0])
for q in (m,g):
    q.r(19,20,10,3,CY[1])
    for x,h in enumerate((1,2,2,3,2,2,1,2,3,2)): q.r(19+x,23-h,1,h,CY[2]); q.p(19+x,23-h,CY[3])
for x,c in ((19,LT[1]),(22,OR[2]),(25,YE[2])):
    m.r(x,26,2,2,c); m.r(x,27,2,1,DARK[1]) if 0 else None
    g.r(x,26,2,2,c)
m.i.save(T+'ship_life_support.png'); g.i.save(T+'ship_life_support_glow.png')
def uv(x,y,w,h): return [x/2,y/2,(x+w)/2,(y+h)/2]
def box(a,b,f): return {'from':a,'to':b,'faces':{k:{'uv':uv(*v),'texture':'#t'} for k,v in f.items()}}
def plain(a,b,front=None):
    X,Y,Z=(b[i]-a[i] for i in range(3))
    f={'north':(a[0],16-b[1],X,Y),'south':(a[0],16-b[1],X,Y),'west':(a[2],16-b[1],Z,Y),'east':(a[2],16-b[1],Z,Y),'up':(a[0],a[2],X,Z),'down':(a[0],a[2],X,Z)}
    return box(a,b,f|(front or {}))
def cyl(x):
    s={k:(16,0,5,11) for k in ('north','south','west','east')}
    return [box([x,2,2],[x+5,13,7],s|{'up':(21,0,5,5)}), box([x+1,13,3],[x+4,15,6],{k:(26,0,3,2) for k in ('north','south','west','east')}|{'up':(26,0,3,3)})]
E=[plain([0,0,0],[16,2,16]), # base
   plain([0,2,8],[16,16,16],{'south':(0,16,16,14),'up':(0,0,16,8)}),
   *cyl(1),*cyl(10),
   plain([6,3,6],[10,15,8],{'north':(18,18,4,12) if 0 else (6,3,4,12)}),
   box([7,13,4],[9,14,6],{k:(26,0,2,1) for k in ('north','west','east','up','down')})]
# painel de medidores no alto do corpo, entre os cilindros e nas laterais
E[1]['faces']['north']={'uv':uv(16,16,16,14),'texture':'#t'}
E[1]['faces']['west']={'uv':uv(0,18,8,14),'texture':'#t'}; E[1]['faces']['east']={'uv':uv(5,18,8,14),'texture':'#t'}
gl={'from':[0,2,7.98],'to':[16,16,7.98],'faces':{'north':{'uv':uv(16,16,16,14),'texture':'#g','neoforge_data':{'block_light':15,'sky_light':15}}}}
def w(p,o): json.dump(o,open(A+p,'w'),separators=(',',':'))
w('models/block/ship_life_support.json',{'parent':'block/block','render_type':'minecraft:cutout','textures':{'t':t('ship_life_support'),'g':t('ship_life_support_glow'),'particle':t('ship_armor_plain')},'elements':E+[gl]})
w('models/item/ship_life_support.json',{'parent':t('ship_life_support')})
w('blockstates/ship_life_support.json',{'variants':{f'facing={f}':{'model':t('ship_life_support'),**({'y':r} if r else {})} for f,r in (('north',0),('east',90),('south',180),('west',270))}})
json.dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'spacecraft:ship_life_support'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},open(R+'data/spacecraft/loot_table/blocks/ship_life_support.json','w'))
def add(p,vals,ind):
    s=open(p).read()
    for v in vals:
        if json.dumps(v) in s: continue
        i=s.rindex(']'); j=len(s[:i].rstrip()); s=s[:j]+',\n  '+json.dumps(v)+'\n '+s[i:]
    json.loads(s); open(p,'w').write(s)
for q in ('mineable/pickaxe','needs_iron_tool'): add(R+f'data/minecraft/tags/block/{q}.json',['spacecraft:ship_life_support'],1)
def lang(l,d):
    p=A+f'lang/{l}.json'; s=open(p).read(); c=json.loads(s)
    new={k:v for k,v in d.items() if k not in c}
    if new: s=s.rstrip()[:-1].rstrip()+',\n'+',\n'.join(' '+json.dumps(k)+': '+json.dumps(v,ensure_ascii=False) for k,v in new.items())+'\n}\n'; json.loads(s); open(p,'w').write(s)
lang('pt_br',{'block.spacecraft.ship_life_support':'Suporte de Vida'}); lang('en_us',{'block.spacecraft.ship_life_support':'Life Support'})
m.i.resize((512,512),Image.NEAREST).save('/tmp/vida.png')
