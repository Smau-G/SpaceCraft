"""drenn_all.py : raiders of the wind worlds. Heavy fur against the cold, a bone beak-mask, a ribbed sail folded on the back."""
from bicho import *
PAL=dict(zip('abcde',('#1E2430','#364050','#566475','#8596A2','#B9C6CA')))       # storm fur
PAL.update(zip('fghij',('#4A3A34','#80695A','#B39C84','#DCCBB0','#F6ECD8')))     # bone
PAL.update(zip('klmno',('#3E0E1E','#741C2E','#B03A38','#E07048','#FFB478')))     # sail
PAL.update(zip('pqrs',('#2A1C18','#4E3428','#7C5438','#AE7E50')))                # hide, leather
PAL.update(zip('tuvw',('#174250','#2C7A8C','#62C4CE','#D4FBF6'))); PAL.update(z='#0E0C12')
FUR,BON,SAI,LEA,ICE='abcde','fghij','klmno','pqrs','tuvw'
G=(92,70,74)
def new(id,w=128,h=128):
    m=Model(id,w,h,dict(PAL),[FUR,BON,SAI,LEA,ICE]); m.g={'v':'#2E8A98','w':'#BFF6F0'}; return m
def fur(c,lv=2,seed=0,shag=True):
    """locks that hang: each column is one lock with its own length and a dark gap under the tip"""
    r=random.Random(seed); n=4
    for k in 'FBRL':
        f=c.faces[k]; x=0
        while x<f.w:
            w=r.choice((1,2,2)); L=r.randint(3,5); o=r.randrange(L)
            for y in range(f.h):
                q=(y+o)%L; v=lv+(1 if q==0 else -1 if q==L-1 else 0)-(1 if y>f.h*.75 else 0)
                for i in range(w): f.set(x+i,y,FUR[max(0,min(n,v+(1 if i==0 and q==1 else 0)))])
            if shag and f.h>4 and r.random()<.45: [f.set(x+i,f.h-1,'.') for i in range(w)]
            x+=w
    c.T.rect(0,0,c.T.w,c.T.h,FUR[min(n,lv+1)]); [c.T.set(r.randrange(c.T.w),r.randrange(c.T.h),FUR[lv]) for _ in range(c.T.w*c.T.h//4)]; c.D.rect(0,0,c.D.w,c.D.h,FUR[max(0,lv-2)]); return c
def bone_(c,lv=2,seed=0): return c.fill(BON,lv,seed,dens=.18,ln=(2,4),vert=c.s[1]>=c.s[0])
def hide(c,lv=1,seed=0): return c.fill(LEA,lv,seed,dens=.14)
def rib(m,name,parent,at,rot,W,H,seed,flip=False):
    """one panel of sail between two spars; hinge on its inner edge"""
    m.bone(name,at,rot,parent); c=m.cube(name,((-W if flip else 0),-H,0),(W,H,0)); f=c.F; r=random.Random(seed)
    for y in range(H):
        for x in range(W):
            X=(W-1-x) if flip else x; top=int(2.2*math.sin(X/W*math.pi)+X*.35)
            if y<top: continue
            d=(y-top)/(H-top); v=4-int(d*3.6)
            if (X+y//3+seed)%5==0: v-=1
            if X==0: ch='i' if y%4 else 'h'
            elif y==top: ch='j' if X%2 else 'o'
            else: ch=SAI[max(0,min(4,v))]
            f.set(x,y,ch)
    # a mended tear
    tx,ty=r.randrange(2,max(3,W-2)),r.randrange(H//2,H-3); [f.set(tx+i,ty+i,'h' if i%2 else 'i') for i in range(3)]
def sail(m,parent,at,H,seed):
    m.bone('sail',at,(-14,0,0),parent); bone_(m.cube('sail',(-.5,-H-1,-.5),(1,H+3,1)),3,seed)
    for s,fl_ in (('right',True),('left',False)):
        sx=-1 if fl_ else 1
        rib(m,f'sail_{s}_1','sail',(sx*.5,0,0),(0,sx*24,sx*6),6,H,seed+1,fl_); rib(m,f'sail_{s}_2',f'sail_{s}_1',(sx*6,0,0),(0,sx*-30,sx*8),6,H-3,seed+2,fl_)
def person(id,seed,H=1.0,mask=0):
    m=new(id); m.bone('root',(0,11,0)); Q=P=None
    for s,sx in (('right',-1),('left',1)):
        m.bone('leg_'+s,(sx*2.6,0,0),(-8,0,0),'root'); q=m.cube('leg_'+s,(-2.5,-1,-2.5),(5,7,5),share=Q,mirror=sx>0); 
        if not Q: fur(q,1,seed); Q=q
        m.bone('leg_'+s+'_lower',(0,6,0),(8,0,0),'leg_'+s); q=m.cube('leg_'+s+'_lower',(-2,-.5,-2.5),(4,7.5 and 7,5),share=P,mirror=sx>0)
        if not P: hide(q,1,seed+1); [q.faces[k].rect(0,1,5,1,'s') for k in 'FBRL']; [q.faces[k].rect(0,4,5,1,'r') for k in 'FBRL']; P=q
    m.bone('body',(0,0,0),(10,0,0),'root'); fur(m.cube('body',(-5,-11,-3.5),(10,12,7)),2,seed+2); hide(m.cube('body',(-5.5,-2,-4),(11,2,8)),1,seed+3).F.stamp(4,0,'iji')
    m.bone('mantle',(0,-9,0),(0,0,0),'body'); fur(m.cube('mantle',(-7,-3,-5),(14,6,10)),3,seed+4)
    m.bone('head',(0,-11.5,-2),(-10,0,0),'body'); fur(m.cube('head',(-3.5,-6,-3),(7,7,7)),2,seed+5)
    k=bone_(m.cube('head',(-3,-5.5,-4.5),(6,6,2)),3,seed+6); k.F.stamp(0,1,'zzhhzz\nzwhhwz\n.ziiz.') ; b=bone_(m.cube('head',(-1.5,-3.5,-9),(3,3,5)),3,seed+7); b.F.stamp(0,1,'ghg\nzgz'); bone_(m.cube('head',(-1,-1,-8.5),(2,2,3)),1,seed+8)
    return m
def arms(m,seed,poses):
    Q=P=None
    for (s,sx),a in zip((('right',-1),('left',1)),poses):
        m.bone('arm_'+s,(sx*6,-8.5,0),(a[0],0,sx*a[1]),'body'); q=m.cube('arm_'+s,(-2,-1,-2),(4,7,4),share=Q,mirror=sx>0)
        if not Q: fur(q,2,seed); Q=q
        m.bone('arm_'+s+'_lower',(0,5.5,0),(a[2],0,0),'arm_'+s); q=m.cube('arm_'+s+'_lower',(-1.5,0,-1.5),(3,7,3),share=P,mirror=sx>0)
        if not P: hide(q,2,seed+1); [q.faces[k].rect(0,5,3,2,'b') for k in 'FBRL']; q.D.rect(0,0,3,3,'a'); P=q
def horns(m,n,seed,big=1):
    for s,sx in (('right',-1),('left',1)):
        m.bone('horn_'+s,(sx*3,-5,1),(0,0,sx*50),'head'); bone_(m.cube('horn_'+s,(-1,-5*big,-1),(2,int(5*big),2)),2,seed); m.bone('horn_'+s+'_tip',(0,-5*big+.5,0),(-20,0,sx*-55),'horn_'+s); bone_(m.cube('horn_'+s+'_tip',(-.5,-5*big,-.5),(1,int(5*big),1)),4,seed+1)
# rider: long lance with a pennant
m=person('drenn_rider',10); sail(m,'body',(0,-6,3.6),20,20); arms(m,30,((-34,-8,-30),(-24,-12,-34))); horns(m,2,33)
m.bone('weapon',(0,6,-1),(64,0,0),'arm_right_lower'); hide(m.cube('weapon',(-.5,-26,-.5),(1,38,1)),2,40); t=bone_(m.cube('weapon',(-1,-33,-.5),(2,7,1)),4,41); m.cube('weapon',(-1.5,-27,-1),(3,1,2)).fill(ICE,2,42)
m.bone('pennant',(0,-25,.5),(0,0,0),'weapon'); p=m.cube('pennant',(0,0,0),(0,4,8)); p.R.stamp(0,0,'nnmnnmn.\nmnnmnnmn\nmmnmmnm.\nlmmlmm..'); m.build().sheet(56,-2,ground=G)
# harpooner: shoulder launcher, coil of rope, goggles of ice
m=person('drenn_harpooner',50); sail(m,'body',(0,-6,3.6),14,60); arms(m,70,((-70,-4,-12),(-58,-26,-30)))
m.bone('weapon',(-.5,6,0),(82,0,0),'arm_right_lower'); hide(m.cube('weapon',(-2,-9,-2),(4,14,4)),1,80); w=bone_(m.cube('weapon',(-3,-6,-3),(6,2,6)),3,81); bone_(m.cube('weapon',(-5,-10,-.5),(10,1,1)),3,82); m.cube('weapon',(-2.5,1,-2.5),(5,2,5)).fill(ICE,1,83)
m.bone('harpoon',(0,-9,0),(0,0,0),'weapon'); hide(m.cube('harpoon',(-.5,-8,-.5),(1,10,1)),2,84); bone_(m.cube('harpoon',(-1.5,-11,-.5),(3,3,1)),4,85); bone_(m.cube('harpoon',(-.5,-13,-.5),(1,2,1)),4,86)
m.bone('coil',(5.6,-2,0),(0,0,-6),'body'); c=m.cube('coil',(0,-1,-3),(2,6,6)); c.each(lambda X,Y,Z,k:'s' if (Y+(Z//2))%2 else 'r'); c.L.stamp(2,2,'zz\nzz'); m.build().sheet(50,2,ground=G)
# tamer: antlers with charms, horn at the hip, long goad
m=person('drenn_tamer',90); sail(m,'body',(0,-6,3.6),16,100); arms(m,110,((-30,-10,-36),(-14,-10,-20))); horns(m,2,111,1.6)
for i,(x,y,z) in enumerate(((-9,-9,0),(9,-9,0),(-6,-8,1),(6,-8,1))):
    m.bone(f'charm_{i+1}',(x,y,z),(0,0,0),'head'); m.cube(f'charm_{i+1}',(-.5,0,-.5),(1,4+i%2*2,1)).each(lambda X,Y,Z,k:'q'); q=m.cube(f'charm_{i+1}',(-1,4+i%2*2,-1),(2,2,2)); q.fill(ICE if i%2 else BON,2,112+i)
fur(m.cube('body',(-6,-1,-4.5),(12,8,9)),1,115); m.bone('weapon',(0,6,-1),(66,0,0),'arm_right_lower'); hide(m.cube('weapon',(-.5,-24,-.5),(1,36,1)),2,116); bone_(m.cube('weapon',(-.5,-25,-5),(1,1,5)),3,117); 
m.bone('bell',(0,-24,-4.5),(0,0,0),'weapon'); b=m.cube('bell',(-1.5,0,-1.5),(3,3,3)); b.fill(ICE,2,118); b.F.set(1,2,'w'); hn=bone_(m.cube('body',(5.5,-4,-2),(2,3,6)),3,119); m.build().sheet(56,0,ground=G)
# hurr: the mount. sled-keel nose horn, woolly hump, six short legs that never leave the snow for long
m=new('drenn_hurr',256,128); m.bone('body',(0,8,0)); fur(m.cube('body',(-8,-9,-13),(16,15,26)),2,130); fur(m.cube('body',(-6,-14,-11),(12,6,14)),3,131); sk=fur(m.cube('body',(-8.5,4,-13.5),(17,6,27)),1,132)
Q=P=None
for n,z in ((1,-9),(2,0),(3,9)):
    for s,sx in (('right',-1),('left',1)):
        m.bone(f'leg_{s}_{n}',(sx*6,4,z),(0,0,0),'body'); q=m.cube(f'leg_{s}_{n}',(-2.5,-1,-2.5),(5,7,5),share=Q,mirror=sx>0)
        if not Q: fur(q,1,133); Q=q
        m.bone(f'leg_{s}_{n}_lower',(0,6,0),(0,0,0),f'leg_{s}_{n}'); q=m.cube(f'leg_{s}_{n}_lower',(-3,-1,-3.5),(6,7,7),share=P,mirror=sx>0)
        if not P: fur(q,0,134,False); [q.faces[k].rect(0,5,7,2,'g') for k in 'FBRL']; [q.F.set(x,6,'j') for x in (0,2,3,5)]; q.D.rect(0,0,6,7,'f'); P=q
m.bone('neck',(0,-3,-12),(14,0,0),'body'); fur(m.cube('neck',(-5,-6,-8),(10,13,10)),3,135)
m.bone('head',(0,0,-7),(-10,0,0),'neck'); h=fur(m.cube('head',(-4,-4,-10),(8,9,11)),2,136,False); [h.faces[k].stamp(3 if k=='L' else 6,3,'zw\nzz') for k in 'RL']; h.F.stamp(1,5,'zaazaa'[:6]); 
kl=bone_(m.cube('head',(-1.5,-6,-17),(3,9,8)),3,137); bone_(m.cube('head',(-1,-10,-19),(2,8,3)),4,138); m.bone('jaw',(0,5,-1),(0,0,0),'head'); fur(m.cube('jaw',(-3,0,-8),(6,2,9)),1,139,False)
for s,sx in (('right',-1),('left',1)): m.bone('horn_'+s,(sx*4,-1,-3),(0,sx*-30,sx*72),'head'); bone_(m.cube('horn_'+s,(-1.5,-10,-1.5),(3,10,3)),2,140); m.bone('horn_'+s+'_tip',(0,-9.5,0),(40,0,sx*-30),'horn_'+s); bone_(m.cube('horn_'+s+'_tip',(-1,-8,-1),(2,8,2)),4,141)
m.bone('saddle',(0,-9,7),(0,0,0),'body'); hide(m.cube('saddle',(-6,-2,-5),(12,3,10)),1,142); hide(m.cube('saddle',(-5,-6,3),(10,5,2)),2,143); [hide(m.cube('saddle',(x,0,-2),(1,10,4)),0,144) for x in (-9,8)]
for i in range(3): m.bone(f'tail_{i+1}',(0,-3,12.5) if i==0 else (0,0,6),(-40 if i==0 else -12,0,0),'body' if i==0 else f'tail_{i}'); fur(m.cube(f'tail_{i+1}',(-2+i*.5,-2+i*.5,0),(4-i,4-i,7)),2,145+i)
m.build().sheet(66,-2,ground=G)
