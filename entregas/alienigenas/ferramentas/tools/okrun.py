"""okrun.py : slabs of basalt that hang round a burning core. No skin, no joints: gaps of light between the stones."""
from bicho import *
PAL=dict(zip('abcdef',('#17151B','#26232C','#383540','#504C58','#6E6974','#938C92')))   # basalt
PAL.update(zip('ghijk',('#5A1408','#A82C0C','#E8641A','#FFA83C','#FFE89A')))            # heat
PAL.update(zip('lmno',('#4A3426','#74523A','#A07A54','#C8A478')))                      # dull bronze inlay
PAL.update(z='#0C0A0E',W='#FFFBE4')
BAS,HOT,BRZ='abcdef','ghijk','lmno'
def new(id,w=128,h=128):
    m=Model(id,w,h,dict(PAL),[BAS,HOT,BRZ]); m.g={'g':'#4A0E04','h':'#A02A08','i':'#F0701C','j':'#FFB84C','k':'#FFF0B0','W':'#FFFFF0'}; return m
def core(c,seed=0):
    """liquid fire: bright cells with cooling skin between them"""
    r=random.Random(seed); w,h,d=c.s; P=[(r.uniform(0,w),r.uniform(0,h),r.uniform(0,d)) for _ in range(max(5,w*h*d//40))]
    def fn(X,Y,Z,k):
        q=sorted(math.dist((X,Y,Z),p) for p in P); e=q[1]-q[0]
        return 'h' if e<.45 else 'i' if e<1 else 'j' if q[0]>1.1 else 'k'
    return c.each(fn)
def slab(c,seed=0,lv=2,cracks=1,inner=None,rune=None):
    """hewn stone. bevel lit from above, long chisel strokes, one crack that still glows; `inner` faces toward the core are scorched red"""
    r=random.Random(seed); n=5; w,h,d=c.s; cl=lambda v:BAS[max(0,min(n,v))]
    c.fill(BAS,lv,seed,dens=.22,ln=(2,5),vert=h>=w,rim=False,low=0)
    for k in 'FBRLTD':
        f=c.faces[k]
        for x in range(f.w): f.sh(x,0,1); f.sh(x,f.h-1,-1)
        for y in range(f.h): f.sh(0,y,1 if k in 'FBT' else 0); f.sh(f.w-1,y,-1)
        if k in 'FBRL' and f.w>=4 and f.h>=4:   # a chip knocked off a corner
            cx=r.choice((0,f.w-1)); cy=r.choice((0,f.h-1)); f.set(cx,cy,cl(lv-2)); f.set(cx+(1 if cx==0 else -1),cy,cl(lv-1)); f.set(cx,cy+(1 if cy==0 else -1),cl(lv+2))
        if inner and k in inner:
            for y in range(f.h):
                for x in range(f.w):
                    e=min(x,y,f.w-1-x,f.h-1-y); 
                    if e>=1: f.set(x,y,'h' if e==1 and (x+y+seed)%3 else 'i' if e<3 else 'j')
    ks=[k for k in 'FBRL' if c.faces[k].w>=5 and c.faces[k].h>=5 and not(inner and k in inner)]
    r.shuffle(ks)
    for k in ks[:cracks]:
        f=c.faces[k]; x=r.randrange(1,f.w-1); y=0
        while y<f.h*.75:
            f.set(x,y,'i' if y%4 else 'j'); 
            if r.random()<.55: x=max(1,min(f.w-2,x+r.choice((-1,1)))); f.set(x,y,'h')
            y+=1
    if rune: 
        k,x,y,t=rune; c.faces[k].stamp(x,y,t)
    return c
def fl(m,name,parent,at,rot,frm,size,seed,**kw):
    """one floating stone = one bone, so each can drift on its own"""
    m.bone(name,at,rot,parent); return slab(m.cube(name,frm,size),seed,**kw)
def face(f,x,y,w):
    """a slit of fire with two brighter points"""
    f.rect(x,y,w,2,'g'); f.rect(x,y,w,1,'h'); 
    for a in (x+1,x+w-3): f.rect(a,y,2,2,'k'); f.set(a,y,'W')
