from bicho import *
P=dict(a='#4C2630',b='#74403A',c='#9A5C48',d='#BA7C5C',e='#D29C78',f='#E5BD98',g='#F4DDBE',h='#FFF5DF',k='#1A1220',w='#FFFFFF',q='#3F2240',s='#C9A08C',t='#DDBBA2',x='#F3C27A')
R='abcdefgh'
m=Model('canyon_ray',128,64,P,[R])
m.bone('body',(0,20,0),(0,0,0))
b=m.cube('body',(-4,-1,-6),(8,3,12))
b.T.stamp(0,0,'''
ddeeeedd
cdeffedc
ccdffdcc
dccffccd
eddccdde
edddddde
ceddddec
cceddecc
dcceeccd
edccccde
eeddddee
ceeeeeec''')
b.D.stamp(0,0,'''
fggggggf
ghhgghhg
ghhhhhhg
gghhhhgg
fghhhhgf
gfffffhg
ghhhhhhg
gdhhhhdg
ghdhhdhg
gdhhhhdg
ghdhhdhg
gghhhhgg''')
for k,t in dict(F='efggggfe\ndeffffed\nfggggggf',B='dddeeddd\nccddddcc\neffffffe',L='eddeddeddedd\ndcddcddcdcdc\nfffgffffgfff',R='ddeddeddedde\ncdcdcddcddcd\nfffgffffgfff').items(): b.faces[k].stamp(0,0,t)
rd=m.cube('body',(-1,-2,-5),(2,1,11)) # spine ridge
rd.T.stamp(0,0,'ed\nfe\nfe\ndc\ngf\ngf\ndc\ngg\ngf\nfe\nhg')
for k in 'RL': rd.faces[k].stamp(0,0,'edfecfedfef')
rd.F.stamp(0,0,'gf'); rd.B.stamp(0,0,'de')
rm=m.cube('body',(-3,-.5,6),(6,2,4))
rm.T.stamp(0,0,'cdeedc\ncdeedc\nddffdd\ndeffed'); rm.D.stamp(0,0,'ghhhhg\nghhhhg\ngghhgg\nfgggff'); 
for k in 'RL': rm.faces[k].stamp(0,0,'ddcd\nffgf')
rm.B.stamp(0,0,'dedded\nffggff')
# --- head: broad soft snout, eyes out on the corners, two curled horns that funnel the wind
m.bone('head',(0,20,-6),(4,0,0))
h=m.cube('head',(-3,-1,-3),(6,2,3))
h.T.stamp(0,0,'ddeedd\ndeffed\neggfge'); h.D.stamp(0,0,'gqqqqg\ngqbbqg\nhhgghh'); h.F.stamp(0,0,'fghhgf\ngffffg'); h.L.stamp(0,0,'fed\ngff'); h.R.stamp(0,0,'def\nffg')
EY=LO=None
for n,sx in (('r',-1),('l',1)):
    k=dict(mirror=sx>0)
    m.bone('eye_'+n,(sx*3.5,-1,-1.5),(0,0,0),'head'); e=m.cube('eye_'+n,(-1,-1,-1),(2,2,2),share=EY,**k)
    m.bone('horn_'+n,(sx*2.5,0,-2.5),(4,-sx*10,0),'head'); l=m.cube('horn_'+n,(-1,-1,-3),(2,2,3),share=LO,**k)
    m.bone('horn_%s_tip'%n,(0,0,-3),(16,sx*22,0),'horn_'+n); l2=m.cube('horn_%s_tip'%n,(-.5,-.5,-2),(1,1,3),share=LO2 if LO else None,**k)
    if not EY:
        EY,LO,LO2=e,l,l2
        e.R.stamp(0,0,'kw\nkk'); e.F.stamp(0,0,'wk\nkk'); e.L.stamp(0,0,'dd\ncc'); e.B.stamp(0,0,'ed\ndc'); e.T.stamp(0,0,'de\nfe'); e.D.rect(0,0,2,2,'f')
        l.T.stamp(0,0,'ed\nfe\ngf'); l.D.rect(0,0,2,3,'g'); l.L.stamp(0,0,'fee\ngff'); l.R.stamp(0,0,'def\nffg'); l.F.stamp(0,0,'hg\ngf')
        l2.T.stamp(0,0,'f\ng\nh'); l2.D.stamp(0,0,'g\ng\nh'); l2.L.stamp(0,0,'hgf'); l2.R.stamp(0,0,'fgh'); l2.F.set(0,0,'h')
# --- wings: three joints a side. Drawn once (L side, x grows outwards), mirrored. pale rim all along the lead and trail edges
WI=[None]*6
top1='''
cdedcd
dcddcd
ddcddc
cdeddd
dcdedc
cddced
dcddce
ddcdde
cddcde
dcddef'''
top2='''
dccdc
cdqqd
dqxkq
cqkkq
dcqqd
ddcde
cddef'''

for n,sx in (('r',-1),('l',1)):
    k=dict(mirror=sx<0); X=lambda w:(0 if sx>0 else -w)
    a='wing_'+n
    m.bone(a+'_1',(sx*4,20,-1),(0,0,-sx*11)); m.bone(a+'_2',(sx*6,0,0),(0,sx*-5,-sx*7),a+'_1'); m.bone(a+'_3',(sx*5,0,1),(0,-sx*9,sx*24),a+'_2')
    q=[m.cube(a+'_1',(X(6),-1,-5),(6,2,10),share=WI[0],**k), m.cube(a+'_2',(X(5),-.5,-3.5),(5,1,7),share=WI[1],**k), m.cube(a+'_3',(X(4),-.5,-3),(4,1,4),share=WI[2],**k),
       m.cube(a+'_1',(X(6),0,5),(6,0,4),share=WI[3],**k), m.cube(a+'_2',(X(5),0,3.5),(5,0,4),share=WI[4],**k), m.cube(a+'_3',(X(5),0,-1),(5,0,5),share=WI[5],**k)]
    if WI[0]: continue
    WI=q
    # the L wing is built from the mirrored art: draw for the un-mirrored one (sx>0) by flipping rows
    def st(f,t,fl=True): f.stamp(0,0,'\n'.join(r[::-1] for r in t.strip().split('\n')) if fl else t)
    # here x=0 is the root on the un-mirrored cube; mirrored cube flips it, so x=0 is still the root
    q[0].T.stamp(0,0,'''
ddeeff
cddeef
ccddee
dccddd
edccdd
eedccc
deeddc
ddeeed
ffeeee
hhhhhh'''); 
    q[0].T.a=q[0].T.a
    q[0].D.stamp(0,0,'gghggg\nhhghhg\nhhhhgh\nghhhhh\nhhghhh\nhghhgh\nhhhhhh\nghhghh\nggfggf\nhhhhhh')
    q[1].T.stamp(0,0,'eeeff\ndqqqe\nqkxkq\nqkkkq\ndqqqe\ndeeff\nhhhhh'); q[1].D.stamp(0,0,'ggfgg\nhghhg\nhhhhg\nhhghg\nghhhf\ngfggf\nhhhhh')
    q[2].T.stamp(0,0,'eefg\nddeg\neeff\nhhhh'); q[2].D.stamp(0,0,'ghgg\nhhgg\nggff\nhhhh')
    for i,H_ in ((0,2),(1,1),(2,1)):
        q[i].F.rect(0,0,q[i].F.w,1,'h'); 
        for z_ in 'RLB': q[i].faces[z_].rect(0,0,q[i].faces[z_].w,1,'e')
        for x in range(0,q[i].F.w,3): q[i].F.set(x,0,'g')
    q[0].F.stamp(0,1,'fgffgf'); 
    for z_ in 'RLB': q[0].faces[z_].rect(0,1,q[0].faces[z_].w,1,'f')
    # trailing web (T face: top row = far back)
    q[3].T.stamp(0,0,'''
gf____
hggh_g
effghh
dedeef'''); q[4].T.stamp(0,0,'''
g____
hg_h_
fghgh
deefg'''); q[5].T.stamp(0,0,'''
f____
hg___
fgh__
_fggh
___fg''')
# --- ribbon tail
par='body'; pv=(0,.5,9.5)
TA=['''
eg
fe
ef
fd
ef
fe''','''
fe
ef
fe
gf
fg
ge
eg''','''
h___h
gh_hg
_ghg_
_fgf_
_gfe_
_eff_
_fge_''']
for i,(w,d,rx,ry) in enumerate(((2,6,-6,8),(2,7,12,-16),(5,7,14,18))):
    n='tail_%d'%(i+1); m.bone(n,pv,(rx,ry,0),par); c=m.cube(n,(-w/2,0,0),(w,0,d)); c.T.stamp(0,0,TA[i]); par,pv=n,(0,0,d)
m.build().sheet(span=44,cy=19,ground=(186,104,66),views=((0,12),(38,28),(90,8),(180,60)))
