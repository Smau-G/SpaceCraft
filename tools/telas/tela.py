"""tela.py: samples of HUD and screens in three directions. Drawn at GUI pixel size (427x240), text and items drawn by the game."""
from px import *
import math, json
W,H=427,240
F35={'0':'757','1':'262','2':'616','3':'717'}
D35={'0':'###/#.#/#.#/#.#/###','1':'.#./##./.#./.#./###','2':'###/..#/###/#../###','3':'###/..#/.##/..#/###','4':'#.#/#.#/###/..#/..#','5':'###/#../###/..#/###','6':'###/#../###/#.#/###','7':'###/..#/.#./.#./.#.','8':'###/#.#/###/#.#/###','9':'###/#.#/###/..#/###',
 'A':'.#./#.#/###/#.#/#.#','R':'##./#.#/##./#.#/#.#','L':'#../#../#../#../###','T':'###/.#./.#./.#./.#.','V':'#.#/#.#/#.#/#.#/.#.','E':'###/#../##./#../###','C':'###/#../#../#../###','M':'#.#/###/###/#.#/#.#','O':'###/#.#/#.#/#.#/###','S':'.##/#../.#./..#/##.','K':'#.#/#.#/##./#.#/#.#','%':'#.#/..#/.#./#../#.#','N':'##./#.#/#.#/#.#/#.#','I':'###/.#./.#./.#./###','G':'###/#../#.#/#.#/###','U':'#.#/#.#/#.#/#.#/###','B':'##./#.#/##./#.#/##.','P':'###/#.#/###/#../#..','D':'##./#.#/#.#/#.#/##.','H':'#.#/#.#/###/#.#/#.#','F':'###/#../##./#../#..','-':'.../.../###/.../...',' ':'.../.../.../.../...','X':'#.#/#.#/.#./#.#/#.#','Q':'###/#.#/#.#/###/..#','Z':'###/..#/.#./#../###','J':'..#/..#/..#/#.#/###','W':'#.#/#.#/###/###/#.#','Y':'#.#/#.#/.#./.#./.#.'}
class S:
    def __init__(s): s.im=Image.new('RGBA',(W,H),(0,0,0,0)); s.text=[]; s.items=[]
    def p(s,x,y,c):
        x,y=int(x),int(y)
        if 0<=x<W and 0<=y<H: s.im.putpixel((x,y),rgb(c) if isinstance(c,str) else c)
    def r(s,x,y,w,h,c):
        for j in range(int(h)):
            for i in range(int(w)): s.p(x+i,y+j,c)
    def st(s,x,y,t,pal,flip=False):
        for j,r in enumerate(t.strip('\n').split('\n')):
            r=r.strip()
            if flip: r=r[::-1]
            for i,c in enumerate(r):
                if c in pal: s.p(x+i,y+j,pal[c])
    def line(s,x0,y0,x1,y1,c,dash=0):
        n=int(max(abs(x1-x0),abs(y1-y0))) or 1
        for i in range(n+1):
            if dash and i%dash>=dash*.6: continue
            s.p(round(x0+(x1-x0)*i/n),round(y0+(y1-y0)*i/n),c)
    def disc(s,cx,cy,r,fn):
        """fn(dx,dy,dist)->colour or None"""
        for y in range(int(cy-r-1),int(cy+r+2)):
            for x in range(int(cx-r-1),int(cx+r+2)):
                d=math.hypot(x-cx,y-cy)
                if d<=r+.3:
                    c=fn(x-cx,y-cy,d)
                    if c: s.p(x,y,c)
    def tiny(s,x,y,t,c):
        for ch in t:
            for j,r in enumerate(D35[ch].split('/')):
                for i,q in enumerate(r):
                    if q=='#': s.p(x+i,y+j,c)
            x+=4
    def t(s,x,y,t,c='FFFFFF',sh=0,al=-1): s.text.append([int(x),int(y),t,'FF'+c,sh,al])
    def it(s,id,x,y,n=''): s.items.append([id if ':' in id else 'spacecraft:'+id,int(x),int(y),str(n)])
    def out(s,name):
        p=ROOT+f'textures/gui/{name}.png'; os.makedirs(os.path.dirname(p),exist_ok=True); s.im.save(p)
        return {'tex':'gui/'+name,'text':s.text,'items':s.items}
PL={}   # planets as little discs, lit from the upper left
def planet(s,cx,cy,r,ramp,seed=1):
    q=random.Random(seed); spots=[(q.uniform(-r,r),q.uniform(-r,r),q.uniform(.12,.3)*r) for _ in range(9)]
    def f(dx,dy,d):
        l=(-dx*.6-dy*.7)/r; v=len(ramp)//2+round(l*(len(ramp)/2))
        for a,b,c in spots:
            if math.hypot((dx-a)*.7,dy-b)<c: v-=1
        if d>r-.6 and l<.1: v-=1
        return ramp[max(0,min(len(ramp)-1,v))]
    s.disc(cx,cy,r,f)
EARTH=['#122A4E','#1D4A7C','#2F74A8','#4C9AC0','#8CC4D0','#DDEEEA']; MOON=['#4A4A50','#6A6A70','#8A8A8E','#AAA9A8','#C8C6C0','#E6E2D8']; MARS=['#5A2418','#813820','#A8502C','#C76C3E','#DE8E5A','#F0B888']
# =====================================================================  A : the game's own language
TK={'k':'#1A1A1E','w':'#F2F2EC','l':'#C9D2D6','m':'#8E9AA4','d':'#5C6670','c':'#58C4EE','b':'#2C86C8','h':'#C8F2FF','o':'#F08A2E','x':'#2B2B31','y':'#3A3A42'}
TANK='''
...kkk...
..kmldk..
.kwlcbmk.
.kwhcbmk.
.klhcbmk.
.klhcbdk.
.kmccbdk.
.kdbbddk.
..kkkkk..'''
TANKE='''
...kkk...
..kyyyk..
.kyxxxyk.
.kxxxxxk.
.kxxxxxk.
.kxxxxxk.
.kxxxxxk.
.kyxxxyk.
..kkkkk..'''
CEL={'k':'#1A1A1E','y':'#FFD84A','h':'#FFF6B8','o':'#D98A1C','x':'#2B2B31','z':'#3A3A42'}
BOLT='''
....kkk..
...khyk..
..khyk...
.khyykkk.
.kyyyyok.
..kkkyok.
...kyok..
...kok...
...kk....'''
BOLTE=BOLT.replace('h','x').replace('y','x').replace('o','x')
def half(full,empty,n):
    f=full.strip('\n').split('\n'); e=empty.strip('\n').split('\n'); return '\n'.join(a[:n]+b[n:] for a,b in zip(e,f))
def rowicons(s,x,y,full,empty,pal,val,right=False,n=10):
    for i in range(n):
        k=n-1-i if right else i
        s.st(x+k*8,y,full if i<int(val) else (half(full,empty,4) if right and i<val else empty),pal)
THER='''
..kkk..
.kwwwk.
.kwRwk.
.kwRwk.
.kwRwk.
.kwRwk.
.kwRwk.
.kwRwk.
kwRRRwk
kRRhRRk
kRRRRRk
.kRRRk.
..kkk..'''
def a_suit():
    s=S(); x=W//2
    rowicons(s,x+10,H-49,TANK,TANKE,TK,6.5,True); rowicons(s,x-91,H-49,BOLT,BOLTE,CEL,8)
    s.st(x-3,H-41,THER,{'k':'#1A1A1E','w':'#EDEDE6','R':'#4A9CE8','h':'#CFEAFF'})
    return s.out('a_suit')
def panelA(s,x,y,w,h):
    s.r(x+2,y,w-4,h,'#000000'); s.r(x,y+2,w,h-4,'#000000'); s.r(x+1,y+1,w-2,h-2,'#000000')
    s.r(x+3,y+3,w-4,h-4,'#555555'); s.r(x+1,y+3,w-4,h-6,'#FFFFFF'); s.r(x+3,y+1,w-6,h-4,'#FFFFFF'); s.r(x+2,y+2,w-6,h-6,'#FFFFFF')
    s.r(x+3,y+3,w-6,h-6,'#C6C6C6'); s.p(x+3,y+3,'#FFFFFF'); s.p(x+w-4,y+h-4,'#555555')
    for a,b in ((0,0),(1,0),(0,1),(w-1,h-1),(w-2,h-1),(w-1,h-2),(w-1,0),(w-2,0),(w-1,1),(0,h-1),(1,h-1),(0,h-2)): s.p(x+a,y+b,(0,0,0,0))
def slotA(s,x,y,w=18,h=18,f='#8B8B8B'):
    s.r(x,y,w,h,'#FFFFFF'); s.r(x,y,w-1,h-1,'#373737'); s.p(x+w-1,y,'#8B8B8B'); s.p(x,y+h-1,'#8B8B8B'); s.r(x+1,y+1,w-2,h-2,f)
INV=[('minecraft:bread',12),('steel_plate',18),('copper_wire',24),('basic_circuit',6),('lunar_ice',31),None,('oxygen_canister',3),None,None,('raw_aluminum',14),None,('titanium_ingot',9),('silicon',22),None,None,('fuel_canister',4),None,None,None,None,('mars_opal',2),None,None,None,None,None,None,('minecraft:iron_pickaxe',''),('minecraft:torch',64),('seal_patch',8),None,None,None,None,('space_ration',10),('star_map','')]
def inventory(s,x,y,slot):
    for i in range(36):
        a=x+i%9*18; b=y+i//9*18+(4 if i>=27 else 0); 
        if slot: slot(s,a,b)
        if INV[i]: s.it(INV[i][0],a+1,b+1,INV[i][1])
WAT=['#1E4C9A','#2A62B8','#3A7CD0','#5C9CE4','#9CC8F4']
def water(s,x,y,w,h,ramp=WAT,seed=3):
    q=random.Random(seed); s.r(x,y,w,h,ramp[1])
    for _ in range(w*h//9):
        a,b,l=q.randrange(w),q.randrange(h),q.randint(2,4); c=ramp[q.choice((0,0,2,2,3))]
        for i in range(l):
            if a+i<w: s.p(x+a+i,y+b,c)
    s.r(x,y,w,1,ramp[4]); s.r(x,y+1,w,1,ramp[3])
def bubbles(s,x,y,w,h,n,seed,c='#D8F0FF'):
    q=random.Random(seed)
    for _ in range(n):
        a,b=x+q.randrange(w-1),y+q.randrange(h-2); 
        if q.random()<.5: s.p(a,b,c)
        else: s.st(a-1,b-1,'.o.\no.o\n.o.',{'o':c})
def a_mach():
    s=S(); w,h=176,166; x,y=(W-w)//2,(H-h)//2; panelA(s,x,y,w,h)
    s.t(x+8,y+6,'Eletrolisador','404040'); s.t(x+8,y+73,'Inventário','404040'); inventory(s,x+7,y+83,slotA)
    # the bath: glass trough with two electrodes, like the brewing stand tells its story
    slotA(s,x+52,y+28,54,36,'#2A2E38'); water(s,x+53,y+37,52,26)
    for ex in (x+63,x+90):
        s.r(ex-1,y+22,6,34,'#373737'); s.r(ex,y+22,4,33,'#9A9AA2'); s.r(ex,y+22,1,33,'#E0E0E4'); s.r(ex+3,y+22,1,33,'#6A6A72')
    bubbles(s,x+54,y+38,17,22,9,4); bubbles(s,x+86,y+38,18,22,13,6)
    # wires to the bolt
    s.r(x+65,y+19,28,2,'#373737'); s.r(x+65,y+19,28,1,'#B4684A'); s.r(x+64,y+19,2,4,'#B4684A'); s.r(x+92,y+19,2,4,'#B4684A')
    s.st(x+75,y+15,BOLT,CEL)
    # water in, gases out
    def bottle(bx,by,fill,col,hi):
        slotA(s,bx,by,18,46,'#5A5A60')
        s.r(bx+1,by+1+44-fill,16,fill,col); s.r(bx+1,by+45-fill,16,1,hi)
        for k in range(0,fill,5): s.p(bx+3+(k*7)%12,by+44-k,hi)
        s.r(bx+2,by+2,1,40,'#FFFFFF70')
        for k in range(1,4): s.r(bx+12,by+45-k*11,5,1,'#373737')
    slotA(s,x+12,y+19,18,46,'#5A5A60'); water(s,x+13,y+34,16,30,seed=8); s.r(x+14,y+21,1,40,'#FFFFFF70')
    for k in range(1,4): s.r(x+24,y+64-k*11,5,1,'#373737')
    bottle(x+126,y+19,31,'#B8DCEC','#F0FCFF'); bottle(x+150,y+19,18,'#E8B0A0','#FFE6DC')
    arrow=lambda ax,ay,f:[s.r(ax+i,ay+3,1,3,'#FFFFFF' if i<f else '#8B8B8B') for i in range(11)]+[s.r(ax+11+j,ay+j,1,9-2*j,'#FFFFFF' if 11+j<f else '#8B8B8B') for j in range(5)]
    arrow(x+33,y+41,16); arrow(x+108,y+41,9)
    s.r(x+126,y+67,18,1,'#58A8D0'); s.r(x+150,y+67,18,1,'#D07858')
    return s.out('a_mach')
def xpbar(s,x,y,f,ramp):
    d,m,l,h=ramp; s.r(x,y,182,5,'#000000')
    for i in range(1,181):
        seg=i%9==0; on=i<182*f
        c=(d,m,l) if on else ('#1C1C20','#2E2E34','#3C3C44')
        s.p(x+i,y+1,c[2] if not seg else c[0]); s.p(x+i,y+2,c[1] if not seg else c[0]); s.p(x+i,y+3,c[1 if not on else 0] if not seg else c[0])
        if on and i%9 in(2,3): s.p(x+i,y+1,h)
    for a,b in ((0,0),(181,0),(0,4),(181,4)): s.p(x+a,y+b,(0,0,0,0))
PLT='''
.kkkkkkk.
kwwwwwwmk
kwlllllmk
kwlllllmk
kwlllllmk
kwlllllmk
kwlllllmk
kmmmmmmdk
.kkkkkkk.'''
CAN='''
..kkk....
.kwwkkkk.
.kkkoook.
kooooopk.
kohhhopk.
kohhhopk.
kooooopk.
kpppppqk.
.kkkkkk..'''
def a_ship():
    s=S(); x=W//2
    PP={'k':'#1A1A1E','w':'#FFFFFF','l':'#DAD8CE','m':'#A8A69E','d':'#74726C'}
    CP={'k':'#1A1A1E','o':'#E8782A','p':'#B4501C','q':'#7E3412','h':'#FFD9A8','w':'#C8C8CC'}
    EMP=lambda t:''.join('x' if c not in '.k\n' else c for c in t)
    for i in range(10):
        s.st(x-91+i*8,H-19,PLT if i<9 else EMP(PLT),{**PP,'x':'#2B2B31'})
        s.st(x+10+(9-i)*8,H-19,CAN if i<7 else EMP(CAN),{**CP,'x':'#2B2B31'})
    xpbar(s,x-91,H-28,.62,('#8A3A10','#D8641C','#F48A34','#FFC47A'))
    s.t(x,H-37,'38','FF9A44',2,0); s.t(x,H-50,'82 blocos do chão','FFFFFF',1,0)
    # boss bar: the trip itself, ground to space, with a tiny ship on it
    y=16; s.r(x-91,y,182,5,'#000000')
    for i in range(1,181):
        on=i<64; c=('#5A6CB4','#3A488C') if on else ('#2C2C34','#1E1E24'); s.p(x-91+i,y+1,c[0]); s.p(x-91+i,y+2,c[0] if on else c[1]); s.p(x-91+i,y+3,c[1])
        if i%18==0: s.r(x-91+i,y+1,1,3,'#14141A')
    planet(s,x-99,y+2,6,MOON,4)
    for a,b in ((95,0),(99,-3),(103,1),(100,5),(97,3)): s.p(x+a,y+b+1,'#FFFFFF')
    s.st(x-91+58,y-3,'..k..\n.kwk.\n.kwk.\nkwlwk\nkwlwk\nkomok\nk.f.k\n..f..',{'k':'#1A1A1E','w':'#F4F2EA','l':'#58C4EE','o':'#F08A2E','m':'#8E9AA4','f':'#FFD060'})
    s.t(x,5,'Saindo da Lua','FFFFFF',1,0)
    return s.out('a_ship')
PARCH=['#A8875A','#C2A26E','#D2B684','#DCC494','#E6D2A6']
def parchment(s,x,y,w,h,seed=2):
    q=random.Random(seed); s.r(x,y,w,h,PARCH[3])
    for _ in range(w*h//16):
        a,b,l=q.randrange(w),q.randrange(h),q.randint(2,5); c=PARCH[q.choice((2,2,4,4,4))]
        for i in range(l):
            if a+i<w: s.p(x+a+i,y+b,c)
    for i in range(w):
        for b,lv in ((0,1),(h-1,0),(1,2),(h-2,1)): s.p(x+i,y+b,PARCH[lv] if q.random()<.85 else PARCH[lv+1])
    for i in range(h):
        for a,lv in ((0,1),(w-1,0),(1,2),(w-2,1)): s.p(x+a,y+i,PARCH[lv] if q.random()<.85 else PARCH[lv+1])
    for a,b in ((0,0),(w-1,0),(0,h-1),(w-1,h-1),(w//3,0),(0,h//2),(w-1,h//3),(w*2//3,h-1)): s.p(x+a,y+b,(0,0,0,0))
def orbit(s,cx,cy,r,c,sq=.55,dash=0,a0=0,a1=360,w=1):
    last=None; k=0
    for a in range(int(a0*4),int(a1*4)):
        t=math.radians(a/4); p=(round(cx+r*math.cos(t)),round(cy+r*sq*math.sin(t)))
        if p==last: continue
        last=p; k+=1
        if dash and k%dash>=dash*.6: continue
        s.p(p[0],p[1],c); 
        if w>1: s.p(p[0],p[1]+1,c)
def route(s,pts,c,dash=5,out=None):
    """quadratic curve"""
    (x0,y0),(x1,y1),(x2,y2)=pts; n=400; last=None; k=0; L=[]
    for i in range(n+1):
        t=i/n; p=(round((1-t)**2*x0+2*t*(1-t)*x1+t*t*x2),round((1-t)**2*y0+2*t*(1-t)*y1+t*t*y2))
        if p!=last: L.append(p); last=p
    for k,p in enumerate(L):
        if k%dash<dash*.6:
            if out: s.p(p[0]+1,p[1]+1,out)
            s.p(p[0],p[1],c)
            if (k%dash)==0: s.p(p[0]+1,p[1],c)
def a_table():
    s=S(); w,h=176,178; x,y=(W-w)//2,(H-h)//2; panelA(s,x,y,w,h)
    s.t(x+8,y+6,'Mesa de Trajetória','404040'); inventory(s,x+7,y+95,slotA)
    slotA(s,x+66,y+18,103,72,'#5A4630'); parchment(s,x+68,y+20,99,68)
    cx,cy=x+88,y+58
    ink='#6A4A2C'; 
    keep=s.im.copy()
    for r in (17,34,56): orbit(s,cx,cy,r,'#A08058',.6)
    inn=s.im.crop((x+70,y+22,x+165,y+86)); s.im=keep; s.im.paste(inn,(x+70,y+22))
    s.disc(cx,cy,4,lambda a,b,d:'#E8A030' if d<3 else '#8A5020'); 
    for a in range(8): s.p(cx+round(6*math.cos(a*math.pi/4)),cy+round(6*math.sin(a*math.pi/4)),'#8A5020')
    e=(cx+27,cy-13); m=(cx+54,cy+9)
    route(s,(e,(cx+56,cy-26),m),'#B03020',6); planet(s,e[0],e[1],4,EARTH,3); planet(s,m[0],m[1],4,MARS,5); planet(s,cx-16,cy+5,2,['#8A6A40','#B8905A','#D8B47C'],1)
    s.st(m[0]-3,m[1]-13,'.rrr.\nrwwwr\nrwrwr\n.rrr.\n..r..\n..r..',{'r':'#B03020','w':'#F4E6C4'})
    # left: map slot, ship slot, trip choice
    slotA(s,x+8,y+20); s.it('star_map',x+9,y+21); slotA(s,x+32,y+20); s.it('flight_computer',x+33,y+21)
    def btn(bx,by,bw,t,on):
        s.r(bx,by,bw,14,'#000000'); s.r(bx+1,by+1,bw-2,12,'#5A5A5A'); s.r(bx+1,by+1,bw-2,11,'#A8A8A8' if not on else '#8E9CD0'); s.r(bx+2,by+2,bw-3,10,'#6F6F6F' if not on else '#6272B0'); s.t(bx+bw//2,by+3,t,'FFFFFF',1,0)
    btn(x+7,y+42,52,'Só ida',False); btn(x+7,y+57,52,'Ida e volta',True) if False else btn(x+7,y+57,52,'Com volta',True)
    s.it('fuel_canister',x+7,y+73,''); s.t(x+27,y+78,'× 14','404040')
    return s.out('a_table')
# =====================================================================  B : real instruments, painted metal
B=dict(k='#17120E',d='#33291F',m='#4C3E30',b='#5F4F3E',l='#84705A',h='#B79C78')
BR=dict(k='#17120E',d='#6E4A1A',m='#A87830',b='#C89840',l='#E4BE62',h='#FAE6A0')
CRE=['#8A8470','#C6BEA4','#E2DBC2','#F2EDDA']
def plateB(s,x,y,w,h,seed=1,screws=True):
    s.r(x+1,y,w-2,h,B['k']); s.r(x,y+1,w,h-2,B['k']); q=random.Random(seed)
    s.r(x+1,y+1,w-2,h-2,B['b']); s.r(x+1,y+1,w-2,1,B['h']); s.r(x+1,y+2,1,h-3,B['l']); s.r(x+1,y+h-2,w-2,1,B['d']); s.r(x+w-2,y+2,1,h-3,B['m'])
    for _ in range(w*h//70):      # worn paint, short brushed strokes
        a,b,l=q.randrange(3,max(4,w-8)),q.randrange(3,max(4,h-3)),q.randint(2,6); c=q.choice(('#594937','#665644','#594937'))
        for i in range(l): s.p(x+a+i,y+b,c)
    for a,b in ((1,1),(w-3,1),(1,h-3)): s.p(x+a+q.randint(0,1),y+b,B['h'])
    s.r(x+1,y+1,w-2,3,BR['b']); s.r(x+1,y+1,w-2,1,BR['h']); s.r(x+1,y+3,w-2,1,BR['d']); s.r(x+1,y+h-4,w-2,3,BR['m']); s.r(x+1,y+h-4,w-2,1,BR['l']); s.r(x+1,y+h-2,w-2,1,BR['d'])
    s.r(x+1,y+2,3,h-4,BR['b']); s.r(x+1,y+2,1,h-4,BR['l']); s.r(x+3,y+4,1,h-8,BR['d']); s.r(x+w-4,y+2,3,h-4,BR['m']); s.r(x+w-4,y+4,1,h-8,BR['l']); s.r(x+w-2,y+2,1,h-4,BR['d'])
    if screws:
        for a in (1,w-10):
            for b in (1,h-10): s.r(x+a,y+b,9,9,BR['b']); s.r(x+a,y+b,9,1,BR['h']); s.r(x+a,y+b,1,9,BR['l']); s.r(x+a,y+b+8,9,1,BR['d']); s.r(x+a+8,y+b,1,9,BR['d'])
        for a,b in ((4,4),(w-7,4),(4,h-7),(w-7,h-7)): s.st(x+a,y+b,'.kk.\nkhlk\nklmk\n.kk.',BR)
def dial(s,cx,cy,r,val,marks,red=None,label='',num=None,ndiv=10,needle='#C8321E'):
    """cream face, black ticks from -225 to 45 degrees, glass gleam"""
    def f(dx,dy,d):
        if d>r-.4: return B['k']
        if d>r-1.6: return BR['h'] if dx+dy<-r*.5 else BR['l'] if dx+dy<0 else BR['m'] if dx+dy<r*.7 else BR['d']
        if d>r-2.6: return BR['d']
        if d>r-3.6 and dx+dy<0: return CRE[1]
        return CRE[2]
    s.disc(cx,cy,r,f); A=lambda v:math.radians(-225+270*v)
    if red:
        for i in range(200):
            v=red[0]+(red[1]-red[0])*i/199
            for q in (r-4,r-5): s.p(round(cx+q*math.cos(A(v))),round(cy+q*math.sin(A(v))),'#C8482E')
    for i in range(ndiv+1):
        a=A(i/ndiv); big=i%(ndiv//marks if marks else 5)==0
        for q in range(4,7 if big else 5): s.p(round(cx+(r-q)*math.cos(a)),round(cy+(r-q)*math.sin(a)),'#26221C')
    if label: s.tiny(cx-len(label)*2+1,cy+r//2-2,label,'#6A6250')
    a=A(val); L=r-6
    for i in range(-3,L+1):
        px_,py=cx+i*math.cos(a),cy+i*math.sin(a); s.p(round(px_),round(py),needle)
        if i<L*.5: s.p(round(px_+.7*math.sin(a)),round(py-.7*math.cos(a)),needle)
    s.r(cx-1,cy-1,3,3,'#26221C'); s.p(cx-1,cy-1,'#7A766A')
    for i in range(3): s.p(cx-r//2-i+1,cy-r//2+i-1,'#FFFFFF')
def lamp(s,x,y,on,col):
    D={'g':('#1C3A20','#3E9A48','#8CE88A'),'r':('#4A1610','#D8402A','#FFB09A'),'a':('#4A3010','#E89A28','#FFE49A')}[col]
    s.st(x,y,'.kkkk.\nkabbbk\nkbbbbk\nkbbbbk\nkbbbck\n.kkkk.',{'k':B['k'],'a':D[2] if on else '#5A5E5C','b':D[1] if on else D[0],'c':D[0]})
def label(s,x,y,t):
    w=len(t)*4+3; s.r(x,y,w,9,B['k']); s.r(x+1,y+1,w-2,7,'#1E2022'); s.tiny(x+2,y+2,t,'#E8E2CC')
def b_suit():
    s=S(); x,y=6,H-58
    # wrist strap behind, plate with two instruments
    s.r(x+18,y-8,46,70,'#2A2622'); 
    for i in range(0,70,3): s.r(x+18,y-8+i,46,1,'#3A342E')
    s.r(x+18,y-8,1,70,'#14120F'); s.r(x+63,y-8,1,70,'#14120F'); s.r(x+20,y-8,1,70,'#6A6052'); s.r(x+61,y-8,1,70,'#4A4238')
    plateB(s,x,y,84,48,4)
    dial(s,x+25,y+24,19,.62,5,(0,.2),'AR')
    dial(s,x+58,y+17,11,.8,2,(0,.15),'',ndiv=8,needle='#26221C'); s.st(x+56,y+21,'..y\n.y.\nyyy\n.y.\ny..',{'y':'#B8781C'})
    # glass thermometer, lying
    tx,ty=x+47,y+34; s.r(tx-1,ty-1,31,7,B['k']); s.r(tx,ty,29,5,CRE[2]); s.r(tx+5,ty+1,23,2,'#FFFFFF'); s.r(tx+5,ty+1,10,2,'#D03A24'); s.st(tx,ty,'.rr.\nrwrr\nrrrr\n.rr.',{'r':'#D03A24','w':'#FFC0A8'})
    for i in range(5,29,4): s.p(tx+i,ty+4,'#26221C')
    return s.out('b_suit')
def b_ship():
    s=S(); w=250; x,y=(W-w)//2,H-50
    # cowl: dash shape widening down, padded lip
    for j in range(50):
        a=max(0,8-j*2) if j<5 else 0; s.r(x+a,y+j,w-2*a,1,B['b'] if j>6 else '#26231F')
    q=random.Random(5)
    for j in range(7): 
        a=max(0,8-j*2) if j<5 else 0
        for i in range(a,w-a):
            s.p(x+i,y+j,'#3E3932' if j==1 else '#2E2A25' if (i+j*3)%5 else '#262220')
    for i in range(8,w-8): s.p(x+i,y,'#0F0E0C')
    s.r(x,y+7,w,1,'#101112'); s.r(x+1,y+8,w-2,1,BR['h']); s.r(x+1,y+9,w-2,1,BR['b']); s.r(x+1,y+10,w-2,1,BR['d'])
    for _ in range(120):
        a,b,l=q.randrange(2,w-8),q.randrange(10,49),q.randint(2,6)
        for i in range(l): s.p(x+a+i,y+b,q.choice(('#594937','#665644')))
    s.r(x,y+8,1,42,B['k']); s.r(x+w-1,y+8,1,42,B['k'])
    dial(s,x+27,y+30,18,.38,5,(.85,1),'VEL'); dial(s,x+w//2-1,y+30,19,.22,5,None,'ALT'); dial(s,x+w-60,y+30,18,.71,4,(0,.2),'COMB',ndiv=8)
    # second altimeter hand
    a=math.radians(150); cx,cy=x+w//2-1,y+30
    for i in range(1,8): s.p(round(cx+i*math.cos(a)),round(cy+i*math.sin(a)),'#26221C')
    # lamps for the five systems, engraved
    for i,(n,on,c) in enumerate((('MOTOR',1,'g'),('TANQUE',1,'g'),('CASCO',1,'a'))): lamp(s,x+50,y+12+i*12,on,c); s.tiny(x+58,y+13+i*12,n,'#E8E2CC')
    for i,(n,on,c) in enumerate((('AR',1,'g'),('MAPA',0,'r'))): lamp(s,x+146,y+12+i*12,on,c); s.tiny(x+154,y+13+i*12,n,'#E8E2CC')
    # rolling counter: distance
    s.r(x+145,y+37,27,10,B['k'])
    for i,ch in enumerate('0082'): s.r(x+146+i*6+(1 if i else 0)*0,y+38,6,8,'#1C1A18' if i<3 else CRE[2]); s.tiny(x+147+i*6,y+39,ch,'#F2EDDA' if i<3 else '#26221C'); s.r(x+146+i*6,y+41,0,0,'#000')
    # throttle lever in its slot
    lx=x+w-22; s.r(lx,y+11,14,37,B['k']); s.r(lx+1,y+12,12,35,B['m']); s.r(lx+5,y+13,4,33,'#0E0F10')
    for i in range(6): s.r(lx+2,y+15+i*6,2,1,'#E8E2CC')
    s.r(lx+6,y+26,2,20,'#8A9294'); s.st(lx+1,y+20,'.kkkkkkkkkk.\nkoohhoooooqk\nkoooooooopqk\nkoooooooopqk\nkppppppppqqk\n.kkkkkkkkkk.',{'k':B['k'],'o':'#E07428','h':'#FFC088','p':'#B4521A','q':'#7E3610'})
    return s.out('b_ship')
def slotB(s,x,y):
    s.r(x,y,18,18,B['h']); s.r(x,y,17,17,B['k']); s.r(x+1,y+1,16,16,'#383D40'); s.r(x+1,y+1,16,1,'#2A2E30'); s.r(x+1,y+1,1,16,'#2A2E30')
def b_mach():
    s=S(); w,h=196,186; x,y=(W-w)//2,(H-h)//2; plateB(s,x,y,w,h,9)
    s.r(x+4,y+90,w-8,1,B['k']); s.r(x+4,y+91,w-8,1,B['l'])
    inventory(s,x+17,y+101,slotB)
    label(s,x+w//2-28,y+6,'ELETROLISADOR')
    dial(s,x+32,y+46,20,.66,5,(0,.15),'KW')
    # sight glasses: three tubes with brass caps
    def tube(tx,fill,ramp,n):
        s.r(tx,y+20,20,58,B['k']); s.r(tx+1,y+21,18,56,'#22272A')
        s.r(tx+3,y+24,14,50,'#10181C'); water(s,tx+3,y+24+50-fill,14,fill,ramp,n)
        s.r(tx+4,y+25,1,47,'#FFFFFF90'); s.r(tx+15,y+25,1,47,'#FFFFFF30')
        for b in (y+21,y+73): s.r(tx+1,b,18,4,'#B08A3C'); s.r(tx+1,b,18,1,'#E8CC7C'); s.r(tx+1,b+3,18,1,'#6E5220')
        for k in range(1,5): s.r(tx+18,y+24+k*10,2,1,'#E8E2CC')
        label(s,tx+10-(len(NM[n])*4+3)//2,y+80,NM[n])
    NM={1:'AGUA',2:'O2',3:'H2'}; D35['g']=D35['A']
    tube(x+64,37,WAT,1); tube(x+122,41,['#8CC0D8','#A4D2E6','#B8E0F0','#D4F0FA','#F4FFFF'],2); tube(x+154,22,['#C08878','#D49C8A','#E4B09C','#F4C8B4','#FFECE0'],3)
    # copper pipe joining them
    for a,b in ((x+84,x+122),(x+142,x+154)):
        s.r(a,y+44,b-a,6,B['k']); s.r(a,y+45,b-a,1,'#F0A880'); s.r(a,y+46,b-a,2,'#C8744A'); s.r(a,y+48,b-a,1,'#8A4426')
        for f in (a+1,b-4): s.r(f,y+42,3,10,B['k']); s.r(f+1,y+43,1,8,'#D88A5C')
    # lamp + switch
    lamp(s,x+95,y+24,1,'g'); lamp(s,x+105,y+24,0,'r')
    s.r(x+93,y+58,20,17,B['k']); s.r(x+94,y+59,18,15,'#7E888A'); s.r(x+101,y+61,4,11,'#15171A'); s.st(x+99,y+59,'.kkkk.\nkwwwlk\nkwlllk\nkllldk\n.kkkk.',{'k':B['k'],'w':'#FFFFFF','l':'#D0D4D0','d':'#8A9294'})
    return s.out('b_mach')
def b_table():
    s=S(); w,h=300,196; x,y=(W-w)//2,(H-h)//2; plateB(s,x,y,w,h,12)
    # blueprint under glass, held by clips
    px0,py0,pw,ph=x+10,y+10,196,176; s.r(px0-2,py0-2,pw+4,ph+4,B['k']); s.r(px0-1,py0-1,pw+2,ph+2,B['d'])
    q=random.Random(6); s.r(px0,py0,pw,ph,'#1F4468')
    for _ in range(420):
        a,b,l=q.randrange(pw-5),q.randrange(ph),q.randint(2,5)
        for i in range(l): s.p(px0+a+i,py0+b,q.choice(('#214870','#1D4062')))
    for i in range(0,pw,14): s.r(px0+i,py0,1,ph,'#2C5880')
    for j in range(0,ph,14): s.r(px0,py0+j,pw,1,'#2C5880')
    cx,cy=px0+70,py0+96; wh='#DCE8EC'
    for r in (24,44,68,108): 
        for a in range(0,360*3):
            t=math.radians(a/3); X,Y=round(cx+r*math.cos(t)),round(cy+r*.62*math.sin(t))
            if px0<X<px0+pw-1 and py0<Y<py0+ph-1: s.p(X,Y,'#7FA6C0')
    s.disc(cx,cy,6,lambda a,b,d:wh if d>5 or (a+b)%3==0 else None)
    e=(cx+52,cy-27); m=(cx+100,cy+25)
    route(s,(e,(cx+118,cy-54),m),'#FFB060',7)
    for (a,b),n,r in ((e,'TERRA',6),(m,'MARTE',5)):
        s.disc(a,b,r,lambda dx,dy,d,r=r:wh if d>r-1 or dx+dy>2 and (dx-dy)%2==0 else '#1F4468'); s.tiny(a-9,b+r+3,n,wh)
    s.tiny(px0+6,py0+6,'ROTA 07 TERRA MARTE',wh); s.r(px0+6,py0+13,75,1,'#7FA6C0')
    # dimension line and hand notes in pencil
    s.line(e[0],e[1]-10,e[0]+48,e[1]-24+14-10,'#7FA6C0',4)
    # pencil and compass lying on the glass
    for i in range(46):
        X,Y=px0+20+i,py0+158-round(i*.35)
        for j,c in enumerate(('#15171A','#F0C040','#D89A20','#9A6A14','#15171A')): s.p(X,Y+j,c if 5<i<40 else ('#15171A' if j in(0,4) else '#E8CFA0' if i<=5 and i>1 else '#26221C' if i<=1 else '#D88078'))
    for a,b in ((px0+4,py0-3),(px0+pw-16,py0-3),(px0+4,py0+ph-4),(px0+pw-16,py0+ph-4)): s.r(a,b,12,7,B['k']); s.r(a+1,b+1,10,5,'#B08A3C'); s.r(a+1,b+1,10,1,'#E8CC7C'); s.r(a+1,b+5,10,1,'#6E5220')
    # right column: mechanical counters, switch, stamped button
    rx=x+216
    def counter(yy,txt,lab):
        label(s,rx,yy,lab); s.r(rx,yy+10,74,19,B['k']); s.r(rx+1,yy+11,72,17,B['d'])
        n=len(txt); ox=rx+(74-n*12)//2
        for i,ch in enumerate(txt):
            X=ox+i*12; s.r(X,yy+11,11,17,'#1C1A18'); s.r(X,yy+11,11,3,'#0E0D0C'); s.r(X,yy+25,11,3,'#0E0D0C'); s.r(X,yy+14,11,1,'#34302A'); s.t(X+3,yy+16,ch,'F2EDDA')
    counter(y+10,'0014','COMBUSTIVEL'); counter(y+46,'0385','DISTANCIA')
    label(s,rx,y+84,'VIAGEM'); s.r(rx,y+94,74,20,B['k']); s.r(rx+1,y+95,72,18,B['m']); s.tiny(rx+5,y+102,'IDA','#A8B2B0'); s.tiny(rx+48,y+102,'VOLTA','#FFE49A'); s.r(rx+22,y+100,22,8,'#0E0F10'); s.st(rx+34,y+98,'.kkkkkkk.\nkwwwwwwlk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nklddddddk\n.kkkkkkk.',{'k':B['k'],'w':'#FFF','l':'#C8CCC8','d':'#848C8C'} if False else {'k':B['k'],'w':'#F4F4EE','l':'#C8CCC8','d':'#848C8C'})
    dial(s,rx+20,y+140,19,.71,4,(0,.2),'KW',ndiv=8)
    # big enamel button
    def f(dx,dy,d):
        if d>13.4: return B['k']
        if d>11.6: return BR['l'] if dx+dy<0 else BR['d']
        if d>10.4: return B['k']
        return '#FF9A5A' if dx+dy<-9 else '#E0632A' if dx+dy<6 else '#B0441A'
    s.disc(rx+58,y+140,14,f); s.tiny(rx+47,y+157,'TRACAR','#E8E2CC')
    s.r(rx,y+164,74,22,B['k']); s.r(rx+1,y+165,72,20,'#1E2022'); s.t(rx+5,y+167,'Rota pronta','F2EDDA'); s.t(rx+5,y+176,'para Marte','A8B2B0')
    return s.out('b_table')
# =====================================================================  C : the picture tells it, no panels
def outline(s,mask,c):
    for (x,y) in list(mask):
        for a,b in ((1,0),(-1,0),(0,1),(0,-1)):
            if (x+a,y+b) not in mask: s.p(x+a,y+b,c)
ASTRO='''
......111111......
....11222222311...
...1222222222331..
..122vvvvvvvv2331.
..12vVwVVVVVVv231.
..12vwVVVVVVVv231.
..12vVVVVVVVVv231.
..12vvVVVVVVvv331.
..133vvvvvvvv3331.
...1333333333331..
..o11111111111oo..
.o222bbbbbbbb233o.
122322aaaaaa223231
123.22aaaaaa22.231
123.22aaaaaa22.231
123.22aaaaaa22.231
133.22aaaaaa23.331
oo..22aaaaaa23..oo
22..22aaaaaa23..23
....2333333333....
....222233322.....
....2223..2223....
....2223..2223....
....2233..2233....
....oooo..oooo....
....2233..2233....
....2233..2233....
...12223..12223...
...33333..33333...'''
def c_suit():
    s=S(); x,y=14,H-66; P={'1':'#F6F3E8','2':'#E6E1D2','3':'#B4AD9C','v':'#3A4652','V':'#22303E','w':'#BFE6F4','o':'#E87C2C','b':'#8A9298'}
    rows=ASTRO.strip('\n').split('\n'); m=set(); k=2
    # drawn at true size, twice as fine as an icon: 18x29 pixels, body window shows the air
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c!='.': m.add((x+i,y+j+20))
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c in P: s.p(x+i,y+j+20,P[c])
            if c=='a':
                lv=12+7*(1-.62); s.p(x+i,y+j+20,'#1A2630' if j<lv-1 else '#C8F0FF' if j<lv else '#4AB0E0' if (i+j)%5 else '#7CCCF0')
    outline(s,m,'#101216')
    # hose to the bottle on the back, battery pips on the shoulder
    s.t(x+25,y+31,'9 min','FFFFFF',2); s.t(x+25,y+42,'80%','FFD84A',2)
    # cold: frost creeping up the legs and breath on the visor
    for a,b in ((4,46),(5,45),(12,47),(13,45),(3,48),(14,48),(6,47),(7,44)): s.p(x+a,y+b,'#E8FAFF')
    for a,b in ((3,28),(5,43),(12,42),(4,49),(13,49)): s.p(x+a,y+b,'#A8DCF4')
    return s.out('c_suit')
SHIPT='''
........ww........
.......wwww.......
.......wwll.......
......wwccll......
......wcccbl......
......wcbbbl......
......wwbbll......
.....wwwllllm.....
.o...wwllllmm...o.
.ow..wwttttlm..wo.
.wwwwwwttttlmmmll.
wwwwwwwttttlmmllll
wwllwwwttttlmmllmm
wll..wwttttlm..lmm
.oo..wwttttlm..oo.
.....wwllllmm.....
....oowwllmmoo....
....dd.dddd.dd....
....dd..dd..dd....'''
def c_ship():
    s=S(); x,y=18,H-54
    P={'w':'#F6F3E8','l':'#D2CCBC','m':'#A49C8A','o':'#E87C2C','c':'#8CDCF4','b':'#2E88B8','d':'#4A4E54'}
    rows=SHIPT.strip('\n').split('\n'); m=set()
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c!='.': m.add((x+i,y+j))
    # flames show the throttle
    fl=[(4,12),(5,14),(8,16),(9,17),(12,14),(13,12)]
    for i,L in fl:
        for j in range(L): s.p(x+i,y+19+j,'#FFF4C0' if j<3 else '#FFC040' if j<7 else '#F07820' if j<11 else '#B84018')
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c in P: s.p(x+i,y+j,P[c])
            if c=='t': s.p(x+i,y+j,'#3A1C10' if j<10 else '#FFD090' if j<11 else '#F08A2E' if i<9 else '#D06A1C')
    outline(s,m,'#101216')
    for a,b in ((13,8),(14,9),(12,9),(13,10)): s.p(x+a,y+b,'#2A2420')   # a dent on the right wing root
    s.t(x+25,y+8,'38 m/s','FFFFFF',2)
    # right side: the planet's curve and where you are above it
    X=W-26; y0,y1=52,H-26
    for i in range(-22,23):
        d=round(i*i/70)
        for j,c in enumerate(('#101216','#F4F0E4','#C8C4BA','#A09C94','#78756E','#101216')): s.p(X+i,y1+d+j,c)
    for j in range(y0,y1-3,1):
        if (j-y0)%6<2: s.p(X,j,'#F4F0E4'); s.p(X+1,j,'#10121690'); s.p(X-1,j,'#10121690')
    for a,b in ((0,-6),(-6,-1),(6,-3),(-3,-11),(4,-12)): s.p(X+a,y0+b,'#FFFFFF')
    s.st(X-1,y0-7,'.w.\nwww\n.w.',{'w':'#FFFFFF'})
    yy=y1-44; s.st(X-4,yy-5,'....k....\n...kwk...\n..kwwwk..\n..kwcwk..\n.kwwcwwk.\nkowwlwwok\nkkkolokkk\n...kfk...\n...kfk...\n....f....',{'k':'#101216','w':'#F6F3E8','c':'#58C4EE','l':'#A49C8A','o':'#E87C2C','f':'#FFC040'})
    s.t(X-9,yy-4,'82','FFFFFF',2,1)
    return s.out('c_ship')
def ink(s,x,y,w,h):
    """dark drafting board with a thin cream edge"""
    s.r(x,y,w,h,'#0E1014'); s.r(x+1,y+1,w-2,h-2,'#D8D2C0'); s.r(x+2,y+2,w-4,h-4,'#0E1014'); s.r(x+3,y+3,w-6,h-6,'#1C2028')
    for a,b in ((0,0),(w-1,0),(0,h-1),(w-1,h-1)): s.p(x+a,y+b,(0,0,0,0))
    for a,b in ((1,1),(w-2,1),(1,h-2),(w-2,h-2)): s.p(x+a,y+b,'#0E1014')
def slotC(s,x,y):
    s.r(x+1,y+1,16,16,'#2A303A')
    for a,b in ((0,0),(17,0),(0,17),(17,17)): s.p(x+a,y+b,'#6A6E74')
    s.r(x+1,y+17,16,1,'#3E4450')
def c_mach():
    s=S(); w,h=200,196; x,y=(W-w)//2,(H-h)//2; ink(s,x,y,w,h); inventory(s,x+19,y+112,slotC)
    s.t(x+w//2,y+7,'Eletrolisador','F4F0E4',0,0)
    # the machine sliced open
    cx,cy=x+18,y+22; w2,h2=164,80; S1,S2,S3,S4='#F2EEDF','#D8D2C0','#A8A190','#6E695E'
    s.r(cx+22,cy+4,120,70,'#0E1014'); s.r(cx+23,cy+5,118,68,S2); s.r(cx+23,cy+5,118,2,S1); s.r(cx+23,cy+70,118,3,S3); s.r(cx+138,cy+5,3,68,S3)
    # cut edge hatching
    s.r(cx+27,cy+9,110,60,'#0E1014')
    for i in range(0,118,4): s.p(cx+24+i,cy+8,S4); s.p(cx+25+i,cy+7,S4)
    s.r(cx+28,cy+10,108,58,'#2A2620'); 
    for j in range(cy+12,cy+68,8): s.r(cx+28,j,108,1,'#332E27')
    # orange stripe and feet
    s.r(cx+23,cy+66,118,3,'#E07428'); s.r(cx+28,cy+74,14,4,'#0E1014'); s.r(cx+122,cy+74,14,4,'#0E1014'); s.r(cx+29,cy+74,12,3,S4); s.r(cx+123,cy+74,12,3,S4)
    # bath
    s.r(cx+48,cy+30,68,36,'#0E1014'); s.r(cx+49,cy+30,66,35,'#121A24'); water(s,cx+50,cy+36,64,28,seed=5); s.r(cx+49,cy+30,1,35,'#A8C8D8'); s.r(cx+114,cy+30,1,35,'#7898A8')
    for ex,c in ((cx+61,'#E8C868'),(cx+97,'#C8CCD0')):
        s.r(ex-1,cy+20,8,40,'#0E1014'); s.r(ex,cy+20,6,39,c); s.r(ex,cy+20,1,39,'#FFFFFF'); s.r(ex+5,cy+20,1,39,'#6E695E')
    bubbles(s,cx+53,cy+38,22,22,13,4); bubbles(s,cx+89,cy+38,22,22,24,6)
    # collecting bells + pipes to the bottles outside
    for bx in (cx+53,cx+89):
        s.r(bx,cy+24,22,2,S1); s.r(bx,cy+26,2,10,S2); s.r(bx+20,cy+26,2,10,S3); s.r(bx-1,cy+23,24,1,'#0E1014')
    def pipe(pts,c1,c2):
        for (a,b),(c,d) in zip(pts,pts[1:]):
            s.r(min(a,c)-2,min(b,d)-2,abs(c-a)+5,abs(d-b)+5,'#0E1014')
        for (a,b),(c,d) in zip(pts,pts[1:]):
            s.r(min(a,c)-1,min(b,d)-1,abs(c-a)+3,abs(d-b)+3,c2); s.r(min(a,c)-1,min(b,d)-1,abs(c-a)+3 if b==d else 1,abs(d-b)+3 if a==c else 1,c1)
    pipe([(cx+72,cy+23),(cx+72,cy+15),(cx+148,cy+15)],'#D4F0FA','#6AB4D4'); pipe([(cx+108,cy+23),(cx+108,cy+20)],'#FFD8C8','#D07858')
    pipe([(cx+108,cy+20),(cx+128,cy+20),(cx+128,cy+52),(cx+148,cy+52)],'#FFD8C8','#D07858')
    pipe([(cx+12,cy+54),(cx+47,cy+54)],'#8CB8F0','#3A70C0')
    def flask(fx,fy,hh,fill,ramp,sd):
        s.r(fx+4,fy-4,10,4,'#0E1014'); s.r(fx+5,fy-3,8,3,S3)
        s.r(fx,fy,18,hh,'#0E1014'); s.r(fx+1,fy+1,16,hh-2,'#26303A'); water(s,fx+1,fy+hh-1-fill,16,fill,ramp,sd); s.r(fx+3,fy+3,1,hh-8,'#FFFFFFB0')
    flask(cx-6,cy+28,46,30,WAT,3); flask(cx+147,cy+6,32,24,['#7CB4D0','#94C8E0','#ACDAEE','#CCEEFA','#F4FFFF'],4); flask(cx+147,cy+44,32,12,['#B87C6C','#CC9080','#E0A894','#F0C4B0','#FFECE0'],5)
    # battery in the wall
    s.r(cx+31,cy+14,14,24,'#0E1014'); s.r(cx+32,cy+15,12,22,'#3A3A42'); s.r(cx+36,cy+12,4,3,'#0E1014'); s.r(cx+33,cy+22,10,14,'#FFD84A'); s.r(cx+33,cy+22,10,1,'#FFF6B8'); s.r(cx+41,cy+23,2,13,'#D98A1C'); 
    for j in (26,31): s.r(cx+33,cy+j,10,1,'#D98A1C')
    s.line(cx+45,cy+18,cx+64,cy+18,'#E07428'); s.r(cx+63,cy+18,2,3,'#E07428')
    s.t(cx-6,cy+77,'água','8CB8F0'); s.t(cx+165,cy+77,'gases','E8D8CC',0,1)
    return s.out('c_mach')
def c_table():
    s=S(); q=random.Random(8)
    s.r(0,0,W,H,'#0B0E18')
    for _ in range(420):
        a,b=q.randrange(W),q.randrange(H); s.p(a,b,q.choice(('#1C2236','#2A3150','#1C2236','#4A5478','#8C96B8')))
    # soft band of the galaxy in 3 flat tones
    n=[[q.random() for _ in range(64)] for _ in range(40)]
    def nz(x,y):
        i,j=int(x),int(y); f,g=x-i,y-j; f=f*f*(3-2*f); g=g*g*(3-2*g); a=lambda p,r:n[r%40][p%64]
        return (a(i,j)*(1-f)+a(i+1,j)*f)*(1-g)+(a(i,j+1)*(1-f)+a(i+1,j+1)*f)*g
    for yy in range(H):
        for xx in range(W):
            d=abs((yy-60)-(xx-60)*.32)/46; v=nz(xx/14,yy/9)*.7+nz(xx/5,yy/4)*.3-d*.55
            if v>.18 and s.im.getpixel((xx,yy))==rgb('#0B0E18'): s.p(xx,yy,'#12172A' if v<.30 else '#181E36' if v<.42 else '#212844')
    cx,cy=150,132
    for r in (36,60,92,150): orbit(s,cx,cy,r,'#3E4870',.55)
    def sun(a,b,d):
        return '#FFF8D8' if d<7 else '#FFE08A' if d<10 else '#F8B040' if d<12 else '#C86A20'
    s.disc(cx,cy,12,sun)
    for a in range(0,360,30):
        t=math.radians(a+8)
        for k in range(15,18+(a//30%2)*4): s.p(round(cx+k*math.cos(t)),round(cy+k*math.sin(t)),'#C86A20')
    planet(s,cx-32,cy+10,3,['#5A5048','#8A7C6C','#B8A890'],2); planet(s,cx+30,cy+29,6,['#8A5A20','#B8822E','#D8A850','#F0D088','#FFEEC0'],3)
    e=(cx+72,cy-31); m=(cx+142,cy+27)
    # travelled orbit arcs, brighter
    orbit(s,cx,cy,92,'#7C88B8',.55,0,-38,30); orbit(s,cx,cy,150,'#7C88B8',.55,0,-5,18)
    route(s,(e,(cx+176,cy-76),m),'#FFB060',6,'#5A3010')
    planet(s,e[0],e[1],11,EARTH,3); planet(s,e[0]+17,e[1]-7,3,MOON,2); planet(s,m[0],m[1],8,MARS,5)
    s.st(cx+122,cy-49,'....k....\n...kwk...\n..kwwwk..\n..kwcwk..\n.kwwcwwk.\nkowwlwwok\nkkkolokkk\n...kfk...',{'k':'#0B0E18','w':'#F6F3E8','c':'#58C4EE','l':'#A49C8A','o':'#E87C2C','f':'#FFC040'})
    s.t(e[0],e[1]-22,'Terra','E8ECF4',2,0); s.t(m[0]+2,m[1]+12,'Marte','FFFFFF',2,0)
    # corner bracket round the target
    for sx in(-1,1):
        for sy in(-1,1):
            for k in range(4): s.p(m[0]+sx*(12-k),m[1]+sy*12,'#FFB060'); s.p(m[0]+sx*12,m[1]+sy*(12-k),'#FFB060')
    # right: the ship drawn side by side with its tank, filled to the line
    X=350; s.t(X+24,18,'Pardal','F4F0E4',2,0)
    s.r(X+2,32,44,118,'#0B0E18'); s.r(X+4,40,40,108,'#D8D2C0'); s.r(X+8,34,32,6,'#D8D2C0'); s.r(X+10,33,28,1,'#F6F3E8'); s.r(X+6,42,36,104,'#0E1014')
    water(s,X+7,98,34,47,['#B8541A','#D06A1C','#E8822C','#F8A450','#FFE0A8'],4); s.r(X+9,44,1,98,'#FFFFFF60'); s.r(X+40,42,2,106,'#A8A190')
    for k in range(1,8): s.r(X+34,42+k*13,7,1,'#D8D2C0')
    for k in range(-4,40,1): 
        if k%5<3: s.p(X+6+k,72,'#FFFFFF')
    s.st(X-6,69,'ww...\nwwww.\nwwwww\nwwww.\nww...',{'w':'#FFFFFF'}); 
    s.t(X-9,69,'14','FFFFFF',2,1); s.t(X-9,95,'9','FFB060',2,1)
    s.t(X+24,156,'Faltam 5','F4F0E4',2,0); s.it('fuel_canister',X+16,166,5)
    s.t(14,14,'Para onde?','F4F0E4',2); s.t(14,27,'Terra a Marte','FFB060',2)
    # trip choice as two small arrows drawings
    def way(bx,on,both):
        c='#FFB060' if on else '#5A6488'; s.r(bx,206,58,1,c); s.r(bx,226,58,1,c); s.r(bx,206,1,21,c); s.r(bx+57,206,1,21,c)
        s.r(bx+8,216 if not both else 213,12,1,c); s.st(bx+18,(216 if not both else 213)-2,'w..\nww.\nwww\nww.\nw..',{'w':c})
        if both: s.r(bx+10,220,12,1,c); s.st(bx+7,218,'..w\n.ww\nwww\n.ww\n..w',{'w':c})
    way(14,False,False); way(76,True,True); s.t(14+26,213,'Ida','8C96B8'); s.t(76+26,213,'Volta','FFFFFF')
    return s.out('c_table')
if __name__=='__main__':
    O={f.__name__:f() for f in (a_suit,a_ship,a_mach,a_table,b_suit,b_ship,b_mach,b_table,c_suit,c_ship,c_mach,c_table)}
    X,Z=4000,600; r='spacecraft:zz_a_regolith'; k='spacecraft:zz_a_rock'
    cmds=[f'fill {X-30} -61 {Z-10} {X+30} -61 {Z+45} {r}',f'fill {X-30} -60 {Z+28} {X-6} -56 {Z+40} {k}',f'fill {X-26} -55 {Z+31} {X-10} -53 {Z+40} {k}',f'fill {X+8} -60 {Z+34} {X+30} -58 {Z+44} {k}',f'fill {X-30} -60 {Z+24} {X-14} -59 {Z+28} {r}',
      'kill @e[type=!player]',f'summon spacecraft:sparrow {X+7} -60 {Z+16} {{Rotation:[150f,0f]}}',f'summon spacecraft:rust_strider {X-5} -60 {Z+17} {{Rotation:[200f,0f]}}',f'summon spacecraft:sparrow {X} -40 {Z+16} {{Rotation:[0f,0f]}}']
    sh=[]
    for st in 'abc':
        o=dict(O[st+'_suit']); sh.append(dict(name=f'tela_{st}_1',commands=(cmds if st=='a' else [])+['gamemode survival @a','item replace entity @a hotbar.0 with minecraft:air','item replace entity @a hotbar.1 with minecraft:torch 32','item replace entity @a hotbar.2 with minecraft:bread 12'],pos=[X,-58.4,Z+3],look=[X+.5,-58.6,Z+16],fov=70,hud=True,wait=260 if st=='a' else 25,overlay=o))
        o=dict(O[st+'_ship'],bare=True); sh.append(dict(name=f'tela_{st}_2',commands=['gamemode creative @a'],pos=[X,-34.8,Z+5.5],look=[X,-39.2,Z+20],fov=70,hud=True,wait=20,overlay=o))
        for i,n in ((3,'mach'),(4,'table')): sh.append(dict(name=f'tela_{st}_{i}',pos=[X,-58.4,Z+3],look=[X+.5,-58.6,Z+16],fov=70,hud=True,wait=12,overlay=dict(O[f'{st}_{n}'],bare=True,dim=True)))
    json.dump({'commands':['time set 18000','weather clear','gamerule announceAdvancements false','effect give @a minecraft:night_vision infinite 0 true',f'tp @a {X} -50 {Z}'],'shots':sh},open('/tmp/tela.json','w'))
