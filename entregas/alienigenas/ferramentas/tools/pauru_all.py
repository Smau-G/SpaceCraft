from pauru import *
G=(70,66,74)
# --- sprout: a child, all hat
m=new('pauru_sprout'); m.bone('body',(0,20,0)); b=fibre(m.cube('body',(-3,-7,-2.5),(6,8,5)),3,1); eyes(b.F,2,2,2); b.F.stamp(2,5,'.a')
Q=W=None
for s,sx in (('right',-1),('left',1)):
    q=limb(m,'leg_'+s,'body',(sx*1.5,1,0),(0,0,0),2,3,3,Q,sx>0); Q=Q or q
    q=limb(m,'arm_'+s,'body',(sx*3.5,-4,0),(0,0,sx*-28),2,4,4,W,sx>0,3); W=W or q
m.bone('head',(0,-6,0),(0,0,0),'body'); cap(m,'head',0,[(14,2),(10,2),(6,2)],5); m.bone('head_bud',(4,-4,2),(0,0,14),'head'); buds(m,'head_bud',[(0,1,0,3,3)],6)
m.build().sheet(36,10,ground=G)
# --- healer: tall and veiled, a lantern gourd of spores on a hooked staff
m=new('pauru_healer',128,128); m.bone('body',(0,12,0)); b=fibre(m.cube('body',(-3.5,-10,-2.5),(7,14,5)),3,10)
sk=m.cube('body',(-5,1,-4),(10,7,8)); fibre(sk,2,11); [[sk.faces[k].stamp(x,5+(x//2)%2,'__\n__') for x in range(0,sk.faces[k].w,4)] for k in 'FBRL']; 
rg=m.cube('body',(-5,-7,-4),(10,2,8)); fibre(rg,4,12); [rg.faces[k].rect(x,1,1,1,'b') for k in 'FBRL' for x in range(0,10,3)]
Q=W=None
for s,sx in (('right',-1),('left',1)):
    q=limb(m,'leg_'+s,'body',(sx*2,4,0),(0,0,0),3,9,13,Q,sx>0); Q=Q or q
    q=limb(m,'arm_'+s,'body',(sx*4.5,-8,0),((-38,0,-6) if sx<0 else (-26,0,-10)),2,12,14,W,sx>0,3); W=W or q
m.bone('head',(0,-10,0),(0,0,0),'body'); h=fibre(m.cube('head',(-3,-6,-3),(6,7,6)),3,15); eyes(h.F,2,2,2)
cap(m,'head',-5,[(18,2),(14,2),(9,3),(4,2)],16)
for i in range(12):
    a=i/12*2*math.pi+.26
    if abs(math.degrees(a)%360-270)<38: continue
    strand(m,f'veil_{i+1}','head',(math.cos(a)*7.6,-5,math.sin(a)*7.6),6+(i*5)%4,17+i)
m.bone('weapon',(0,10.5,-.5),(40,0,6),'arm_right'); st=m.cube('weapon',(-.5,-20,-.5),(1,32,1)); st.each(lambda X,Y,Z,k:'v' if Y%7 else 'u'); hk=m.cube('weapon',(-.5,-21,-5.5),(1,1,6)); hk.fill(BRK,2,20)
for y,z,w in ((-11,.5,4),(-5,-1.5,3)): c=m.cube('weapon',(-w/2,y,z-w/2),(w,1,w)); c.fill(BRK,3,21); c.D.rect(0,0,w,w,'n')
m.bone('lantern',(0,-20,-5),(0,0,0),'weapon'); c=m.cube('lantern',(-2,1,-2),(4,5,4)); c.fill(GIL,3,22); [c.faces[k].stamp(0,0,'vnnv\nnoon\nnoon\nnnnn\nvmmv') for k in 'FBRL']; c.T.rect(0,0,4,4,'u'); m.cube('lantern',(-.5,0,-.5),(1,1,1)).fill(BRK,1)
m.build().sheet(40,2,ground=G)
# --- walker: four root legs, a whole garden on its back
m=new('pauru_walker',128,128); m.bone('body',(0,9,0)); b=fibre(m.cube('body',(-7,-5,-7),(14,8,14)),2,30); ms=m.cube('body',(-7.5,-6,-7.5),(15,3,15)); ms.fill(MOS,2,31,dens=.3); [[ms.faces[k].set(x,2,'_' if 0 else '.') for x in range(15) if (x*7)%5<2] for k in 'FBRL']
Q=P=None
for n,(sx,sz) in enumerate(((-1,-1),(1,-1),(-1,1),(1,1))):
    nm=('leg_front_' if sz<0 else 'leg_back_')+('right' if sx<0 else 'left'); m.bone(nm,(sx*5.5,0,sz*5.5),(sz*-22,0,sx*-26),'body'); c=m.cube(nm,(-2,-2,-2),(4,9,4),share=Q); 
    if not Q: fibre(c,2,32)
    Q=Q or c; m.bone(nm+'_lower',(0,6.5,0),(sz*24,0,sx*30),nm); c=m.cube(nm+'_lower',(-1.5,-1,-1.5),(3,10,3),share=P)
    if not P: fibre(c,1,33)
    P=P or c
m.bone('head',(0,-1,-7),(0,0,0),'body'); h=fibre(m.cube('head',(-4,-4,-5),(8,7,6)),3,34); eyes(h.F,2,2,2); h.F.stamp(3,5,'aa'); 
cap(m,'head',-3,[(12,2),(8,2),(4,1)],35)
m.bone('garden',(1,-6,2),(-4,0,4),'body'); fibre(m.cube('garden',(-2,-9,-2),(4,9,4)),3,36); cap(m,'garden',-8,[(18,3),(14,2),(8,2)],37)
m.bone('garden_small',(-5,-6,-3),(6,0,-12),'body'); buds(m,'garden_small',[(0,1,0,5,5),(3,1,4,3,3),(-1,1,7,4,4)],38,BRK)
for i,(x,z) in enumerate(((-6,-4),(7,-3),(5,8),(-5,8),(0,-6))): strand(m,f'veil_{i+1}','garden',(x,-8,z),4+i%3*2,50+i)
m.build().sheet(44,4,ground=G)
# --- root mother: planted for good, four storeys of caps, the face asleep in the trunk
m=new('pauru_rootmother',256,256); m.bone('body',(0,24,0)); t=fibre(m.cube('body',(-9,-34,-8),(18,34,16)),2,60)
F=t.F; F.rect(4,12,4,3,'a'); F.rect(10,12,4,3,'a'); [F.rect(x,13,2,1,'n') for x in (5,11)]; [F.set(x,14,'o') for x in (5,12)]; F.stamp(3,10,'bbbbb'); F.stamp(10,10,'bbbbb'); F.rect(8,14,2,6,'d'); F.rect(8,20,2,1,'a'); F.stamp(5,23,'abbbbbba\n.aaaaaa.')
ms=m.cube('body',(-10,-6,-9),(20,6,18)); ms.fill(MOS,1,61,dens=.3)
for i in range(8):
    a=i/8*2*math.pi+.2; m.bone(f'root_{i+1}',(math.cos(a)*8,-3,math.sin(a)*8),(0,-math.degrees(a),0),'body'); c=m.cube(f'root_{i+1}',(-2,-2,-2.5),(12+i%3*2,5,5)); fibre(c,1,62+i); c=m.cube(f'root_{i+1}',(9+i%3*2,0,-1.5),(8,3,3)); fibre(c,1,72+i)
for n,(nm,y,x,z,ti,s) in enumerate((('cap_1',-18,7,2,[(16,2),(12,2)],80),('cap_2',-24,-8,1,[(18,2),(13,2)],81))):
    m.bone(nm,(x,y,z),(0,0,(6 if x>0 else -6)),'body'); cap(m,nm,0,ti,s,BRK,2,False)
m.bone('head',(0,-33,0),(0,0,0),'body'); cap(m,'head',0,[(42,4),(34,4),(24,4),(12,3)],82); fibre(m.cube('head',(-7,-1,-7),(14,2,14)),3,83)
m.bone('crown',(6,-14,4),(0,0,10),'head'); fibre(m.cube('crown',(-2,-6,-2),(4,8,4)),3,84); cap(m,'crown',-5,[(14,2),(10,2),(5,2)],85)
for i in range(18):
    a=i/18*2*math.pi+.1; r_=14+(i*7)%5
    strand(m,f'veil_{i+1}','head',(math.cos(a)*r_,0,math.sin(a)*r_),8+(i*5)%11,90+i)
m.build().sheet(100,-22,ground=G)
