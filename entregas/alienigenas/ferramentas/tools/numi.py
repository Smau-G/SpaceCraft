"""numi.py : shared kit of the Numi traders. Four soft legs, little trunk, layers of woven cloth, lanterns on an arch."""
from bicho import *
PAL=dict(zip('abcde',('#2B3544','#435368','#5F758A','#8398A6','#B2C2C4')))
PAL.update(zip('fghij',('#552022','#82352D','#AE5239','#D07A50','#EBA878')))
PAL.update(zip('klmno',('#5E3818','#96621E','#CC9430','#EBBE54','#FBE29A')))
PAL.update(zip('pqrst',('#1B1E42','#2B3568','#435894','#6C88C0','#A4BEE0')))
PAL.update(zip('uvwxy',('#6E5A46','#A48C68','#D0BA90','#EADBB6','#FCF4DC')))
PAL.update(zip('ABCDE',('#2E1C14','#54341F','#7C522E','#A67642','#CBA066')))
PAL.update(zip('1234',('#B0561C','#F09A34','#FFD466','#FFF8D4')))
PAL.update(zip('FGHI',('#1F4438','#33705A','#56A07C','#92CCA0'))); PAL.update(z='#141018',W='#FFFFFF')
SK,RED,GOLD,IND,CRM,WOOD,GRN='abcde','fghij','klmno','pqrst','uvwxy','ABCDE','FGHI'
def new(id,w=128,h=128): 
    m=Model(id,w,h,dict(PAL),[SK,RED,GOLD,IND,CRM,WOOD,GRN,'1234']); m.g={'1':'#5C2A0A','2':'#C87020','3':'#FFC04C','4':'#FFECA8'}; return m
def cloth(c,ramp,lv=2,seed=0,bands={},hem=None,ks='FBRL'):
    """woven cloth: soft vertical folds, woven bands that run round the corners, a hem"""
    r=random.Random(seed); n=len(ramp)-1; w,h,d=c.s; G=lambda v:ramp[max(0,min(n,v))]
    off={'F':0,'L':w,'B':w+d,'R':2*w+d}; per=2*(w+d); fold=[0]*per; x=r.randrange(4)
    while x<per: fold[x]=-1; fold[(x+1)%per]=fold[(x+1)%per] or 1; x+=r.choice((3,4,5))
    for k in 'FBRL':
        f=c.faces[k]
        for y in range(h):
            for X in range(f.w):
                p=(off[k]+X)%per; v=lv+(fold[p] if y>0 else 1)
                if y>=h-1 and hem is None: v-=1
                ch=G(v)
                if y in bands:
                    b=bands[y][p%len(bands[y])]
                    if b!='.': ch=b
                    R=next((q for q in (RED,GOLD,IND,CRM,GRN) if b in q),None)
                    if R and fold[p]<0: ch=R[max(0,R.index(b)-1)]
                f.set(X,y,ch)
        if hem: 
            for X in range(f.w): f.set(X,h-1,hem[(off[k]+X)%len(hem)])
    t=c.T; 
    for y in range(t.h):
        for X in range(t.w): t.set(X,y,G(lv+1 if (X*3+y*5+seed)%11 else lv+2))
    for y in range(t.h): 
        if y%5==2: [t.set(X,y,G(lv)) for X in range(t.w)]
    c.D.rect(0,0,99,99,G(0)); return c
def fringe(m,bone,x,y,z,w,cols,axis='x',L=2):
    """threads hanging from a hem, one painted sheet"""
    c=m.cube(bone,(x,y,z),(w,L,0) if axis=='x' else (0,L,w)); f=c.F if axis=='x' else c.R
    for X in range(w):
        for yy in range(L):
            if X%2==0 or (yy==0): f.set(X,yy,cols[(X//2)%len(cols)])
    return c
def wood(c,lv=2,seed=0):
    r=random.Random(seed); c.each(lambda X,Y,Z,k:WOOD[max(0,min(4,lv+(1 if k=='T' else -1 if k=='D' else 0)+(1 if (X+Y*2+Z+seed)%7==0 else -1 if (X*2+Y+Z)%9==4 else 0)))]); return c
def skin(c,lv=2,seed=0): return c.fill(SK,lv,seed,dens=.08,ln=(2,3),rim=False,low=0)
def lantern(m,name,parent,pv,ramp=GOLD,size=3,drop=2,rot=(0,0,0)):
    m.bone(name,pv,rot,parent); s=size; q=s+1
    r=m.cube(name,(-.5,0,-.5),(1,drop,1)); r.each(lambda X,Y,Z,k:'B' if Y%2 else 'C')
    cap=m.cube(name,(-q/2,drop,-q/2),(q,1,q)); cap.each(lambda X,Y,Z,k:ramp[3] if k=='T' else ramp[2] if (X+Z)%3 else ramp[1])
    g=m.cube(name,(-s/2,drop+1,-s/2),(s,s+1,s))
    for k in 'FBRL':
        for y in range(s+1):
            for x in range(s): g.faces[k].set(x,y,'4' if x==s//2 and y in(1,2) else '3' if 0<y<s and True else '2')
        g.faces[k].set(0,0,'1'); g.faces[k].set(s-1,s,'1')
    g.D.rect(0,0,s,s,'2'); g.T.rect(0,0,s,s,'1')
    b=m.cube(name,(-q/2,drop+s+2,-q/2),(q,1,q)); b.each(lambda X,Y,Z,k:ramp[2] if k=='T' else ramp[1] if (X+Z)%2 else ramp[0])
    t=m.cube(name,(-.5,drop+s+3,-.5),(1,2,1)); t.each(lambda X,Y,Z,k:RED[3] if Y==0 else RED[2])
def head(m,parent,pv,rot,hood,seed=0,tall=2,trunk=3,band=None):
    """deep hood with a shy face in its shade: four round eyes, a short soft trunk"""
    m.bone('head',pv,rot,parent)
    H=cloth(m.cube('head',(-4,-7,-4),(8,8,8)),hood,2,seed,{6:band or '.'}); F=H.F
    F.stamp(0,0,'\n'.join([hood[3]*8,hood[3]+hood[2]*6+hood[1],hood[3]+'zzzzzz'+hood[1],hood[3]+'z'*6+hood[1],hood[2]+'zabbaz'+hood[1],hood[2]+'abccba'+hood[1],hood[2]+'abccba'+hood[1],hood[1]*8]))
    f=skin(m.cube('head',(-3,-5,-4.6),(6,6,1)),2,seed+1)
    f.F.stamp(0,0,'bccccb\nWzccWz\nzzddzz\ncddddc\nzcddzc\nbcddcb'); f.T.rect(0,0,6,1,'z')
    br=cloth(m.cube('head',(-4.5,-8,-5.5),(9,2,6)),hood,3,seed+2,{1:band or '.'})
    m.bone('hood_tip',(0,-7,2),(38,0,0),'head'); c=cloth(m.cube('hood_tip',(-2.5,-3,-2),(5,4,4)),hood,2,seed+3)
    m.bone('hood_tip_2',(0,-3,0),(34,0,0),'hood_tip'); c=cloth(m.cube('hood_tip_2',(-1.5,-tall,-1.5),(3,tall+1,3)),hood,1,seed+4)
    p=m.cube('hood_tip_2',(-1,-tall-2,-1),(2,2,2)); p.each(lambda X,Y,Z,k:GOLD[3] if k=='T' or X+Y==0 else GOLD[2])
    par='head'; pv=(0,-1,-4.5)
    for i in range(trunk):
        w=3 if i<trunk-1 else 2; n=f'trunk_{i+1}'; m.bone(n,pv,((-38,-14,-26)[i%3],0,0),par); t=skin(m.cube(n,(-w/2,-.5,-1.5),(w,3,w)),3 if i%2==0 else 2,seed+5+i); t.F.rect(0,2,w,1,'b')
        if i==trunk-1: t.D.rect(0,0,2,2,'z')
        par,pv=n,(0,2.3,0)
    for s,sx in (('right',-1),('left',1)):   # soft ears under the hood edge
        m.bone('ear_'+s,(sx*4,-3,-1),(0,0,sx*-22),'head'); e=skin(m.cube('ear_'+s,(-.5,0,-1.5),(1,5,3)),2,seed+9); e.faces['R' if sx<0 else 'L'].stamp(1,1,'d\nd\nc'); 
def legs(m,parent,xs,y,zs,w,L,wrap,seed=0):
    sh={}
    for nm,z,pose in (('front',zs[0],(-10,8)),('back',zs[1],(12,-6))):
        for (s,sx),a in zip((('right',-1),('left',1)),pose):
            b=f'leg_{nm}_{s}'; k=dict(mirror=sx>0); m.bone(b,(sx*xs,y,z),(a,0,0),parent); h=L//2
            u=m.cube(b,(-w/2,-1,-w/2),(w,h+1,w),share=sh.get('u'),**k); m.bone(b+'_lower',(0,h,0),(-a*.6,0,0),b); l=m.cube(b+'_lower',(-w/2,0,-w/2),(w,L-h,w),share=sh.get('l'),**k)
            t=m.cube(b+'_lower',(-w/2-.5,L-h-2,-w/2-1),(w+1,2,w+1),share=sh.get('t'),**k)
            if not sh:
                sh=dict(u=u,l=l,t=t); skin(u,2,seed+1); cloth(l,wrap,2,seed+2,{1:CRM[2]+CRM[3],3:CRM[2]}); skin(t,1,seed+3); [t.F.set(x,1,'e') for x in range(0,w+1,2)]
def arms(m,parent,x,y,z,sleeve,poses,seed=0,L=7,w=3):
    Q={}
    for s,sx in (('right',-1),('left',1)):
        a=poses[sx>0]; k=dict(mirror=sx>0); m.bone('arm_'+s,(sx*x,y,z),(a[0],0,sx*a[2]),parent); u=m.cube('arm_'+s,(-w/2,-1,-w/2),(w,L-2,w),share=Q.get('u'),**k)
        m.bone('forearm_'+s,(0,L-3.5,0),(a[1],0,0),'arm_'+s); f=m.cube('forearm_'+s,(-w/2-.5,-.5,-w/2-.5),(w+1,4,w+1),share=Q.get('f'),**k)
        m.bone('hand_'+s,(0,3.2,0),(0,0,0),'forearm_'+s); h=m.cube('hand_'+s,(-1,0,-1),(2,2,2),share=Q.get('h'),**k)
        if sx<0: Q=dict(u=u,f=f,h=h); cloth(u,sleeve,2,seed); cloth(f,sleeve,3,seed+1,{2:GOLD[3]+GOLD[2]},hem=CRM[3]+CRM[2]); f.D.rect(1,1,w-1,w-1,'z'); skin(h,3,seed+2)
def box(c,seed=0,lid=RED):
    """travel chest: planks, corner irons, a painted lid line"""
    w,h,d=c.s; wood(c,2,seed)
    for k in 'FBRL':
        f=c.faces[k]; [f.rect(0,y,f.w,1,'B') for y in range(3,h,3)]; f.rect(0,0,1,h,'D'); f.rect(f.w-1,0,1,h,'B'); f.rect(0,0,f.w,1,lid[3]); f.rect(0,1,f.w,1,lid[2]); f.set(0,h-1,GOLD[2]); f.set(f.w-1,h-1,GOLD[1]); f.set(0,0,GOLD[4]); f.set(f.w-1,0,GOLD[2])
    c.T.rect(0,0,w,d,lid[3]); c.T.rect(1,1,w-2,d-2,lid[2]); 
    if w>5 and d>5: c.T.rect(2,2,w-4,d-4,lid[3])
    return c
def roll(c,ramp,seed=0,ax='x'):
    """rolled rug: spiral at the ends, stripes along"""
    ends='RL' if ax=='x' else 'FB'
    c.each(lambda X,Y,Z,k: ramp[max(0,min(4,2+(1 if k=='T' else -1 if k=='D' else 0)))] if ((X if ax=='x' else Z)//2)%3 else (CRM[3] if k!='D' else CRM[1]))
    for k in ends:
        f=c.faces[k]; f.rect(0,0,9,9,ramp[1]); f.rect(1,1,f.w-2,f.h-2,CRM[2]); 
        if f.w>4: f.rect(2,2,f.w-4,f.h-4,ramp[2])
    return c
def pot(m,bone,at,s=4,ramp=RED):
    x,y,z=at; b=m.cube(bone,(x-s/2,y-s,z-s/2),(s,s,s)); n=m.cube(bone,(x-s/2+1,y-s-1,z-s/2+1),(s-2,1,s-2)); 
    b.each(lambda X,Y,Z,k:ramp[3] if Y==0 or k=='T' else CRM[3] if Y==1 and (X+Z)%2 else ramp[1] if Y==s-1 else ramp[2]); n.each(lambda X,Y,Z,k:ramp[4] if k!='T' else 'z')
