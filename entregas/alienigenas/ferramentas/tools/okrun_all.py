from okrun import *
G=(74,58,52)
# --- spark: a child, one coal with a broken shell chasing it
m=new('okrun_spark',64,64); m.bone('body',(0,16,0)); core(m.cube('body',(-2.5,-2.5,-2.5),(5,5,5)),1)
m.bone('head',(0,0,0),(0,0,0),'body'); f=fl(m,'slab_1','head',(0,-1,-3.6),(8,0,4),(-3.5,-3.5,-1),(7,6,2),2,inner='B',cracks=0); face(f.F,1,2,5)
for i,(at,rot,fr,sz) in enumerate((((3.8,.5,0),(0,0,10),(-1,-3,-2.5),(2,6,5)),((-3.8,1,0),(0,0,-14),(-1,-2.5,-2),(2,5,4)),((0,.5,3.8),(-8,0,0),(-3,-3,-1),(6,6,2)),((.5,-4.4,.5),(0,20,6),(-2,-1,-2),(4,2,4)),((0,4.6,0),(0,45,0),(-1.5,-1,-1.5),(3,2,3)))): fl(m,f'slab_{i+2}','body',at,rot,fr,sz,3+i,inner='RLFTD'[i] if 0 else {0:'R',1:'L',2:'F',3:'D',4:'T'}[i],cracks=1)
m.build().sheet(30,12,ground=G)
def person(id,W,seed,sc=1,cor=6,bronze=False):
    """torso of three slabs round the core, a head slab, arms as chains of stones, two pillar legs"""
    m=new(id,128,128); return m
def leg(m,s,sx,x,y,z,a,b,seed):
    m.bone('leg_'+s,(sx*x,y,z),(0,0,0),'root'); w,h,d=a; slab(m.cube('leg_'+s,(-w/2,0,-d/2),a),seed,cracks=1); w2,h2,d2=b; m.bone('leg_'+s+'_lower',(0,h+1,0),(0,0,0),'leg_'+s); slab(m.cube('leg_'+s+'_lower',(-w2/2,0,-d2/2-.5),b),seed+1,1,0); c=m.cube('leg_'+s,(-1,h-1,-1),(2,3,2)); core(c,seed+2)
def arm(m,s,sx,x,y,z,rot,sh,up,lo,seed):
    n='arm_'+s; m.bone(n,(sx*x,y,z),rot,'body'); w,h,d=sh; slab(m.cube(n,(-w/2+sx*1,-h/2-1,-d/2),sh),seed,3,0); w,h,d=up; slab(m.cube(n,(-w/2+sx,sh[1]/2,-d/2),up),seed+1,2,1); L=sh[1]/2+h
    core(m.cube(n,(-1+sx,L-.5,-1),(2,2,2)),seed+2); m.bone(n+'_lower',(sx,L+1,0),(-18,0,0),n); w,h,d=lo; slab(m.cube(n+'_lower',(-w/2,0,-d/2),lo),seed+3,2,1); return L+1+h
# --- smith: belly open like a forge mouth, hammer, tongs of basalt
m=new('okrun_smith'); m.bone('root',(0,11,0)); [leg(m,s,sx,3.6,0,0,(5,5,5),(6,6,6),10+sx*2) for s,sx in (('right',-1),('left',1))]
m.bone('body',(0,-2,0),(0,0,0),'root'); core(m.cube('body',(-4,-10,-3),(8,10,6)),20)
c=slab(m.cube('body',(-6,-1.5,-4.5),(12,3,9)),21,3,0); [c.faces[k].rect(0,1,12,1,'m') for k in 'FBRL']; [c.F.set(x,1,'o') for x in range(1,12,3)]
b=fl(m,'slab_1','body',(0,-6,4.4),(-6,0,0),(-6,-6,-1),(12,11,3),22,inner='F',cracks=2)
for s,sx,i in (('r',-1,2),('l',1,3)): fl(m,f'slab_{i}','body',(sx*5.2,-6,-1.5),(0,sx*12,sx*5),(-1.5,-5,-3),(3,9,6),23+i,inner='L' if sx<0 else 'R',cracks=0)
b=fl(m,'slab_4','body',(0,-9.5,-3.6),(12,0,0),(-5,-2,-1),(10,4,2),28,cracks=0); b.F.stamp(1,1,'nn.oo.nn\n.nmoomn.')
m.bone('head',(0,-13.5,-1),(0,0,0),'body'); f=slab(m.cube('head',(-4,-6,-4),(8,6,7)),30,3,0); face(f.F,1,2,6); br=slab(m.cube('head',(-4.5,-7.5,-5),(9,2,4)),31,2,0); 
arm(m,'right',-1,8,-10,0,(-20,0,8),(5,5,6),(4,5,4),(5,7,5),40); arm(m,'left',1,8,-10,0,(-34,0,-8),(5,5,6),(4,5,4),(5,7,5),50)
m.bone('weapon',(0,6,-1),(54,0,0),'arm_right_lower'); s=m.cube('weapon',(-1,-14,-1),(2,20,2)); s.fill(BRZ,1,60,vert=True); hm=slab(m.cube('weapon',(-3.5,-20,-6),(7,7,12)),61,2,1); [hm.faces[k].rect(5,0,2,7,'n') for k in 'RL']; hm.F.rect(1,1,5,5,'i'); hm.F.rect(2,2,3,3,'k')
m.build().sheet(46,2,ground=G)
# --- guardian: two door-slabs for shields, a crest like a gate
m=new('okrun_guardian',128,128); m.bone('root',(0,8,0)); [leg(m,s,sx,4.4,0,0,(6,7,6),(7,7,8),70+sx*3) for s,sx in (('right',-1),('left',1))]
m.bone('body',(0,-2,0),(0,0,0),'root'); core(m.cube('body',(-4,-14,-3),(8,14,6)),80)
slab(m.cube('body',(-6,-2,-4.5),(12,3,9)),81,2,0)
for i,(at,rot,fr,sz,inn) in enumerate((((-3.8,-9,-4.4),(6,-8,0),(-4,-6,-1.5),(7,12,3),'B'),((3.8,-9,-4.4),(6,8,0),(-3,-6,-1.5),(7,12,3),'B'),((0,-8,4.4),(-4,0,0),(-7,-7,-1),(14,13,3),'F'))): 
    c=fl(m,f'slab_{i+1}','body',at,rot,fr,sz,82+i,inner=inn,cracks=1 if i==2 else 0)
    if i<2: c.F.stamp(1,3,'..n..\n.nmn.\nnmimn\n.nmn.\n..n..')
m.bone('head',(0,-17,-1),(0,0,0),'body'); f=slab(m.cube('head',(-4,-7,-4),(8,7,8)),90,3,0); face(f.F,1,3,6)
for x,h in ((-6,9),(-3,13),(0,15),(3,13),(6,9)): c=slab(m.cube('head',(x-1.5,-4-h,1.5),(3,h,3)),91+x,2,0); c.F.set(1,1,'n'); c.F.set(1,2,'i')
for s,sx in (('right',-1),('left',1)):
    arm(m,s,sx,9.5,-13,0,(-24,0,sx*-10),(6,6,7),(4,6,4),(6,8,6),100+sx*9); m.bone('shield_'+s,(sx*2.5,4,-4),(42,sx*-12,0),'arm_'+s+'_lower'); c=slab(m.cube('shield_'+s,(-6,-11,-1.5),(12,22,3)),120+sx,2,2,inner='B')
    c.F.stamp(2,4,'nnnnnnnn\nn......n\nn..ii..n\nn.ijji.n\nn.ijji.n\nn..ii..n\nn......n\nnnnnnnnn'); c.F.rect(1,18,10,1,'m')
m.build().sheet(58,-4,ground=G)
# --- colossus: a walking hillside, the core as wide as a door
m=new('okrun_colossus',256,256); m.bone('root',(0,-8,0)); [leg(m,s,sx,10,0,0,(13,14,13),(16,16,17),130+sx*4) for s,sx in (('right',-1),('left',1))]
m.bone('body',(0,-4,0),(0,0,0),'root'); core(m.cube('body',(-9,-28,-7),(18,28,14)),140); slab(m.cube('body',(-14,-4,-10),(28,6,20)),141,2,2)
for i,(at,rot,fr,sz,inn) in enumerate((((-9.5,-20,-9.5),(7,-14,3),(-9,-12,-3),(16,22,6),'B'),((9.5,-20,-9.5),(7,14,-3),(-7,-12,-3),(16,22,6),'B'),((0,-17,10),(-6,0,0),(-16,-14,-2),(32,27,7),'F'),((-15,-15,0),(0,0,-6),(-2.5,-10,-7),(5,20,14),'L'),((15,-15,0),(0,0,6),(-2.5,-10,-7),(5,20,14),'R'))): fl(m,f'slab_{i+1}','body',at,rot,fr,sz,142+i,inner=inn,cracks=2)
for i,(x,z,h,w,r_) in enumerate(((-9,13,16,6,-14),(0,15,22,8,3),(9,13,14,6,15),(-4,9,10,5,-6),(6,9,12,5,8))): fl(m,f'spire_{i+1}','slab_3',(x,-12,z-10),(-14,0,r_),(-w/2,-h,-w/2),(w,h,w),150+i,cracks=2)
m.bone('head',(0,-33,-7),(0,0,0),'body'); f=slab(m.cube('head',(-7,-10,-8),(14,11,13)),160,3,0); f.F.rect(2,4,10,3,'g'); f.F.rect(2,4,10,1,'h'); [(f.F.rect(x,4,3,3,'k'),f.F.set(x,4,'W')) for x in (3,8)]
slab(m.cube('head',(-8,-12.5,-9),(16,4,7)),161,2,0); m.bone('jaw',(0,1,-2),(6,0,0),'head'); slab(m.cube('jaw',(-6,0,-6),(12,4,10)),162,1,0,inner='T')
for s,sx in (('right',-1),('left',1)): arm(m,s,sx,21,-25,0,(-6,0,sx*-6),(14,14,16),(9,12,9),(14,20,14),170+sx*9)
m.build().sheet(130,-28,ground=G)
