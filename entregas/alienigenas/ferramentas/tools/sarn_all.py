"""sarn_all.py : lone hunters. Very tall and thin, one curved plate for a face, a cloak sewn with mirror shards that eats the light around it."""
from bicho import *
PAL=dict(zip('abcde',('#121416','#23282B','#3A4244','#586462','#7E8C84')))       # skin, wet slate
PAL.update(zip('fghij',('#6A5636','#A08A5C','#D0BC88','#F0E4BC','#FFFBEA')))     # mask, horn
PAL.update(zip('klmno',('#1C2A3C','#3C5670','#7694A6','#B4CCD2','#F4FFFF')))     # mirror
PAL.update(zip('pqrs',('#1E1A24','#34303E','#4E4858','#6E6678')))                # cloth
PAL.update(zip('tuv',('#6E1420','#C02C30','#FF6A50'))); PAL.update(z='#0A0A0C')
SKN,MSK,MIR,CLO='abcde','fghij','klmno','pqrs'
G=(104,100,92)
def new(id,w=128,h=128):
    m=Model(id,w,h,dict(PAL),[SKN,MSK,MIR,CLO,'tuv']); m.g={'v':'#FF5038','u':'#5A1010'}; return m
def skin(c,lv=2,seed=0):
    c.fill(SKN,lv,seed,dens=.14,ln=(2,5),vert=True); 
    for k in 'RL': [c.faces[k].set(c.faces[k].w//2,y,SKN[min(4,lv+1)]) for y in range(1,c.faces[k].h-1) if y%4]
    return c
def cloth(c,lv=1,seed=0): return c.fill(CLO,lv,seed,dens=.14,ln=(3,6),vert=True)
def shards(c,seed=0,n=None):
    """overlapping scales of broken mirror; each one catches a different piece of sky"""
    r=random.Random(seed)
    for k in 'FBRL':
        f=c.faces[k]; f.rect(0,0,f.w,f.h,'p')
        for row,y in enumerate(range(0,f.h,3)):
            x=-(row%2)*2
            while x<f.w:
                w=r.choice((3,3,4)); t=r.choice((1,2,2,3)); 
                for j in range(3):
                    for i in range(w-1):
                        if j==2 and i in(0,w-2) and w>3: continue
                        v=t+(1 if i+j<1+seed%2 else 0)-(1 if j==2 else 0); f.set(x+i,y+j,MIR[max(0,min(4,v))])
                if r.random()<.3: f.set(x,y,'o')
                x+=w
        for x in range(f.w):
            if r.random()<.4: f.set(x,f.h-1,'.')
    c.T.rect(0,0,c.T.w,c.T.h,'r'); c.D.rect(0,0,c.D.w,c.D.h,'p'); return c
def mask(m,parent,w,h,z,seed,cut):
    """one plate, bowed: a tall centre and two swept wings. The slit is the only thing alive on it"""
    a=m.cube(parent,(-w/2+1,-h,z),(w-2,h,1)); a.fill(MSK,3,seed,dens=.1,vert=True); f=a.F
    for y in range(h): f.set(0,y,'h'); f.set(f.w-1,y,'g')
    f.rect(f.w//2,0,1,h,'j'); [f.set(x,h-1,'f') for x in range(f.w)]; f.stamp(0,0,cut)
    a.B.rect(0,0,a.B.w,h,'f')
    for s,sx in (('right',-1),('left',1)):
        c=m.cube(parent,(-w/2 if sx<0 else w/2-1,-h-2,z+1),(1,h+1,2)); c.fill(MSK,2,seed+1,dens=.1,vert=True); c.T.rect(0,0,1,2,'j')
    return a
def body(id,H,seed,shoulders=9,cut='.' ,mh=9,atlas=128):
    """H = leg length. Three-jointed legs, waist of a wasp"""
    m=new(id,atlas,atlas); m.bone('root',(0,24-H,0)); Q=None; a=H*.42; b=H*.40
    for s,sx in (('right',-1),('left',1)):
        m.bone('leg_'+s,(sx*2.2,0,0),(-24,0,0),'root'); c1=m.cube('leg_'+s,(-1.5,-1,-2),(3,int(a)+2,4),share=Q and Q[0],mirror=sx>0)
        m.bone('shin_'+s,(0,a,0),(46,0,0),'leg_'+s); c2=m.cube('shin_'+s,(-1,0,-1),(2,int(b)+1,2),share=Q and Q[1],mirror=sx>0)
        m.bone('ankle_'+s,(0,b,0),(-22,0,0),'shin_'+s); L=max(2,int(H-(a*math.cos(math.radians(24))+b*math.cos(math.radians(22)))+.5)); c3=m.cube('ankle_'+s,(-1,0,-1),(2,L,2),share=Q and Q[2],mirror=sx>0); m.bone('foot_'+s,(0,L-1,0),(0,0,0),'ankle_'+s); c4=m.cube('foot_'+s,(-1.5,0,-4),(3,1,5),share=Q and Q[3],mirror=sx>0)
        if not Q: skin(c1,2,seed); skin(c2,2,seed+1); [c2.faces[k].rect(0,y,2,1,'q') for k in 'FBRL' for y in (2,4)]; skin(c3,1,seed+2); skin(c4,1,seed+3); Q=(c1,c2,c3,c4)
    m.bone('body',(0,0,0),(8,0,0),'root'); skin(m.cube('body',(-2,-7,-1.5),(4,8,3)),2,seed+4); cloth(m.cube('body',(-3,-2,-2.5),(6,3,5)),1,seed+5); 
    m.bone('chest',(0,-6,0),(8,0,0),'body'); w=shoulders-2; skin(m.cube('chest',(-w/2,-8,-2.5),(w,9,5)),2,seed+6); cloth(m.cube('chest',(-w/2-.5,-8.5,-3),(w+1,3,6)),2,seed+7)
    m.bone('neck',(0,-8,-1),(-6,0,0),'chest'); skin(m.cube('neck',(-1.5,-4,-1.5),(3,5,3)),1,seed+8); m.bone('head',(0,-4,-.5),(-10,0,0),'neck'); skin(m.cube('head',(-2.5,-6,-3),(5,7,7)),1,seed+9); mask(m,'head',7,mh,-4.5,seed+10,cut)
    m.bone('cape',(0,-8,2.8),(6,0,0),'chest'); return m
def arms(m,x,seed,poses,L=9):
    Q=None
    for (s,sx),a in zip((('right',-1),('left',1)),poses):
        m.bone('arm_'+s,(sx*x,-6.5,0),(a[0],0,sx*a[1]),'chest'); c=m.cube('arm_'+s,(-1.5,-1,-1.5),(3,L,3),share=Q and Q[0],mirror=sx>0); m.bone('forearm_'+s,(0,L-1.5,0),(a[2],0,0),'arm_'+s); d=m.cube('forearm_'+s,(-1,0,-1),(2,L+1,2),share=Q and Q[1],mirror=sx>0); e=m.cube('forearm_'+s,(-1.5,L-1,-1.5),(3,3,3),share=Q and Q[2],mirror=sx>0)
        if not Q: skin(c,2,seed); skin(d,2,seed+1); [d.faces[k].rect(0,y,2,1,'r') for k in 'FBRL' for y in (3,5)]; skin(e,1,seed+2); [e.faces[k].rect(0,2,3,1,'g') for k in 'FBRL']; [e.faces[k].set(1,2,'.') for k in 'FBRL']; Q=(c,d,e)
def cape(m,w,rows,seed,parent='cape'):
    p=parent
    for i,h in enumerate(rows):
        n=f'cape_{i+1}'; m.bone(n,(0,0 if i==0 else rows[i-1]-1,0),(4,0,0),p); W=w+i*2; shards(m.cube(n,(-W/2,0,0),(W,h,1)),seed+i); p=n
    for s,sx in (('right',-1),('left',1)):
        m.bone('fold_'+s,(sx*(w/2-.5),0,0),(0,sx*28,sx*-3),parent); shards(m.cube('fold_'+s,(-.5,0,-5),(1,rows[0]+rows[1]-3,6)),seed+5+sx)
def blade(m,bone,y,L,curve=2,seed=0):
    """grown, not forged: a tusk edge with a mirror spine"""
    for i in range(L):
        z=int(curve*math.sin(i/L*math.pi)); 
        if i%4==0: c=m.cube(bone,(-.5,y-i-4,-1-z),(1,4,3 if i<L-4 else 2)); c.fill(MIR,2,seed+i,low=0); [c.faces[k].rect(0 if k=='R' else c.faces[k].w-1,0,1,4,'j') for k in 'RL']; c.F.rect(0,0,1,4,'j')
# hunter
m=body('sarn_hunter',17,10,9,'.zzhz.\n.uviv.\n..ziz.'.replace('i','j') and '.....\n.....\n.....\nzz.zz\nuv.vu\n.z.z.\n.....\n..u..\n..t..'); cape(m,9,(10,9,8),20); arms(m,5,30,((-24,-8,-34),(-10,-12,-26))); sh=shards(m.cube('chest',(-7,-10,-3.5),(4,3,7)),24)
m.bone('weapon',(0,9.5,0),(62,0,0),'forearm_right'); cloth(m.cube('weapon',(-.5,-10,-.5),(1,26,1)),2,31); blade(m,'weapon',-10,16,3,32); blade(m,'weapon',21,4,0,40); [m.cube('weapon',(-1,y,-1),(2,1,2)).fill('tu',1,33) for y in (-10,4)]
m.bone('trophy',(3,0,-2.5),(0,0,-6),'body'); [m.cube('trophy',(x,0,-.5),(1,l,1)).fill(MSK,3,41+x) for x,l in ((0,3),(2,4))]; m.build().sheet(70,-12,ground=G)
# apprentice: smaller, half a cloak, a mask not yet marked, two short blades
m=body('sarn_apprentice',13,50,8,'.....\n.....\n.....\nzz.zz\nzv.vz',7); cape(m,7,(8,6),60); arms(m,4.5,70,((-34,-14,-60),(-34,-14,-60)),7)
for n,s in (('weapon','right'),('weapon_2','left')): m.bone(n,(0,7.5,0),(84,0,0),'forearm_'+s); cloth(m.cube(n,(-.5,-1,-.5),(1,5,1)),2,71); blade(m,n,-1,8,2,72)
m.build().sheet(54,-2,ground=G)
# tracker: bent low, long bow of horn, a fan of feelers where the wings of the mask would be
m=body('sarn_tracker',15,90,9,'.....\nzz.zz\nuv.vu\n.....\nzz.zz\nuv.vu',9); [b for b in m.bones if b['name']=='body'][0]['rot'][0]=26; [b for b in m.bones if b['name']=='neck'][0]['rot'][0]=-30; cape(m,9,(9,8),100); arms(m,5,110,((-60,-20,-20),(-78,-10,-6)))
for s,sx in (('right',-1),('left',1)):
    for i in range(3): m.bone(f'feeler_{s}_{i+1}',(sx*2.5,-5+i*2,0),(-14+i*16,0,sx*(38+i*20)),'head'); c=m.cube(f'feeler_{s}_{i+1}',(-.5,-8+i,-.5),(1,8-i,1)); c.each(lambda X,Y,Z,k:'v' if Y==0 else 'u' if Y==1 else 'd' if Y%2 else 'c')
m.bone('weapon',(0,9.5,0),(78,0,0),'forearm_left'); [m.cube('weapon',(-.5,y,z),(1,4,2)).fill(MSK,2+(abs(y)<4),111+y,vert=True) for y,z in ((-14,3),(-10,1),(-6,0),(-2,-1),(2,0),(6,1),(10,3))]; q=m.cube('weapon',(0,-13,4.5),(0,26,1)); q.R.rect(0,0,1,26,'n')
m.bone('quiver',(-2,-6,4),(0,0,24),'chest'); cloth(m.cube('quiver',(-1.5,-2,0),(3,11,3)),1,112); [m.cube('quiver',(x,-5,z),(1,4,1)).fill('uv',0,113) for x,z in ((-1,0),(0,1.5))]; m.build().sheet(64,-6,ground=G)
# elder: a head taller than any, carries the broken masks of the ones it lost to
m=body('sarn_elder',20,130,10,'..u..\n..v..\n..u..\nzz.zz\nuv.vu\n.z.z.\n..t..\n.tut.\n..t..',11,256); cape(m,11,(12,11,10,8),140); arms(m,5.8,150,((-30,-10,-40),(-18,-8,-44)),11)
for s,sx in (('right',-1),('left',1)): m.bone('crest_'+s,(sx*2,-9,-2),(-20,0,sx*22),'head'); [m.cube('crest_'+s,(-.5-(i%2)*0,-5*(i+1),i*1.2),(1,5,2 if i<2 else 1)).fill(MSK,2+i,151+i,vert=True) for i in range(3)]; shards(m.cube('chest',(sx*7-2.5,-11,-4),(5,4,8)),155+sx)
m.bone('weapon',(0,12,0),(70,0,0),'forearm_right'); cloth(m.cube('weapon',(-.5,-24,-.5),(1,42,1)),1,160); [m.cube('weapon',(x,y,-1),(w,1,2)).fill(MSK,3,161) for x,y,w in ((-3,-25,6),(-3,-30,1),(2,-30,1))]; mr=m.cube('weapon',(-2,-30,0),(4,5,0)); mr.F.stamp(0,0,'onmn\nnmnl\nmonm\nnmlm\nlnml')
for i,(x,l) in enumerate(((-4,5),(0,8),(4,6))): m.bone(f'relic_{i+1}',(x,1,-3),(0,0,0),'body'); m.cube(f'relic_{i+1}',(-.5,0,-.5),(1,l,1)).fill(CLO,2,170+i); k=m.cube(f'relic_{i+1}',(-1.5,l,-1),(3,4,1)); k.fill(MSK,2,173+i); k.F.stamp(0,1,'z.z')
m.build().sheet(86,-20,ground=G)
