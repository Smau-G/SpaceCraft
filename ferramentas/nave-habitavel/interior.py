from comum import *
import sys
t=lambda n:'spacecraft:block/'+n
def w(p,o): json.dump(o,open(A+p,'w'),separators=(',',':'))
# parede interna, 2 x 2 blocos: estofado claro em cima, corrimao, chapa mais escura embaixo
CR=[hx(c) for c in ('4a4740','7d786c','a39c8c','bdb6a4','d0cab8','dfdac9','ece8da')]
m=Im(32,32,CR[3])
def pad(x,y,W_,H_):
    m.r(x,y,W_,H_,CR[4]); m.r(x,y,W_,1,CR[6]); m.r(x,y,1,H_,CR[5]); m.r(x,y+H_-1,W_,1,CR[2]); m.r(x+W_-1,y,1,H_,CR[2])
    m.r(x+1,y+1,W_-2,1,CR[5]); m.r(x+1,y+H_-2,W_-2,1,CR[3])
    for a,b in ((x,y),(x+W_-1,y),(x,y+H_-1),(x+W_-1,y+H_-1)): m.p(a,b,CR[1])
m.r(0,0,32,32,CR[1])
for x in (0,16): pad(x,0,15,9); pad(x,10,15,9)
for x,y in ((7,4),(23,4),(7,14),(23,14)): m.p(x,y,CR[2]); m.p(x,y-1,CR[3]); m.p(x+1,y+1,CR[6])
m.r(0,19,32,1,CR[0]); m.r(0,20,32,2,DARK[5]); m.r(0,20,32,1,DARK[6]); m.r(0,22,32,1,DARK[1])
for x in (3,19): m.r(x,19,2,4,DARK[3]); m.p(x,20,WHITE[5])
plate(m,DARK,0,23,20,9,4,''); plate(m,DARK,20,23,12,9,4,'')
for y in (25,27,29): m.r(23,y,6,1,DARK[1]); m.r(23,y+1,6,1,DARK[5])
m.r(3,26,4,2,OR[1]); m.r(3,26,4,1,OR[2]); m.r(9,26,7,1,DARK[2]); m.r(9,28,5,1,DARK[2])
for u in (0,1):
    for v in (0,1): m.i.crop((u*16,v*16,u*16+16,v*16+16)).save(T+f'ship_panel_{u}{v}.png')
top=Im(16,16,CR[3]); 
for x in (0,8): top.r(x,0,7,16,CR[4]); top.r(x,0,1,16,CR[5]); top.r(x+7,0,1,16,CR[2])
top.r(0,15,16,1,CR[2]); top.r(0,0,16,1,CR[5]); top.i.save(T+'ship_panel_top.png')
v={}
for x in (0,1):
    for y in (0,1):
        for z in (0,1):
            n=f'ship_panel_{x}{y}{z}'; r=1-y
            w(f'models/block/{n}.json',{'parent':'block/cube','textures':{'particle':t('ship_panel_top'),'south':t(f'ship_panel_{x}{r}'),'north':t(f'ship_panel_{1-x}{r}'),'west':t(f'ship_panel_{z}{r}'),'east':t(f'ship_panel_{1-z}{r}'),'up':t('ship_panel_top'),'down':t('ship_panel_top')}})
            for X in (x,x+2):
                for Y in (y,y+2):
                    for Z in (z,z+2): v[f'px={X},py={Y},pz={Z}']={'model':t(n)}
w('blockstates/ship_panel.json',{'variants':v}); w('models/item/ship_panel.json',{'parent':t('ship_panel_000')})
# piso: chapa antiderrapante com losangos
f=Im(16,16,DARK[3]); plate(f,DARK,0,0,16,16,3,'')
for y in range(2,14,3):
    for x in range(2,14,4):
        k=x+(2 if (y//3)%2 else 0)
        if k<13: f.r(k,y,2,1,DARK[5]); f.p(k,y+1,DARK[2]); f.p(k+1,y+1,DARK[2])
f.i.save(T+'ship_floor.png')
w('models/block/ship_floor.json',{'parent':'block/cube_column','textures':{'end':t('ship_floor'),'side':t('ship_ribs')}}); w('blockstates/ship_floor.json',{'variants':{'':{'model':t('ship_floor')}}}); w('models/item/ship_floor.json',{'parent':t('ship_floor')})
# etiquetas, drops, nomes, receitas
B=['ship_panel','ship_floor']
def add(p,vals):
    s=open(p).read()
    for q in vals:
        if json.dumps(q) in s: continue
        i=s.rindex(']'); j=len(s[:i].rstrip()); s=s[:j]+',\n  '+json.dumps(q)+'\n '+s[i:]
    json.loads(s); open(p,'w').write(s)
S1=['spacecraft:'+b for b in B]
for p in ('minecraft/tags/block/mineable/pickaxe','spacecraft/tags/block/ship_hull','spacecraft/tags/block/airtight'): add(R+f'data/{p}.json',S1)
for b in B: json.dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'spacecraft:'+b}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},open(R+f'data/spacecraft/loot_table/blocks/{b}.json','w'))
for l,d in (('pt_br',{'ship_panel':'Parede Interna','ship_floor':'Piso de Nave'}),('en_us',{'ship_panel':'Interior Panel','ship_floor':'Ship Floor'})):
    p=A+f'lang/{l}.json'; s=open(p).read()
    for k,x in d.items():
        if f'"block.spacecraft.{k}"' not in s: s=s.rstrip()[:-1].rstrip()+f',\n "block.spacecraft.{k}": '+json.dumps(x,ensure_ascii=False)+'\n}\n'
    json.loads(s); open(p,'w').write(s)
def sh(n,pat,key,c): json.dump({'type':'minecraft:crafting_shaped','category':'building','pattern':pat,'key':key,'result':{'id':'spacecraft:'+n,'count':c}},open(R+f'data/spacecraft/recipe/ship/{n}.json','w'),indent=1)
sh('ship_panel',['WAW','APA','WAW'],{'W':{'tag':'minecraft:wool'},'A':{'item':'spacecraft:aluminum_plate'},'P':{'item':'spacecraft:polymer'}},8)
sh('ship_floor',['SAS','A A','SAS'],{'S':{'item':'spacecraft:steel_plate'},'A':{'item':'spacecraft:aluminum_plate'}},8)
s=Image.new('RGBA',(64+20+16,64)); s.paste(m.i,(0,0)); s.paste(m.i,(32,0)); s.paste(m.i,(0,32)); s.paste(m.i,(32,32)); s.paste(f.i,(68,0)); s.paste(f.i,(84,0)); s.paste(f.i,(68,16)); s.paste(f.i,(84,16)); s.paste(top.i,(68,34)); s.resize((800,512),Image.NEAREST).save('/tmp/int.png')
