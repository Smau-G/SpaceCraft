from bicho import *
P=dict(a='#0F0D18',b='#1B1828',c='#29253B',d='#3A3552',e='#544E72',f='#7F79A0',g='#B9B5D6',h='#EFEDFA',
 o='#5C1D12',p='#B5461A',q='#F08A2E',r='#FFC766',s='#FFF1C4')
m=Model('tube_stalker',128,64,P,['abcdefgh','opqrs'])
m.g=dict(o='#2A0A04',p='#7A2A0C',q='#C8661A',r='#E0A040',s='#FFE0A0')
def glass(c,lv=2,seed=0):
    """volcanic glass: big quiet facets, hard bright edge on top, one slanted gleam"""
    r=random.Random(seed); R='abcdefgh'
    for k,f in c.faces.items():
        b=lv+(1 if k=='T' else -1 if k=='D' else 0); cut=r.randint(2,5); 
        for y in range(f.h):
            for x in range(f.w):
                v=b-((x+2*y)//max(3,f.w//2)%2)*(1 if f.w>3 else 0)
                if k in 'FBRL' and y>=f.h-1 and f.h>2: v-=1
                f.set(x,y,R[max(0,min(7,v))])
        if k in 'FBRL' and f.w>3:
            for x in range(f.w): 
                if (x+cut)%6!=0: f.set(x,0,R[lv+2])
    return c
m.bone('body',(0,16,0),(0,0,0))
# --- head and thorax, low wedge
m.bone('head',(0,16,-3),(5,0,0))
h=glass(m.cube('head',(-4,-3,-7),(8,5,7)),2,1)
h.F.stamp(0,0,'''
effddfge
qpcccbpq
rsqccqsr
crrbbrrc
abaabaab''')
h.T.stamp(0,0,'''
dcccpccd
ddccpcdd
edcppcde
edcqccde
fecpccef
efdppdfe
feepqeef''')
h.L.stamp(0,0,'''
fegfeef
rcdcccd
qbccdcc
pbbcbdc
abbabba'''); h.R.stamp(0,0,'''
feefgef
dcccdcr
ccdccbq
cdbcbbp
abbabba''')
# brow crystals, swept back
for n,sx in (('r',-1),('l',1)):
    m.bone('brow_'+n,(sx*2.5,-3,-5),(-28,sx*12,sx*14),'head')
    if sx<0:
        BR=m.cube('brow_'+n,(-1,-3,-.5),(2,4,1)); BR.F.stamp(0,0,'_h\nfg\nef\nde'); BR.B.stamp(0,0,'f_\nee\ndd\ncc'); BR.R.stamp(0,0,'_\ng\nf\ne'); BR.L.stamp(0,0,'g\nf\ne\nd'); BR.T.stamp(0,0,'_h')
    else: m.cube('brow_'+n,(-1,-3,-.5),(2,4,1),mirror=True,share=BR)
# glass fangs
for n,sx in (('r',-1),('l',1)):
    m.bone('jaw_'+n,(sx*2,2,-6),(-14,0,sx*-6),'head')
    if sx<0:
        J=m.cube('jaw_'+n,(-1,-1,-1),(2,5,2))
        for k in 'FL': J.faces[k].stamp(0,0,'ed\nfe\ngf\nhg\n_h')
        for k in 'BR': J.faces[k].stamp(0,0,'cd\nde\nef\nfg\nh_')
    else: m.cube('jaw_'+n,(-1,-1,-1),(2,5,2),mirror=True,share=J)
# waist and abdomen: cut like a gem, two steps
w=glass(m.cube('body',(-3,-2,-3),(6,4,4)),1,3); w.T.stamp(0,0,'cdqqdc\ncdpqdc\ncdppdc\ncdpqdc')
m.bone('abdomen',(0,15,1),(10,0,0))
A=glass(m.cube('abdomen',(-6,-4,0),(12,7,11)),2,5)
B=glass(m.cube('abdomen',(-4,-6,2),(8,2,7)),3,7)
A.T.stamp(0,0,'''
defeeedeefed
edcccccccdde
ecc......cce
ecc......cde
fcc......cce
ecd......ccf
ecc......cce
fcc......cde
edc......cce
deccqccpccde
cddeeqpeeddc''')
B.T.stamp(0,0,'''
gfeedeeg
fdccqccf
edcqpdce
ecpqccce
edcqcdcf
fdcpqcce
gfeqefeg''')
# molten seams run down from the back over both sides
B.R.stamp(0,0,'gffgfef\ndcpcccd'); B.L.stamp(0,0,'gffgfef\ndccpcqd'); B.F.stamp(0,0,'ffgffgff\ndccqccdc'); B.B.stamp(0,0,'fgffpffg\ndccqpcdc')
A.L.stamp(0,0,'''
gffeffqffeg
dcccdcpcccd
dccccqqcdcc
ccdcqpccccc
cbcccpcccbc
bccbccqcbcb
abbabbbbabb''')
A.R.stamp(0,0,'''
gefpeffeffg
dccqcccdccd
dcdcqqpccdc
cccccpcqccc
cbcccpccccc
bcccqcccbcb
abbbbabbabb''')
A.B.stamp(0,0,'''
fgfeeeqfefgf
dcccqqpccqdd
dqcqpccpqccd
ccpcpccccpbc
cbcqccccqcbc
bccpccbcpccb
abbabbbababb''')
A.F.rect(1,1,10,6,'b')
# shards standing on the abdomen: the silhouette
SH={}
def shard(n,x,y,z,rot,hh,tip):
    """two steps: hot root, glass body, one-pixel needle"""
    b='shard_%d'%n; m.bone(b,(x,y,z),rot,'abdomen'); c=m.cube(b,(-1,-hh,-1),(2,hh+1,2)); t=m.cube(b,(-1,-hh-tip,-1),(1,tip,1))
    body=['gf','fe','ed','ed','dc','dc']
    for k in 'FBRL':
        f=c.faces[k]; dk=-1 if k in 'RB' else 0
        for y in range(f.h):
            p=body[min(y,5)]
            f.set(0,y,p[0]); f.set(1,y,p[1])
        f.shr(0,0,2,f.h,dk); f.set(1 if k in 'FB' else 0,f.h-3,'p'); f.stamp(0,f.h-2,'qp\nrq')
        for y in range(tip): t.faces[k].set(0,y,'h' if y<tip-1 and k!='B' else 'g')
    c.T.stamp(0,0,'gg\nhg'); t.T.set(0,0,'h')
shard(1,-1.5,-5.5,4,(-20,0,-10),4,3)
shard(2,1.5,-5.5,6,(-36,0,14),5,3)
shard(3,-1.5,-5,8.5,(-56,0,-10),3,2)
shard(4,4.5,-3.5,4,(-18,0,40),2,3)
shard(5,-4.5,-3.5,6.5,(-32,0,-42),2,3)
# six thin legs: up to a high knee, then a glass needle
rows=[('front',-4,-1,34,-40),('mid',-.5,0,0,-46),('back',3,1,-34,-40)]
U=Lw=None
for nm,z,_,yaw,_2 in rows:
    for n,sx in (('r',-1),('l',1)):
        bn=f'leg_{nm}_{n}'
        m.bone(bn+'_upper',(sx*3,16,z),(0,sx*yaw,sx*-38))
        m.bone(bn+'_lower',(sx*8,0,0),(0,0,sx*102),bn+'_upper')
        k=dict(mirror=sx>0)
        # drawn once on the R side (x negative = outwards)
        u=m.cube(bn+'_upper',(-9 if sx<0 else 0,-1,-1),(9,2,2),share=U,**k)
        l=m.cube(bn+'_lower',(-12 if sx<0 else 0,-.5,-.5),(12,1,1),share=Lw,**k)
        if not U:
            U,Lw=u,l
            u.T.stamp(0,0,'gfeeefeed\nfeqpdeedd'); u.F.stamp(0,0,'fedeededc\ndcqpccccb'); u.B.stamp(0,0,'defeedeef\nbcccpqdcd'); u.D.stamp(0,0,'cbbcbbcbb\nbbbbbbbba')
            u.R.stamp(0,0,'hg\ngf'); u.L.stamp(0,0,'cc\nbb')
            for k_ in 'TF': l.faces[k_].stamp(0,0,'hgfgfeedeqpe')
            l.B.stamp(0,0,'epqedeefgfgh'); l.D.stamp(0,0,'gfeedcddcdcc'); l.R.set(0,0,'h'); l.L.set(0,0,'e')
m.build().sheet(span=34,cy=16,ground=(74,74,82),night=True)
