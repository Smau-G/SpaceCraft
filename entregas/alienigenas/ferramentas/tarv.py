"""tarv.py : shared kit of the Tarv people. No eyes; folding shell fans listen. Plum skin, verdigris copper, amber light."""
from bicho import *
PAL=dict(a='#1B0F20',b='#2C1832',c='#422547',d='#5C3560',e='#7A4B7A',f='#9C6A94',
 g='#1C3B38',h='#2D584E',i='#43806D',j='#65A68C',k='#9CCFAE',
 l='#5E3019',m='#935428',n='#C88A4A',o='#E8B070',p='#FBE0AC',
 q='#A84E14',r='#E88A24',s='#FFC24C',t='#FFF2BE',
 u='#4E1A30',v='#84344A',w='#B95A66',x='#E09486',y='#120A16')
SK,VG,CU,FL='abcdef','ghijk','lmnop','uvwx'
GL=dict(q='#5A2806',r='#C06A14',s='#FFB63C',t='#FFE9A8')
def tarv(id,w=128,h=128): return Model(id,w,h,dict(PAL),[SK,VG,CU,'qrst',FL],glow=GL)
def new(id,w=128,h=128):
    m=tarv(id,w,h); m.g=dict(GL); return m
def skin(c,lv=2,seed=1,dens=.12): return c.fill(SK,lv,seed,dens=dens,ln=(2,4),vert=True)
def shell(c,seed=0,hinge=(0,0),step=3,lv=2,edge=True,ks='FBRLTD'):
    """copper plate that grew like a shell: ridges in arcs round a hinge corner, worn bare copper on the lip"""
    r=random.Random(seed); w,h,d=c.s; hx,hy=hinge
    G=lambda v:VG[max(0,min(4,v))]
    def fn(X,Y,Z,k):
        if k in 'FB': a,b=X-hx*(w-1),Y-hy*(h-1); 
        elif k in 'RL': a,b=Z-(d-1)*.5,Y-hy*(h-1)
        else: a,b=X-hx*(w-1),Z-(d-1)*.5
        R=int(math.hypot(a*.8,b)+.5+seed%3)
        v=lv+(1 if R%step==0 else -1 if R%step==1 else 0)+(1 if k=='T' else -2 if k=='D' else 0)
        if k in 'FBRL' and Y>=h-1: return CU[1] if (X+Z+seed)%3 else CU[2]
        if k in 'FBRL' and Y==0: v=max(v,lv+1)
        return G(v)
    c.each(fn,ks)
    if edge:   # bare metal where hands and wind wore the green away: clustered, on the lit edge
        for k in 'FBRL':
            f=c.faces[k]
            if f.w>=5 and f.h>=5:
                x=r.randrange(f.w-3); f.stamp(x,0,'nonn'[:3]); f.set(x+1,1,'m')
        t=c.T
        for x in range(t.w):
            if t.h>1: t.set(x,t.h-1,CU[3] if (x+seed)%5<3 else VG[4])
    return c
def petal(m,name,parent,pv,rot,w=5,L=11,seed=0,share=None):
    """one fan blade, three stacked cubes so the outline is rounded. F = inside (ribbed flesh), B = outside (shell)"""
    m.bone(name,pv,rot,parent); out=[]
    parts=[(w-2,3,0),(w,L-5,3),(w-2,2,L-2)]
    for n,(pw,ph,y0) in enumerate(parts):
        c=m.cube(name,(-pw/2,-y0-ph,0),(pw,ph,1),share=share[n] if share else None); out.append(c)
        if share: continue
        for y in range(ph):
            D_=y0+ph-1-y
            for x in range(pw):
                X=x-(pw-1)/2; rib=abs(X)<.6 or (abs(abs(X)-2)<.1 and D_>3)
                v=0 if D_<2 else 1 if D_<5 else 2
                ch=FL[min(3,v+(1 if rib else 0))]
                if D_>=L-2: ch='o' if abs(X)<1 else 'n'
                if rib and abs(X)<.6 and D_ in(3,6): ch='s'
                c.F.set(x,y,ch)
                R_=int(math.hypot(X*.7,D_)); g=VG[max(0,min(4,2+(R_%3==0)-(R_%3==1)-(D_<3)))]
                if D_>=L-2: g='n' if x else 'o'
                c.B.set(pw-1-x,y,g)
        for k in 'RL':
            for y in range(ph): c.faces[k].set(0,y,'n' if y0 else 'm')
        c.T.rect(0,0,pw,1,'o'); c.D.rect(0,0,pw,1,'l')
    return out
def tines(m,bone,z,seed=0): pass
def bar(m,bone,fr,size,hi='o',mid='n',lo='l',**k):
    """plain copper rod: light on top, dark under"""
    c=m.cube(bone,fr,size,**k); c.each(lambda X,Y,Z,K:hi if K=='T' else lo if K=='D' else hi if (X+Y+Z)%7==0 else mid); return c
def fans(m,head,at,blades,w=5,seed=0,names='fan'):
    """blades: list of (z,x,len) from top to bottom, mirrored on both sides"""
    sh=[]
    for s,sx in (('right',-1),('left',1)):
        for n,(z,x,L) in enumerate(blades,1):
            c=petal(m,f'{names}_{s}_{n}',head,(sx*(at[0]+.3*n),at[1]+.8*(n-1),at[2]+.3*n),(x,0,sx*z),w,L,seed+n,share=None if sx<0 else sh[n-1])
            if sx<0: sh.append(c)
def face(H):
    """blind face: pale ridge down the middle, slanted listening slits on each side, a last ember deep inside"""
    w,h=H.F.w,H.F.h; c=(w-1)/2
    for y in range(h):
        for x in range(w):
            d=abs(x-c); H.F.set(x,y,'edcba'[min(4,int(d+(y>h-3)))] if d>.6 else ('f' if y<h-2 else 'd'))
    for i,y in enumerate(range(2,h-1,2)):
        for sx in (-1,1):
            x=int(c+sx*(1 if w%2 else 1.5)); H.F.set(x,y,'y'); H.F.set(x+sx,y-1,'y')
            H.F.set(x,y,'a')
def legs(m,parent,x,y,z,thigh,shin,ank,foot,poses,seed=0,armor=True,names=('leg','shin','ankle','foot'),tag=''):
    """three-joint leg, on the toes. thigh/shin/ank=(w,len,d), foot=(w,h,d); poses right,left"""
    Q={}
    for s,sx in (('right',-1),('left',1)):
        a=poses[sx>0]; k=dict(mirror=sx>0); S=tag+s
        def cu(n,b,fr,sz,f):
            c=m.cube(b,fr,sz,share=Q.get(n),**k)
            if n not in Q: Q[n]=c; f(c)
        w,l,d=thigh; b=f'{names[0]}_{S}'; m.bone(b,(sx*x,y,z),(a[0],0,sx*-3),parent)
        cu('t',b,(-w/2,-1,-d/2),(w,l,d),lambda c:shell(c,seed+1,(.5,0),lv=1) if armor else skin(c,2,seed+1))
        w2,l2,d2=shin; b2=f'{names[1]}_{S}'; m.bone(b2,(0,l-1.5,0),(a[1],0,0),b)
        cu('s',b2,(-w2/2,-1,-d2/2),(w2,l2,d2),lambda c:skin(c,2,seed+2))
        if armor: cu('k',b2,(-w2/2-.5,-1.5,-d2/2-1),(w2+1,4,2),lambda c:shell(c,seed+3,(.5,1),lv=3,edge=False))
        w3,l3,d3=ank; b3=f'{names[2]}_{S}'; m.bone(b3,(0,l2-1.5,0),(a[2],0,0),b2)
        def an(c): skin(c,1,seed+4); [c.faces[q].rect(0,l3//2-1,9,1,'n') for q in 'FBRL']
        cu('a',b3,(-w3/2,-1,-d3/2),(w3,l3,d3),an)
        fw,fh,fd=foot; b4=f'{names[3]}_{S}'; m.bone(b4,(0,l3-1,0),(-sum(a),0,sx*3),b3)
        def ft(c):
            skin(c,2,seed+5,dens=0)
            for X in range(fw): c.F.set(X,fh-1,'y' if X%2==0 else 'b'); c.T.set(X,fd-1,'e' if X%2==0 else 'b')
        cu('f',b4,(-fw/2,1-fh,-fd*.65),foot,ft)
