from tarv import *
m=new('tarv_shieldbearer',128,128)
m.bone('body',(0,5,0))
P_=shell(m.cube('body',(-5,-3,-3.5),(10,5,7)),3,(.5,0),lv=1); P_.F.stamp(3,1,'nssn\n.mm.')
m.bone('waist',(0,-2,0),(7,0,0),'body'); W=skin(m.cube('waist',(-3.5,-4,-2.5),(7,4,5)),1,5)
m.bone('chest',(0,-3,0),(12,0,0),'waist')
C=shell(m.cube('chest',(-7,-8,-4.5),(14,9,9)),7,(.5,0)); bk=shell(m.cube('chest',(-5,-10,1),(10,9,5)),8,(.5,0),lv=3)
bk.B.stamp(3,2,'.on.\nonno\nnmmn\n.nn.\n.mm.\n..n.'); C.F.stamp(4,3,'nooooon\nmqrsrqm\n.mnnnm.')
m.bone('neck',(0,-8,-2),(-17,0,0),'chest'); skin(m.cube('neck',(-2,-2,-1.5),(4,3,3)),1,3)
m.bone('head',(0,-1.5,-.5),(0,0,0),'neck'); H=skin(m.cube('head',(-3,-6,-3),(6,6,6)),3,8,dens=.06); face(H)
hm=shell(m.cube('head',(-3.5,-7,-3.5),(7,3,7)),9,(.5,1),lv=2); hm.F.stamp(2,1,'opo\n.n.')
fans(m,'head',(2,-4,2.6),((34,-14,8),(78,-10,8)),5,3)
Q={}
for s,sx in (('right',-1),('left',1)):
    k=dict(mirror=sx>0); a=(-34,-42) if sx<0 else (-30,-50)
    m.bone('arm_'+s,(sx*8,-5.5,0),(a[0],sx*-14 if 0 else 0,sx*-4),'chest')
    u=m.cube('arm_'+s,(-2,-1,-2),(4,9,4),share=Q.get('u'),**k)
    p=m.cube('arm_'+s,(-4 if sx<0 else -3,-4,-4),(7,5,8),share=Q.get('p'),**k); p2=m.cube('arm_'+s,(-3.5 if sx<0 else -1.5,0,-3),(5,4,6),share=Q.get('p2'),**k)
    m.bone('forearm_'+s,(0,7,0),(a[1],0,sx*24),'arm_'+s); f=m.cube('forearm_'+s,(-2.5,-.5,-2.5),(5,8,5),share=Q.get('f'),**k)
    m.bone('hand_'+s,(0,7.5,0),(0,0,0),'forearm_'+s); h=m.cube('hand_'+s,(-2,0,-2),(4,3,4),share=Q.get('h'),**k)
    if sx<0:
        Q=dict(u=u,p=p,p2=p2,f=f,h=h); skin(u,2,21); shell(p,22,(1,1),lv=3); shell(p2,23,(1,0),lv=1); shell(f,24,(.5,0)); skin(h,2,25,dens=0)
        f.R.stamp(1,3,'rs.\nqrs\n.qr'); h.F.stamp(0,0,'dbbd\ndbbd\nyayb')
# --- the shield: a scallop as tall as a door, ribs fanning from the hinge at its foot
m.bone('shield',(0,-2,-16.5),(-12,0,0),'chest')
hs=(13,19,22,24,22,19,13); zz=(3,1.5,.5,0,.5,1.5,3)
for i,(h_,z) in enumerate(zip(hs,zz)):
    x=-12.25+i*3.5; w=4; top=-12+(24-h_)*.75
    c=m.cube('shield',(x,top,z),(w,h_,2))
    for y in range(h_):
        for X in range(w):
            gx=(i*3.5+X)-12.25+.0; gy=(top+y)-13; R=int(math.hypot(gx,gy)); g=2+(1 if R%4==0 else -1 if R%4==1 else 0)
            if X==0: g-=1
            if X==1: g+=1
            if y<2: ch='op'[X==1] if y==0 else 'n'
            elif y>=h_-1: ch='l'
            else: ch=VG[max(0,min(4,g))]
            if R in(12,13) and X in(1,2): ch='s' if R==12 else 'r'
            c.F.set(X,y,ch); c.B.set(w-1-X,y,FL[max(0,min(3,1+(X in(1,2))+(y<5)-(y>h_-6)))])
    for q in 'RL': c.faces[q].rect(0,0,2,h_,'m'); c.faces[q].rect(0,0,2,2,'o')
    c.T.rect(0,0,w,2,'o'); c.D.rect(0,0,w,2,'l')
bo=bar(m,'shield',(-3,8,-1.5),(6,5,2)); bo.F.stamp(0,0,'oooooo\nonllno\nolrsln\nonqrnn\nnmmmmm')
bar(m,'shield',(-9,0,3),(18,1,1))
for nm,z,rx in (('cloth_front',-3.7,-4),('cloth_back',3.7,8)):
    m.bone(nm,(0,1,z),(rx,0,0),'body'); q=m.cube(nm,(-3.5,0,0),(7,9,0)); q.F.stamp(0,0,'bcdddcb\nbcdndcb\nbnncnnb\nbcdndcb\nbcdddcb\nbcdndcb\nmcnnncm\nnmcncmn\n.n.n.n.')
legs(m,'body',3.4,1,0,(5,8,6),(4,8,4),(3,6,3),(5,2,7),((-30,54,-34),(-24,52,-38)),50)
if __name__=='__main__': m.build().sheet(54,2,ground=(122,74,92))
