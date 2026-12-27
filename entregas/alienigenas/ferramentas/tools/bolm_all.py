"""bolm_all.py : builders of the sea under the ice. Soft, gilled, round; out of water they wear a jar full of it."""
from bicho import *
PAL=dict(zip('abcde',('#5C2A44','#96506A','#CC7F8C','#F0B4AE','#FFE2D4')))       # skin, coral
PAL.update(zip('fghij',('#1A2E48','#2C567A','#4A8CAE','#86C4D6','#D8F4F6')))     # glass and water
PAL.update(zip('klmno',('#5A3A18','#93632A','#CC9A40','#F0CC70','#FFF2BE')))     # brass
PAL.update(zip('pqrs',('#16302E','#24524A','#3C8068','#78B48A')))                # sea cloth
PAL.update(zip('tuvw',('#7A1C44','#C03A64','#F26C84','#FFB0AC')))                # gills
PAL.update(z='#120E18',W='#FFFFFF',y='#FFD25A')
SKN,GLA,BRA,CLO,GIL='abcde','fghij','klmno','pqrs','tuvw'
G=(120,146,160)
def new(id,w=128,h=128):
    m=Model(id,w,h,dict(PAL),[SKN,GLA,BRA,CLO,GIL]); m.g={'y':'#FFC040','o':'#806020'}; return m
def skin(c,lv=2,seed=0):
    """smooth, pale belly, a few round freckles"""
    r=random.Random(seed); w,h,d=c.s
    S=[(r.uniform(0,w),r.uniform(0,h*.6),r.uniform(0,d)) for _ in range(w*d//14+1)]
    def fn(X,Y,Z,k):
        v=lv+(1 if k in 'F' and Y>h*.45 else 0)+(1 if k=='T' or Y==0 else 0)-(1 if Y==h-1 and h>3 else 0)
        if k!='F' and any(math.dist((X,Y,Z),p)<1.1 for p in S): v=lv-1
        return SKN[max(0,min(4,v))]
    return c.each(fn)
def brass(c,lv=2,seed=0):
    c.fill(BRA,lv,seed,dens=.08)
    for k in 'FBRL':
        f=c.faces[k]; [f.set(x,0,'o' if x%4==0 else 'n') for x in range(f.w)]; [f.set(x,f.h-1,'l') for x in range(f.w) if f.h>1]
    return c
def cloth(c,lv=1,seed=0): return c.fill(CLO,lv,seed,dens=.12,vert=True)
def jar(m,bone,at,size,seed=0,water=.35):
    """a glass vessel: only its rim, its glints and the water line are painted, the rest is really empty"""
    w,h,d=size; c=m.cube(bone,at,size); wl=int(h*water)
    for k in 'FBRL':
        f=c.faces[k]; W,H=f.w,f.h
        for y in range(H):
            for x in range(W):
                if x in(0,W-1) or y==H-1: f.set(x,y,'i' if (x+y)%5 else 'j')
                elif y==wl: f.set(x,y,'j' if (x//2+seed)%3 else 'i')
                elif y==wl+1 and x%5==2: f.set(x,y,'i')
        for i in range(min(4,H-wl-3)): f.set(2,wl+2+i,'j'); f.set(3,wl+1+i,'i') if i<2 else 0
        f.set(W-3,H-3,'i'); f.set(W-3,H-4,'j')
    t=c.T
    for x in range(w):
        for y in range(d):
            if x in(0,w-1) or y in(0,d-1): t.set(x,y,'j')
            elif x+y in(4,5) and x<6: t.set(x,y,'j')
    return c
def headof(m,parent,at,s=8,seed=0):
    m.bone('head',at,(0,0,0),parent); h=skin(m.cube('head',(-s/2,-s+1,-s/2+1),(s,s-1,s-2)),3,seed); f=h.F; e=s//2
    for x in (0,s-2): f.rect(x,2,2,2,'z'); f.set(x+(1 if x==0 else 0),2,'W')
    [f.set(x,s-3,'b') for x in range(2,s-2)]; f.set(1,s-4,'b'); f.set(s-2,s-4,'b'); f.set(0,s-3,'c'); f.set(s-1,s-3,'c')
    for sd,sx in (('right',-1),('left',1)):
        for i in range(3):
            L=[3,4,3][i]; m.bone(f'gill_{sd}_{i+1}',(sx*(s/2),-s+2+i*2,1.5),(0,sx*-24,sx*(-34+i*30)),'head'); c=m.cube(f'gill_{sd}_{i+1}',(0 if sx>0 else -L,-1,0),(L,3,0)); 
            for x in range(L):
                X=x if sx>0 else L-1-x; c.F.set(x,1,'uvww'[min(3,X)]); 
                if X%2: c.F.set(x,0,'v'); c.F.set(x,2,'v')
def limbs(m,y,x,seed,armrot=((-20,8),(-20,8)),leg=True,hip=2.6,ay=None,suit=True):
    A=L=None; ay=ay if ay is not None else y
    for (s,sx),a in zip((('right',-1),('left',1)),armrot):
        m.bone('arm_'+s,(sx*x,ay,0),(a[0],0,sx*-a[1]),'body'); c=m.cube('arm_'+s,(-1.5,-1,-1.5),(3,7,3),share=A and A[0],mirror=sx>0); r=m.cube('arm_'+s,(-2,3,-2),(4,1,4),share=A and A[1],mirror=sx>0); h=m.cube('arm_'+s,(-2.5,6,-1.5),(5,3,2),share=A and A[2],mirror=sx>0)
        if not A: cloth(c,1,seed) if suit else skin(c,2,seed); brass(r,2,seed); skin(h,3,seed+1); [h.F.set(q,2,'.') for q in (1,3)]; [h.B.set(q,2,'.') for q in (1,3)]; A=(c,r,h)
        if leg:
            m.bone('leg_'+s,(sx*hip,0,0),(0,sx*-10,0),'body'); c=m.cube('leg_'+s,(-1.5,-1,-1.5),(3,5,3),share=L and L[0],mirror=sx>0); f=m.cube('leg_'+s,(-2.5,4,-5),(5,1,7),share=L and L[1],mirror=sx>0); b=m.cube('leg_'+s,(-2,2,-2),(4,2,4),share=L and L[2],mirror=sx>0)
            if not L: cloth(c,1,seed+2) if suit else skin(c,2,seed+2); skin(f,3,seed+3); [f.T.rect(q,0,1,2,'.') for q in (1,3)]; [f.D.rect(q,5,1,2,'.') for q in (1,3)]; brass(b,1,seed+4); L=(c,f,b)
def tailfin(m,at,n,seed,w=3):
    for i in range(n):
        m.bone(f'tail_{i+1}',at if i==0 else (0,0,4.5),(-18 if i==0 else 4,0,0),'body' if i==0 else f'tail_{i}'); c=skin(m.cube(f'tail_{i+1}',(-w/2+i*.5,-w/2+i*.4,0),(max(1,w-i),max(1,w-i),5)),2,seed+i); f=m.cube(f'tail_{i+1}',(0,-w/2-2,0),(0,w+4-i,5)); 
        for y in range(w+4-i):
            for x in range(5): f.R.set(x,y,'w' if y in(0,w+3-i) else 'v' if (x+y)%3 else 'u')
# diver: head in a big round jar, weights and a lamp
m=new('bolm_diver'); m.bone('body',(0,19,0)); cloth(m.cube('body',(-4,-9,-3),(8,10,6)),1,1); b=brass(m.cube('body',(-4.5,-3,-3.5),(9,2,7)),2,2); [b.F.stamp(x,0,'hh\ngg') for x in (1,6)]
brass(m.cube('body',(-5,-10,-4.5),(10,2,9)),3,3); headof(m,'body',(0,-10,-.5),8,4); jar(m,'head',(-6,-10,-6),(12,11,12),1,.22); m.bone('lid',(0,-10,0),(0,0,0),'head'); brass(m.cube('lid',(-3,-1,-3),(6,1,6)),2,5); brass(m.cube('lid',(-1,-3,-1),(2,2,2)),3,6)
limbs(m,-7,5.4,7); tailfin(m,(0,-1,2.5),3,9); m.bone('pack',(0,-6,3),(0,0,0),'body'); [brass(m.cube('pack',(x,-3,0),(3,8,3)),1,10) for x in (-3.5,.5)]
m.bone('lantern',(0,8,-1),(20,0,0),'arm_right'); brass(m.cube('lantern',(-1.5,0,-1.5),(3,1,3)),2,11); q=m.cube('lantern',(-1,1,-1),(2,3,2)); q.fill('ny',1,1,low=0,rim=False); m.build().sheet(46,6,ground=G)
# glassmaker: blowpipe with a hot bubble at the end, leather apron, rack of bottles
m=new('bolm_glassmaker'); m.bone('body',(0,19,0)); cloth(m.cube('body',(-4.5,-9,-3.5),(9,10,7)),2,20); ap=m.cube('body',(-3.5,-7,-4),(7,9,1)); ap.fill(BRA,1,21,vert=True); brass(m.cube('body',(-5,-10,-4),(10,2,8)),3,22)
headof(m,'body',(0,-10,0),8,23); jar(m,'head',(-5.5,-9.5,-5),(11,10,11),2,.18); brass(m.cube('head',(-2.5,-10.5,-2.5),(5,1,5)),2,24)
limbs(m,-7,5.6,25,((-62,-14),(-74,-20))); tailfin(m,(0,-1,3),3,28)
m.bone('weapon',(0,8,-1),(-38,-14,0),'arm_right'); brass(m.cube('weapon',(-.5,-6,-.5),(1,20,1)),2,30); m.bone('bubble',(0,14,0),(0,0,0),'weapon'); bu=m.cube('bubble',(-2.5,-.5,-2.5),(5,5,5)); bu.each(lambda X,Y,Z,k:'n' if Y<1 or k=='T' else 'o' if Y<2 else 'y' if Y<4 else 'v')
m.bone('pack',(0,-8,3.5),(0,0,0),'body'); brass(m.cube('pack',(-4,0,0),(8,1,4)),1,31); brass(m.cube('pack',(-4,5,0),(8,1,4)),1,32); [m.cube('pack',(x,1,1),(2,4,2)).fill(GLA if i%2 else GIL,3,33+i) for i,x in enumerate((-3.5,-1,1.5))]; m.build().sheet(46,6,ground=G)
# engineer: a big one, half sunk in a walking tub, crane arm folded over it
m=new('bolm_engineer',128,128); m.bone('body',(0,13,0)); t=brass(m.cube('body',(-8,-3,-7),(16,9,14)),1,40); [[f.stamp(x,3,'oo\nlk') for x in range(1,f.w-2,4)] for f in (t.F,t.B,t.R,t.L)]; t.F.stamp(6,2,'kkkk\nkyyk\nkyyk\nkkkk'); brass(m.cube('body',(-8.5,-4,-7.5),(17,2,15)),3,41)
w=m.cube('body',(-7,-3.5,-6),(14,1,12)); w.T.rect(0,0,14,12,'h'); [w.T.set(x,y,'i') for x in range(14) for y in range(12) if (x*3+y*5)%11==0]
Q=None
for n,z in (('front',-4.5),('back',4.5)):
    for s,sx in (('right',-1),('left',1)):
        b=f'leg_{n}_{s}'; m.bone(b,(sx*6,5,z),(0,0,sx*-12),'body'); c=m.cube(b,(-1.5,-1,-1.5),(3,5,3),share=Q and Q[0]); f=m.cube(b,(-2.5,3.5,-2.5),(5,3,5),share=Q and Q[1])
        if not Q: brass(c,1,42); brass(f,2,43); Q=(c,f)
m.bone('chest',(0,-3,1),(0,0,0),'body'); skin(m.cube('chest',(-5,-9,-4),(10,10,8)),2,44); st=cloth(m.cube('chest',(-5.5,-8,-4.5),(11,3,9)),1,45); m.bones[0]['cubes']; headof(m,'chest',(0,-8,-1),10,46); gl=brass(m.cube('head',(-5.5,-8,-5),(11,2,3)),2,47); 
for s,sx in (('right',-1),('left',1)):
    m.bone('arm_'+s,(sx*6,-6,-1),(-46,0,sx*-10),'chest'); c=skin(m.cube('arm_'+s,(-2,-1,-2),(4,9,4)),2,48+sx); h=skin(m.cube('arm_'+s,(-3,8,-1.5),(6,3,3)),3,50+sx); [h.F.set(q,2,'.') for q in (1,4)]
m.bone('crane',(6,-4,6),(-16,0,10),'body'); brass(m.cube('crane',(-1.5,-18,-1.5),(3,18,3)),1,52); m.bone('crane_2',(0,-17,0),(64,0,0),'crane'); brass(m.cube('crane_2',(-1,-16,-1),(2,17,2)),2,53); m.bone('hook',(0,-15.5,0),(-48,0,0),'crane_2'); m.cube('hook',(-.5,0,-.5),(1,6,1)).fill(CLO,2,54); brass(m.cube('hook',(-1.5,6,-1.5),(3,2,3)),3,55); m.build().sheet(56,-2,ground=G)
# fry: a tadpole rolling about in its own bubble
m=new('bolm_fry',64,64); m.bone('body',(0,18.5,0)); jar(m,'body',(-5,-5,-5),(10,10,10),3,.15); m.bone('swim',(0,1,0),(0,0,0),'body'); headof(m,'swim',(0,2.5,-1),6,60)
for i in range(2): m.bone(f'tail_{i+1}',(0,0,1.5) if i==0 else (0,0,2.5),(0,0,0),'swim' if i==0 else 'tail_1'); f=m.cube(f'tail_{i+1}',(0,-1.5,0),(0,3,3)); [f.R.set(x,y,'w' if y!=1 else 'v') for x in range(3) for y in range(3)]
m.build().sheet(26,14,ground=G)
