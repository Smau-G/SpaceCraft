"""tchip.py : scavengers. Knee-high body, enormous hands, a round helmet lamp; everything they wear came off some ship."""
from bicho import *
PAL=dict(zip('abcde',('#3A2A1E','#6B4A2C','#A0713E','#CF9C58','#EFC98A')))       # fur, sandy
PAL.update(zip('fghij',('#2B2F38','#4C5562','#77828F','#A8B2B8','#DCE2E0')))      # salvaged hull
PAL.update(zip('klmno',('#6A2A14','#A8471C','#E07628','#F5A24A','#FFD08A')))      # orange
PAL.update(zip('pqrs',('#17404A','#2A7A8A','#58BFCB','#C4F4F0')))                 # glass/teal
PAL.update(zip('tuvw',('#3C3428','#6A5E48','#9C8E6C','#CBBE96')))                 # canvas
PAL.update(zip('1234',('#9A5A10','#F0A830','#FFDC70','#FFFADC'))); PAL.update(z='#15110F',W='#FFFFFF',R='#C8382C',Y='#E8C23C')
FUR,HUL,ORG,TEA,CAN='abcde','fghij','klmno','pqrs','tuvw'
def new(id,w=128,h=64):
    m=Model(id,w,h,dict(PAL),[FUR,HUL,ORG,TEA,CAN,'1234']); m.g={'2':'#B07010','3':'#FFC850','4':'#FFEFB0','s':'#2A5A5A'}; return m
def fur(c,lv=2,seed=0): return c.fill(FUR,lv,seed,dens=.28,ln=(2,3),vert=True)
def plate(c,ramp=HUL,lv=2,seed=0,stripe=None):
    """a panel cut from a wreck: seam lines, rivets, chipped paint, never square to the seam below"""
    r=random.Random(seed); w,h,d=c.s; n=len(ramp)-1; G=lambda v:ramp[max(0,min(n,v))]
    for k in 'FBRLTD':
        f=c.faces[k]; b=lv+(1 if k=='T' else -1 if k=='D' else 0)
        for y in range(f.h):
            for x in range(f.w): f.set(x,y,G(b+(1 if y==0 or x==0 else -1 if y==f.h-1 or x==f.w-1 else 0)))
        if f.w>=5 and f.h>=4:
            s=r.randrange(2,f.w-2); [f.set(s,y,G(b-1)) for y in range(1,f.h-1)]; [f.set(s+1,y,G(b+1)) for y in range(1,f.h-1) if s+1<f.w-1]
            f.set(1,1,G(b+2)); f.set(f.w-2,f.h-2,G(b-2)); 
            for _ in range(f.w*f.h//22): x,y=r.randrange(1,f.w-1),r.randrange(1,f.h-1); f.set(x,y,CAN[1] if r.random()<.5 else G(b-1)); f.set(min(f.w-2,x+1),y,CAN[2] if r.random()<.4 else G(b-1))
        if stripe and k in 'FBRL' and f.h>=4: [f.set(x,f.h//2+j,'Y' if ((x+j)//2)%2 else 'z') for x in range(1,f.w-1) for j in (0,1)]
    return c
def canvas(c,lv=2,seed=0,ramp=CAN):
    c.fill(ramp,lv,seed,dens=.1,vert=True)
    for k in 'FBRL':
        f=c.faces[k]; [f.set(x,f.h-1,ramp[max(0,lv-2)] if x%2 else ramp[max(0,lv-1)]) for x in range(f.w)]
    return c
def eyes(H,y=2,big=True):
    """two big lamp-like eyes set wide, a tiny split nose"""
    w=H.F.w; m=w//2
    for sx,x in ((-1,m-4),(1,m+1)):
        H.F.stamp(x,y,'zzz\nzWz\nzzz' if big else 'zz\nWz'); H.F.set(x+(2 if sx<0 else 0),y+1,'z'); H.F.set(x+1,y,'W'); H.F.set(x+1,y+1,'z')
        [H.F.set(x+i,y+3,'e') for i in range(3)]
    H.F.stamp(m-1,y+3,'kl'); H.F.stamp(m-1,y+4,'za')
def lamp(m,bone,at,s=3):
    x,y,z=at; b=plate(m.cube(bone,(x-s/2-.5,y-.5,z),(s+1,s+1,2)),HUL,1,3); g=m.cube(bone,(x-s/2,y,z-1),(s,s,1)); g.F.rect(0,0,s,s,'3'); g.F.rect(0,0,2,2,'4'); [g.faces[k].rect(0,0,3,3,'2') for k in 'RLTD']; return g
def hands(m,arm,seed,glove=None,size=(5,4,5)):
    """the hands are the point of a Tchip: palm plus three thick fingers and a thumb, each finger its own bone"""
    Q={}
    for s,sx in (('right',-1),('left',1)):
        k=dict(mirror=sx>0); p=arm+s; h='hand_'+s; w,hh,d=size; m.bone(h,(0,6.4,0),(0,0,0),p); c=m.cube(h,(-w/2,0,-d/2),(w,hh,d),share=Q.get('c'),**k)
        if sx<0: Q['c']=c; (plate(c,glove,2,seed) if glove else fur(c,2,seed)); c.B.stamp(1,1,'eee\ne.e'[:3])
        for i in range(3):
            z=-d/2+.2+i*(d-1.6)/2-.2; b=f'finger_{s}_{i+1}'; m.bone(b,(0-sx*0,hh-.5,z+1),(0,0,sx*-6),h); f=m.cube(b,(-1,0,-1),(2,4,2),share=Q.get('f'),**k)
            if 'f' not in Q: Q['f']=f; fur(f,1 if not glove else 2,seed+4); [f.faces[q].rect(0,3,2,1,'z') for q in 'FBRL']; f.D.rect(0,0,2,2,'z')
        b=f'thumb_{s}'; m.bone(b,(-sx*(w/2-.5),1.5,-1),(0,0,sx*34),h); t=m.cube(b,(-1,0,-1),(2,3,2),share=Q.get('t'),**k)
        if sx<0: Q['t']=t; fur(t,1,seed+5); [t.faces[q].rect(0,2,2,1,'z') for q in 'FBRL']
def feet(m,parent,x,y,z,L,boot,seed):
    Q={}
    for s,sx,a in (('right',-1,-8),('left',1,8)):
        k=dict(mirror=sx>0); m.bone('leg_'+s,(sx*x,y,z),(a,0,0),parent); l=m.cube('leg_'+s,(-1,-1,-1),(2,L,2),share=Q.get('l'),**k); b=m.cube('leg_'+s,(-1.5,L-3,-3),(3,2,5),share=Q.get('b'),**k)
        if sx<0: Q=dict(l=l,b=b); fur(l,1,seed); plate(b,boot,1,seed+1)
