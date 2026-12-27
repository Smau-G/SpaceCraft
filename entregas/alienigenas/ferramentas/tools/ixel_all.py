"""ixel_all.py : palm-sized things that hold on to each other. One painted unit, repeated; every unit is its own bone so the whole body crawls."""
from bicho import *
PAL=dict(zip('abcdef',('#1A1030','#33205A','#5A3A8E','#8A5EC0','#B892E4','#E6D2FA')))   # shell, violet
PAL.update(zip('ghijk',('#0C3A34','#167062','#2CB28E','#7CECB4','#E2FFE4')))             # sheen
PAL.update(zip('lmno',('#5A1236','#A82458','#F04E7C','#FFB4B8')))                        # flesh between
PAL.update(z='#08060E',W='#FFFFFF')
SH,GR,FL='abcdef','ghijk','lmno'
G=(70,72,82)
def new(id,w=128,h=128):
    m=Model(id,w,h,dict(PAL),[SH,GR,FL]); m.g={'j':'#38B080','k':'#D0FFD8','n':'#C02850'}; m.n=0; m.U={}; return m
def shellpaint(c,seed):
    w,h,d=c.s
    def fn(X,Y,Z,k):
        if k=='D': return 'm' if (X+Z)%2 else 'l'
        dx=X-(w-1)/2; dz=Z-(d-1)/2; q=int(math.hypot(dx,dz)*1.3+Y+seed)
        v=3-(Y>=h-1)*2+(k=='T')
        if abs(dx)<.6 and k in 'TB': return 'h' if Z%2 else 'i'
        return SH[max(0,min(5,v+(1 if q%3==0 else -1 if q%3==1 else 0)))]
    c.each(fn)
def unit(m,parent,at,rot,size=(5,3,5),eye=True,kind=0,name=None,legs=True):
    """shell + one eye + four hooks. The first of each size is painted, the rest share it."""
    m.n+=1; n=name or f'unit_{m.n}'; m.bone(n,at,rot,parent); w,h,d=size; key=(size,kind%2); U=m.U.get(key)
    c=m.cube(n,(-w/2,-h/2,-d/2),size,share=U and U[0])
    if not U:
        shellpaint(c,kind); f=c.F; x=w//2-1
        if h==3 and kind%2: f.stamp(x-1,1,'zzzzz\n.zlz.')   # asleep
        elif h>=3: f.stamp(x,h//2-1 if h>3 else 1,'zjz\njkj' if h<5 else 'zjjz\njkkj\njkkj\nzjjz')
        L=m.cube(n,(-w/2-1,h/2-1,-d/2),(1,2,1)); L.fill(FL,1,kind); m.U[key]=(c,L); 
    else: L=m.cube(n,(-w/2-1,h/2-1,-d/2),(1,2,1),share=U[1])
    for x,z in ((w/2,-d/2),(-w/2-1,d/2-1),(w/2,d/2-1)): m.cube(n,(x,h/2-1,z),(1,2,1),share=m.U[key][1])
    return n
def pack(m,parent,cells,seed,size=(5,3,5)):
    r=random.Random(seed)
    for (x,y,z,ry) in cells: unit(m,parent,(x+r.uniform(-.4,.4),y+r.uniform(-.4,.4),z+r.uniform(-.4,.4)),(r.uniform(-14,14),ry+r.uniform(-18,18),r.uniform(-16,16)),size,kind=r.randrange(2))
def ring(R,y,n,o=0): return [(math.sin(a)*R,y,-math.cos(a)*R,-math.degrees(a)) for a in [(i+o)/n*2*math.pi for i in range(n)]]
# --- swarm: three of them running together
m=new('ixel_swarm',64,64); m.bone('body',(0,22,0))
for i,(x,z,r) in enumerate(((0,-3,0),(-4,3,24),(4,4,-20))): unit(m,'body',(x,0,z),(0,r,0),kind=i,name=f'unit_{i+1}')
m.build().sheet(24,16,ground=G)
# --- walker: a person made of guesses
m=new('ixel_walker'); m.bone('body',(0,11,0))
pack(m,'body',ring(2.6,-1,3)+ring(3,-4,4,.5)+ring(3.4,-7,4)+ring(3.8,-10,5,.3),1); co=m.cube('body',(-2,-11,-2),(4,12,4)); co.fill(FL,1,3)
for s,sx in (('right',-1),('left',1)):
    m.bone('leg_'+s,(sx*2.6,0,0),(0,0,0),'body'); pack(m,'leg_'+s,[(0,2,0,sx*20),(sx*.4,5,0,0)],5+sx); m.bone('leg_'+s+'_lower',(0,6.5,0),(0,0,0),'leg_'+s); pack(m,'leg_'+s+'_lower',[(0,1.5,0,sx*30),(0,4.6,-.6,0)],8+sx)
    m.bone('arm_'+s,(sx*6,-9.5,0),(-10,0,sx*-14),'body'); pack(m,'arm_'+s,[(0,0,0,sx*90),(sx*.6,3.4,0,0),(0,6.8,0,sx*40)],11+sx); m.bone('arm_'+s+'_lower',(0,8.4,0),(-22,0,0),'arm_'+s); pack(m,'arm_'+s+'_lower',[(0,2,0,0),(0,5.2,-.4,sx*50),(0,8.2,-1,0)],14+sx)
m.bone('head',(0,-12,0),(0,0,0),'body'); pack(m,'head',[(0,-1.4,-.5,0),(-1.6,-4.4,0,24),(2,-4.8,.6,-30)],20); m.build().sheet(40,4,ground=G)
# --- claw: low, wide, one arm that is all pincer
m=new('ixel_claw'); m.bone('body',(0,14,0)); m.cube('body',(-4,-4,-6),(8,6,12)).fill(FL,1,30)
pack(m,'body',[(x,-4,z,180*(z>0)) for x in (-4,0,4) for z in (-5,0,5)]+[(sx*6,-1,z,-90*sx) for sx in (-1,1) for z in (-4,1,6)]+[(-2,-7,2,0),(2.5,-7,-1,20),(0,-1,-7,0)],31)
for n,z in (('front',-5),('back',6)):
    for s,sx in (('right',-1),('left',1)):
        b=f'leg_{n}_{s}'; m.bone(b,(sx*6,0,z),(0,0,sx*-34),'body'); pack(m,b,[(0,1.6,0,sx*-90),(0,4.6,0,sx*-60)],40+z+sx); m.bone(b+'_lower',(0,6,0),(0,0,sx*34),b); pack(m,b+'_lower',[(0,1.4,0,sx*-90)],50+z+sx); m.cube(b+'_lower',(-.5,2,-.5),(1,3,1)).fill(SH,1,51)
m.bone('head',(0,-3,-9),(0,0,0),'body'); unit(m,'head',(0,0,0),(0,0,0),(7,5,7),name='brow')
m.bone('arm_right',(-7,-3,-7),(-40,18,0),'body'); pack(m,'arm_right',[(0,1,0,0),(0,4.4,0,40),(0,7.6,0,0)],60); m.bone('arm_right_lower',(0,10,0),(-50,0,0),'arm_right'); pack(m,'arm_right_lower',[(-1.5,1.5,0,0),(2,2,0,180),(0,5,0,30)],61)
for q,sx in (('a',-1),('b',1)): m.bone('pincer_'+q,(sx*2,6.5,0),(0,0,sx*-22),'arm_right_lower'); pack(m,'pincer_'+q,[(0,2,0,sx*90),(sx*-.4,5.4,0,sx*90)],63+sx,(4,4,4)); t=m.cube('pincer_'+q,(-1,7,-1),(2,5,2)); t.fill(SH,4,65); t.D.rect(0,0,2,2,'f'); [t.faces[k].rect(0,3,2,2,'f') for k in 'FBRL']
m.build().sheet(50,2,ground=G)
# --- tower: they climb on each other until something can see over the hill
m=new('ixel_tower',128,128); m.bone('body',(0,24,0))
for t,(R,y,h) in enumerate(((8,0,12),(6,-12,12),(4.6,-24,12),(3.6,-36,11))):
    p=f'stage_{t+1}'; m.bone(p,(0,0 if t==0 else -12,0),(0,0,0),'body' if t==0 else f'stage_{t}'); core=m.cube(p,(-R*.6//1,-h,-R*.6//1),(int(R*1.2),h,int(R*1.2))); core.fill(FL,1,70+t)
    pack(m,p,ring(R,-2,max(4,int(R*1.1)))+ring(R*.94,-6,max(4,int(R)),.5)+ring(R*.88,-10,max(4,int(R))),71+t)
m.bone('head',(0,-12,0),(0,0,0),'stage_4'); unit(m,'head',(0,-4,0),(0,0,0),(9,8,9),name='eye'); pack(m,'head',ring(5,-2,6),80)
for i in range(6):
    a=i/6*2*math.pi+.3; b=f'arm_{i+1}'; m.bone(b,(math.sin(a)*5,-6,-math.cos(a)*5),(0,-math.degrees(a),0),'stage_3'); m.bone(b+'_a',(0,0,0),(-64,0,0),b); pack(m,b+'_a',[(0,2,0,0),(0,5.4,0,30),(0,8.6,0,0)],90+i); m.bone(b+'_b',(0,10.5,0),(-44,0,0),b+'_a'); pack(m,b+'_b',[(0,1.6,0,0),(0,4.8,0,20)],96+i,(4,4,4)); m.cube(b+'_b',(-.5,6.4,-.5),(1,4,1)).fill(SH,4,97)
m.build().sheet(110,-22,ground=G)
