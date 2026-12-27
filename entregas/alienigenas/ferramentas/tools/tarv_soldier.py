from tarv import *
m=new('tarv_soldier',128,64)
# --- pelvis, waist, chest: a narrow stem carrying a bell of shell plates
m.bone('body',(0,3,0))
P_=shell(m.cube('body',(-4,-2,-3),(8,4,6)),3,(.5,0),lv=1)
P_.F.stamp(2,1,'nssn\n.mm.')
m.bone('waist',(0,-2,0),(5,0,0),'body')
W=skin(m.cube('waist',(-2.5,-5,-2),(5,5,4)),1,5)
for y in (0,2,4): W.F.rect(1,y,3,1,'d'); W.B.rect(2,y,1,1,'e')
m.bone('chest',(0,-5,0),(8,0,0),'waist')
C=shell(m.cube('chest',(-5,-7,-3.5),(10,7,7)),7,(.5,0))
B2=shell(m.cube('chest',(-3.5,-1,-3),(7,2,6)),9,(.5,0),lv=1,edge=False)
# breast: resonance window, amber behind three copper bars
C.F.stamp(2,1,'nooooon'[:6]+'\nnqrsqn\nmrstrm\nmqsrqm\n.mnnm.')
C.F.stamp(3,2,'.\n'); 
for x in (3,5+1): pass
C.B.stamp(3,1,'.on.\nonno\nnmmn\n.mm.\n.nn.')
# collar: a ring the head sits in
K=shell(m.cube('chest',(-3,-9,-2.5),(6,2,5)),11,(.5,1),lv=1,edge=False); K.T.rect(0,0,6,5,'a'); 
for x in range(6): K.F.set(x,0,'o' if x%2 else 'n'); K.B.set(x,0,'n')
for z in range(5): K.R.set(z,0,'n'); K.L.set(z,0,'n')
# --- head: a smooth blind wedge with one upright listening slit
m.bone('neck',(0,-8,0),(-13,0,0),'chest'); N=skin(m.cube('neck',(-1.5,-2,-1.5),(3,3,3)),1,3)
m.bone('head',(0,-2,-.5),(0,0,0),'neck')
H=skin(m.cube('head',(-2.5,-7,-3),(5,7,6)),3,8,dens=.08)
face(H)
H.L.stamp(0,0,'ffeedd\nfeeddc\needddc\neddccb\nddccbb\ndccbbb\ncbbbba'); H.R.stamp(0,0,'ddeeff\ncddeef\ncdddee\nbccdde\nbbccdd\nbbbccd\nabbbbc')
J=skin(m.cube('head',(-1.5,-3,-4.5),(3,4,2)),2,9,dens=0); J.F.stamp(0,0,'dfd\nyey\ncdc\nycy'); J.T.rect(0,0,3,2,'e')
cr=shell(m.cube('head',(-1.5,-8,-2),(3,2,5)),4,(.5,1)); cr.F.stamp(0,0,'opo\nnmn')
# --- two fans of three blades; hinge behind the ears. Closed they lie back over the skull, open they ring the face
sh=None
for s,sx in (('right',-1),('left',1)):
    for n,(z,x) in enumerate(((22,-14),(62,-8),(104,-4)),1):
        c=petal(m,f'fan_{s}_{n}','head',(sx*(1.5+.4*n),-4.5+1.0*(n-1),1.8+.35*n),(x,0,sx*z),5,(11,10,8)[n-1],n,share=None if sx<0 else sh[n-1])
        if sx<0: sh=(sh or [])+[c]
# --- arms: long, thin, ending in a gauntlet and three fingers
U=F_=PD=PD2=None
for s,sx in (('right',-1),('left',1)):
    k=dict(mirror=sx>0)
    m.bone('arm_'+s,(sx*6,-5,0),(12 if sx>0 else -8,0,sx*-9),'chest')
    u=m.cube('arm_'+s,(-1.5,-1,-1.5),(3,9,3),share=U,**k)
    p1=m.cube('arm_'+s,(-3.5 if sx<0 else -1.5,-3,-3),(5,4,6),share=PD,**k)
    p2=m.cube('arm_'+s,(-2.5 if sx<0 else -1.5,0,-2),(4,3,4),share=PD2,**k)
    m.bone('forearm_'+s,(0,8,0),(-48 if sx<0 else -26,0,0),'arm_'+s)
    f=m.cube('forearm_'+s,(-2,0,-2),(4,7,4),share=F_,**k)
    m.bone('hand_'+s,(0,7,0),(0,0,0),'forearm_'+s)
    if sx<0:
        U,F_,PD,PD2=u,f,p1,p2; skin(u,2,21); shell(f,22,(.5,0)); shell(p1,24,(1,1),lv=3); shell(p2,25,(1,0),lv=1,edge=False)
        for K_ in 'FBRL': f.faces[K_].rect(0,0,4,1,'n'); f.faces[K_].set(0,0,'o')
        f.R.stamp(1,2,'rs\nqr\n.q')
        hd=skin(m.cube('hand_right',(-1.5,0,-1.5),(3,2,3)),2,26,dens=0); FG=[]
        for i,z in enumerate((-1.5,.5)):
            g=skin(m.cube('hand_right',(-1.5,2,z),(1,3,1)),1,27+i,dens=0); [g.faces[q].set(0,2,'a') for q in 'FBRL']; FG.append(g)
        g=skin(m.cube('hand_right',(.5,2,-.5),(1,3,1)),1,29,dens=0); FG.append(g); HD=hd
    else:
        m.cube('hand_left',(-1.5,0,-1.5),(3,2,3),share=HD,mirror=True)
        for i,z in enumerate((-1.5,.5)): m.cube('hand_left',(.5,2,z),(1,3,1),share=FG[i],mirror=True)
        m.cube('hand_left',(-1.5,2,-.5),(1,3,1),share=FG[2],mirror=True)
# --- resonance lance: a tuning fork on a long shaft, amber note caught between the tines
m.bone('weapon',(0,2.5,0),(-34,0,0),'hand_right')
S=m.cube('weapon',(-.5,-.5,-12),(1,1,24)); 
for k in 'RL': S.faces[k].rect(0,0,24,1,'m'); [S.faces[k].set(x,0,'d') for x in range(8,16)]
S.T.rect(0,0,1,24,'n'); S.D.rect(0,0,1,24,'l'); [S.T.set(0,y,'e') for y in range(8,16)]
S.F.set(0,0,'n'); S.B.set(0,0,'n')
kb=shell(m.cube('weapon',(-1.5,-1.5,-14),(3,3,3)),31,(.5,.5),edge=False); kb.F.stamp(0,0,'non\noso\nnon')
for sx in (-1,1):
    t=m.cube('weapon',(1.5 if sx>0 else -2.5,-.5,-24),(1,1,12))
    for k in 'RLTD':
        f=t.faces[k]
        for y in range(f.h):
            for x in range(f.w): f.set(x,y,'o' if k=='T' else 'n' if k!='D' else 'm')
    t.F.set(0,0,'p'); t.B.set(0,0,'n')
yk=m.cube('weapon',(-1.5,-.5,-15),(3,1,1)); [yk.faces[k].rect(0,0,3,1,'n') for k in 'FBTD']
nt=m.cube('weapon',(-.5,-.5,-20),(1,1,3)); [nt.faces[k].rect(0,0,3,3,'s') for k in 'RLTD']; nt.F.set(0,0,'t'); nt.B.set(0,0,'t')
bt=m.cube('weapon',(-1,-1,11),(2,2,2)); shell(bt,33,edge=False)
# --- cloth: a split tabard that swings by its own bones
for nm,z,rx in (('cloth_front',-3.2,-4),('cloth_back',3.2,8)):
    m.bone(nm,(0,1,z),(rx,0,0),'body'); q=m.cube(nm,(-2.5,0,0),(5,10,0))
    q.F.stamp(0,0,'bcccb\nbcdcb\nbndnb\nbcncb\nbcdcb\nbcccb\nbndnb\nmcncm\nnmcmn\n.n.n.')
# --- legs: three joints, walking on the toes
T=S_=M=FT=TO=None
for s,sx in (('right',-1),('left',1)):
    k=dict(mirror=sx>0); a=(-34,62,-40) if sx<0 else (-20,50,-44)
    m.bone('leg_'+s,(sx*2.8,1,0),(a[0],0,sx*-3),'body')
    t=m.cube('leg_'+s,(-2,-1,-2.5),(4,8,5),share=T,**k)
    m.bone('shin_'+s,(0,6.5,0),(a[1],0,0),'leg_'+s); l=m.cube('shin_'+s,(-1.5,-1,-1.5),(3,9,3),share=S_,**k)
    kn=m.cube('shin_'+s,(-2,-1.5,-2.5),(4,4,2),share=TO,**k)
    m.bone('ankle_'+s,(0,7.5,0),(a[2],0,0),'shin_'+s); e=m.cube('ankle_'+s,(-1,-1,-1),(2,7,2),share=M,**k)
    m.bone('foot_'+s,(0,6,0),(-sum(a),0,sx*3),'ankle_'+s); g=m.cube('foot_'+s,(-2,-1,-4),(4,2,6),share=FT,**k)
    if sx<0:
        T,S_,TO,M,FT=t,l,kn,e,g; shell(t,41,(.5,0),lv=1); skin(l,2,42); shell(kn,43,(.5,1),lv=3,edge=False); skin(e,1,44)
        for K_ in 'FBRL': e.faces[K_].rect(0,3,2,1,'n'); 
        skin(g,2,45,dens=0); g.F.stamp(0,0,'dbdb\nyayb'); g.T.stamp(0,0,'dbde\nebee'); 
m.build().sheet(54,2,ground=(122,74,92),night=True)
