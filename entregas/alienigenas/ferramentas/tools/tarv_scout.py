from tarv import *
m=new('tarv_scout',128,64)
# low sprinter: runs on hands and feet, one tall sail of blades, an alarm horn on its back
m.bone('body',(0,13,3),(6,0,0))
B=skin(m.cube('body',(-3,-3,-5),(6,5,9)),2,3)
pl=shell(m.cube('body',(-3.5,-4,-3),(7,3,7)),5,(.5,1),lv=2)
for y,z in ((0,1),(0,4)): pl.T.rect(2,z,3,1,'n')
m.bone('chest',(0,-1,-5),(-10,0,0),'body')
C=skin(m.cube('chest',(-3.5,-3,-6),(7,6,7)),2,7); cp=shell(m.cube('chest',(-4,-4,-5),(8,3,6)),8,(.5,1),lv=3)
C.F.stamp(2,3,'nsn\n.r.')
m.bone('neck',(0,-2,-6),(-24,0,0),'chest'); skin(m.cube('neck',(-1.5,-1.5,-4),(3,3,5)),1,9)
m.bone('head',(0,-.5,-4),(22,0,0),'neck')
H=skin(m.cube('head',(-2,-3,-5),(4,5,6)),3,10,dens=.06); face(H)
J=skin(m.cube('head',(-1,-1,-7),(2,3,2)),2,11,dens=0); J.F.stamp(0,0,'fe\nyd\ncy')
cr=shell(m.cube('head',(-1,-4,-4),(2,1,5)),4,(.5,1),edge=False)
fans(m,'head',(1,-2.5,.6),((16,-20,12),(50,-14,10)),5,3)
m.bone('jaw',(0,2,-2),(6,0,0),'head'); j=skin(m.cube('jaw',(-1.5,0,-3),(3,1,4)),1,12,dens=0)
# horn: small bell strapped to the back
m.bone('horn',(0,-4,2),(-58,0,0),'body')
bar(m,'horn',(-.5,-.5,-6),(1,1,8)); h1=bar(m,'horn',(-1.5,-1.5,-8),(3,3,2)); h2=bar(m,'horn',(-2.5,-2.5,-10),(5,5,2))
h2.F.stamp(0,0,'ooooo\nollno\nolsno\nolnno\nooooo'); h2.R.rect(0,2,2,1,'j'); h2.L.rect(0,2,2,1,'j')
# tail for balance
p='body'; pv=(0,-1,4)
for i,(w,l) in enumerate(((3,6),(2,6),(1,6)),1):
    m.bone(f'tail_{i}',pv,((-14,8,14)[i-1],0,0),p); t=skin(m.cube(f'tail_{i}',(-w/2,-w/2,0),(w,w,l)),2,20+i)
    if i<3: [t.faces[k].stamp(0,0,'') for k in 'T']; t.T.rect(0,2,w,1,'n')
    else:
        [t.faces[k].rect(4 if k=='L' else 0,0,2,1,'n') for k in 'RL']; t.T.rect(0,0,1,2,'o')
    p,pv=f'tail_{i}',(0,0,l-.5)
legs(m,'body',2.8,1,2,(3,7,4),(2,7,2),(2,5,2),(3,2,5),((-38,78,-56),(-12,62,-62)),50,armor=False)
# arms = front legs
Q={}
for s,sx in (('right',-1),('left',1)):
    k=dict(mirror=sx>0); a=(40,-66) if sx<0 else (18,-52)
    m.bone('arm_'+s,(sx*3.5,1,-3.5),(a[0],0,sx*-6),'chest'); u=m.cube('arm_'+s,(-1,-1,-1.5),(2,7,3),share=Q.get('u'),**k)
    m.bone('forearm_'+s,(0,5.5,0),(a[1],0,0),'arm_'+s); f=m.cube('forearm_'+s,(-1.5,-.5,-1.5),(3,5,3),share=Q.get('f'),**k); g=m.cube('forearm_'+s,(-1,4,-1),(2,4,2),share=Q.get('g'),**k)
    m.bone('hand_'+s,(0,7.5,0),(-a[0]-a[1]+4,0,0),'forearm_'+s); h=m.cube('hand_'+s,(-1.5,-1,-3),(3,2,4),share=Q.get('h'),**k)
    if sx<0:
        Q=dict(u=u,f=f,g=g,h=h); skin(u,2,60); shell(f,61,(.5,0),lv=2,edge=False); skin(g,1,62); skin(h,2,63,dens=0); h.F.stamp(0,0,'dbd\nyby'); f.R.stamp(1,1,'r\ns')
if __name__=='__main__': m.build().sheet(36,10,ground=(122,74,92))
