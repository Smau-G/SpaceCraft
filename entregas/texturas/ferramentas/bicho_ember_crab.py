from bicho import *
P=dict(a='#120D10',b='#1D1619',c='#2A2023',d='#3A2D2E',e='#50403D',f='#6E5A52',g='#93796A',
 o='#5E1A0C',p='#A8380F',q='#E46A1A',r='#FFA63A',s='#FFE08A')
m=Model('ember_crab',128,64,P,['abcdefg','opqrs'])
m.g=dict(o='#3A0E05',p='#8E2C0A',q='#D05A12',r='#F09A30',s='#FFE08A')
R='abcdefg'
def plate(c,lv=2,seed=0,hem=True):
    """cooled lava plate: worn bright rim, flat middle, short chips along one slant"""
    r=random.Random(seed)
    for k,f in c.faces.items():
        b=lv+(1 if k=='T' else -1 if k=='D' else 0)
        f.rect(0,0,f.w,f.h,R[max(0,b)])
        if k=='D': continue
        for _ in range(f.w*f.h//14):          # slanted chips, light above dark
            x,y=r.randrange(f.w),r.randrange(f.h); l=r.randint(2,3)
            for i in range(l): f.set(x+i,y-i//2,R[b+1]); f.set(x+i,y-i//2+1,R[max(0,b-1)])
        for x in range(f.w):
            if k in 'FBRL':
                if r.random()<.85: f.set(x,0,R[b+2])
                if hem and f.h>2: f.set(x,f.h-1,R[max(0,b-1)])
        if k=='T':
            for x in range(f.w):
                for y in (0,f.h-1):
                    if r.random()<.75: f.set(x,y,R[b+1])
            for y in range(f.h):
                for x in (0,f.w-1):
                    if r.random()<.75: f.set(x,y,R[b+1])
    return c
def coal(c,seed=0):
    """soft inside: glowing, dark skin breaking over it"""
    r=random.Random(seed)
    for k,f in c.faces.items():
        for y in range(f.h):
            for x in range(f.w): f.set(x,y,'qrqpqrrq'[(x*3+y*5+r.randrange(3))%8])
        for _ in range(f.w*f.h//7):
            x,y=r.randrange(f.w),r.randrange(f.h)
            for i in range(r.randint(1,3)): f.set(x+i,y,'o')
    return c
m.bone('body',(0,19.5,0))
core=coal(m.cube('body',(-7,-2,-5),(14,4,10)),3)
core.D.rect(0,0,14,10,'b'); core.D.stamp(2,1,'pbbpbbpbbp\nbpbbqqbbpb\nbbppqqppbb\nbbbbqqbbbb\nbbppqqppbb\nbbbbppbbbb\nbbbppppbbb\nbbbbppbbbb')
for k in 'FBRL':
    f=core.faces[k]; f.rect(0,3,f.w,1,'c'); f.rect(0,0,f.w,1,'p')
core.F.stamp(3,1,'.bccccb.\nbasaasab\ncbaaaabc')   # mouth grill
m.bone('shell',(0,15,5),(0,0,0),'body'); m.bones[-1]['pivot']=[0,-2,5]
S1=plate(m.cube('shell',(-9,-3,-12),(18,3,13)),2,5)
S2=plate(m.cube('shell',(-6,-5,-10),(12,2,9)),2,9)
S3=plate(m.cube('shell',(-3,-6,-8),(6,1,5)),3,4,False)
# glowing seams: one spine and ribs, broken
S1.T.stamp(0,0,'''
dccdccccpqccccdccd
ccddccddpqddccddcc
cdcccddcqpcddcccdc
cq..............qd
qp..............pq
dc..............cd
dq..............qc
qp..............pq
cc..............cc
cdq............qcd
cqp............pqc
dccqpcceddeccpqccd
ccdccdeeffeedccdcc''')
S2.T.stamp(0,0,'''
eedcdqpdcdee
ddccdpqdccdd
qp..........
..........pq
dc........cd
qp........pq
dc........cd
eddcq..qcdde
feedcpqcdeef''')
S3.T.stamp(0,0,'fedpef\nedqrde\neqrpqd\nedpqde\nfeqpef')
for f in (S1.R,S1.L): f.stamp(1,0,'fgq.fgfq.fgq\n..p....p...p\n..o....o....')
S1.F.stamp(0,0,'fgfeqgfeefggfeefgqefgf\nddcdpcddcddccddcdpdcdd'[:18]+'\n'+'dcdcpddcdccdcddpcd\nbccbobccbbbbccobcb')
S2.F.stamp(0,0,'fgfeqefeqfgf\nccdcpccdpcdc'); S2.R.stamp(0,0,'fgqfegfqf\ndcpcdccpc'); S2.L.stamp(0,0,'fqfgefqgf\ncpccdcpcd'); S1.B.stamp(0,0,'fgfeqfefqpfefqefgf\nddcdpcddpqddcpdcdd\nbccbobccopccbobccb')
# little horns on the rim
for n,sx in (('r',-1),('l',1)):
    if sx<0:
        H=m.cube('shell',(-11,-2,-9),(2,2,3)); plate(H,3,2); H.R.stamp(0,0,'gfg\nded')
        H2=m.cube('shell',(-11,-2,-4),(2,2,3)); plate(H2,3,3); H2.R.stamp(0,0,'gfg\nded')
    else:
        m.cube('shell',(9,-2,-9),(2,2,3),mirror=True,share=H); m.cube('shell',(9,-2,-4),(2,2,3),mirror=True,share=H2)
    s='right' if sx<0 else 'left'
    m.bone('eye_'+s,(sx*3,-2,-5),(12,0,sx*8),'body')
    if sx<0:
        E1=m.cube('eye_'+s,(-1,-2,-3),(2,3,2)); E1.fill(R,2,1); 
        E2=m.cube('eye_'+s,(-1,-4,-3),(2,2,2)); 
        for k in 'FBRLTD': E2.faces[k].stamp(0,0,{'F':'rs\nqr','R':'cr\nbq','L':'rc\nqb','T':'ee\ndd','B':'cc\nbb','D':'bb\nbb'}[k])
    else: m.cube('eye_'+s,(-1,-2,-3),(2,3,2),mirror=True,share=E1); m.cube('eye_'+s,(-1,-4,-3),(2,2,2),mirror=True,share=E2)
    # legs: 3 pairs, thick knee up, spike down
    for i,(z,yr) in enumerate(((-3,24),(0,0),(4,-26)),1):
        m.bone(f'leg_{s}_{i}',(sx*6,0,z),(0,sx*-yr*-1 if False else (-sx*yr if sx>0 else yr)*-1,sx*-22),'body')
        m.bone(f'leg_{s}_{i}_lower',(sx*7,0,0),(0,0,sx*62),f'leg_{s}_{i}')
        if sx<0 and i==1:
            U=plate(m.cube(f'leg_{s}_{i}',(-8,-2,-1.5),(8,3,3)),2,11)
            for k,x in (('F',6),('B',0),('T',6),('D',6)): U.faces[k].rect(x,0,2,3,'q'); U.faces[k].rect(x+(1 if k!='B' else 0),0,1,3,'p')
            U.T.stamp(0,0,'fedded\ngeedde\nfeddcd')
            Lw=plate(m.cube(f'leg_{s}_{i}_lower',(-9,-1,-1),(9,2,2)),3,12)
            for k,x in (('F',7),('B',0),('T',7),('D',7)): Lw.faces[k].rect(x,0,2,2,'q')
            for k,x in (('F',0),('B',7),('T',0),('D',0)): Lw.faces[k].rect(x,0,2,2,'g'); Lw.faces[k].rect(x+(2 if k!='B' else -2),0,2,2,'f')
            Lw.R.rect(0,0,2,2,'g')
        else:
            m.cube(f'leg_{s}_{i}',((-8 if sx<0 else 0),-2,-1.5),(8,3,3),mirror=sx>0,share=U)
            m.cube(f'leg_{s}_{i}_lower',((-9 if sx<0 else 0),-1,-1),(9,2,2),mirror=sx>0,share=Lw)
# claws: the right one is a hammer, the left a small picker
def arm(s,sx,big):
    m.bone('arm_'+s,(sx*6,0,-4),(0,sx*28,0),'body')
    a=plate(m.cube('arm_'+s,(-2,-2,-6),(4,3,7)),2,20+big); a.F.rect(0,0,4,3,'q')
    for k,x in (('R',5),('L',0),): a.faces[k].rect(x,0,2,3,'q'); 
    m.bone('claw_'+s,(0,0,-6),(0,-sx*(46 if big else 38),0),'arm_'+s)
    w,h,d=(7,6,9) if big else (4,4,7)
    c=plate(m.cube('claw_'+s,(-w/2,-h+2,-d),(w,h,d)),2,30+big)
    c.B.rect(1,1,w-2,h-2,'q'); c.B.rect(2,2,w-4,max(1,h-4),'r')
    fr=c.F; fr.rect(0,h//2,w,1,'q'); fr.rect(1,h//2,w-2,1,'r')
    for k in 'RL':
        f=c.faces[k]; x0=0 if k=='L' else d-4; f.rect(x0,h//2,4,1,'q'); f.rect(x0+(3 if k=='L' else 0),h//2,1,1,'p')
        f.stamp(2,1,'..e..\n.eg..\n..f..' if big else '.g\ne.')
    # fixed lower finger and moving upper finger
    lf=plate(m.cube('claw_'+s,(-w/2+1,0,-d-(4 if big else 3)),(w-2,2,4 if big else 3)),3,40+big)
    lf.F.rect(0,0,lf.F.w,2,'g')
    m.bone('pincer_'+s,(0,-h+3,-d+1),(-20,0,0),'claw_'+s)
    u=plate(m.cube('pincer_'+s,(-w/2+.5,-1,-(6 if big else 4)),(w-1,3 if big else 2,6 if big else 4)),3,50+big); u.F.stamp(0,0,'gggggg\nfgfgfg\neeeeee'); 
    if big: u.D.rect(0,0,6,6,'c'); u.D.stamp(1,0,'q..q\n....\nq..q')
    
arm('right',-1,1); arm('left',1,0)
if __name__=='__main__': m.build().sheet(30,17,ground=(120,84,50),night=True)
