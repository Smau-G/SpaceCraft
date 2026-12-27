from bicho import *
from ruido import noise
P=dict(a='#0B1730',b='#122546',c='#1B3860',d='#2A5280',e='#4478A4',f='#76A6C4',g='#B2D4DE',h='#E6F4F2',
 o='#0F6E8C',p='#2CC4DC',q='#86F4F4',r='#EAFFFA',k='#050A16',w='#F4FFFF')
m=Model('choir_ray',256,256,P,['abcdefgh','opqr']); m.g=dict(o='#083C50',p='#1FA0BC',q='#6CE0E4',r='#EAFFFA',w='#9CC8D0')
R='abcdefgh'
def skin(c,o,top,bot,belly=.62,ks='FBRLTD'):
    """deep-water hide: navy back with drifting pale marbling, light underside, no straight lines"""
    ox,oy,oz=o
    def fn(X,Y,Z,k):
        x,y,z=X+ox,Y+oy,Z+oz; ax=abs(x+.5); t=(y-top)/(bot-top)
        n=noise(ax/9,y/7+3,z/13)*.65+noise(ax/4,y/4,z/5+9)*.35
        if k=='D' or t>belly+(n-.5)*.35:
            v=6 if n>.42 else 5
            if k=='D' and int(ax)%5==0 and n<.6: v=5 if v==6 else 4
            return R[v]
        v=1.4+2.2*max(0,t)/belly
        if n>.62: v+=1.3
        elif n<.36: v-=.9
        if k=='T' and n>.70: v+=.8
        return R[max(0,min(7,int(round(v))))]
    return c.each(fn,ks)
def box(bone,o,p,size,top=-16,bot=4,**k): return skin(m.cube(bone,tuple(a-b for a,b in zip(p,o)),size),p,top,bot,**k)
O=(0,-6,0); m.bone('body',O)
b=box('body',O,(-16,-15,-22),(32,17,44)); b2=box('body',O,(-10,-18,-18),(20,3,34)); b3=box('body',O,(-11,2,-18),(22,2,34))
# lines of light: two long strings of beads on each flank and one along the spine
def beads(f,pts,big=()):
    for i,(x,y) in enumerate(pts):
        c='q' if i%4 else 'r'; f.set(x,y,c); f.set(x+1,y,'p' if i%4 else 'q')
        if i%4==0: f.set(x,y-1,'p'); f.set(x,y+1,'o')
for f in (b.L,b.R): 
    beads(f,[(x,6+round(1.6*math.sin(x*.22))) for x in range(1,43,3)]); beads(f,[(x,11+round(1.2*math.sin(x*.18+2))) for x in range(3,42,5)])
for i in range(1,33,3): b2.T.set(9,i,'q' if i%2 else 'r'); b2.T.set(10,i,'q' if i%2 else 'r'); b2.T.set(9,i+1,'o'); b2.T.set(10,i+1,'o')
# head: broad, whale mouth, two horns like a manta
OH=(0,-6,-22); m.bone('head',(0,0,-22),(0,0,0),'body')
h=box('head',OH,(-14,-14,-40),(28,12,19)); h2=box('head',OH,(-10,-16,-37),(20,2,16)); h3=box('head',OH,(-10,-12,-43),(20,8,3))
m.bone('jaw',(0,4,-1),(9,0,0),'head'); j=box('jaw',(0,-2,-23),(-13,-2,-41),(26,5,19),-14,4,belly=.3); j.T.rect(1,1,24,17,'a'); j.T.stamp(3,2,'\n'.join('b.b.b.b.b.b.b.b.b.b' for _ in range(14)))
for f,l in ((h.L,1),(h.R,0)):
    x=lambda i:(i if l else f.w-1-i)
    for i in range(16): f.set(x(i),10-(i>9)-(i>13),'k')
    for a,bb,c in ((9,4,'e'),(10,4,'e'),(11,4,'e'),(8,5,'e'),(9,5,'k'),(10,5,'k'),(11,5,'k'),(12,5,'e'),(8,6,'k'),(9,6,'w'),(10,6,'k'),(11,6,'k'),(12,6,'k'),(9,7,'k'),(10,7,'k'),(11,7,'k'),(10,8,'f'),(9,8,'f'),(11,8,'f')): f.set(x(a),bb,c)
    beads(f,[(x(i),2) for i in range(2,17,4)])
for n,sx in (('right',-1),('left',1)):
    m.bone('horn_'+n,(sx*11,-1,-20),(8,sx*14,0),'head')
    if sx<0:
        H=m.cube('horn_'+n,(-3,-3,-12),(5,4,13)); skin(H,(-14,-10,-50),-14,2); H.F.stamp(0,0,'.qq..\nqrrq.\n.qq..'.replace('.','c'))
    else: m.cube('horn_'+n,(-2,-3,-12),(5,4,13),mirror=True,share=H)
    # wings: three plates, each its own joint
    par='body'; dims=[(20,5,38,-19),(18,3,30,-14),(16,2,20,-8)]; off=0
    for i,(w,t,d,z0) in enumerate(dims,1):
        nm=f'wing_{n}_{i}'; m.bone(nm,((sx*15,1,0) if i==1 else (sx*(dims[i-2][0]-1),0,3)),(0,sx*-4,sx*(5 if i==1 else -7)),par); par=nm
        if sx<0:
            c=m.cube(nm,(-w,-t/2,z0),(w,t,d)); base=[14,33,50][i-1]
            def fn(X,Y,Z,k,w=w,d=d,base=base,z0=z0):
                g=base+w-X; z=Z+z0; nn=noise(g/8,2,z/10)*.6+noise(g/3.5,5,z/5)*.4
                if k=='D': 
                    return R[6 if nn>.45 else 5] if int(z+g*.3)%7 else 'e'
                v=2.4 if nn>.6 else 1 if nn<.36 else 1.7
                if (z+g*.45)%9<1.1: v+=1.2
                if Z<2: v+=1.6
                if Z>=d-2: v+=2.2 if (X%3) else 1
                return R[max(0,min(7,int(round(v))))]
            c.each(fn); W_=globals().setdefault('WG',{}); W_[i]=c
            for q in range(1,w-1,3):
                y=int(d*.30+q*.25); c.T.set(q,c.T.h-1-y,'q' if q%2 else 'r'); c.T.set(q+1,c.T.h-1-y,'o'); 
                if i<3: c.T.set(q,c.T.h-1-int(d*.68),'p')
        else: m.cube(nm,(0,-t/2,z0),(w,t,d),mirror=True,share=WG[i])
# tail: long chain
par='body'; oz=22; pv=(0,0,22)
for i,(w,hh,l) in enumerate(((18,12,18),(12,9,17),(8,6,17),(5,4,16)),1):
    nm=f'tail_{i}'; m.bone(nm,pv,(-2,0,0),par); o=(0,-6,oz)
    c=box(nm,o,(-w//2 if w%2==0 else -w/2,-6-hh//2-1,oz-1),(w,hh,l+1),-15,2)
    for f in (c.L,c.R): beads(f,[(x,hh//2) for x in range(2,l-1,4)])
    par=nm; pv=(0,0,l); oz+=l
m.bone('fluke',(0,0,16),(0,0,0),par)
fl=m.cube('fluke',(-13,-1,-3),(26,1,14))
for k in 'TD':
    for y in range(14):
        for x in range(26):
            dx=abs(x-12.5); z=(13-y); lim=z-dx*.62   # swept crescent
            if -1.5<lim<7.5: fl.faces[k].set(x,y,('b' if lim<4 else 'd' if lim<6 else 'f') if k=='T' else 'f')
for i in range(3): 
    c=m.cube(('tail_1','tail_2','tail_3')[i],(0,(-13,-10,-7)[i],3),(0,(6,5,4)[i],10)); 
    for y in range(c.R.h):
        for x in range(10):
            if y>=c.R.h-1-(x*.9 if x<5 else (9-x)*1.0+1): c.R.set(9-x,y,'e' if y<2 else 'c')
if __name__=='__main__': m.build().sheet(130,2,ground=(50,80,105),night=True)
