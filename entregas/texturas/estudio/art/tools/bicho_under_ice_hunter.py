from bicho import *
from ruido import noise
P=dict(a='#4A5C70',b='#71879A',c='#9DB2BF',d='#C3D3DA',e='#DFEAEC',f='#F6FAF8',
 o='#5E2030',p='#94384A',q='#C8667A',r='#F0A4AC',s='#FFD8D4',t='#FFF6DC',u='#D8C49A',k='#1C1822')
m=Model('under_ice_hunter',256,128,P,['abcdef','opqrs']); R='abcdef'
def shell(c,seed,lv=4,bands=0):
    """old ivory plates: smooth top, scratches from the ice, bluish shade below"""
    q=random.Random(seed); w,h,d=c.s
    def fn(X,Y,Z,k):
        n=noise((X-w/2)/5+seed,Y/4,Z/5); v=lv-(Y/h)*1.7-(n<.34)+(n>.66)*.6
        if k=='D': v=lv-3
        if k=='T': v=lv+.4-(n<.32)*1.2
        if bands and Z%bands==bands-1: v-=2
        if bands and Z%bands==0: v+=1
        return R[max(0,min(5,int(round(v))))]
    c.each(fn)
    for k in 'TRL':
        f=c.faces[k]
        for _ in range(f.w*f.h//45):
            x,y=q.randrange(f.w),q.randrange(f.h); l=q.randint(2,4)
            for i in range(l): f.sh(x+i,y+i//2,-1)
    return c
O=(0,14,0)
m.bone('body',O)
b=shell(m.cube('body',(-7,-6,-10),(14,10,16)),1,bands=8); shell(m.cube('body',(-4,-8,-8),(8,2,12)),2,5)
b.D.each if False else None
# gills: raw pink slits
for f in (b.L,b.R):
    for i in (3,6,11): f.rect(i,4,1,4,'p'); f.set(i,3,'q'); f.rect(i+1,4,1,4,'a')
# blind head: long wedge, no eyes, pits that listen
m.bone('head',(0,-1,-10),(4,0,0),'body')
h=shell(m.cube('head',(-6,-5,-12),(12,7,12)),4,bands=0); h2=shell(m.cube('head',(-4,-6,-9),(8,1,8)),5,5); s=shell(m.cube('head',(-4,-3,-17),(8,4,5)),6)
for f,l in ((h.L,1),(h.R,0)):
    for i,(x,y) in enumerate(((3,2),(6,2),(9,3))): X=x if l else 11-x; f.set(X,y,'k'); f.set(X,y+1,'p'); f.set(X,y-1,'f')
for x in range(1,8,2): s.F.set(x,3,'t')
s.F.stamp(1,1,'k....k'); s.F.stamp(1,2,'p....p')
# double jaw: outer pair opens sideways, inner one shoots forward
m.bone('jaw',(0,2,-3),(14,0,0),'head'); j=shell(m.cube('jaw',(-5,0,-13),(10,3,13)),7,3); j.T.rect(1,0,8,12,'p'); j.T.rect(2,1,6,10,'o')
def teeth(c,k,pat):
    for x in range(c.faces[k].w):
        ch=pat[x%len(pat)]
        if ch!='.': c.faces[k].set(x,0,ch)
tf=m.cube('jaw',(-5,-2,-13),(10,2,0)); tf.F.stamp(0,0,'t.t..t.t.t\nttut.tuttu'[:21])
for sx,n in ((-1,'r'),(1,'l')):
    t=m.cube('jaw',(sx*5-(0 if sx>0 else 0),-2,-13),(0,2,11)); t.R.stamp(0,0,'t..t..t..t.\ntu.tu.tu.tu')
ut=m.cube('head',(-4,1,-17),(8,3,0)); ut.F.stamp(0,0,'tutuutut\nt.t..t.t\nt......t')
for sx in (-1,1):
    t=m.cube('head',(sx*4,1,-17),(0,2,9)); t.R.stamp(0,0,'tuutuutuu\n.t..t..t.')
m.bone('inner_jaw',(0,1,-2),(0,0,0),'head'); ij=m.cube('inner_jaw',(-2,-1,-12),(4,3,11)); ij.fill('opqrs',2,8,low=-1); ij.F.stamp(0,0,'tstt\nkook\nutut'.replace('s','t'))
for n,sx in (('right',-1),('left',1)):
    m.bone('mandible_'+n,(sx*5,1,-9),(0,sx*16,sx*8),'head')
    if sx<0:
        M=shell(m.cube('mandible_'+n,(-2,-1,-12),(2,3,12)),9); M2=m.cube('mandible_'+n,(-1,0,-15),(1,2,3)); M2.fill('abcdef',2,3)
        for x in range(1,11,3): M.L.set(x,1,'t'); M.L.set(x,2,'u')
    else: m.cube('mandible_'+n,(0,-1,-12),(2,3,12),mirror=True,share=M); m.cube('mandible_'+n,(0,0,-15),(1,2,3),mirror=True,share=M2)
    # antennae, very long
    m.bone('antenna_'+n,(sx*3,-4,-11),(-24,sx*-28,0),'head'); a=m.cube('antenna_'+n,(-.5,-.5,-20),(1,1,20))
    for k in 'RLTD':
        f=a.faces[k]
        for y in range(f.h):
            for x in range(f.w): i=max(x,y); f.set(x,y,'q' if i%5==0 else 'd' if i%2 else 'c')
    a.F.set(0,0,'q')
    # gripping arms with ice hooks, reach UP to the ceiling when flipped
    m.bone('arm_'+n,(sx*6,1,-7),(-12,sx*-34,sx*14),'body'); m.bone('claw_'+n,(sx*-1,0,-11),(26,sx*30,0),'arm_'+n); m.bone('pincer_'+n,(sx*1,-1.5,-7),(-14,0,0),'claw_'+n)
    if sx<0:
        A1=shell(m.cube('arm_'+n,(-2,-2,-12),(4,4,13)),11); C1=shell(m.cube('claw_'+n,(-3,-3,-8),(6,6,9)),12); C2=shell(m.cube('claw_'+n,(-2,1,-15),(3,2,7)),13); P1=shell(m.cube('pincer_'+n,(-2,-1,-8),(3,2,8)),14)
        C2.F.rect(0,0,3,2,'k'); P1.F.rect(0,0,3,2,'k')
        for f in (C1.R,C1.L): f.rect(8 if f is C1.L else 0,1,1,4,'q')
        for x in range(1,7,2): P1.D.set(1,x,'t'); C2.T.set(1,x,'t')
    else:
        m.cube('arm_'+n,(-2,-2,-12),(4,4,13),mirror=True,share=A1); m.cube('claw_'+n,(-3,-3,-8),(6,6,9),mirror=True,share=C1); m.cube('claw_'+n,(-1,1,-15),(3,2,7),mirror=True,share=C2); m.cube('pincer_'+n,(-1,-1,-8),(3,2,8),mirror=True,share=P1)
# eel body: chain of plates with pink skin between, hooked legs on the first four
par='body'; pv=(0,-1,6)
D=[(13,9,11),(12,8,11),(10,7,11),(8,6,10),(6,5,10),(4,4,9)]
for i,(w,hh,l) in enumerate(D,1):
    nm=f'segment_{i}'; m.bone(nm,pv,(0,0,0),par); par=nm; pv=(0,0,l)
    k=m.cube(nm,(-w/2+1,-hh/2+1,-1),(w-2,hh-2,2)); k.fill('opqrs',2,i,low=0)
    c=shell(m.cube(nm,(-w/2,-hh/2,1),(w,hh,l-1)),20+i,bands=0)
    for f in (c.L,c.R): 
        e=0 if f is c.L else f.w-1; f.rect(e,0,1,f.h,'f'); f.rect((f.w-1) if f is c.L else 0,0,1,f.h,'b')
    c.T.rect(0,0,w,1,'b'); 
    r=m.cube(nm,(0,-hh/2-3,2),(0,3,l-2)); 
    for x in range(l-2):
        for y in range(3):
            if y>=2-(l-2-x)%4: r.R.set(x,y,'r' if y==0 else 'q' if y==1 else 'c')
    if i<=4:
        for n,sx in (('right',-1),('left',1)):
            ln=f'leg_{n}_{i}'; m.bone(ln,(sx*(w/2-1),hh/2-2,5),(0,sx*(12-i*8),sx*28),nm); m.bone(ln+'_lower',(sx*7,0,0),(0,0,sx*58),ln)
            if sx<0 and i==1:
                G=shell(m.cube(ln,(-8,-1,-1),(8,2,2)),31); G2=shell(m.cube(ln+'_lower',(-8,-.5,-.5),(8,1,1)),32); G2.R.set(0,0,'k')
                for k in 'TDF': G2.faces[k].rect(0,0,2,1,'k')
                G2.B.rect(6,0,2,1,'k')
            else: m.cube(ln,(-8 if sx<0 else 0,-1,-1),(8,2,2),mirror=sx>0,share=G); m.cube(ln+'_lower',(-8 if sx<0 else 0,-.5,-.5),(8,1,1),mirror=sx>0,share=G2)
m.bone('tail_fan',(0,0,9),(0,0,0),par); t=m.cube('tail_fan',(-9,0,-1),(18,0,13))
for k in 'T':
    f=t.faces[k]
    for y in range(13):
        for x in range(18):
            dx=abs(x-8.5); z=12-y
            if z<13-dx*.55 and dx<2+z*.8: f.set(x,y,'e' if int(math.atan2(x-8.5,z+3)*9)%3 else 'q')
if __name__=='__main__': m.build().sheet(110,14,ground=(150,185,200),night=False)
