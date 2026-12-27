from tarv import *
m=new('tarv_breaker',256,128)
m.bone('body',(0,2,2))
P_=shell(m.cube('body',(-7,-3,-5),(14,6,10)),3,(.5,0),lv=1); P_.F.stamp(5,2,'nssn\n.mm.')
m.bone('waist',(0,-2,0),(12,0,0),'body'); W=skin(m.cube('waist',(-5,-6,-4),(10,6,8)),1,5); [W.F.rect(2,y,6,1,'d') for y in (1,3)]
m.bone('chest',(0,-5,0),(16,0,0),'waist')
C=shell(m.cube('chest',(-11,-13,-7),(22,14,13)),7,(.5,0),step=4); C2=shell(m.cube('chest',(-9,-16,-4),(18,4,10)),8,(.5,1),lv=3,step=4)
C.F.stamp(7,3,'.oooooo.\nonmmmmno\nnmqrrqmn\nnmrstrmn\nnmrtsrmn\nnmqrrqmn\nonmmmmno\n.nnnnnn.')
C.B.stamp(8,4,'..on..\n.onno.\nonmmno\n.nmmn.\n..nn..\n..mm..\n..nn..')
# two horns grow from the back and roar when the bell strikes
sh=None
for s,sx in (('right',-1),('left',1)):
    m.bone('pipe_'+s,(sx*6,-14,5),(-20,0,sx*22),'chest'); q=[]
    for n,(w,y,l) in enumerate(((3,0,7),(5,6,3),(7,8,2))):
        c=m.cube('pipe_'+s,(-w/2,-y-l,-w/2),(w,l,w),share=sh and sh[n],mirror=sx>0); q.append(c)
        if sx<0: shell(c,30+n,(.5,1),lv=2,edge=False); [c.faces[k].rect(0,0,w,1,'o') for k in 'FBRL']; c.T.rect(0,0,w,w,'o')
    if sx<0: sh=q; q[2].T.rect(1,1,5,5,'l'); q[2].T.rect(2,2,3,3,'q'); q[2].T.set(3,3,'s')
m.bone('neck',(0,-12,-7),(-22,0,0),'chest'); skin(m.cube('neck',(-3,-2,-3),(6,5,5)),1,3)
m.bone('head',(0,-1,-3),(-6,0,0),'neck'); H=skin(m.cube('head',(-3,-5,-4),(6,7,6)),3,8,dens=.06); face(H)
hm=shell(m.cube('head',(-3.5,-6,-3),(7,3,6)),9,(.5,1)); hm.F.stamp(2,0,'opo\nono')
fans(m,'head',(2.2,-3,2),((48,-12,8),(92,-8,7)),5,3)
# left arm: three thick fingers
m.bone('arm_left',(12,-9,0),(-6,0,-12),'chest'); U=skin(m.cube('arm_left',(-2,-2,-3),(6,14,6)),2,21); p=shell(m.cube('arm_left',(-3,-6,-6),(10,7,12)),22,(0,1),lv=3); p2=shell(m.cube('arm_left',(-2,0,-5),(8,5,10)),23,(0,0),lv=1)
m.bone('forearm_left',(1,11,0),(-28,0,8),'arm_left'); f=shell(m.cube('forearm_left',(-4,-1,-4),(8,12,8)),24,(.5,0)); f.L.stamp(2,4,'.rs.\nqrsr\nqqrs\n.qr.')
m.bone('hand_left',(0,11,0),(0,0,0),'forearm_left'); h=skin(m.cube('hand_left',(-3,0,-3),(6,4,7)),2,25)
fg=None
for i,(x,z) in enumerate(((1,-3),(1,1),(-3,-1))):
    c=m.cube('hand_left',(x,4,z),(2,5,3),share=fg)
    if not fg: fg=skin(c,1,26,dens=0); [c.faces[k].rect(0,3,3,2,'y') for k in 'FBRL']; [c.faces[k].set(0,3,'b') for k in 'FBRL']
# right arm: the breaking bell
m.bone('arm_right',(-12,-9,0),(-14,0,12),'chest'); m.cube('arm_right',(-4,-2,-3),(6,14,6),share=U,mirror=True); m.cube('arm_right',(-7,-6,-6),(10,7,12),share=p,mirror=True); m.cube('arm_right',(-6,0,-5),(8,5,10),share=p2,mirror=True)
m.bone('forearm_right',(-1,11,0),(-34,0,-6),'arm_right'); shell(m.cube('forearm_right',(-3,-1,-3),(6,7,6)),27,(.5,0),lv=1)
m.bone('bell',(0,5,0),(0,0,0),'forearm_right')
for n,(w,y,l) in enumerate(((8,0,3),(10,3,4),(12,7,5),(15,12,3))):
    c=m.cube('bell',(-w/2,y,-w/2),(w,l,w)); shell(c,40+n,(.5,0),lv=2+(n==1),step=4,edge=False)
    for k in 'FBRL':
        fc=c.faces[k]; fc.rect(0,0,w,1,'o' if n in(0,3) else 'n'); 
        if n==2: 
            for x in range(1,w-1,3): fc.stamp(x,1,'rs\nqr\n.q')
        if n==3: fc.rect(0,1,w,1,'n'); fc.rect(0,2,w,1,'m'); [fc.set(x,1,'o') for x in range(1,w,4)]
    c.T.rect(0,0,w,w,'n'); [c.T.set(x,y_,'o') for x in range(w) for y_ in (w-1,)]
    if n==3: c.D.rect(0,0,w,w,'n'); c.D.rect(1,1,w-2,w-2,'l'); c.D.rect(3,3,w-6,w-6,'y')
m.bone('clapper',(0,8,0),(0,0,0),'bell'); bar(m,'clapper',(-1,0,-1),(2,6,2)); k_=m.cube('clapper',(-2.5,5,-2.5),(5,4,5)); k_.each(lambda X,Y,Z,K:'t' if (X in(1,2) and Y<2) else 's' if (X+Y+Z)%5 else 'r')
for nm,z,rx in (('cloth_front',-5.2,-6),('cloth_back',5.2,8)):
    m.bone(nm,(0,2,z),(rx,0,0),'body'); q=m.cube(nm,(-4.5,0,0),(9,12,0)); q.F.stamp(0,0,'bcddddd'+'cb'+'\nbcdnnndcb\nbcndddncb\nbndcccdnb\nbcndddncb\nbcdnnndcb\nbcddddd'+'cb'+'\nbccdndccb\nmccdndccm\nnmccncc'+'mn'+'\n.nmcncmn.\n..n.n.n..')
legs(m,'body',5,1,0,(8,11,9),(6,10,6),(5,8,5),(8,3,10),((-28,50,-32),(-20,46,-34)),50)
if __name__=='__main__': m.build().sheet(84,-4,ground=(122,74,92))
