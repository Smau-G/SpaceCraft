"""Pardal ship, probe and satellite: geometry + hand paint. Run: python3 nave.py [ship_pardal probe satellite]"""
import sys, math
from nave_lib import *
OR='#F08A2E'; CY='6FE3F0'; CD='2A8FB0'; CL='D8FFFF'

def ship():
    m=Model('ship_pardal',512,256); B=m.box
    # ------------------------------------------------------------ bones
    m.bone('hull',None,(0,28,0))
    m.bone('canopy','hull',(0,36,-3)); m.bone('hatch','hull',(0,20,30)); m.bone('ladder','hull',(16,33,-13))
    m.bone('antenna','hull',(-5,41,14),(-22,0,0)); m.bone('dish','hull',(6,43,8),(0,-35,0))
    m.bone('tail','hull',(0,36,30),(10,0,0)); m.bone('tail_left','tail',(3,36,31),(0,13,-7)); m.bone('tail_right','tail',(-3,36,31),(0,-13,7))
    for S,s in(('left',1),('right',-1)):
        m.bone('wing_'+S,'hull',(s*12,39,2),(0,0,-10*s))
        m.bone('engine_'+S,'hull',(s*24,28,16)); m.bone('nozzle_main_'+S,'engine_'+S,(s*24,28,23)); m.bone('flame_'+S,'nozzle_main_'+S,(s*24,28,33)); m.bone('flap_'+S,'wing_'+S,(s*24,39,15))
    m.bone('fin','hull',(0,41,20))
    for n,(x,h,z) in enumerate(((14,15,-15),(-14,15,-15),(10,18,21),(-10,18,21)),1): m.bone('nozzle_vtol_%d'%n,'hull',(x,h,z)); m.bone('flame_vtol_%d'%n,'nozzle_vtol_%d'%n,(x,h-5,z))
    # ------------------------------------------------------------ helpers
    def sym(b,n,x0,x1,*a,**k):
        """left (+x) and right copy; bone name gets _left/_right when it exists"""
        for S,s in(('left',1),('right',-1)):
            bb=b if b in m.bones else b+'_'+S
            xs=(x0,x1) if s>0 else (-x1,-x0); B(bb,n+'_'+S[0],*xs,*a,**k)
    # ------------------------------------------------------------ nose, beak, head
    B('hull','beak_up',-4,4,28,31,-46,-41,'orange'); B('hull','beak_tip',-2,2,28,30,-49,-46,'orange',base=1); B('hull','beak_lo',-3,3,26,28,-44,-41,'dark')
    B('hull','n1',-7,7,24,33,-41,-38); B('hull','n1v',-5,5,22,34,-40,-38)
    B('hull','n2',-10,10,22,34,-38,-34); B('hull','n2v',-7,7,20,35,-37,-34)
    B('hull','head',-12,12,19,35,-34,-25); B('hull','head_v',-9,9,17,36,-33,-25); B('hull','cheek',-14,14,21,33,-31,-25)
    # ------------------------------------------------------------ cockpit tub
    B('hull','floor',-14,14,15,21,-25,-3); B('hull','belly',-10,10,13,15,-29,18,'dark'); B('hull','belly2',-12,12,12,16,-17,9,'dark'); B('hull','chest',-17,17,19,32,-3,11); sym('hull','chest_f',16,17,19,32,-6,-3)
    sym('hull','wall',11,15,21,33,-25,-3); sym('hull','wall_t',11,14,33,35,-25,-3); sym('hull','bulge',15,16,20,32,-24,-3); sym('hull','rail',10,13,35,36,-25,-3,'dark'); B('hull','hud',-3,3,37,40,-23,-22,'inner')
    B('hull','dash',-11,11,21,33,-25,-21,'inner'); B('hull','hood',-9,9,33,37,-27,-21,'crown')
    B('hull','stick',-1,1,21,28,-17,-15,'inner'); B('hull','stick_top',-1,1,28,30,-18,-15,'orange')
    B('hull','seat',-5,5,21,25,-14,-5,'seat'); B('hull','seat_back',-5,5,25,40,-7,-4,'seat'); B('hull','head_rest',-3,3,40,43,-7,-4,'seat',base=1)
    sym('hull','console',7,11,21,28,-21,-8,'inner')
    # ------------------------------------------------------------ mid body, back
    B('hull','mid',-16,16,18,33,-3,14); B('hull','mid_a',-15,15,17,35,-3,15); B('hull','mid_v',-13,13,15,37,-2,16); B('hull','mid_t',-11,11,37,39,-3,16); B('hull','hump',-9,9,39,45,-3,4); B('hull','hump1',-8,8,39,43,4,11); B('hull','hump2',-7,7,39,41,11,18); sym('hull','scoop',9,12,39,42,-1,6,'dark')
    B('hull','rear',-14,14,19,33,15,22); B('hull','rear_a',-12,12,18,36,16,22); B('hull','rear_v',-9,9,36,38,16,30)
    B('hull','bay_floor',-12,12,18,20,22,30); B('hull','bay_top',-12,12,33,36,22,30); sym('hull','bay_side',8,12,20,33,22,30)
    B('hatch','hatch',-8,8,20,33,30,31); B('hatch','hatch_bar',-5,5,30,32,31,32,'dark')
    sym('hatch','hinge',5,7,19,21,31,32,'metal')
    sym('hull','pylon',14,19,25,31,11,20,'dark'); sym('hull','tank',12,16,33,37,16,27,'white'); sym('hull','tank_v',13,15,34,36,15,28,'metal'); sym('hull','tank_s',11,17,32,34,20,22,'dark')
    # RCS quads, lamps, ladder
    sym('hull','rcs_f',11,13,34,37,-31,-28,'dark'); sym('hull','rcs_r',13,15,20,24,25,28,'dark')
    sym('hull','lamp',7,10,22,25,-40,-38,'metal'); B('hull','chin',-6,6,18,20,-35,-29,'dark'); B('hull','grille',-4,4,21,24,-42,-40,'dark')
    B('hull','pipe',-17,-16,24,26,-20,-6,'metal'); B('hull','pipe_b',-17,-16,20,24,-8,-6,'metal')
    B('ladder','ladder_a',16,18,9,33,-18,-17,'metal'); B('ladder','ladder_b',16,18,9,33,-10,-9,'metal')
    for n,h in enumerate((11,16,21,26,31)): B('ladder','rung%d'%n,16,17,h,h+1,-17,-10,'orange')
    # ------------------------------------------------------------ canopy
    B('canopy','can_lo',-11,11,36,41,-24,-3,'crown'); B('canopy','can_mid',-9,9,41,45,-21,-4,'crown'); B('canopy','can_hi',-7,7,45,47,-18,-5,'crown')
    # ------------------------------------------------------------ fin, tail feathers
    B('fin','fin0',-1,1,41,44,13,20); B('fin','fin1',-1,1,38,49,20,34); B('fin','fin2',-1,1,49,54,25,36); B('fin','fin3',-1,1,54,57,29,37,'orange')
    B('tail','tail_c',-4,4,35,37,29,48); sym('tail','tail_s',1,8,34,36,29,45)
    B('tail','tail_t',-2,2,37,38,30,43,'dark')
    B('antenna','ant',-6,-4,41,43,13,15,'dark'); B('antenna','ant_w',-5,-4,43,56,14,15,'metal'); B('antenna','ant_t',-6,-4,56,58,13,15,'orange')
    B('dish','dish_p',5,7,42,46,7,9,'metal'); B('dish','dish',2,10,46,48,4,12); B('dish','dish_e',5,7,48,51,7,9,'dark')
    # ------------------------------------------------------------ wings
    sym('wing','w1',11,22,37,41,-9,13); sym('wing','w2',22,32,38,41,-4,15); sym('wing','w3',32,40,38,40,2,17); sym('wing','wl',40,42,37,43,7,18); sym('wing','wl2',40,42,43,47,12,20,'orange')
    sym('wing','le1',12,22,38,40,-10,-9,'dark'); sym('wing','le2',22,32,39,40,-5,-4,'dark')
    sym('flap','f1',12,17,38,40,13,17,'dark'); sym('flap','f2',17,22,38,40,13,19,'dark'); sym('flap','f3',22,27,39,40,15,20,'dark'); sym('flap','f4',27,32,39,40,15,22,'dark'); sym('flap','f5',32,36,38,39,17,23,'dark'); sym('flap','f6',36,40,38,39,17,25,'dark')
    sym('wing','wpod',34,37,36,38,4,13,'dark')
    # ------------------------------------------------------------ engines (24, 28)
    sym('engine','pod',18,30,24,32,7,22); sym('engine','pod_m',19,29,23,33,8,21); sym('engine','pod_v',20,28,22,34,9,20)
    for S,s in(('left',1),('right',-1)):
        b='engine_'+S;t=S[0]
        def ring(n,r,ri,z0,z1,mat,**k):
            c=24*s; b=('nozzle_main_' if n.startswith('bell') else 'engine_')+S
            B(b,n+'_t_'+t,c-r+1,c+r-1,28+ri,28+r,z0,z1,mat,**k); B(b,n+'_b_'+t,c-r+1,c+r-1,28-r,28-ri,z0,z1,mat,**k)
            B(b,n+'_l_'+t,c+ri,c+r,28-r+1,28+r-1,z0,z1,mat,**k); B(b,n+'_r_'+t,c-r,c-ri,28-r+1,28+r-1,z0,z1,mat,**k)
        ring('lip',5,4,5,7,'orange')
        B(b,'spin_'+t,24*s-1,24*s+1,27,29,5,7,'metal')
        B('nozzle_main_'+S,'thr_'+t,24*s-3,24*s+3,25,31,22,26,'dark'); ring('bell1',4,3,25,28,'metal'); ring('bell2',5,4,28,30,'metal'); ring('bell3',6,5,30,33,'metal',base=1)
        B(b,'gear_'+t,24*s-2,24*s+2,20,22,10,18,'dark')
    # lift nozzles for vertical take-off
    for n,(x,h,z) in enumerate(((14,15,-15),(-14,15,-15),(10,18,21),(-10,18,21)),1):
        b='nozzle_vtol_%d'%n; B(b,'vt%d'%n,x-2,x+2,h-2,h+1,z-2,z+2,'dark'); B(b,'vb%d'%n,x-3,x+3,h-4,h-2,z-3,z+3,'metal')
    # ------------------------------------------------------------ legs
    def leg(n,x,z,ph,rx,rz):
        m.bone(n,'hull',(x,ph,z),(rx,0,rz)); m.bone(n+'_lower',n,(x,8,z)); m.bone(n+'_foot',n+'_lower',(x,2,z),(-rx,0,0) if not rz else (0,0,-rz))
        B(n,n+'_u',x-2,x+2,7,ph+1,z-2,z+2,'metal',base=0); B(n,n+'_c',x-3,x+3,ph-4,ph,z-3,z+3,'dark'); 
        B(n+'_lower',n+'_l',x-1,x+1,2,11,z-1,z+1,'metal',base=-2); B(n+'_lower',n+'_k',x-3,x+3,6,8,z-1,z+1,'orange')
        f=n+'_foot'; B(f,n+'_pad',x-3,x+3,1,3,z-3,z+3,'dark')
        B(f,n+'_t1',x-1,x+1,0,1,z-9,z+7,'metal'); B(f,n+'_t2',x-5,x-2,0,2,z-7,z+1,'metal'); B(f,n+'_t3',x+2,x+5,0,2,z-7,z+1,'metal')
    leg('leg_front',0,-22,15,-15,0); leg('leg_left',13,7,17,0,-18); leg('leg_right',-13,7,17,0,18)
    # ============================================================ paint
    m.lines={'hull':dict(z=[-26,-13,2,13,22],h=[27],x=[-6,5]),'wing_left':dict(x=[16,26,35],z=[3]),'wing_right':dict(x=[-17,-27,-36],z=[3]),'engine_left':dict(z=[12,18],h=[27]),'engine_right':dict(z=[12,18],h=[27]),'tail':dict(z=[38])}
    def zone(c,f,p):
        x,h,z=p; n=c.name; mat=c.mat; ax=abs(x)
        if mat!='white': return mat,0,(c.size[0]*c.size[1]*c.size[2]<60 or mat in('orange','seat','metal'))
        if c.bone=='hull' and not n.startswith('fin'):
            if n in('floor','dash') and f in('top',) : return 'inner',0,False
            if n.startswith('wall') and ((f=='west' and x>0)or(f=='east' and x<0)): return 'inner',0,False
            if f=='north' and z>-4 and ax<11 and n in('mid','mid_a','mid_v','mid_t','chest'): return 'inner',0,False
            if f=='north' and n=='hump': return ('orange' if h>=44 else 'inner'),0,True
            if n.startswith('bay') and z>22 and ((f in('south',) and z<23) or (n.startswith('bay_side') and f==('west' if x>0 else 'east')) or (n=='bay_top' and f=='bottom' and ax<8) or (n=='bay_floor' and f=='top')): return 'inner',1,False
            if n=='rear' and f=='south' and ax<8 and 19<h<33: return 'inner',2,False
            # black bib: under the beak, sweeping back along the belly
            bib=21 if z<-30 else 20 if z<-20 else 19 if z<4 else 18
            if h<bib+ (2 if z<-34 else 0): return 'dark',(1 if (math.floor(z/4)+math.floor(x/4))%2 else 0),False
            if h==bib and f=='bottom' : return 'dark',0,False
            # eye stripe: starts at the beak, runs back and climbs over the shoulder
            if f in('east','west','north','south'):
                lo=29 if z<-20 else 30 if z<4 else 31
                if lo+(1 if z<-25 else 0)<=h<lo+3 and z>-34 and f!='north': return 'orange',0,True
                if lo-2<=h<lo-1 and z>-25 and f!='north': return 'crown',0,True
            # mask: from the beak to the eye
            if z<-30 and 26<=h<31 and f in('east','west','north') and (ax>7 or z<-38): return 'crown',(1 if h<30 else 0),True
            # gray crown and back stripe
            if h>=36 and z<-24: return 'crown',0,False
            if f=='top' and h>=38 and 3<=ax<5: return 'orange',0,True
            if f=='top' and h>=38 and ax<2: return 'crown',1,True
        if c.bone.startswith('wing'):
            if n.startswith('wl') : return ('crown' if 40<=h<41 else 'white'),0,True
            if ax>=36 : return 'orange',0,True
            if 33<=ax<35: return 'crown',1,True
            if f in('top','bottom') and 20<=ax<22: return 'orange',0,True
        if n.startswith('tank'): return ('orange' if 18<z<19 or 24<z<25 else 'white'),0,True
        if n.startswith('fin') and h>51: return 'orange',0,True
        if n.startswith('fin') and 48<=h<50: return 'crown',0,True
        if n.startswith('tail'):
            if z>42: return 'orange',0,True
            if 39<z<41: return 'crown',0,True
        if n.startswith('pod'):
            if z<10: return 'orange',0,True
            if 19<z: return 'crown',1,True
        return 'white',(1 if h<25 else 0),False
    m.zone=zone; m.layout(); m.paint(); ship_paint(m); fixground(m,('leg_front','leg_left','leg_right')); m.save(); export_sparrow(m); return m

def export_sparrow(m):
    """copy with the names the mod code uses: id sparrow, landing legs called gear_*"""
    import json, shutil
    d=m.data(); ren=lambda n:n and n.replace('leg_','gear_')
    for b in d['bones']:
        b['name']=ren(b['name'])
        if 'parent' in b: b['parent']=ren(b['parent'])
    json.dump(d,open(RES+'art_models/sparrow.json','w'),indent=1)
    for e in('','_glow'): shutil.copy(RES+f'textures/entity/ship_pardal{e}.png',RES+f'textures/entity/sparrow{e}.png')

def fixground(m,legs):
    """raise the pivot so the rotated leg's foot touches h=0 exactly"""
    d=m.data()
    Q,_=quads(d)
    for l in legs:
        lo=max((P+a*w*i+b*h*j)[1] for P,a,b,w,h,U,V,bn in Q if bn.startswith(l) for i in(0,1) for j in(0,1))-24
        for b,v in m.bones.items():
            if b.startswith(l): v['pivot']=(v['pivot'][0],v['pivot'][1]+lo,v['pivot'][2])
        for c in m.cubes:
            if c.bone.startswith(l): c.lo=(c.lo[0],c.lo[1]+lo,c.lo[2]); c.hi=(c.hi[0],c.hi[1]+lo,c.hi[2])

VEIL='05141A'
def ship_paint(m):
    P=m.put
    # ---- canopy: a single bubble. Rim at the bottom, one hoop over it, pale glass edges, one wide glint per pane
    FR={0:'8F96A4',1:'656C7C',2:'454A59'}
    for n in('can_lo','can_mid','can_hi'):
        c=m.by[n]; W,H=m.dim(n,'bottom'); m.rect(n,'bottom',0,0,W,H,'')
        for f in('east','west','north','south','top'):
            W,H=m.dim(n,f); U,V,_,_,PP=m.face(c,f)
            for j in range(H):
                for i in range(W):
                    if (U+i,V+j) in m.hidden: continue
                    x,h,z=PP(i,j); hoop=f!='north' and f!='south' and -12<z<-10
                    if h<37 and f!='top': m.put(n,f,i,j,FR[0 if h>36.4 and 0 else 1]); continue
                    if f=='south' : m.put(n,f,i,j,''); continue
                    if hoop: m.put(n,f,i,j,FR[0 if z<-11 else 1]); continue
                    corner=f!='top' and i in(0,W-1) and not(f in('east','west') and z>-5)
                    x0,_,z0=c.lo; ax=abs(x); d=min(9,abs((c.hi[0]-ax)-(z-z0)))
                    if f=='top' and n!='can_hi' and z<z0+4 and ax>c.hi[0]-3 and d<1.1: m.put(n,f,i,j,FR[0]); continue
                    if f=='top': edge=(j==H-1 or i in(0,W-1)) and n=='can_hi'
                    else: edge=False
                    if edge: m.put(n,f,i,j,FR[0]); continue
                    if corner: m.put(n,f,i,j,FR[0 if f=='north' else 1]); continue
                    q=(x-h*1.0 if f=='north' else (x+z if f=='top' else (z+h if x>0 else -z-h)))
                    k=math.floor(q)%23
                    if f=='north': k-=8 if k>=12 else 99
                    if n!='can_hi' and f!='top' and 5<=k<8 and not(f=='north' and k==7) or f=='top' and n=='can_hi' and 5<=k<8: m.put(n,f,i,j,'D8FFFF' if k==5 else 'A9EEF6','1C4A55')
                    else: m.put(n,f,i,j,'',VEIL)
    # dash: instruments face the pilot (south face of dash: 22x12, u runs +x -> -x)
    m.D=D={'k':'1D1F29','g':'30333F','l':'575C68','c':CY,'d':CD,'o':OR.strip('#'),'y':'FFC066','w':CL}
    GL={'c':'3FB6C8','d':'10485C','o':'B5561C','y':'C98A3A','w':'8FE0E8'}
    m.art('dash','south',1,1,"""
llllllllllllllllllll
lkkkkkklkkkkkklkkkkl
lkddwdklkkcckklkykkl
lkdcddklkcddcklkkokl
lkwddcklkcdwcklkykkl
lkddcdklkkcckklkkykl
lkkkkkklkkkkkklkokkl
llllllllllllllllllll
gyglgcgcglggoggyglgg
gggggggggggggggggggg""",D,GL)
    # seat: stitched cushions
    for n,f,rows in(('seat_back','north',(3,7,11)),('seat','top',(3,6))):
        W,H=m.dim(n,f)
        for j in rows:
            for i in range(1,W-1): m.tone(n,f,i,j,2); m.tone(n,f,i,j+1,-1)
        for j in range(H): m.tone(n,f,W//2,j,1)
    for S,s in(('l',1),('r',-1)):
        f='top'; n='console_'+S
        m.art(n,'top',0,0,'''
bbbb
bkkd
bccd
bkkd
bkkd
byod
bkkd
bccd
bccd
bkkd
boyd
bkkd
dddd''',{'b':'7F848F','d':'3B3F4C','k':'262833','c':CY,'y':'FFC066','o':OR[1:]},{'c':'2A8FB0','y':'B07A34','o':'8A4A18'})
        # bird eye porthole on the head
        n='head_'+S; f='east' if s>0 else 'west'; W,H=m.dim(n[:4],f)
        # wall switches
    for f in('east','west'):
        W=m.dim('cheek',f)[0]
        i0=0
        m.art('cheek',f,0,2,"""
.kkkk.
kddwwk
kcddwk
kccddk
kcccdk
.kkkk.""",{'k':'30333F','d':CD,'w':CL,'c':'1E5C78'},{'d':'1A6480','w':'7FC8D4','c':'0C3A50'})
    # head-up display
    for f in('north','south'): m.art('hud',f,0,0,"""
kccccd
k.dc.d
kkkkkk""",{'k':'3B3F4C','c':CY,'d':CD,'.':'14323E'},{'c':'48C4D8','d':'1A6480','.':'0C3440'})
    # cockpit strip lights under the rails and floor grating
    for S,f in(('l','west'),('r','east')):
        W,H=m.dim('wall_t_'+S,f)
        for i in range(2,W-2):
            if i%6<4: P('wall_t_'+S,f,i,0,'FFC066','A86C2C')
    # wing feathers: scalloped rows on top, pale tips on the slats
    for S in 'lr':
        for n,k in(('w1',4),('w2',3)):
            W,H=m.dim(n+'_'+S,'top')
            for i in range(W):
                q=i%5 if S=='l' else (W-1-i)%5
                if n=='w1' and i in(W-1,W-2) and S=='l' or n=='w1' and i<2 and S=='r': continue
                for j in range(k+1):
                    if q==0 and j<k: P(n+'_'+S,'top',i,j,'9295A0')
                    elif q==1 and j<k-1: P(n+'_'+S,'top',i,j,'FFFBF0')
                    elif j==k and q in(2,3): pass
                    elif j==k and q in(1,4): P(n+'_'+S,'top',i,j,'A9ABAE')
                if q in(2,3): P(n+'_'+S,'top',i,k+1,'A9ABAE')
                if q in(1,4): P(n+'_'+S,'top',i,k,'BCBDBF')
        for n in('f1','f2','f3','f4','f5','f6'):
            for f in('top','bottom'):
                W,H=m.dim(n+'_'+S,f)
                for i in range(W): P(n+'_'+S,f,i,0,'BCBDBF'); P(n+'_'+S,f,i,1,'8F96A4')
                for j in range(2,H): P(n+'_'+S,f,W-1,j,'2B2E3A'); P(n+'_'+S,f,0,j,'656C7C')
    # home repairs: riveted patch plates, tape and a scuffed panel
    PT={'a':'E9E7E0','b':'BCBDBF','c':'9295A0','r':'50555F','g':'C98530','h':'E3A53A','i':'A96829','k':'834C28','w':'FFFBF0'}
    m.art('mid','west',5,8,"""
hhhhhhhi
hrggggri
hggggggi
hggghggi
hgghgggi
hrggggri
kkkkkkkk""",PT)
    m.art('wall_r','west',4,6,"""
wwwwwb
wrbbrc
wbbbbc
wrbbrc
bccccc""",PT)
    m.art('chest','east',8,4,"""
wwwwwwwb
wraaaarc
waaaaaac
waaaaaac
wraaaarc
bccccccc""",PT)
    # rescue arrow by the ladder, vents behind the head
    m.art('mid_t','east',2,0,'kkkkkkkk\nkkkkkkkk',{'k':'3D424E'})
    # claws and pads
    for n in('leg_front','leg_left','leg_right'):
        for t in('_t1','_t2','_t3'):
            for f in('east','west','top','north'):
                W,H=m.dim(n+t,f)
                if f=='north': m.rect(n+t,f,0,0,W,H,'3D424E'); continue
                for j in range(H):
                    for i in range(W):
                        d=(i if f=='east' else W-1-i if f=='west' else H-1-j)
                        if d<2: P(n+t,f,i,j,'565B66' if d else '484D59')
    # running lights along the flank
    for S,f in(('l','east'),('r','west')):
        W,H=m.dim('rear_'+S if 0 else 'wall_'+S,f)
    for f in('east','west'):
        W,H=m.dim('rear',f)
        P('rear',f,W//2,5,'FFC066','E08A30'); P('rear',f,W//2+1,5,'F08A2E','8A4A18')
        W,H=m.dim('mid',f)
    # portlights along the shoulder and a flood light in the belly
    for f in('east','west'):
        W,H=m.dim('mid',f)
        for z in(3,):
            i=(z+3) if f=='east' else W-1-(z+3)
            for q in(0,1): P('mid',f,i+q,9,'FFC066' if q==0 else 'F08A2E','E89038' if q==0 else 'A85A1C')
        W,H=m.dim('bay_side_'+('l' if f=='east' else 'r'),f)
        for q in(0,1): P('bay_side_'+('l' if f=='east' else 'r'),f,3+q,5,'FFC066','E89038')
    W,H=m.dim('belly2','bottom'); m.rect('belly2','bottom',W//2-3,H//2-3,6,6,'50555F'); m.rect('belly2','bottom',W//2-2,H//2-2,4,4,CY,'48C4D8'); m.rect('belly2','bottom',W//2-1,H//2-1,2,2,CL,'C8FFFF')
    # worn paint: small L-shaped chips on the edges that take the hits
    CH={'a':'9295A0','b':'BCBDBF','k':'626671'}
    chips=['aab\na..','aa\n.b','baa','a\nab\n','.a\naak'.replace('k','b')]
    for q,(n,f,i,j) in enumerate((('w1_l','top',3,19),('w1_r','top',5,19),('w2_l','top',5,16),('w2_r','top',1,16),('w3_l','top',4,12),('w3_r','top',2,12),('n2','top',2,1),('n1v','top',5,1),('head','top',18,7),('hump','top',3,5),('wl_l','east',1,2),('wl_r','west',8,2),('fin1','east',9,8),('tail_c','top',1,9),('pod_v_l','top',5,2),('pod_v_r','top',1,6),('hump1','top',12,4),('wall_l','east',3,2),('chest','west',12,9),('cheek','east',0,9),('rear','east',2,10),('hatch','south',1,0),('beak_up','top',1,3),('w3_l','front' if 0 else 'north',3,0))):
        m.art(n,f,i,j,chips[q%5],CH)
    # warm cabin light: the interior keeps a little of its own colour at night
    for c in m.cubes:
        if c.bone!='hull': continue
        for f in DIRS:
            U,V,W,H,PP=m.face(c,f)
            for j in range(H):
                for i in range(W):
                    x,h,z=PP(i,j)
                    if m.tex[V+j,U+i,3] and not m.glow[V+j,U+i,3] and abs(x)<=11 and 21<=h<44 and -21<=z<=-3 and (c.mat in('inner','seat') or c.name[:4] in('floo','wall','mid','mid_','hump','stic')) and f!='bottom' and not(c.name.startswith('wall') and abs(x)>11.1):
                        t=m.tex[V+j,U+i]; k=.26 if h<36 else .2
                        m.glow[V+j,U+i]=(int(t[0]*k),int(t[1]*k*.8),int(t[2]*k*.62),255)
    # lamps
    for S in 'lr':
        n='lamp_'+S; m.rect(n,'north',0,0,3,3,'FFC066','D89A40'); P(n,'north',0,0,'FFF3D0','FFE8B8'); P(n,'north',1,0,'FFF3D0','FFE8B8'); P(n,'north',2,2,'DC7526','8A4A18')
        for f in('north','east','west','south','top','bottom'):
            W,H=m.dim('rcs_f_'+S,f)
        o='east' if S=='l' else 'west'
        for n in('rcs_f_','rcs_r_'):
            for i,j in((0,1),(2,1)): P(n+S,o,i,j,'15161E'); 
            for i,j in((1,0),): m.tone(n+S,o,i,j,-2)
        P('rcs_f_'+S,'top',1,1,'15161E'); P('rcs_f_'+S,'north',1,1,'15161E')
    # wing tip lights
    for S,c,g in(('l','FFC066','F08A2E'),('r',CL,'3FC0D8')):
        n='wl2_'+S; 
        for f in('east','west'):
            for i in range(3,6): P(n,f,i,0,c,g)
        for j in range(3,6):
            for i in(0,1): P(n,'top',i,j,c,g)
    for f in DIRS:
        W,H=m.dim('ant_t',f); m.rect('ant_t',f,0,0,W,H,'FFC066','E07A28'); P('ant_t',f,0,0,'FFF3D0','FFD9A0')
        W,H=m.dim('dish_e',f); P('dish_e',f,0,0,CL,'6FE3F0')
    for n in range(1,5): m.art('vb%d'%n,'bottom',0,0,'mmmmmm\nmrrrrm\nmroorm\nmroorm\nmrrrrm\nmmmmmm',{'m':'8A8E97','r':'6E3324','o':'FFC066'},{'r':'4A1E10','o':'E08A30'})
    # dish bowl
    m.art('dish','top',0,0,"""
.llllll.
lssssssl
lsmmmmsl
lsmmmmsl
lsmmmmsl
lsmmmmsl
lssssssl
.llllll.""",{'l':'F4F1E8','s':'BCBDBF','m':'9295A0','.':''})
    # nozzles: glowing throat and hot inner walls
    for S in 'lr':
        W,H=m.dim('thr_'+S,'south')
        m.art('thr_'+S,'south',0,0,"""
oooooo
oyyyyo
oywwyo
oywwyo
oyyyyo
oooooo""",{'o':'C76521','y':'FFC066','w':'FFF3D0'},{'o':'A04812','y':'E89038','w':'FFE0A0'})
        for b,(a,g) in(('bell1','C76521 8A3C10'.split()),('bell2','91431F 5A240C'.split()),('bell3','4F2828 2C1008'.split())):
            for q,f in(('t','bottom'),('b','top'),('l','west'),('r','east')):
                n=f'{b}_{q}_{S}'; W,H=m.dim(n,f); m.rect(n,f,0,0,W,H,a,g)
        # cooling ribs outside
        for q in 'tblr':
            for f in('top','bottom','east','west'):
                n=f'bell3_{q}_{S}'; W,H=m.dim(n,f)
        # intake: dark fan
        q=['kmms','ksmm','kksm','kkks']; n4=4
        fan=[['']*8 for _ in range(8)]
        for j in range(4):
            for i in range(4):
                c=q[j][i]; fan[j][i]=c; fan[i][7-j]=c; fan[7-j][7-i]=c; fan[7-i][j]=c
        m.art('pod_'+S,'north',2,0,'\n'.join(''.join(x) for x in fan),{'k':'22242F','m':'8A8E97','s':'4B505C'})
    # hatch: frame, stripes, window, handle
    m.art('hatch','south',0,0,"""
................
.kkkkkkkkkkkkkk.
.k............k.
.k...kkkkkk...k.
.k...kddwwk...k.
.k...kcddwk...k.
.k...kkkkkk...k.
.k............k.
.k............k.
.kkkkkkkkkkkkkk.
.oohhoohhoohhoo.
.ohhoohhoohhooh.
................""",{'k':'8F9298','d':CD,'w':CL,'c':'1E5C78','o':OR[1:],'h':'343845'},{'d':'1A6480','w':'7FC8D4','c':'0C3A50'})
    # emblem on the fin: a little sparrow in flight
    bird="""
o.......o
oo.....oo
.ooo.ooo.
..ooooo..
...ooo...
...o.o..."""
    for f in('west','east'):
        W,H=m.dim('fin1',f); t=bird.strip('\n').split('\n')
        if f=='west': t=[r[::-1] for r in t]
        m.art('fin1',f,2 if f=='east' else W-11,2,'\n'.join(t),{'o':OR[1:],'k':'2B2E3A'})


FOIL="""
112223311122
122233111223
222331122233
233311222331
333112233311
311122333112
111223332112
112233311222
122331112233
223311122333""".split()
def foil(m,n,faces=DIRS,d=0):
    """crinkled gold foil: big folded facets, one tone step between neighbours, few hot creases"""
    ramp=RAMPS['gold'][0]
    for f in faces:
        W,H=m.dim(n,f); o=int(rnd(n,f)*12)
        for j in range(H):
            for i in range(W):
                k=int(FOIL[(j+o)%10][(i+o)%12])+d+{'top':-1,'bottom':2}.get(f,0)
                if (i+o)%12==(9-(j+o)%10)and (j+o)%10 in(2,3,4): k-=1
                if j==0 or i==0: k-=1
                if j==H-1 or i==W-1: k+=1
                m.put(n,f,i,j,'%02X%02X%02X'%ramp[max(0,min(8,k))])
def solar(m,n,f,cw=4,ch=4,frame='CFCEC9',g=None):
    W,H=m.dim(n,f)
    for j in range(H):
        for i in range(W):
            if i in(0,W-1) or j in(0,H-1): m.put(n,f,i,j,'F4F1E8' if j==0 or i==0 else 'A9ABAE'); continue
            a,b=(i-1)%cw,(j-1)%ch; cx,cy=(i-1)//cw,(j-1)//ch
            if a==cw-1 or b==ch-1: c='1E2F5A'
            else:
                k=(cx+cy*2)%3; c=('2F5DA6','284A8A','2F5DA6')[k]
                if a==0 and b==0: c='5FA9DC'
                elif a+b==1: c='3F7CC4'
                elif a==cw-2 and b==ch-2: c='233C70'
            m.put(n,f,i,j,c)
def ribs(m,n,f):
    W,H=m.dim(n,f)
    for j in range(H):
        for i in range(W):
            c='E9E7E0'
            if i in(0,) or j==0: c='FFFBF0'
            elif i==W-1 or j==H-1: c='A9ABAE'
            elif i%5==0: c='9295A0'
            elif i%5==1: c='FFFBF0'
            elif j==H//2: c='F08A2E'
            elif j==H//2+1: c='BCBDBF'
            m.put(n,f,i,j,c)
def dish(m,b,t,cx,cz,h,R,cut,rim):
    B=m.box; q=R-cut
    B(b,t+'x',cx-R,cx+R,h,h+1,cz-q,cz+q); B(b,t+'z',cx-q,cx+q,h,h+1,cz-R,cz+R)
    B(b,t+'rn',cx-q,cx+q,h+1,h+1+rim,cz-R-1,cz-R); B(b,t+'rs',cx-q,cx+q,h+1,h+1+rim,cz+R,cz+R+1)
    B(b,t+'rw',cx-R-1,cx-R,h+1,h+1+rim,cz-q,cz+q); B(b,t+'re',cx+R,cx+R+1,h+1,h+1+rim,cz-q,cz+q)
    for i,(sx,sz) in enumerate(((-1,-1),(1,-1),(-1,1),(1,1))):
        xs=sorted((cx+sx*q,cx+sx*R)); zs=sorted((cz+sz*q,cz+sz*R)); B(b,t+'c%d'%i,*xs,h+1,h+1+rim,*zs)
def bowl(m,t,cx,cz,R,cut):
    for n in(t+'x',t+'z'):
        W,H=m.dim(n,'top'); PP=m.face(m.by[n],'top')[4]
        for j in range(H):
            for i in range(W):
                x,_,z=PP(i,j); dx,dz=x-cx,z-cz; a=max(abs(dx),abs(dz),(abs(dx)+abs(dz))*.72); sh=(dx-dz)
                if a<R*.3: c='7C8088'
                elif a<R*.68: c='A9ABAE' if sh<0 else 'BCBDBF'
                else: c='9295A0' if sh<-R*.35 else ('E9E7E0' if sh>R*.5 else 'CFCEC9')
                m.put(n,'top',i,j,c)
def plain(m):
    def zone(c,f,p): return c.mat,0,True
    m.zone=zone
def dishpaint(m,n,W=None):
    pass

def probe():
    m=Model('probe',128,128); B=m.box; plain(m); P=m.put
    m.bone('hull',None,(0,14,0)); m.bone('panel_left','hull',(5,14,0),(0,0,-8)); m.bone('panel_right','hull',(-5,14,0),(0,0,8))
    m.bone('dish','hull',(0,21,1),(36,0,0)); m.bone('boom','hull',(3,18,5),(30,38,0)); m.bone('antenna','hull',(-3,19,3),(-12,0,-14)); m.bone('flame_main','hull',(0,2,0))
    B('hull','bus',-5,5,9,19,-4,4,'gold'); B('hull','bus_z',-4,4,8,18,-5,5,'gold'); B('hull','deck',-4,4,19,20,-4,4,'white'); B('hull','collar',-3,3,6,8,-3,3,'metal')
    for S,s in(('l',1),('r',-1)): B('hull','band_'+S,*((4,5) if s>0 else(-5,-4)),7,9,-4,4,'white'); 
    B('hull','cam',-2,2,11,15,-7,-5,'white'); B('hull','lens',-1,1,12,14,-8,-7,'dark'); B('hull','box',-3,0,16,18,-7,-5,'white'); B('hull','tank_l',5,7,9,13,-2,2,'white'); B('hull','tank_r',-7,-5,9,13,-2,2,'white'); B('hull','box2',1,4,8,11,-6,-5,'dark')
    B('hull','back',-3,3,10,16,5,6,'white')
    B('hull','bell1',-2,2,4,6,-2,2,'dark')
    for n,a in(('n',(-2,2,2,4,-3,-2)),('s',(-2,2,2,4,2,3)),('w',(-3,-2,2,4,-3,3)),('e',(2,3,2,4,-3,3))): B('hull','bell_'+n,*a,'metal')
    B('dish','neck',-1,1,20,22,0,2,'dark'); B('dish','d0',-2,2,22,23,-1,3,'metal'); dish(m,'dish','d',0,1,23,5,2,1)
    B('dish','feed',0,1,24,28,1,2,'metal'); B('dish','horn',-1,1,28,29,0,2,'orange')
    for S,s in(('l',1),('r',-1)):
        b='panel_left' if s>0 else 'panel_right'; X=lambda a,c:(a,c) if s>0 else(-c,-a)
        B(b,'arm_'+S,*X(5,8),13,15,-1,1,'metal'); B(b,'pan_'+S,*X(7,20),14,15,-5,4,'solar'); B(b,'tip_'+S,*X(20,21),14,15,-1,1,'orange')
    B('boom','b0',2,4,17,19,5,7,'dark'); B('boom','b1',3,4,18,19,7,16,'metal'); B('boom','b2',2,5,17,20,16,18,'orange'); B('boom','b3',3,4,18,19,18,20,'metal')
    B('antenna','a0',-4,-2,19,20,2,4,'dark'); B('antenna','a1',-3,-2,20,28,3,4,'metal'); B('antenna','a2',-3,-2,28,29,3,4,'orange')
    for n,sx,sz in(('fl',1,-1),('fr',-1,-1),('bl',1,1),('br',-1,1)):
        b='leg_'+n; m.bone(b,'hull',(sx*4,9,sz*4),(24*sz,0,-24*sx)); x=sorted((sx*4,sx*3)); z=sorted((sz*4,sz*3))
        B(b,n+'_a',*x,3,10,*z,'metal',base=-1); X=(x[0]-1 if sx>0 else x[0],x[1]if sx>0 else x[1]+1); Z=(z[0]-1 if sz>0 else z[0],z[1] if sz>0 else z[1]+1)
        B(b,n+'_b',*X,5,7,*Z,'orange'); B(b,n+'_c',*x,-2,3,*z,'metal',base=1); B(b,n+'_d',X[0],X[1],-3,-2,Z[0],Z[1],'dark')
    m.layout(); m.paint()
    foil(m,'bus'); foil(m,'bus_z')
    for S in 'lr':
        solar(m,'pan_'+S,'top',4,4); ribs(m,'pan_'+S,'bottom')
        for f in('north','south','east','west'):
            W,H=m.dim('pan_'+S,f); m.rect('pan_'+S,f,0,0,W,H,'BCBDBF')
    m.art('cam','north',0,0,"wwwb\nwkkb\nwkkb\nbbbb",{'w':'FFFBF0','b':'A9ABAE','k':'2B2E3A'})
    m.art('lens','north',0,0,"ac\ncd",{'a':CL,'c':CY,'d':CD},{'a':'9FF0F4','c':'48C4D8','d':'1A6480'})
    for f in('east','west','top','bottom'): m.rect('lens',f,0,0,2,2,'343845')
    m.art('box','north',0,0,"wkb\nbkc",{'w':'FFFBF0','b':'BCBDBF','c':'9295A0','k':'2B2E3A'})
    for S,f in(('l','east'),('r','west')): m.art('tank_'+S,f,0,0,'wwwb\nwbbb\noooo\nbbbc',{'w':'F4F1E8','b':'CFCEC9','c':'9295A0','o':'F08A2E'})
    m.art('box2','north',0,0,"kkk\nkck\nkok",{'k':'3D424E','c':CY,'o':'FFC066'},{'c':'48C4D8','o':'C98A3A'})
    m.art('back','south',0,0,"wwwwwb\nwkkkkb\nwbbbbb\nwkkkkb\nwbbbbb\nbbbbbc",{'w':'F4F1E8','b':'CFCEC9','k':'50555F','c':'9295A0'})
    bowl(m,'d',0,1,5,2)
    for f in('north','south','east','west','top'): W,H=m.dim('horn',f); m.rect('horn',f,0,0,W,H,'F8A545','7A4414')
    for n in('a2',):
        for f in DIRS: P(n,f,0,0,'FFC066','E08A30')
    m.art('bell1','bottom',0,0,"oooo\noyyo\noyyo\noooo",{'o':'C76521','y':'FFC066'},{'o':'8A3C10','y':'E89038'})
    for n,f in(('n','south'),('s','north'),('w','east'),('e','west')): W,H=m.dim('bell_'+n,f); m.rect('bell_'+n,f,0,0,W,H,'91431F','5A240C')
    fixground(m,('leg_fl','leg_fr','leg_bl','leg_br')); m.save()

def satellite():
    m=Model('satellite',256,128); B=m.box; plain(m); P=m.put
    m.bone('hull',None,(0,20,0))
    for S,s in(('left',1),('right',-1)):
        m.bone('panel_'+S,'hull',(s*8,22,0),(-32,0,0)); m.bone('panel_%s_2'%S,'panel_'+S,(s*26,22,0)); m.bone('panel_%s_3'%S,'panel_%s_2'%S,(s*41,22,0))
    m.bone('dish','hull',(0,33,-1),(38,0,0)); m.bone('antenna','hull',(5,32,5),(-10,0,12)); m.bone('light_a','hull',(-5,33,5)); m.bone('light_b','hull',(5,8,-5)); m.bone('flame_main','hull',(0,3,0))
    B('hull','low',-7,7,10,22,-7,7,'gold'); B('hull','low_v',-6,6,9,21,-8,8,'gold'); B('hull','low_h',-8,8,11,20,-6,6,'gold')
    B('hull','belt',-8,8,22,24,-8,8,'white'); B('hull','up',-6,6,24,31,-6,6,'white'); B('hull','up_v',-7,7,24,30,-5,5,'white'); B('hull','cap',-5,5,31,32,-5,5,'crown')
    B('hull','rad_l',7,8,24,30,-4,4,'metal'); B('hull','rad_r',-8,-7,24,30,-4,4,'metal')
    B('hull','base',-5,5,7,9,-5,5,'dark'); B('hull','bell1',-2,2,5,7,-2,2,'dark')
    for n,a in(('n',(-2,2,3,5,-3,-2)),('s',(-2,2,3,5,2,3)),('w',(-3,-2,3,5,-3,3)),('e',(2,3,3,5,-3,3))): B('hull','bell_'+n,*a,'metal')
    B('hull','eye',-3,3,25,30,-9,-6,'dark'); B('hull','eye_r',-4,4,26,29,-8,-6,'dark'); B('hull','cont',-4,3,12,17,-9,-8,'white'); B('hull','cont2',-4,4,12,19,8,9,'white')
    for i,(x,z) in enumerate(((6,-8),(6,6),(-8,-8),(-8,6))): B('hull','rcs%d'%i,x,x+2,7,10,z,z+2,'dark')
    B('dish','neck',-1,1,32,35,-2,0,'dark'); B('dish','d0',-3,3,35,36,-4,2,'metal'); dish(m,'dish','d',0,-1,36,7,3,2)
    B('dish','feed',-1,0,37,43,-1,0,'metal'); B('dish','horn',-2,1,43,45,-2,1,'orange')
    B('antenna','a0',4,6,31,33,4,6,'dark'); B('antenna','a1',5,6,33,43,5,6,'metal'); B('antenna','a2',4,7,40,41,5,6,'metal'); B('antenna','a3',3,8,37,38,5,6,'metal')
    B('light_a','la0',-6,-4,32,33,4,6,'dark'); B('light_a','la',-6,-4,33,35,4,6,'orange'); B('light_b','lb',4,6,6,8,-6,-4,'inner')
    for S,s in(('left',1),('right',-1)):
        X=lambda a,c:(a,c) if s>0 else(-c,-a); b='panel_'+S; t=S[0]
        B(b,'arm_'+t,*X(8,12),21,23,-1,1,'metal'); B(b,'yoke_'+t,*X(11,12),16,28,-1,0,'metal'); B(b,'p1_'+t,*X(12,26),15,29,-1,0,'solar')
        B(b+'_2','h2_'+t,*X(26,27),18,26,-1,1,'dark'); B(b+'_2','p2_'+t,*X(27,41),15,29,-1,0,'solar')
        B(b+'_3','h3_'+t,*X(41,42),18,26,-1,1,'dark'); B(b+'_3','p3_'+t,*X(42,56),15,29,-1,0,'solar'); B(b+'_3','tp_'+t,*X(56,57),20,24,-1,0,'orange')
    m.layout(); m.paint()
    for n in('low','low_v','low_h'): foil(m,n)
    for t in 'lr':
        for k in '123':
            n='p%s_%s'%(k,t); solar(m,n,'north',4,4); ribs(m,n,'south')
            for f in('top','bottom','east','west'): W,H=m.dim(n,f); m.rect(n,f,0,0,W,H,'E9E7E0' if f=='top' else 'A9ABAE')
        f='east' if t=='l' else 'west'
        for j in range(6):
            for i in range(8): P('rad_'+t,f,i,j,('DCDAD5','7C8088')[j%2] if 0<i<7 else 'BCBDBF')
    # belt: orange stripe with rivets
    for f in('north','south','east','west'):
        W,H=m.dim('belt',f)
        for i in range(W): P('belt',f,i,0,'F8A545' if i else 'FFC066'); P('belt',f,i,1,'C76521' if i%4 else '6E3324')
    m.art('eye','north',0,0,"kkkkkk\nkcwwck\nkwccdk\nkcddbk\nkkkkkk",{'k':'343845','c':CY,'w':CL,'d':CD,'b':'1E5C78'},{'c':'48C4D8','w':'9FF0F4','d':'1A6480','b':'0C3A50'})
    m.art('cont','north',0,0,"wwwwwww\nwkkwcow\nwkkwbbb\nwbbwkkk\nbbbbbbb",{'w':'F4F1E8','k':'50555F','b':'BCBDBF','c':CY,'o':'FFC066'},{'c':'48C4D8','o':'C98A3A'})
    m.art('cont2','south',0,0,"wwwwwwwb\nwooooowb\nwoddddwb\nwwwwwwwb\nwkkkkkkb\nwwwwwwwb\nbbbbbbbb",{'w':'F4F1E8','k':'50555F','b':'BCBDBF','o':'F08A2E','d':'C76521'})
    for f in('north','south','east','west'):
        W,H=m.dim('up',f)
        for i in(1,W-2):
            for j in(1,H-2): P('up',f,i,j,'7C8088'); P('up',f,i,j-1,'FFFBF0')
    bowl(m,'d',0,-1,7,3)
    for f in('north','south','east','west','top'): W,H=m.dim('horn',f); m.rect('horn',f,0,0,W,H,'F08A2E','5A300C'); P('horn',f,0,0,'FFC066','8A5018')
    for f in DIRS: m.art('la',f,0,0,"wy\nyo",{'w':'FFF3D0','y':'FFC066','o':'F08A2E'},{'w':'FFE8B8','y':'F0A040','o':'C06018'}); m.art('lb',f,0,0,"wc\ncd",{'w':CL,'c':CY,'d':CD},{'w':'C8FFFF','c':'48C4D8','d':'1A6480'})
    m.art('bell1','bottom',0,0,"oooo\noyyo\noyyo\noooo",{'o':'91431F','y':'C76521'},{'o':'5A240C','y':'A04812'})
    for n,f in(('n','south'),('s','north'),('w','east'),('e','west')): W,H=m.dim('bell_'+n,f); m.rect('bell_'+n,f,0,0,W,H,'5F646F')
    m.save()

if __name__=='__main__':
    W=sys.argv[1:] or ['ship_pardal','probe','satellite']
    for i in W: {'ship_pardal':ship,'probe':lambda:probe(),'satellite':lambda:satellite()}[i]()
