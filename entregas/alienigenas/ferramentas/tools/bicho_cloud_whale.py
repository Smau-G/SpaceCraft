from bicho import *
P=dict(a='#7A4A22',b='#96622F',c='#B27E42',d='#CB9B5A',e='#DEB878',f='#ECCF98',g='#F6E3B9',h='#FFF4DA',
 i='#A8582A',j='#C67838',k='#E09A4E',l='#F2BC72',m='#FBDA9C', w='#FFF6D0',x='#3A2014',y='#1C0F0C')
m=Model('cloud_whale',512,512,P,['abcdefgh','ijklm'])
m.g=dict(i='#120602',j='#2A1004',k='#4A2208',l='#5E3410',m='#6E4618',w='#FFE9A8')
_r=np.random.RandomState(7); _T=_r.rand(16,16,16)
def noise(x,y,z):
    q=[int(math.floor(v)) for v in(x,y,z)]; f=[v-i for v,i in zip((x,y,z),q)]; f=[t*t*(3-2*t) for t in f]; s=0
    for i in(0,1):
        for j in(0,1):
            for k in(0,1): s+=_T[(q[0]+i)%16,(q[1]+j)%16,(q[2]+k)%16]*(f[0] if i else 1-f[0])*(f[1] if j else 1-f[1])*(f[2] if k else 1-f[2])
    return s
R='abcdefgh'
def skin(c,ox,oy,oz,top,bot,ribs=True,belly=.72,ks='FBRLTD'):
    """countershaded hide. o* = cube origin in whale space; clouds of amber on the back, ribs and light through the belly"""
    H=bot-top
    def fn(X,Y,Z,k):
        x,y,z=X+ox,Y+oy,Z+oz; t=(y-top)/H; ax=abs(x+.5)
        n=noise(ax/11+3,y/8,z/19)*.65+noise(ax/5,y/4+7,z/8)*.35
        edge=belly+.05*math.sin(z*.13)+(noise(1,ax/7,z/9)-.5)*.10
        if t>edge or k=='D':                      # gas belly: long pleats, light inside
            if not ribs: return 'g' if n>.5 else 'f'
            p=(int(ax) if k in 'DFB' else int(y))%6
            glow=noise(ax/13,2,z/15)
            if p==0: return 'e' if glow<.6 else 'l'
            if p==1: return 'h'
            v=2 if glow<.40 else 3 if glow<.56 else 4
            if k!='D' and t-edge<.035: return 'f'
            return 'ijklm'[v] if glow>.44 else ('g' if n>.46 else 'f')
        base=2.6+3.4*min(1,t/belly)
        if n>.60: base-=1.6                        # cloud blotches
        elif n>.54: base-=.7
        elif n<.33: base+=.9
        if k=='T': base+=.5
        s=int(x*13+y*7+z*29)%23
        if s==0 and n<.5: base+=.8                 # sparse pores
        return R[max(0,min(7,int(round(base))))]
    return c.each(fn,ks)
def box(bone,o,p,size,top,bot,**k):
    """p = position in whale space; o = pivot of the bone in whale space"""
    c=m.cube(bone,tuple(a-b for a,b in zip(p,o)),size); return skin(c,*p,top,bot,**k)
Y0=-46;Y1=6   # back and belly in model space
O=(0,-20,0)
m.bone('body',O)
b=box('body',O,(-30,-42,-36),(60,44,76),Y0,Y1)
box('body',O,(-22,-47,-30),(44,5,62),Y0,Y1); box('body',O,(-23,2,-32),(46,5,64),Y0,Y1)
box('body',O,(-35,-34,-28),(5,26,58),Y0,Y1); box('body',O,(30,-34,-28),(5,26,58),Y0,Y1); box('body',O,(-15,7,-24),(30,4,46),Y0,Y1+4)
box('body',O,(-24,-40,40),(48,38,6),Y0,Y1)
# dorsal ridge of soft gas sacs
for i,(z,w,h,l) in enumerate(((-20,14,4,16),(0,12,5,14),(18,8,4,12))): box('body',O,(-w//2,-47-h,z),(w,h,l),Y0-h,Y1,ribs=False)
# head
OH=(0,-20,-36); m.bone('head',(0,0,-36),parent='body')
hd=box('head',OH,(-27,-39,-84),(54,28,50),Y0,Y1,belly=.95)
box('head',OH,(-20,-43,-76),(40,4,40),Y0,Y1); box('head',OH,(-20,-36,-89),(40,20,5),Y0,Y1,belly=.95)
box('head',OH,(-31,-33,-66),(4,16,30),Y0,Y1,belly=.95); box('head',OH,(27,-33,-66),(4,16,30),Y0,Y1,belly=.95)
OJ=(0,-9,-38); m.bone('jaw',(0,11,-2),(7,0,0),'head')
jw=box('jaw',OJ,(-25,-9,-84),(50,11,48),-30,2,belly=.45); box('jaw',OJ,(-18,2,-78),(36,4,40),-30,4,belly=.3); box('jaw',OJ,(-18,-8,-88),(36,8,4),-30,2,belly=.45)
for k in 'T': jw.faces[k].rect(2,2,46,46,'i'); 
f=jw.T
for y in range(3,46):
    for x in range(4,46): f.set(x,y,'j' if noise(x/7,3,y/7)>.5 else 'i')
# mouth line and eyes
for k in 'RL':
    f=hd.faces[k]; z=lambda i:(i if k=='L' else f.w-1-i)
    for i in range(0,46): 
        yy=27-int(max(0,i-30)*.30); f.set(z(i),yy,'a'); f.set(z(i),yy-1,'g' if i%7 else 'f')
    ex=11; EY='''
..ffggggff..
.fecbbbbcef.
fdbxxxxxxbdf
fcxxyyyyxxcf
.fxywwyyyxf.
.gdxyyyyxdg.
..ghffffhg..'''.strip('\n').split('\n')
    for j,r in enumerate(EY):
        for i,c in enumerate(r if k=='L' else r):
            if c!='.': f.set((ex-6+i) if k=='L' else (f.w-ex-6+i),11+j,c)
f=hd.D; f.rect(1,1,52,46,'j')
# baleen: long combs that hang out of the mouth and strain the acid
BA={}
for s,sx in (('right',-1),('left',1)):
    for i,(z,l) in enumerate(((-6,18),(-18,24),(-30,27),(-42,22)),1):
        n=f'baleen_{s}_{i}'; m.bone(n,(sx*24,7,z),(0,0,sx*-6),'head')
        c=m.cube(n,(0,0,-6),(0,l,12)); f=c.R
        for x in range(12):
            L=l-[5,1,3,0,4,2,0,5,1,3,2,6][(x+i)%12]
            if x%3==2: L=int(L*.45)
            for y in range(L): f.set(x,y,'g' if y>L-3 else 'fedf'[(x*2+i)%4] if y>2 else 'c')
            if x%3==1: f.set(x,L-1,'w')
# tail chain
O1=(0,-22,38); m.bone('tail_1',(0,-2,38),(-5,0,0),parent='body'); box('tail_1',O1,(-22,-39,36),(44,34,34),-44,2); 
O2=(0,-24,68); m.bone('tail_2',(0,-2,30),(-7,0,0),parent='tail_1'); box('tail_1',O1,(-16,-43,38),(32,4,26),-47,2); box('tail_1',O1,(-16,-5,38),(32,4,22),-44,2); box('tail_2',O2,(-14,-35,66),(28,22,30),-40,-8)
O3=(0,-25,94); m.bone('tail_3',(0,-1,26),(6,0,0),parent='tail_2'); box('tail_2',O2,(-9,-38,68),(18,3,24),-42,-8); box('tail_3',O3,(-8,-31,92),(16,13,20),-34,-14)
def sail(c,edge,seed=0):
    """fin membrane: strong fingers, light skin between, ragged trailing rim. edge(x) -> length"""
    for k in 'TD':
        f=c.faces[k]
        for x in range(f.w):
            for y in range(f.h):
                n=noise(x/6+seed,1,y/6); v='efg'[0 if n<.36 else 1 if n<.6 else 2]
                f.set(x,y,v)
    return c
# flukes
for s,sx in (('right',-1),('left',1)):
    OF=(0,-25,110); n='fluke_'+s; m.bone(n,(sx*3,0,16),(0,sx*-24,sx*-4),'tail_3')
    if sx<0:
        F=m.cube(n,(-36,-2,-4),(38,4,20))
        for k in 'FBRLTD':
            f=F.faces[k]
            for y in range(f.h):
                for x in range(f.w):
                    X,Y,Z=f.pos(x,y); q=(X*.55+Z)%7; nn=noise(X/7,4,Z/6)
                    v=4+(nn>.55)-(q<1)*2+(q>=1 and q<2)*1
                    if Z<3: v-=1
                    if k=='D': v+=1
                    f.set(x,y,R[max(0,min(7,v))])
        T1=m.cube(n,(-44,-1,4),(10,2,12))
        for k in 'FBRLTD':
            f=T1.faces[k]; f.rect(0,0,f.w,f.h,'e')
            for x in range(0,f.w,4): f.rect(x,0,1,f.h,'c')
        T1.R.rect(0,0,12,2,'h'); T1.B.rect(0,0,10,2,'g')
    else: m.cube(n,(-2,-2,-4),(38,4,20),mirror=True,share=F); m.cube(n,(34,-1,4),(10,2,12),mirror=True,share=T1)
    # side fins: two joints
    a='fin_'+s+'_1'; b_='fin_'+s+'_2'
    m.bone(a,(sx*28,10,-20),(0,sx*-18,sx*16),'body'); m.bone(b_,(sx*26,0,2),(0,sx*-14,sx*-12),a)
    if sx<0:
        A=m.cube(a,(-28,-3,-10),(30,6,24)); B=m.cube(b_,(-28,-2,-8),(29,4,18)); C=m.cube(b_,(-36,-1,-2),(9,2,11))
        for c,X0,Z0 in ((A,30,0),(B,58,4),(C,68,10)):
            for k in 'FBRLTD':
                f=c.faces[k]
                for y in range(f.h):
                    for x in range(f.w):
                        X,Y,Z=f.pos(x,y); gx=X0-X; gz=Z+Z0; q=(gz+gx*.18)%8; nn=noise(gx/8,5,gz/7)
                        v=4+(nn>.52)-(nn>.68)-(q<1.2)*2+(1.2<=q<2.2)
                        if gz<3 and k!='D': v=3
                        if k=='D': v+=1
                        if k=='B': v=6 if x%4 else 4
                        f.set(x,y,R[max(0,min(7,int(v)))])
    else:
        m.cube(a,(-2,-3,-10),(30,6,24),mirror=True,share=A); m.cube(b_,(-1,-2,-8),(29,4,18),mirror=True,share=B); m.cube(b_,(27,-1,-2),(9,2,11),mirror=True,share=C)
if __name__=='__main__': m.build().sheet(190,-10,ground=(190,160,110),night=True)
