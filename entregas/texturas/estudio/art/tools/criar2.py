"""the other thirteen machines"""
from criar import *
from criar1 import fire
def nm(i,on): return i+('_on' if on else '')
def lamp(m,x,y,z,on,mat='br'):
    a=plate(m.b(x,y,z,2,2,1),mat); a.F.stamp(0,0,T('rd',4 if on else 1)*2+'\n'+T('rd',3 if on else 0)*2)
def backport(m,mat='an',y=2,z=10,h=12,d=6,x=2,w=12):
    """body that carries Create's shaft hole in the middle of the back, the shaft itself is drawn by the code"""
    c=m.b(x,y,z,w,h,d); casing(c,mat); cx=8-x-3; cy=y+h-8-3; f=c.B; fx=w-cx-6
    for j in range(-1,7):
        for i in range(-1,7):
            e=min(i+1,j+1,6-i,6-j); f.set(fx+i,cy+j,T('gr' if mat!='br' else 'ir',(1.6 if mat!='br' else 3)+(i==-1 or j==6)*1) if e==0 else T('bk',0))
    return c
def solar_panel(on=False):
    m=K('solar_panel'); b=m.b(1,0,1,14,4,14); casing(b,'an',t=1); [plate(m.b(x,0,z,3,4,3),'ir') for x in(0,13) for z in(0,13)]
    t=m.b(0,4,0,16,2,16); plate(t,'br'); f=t.T; rim(f,'br',rnd(t,'T'),1)
    for y in range(1,15):
        for x in range(1,15):
            i,j=(x-1)%7,(y-1)%7
            f.set(x,y,T('st',2.6) if 0 else T('ir',2.4) if i==6 or j==6 else T('bl',2.2+(6-i-j)*.28+((x*3+y*5)%7==0)*.8) if i not in(2,) or 0 else T('bl',3.6))
    for y in range(1,15): f.set(7,y,T('co',7)); f.set(8,y,T('co',5))
    return m
def fusion_generator(on=False):
    m=K(nm('fusion_generator',on),128); casing(m.b(0,0,0,16,4,16),'ir'); casing(m.b(1,13,1,14,3,14),'ir',t=1)
    for x in(0,13):
        for z in(0,13): p=drum(m.b(x,4,z,3,9,3),'br',(0,),lv=5.2)
    # copper coils: a square ring wound in slices round the core
    for a in((3,6,1,10,5,3),(3,6,12,10,5,3),(1,6,3,3,5,10),(12,6,3,3,5,10)):
        c=m.b(*a); plate(c,'co',bev=False); L=a[3]>a[5]
        for k in'FBRLTD':
            f=c.faces[k]; al=(k in'FBTD') if L else (k in 'RL'); 
            for x in range(f.w):
                for y in range(f.h):
                    t=(x if (k in'FB' and L) or (k in'RL' and not L) or (k in 'TD' and L) else y); e=min(y,f.h-1-y) if k in'FBRL' else 1
                    f.set(x,y,T('co',(8.4 if t%3==0 else 6.4 if t%3==1 else 3)-(e==0)*1.4+(k=='T')*1))
    g=m.b(5,5,5,6,7,6); g.glow=on
    for k in'FBRLTD':
        f=g.faces[k]; [f.set(x,y,(T('fi',5.4-math.hypot(x-2.5,y-3)*1.1) if on else T('bl',1+(x+y)%3*.4))) for x in range(f.w) for y in range(f.h)]
    d=m.b(4,16,4,8,2,8); plate(d,'br'); dark(d.T,2,2,4,4,ring='ir'); lamp(m,7,1,-1,on)
    return m
def battery_bank(lv=0):
    m=K(f'battery_bank_{lv}',128); casing(m.b(0,0,6,16,16,10),'an'); casing(m.b(0,0,0,16,3,6),'an',t=1); casing(m.b(0,13,0,16,3,6),'an',t=1)
    for i,x in enumerate((1,5,9,13)):
        x-= (0 if i<2 else 0); w=3 if i in(0,1,2) else 2; c=drum(m.b(x if i<3 else 12.9 if 0 else 13,3,2,w,9,3),'co',(1,),lv=7); k=plate(m.b(x+(1 if w==3 else 0),12,3,1,1,1),'br')
        full=i<lv; f=c.F
        for y in range(4,8): f.set(1 if w==3 else 0,y,T('fi',4.4-(y-4)*.5) if full else T('bk',2))
    plate(m.b(0,3,0,1,10,2),'an'); plate(m.b(15,3,0,1,10,2),'an'); b=plate(m.b(3,16,8,3,2,3),'st'); b=plate(m.b(10,16,8,3,2,3),'co')
    return m
def arc_furnace(on=False):
    m=K(nm('arc_furnace',on),128); casing(m.b(0,0,0,16,4,16),'an'); 
    for a in((2,4,2,12,7,2),(2,4,12,12,7,2),(2,4,4,2,7,8),(12,4,4,2,7,8)): plate(m.b(*a),'ir')
    bt=m.b(4,8,4,8,1,8); bt.glow=on; [bt.T.set(x,y,(T('fi',3.2+((x*3+y*5+x*y)%5-2)*.7) if on else T('ir',1+(x*y%4==0)))) for x in range(8) for y in range(8)]
    ps=drum(m.b(0,4,6,2,14,4),'an',(0,),lv=8); ps=drum(m.b(14,4,6,2,14,4),'an',(0,),lv=8); a=m.b(0,18,5,16,3,6); casing(a,'br',t=1); [rim(a.faces[k],'br',rnd(a,k),1) for k in'FB']; [a.faces[k].set(x,1,T('dw',3+(x%3))) for k in'FB' for x in range(1,15)]
    for x in(5,9): r=rod(m.b(x,9,7,2,9,2),'gr',3); plate(m.b(x-.0,16,7,2,2,2),'co') if 0 else None; [r.faces[k].rect(0,6,2,3,T('fi',2 if on else 0) if on else T('ir',1)) for k in'FBRL']; r.F.set(0,8,T('fi',5) if on else T('ir',2))
    sp=plate(m.b(6,8,0,4,3,2),'ir'); dark(sp.T,1,0,2,2); lamp(m,7,1,-1,on)
    return m
def tower(m,x,y,z,w,h,bands=(0,),lv=None): return drum(m.b(x,y,z,w,h,w),'co',bands,lv=lv)
def refinery(on=False):
    m=K(nm('refinery',on),128); casing(m.b(0,0,0,16,3,16),'an',t=1); backport(m,'an',3,10,11,6)
    a=tower(m,1,3,1,8,15,(0,7)); c=tower(m,3,18,3,4,2,(0,),6.6); b=tower(m,10,3,3,5,8,(0,)); plate(m.b(9,8,5,1,2,2),'an'); 
    p=drum(m.b(11.0 if 0 else 11,11,4,3,4,3),'co',(0,),lv=6.6); drum(m.b(9,13,4,5,2,3) if 0 else m.b(9,13,4,2,2,3),'co',(),lv=6.6)
    window(a.F,2,8,4,6,lambda i,j,w,h:T('fi',1.6+(j==0)*1.4) if on or j>1 else T('bk',2))
    g=plate(m.b(11,5,2,3,3,1),'br'); g.F.stamp(0,0,T('st',6)*3+'\n'+T('st',6)+T('rd',2)+T('st',5)+'\n'+T('br',5)*3); lamp(m,13,0.5 if 0 else 1,-1,on)
    return m
def refinery_spin(): return None
def ice_melter(on=False):
    m=K(nm('ice_melter',on),128); casing(m.b(0,0,0,16,3,16),'an',t=1); backport(m,'an',3,11,11,5)
    # burner tray, then the copper pan holding ice
    t=m.b(3,3,2,10,3,8); plate(t,'ir'); f=t.F; [f.set(x,1,T('fi',2+(x%3)) if on else T('bk',1)) for x in range(1,9)]; [[t.faces[k].set(x,1,T('fi',2+(x%3)) if on else T('bk',1)) for x in range(1,7)] for k in'RL']
    for a in((1,6,0,14,8,2),(1,6,9,14,8,2),(1,6,2,2,8,7),(13,6,2,2,8,7)): c=m.b(*a); drum(c,'co',(0,)) if a[3]==14 else drum(c,'co',(0,))
    w=m.b(3,10,2,10,1,7); [w.T.set(x,y,T('wa',2.4+((x+y*2)%5==0)*1.4)) for x in range(10) for y in range(7)]; w.D.rect(0,0,10,7,T('co',3))
    for x,y,z,a,b_,c_ in((4,11,3,4,3,3),(8,11,5,4,4,4)) if not on else ((5,11,3,3,1,3),(8,11,5,3,2,3)):
        i=m.b(x,y,z,a,b_,c_); [i.faces[k].set(u,v,T('gl',3.2-(v*.5)-(u==i.faces[k].w-1)+(k=='T')*.8)) for k in'FBRLTD' for u in range(i.faces[k].w) for v in range(i.faces[k].h)]
    s=plate(m.b(6,2,-1,4,3,2),'br'); dark(s.F,1,1,2,1); return m
def plant(m,x,z,h,s):
    for a in(45,-45):
        n=f'pl{x}{z}{a}'; m.bone(n,(x-8,24-6,z-8),(0,a,0),None); c=m.cube(n,(-3,-h,0),(6,h,0)); r=random.Random(s)
        for y in range(h):
            for i in range(6):
                d=abs(i-2.5); lim=[.6,1.6,2.6,2.6,1.6,2.6,1.6,.6][min(7,int(y*8/h))]; ch=T('gn',3.4-y*2.6/h+(r.random()-.5)*1.6) if d<=lim and r.random()<.86 or d<.6 else '.'
                c.F.set(i,y,ch); c.B.set(5-i,y,ch)
def hydroponic_bay(on=False):
    m=K(nm('hydroponic_bay',on),128); t=m.b(0,0,0,16,6,16); casing(t,'an'); f=t.T
    for x in range(2,14):
        for y in range(2,14): f.set(x,y,T('dw',2.4+((x*5+y*3)%4)*.8) if x%4 else T('wa',1.6))
    [plate(m.b(x,6,z,1,8,1),'br',lv=4.6) for x in(0,15) for z in(0,15)]; tp=m.b(0,14,0,16,2,16); plate(tp,'br'); f=tp.T; rim(f,'br',rnd(tp,'T'),2); planks(f,'ir',rnd(tp,'T'),2,2,12,12,False,5,.8); f=tp.D; 
    for x in range(3,13,3): [f.rect(x,2,2,12,T('fi',5 if on else 0) if on else T('gl',1))]
    for a,k in(((1,6,0,14,8,0),'F'),((0,6,1,0,8,14),'R'),((16,6,1,0,8,14),'L')):
        g=m.b(*a)
        for q in g.faces:
            f=g.faces[q]
            if f.w>2 and f.h>2: window(f,0,0,14,8); [f.set(x,y,T('gl',3)) for x,y in((3,3),(4,2),(10,5),(11,4))]
    for i,(x,z) in enumerate(((4,4),(11,4),(7.5 if 0 else 8,8),(4,9))): plant(m,x,z,6 if i%2 else 7,i+(5 if on else 0))
    c=backport(m,'an',3,12,10,4,3,10); return m
def oxygen_distributor(on=False):
    m=K(nm('oxygen_distributor',on),128); c=m.b(0,0,0,16,13,16); casing(c,'br')
    for k in'FRL':
        f=c.faces[k]; dark(f,3,3,10,7,ring='br')
        for y in range(3,10): 
            for x in range(3,13): f.set(x,y,T('ir',[7,4,1][(y-3)%3]))
    f=c.B
    for j in range(-1,7):
        for i in range(-1,7): e=min(i+1,j+1,6-i,6-j); f.set(5+i,2+j,T('ir',3) if e==0 else T('bk',0))
    # round mouth on top with the fan under a grille
    for a in((1,13,1,14,2,3),(1,13,12,14,2,3),(1,13,4,3,2,8),(12,13,4,3,2,8)): plate(m.b(*a),'co')
    b=m.b(4,12.9 if 0 else 13,4,8,0,8); b.T.rect(0,0,8,8,T('bk',2)); lamp(m,7,11 if 0 else 10,-1,on); 
    for x in(5,10): rod(m.b(x,15,1,1,1,14),'ir',5)
    return m
def oxy_spin():
    m=K('oxygen_distributor_spin',32); h=plate(m.b(7,13,7,2,2,2),'ir'); m.ref(4,14,4,8,0,8,T=(CR+'fan_blades',(3,1,14,15)),D=(CR+'fan_blades',(3,1,14,15))); return m
def thermal_regulator(on=False):
    m=K(nm('thermal_regulator',on),128); casing(m.b(0,0,0,16,3,16),'an',t=1); backport(m,'an',3,9,13,7,0,16)
    for i in range(5):
        c=m.b(1,3+i*2,1,14,1,8); plate(c,'co',lv=8 if i%2 else 7.4); [c.F.set(x,0,T('fi',2.6) if on and x%4==1 else T('co',9-(abs(x-6.5)/3))) for x in range(14)]
    for x in(3,11): rod(m.b(x,3,3,2,11,2),'co',6.6)
    casing(m.b(0,13,0,16,3,9),'an',t=1); g=m.b(4,11 if 0 else 10,-.0 if 0 else 0,8,6,1) if 0 else m.b(5,11,-1,6,6,1); plate(g,'br'); g.F.stamp(1,1,T('st',4)*4+'\n'+T('st',5)+T('bl',3)+T('rd',3)+T('st',6)+'\n'+T('st',5)+T('ir',1)+T('st',5)*2+'\n'+T('st',4)*4)
    return m
def suit_station(on=False):
    m=K(nm('suit_station',on),128); casing(m.b(0,0,0,16,3,16),'br',t=1); w=m.b(1,3,11,14,13,5); casing(w,'br'); f=w.F
    for x in(1,12): drum(m.b(x,3,8,3,11,3),'co',(0,),lv=7); plate(m.b(x+1,14,9,1,1,2),'an')
    # hanging pressure pack: tank, shoulder bar, hose
    b=drum(m.b(5,4,6,6,8,5),'co',(0,)); plate(m.b(4,12,7,8,1,4),'an'); drum(m.b(6,13,7,4,2,3),'co',(0,),lv=6.6); rod(m.b(7,3,7,2,1,2),'ir'); window(b.F,1,2,4,4,lambda i,j,w,h:T('gl',3 if on else .6))
    t=m.b(4,3,1,8,1,5); plate(t,'ir'); lamp(m,2,0.5 if 0 else 1,-1,on); a=plate(m.b(0,16,10,16,2,6),'br'); return m
def vehicle_assembler(on=False):
    m=K(nm('vehicle_assembler',on),128); c=m.b(0,0,0,16,11,16); casing(c,'br'); m.refs.clear(); f=c.T; rim(f,'br',rnd(c,'T'))
    for x in range(2,14):
        for y in range(2,14): e=min(x-2,y-2,13-x,13-y); f.set(x,y,T('ir',[2,6,5,3,5,5][min(5,e)]+(x<y)*.6))
    f=c.B
    for j in range(-1,7):
        for i in range(-1,7): e=min(i+1,j+1,6-i,6-j); f.set(5+i,0+j+0,T('ir',3) if e==0 else T('bk',0)) if j>=0 or 1 else None
    # two jointed arms leaning over the plate
    for s,x in((1,1),(-1,11)):
        z=2 if s>0 else 10; plate(m.b(x,11,z,4,2,4),'br'); rod(m.b(x+1,13,z+1,2,6,2),'an',8); plate(m.b(x+0 if 0 else x+1,19,z+1,2,2,2),'br'); q=plate(m.b(x+1 if s>0 else x-3,19.0 if 0 else 21,z+1,6 if 1 else 5,1,2),'an'); q=plate(m.b(x+5 if s>0 else x-3,16,z+1,2,5,2),'ir'); t=plate(m.b(x+5.5 if 0 else x+5 if s>0 else x-3,15,z+1,2,1,2),'co') ; t.glow=on
    p=m.b(6,11,6,4,1,4); plate(p,'st'); return m
def fluid_tank(on=False):
    m=K(nm('fluid_tank',on),128); b=drum(m.b(1,2,1,14,12,14),'co',(0,8)); plate(m.b(0,0,0,16,2,16),'an'); t=m.b(0,14,0,16,2,16); plate(t,'an'); f=t.T; rim(f,'an',rnd(t,'T'),2); 
    for x in range(2,14):
        for y in range(2,14): e=min(x-2,y-2,13-x,13-y); f.set(x,y,T('co',[3,8,6.4,6.4,7,7][min(5,e)]+(x<y)*.6))
    for k in'FBRL': window(b.faces[k],4,3,6,6,lambda i,j,w,h:T('wa',2.6-(i==w-1)*1.2+(j==1)*1.4) if on and j>0 else T('bk',2))
    for x in(0,14):
        for z in(0,14): rod(m.b(x,2,z,2,12,2),'an',8)
    v=plate(m.b(5,16,5,6,1,6),'br'); dark(v.T,2,2,2,2); return m
def trajectory_table(on=False):
    m=K(nm('trajectory_table',on),128); c=m.b(0,8,0,16,3,16); casing(c,'br',t=1); f=c.T; rim(f,'br',rnd(c,'T'),2)
    PA=['4A3A22','B89868','D0B080','E0C494']; 
    for i,h in enumerate(PA): PAL['pqrs'[i]]='#'+h
    for x in range(2,14):
        for y in range(2,14):
            d=math.hypot(x-7.5,y-7.5); e=min(x-2,y-2,13-x,13-y); f.set(x,y,'p' if e==0 and (x+y)%5==0 else 'q' if e==0 or abs(d-3.4)<.45 or abs(d-5.2)<.4 else 's' if (x*3+y*7)%5==0 else 'r')
    [casing(m.b(x,0,z,3,8,3),'br',t=1) for x in(0,13) for z in(0,13)]; s=m.b(3,2,3,10,2,10); casing(s,'br',t=1); f=s.T; 
    for x,z,q in((4,5,'co'),(7,4,'bl'),(9,7,'rd')): plate(m.b(x,4,z,2,3 if q!='bl' else 2,5),q,lv=2 if q=='rd' else 3)
    rod(m.b(7.5,11,7.5,1,3,1),'st'); rod(m.b(6.5 if 0 else 7,11,7,2,1,2),'br',5); return m
def traj_spin():
    m=K('trajectory_table_spin',64); s=plate(m.b(6.5,14,6.5,3,3,3),'br',lv=6.4); s.glow=True; rod(m.b(2,14.5 if 0 else 15,7.5,12,.0 if 0 else 1,1),'br',4); plate(m.b(1,14.5,7,2,2,2),'bl',lv=2.2); plate(m.b(13,14.5,7,2,2,2),'co',lv=7); return m
ALL=[solar_panel,fusion_generator,arc_furnace,refinery,ice_melter,hydroponic_bay,oxygen_distributor,thermal_regulator,suit_station,vehicle_assembler,fluid_tank,trajectory_table]
if __name__=='__main__':
    for f in ALL:
        for on in((False,) if f.__name__ in('solar_panel',) else (False,True)): f(on).export()
    for i in range(5): battery_bank(i).export()
    oxy_spin().export(); traj_spin().export()
