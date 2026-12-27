"""seven more creatures of the Moon"""
from bicho import *
from ruido import noise
import sys
GR=dict(a='#3C3A49',b='#555462',c='#70707C',d='#8D8D95',e='#AAA9AB',f='#C7C4BE',g='#E4DFD2',k='#15131C',w='#FFFFFF')
R='abcdefg'
def hide(c,o,s=0,lv=3.2,sc=4,ks='FBRLTD',R=R,mir=True):
    def fn(X,Y,Z,k):
        x=X+o[0]+.5; x=abs(x) if mir else x; n=noise(x/sc+s,(Y+o[1])/sc,(Z+o[2])/sc)*.7+noise(x/1.7,(Y+o[1])/1.7+s,(Z+o[2])/1.7)*.3
        v=lv+(.9 if k=='T' else -1.5 if k=='D' else .4-(Y/max(1,c.s[1]))*1.1)+(n>.60)-(n<.38)
        return R[max(0,min(len(R)-1,int(round(v))))]
    return c.each(fn,ks)
def pair(): return (('right',-1),('left',1))
def grazer():
    P=dict(GR,o='#5A4A38',p='#8A7050',q='#B89A6C',r='#E0C894'); m=Model('crater_grazer',128,128,P,[R,'opqr'])
    m.bone('body',(0,18,0)); hide(m.cube('body',(-10,-1,-10),(20,4,20)),(-10,0,-10),1,2.4)
    # shell = crater: low flank, tall ring, dark bowl that stores the sun
    m.bone('shell',(0,-1,0),(0,0,0),'body')
    S=hide(m.cube('shell',(-13,-4,-13),(26,4,26)),(-13,0,-13),3,3.3); hide(m.cube('shell',(-11,-7,-11),(22,3,22)),(-11,3,-11),4,3.6)
    for (x,z,w,d) in ((-9,-10,18,4),(-9,6,18,4),(-10,-6,4,12),(6,-6,4,12)):
        c=hide(m.cube('shell',(x,-10,z),(w,3,d)),(x,6,z),6,4.2)
    fl=m.cube('shell',(-6,-8,-6),(12,1,12))
    for y in range(12):
        for x in range(12):
            d=math.hypot(x-5.5,y-5.5); n=noise(x/3,2,y/3); fl.T.set(x,y,'r' if d<1.6 else 'q' if d<3.2+n else 'p' if d<5+n else 'o')
    m.g=dict(o='#0A0704',p='#2A1E10',q='#6A5228',r='#C8A860')
    for f in (S.L,S.R,S.F,S.B):       # growth rings and rays, like ejecta
        for x in range(0,f.w):
            if (x*7+3)%5==0: f.set(x,1,'g'); f.set(x,2,'f')
            if x%6==2: f.rect(x,1,1,3,'b')
    m.bone('neck',(0,0,-10),(12,0,0),'body'); hide(m.cube('neck',(-3,-2,-5),(6,4,6)),(-3,0,0),7,2.6)
    m.bone('head',(0,0,-5),(4,0,0),'neck'); h=hide(m.cube('head',(-4,-3,-5),(8,5,5)),(-4,0,0),8,3.4)
    sn=hide(m.cube('head',(-6,0,-8),(12,3,5)),(-6,2,-3),9,3); sn.F.rect(0,1,12,2,'k'); sn.F.stamp(0,1,'d.c.c.c.c.cd'); sn.F.stamp(0,2,'c..........c'); sn.D.rect(1,0,10,3,'k')
    for f,l in ((h.L,1),(h.R,0)):
        for x,y,c in ((2,1,'k'),(3,1,'k'),(2,2,'k'),(3,2,'k'),(2,1,'w'),(1,0,'g'),(2,0,'g'),(3,0,'g')): f.set(x if l else 4-x,y,c)
    LG=None
    for a,z in (('front',-7),('back',7)):
        for n,sx in pair():
            m.bone(f'leg_{a}_{n}',(sx*9,1,z),(0,sx*(-25 if a=='front' else 25),0),'body')
            if not LG: LG=hide(m.cube(f'leg_{a}_{n}',(-3,0,-3),(5,5,6)),(0,0,0),10,2.7,mir=False); LG.F.stamp(0,3,'.....\ngagag'); 
            else: m.cube(f'leg_{a}_{n}',(-3 if sx<0 else -2,0,-3),(5,5,6),mirror=sx>0,share=LG)
    m.bone('tail',(0,1,10),(-18,0,0),'body'); hide(m.cube('tail',(-2,-1,0),(4,2,7)),(-2,0,0),11,2.8)
    return m,(38,16)
def lark():
    P=dict(a='#5A1E0C',b='#8E3410',c='#C8561A',d='#F0842C',e='#FFB45A',f='#FFE0A0',g='#FFFBE8',h='#5C7488',i='#94B4C4',j='#D0E8F0',w='#FFFFFF',k='#180C08'); O='abcdefg'
    m=Model('glass_lark',32,32,P,[O,'hij']); m.g=dict(d='#3A1804',e='#6A3810',f='#A87838',g='#D8C090')
    m.bone('body',(0,20,0),(-14,0,0)); b=m.cube('body',(-2,-2,-3),(4,4,6))
    def gl(X,Y,Z,k): v=2.2+(X+Z+Y)%7*.12+(Y<1)*1.4-(Y>2)*.6+(Z>3)*.8; return O[max(0,min(6,int(round(v))))]
    b.each(gl); b.L.stamp(1,0,'gf\nf.'); b.R.stamp(3,0,'fg\n.f'); b.T.stamp(1,2,'gf\nf.')
    m.bone('head',(0,-1.5,-2.5),(14,0,0),'body'); h=m.cube('head',(-1.5,-2,-2.5),(3,3,3)); h.each(gl); h.L.stamp(0,0,'gk.\n...'); h.R.stamp(0,0,'.kg\n...')
    bk=m.cube('head',(-.5,-.5,-4.5),(1,1,2)); bk.fill('hij',1,1)
    for n,sx in pair():
        for i,(z,ry,l) in enumerate(((-1,-18,8),(1.5,24,6)),1):
            nm=f'blade_{n}_{i}'; m.bone(nm,(sx*2,-1,z),(0,sx*ry,sx*-24),'body')
            c=m.cube(nm,(-l if sx<0 else 0,0,-1),(l,0,3),mirror=sx>0); f=c.T
            for x in range(l):
                for y in range(3):
                    if x<1 and y!=1 or (x==1 and y==0): continue
                    f.set(x,y,'j' if y==2 else 'i' if y==1 else 'h')
            c.D.a=[['.']*l for _ in range(3)]
            f=c.T
        m.bone('leg_'+n,(sx*1,2,0),(14,0,0),'body'); c=m.cube('leg_'+n,(-.5,0,-.5),(1,2,1)); c.fill('hij',0,1)
    m.bone('tail',(0,-.5,3),(-10,0,0),'body'); t=m.cube('tail',(-1.5,0,0),(3,0,5)); t.T.stamp(0,0,'j.j\niji\n.i.\n.h.\n.h.'); t.D.a=[['.']*3 for _ in range(5)]
    return m,(20,19)
def mole():
    P=dict(GR,o='#7A3040',p='#B0505C',q='#E08A88',r='#FFC4B4'); m=Model('regolith_mole',64,64,P,[R,'opqr'])
    m.bone('body',(0,19,1)); 
    for (fr,s) in (((-5,-4,-6),(10,8,12)),((-4,-5,-5),(8,1,10)),((-6,-2,-3),(1,5,8)),((5,-2,-3),(1,5,8)),((-4,-3,6),(8,6,2))):
        c=hide(m.cube('body',fr,s),fr,2,2.5,6); 
        for k in 'FBRLT':      # sleek combed coat: long glossy strokes
            f=c.faces[k]
            for y in range(1,f.h,3):
                for x in range((y*3)%5,f.w,7): f.rect(x,y,3,1,'d'); 
    m.bone('head',(0,0,-6),(6,0,0),'body'); h=hide(m.cube('head',(-3,-3,-4),(6,6,4)),(-3,0,0),4,2.8); hide(m.cube('head',(-2,-1,-6),(4,4,2)),(-2,0,0),5,3)
    # star: six fleshy points, each its own bone
    m.bone('star',(0,-1,-6),(0,0,0),'head'); c=m.cube('star',(-1.5,-1.5,-1.6),(3,3,1)); c.F.stamp(0,0,'qrq\nkpk\nqpq'); [c.faces[k].rect(0,0,3,3,'o') for k in 'RLTD']
    A=None
    for i in range(6):
        a=i*60; m.bone(f'star_{i+1}',(0,0,-.5-i*.07),(0,0,a),'star')
        if not A:
            A=m.cube(f'star_{i+1}',(-1,-4.5,-.5),(2,4,1)); A.F.stamp(0,0,'r.\nqr\npq\npq'.replace('.','q')); A.B.rect(0,0,2,4,'o'); A.R.rect(0,0,1,4,'p'); A.L.rect(0,0,1,4,'p'); A.T.rect(0,0,2,1,'r')
        else: m.cube(f'star_{i+1}',(-1,-4.5,-.5),(2,4,1),share=A)
    for n,sx in pair():
        m.bone('arm_'+n,(sx*5,2,-4),(0,sx*-24,sx*16),'body'); m.bone('claw_'+n,(sx*3,1,-1),(18,sx*-10,sx*10),'arm_'+n)
        if sx<0:
            a=hide(m.cube('arm_'+n,(-4,-1,-2),(5,3,3)),(0,0,0),6,2.6,mir=False); q=m.cube('claw_'+n,(-3,-1,-5),(5,2,5)); q.fill('opqr',1,3)
            q.F.stamp(0,0,'gfgfg\n.....'.replace('.','c')); q.T.stamp(0,0,'gkgkg\ngkgkg\nf.f.f'); q.D.stamp(0,0,'gkgkg\nfkfkf')
            b_=hide(m.cube('body',(-6,3,3),(3,2,4)),(0,0,0),7,2.4,mir=False)
        else: m.cube('arm_'+n,(-1,-1,-2),(5,3,3),mirror=True,share=a); m.cube('claw_'+n,(-2,-1,-5),(5,2,5),mirror=True,share=q); m.cube('body',(3,3,3),(3,2,4),mirror=True,share=b_)
    m.bone('tail',(0,1,8),(-20,0,0),'body'); t=m.cube('tail',(-.5,-.5,0),(1,1,5)); t.fill('opqr',1,2)
    return m,(30,18)
def tide():
    P=dict(a='#4A2C08',b='#7A4C10',c='#B07A1C',d='#D8A434',e='#F2CC60',f='#FFECA8',g='#26262C',h='#44454E',i='#6C6E7A',j='#A0A2AC',l='#D8D8DC',o='#3A1008',p='#7A2418',q='#C04A2C',r='#FF9A30',s='#FFE8A0',k='#0E0B0C',t='#EDE4CC')
    G='abcdef'; I='ghijl'; m=Model('tide_mimic',256,128,P,[G,I,'opqrs']); m.g=dict(q='#30100A',r='#C86A18',s='#FFE8A0')
    def foil(c,s):
        """crumpled gold sheet: hard triangular facets, never even"""
        def fn(X,Y,Z,k):
            u,v={'F':(X,Y),'B':(X,Y),'R':(Z,Y),'L':(Z,Y),'T':(X,Z),'D':(X,Z)}[k]; a=(u+v*.7+s*3)%6; b=(u-v*.9+s*5)%7; n=noise(u/4+s,v/4,s)
            w=2.4+(a<1)*1.7+(b<1)*1.2-(a>5)*1.3-(b>6)*1+(n>.6)*.8-(n<.36)*1+(k=='T')*.6-(k=='D')*1.5
            return G[max(0,min(5,int(round(w))))]
        c.each(fn)
        for k in 'FBRL':
            f=c.faces[k]
            if f.w>6 and f.h>4:
                f.rect(0,0,f.w,1,'e'); f.rect(0,f.h-1,f.w,1,'a')
                for x in range(2,f.w,5): f.set(x,0,'b')
        return c
    def iron(c,s): return c.fill(I,2,s)
    m.bone('body',(0,7,0))
    foil(m.cube('body',(-11,-3,-11),(22,8,22)),1); 
    for a,(x,z) in enumerate(((-9,-13),(-9,11))): foil(m.cube('body',(x,-2,z),(18,6,2)),2+a)
    for a,x in enumerate((-13,11)): foil(m.cube('body',(x,-2,-9),(2,6,18)),4+a)
    # crooked cabin on top, tilted plates
    m.bone('cabin',(0,-3,0),(3,9,-5),'body'); c=iron(m.cube('cabin',(-8,-11,-8),(16,11,15)),3); foil(m.cube('cabin',(-9,-9,-4),(1,8,10)),7); foil(m.cube('cabin',(8,-10,-6),(1,7,9)),8); foil(m.cube('cabin',(-6,-13,-6),(11,2,10)),9)
    for x in (1,11): c.F.stamp(x,1,'gggg\ngkkg\ngkkg\n.gg.')
    # hatch = mouth
    m.bone('hatch',(0,-1,-8),(-32,0,0),'cabin'); h=iron(m.cube('hatch',(-4,-7,-1),(8,7,1)),5); h.F.stamp(0,0,'ljjjjjjh\nj.iiii.h\nj.i..i.h\nj.i..i.h\nj.iiii.h\nj......h\nhhhhhhhg'); h.B.rect(0,0,8,7,'p'); h.B.rect(1,1,6,5,'o')
    m.bones[-1]['pivot']=[0,-8,-8]; h.f=(-4,0,-1)
    c.F.rect(4,3,8,7,'k'); c.F.stamp(4,3,'pooooooo\nokkkkkko\nokkkkkko\nokkkkkko\nokkkkkko\npokkkkop\nqpooooopq'[:62]); t=m.cube('cabin',(-4,-8,-8.4),(8,7,0)); t.F.stamp(0,0,'tttttttt\nt.t.t.t.\n........\n........\n........\n.t.t.t.t\ntttttttt')
    tn=m.cube('cabin',(-2,-3,-10),(4,1,5)); tn.fill('opqrs',2,2)
    # amber eye where the docking light should be
    m.bone('eye',(5,-13,-5),(0,-9,5),'cabin'); e=m.cube('eye',(-2,-3,-2),(4,4,3)); iron(e,8); e.F.stamp(0,0,'hrrh\nrskr\nrskr\nhrrh')
    m.bone('antenna',(-6,-11,4),(-16,0,-14),'cabin'); a=m.cube('antenna',(-.5,-9,-.5),(1,9,1)); a.fill(I,3,1); d=m.cube('antenna',(-3,-10,-3),(6,1,6)); d.fill(I,3,4)
    B=[None,None,None]
    for a,z in (('front',-1),('back',1)):
        for n,sx in pair():
            nm=f'leg_{a}_{n}'; ry=(45 if (z<0)==(sx<0) else -45); ry={(-1,-1):-45,(-1,1):45,(1,-1):45,(1,1):-45}[z,sx]
            # built along x, folded once
            m.bone(nm,(sx*10,2,z*10),(0,ry*1,sx*-20),'body'); m.bone(nm+'_lower',(sx*8,0,0),(0,0,sx*88),nm); m.bone(nm+'_foot',(sx*14,0,0),(0,0,sx*22),nm+'_lower')
            if B[0] is None:
                B[0]=iron(m.cube(nm,(-9,-1,-1),(9,2,2)),11); B[1]=iron(m.cube(nm+'_lower',(-14,-1,-1),(14,2,2)),12); B[2]=foil(m.cube(nm+'_foot',(-3,-3,-3),(1,6,6)),13)
                for k in 'FBTD': B[1].faces[k].rect(5,0,1,2,'c'); B[1].faces[k].rect(6,0,1,2,'e')
            else: m.cube(nm,(-9 if sx<0 else 0,-1,-1),(9,2,2),mirror=sx>0,share=B[0]); m.cube(nm+'_lower',(-14 if sx<0 else 0,-1,-1),(14,2,2),mirror=sx>0,share=B[1]); m.cube(nm+'_foot',(-3 if sx<0 else 2,-3,-3),(1,6,6),mirror=sx>0,share=B[2])
    return m,(66,4)
def moth():
    P=dict(GR,o='#123C70',p='#2C78C0',q='#74C4F0',r='#E0F8FF'); m=Model('earthshine_moth',64,64,P,[R,'opqr']); m.g=dict(o='#081C38',p='#1C5490',q='#5CA8D4',r='#C8F0FF')
    m.bone('body',(0,19,0)); hide(m.cube('body',(-1.5,-1.5,-3),(3,3,5)),(-1,0,0),1,4,2); m.bone('abdomen',(0,0,2),(-8,0,0),'body'); a=hide(m.cube('abdomen',(-1,-1,0),(2,2,5)),(0,0,0),2,3,2); [a.faces[k].rect(0,0,2,1,'b') for k in 'T']
    for z in (1,3): a.T.rect(0,z,2,1,'b'); a.L.rect(z,0,1,2,'b'); a.R.rect(4-z,0,1,2,'b')
    m.bone('head',(0,-.5,-3),(0,0,0),'body'); h=hide(m.cube('head',(-1.5,-1.5,-2),(3,3,2)),(0,0,0),3,4.5,2); h.F.stamp(0,0,'gfg\nkfk\nkek')
    W=None
    WA='''
...........fggf.
........ffggeeeg
.....ffgeeddddeg
...ffeedddppddef
.ffeeddopqqpodef
gfeedcopqrrqpdee
gedcccopqrrqpdef
gedbccdopqqpodeg
.edbbccddppdddef
.fdcbbcccddddeg.
..fdccbbcccdeg..
...ffdccccdeg...
.....ffffgg.....'''.strip().split('\n')
    H_='''
.gffe......
gfeedee....
gedccddee..
gdbbcoppde.
.dbbcoqrpde
.edbccopoef
..edbbccdef
...edccdef.
....efeff..'''.strip().split('\n')
    for n,sx in pair():
        m.bone('antenna_'+n,(sx*1,-1.5,-2),(-30,sx*-24,0),'head'); q=m.cube('antenna_'+n,(-1,0,-4),(2,0,4)); q.T.stamp(0,0,'f.\ngf\n.f\n.e' if sx<0 else '.f\nfg\nf.\ne.')
        for nm,A,z in (('wing_'+n,WA,-6),('hindwing_'+n,H_,1)):
            m.bone(nm,(sx*1,-1,-1 if nm[0]=='w' else 1),(0,sx*(8 if nm[0]=='w' else -10),sx*-14),'body'); w,hh=len(A[0]),len(A)
            c=m.cube(nm,(-w if sx<0 else 0,0,-6 if nm[0]=='w' else -1),(w,0,hh),mirror=sx>0)
            for y in range(hh):
                for x in range(w):
                    ch=A[y][w-1-x]        # drawn with the root on the left; the face is painted far edge first
                    c.T.set(x,hh-1-y,ch) if ch!='.' else None
    return m,(38,17)
def crawler():
    P=dict(GR,o='#2C5A54',p='#5CB4A0',q='#A8F0D8',r='#F0FFF4',h='#A07A5A',i='#D8B890'); m=Model('vault_crawler',64,64,P,[R,'opqr','hi']); m.g=dict(o='#0C2824',p='#348070',q='#88D8BC',r='#E8FFF4')
    A=B=L=None; par=None; pv=(0,21,-20)
    for i in range(1,15):
        nm=f'segment_{i}'; m.bone(nm,pv,(0,0,0),par); par=nm; pv=(0,0,3)
        if not A:
            A=m.cube(nm,(-3,-2,0),(6,3,3)); A.fill(R,4,1); A.T.stamp(0,0,'effffe\nfgqqgf\ngggggg'.replace('q','r')); A.L.stamp(0,0,'gfe\nedd\nccb'); A.R.stamp(0,0,'efg\ndde\nbcc'); A.D.rect(0,0,6,3,'h')
            B=m.cube(nm,(-2,-3,1),(4,1,2)); B.T.stamp(0,0,'gqqg\nfppf'); B.F.stamp(0,0,'fpqf'); B.B.stamp(0,0,'eope'); B.L.rect(0,0,2,1,'e'); B.R.rect(0,0,2,1,'e')
        else: m.cube(nm,(-3,-2,0),(6,3,3),share=A); m.cube(nm,(-2,-3,1),(4,1,2),share=B)
        for n,sx in pair():
            ln=f'leg_{n}_{i}'; m.bone(ln,(sx*3,0,1.5),(0,sx*-10 if i<8 else sx*14,sx*28),nm)
            if not L: L=m.cube(ln,(-6,-.5,-.5),(6,1,1)); L.fill('hi',1,1); [L.faces[k].rect(0 if k!='B' else 5,0,1,1,'k') for k in 'FTDB']; [L.faces[k].rect(3,0,1,1,'h') for k in 'FTB']; L.R.set(0,0,'k')
            else: m.cube(ln,(-6 if sx<0 else 0,-.5,-.5),(6,1,1),mirror=sx>0,share=L)
    m.bone('head',(0,0,0),(4,0,0),'segment_1'); h=m.cube('head',(-3.5,-2.5,-4),(7,3,4)); h.fill(R,4,7); h.F.stamp(0,0,'fgggggf\nkkeeekk\ndcbbbcd'); h.F.set(0,1,'q'); h.F.set(6,1,'q')
    for n,sx in pair():
        m.bone('fang_'+n,(sx*2,.5,-4),(0,sx*24,0),'head'); c=m.cube('fang_'+n,(-.5,-.5,-3),(1,1,3)); c.fill('hi',0,1); c.F.set(0,0,'k')
        m.bone('antenna_'+n,(sx*2,-2,-3.5),(-26,sx*-30,0),'head'); c=m.cube('antenna_'+n,(-.5,-.5,-8),(1,1,8)); c.fill('hi',1,2); c.F.set(0,0,'q')
        m.bone('cerci_'+n,(sx*2,0,3),(-10,sx*20,0),'segment_14'); c=m.cube('cerci_'+n,(-.5,-.5,0),(1,1,6)); c.fill('hi',1,3)
    return m,(56,18)
def scarab():
    P=dict(a='#0E1E3C',b='#173560',c='#265890',d='#4488C0',e='#7CBCE0',f='#BCE4F4',g='#F2FEFF',h='#1A1C2C',i='#343850',j='#5A6484',w='#FFFFFF',k='#0A0C14')
    B='abcdefg'; m=Model('ice_scarab',64,64,P,[B,'hij']); m.g=dict(e='#0C2438',f='#1C4460',g='#507888')
    m.bone('body',(0,20,0)); u=m.cube('body',(-4,0,-4),(8,2,9)); u.fill('hij',1,1)
    # clear shell with water swinging inside: waterline, bubbles, bright frozen rim
    for n,sx in pair():
        m.bone('shell_'+n,(0,-3,-3),(0,0,0),'body')
        for (fr,s) in (((-5 if sx<0 else 0,-1,0),(5,4,8)),((-4 if sx<0 else 0,-2,1),(4,1,6))):
            c=m.cube('shell_'+n,fr,s)
            def fn(X,Y,Z,k,s=s,sx=sx):
                x=X if sx<0 else s[0]-1-X; q=noise(x/2,Y/2,Z/2)
                if s[1]==1: return 'f' if (x==0 or Z==0) else 'e' if q>.62 or Z==1 else 'd' if q>.36 else 'c'
                if k=='T': return 'f' if x==0 or Z in(0,7) else 'd'
                if k=='D': return 'a'
                wl=1+(Z%4==0)
                if Y==0: return 'g'
                if Y==wl: return 'f'
                if Y<wl: return 'd'
                return 'f' if q>.72 else 'c' if q>.4 else 'b'
            c.each(fn)
            if s[1]==4: (c.T.rect(4 if sx<0 else 0,0,1,8,'c'))
    m.bone('head',(0,-1,-4),(6,0,0),'body'); p=m.cube('body',(-4,-3,-5),(8,3,2)); p.fill(B,3,5); p.T.stamp(0,0,'gffeeffg\nfeddddef'); h=m.cube('head',(-3,-1.5,-4),(6,3,3)); h.fill(B,2,6); h.F.stamp(0,0,'feddef\nkgddgk\nbbkkbb'.replace('g','w')); 
    hr=m.cube('head',(-2,-2.5,-6),(4,1,3)); hr.fill(B,4,4); hr.T.stamp(0,0,'gefg\nf..f\ng..g'.replace('.','c'))
    L=None
    for i,(z,ry) in enumerate(((-3,30),(0,0),(4,-34)),1):
        for n,sx in pair():
            ln=f'leg_{n}_{i}'; m.bone(ln,(sx*4,1,z),(0,sx*ry,sx*-12),'body'); m.bone(ln+'_lower',(sx*3,0,0),(0,0,sx*66),ln)
            if not L: L=m.cube(ln,(-3,-1,-1),(4,2,2)); L.fill('hij',1,2); L2=m.cube(ln+'_lower',(-4,-.5,-.5),(4,1,1)); L2.fill('hij',2,3)
            else: m.cube(ln,(-3 if sx<0 else -1,-1,-1),(4,2,2),mirror=sx>0,share=L); m.cube(ln+'_lower',(-4 if sx<0 else 0,-.5,-.5),(4,1,1),mirror=sx>0,share=L2)
    return m,(26,19)
ALL=[grazer,lark,mole,tide,moth,crawler,scarab]
if __name__=='__main__':
    for f in ALL:
        if len(sys.argv)>1 and f.__name__ not in sys.argv[1:]: continue
        m,(sp,cy)=f(); m.build().sheet(sp,cy,ground=(120,120,126),views=((20,8),(205,28)),W=330)
