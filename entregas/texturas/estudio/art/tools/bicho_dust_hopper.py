from bicho import *
P=dict(a='#3C3A49',b='#555462',c='#70707C',d='#8D8D95',e='#AAA9AB',f='#C7C4BE',g='#E4DFD2',
 k='#15131C',j='#262433',i='#3E3F5C',w='#FFFFFF',v='#8E98C8',p='#6B5A63',q='#8D757A')
R='abcdefg'
m=Model('dust_hopper',64,64,P,[R])
m.bone('body',(0,14.5,-.5),(-10,0,0))
# ball = wide ring + crown + belly cap
A=m.cube('body',(-4,-3,-3),(8,6,6)); B=m.cube('body',(-3,-3,-4),(6,6,8)); C=m.cube('body',(-3,-4,-3),(6,8,6))
# locks fall in three ragged tiers: warm lit tier, middle, cool belly. h = length of each lock, runs on round the ball
T1=[2,3,3,2,2,3,2,2,3,3,2,3]; T2=[4,5,5,4,4,4,5,5,4,5,4,4]
def coat(X,Y,Z,k,x0,y0,z0):
    if k in 'TD': return None
    x,y,z=X+x0,Y+y0+4,Z+z0; q=(x if k in 'FB' else z)+ {'F':4,'B':15,'R':9,'L':9}[k]
    a,b_=T1[q%12],T2[(q+3)%12]
    # locks two pixels wide run DOWN the coat: lit strand, shaded strand, dark gap at each tip
    lit=q%3!=2; tip=y in(a+1,b_+1)
    if y<=a: return ('g' if lit else 'f') if y<=2 else ('f' if lit else 'e')
    if tip and not lit: return 'c' if y>a+1 else 'd'
    if y<=b_: return 'f' if lit and q%6<2 else 'e' if lit else 'd'
    return ('d' if lit else 'c') if y<7 else 'c' if lit else 'b'
for c in (A,B,C):
    c.each(lambda X,Y,Z,k:coat(X,Y,Z,k,*c.f)); c.D.rect(0,0,c.D.w,c.D.h,'b')
    for y in range(c.T.h):
        for x in range(c.T.w): c.T.set(x,y,'g' if (x*2+y*3)%7<3 else 'f')
C.T.stamp(0,0,'''
fggffg
ggfgge
gfeggf
ggggfe
fgegfg
ggggfg''')
B.F.stamp(0,0,'''
fggggf
gfeefg
fe..ef
ee..ee
ed..de
dfeefd''')
# crater rings in the coat: dark bowl, lit far lip. They hide it on the regolith
A.L.stamp(3,1,'.dd.\ndccd\nfccg\n.gg.'); A.R.stamp(0,0,'.dd\ndcc\nfcc\n.gg'); A.R.stamp(4,3,'dd\nfg')
C.T.stamp(2,1,'.dd.\ndccd\nfccg\n.gg.'); B.B.stamp(1,1,'.dd.\ndccd\nfccg\n.gg.')
# eye: big wet dome, 1/2 px proud of the fur
m.bone('eye',(0,0,-4),parent='body'); m.bone('eyelid',(0,-2,-.5),parent='eye')
e=m.cube('eye',(-2,-2,-.5),(4,4,1))
e.F.stamp(0,0,'''
_kk_
wwkk
wkkv
_iv_''')
for k in 'RLTD':
    f=e.faces[k]; f.rect(0,0,f.w,f.h,'j') if k in 'TD' else [f.set(0,y,'j') for y in(1,2)]
for k in 'TD':
    f=e.faces[k]; f.set(0,0,'.'); f.set(3,0,'.')
l=m.cube('eyelid',(-2.5,-.5,-.6),(5,1,1))
l.F.stamp(0,0,'gggfg'); l.T.rect(0,0,5,1,'g'); l.D.rect(0,0,5,1,'c'); l.R.rect(0,0,1,1,'f'); l.L.rect(0,0,1,1,'e')
# loose locks: a cut-out fringe hanging below and a few tufts breaking the outline
s=m.cube('body',(-4,-3,-3),(8,7,6),inflate=.4)
fr='.f..f.\n......\n......\n......\ne..e.e\ndd.ded\n.c..d.'
s.R.stamp(0,0,fr); s.L.stamp(0,0,'\n'.join(r[::-1] for r in fr.split('\n')))
s2=m.cube('body',(-3,-3,-4),(6,7,8),inflate=.4)
s2.B.stamp(0,0,'.f..g.\n......\n..e...\n.....e\ne..e..\ndd.dde\n.c..c.')
s2.F.stamp(0,0,'......\n......\n......\n......\n......\ne....e\nd.ee.d')
m.bone('tuft',(0,-4,-1.5),(-24,0,0),'body')
t=m.cube('tuft',(-1.5,-3,0),(3,4,0)); t.F.stamp(0,0,'_g_\ngf_\nfgf\nefe')
t=m.cube('tuft',(0,-3,-1),(0,4,3)); t.R.stamp(0,0,'g__\nfg_\nefg\ndef')
# ear locks
for n,x,z,mi in (('ear_r',-2.5,-16,False),('ear_l',2.5,16,True)):
    m.bone(n,(x,-3,0),(-14,0,z),'body')
    if not mi:
        t=er=m.cube(n,(-1,-4,-1),(2,5,1))
        t.F.stamp(0,0,'f_\nfg\nqf\npe\npd'); t.B.stamp(0,0,'_e\nfe\ned\ndd\ndc')
        t.R.stamp(0,0,'e\ne\nd\nd\nc'); t.L.stamp(0,0,'_\nf\ne\ne\nd'); t.T.stamp(0,0,'g_'); t.D.rect(0,0,2,1,'c')
    else: m.cube(n,(-1,-4,-1),(2,5,1),mirror=True,share=er)
# hind legs: thigh forward, shin back, long flat foot
for n,sx,mi in (('r',-1,False),('l',1,True)):
    m.bone('leg_%s_upper'%n,(sx*3.5,17,.8),(-34,0,0))
    m.bone('leg_%s_lower'%n,(0,4,-.5),(102,0,0),'leg_%s_upper'%n)
    m.bone('foot_%s'%n,(0,6,0),(-68,0,0),'leg_%s_lower'%n)
    k=dict(mirror=mi)
    th=m.cube('leg_%s_upper'%n,(-1,-2,-2),(2,4,4),share=None if not mi else TH,**k)
    fe=m.cube('leg_%s_upper'%n,(-.5,2,-1.5),(1,3,2),share=None if not mi else FE,**k)
    sh=m.cube('leg_%s_lower'%n,(-.5,-1,-1),(1,7,1),share=None if not mi else SH,**k)
    ft=m.cube('foot_%s'%n,(-1,0,-6),(2,1,7),share=None if not mi else FT,**k)
    if not mi:
        TH,SH,FT,FE=th,sh,ft,fe
        th.fill(R,4,5,dens=.2,vert=True,low=0)
        for f in (th.R,th.L): f.stamp(0,0,'''
effe
fgfe
effd
deed''')
        th.F.stamp(0,0,'gf\nff\nfe\ned'); th.B.stamp(0,0,'ee\nee\ned\ndc'); th.T.rect(0,0,2,4,'g')
        for k_ in 'FBRL': fe.faces[k_].stamp(0,0,'ed\ndd\ndc' if fe.faces[k_].w>1 else 'e\nd\nd')
        for k_ in 'FBRL': sh.faces[k_].stamp(0,0,'f\ne\ne\nd\nd\nc\nc')
        sh.T.set(0,0,'f'); sh.D.set(0,0,'c')
        ft.T.stamp(0,0,'cb\ncc\ndc\ndd\ned\nfe\ngf'); 
        for f in (ft.R,): f.stamp(0,0,'bccdeef')
        ft.L.stamp(0,0,'feedccb'); ft.F.stamp(0,0,'ff'); ft.B.stamp(0,0,'bb'); ft.D.rect(0,0,2,7,'b')
# tail with a dust-brush tip
m.bone('tail',(0,16,3),(34,0,0)); t=m.cube('tail',(-.5,-.5,-1),(1,1,6)); t.fill(R,3,1,top=1,bot=-1)
m.bone('tail_tip',(0,0,4.5),(22,0,0),'tail'); t=m.cube('tail_tip',(-1.5,-1.5,0),(3,3,4)); t.fill(R,4,9,dens=.2)
t.R.stamp(0,0,'_ffe\ngfee\n_edd'); t.L.stamp(0,0,'eff_\neefg\ndde_'); t.T.stamp(0,0,'_g_\nffg\nefe\neee'); t.D.stamp(0,0,'_d_\nded\ncdd\nccd'); t.B.stamp(0,0,'_g_\nfgf\n_f_')
m.build().sheet(span=26,cy=16)
