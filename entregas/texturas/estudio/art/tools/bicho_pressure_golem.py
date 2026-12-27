from bicho import *
P=dict(a='#2A1812',b='#3F241A',c='#573324',d='#704530',e='#8B5C3E',f='#A87850',g='#C69A6C',
 h='#33231F',i='#4A3430',j='#63473F',k='#7E5F52',l='#9A7A69',
 o='#5E1A0C',p='#B03C10',q='#EE7420',r='#FFB23C',s='#FFEFA8')
m=Model('pressure_golem',128,128,P,['abcdefg','hijkl','opqrs'])
m.g=dict(o='#3A0E05',p='#8E2C0A',q='#D8641A',r='#F2A234',s='#FFE9A0')
W='abcdefg'; G='hijkl'
def strata(c,seed=0,tilt=0.0,step=5,ks='FBRLTD'):
    """pressed rock: bent layers running round the block, hard bright lip on each layer, few cracks"""
    r=random.Random(seed); ph=r.random()*6; off=r.randrange(step); w,h,d=c.s
    th=[r.choice((0,1,2)) for _ in range(40)]
    def fn(X,Y,Z,k):
        u=X-w/2; v=Z-d/2
        y=Y+off+tilt*u+.9*math.sin(ph+(u-v)*.42)
        n=int(y//step); q=y-n*step; g=th[n%40]==2
        L=G if g else W; b=(2 if g else 3)+(1 if th[(n+7)%40]==1 else 0)
        if k=='T':
            t=b+1+(1 if math.sin(X*1.1+ph)+math.sin(Z*.9+X*.4+ph)>1.0 else -1 if math.sin(X*.8-Z*.7+ph)>.8 else 0)
            if X in(0,w-1) or Z in(0,d-1): t+=1
            return L[max(0,min(len(L)-1,t))]
        if k=='D': return W[1 if (X//3+Z//2)%3 else 0]
        if q<1: b+=1
        elif q>=step-1: b-=2
        elif (int(X*7+Z*5+n*11)%9)<2: b-=1
        return L[max(0,min(len(L)-1,b))]
    return c.each(fn,ks)
def chips(c,seed,n=3):
    r=random.Random(seed)
    for k in 'FBRL':
        f=c.faces[k]
        for _ in range(n*f.w*f.h//120+1):
            x,y=r.randrange(f.w),r.randrange(f.h-1)
            f.stamp(x,y,r.choice(('a\na','.a\na.','aa\n.a','a.\naa')))
    return c
def seam(f,pts):
    for x,y,c in pts: f.set(x,y,c)
# legs: stubs
m.bone('body',(0,24,0))
for s,sx in (('right',-1),('left',1)):
    m.bone('leg_'+s,(sx*6,18,1),(0,sx*-8,0),'body'); m.bones[-1]['pivot']=[sx*6,-7,1]
    if sx<0: LG=chips(strata(m.cube('leg_'+s,(-4,0,-4),(8,7,8)),3,step=4),5); LG.F.stamp(1,5,'gf.gf.\nba.ba.')
    else: m.cube('leg_'+s,(-4,0,-4),(8,7,8),mirror=True,share=LG)
# lower slab, leans one way
m.bone('torso',(0,-6,1),(0,6,-3),'body')
A=chips(strata(m.cube('torso',(-11,-8,-7),(22,8,14)),11,.10),12)
# middle slab, the widest, leans the other way
m.bone('torso_upper',(0,-8,0),(2,-10,7),'torso')
B=chips(strata(m.cube('torso_upper',(-12,-8,-8),(24,8,16)),21,-.08),22)
# hot joint between slabs
J=m.cube('torso_upper',(-10,-.8,-6.5),(20,1,13)); 
for k,f in J.faces.items():
    for x in range(f.w):
        for y in range(f.h): f.set(x,y,'qrqpprqqop'[(x*3+y)%10])
# head slab: no neck, sunk forward
m.bone('head',(0,-7,-2),(4,8,-5),'torso_upper')
C=chips(strata(m.cube('head',(-8,-6,-8),(16,7,13)),35,.06),33,2)
# brow ledge over the eye
D=strata(m.cube('head',(-9,-5,-10),(17,2,3)),41,step=4); D.F.stamp(0,0,'fggfgggfggfggfgfg\ncbccbbccbccbccbcb')
C.F.rect(0,3,16,4,'c'); C.F.stamp(0,3,'bbaaaaaaaaaaaabb\nbaaaaaaaaaaaaaab\ncbbaaabbbaaabbbc\ndccdbccddccbddcd')
m.bone('eye',(0,-1.6,-8),(0,0,0),'head')
E=m.cube('eye',(-6,-1,-.3),(12,1,1)); E.F.stamp(0,0,'pqrsssrsssrq'); E.T.rect(0,0,12,1,'q'); E.D.rect(0,0,12,1,'p'); E.R.set(0,0,'p'); E.L.set(0,0,'p')
E.F.stamp(0,0,'oqrssrqrssqp')
# glowing cracks that leak from the eye and the joints
C.F.stamp(2,4,'p....\n.q...\n.p...'); C.F.stamp(11,4,'.p\nq.\np.')
B.F.stamp(3,2,'''
.p................
.qp...............
..q...........p...
..rq.........q....
...rq.......qr....
....p......p.q....''')
B.L.stamp(4,1,'...p\n..q.\n..qp\n.r..\n.q..\nqr..\nq...'); B.R.stamp(5,2,'p...\nqp..\n.r..\n.rq.\n..q.\n..qr')
B.T.stamp(3,9,'p.....\nqp....\n.rq...\n..qp..'); B.B.stamp(6,1,'''
p.........
qp........
.q......p.
.rq....q..
..rqpprq..
...q..p...
...p......''')
A.F.stamp(6,0,'q.......r\nr.......q\nqp......p\n.p.......'); A.B.stamp(8,0,'r..q\nq..p\np...')
# loose stones riding on the shoulders, sulphur bloom
S1=strata(m.cube('torso_upper',(5,-12,0),(6,4,7)),51,step=3); S2=strata(m.cube('torso_upper',(-11,-10,1),(5,2,6)),52,step=3)
# arms: short upper, huge fist
for s,sx in (('right',-1),('left',1)):
    m.bone('arm_'+s,(sx*12,-4,-1),(-10,0,sx*-10),'torso_upper')
    if sx<0: U=chips(strata(m.cube('arm_'+s,(-5,-3,-3),(6,9,6)),61,step=4),61,1)
    else: m.cube('arm_'+s,(-1,-3,-3),(6,9,6),mirror=True,share=U)
    m.bone('fist_'+s,(sx*2,5,0),(-12,0,sx*8),'arm_'+s)
    if sx<0:
        F=chips(strata(m.cube('fist_'+s,(-5,0,-6),(9,8,10)),71,.05,step=4),72)
        F.F.stamp(0,4,'..a..a..a\n..a..a..a\n..a..a..a\naba.ba.ba'); F.F.stamp(0,3,'gf.gg.gf.')
        F.R.stamp(1,2,'p......\nqq.....\n.rq.p..\n..rqq..\n...p...'); F.L.stamp(2,2,'....p.\n...qq.\n.pqr..\n..q...')
        for x,y in ((2,3),(3,3),(5,3),(6,4)): F.T.set(x,y,'q')
    else: m.cube('fist_'+s,(-4,0,-6),(9,8,10),mirror=True,share=F)
# underside heat at joints
for f in (F.T,): f.rect(2,3,5,4,'p'); f.stamp(2,3,'qrqrq\nrsrqr\nqrsrq\npqrqp')
if __name__=='__main__': m.build().sheet(42,10,ground=(120,84,50),night=True)
