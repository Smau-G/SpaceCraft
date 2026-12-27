"""Texturas e modelos do casco da nave habitavel. Tudo em 16 px por bloco, sem redimensionar nada."""
import json, os
from PIL import Image
R='/home/user/spacecraft/src/main/resources/'
A=R+'assets/spacecraft/'
T=A+'textures/block/'
hx=lambda s:tuple(int(s[i:i+2],16) for i in (0,2,4))+(255,)
# do escuro ao claro; sombra puxa para o azul, luz para o quente
DARK=[hx(c) for c in ('14161d','1c1f28','262a34','313640','3d434d','4d545e','656c74')]
WHITE=[hx(c) for c in ('3c424e','6b727c','8f959b','aeb2b4','c6c8c6','d9d9d4','ebe9e2')]
OR=[hx(c) for c in ('7a3416','b5561c','f08a2e','ffc066','fff0c0')]
YE=[hx(c) for c in ('8a5a12','c98a1c','eab02e','f8d060')]
LT=[hx(c) for c in ('8fb8c8','d8f4ff','ffffff')]

class Im:
    def __init__(s,w,h,c): s.i=Image.new('RGBA',(w,h),c); s.w=w; s.h=h
    def p(s,x,y,c): s.i.putpixel((x%s.w,y%s.h),c)
    def r(s,x,y,w,h,c):
        for j in range(h):
            for i in range(w): s.p(x+i,y+j,c)

def plate(m,P,x,y,w,h,t,style=''):
    """Chapa com junta escura a direita e embaixo, fio de luz em cima e a esquerda, sombra do outro lado."""
    m.r(x,y,w,h,P[t]); 
    m.r(x+w-1,y,1,h,P[0]); m.r(x,y+h-1,w,1,P[0])
    W,H=w-1,h-1
    m.r(x,y,W,1,P[min(6,t+1)]); m.r(x,y,1,H,P[min(6,t+1)])
    m.r(x+W-1,y+1,1,H-1,P[t-1]); m.r(x+1,y+H-1,W-1,1,P[t-1])
    if 'c' in style: # cantos cortados
        for a,b in ((x,y),(x+W-1,y),(x,y+H-1),(x+W-1,y+H-1)): m.p(a,b,P[0])
    if 'r' in style: # rebites com ponto de luz
        for a,b in ((x+2,y+2),(x+W-4,y+2),(x+2,y+H-4),(x+W-4,y+H-4)): m.p(a,b,P[min(6,t+2)]); m.p(a+1,b+1,P[max(0,t-2)])
    if 'v' in style: # grelha
        for k in range(y+3,y+H-3,3): m.r(x+3,k,W-6,1,P[0]); m.r(x+3,k+1,W-6,1,P[min(6,t+1)])
    if 'h' in style: # escotilha rebaixada
        a,b,c,d=x+3,y+3,W-6,H-6
        m.r(a,b,c,d,P[t-1]); m.r(a,b,c,1,P[0]); m.r(a,b,1,d,P[0]); m.r(a,b+d-1,c,1,P[min(6,t+1)]); m.r(a+c-1,b,1,d,P[min(6,t+1)])
        m.r(a+c-4,b+d//2,2,1,P[min(6,t+2)])
    if 'k' in style: # calha horizontal
        m.r(x+1,y+H//2,W-2,1,P[0]); m.r(x+1,y+H//2+1,W-2,1,P[min(6,t+1)])
    if 'd' in style: # desgaste: riscos curtos na borda de cima
        m.r(x+4,y+1,3,1,P[min(6,t+1)]); m.r(x+W-7,y+1,2,1,P[min(6,t+1)]); m.r(x+3,y+H-2,4,1,P[max(0,t-2)])

LAY=[(0,0,22,14,3,'rd'),(22,0,18,9,2,'k'),(40,0,24,18,3,'cd'),(22,9,18,20,4,'r'),(0,14,12,26,2,'v'),(12,14,10,15,3,''),(40,18,13,13,2,'h'),(53,18,11,22,4,'d'),
     (12,29,28,11,3,'k'),(40,31,13,9,3,''),(0,40,18,24,4,'rd'),(18,40,24,13,2,''),(18,53,12,11,3,'v'),(30,53,12,11,3,''),(42,40,22,16,3,'rc'),(42,56,22,8,2,'k')]
def big(P,name,marks):
    m=Im(64,64,P[0])
    for l in LAY: plate(m,P,*l)
    marks(m)
    for v in range(4):
        for u in range(4): m.i.crop((u*16,v*16,u*16+16,v*16+16)).save(f'{T}{name}_{u}{v}.png')
    return m.i
def dm(m):
    for x in (20,24,28,32,36): m.r(x,46,2,1,LT[1])          # vigias pequenas
    m.r(56,30,4,2,OR[1]); m.r(56,30,4,1,OR[2]); m.r(44,60,6,1,OR[1])
def wm(m):
    for i in range(12): m.p(20+i,44+0,OR[2] if i<10 else WHITE[2])
    m.r(20,45,10,1,OR[1]); m.r(55,24,5,1,WHITE[1]); m.r(55,26,3,1,WHITE[1]); m.r(43,47,8,1,WHITE[1])
    for x in (20,24,28): m.r(x,48,2,2,WHITE[0])
D=big(DARK,'ship_armor',dm); W=big(WHITE,'ship_armor_white',wm)

def simple(P,name):
    m=Im(16,16,P[3]); plate(m,P,0,0,16,16,3,'rd'); m.i.save(T+name+'.png')
simple(DARK,'ship_armor_plain'); simple(WHITE,'ship_armor_white_plain')
# faixa de aviso: listras de 4 px na diagonal, moldura escura
m=Im(16,16,DARK[0])
for y in range(16):
    for x in range(16):
        k=(x+y)%8; m.p(x,y,YE[2] if k<4 else DARK[1])
        if k==0: m.p(x,y,YE[3])
        if k==3: m.p(x,y,YE[1])
m.r(0,0,16,2,DARK[2]); m.r(0,14,16,2,DARK[2]); m.r(0,0,16,1,DARK[4]); m.r(0,2,16,1,DARK[0]); m.r(0,13,16,1,DARK[0]); m.r(0,15,16,1,DARK[0])
for x,y in ((3,6),(4,6),(10,9),(11,10),(12,5)): m.p(x,y,YE[0] if (x+y)%8<4 else DARK[2])
m.i.save(T+'ship_hazard.png')
# nervuras: tubos horizontais e bracadeiras
m=Im(16,16,DARK[0])
for y,h in ((0,5),(5,3),(8,5),(13,3)):
    m.r(0,y,16,1,DARK[5] if h>3 else DARK[3]); m.r(0,y+1,16,h-2,DARK[3] if h>3 else DARK[2])
    if h>3: m.r(0,y+h-2,16,1,DARK[2])
    m.r(0,y+h-1,16,1,DARK[0])
for y in (0,8): m.r(4,y,3,4,DARK[4]); m.r(4,y,3,1,DARK[6]); m.r(7,y,1,4,DARK[1]); m.p(5,y+2,DARK[1])
m.r(11,5,2,2,OR[1]); m.p(11,5,OR[2]); m.i.save(T+'ship_ribs.png')
# luzes de navegacao na chapa escura
m=Im(16,16,DARK[3]); plate(m,DARK,0,0,16,16,3,'')
g=Im(16,16,(0,0,0,0))
for x in (3,10):
    m.r(x-1,6,5,4,DARK[0]); m.r(x-1,10,5,1,DARK[5]); 
    for q in (m,g): q.r(x,7,3,2,LT[1]); q.r(x,7,2,1,LT[2]); q.p(x+2,8,LT[0])
m.i.save(T+'ship_lights.png'); g.i.save(T+'ship_lights_glow.png')
# motor: duas camaras por bloco, juntas viram uma parede acesa
def engine(on):
    m=Im(16,16,DARK[1]); g=Im(16,16,(0,0,0,0))
    m.r(0,0,16,1,DARK[4]); m.r(0,15,16,1,DARK[0])
    for x in (1,9):
        m.r(x-1,1,8,14,DARK[2]); m.r(x-1,1,1,14,DARK[4]); m.r(x+6,1,1,14,DARK[0])
        m.r(x,2,6,12,DARK[0])
        if on:
            for q in (m,g):
                q.r(x,2,6,12,OR[1]); q.r(x+1,3,4,10,OR[2]); q.r(x+1,4,4,8,OR[3]); q.r(x+2,5,2,6,OR[4])
                for a,b in ((x,2),(x+5,2),(x,13),(x+5,13)): q.p(a,b,OR[0])
                q.r(x,8,6,1,OR[1]) ; q.r(x+1,8,4,1,OR[2])
        else:
            m.r(x+1,3,4,10,hx('1a1310')); m.r(x+2,5,2,6,hx('33201a')); m.r(x,8,6,1,DARK[3])
    return m,g
for on in (0,1):
    m,g=engine(on); m.i.save(T+('ship_engine_on.png' if on else 'ship_engine.png'))
    if on: g.i.save(T+'ship_engine_glow.png')
def w(p,o): os.makedirs(os.path.dirname(A+p),exist_ok=True); json.dump(o,open(A+p,'w'),separators=(',',':'))
t=lambda n:'spacecraft:block/'+n
names=[]
# ---- chapas grandes: 4 x 4 x 4 blocos, a parte vem da posicao em que o bloco foi posto
for n in ('ship_armor','ship_armor_white'):
    v={}
    for x in range(4):
        for y in range(4):
            for z in range(4):
                q=f'{n}_{x}{y}{z}'; i=3-y
                w(f'models/block/{q}.json',{'parent':'block/cube','textures':{'particle':t(f'{n}_{x}{i}'),
                  'north':t(f'{n}_{3-x}{i}'),'south':t(f'{n}_{x}{i}'),'east':t(f'{n}_{3-z}{i}'),'west':t(f'{n}_{z}{i}'),'up':t(f'{n}_{x}{z}'),'down':t(f'{n}_{x}{3-z}')}})
                v[f'px={x},py={y},pz={z}']={'model':t(q)}
    w(f'blockstates/{n}.json',{'variants':v}); w(f'models/item/{n}.json',{'parent':t(f'{n}_000')})
# ---- rampa de casco: degraus de 1 pixel, sem imagem torta
def el(x0,y0,z0,x1,y1,z1,faces):
    f={}
    uv={'up':[x0,z0,x1,z1],'down':[x0,16-z1,x1,16-z0],'north':[16-x1,16-y1,16-x0,16-y0],'south':[x0,16-y1,x1,16-y0],'west':[z0,16-y1,z1,16-y0],'east':[16-z1,16-y1,16-z0,16-y0]}
    for k in faces:
        o={'uv':uv[k],'texture':'#t'}
        if (k,{'up':y1,'down':y0,'north':z0,'south':z1,'west':x0,'east':x1}[k]) in (('up',16),('down',0),('north',0),('south',16),('west',0),('east',16)): o['cullface']=k
        f[k]=o
    return {'from':[x0,y0,z0],'to':[x1,y1,z1],'faces':f}
S=2
# escada do vanilla sem giro sobe para o leste
def slope(kind):
    e=[]
    for y in range(0,16,S):
        d='' if y else 'd'
        fs=lambda *k:[*k]+(['down'] if y==0 else [])
        if kind=='straight':
            e.append(el(y,y,0,16,y+S,16,fs('west','north','south','east')))
            e.append(el(y,y+S,0,min(16,y+S),y+S,16,['up'])) if 0 else None
        elif kind=='outer': e.append(el(y,y,y,16,y+S,16,fs('west','north','south','east')))
        else:
            e.append(el(y,y,0,16,y+S,16,fs('west','north','south','east')))
            if y: e.append(el(0,y,y,y,y+S,16,fs('north','south','west')))
        # so a faixa de cima que fica a mostra
        if kind=='straight': e.append(el(y,y+S-0.001 if 0 else y,0,y+S,y+S,16,['up']))
        elif kind=='outer': e.append(el(y,y,y,16,y+S,y+S,['up'])); e.append(el(y,y,y+S,y+S,y+S,16,['up'])) if y+S<16 else None
        else: e.append(el(y,y,0,y+S,y+S,y+S,['up'])); e.append(el(0,y,y,y+S,y+S,y+S,['up']))
    return [k for k in e if k]
KIND={'straight':'','outer_right':'_outer','outer_left':'_outer','inner_right':'_inner','inner_left':'_inner'}
stairs=json.load(open('/home/user/hab/arte/stairs.json'))
for n in ('ship_armor','ship_armor_white'):
    for k in ('straight','outer','inner'):
        w(f'models/block/{n}_slope{"" if k=="straight" else "_"+k}.json',{'parent':'block/block','ambientocclusion':False,'textures':{'t':t(n+'_plain'),'particle':t(n+'_plain')},'elements':slope(k)})
    v={}
    for key,o in stairs['variants'].items():
        o=dict(o); o['model']=o['model'].replace('minecraft:block/oak_stairs',t(n+'_slope')); v[key]=o
    w(f'blockstates/{n}_slope.json',{'variants':v}); w(f'models/item/{n}_slope.json',{'parent':t(n+'_slope')})
    w(f'models/block/{n}_slab.json',{'parent':'block/slab','textures':{k:t(n+'_plain') for k in ('top','bottom','side')}})
    w(f'models/block/{n}_slab_top.json',{'parent':'block/slab_top','textures':{k:t(n+'_plain') for k in ('top','bottom','side')}})
    w(f'models/block/{n}_plain.json',{'parent':'block/cube_all','textures':{'all':t(n+'_plain')}})
    w(f'blockstates/{n}_slab.json',{'variants':{'type=bottom':{'model':t(n+'_slab')},'type=top':{'model':t(n+'_slab_top')},'type=double':{'model':t(n+'_plain')}}}); w(f'models/item/{n}_slab.json',{'parent':t(n+'_slab')})
# ---- blocos simples
glow=lambda tex,f:{'from':[0,0,0],'to':[16,16,16],'faces':{k:{'uv':[0,0,16,16],'texture':'#g','cullface':k,'neoforge_data':{'block_light':15,'sky_light':15}} for k in f}}
base=lambda f:{'from':[0,0,0],'to':[16,16,16],'faces':{k:{'uv':[0,0,16,16],'texture':'#'+s,'cullface':k} for k,s in f.items()}}
allf=('north','south','east','west','up','down')
w('models/block/ship_hazard.json',{'parent':'block/cube_column','textures':{'side':t('ship_hazard'),'end':t('ship_armor_plain')}})
w('models/block/ship_ribs.json',{'parent':'block/cube_all','textures':{'all':t('ship_ribs')}})
for n in ('ship_hazard','ship_ribs','ship_lights'):
    w(f'blockstates/{n}.json',{'variants':{'':{'model':t(n)}}}); w(f'models/item/{n}.json',{'parent':t(n)})
w('models/block/ship_lights.json',{'parent':'block/block','render_type':'minecraft:cutout','textures':{'b':t('ship_lights'),'g':t('ship_lights_glow'),'particle':t('ship_lights')},'elements':[base({k:'b' for k in allf}),glow('g',allf)]})
for on in (0,1):
    n='ship_engine'+('_on' if on else '')
    tx={'f':t('ship_engine_on' if on else 'ship_engine'),'s':t('ship_ribs'),'b':t('ship_armor_plain'),'particle':t('ship_ribs')}
    e=[base({'north':'f','south':'b','east':'s','west':'s','up':'s','down':'s'})]
    if on: tx['g']=t('ship_engine_glow'); e.append(glow('g',['north']))
    w(f'models/block/{n}.json',{'parent':'block/block','render_type':'minecraft:cutout','textures':tx,'elements':e})
rot={'north':{},'east':{'y':90},'south':{'y':180},'west':{'y':270},'up':{'x':270},'down':{'x':90}}
w('blockstates/ship_engine.json',{'variants':{f'facing={f},lit={l}':{'model':t('ship_engine'+('_on' if l=='true' else '')),**r} for f,r in rot.items() for l in ('true','false')}})
w('models/item/ship_engine.json',{'parent':t('ship_engine')})

# ---- rampa: chapa com ranhuras de piso por dentro, moldura
m=Im(16,16,DARK[3])
for y in range(0,16,4): m.r(0,y,16,1,DARK[5]); m.r(0,y+1,16,2,DARK[4]); m.r(0,y+3,16,1,DARK[1])
for y in range(0,16,8):
    for x in (2,10): m.r(x,y+1,4,1,DARK[6]); m.r(x,y+2,4,1,DARK[2])
m.i.save(T+'ship_ramp.png')
m=Im(16,16,DARK[3]); plate(m,DARK,0,0,16,16,3,'')
for x in range(16):
    for y in range(6,10):
        k=(x+y)%8; m.p(x,y,YE[2] if k<4 else DARK[1])
m.r(0,5,16,1,DARK[0]); m.r(0,10,16,1,DARK[5]); m.i.save(T+'ship_ramp_out.png')
w('models/block/ship_ramp.json',{'parent':'block/cube','textures':{'particle':t('ship_ramp'),'north':t('ship_ramp_out'),'south':t('ship_ramp'),'east':t('ship_armor_plain'),'west':t('ship_armor_plain'),'up':t('ship_armor_plain'),'down':t('ship_armor_plain')}})
w('blockstates/ship_ramp.json',{'variants':{f'facing={f}':{'model':t('ship_ramp'),**rot[f]} for f in ('north','south','east','west')}}); w('models/item/ship_ramp.json',{'parent':t('ship_ramp')})
w('blockstates/ship_ramp_step.json',{'variants':{'':{'model':'minecraft:block/air'}}})
# ---- asa solar. folha 64x32: frente azul 48x8, costas 48x8 embaixo, mastro e caixa
BL=[hx(c) for c in ('0e1a3c','1a2f68','2a4a96','4a74c4','9cc0ee')]; GO=[hx(c) for c in ('6a5a3a','a08a58','d0bc88')]
m=Im(64,32,(0,0,0,0))
for y0,back in ((0,0),(8,1)):
    if back: m.r(0,8,48,8,GO[1]); 
    else: m.r(0,0,48,8,BL[1])
    for c in range(6):
        x=c*8
        if back: m.r(x,y0,8,1,GO[2]); m.r(x+7,y0,1,8,GO[0]); m.r(x+2,y0+3,3,2,GO[0])
        else:
            m.r(x,0,8,8,BL[2]); m.r(x+7,0,1,8,BL[0]); m.r(x,3,8,1,BL[1]); m.r(x,7,8,1,BL[0]); m.r(x+3,0,1,8,BL[1]); m.r(x,0,3,1,BL[3]); m.p(x,0,BL[4]); m.p(x+1,1,BL[3]); m.r(x+4,4,2,1,BL[3])
for i in range(16): # mastro treliçado
    m.r(i,16,1,3,DARK[4]); m.p(i,16,DARK[6]); m.p(i,18,DARK[2])
    if i%4==1: m.p(i,17,WHITE[5])
m.r(48,0,8,2,WHITE[4]); m.r(48,2,8,2,WHITE[2])
os.makedirs(A+'textures/entity',exist_ok=True); m.i.save(A+'textures/entity/ship_solar_wing.png')
m=Im(16,16,DARK[3]); plate(m,DARK,0,0,16,16,3,'r'); m.r(3,5,10,6,DARK[0]); m.r(4,6,8,4,BL[1]); m.r(4,6,8,1,BL[3]); m.r(4,8,8,1,BL[0]); m.r(3,11,10,1,DARK[5]); m.i.save(T+'ship_solar_wing.png')
w('models/block/ship_solar_wing.json',{'parent':'block/orientable','textures':{'front':t('ship_solar_wing'),'side':t('ship_ribs'),'top':t('ship_armor_plain')}})
w('blockstates/ship_solar_wing.json',{'variants':{f'facing={f}':{'model':t('ship_solar_wing'),**r} for f,r in rot.items()}}); w('models/item/ship_solar_wing.json',{'parent':t('ship_solar_wing')})
# ---- painel de comando: mesa inclinada com tela
m=Im(16,16,DARK[0]); 
m.r(0,0,16,16,DARK[2]); m.r(1,1,14,10,DARK[0]); C=[hx(c) for c in ('0c2430','145064','2a8fb0','6fe3f0')]
m.r(2,2,12,8,C[0])
for x,y in ((7,2),(8,2),(5,3),(6,3),(9,3),(10,3),(4,4),(11,4),(3,5),(12,5),(3,6),(12,6),(4,7),(11,7),(5,8),(6,8),(9,8),(10,8),(7,9),(8,9)): m.p(x,y,C[1])
m.r(7,5,2,2,OR[2]); m.p(7,5,OR[3]); m.p(12,5,C[3]); m.p(4,7,C[3]); m.r(9,4,1,1,C[2])
for x,c in ((2,OR[2]),(4,C[3]),(6,WHITE[5]),(8,WHITE[5]),(10,C[3]),(12,YE[2])): m.r(x,12,1,2,c); m.r(x+1,12,1,2,DARK[0])
m.i.save(T+'ship_helm_screen.png')
g=Im(16,16,(0,0,0,0)); 
for y in range(2,10):
    for x in range(2,14): g.p(x,y,m.i.getpixel((x,y)))
g.i.save(T+'ship_helm_glow.png')
f1=lambda uv,tx,**k:{'uv':uv,'texture':tx,**k}
allb=lambda a,b,tx:{'from':a,'to':b,'faces':{k:f1([a[0],16-b[1],b[0],16-a[1]] if k in('north','south') else [a[2],16-b[1],b[2],16-a[1]] if k in('east','west') else [a[0],a[2],b[0],b[2]],tx) for k in allf}}
ro={'angle':22.5,'axis':'x','origin':[8,12,8]}
# frente da nave = norte; a tela olha para quem esta ao sul
top={'from':[0,11,1],'to':[16,13,15],'rotation':ro,'faces':{**{k:f1([0,0,16,2],'#p') for k in allf},'up':f1([0,0,16,16],'#s')}}
gl={'from':[0,13.02,1],'to':[16,13.02,15],'rotation':ro,'faces':{'up':f1([0,0,16,16],'#g',neoforge_data={'block_light':15,'sky_light':15})}}
w('models/block/ship_helm.json',{'parent':'block/block','render_type':'minecraft:cutout','textures':{'p':t('ship_armor_white_plain'),'d':t('ship_ribs'),'s':t('ship_helm_screen'),'g':t('ship_helm_glow'),'particle':t('ship_armor_plain')},
 'elements':[allb([2,0,3],[14,2,13],'#d'),allb([4,2,5],[12,11,11],'#d'),allb([1,8,3],[3,12,13],'#p'),allb([13,8,3],[15,12,13],'#p'),top,gl]})
# ---- etiquetas, drops, nomes
B=['ship_helm','ship_armor','ship_armor_white','ship_armor_slope','ship_armor_white_slope','ship_armor_slab','ship_armor_white_slab','ship_hazard','ship_ribs','ship_lights','ship_engine','ship_solar_wing','ship_ramp']
def tag(p,add):
    q=R+'data/'+p; d=json.load(open(q)) if os.path.exists(q) else {'values':[]}
    d['values']+= [a for a in add if a not in d['values']]; os.makedirs(os.path.dirname(q),exist_ok=True); json.dump(d,open(q,'w'),indent=1)
S1=['spacecraft:'+b for b in B]
tag('spacecraft/tags/block/ship_hull.json',S1[1:]); tag('spacecraft/tags/block/airtight.json',S1[1:]); tag('minecraft/tags/block/mineable/pickaxe.json',S1); tag('minecraft/tags/block/needs_iron_tool.json',S1)
tag('minecraft/tags/block/stairs.json',S1[3:5]); tag('minecraft/tags/block/slabs.json',S1[5:7])
os.makedirs(R+'data/spacecraft/loot_table/blocks',exist_ok=True)
for b in B:
    e={'type':'minecraft:item','name':'spacecraft:'+b}
    if b.endswith('slab'): e['functions']=[{'function':'minecraft:set_count','count':2,'add':False,'conditions':[{'condition':'minecraft:block_state_property','block':'spacecraft:'+b,'properties':{'type':'double'}}]}]
    json.dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[e],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},open(R+f'data/spacecraft/loot_table/blocks/{b}.json','w'))
N={'ship_armor':('Blindagem Escura','Dark Ship Armor'),'ship_armor_white':('Blindagem Branca','White Ship Armor'),'ship_armor_slope':('Rampa de Blindagem Escura','Dark Armor Slope'),'ship_armor_white_slope':('Rampa de Blindagem Branca','White Armor Slope'),
'ship_armor_slab':('Laje de Blindagem Escura','Dark Armor Slab'),'ship_armor_white_slab':('Laje de Blindagem Branca','White Armor Slab'),'ship_hazard':('Faixa de Aviso','Hazard Stripes'),'ship_ribs':('Tubulação do Casco','Hull Piping'),'ship_lights':('Luzes de Navegação','Running Lights'),
'ship_engine':('Motor de Nave','Ship Engine'),'ship_solar_wing':('Asa Solar','Solar Wing'),'ship_ramp':('Rampa de Embarque','Boarding Ramp')}
for i,l in enumerate(('pt_br','en_us')):
    p=A+f'lang/{l}.json'; d=json.load(open(p)); d.update({'block.spacecraft.'+k:v[i] for k,v in N.items()}); d['spacecraft.habitat.ramp_locked']=('A rampa fica travada em voo','The ramp is locked in flight')[i]; json.dump(d,open(p,'w'),ensure_ascii=False,indent=2)

import random
rnd=random.Random(5); g0=[[0]*64 for _ in range(64)]
for size,amp in ((16,5),(8,3),(4,2),(2,1)):
    n=64//size; c=[[rnd.random() for _ in range(n)] for _ in range(n)]
    for y in range(64):
        for x in range(64): g0[y][x]+=amp*c[y//size][x//size] if size<8 else amp*(c[y//size][x//size]*.5+c[(y+size//2)//size%n][(x+size//2)//size%n]*.5)
m=Im(64,64,(255,255,255,255)); lo=min(map(min,g0)); hi=max(map(max,g0))
for y in range(64):
    for x in range(64):
        k=int((g0[y][x]-lo)/(hi-lo)*5.99); v=(168,188,206,224,240,255)[k]; m.p(x,y,(v,v,v,(0,90,150,200,235,255)[k]))
os.makedirs(A+'textures/environment',exist_ok=True); m.i.save(A+'textures/environment/ship_dust.png')
m=Image.open(A+'textures/environment/ship_dust.png'); m.putpixel((0,0),(236,236,236,255)); m.save(A+'textures/environment/ship_dust.png')

# folha para olhar: 4x sem borrar
s=Image.new('RGBA',(64*3+16*8+8,136),(90,120,160,255)); s.paste(D,(0,0)); s.paste(W,(68,0)); s.paste(D,(0,68)); s.paste(D,(64,68)); s.paste(W,(128,68))
for i,n in enumerate(('ship_hazard','ship_ribs','ship_lights','ship_engine','ship_engine_on','ship_ramp','ship_ramp_out','ship_armor_plain','ship_armor_white_plain','ship_solar_wing','ship_helm_screen')):
    q=Image.open(T+n+'.png'); X=200+(i%6)*17; Y=(i//6)*36
    for a in range(2): s.paste(q,(X,Y+a*16)) 
s.resize((s.width*4,s.height*4),Image.NEAREST).save('/tmp/casco.png')
