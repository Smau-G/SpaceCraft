"""pauru.py : fungus people. Wide caps, glowing gills, ivory fibre bodies; two dew-drop eyes in the shade under the brim."""
from bicho import *
PAL=dict(zip('abcde',('#5C4A44','#8C7566','#BCA48A','#DFCDB0','#F6EBD6')))       # ivory fibre
PAL.update(zip('fghij',('#2E1626','#542338','#84344A','#B4535A','#DC8A78')))      # cap, dried-rose
PAL.update(zip('klmno',('#123A3C','#1F6460','#38A08C','#7CDCB4','#D8FFE4')))      # gills, mint light
PAL.update(zip('pqrs',('#3E3A1E','#66602E','#938A48','#C2B774')))                 # moss
PAL.update(zip('tuvw',('#4A2E1C','#74492A','#A06C40','#CC9860')))                 # bracket fungus
PAL.update(z='#160C14',W='#FFFFFF')
FIB,CAP,GIL,MOS,BRK='abcde','fghij','klmno','pqrs','tuvw'
def new(id,w=128,h=64):
    m=Model(id,w,h,dict(PAL),[FIB,CAP,GIL,MOS,BRK]); m.g={'m':'#1C6A58','n':'#5CD0A0','o':'#C8FFDC'}; return m
def fibre(c,lv=2,seed=0,ramp=FIB):
    """long strands that split and rejoin, like the stalk of a king oyster"""
    r=random.Random(seed); n=len(ramp)-1
    off={}
    def fn(X,Y,Z,k):
        if k in 'TD': return ramp[max(0,min(n,lv+(1 if k=='T' else -2)))]
        u=X+Z*3; q=(u*7+seed*5)%11; v=lv+(1 if q in(0,5) else -1 if q in(2,8) and (Y+q)%9<6 else 0)
        if Y==c.s[1]-1: v-=1
        if Y==0: v+=1
        return ramp[max(0,min(n,v))]
    c.each(fn); return c
def cap(m,bone,y,tiers,seed=0,ramp=CAP,lv=2,spots=True,sh=0):
    """tiers = [(width,height)] from the brim up. Brim bottom shows radial gills that shine."""
    out=[]; yy=y; r=random.Random(seed)
    R=tiers[0][0]/2
    dots=[(r.uniform(-R,R),r.uniform(-R,R),r.choice((.9,1.3,1.8))) for _ in range(int(R*1.6))] if spots else []
    for n,(w,h) in enumerate(tiers):
        yy-=h; c=m.cube(bone,(-w/2,yy,-w/2),(w,h,w)); o=w/2-.5
        def fn(X,Y,Z,k,n=n,w=w,h=h,o=o):
            x,z=X-o,Z-o; d=math.hypot(x,z); a=math.atan2(z,x)
            if k=='D':
                if n: return ramp[0]
                g=int((a+math.pi)*max(3,R*.9)/1.0)%2
                if d<R*.28: return 'l'
                return ('o' if d<R*.55 else 'n' if d<R*.85 else 'm') if g else ('l' if d<R*.8 else 'k')
            v=lv+(1 if k=='T' else 0)-(1 if k in 'BL' and 0 else 0)
            v+= 1 if d<R*.35 and k=='T' else -1 if n==0 and k=='T' and d>R*.95 else 0
            v+= -1 if (int(a*5+seed)%5==0 and d>R*.35) else 0
            if k!='T' and n==0 and Y==h-1: return 'e' if (X+Z+seed)%3 else 'd'
            if k!='T' and Y==0: v+=1
            for dx,dz,s in dots:
                if math.hypot(x-dx,z-dz)<s and (k=='T' or Y==0): return 'd' if math.hypot(x-dx-.4,z-dz-.4)>s*.6 else 'e'
            return ramp[max(0,min(len(ramp)-1,v))]
        c.each(fn); out.append(c)
    return out
def eyes(f,y,gap=2,s=2):
    m_=f.w//2
    for sx,x in ((-1,m_-gap//2-s),(1,m_+gap//2)):
        f.rect(x,y,s,s,'z'); f.set(x+(0 if sx<0 else s-1),y,'o'); 
        if s>2: f.set(x+1,y+s-1,'n')
def buds(m,bone,spots,seed=0,ramp=CAP):
    """little mushrooms growing out of the body"""
    for n,(x,y,z,h,w) in enumerate(spots):
        fibre(m.cube(bone,(x-.5,y-h,z-.5),(1,h,1)),3,seed+n); c=m.cube(bone,(x-w/2,y-h-2,z-w/2),(w,2,w)); c.fill(ramp,3,seed+n); c.D.rect(0,0,w,w,'n'); [c.faces[k].rect(0,1,w,1,'e') for k in 'FBRL']
def strand(m,name,parent,at,L,seed,tip=True,rot=(0,0,0)):
    m.bone(name,at,rot,parent); c=m.cube(name,(-.5,0,-.5),(1,L,1)); c.each(lambda X,Y,Z,k:'o' if tip and Y>=L-1 else 'n' if tip and Y==L-2 else 'd' if Y%3 else 'c'); return c
def limb(m,name,parent,at,rot,w,L,seed,share=None,mirror=False,lv=2):
    m.bone(name,at,rot,parent); c=m.cube(name,(-w/2,-w/4,-w/2),(w,L,w),share=share,mirror=mirror)
    if not share: fibre(c,lv,seed)
    return c
