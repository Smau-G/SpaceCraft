"""first four machines in Create's language"""
from criar import *
import shutil
def fire(on):
    return lambda i,j,w,h: T('fi',max(0,(j+1)*4.6/h+((i*7+j*3)%4-1.5)*.8)) if on else T('bk',1+((i*5+j*3)%7==0)*1.5)
def combustion_generator(on=False):
    """boiler on an andesite bed: firebox behind bars, copper drum, chimney; the dynamo coil sits at the back"""
    m=K('combustion_generator'+('_on' if on else ''),128)
    solid(m,0,0,0,16,4,16,'andesite_casing_very_short' if 0 else 'depot_side',T='machine_base_top' if 0 else 'andesite_casing',D='andesite_casing',F=('depot_side',(0,5+0,16,16)) if 0 else ('andesite_casing_short',(0,0,16,4)) if 0 else 'andesite_casing')
    m.refs.clear(); b=plate(m.b(0,0,0,16,4,16),'an'); 
    for k in 'FBRL': f=b.faces[k]; rim(f,'an',rnd(b,k),1); [f.set(x,y,T('an',9+(x%5==0)*1.4-(y==2)*1.8)) for x in range(1,15) for y in(1,2)]
    casing(b,'an','TD')
    fb=m.b(1,4,1,14,8,8); casing(fb,'ir'); f=fb.F; rim(f,'ir',rnd(fb,'F')); dark(f,3,2,8,5); g=fire(on); [f.set(3+i,2+j,g(i,j,8,5)) for i in range(8) for j in range(5)]
    [rod(m.b(x,5,.5 if 0 else 0,1,6,1),'ir',6) for x in(5,7,9)] ; lt=plate(m.b(3,5,0,1,6,1),'an'); lt=plate(m.b(12,5,0,1,6,1),'an'); plate(m.b(3,11,0,10,1,1),'an'); plate(m.b(3,4,0,10,1,1),'an')
    d=drum(m.b(2,4,9,12,9,6),'co',(0,-4)); plate(m.b(1,12,1,14,1,8),'an'); 
    ch=drum(m.b(5,13,3,5,8,5),'co',(0,),lv=6.6); t=m.b(4,20,2,7,2,7); plate(t,'br'); dark(t.T,2,2,3,3); 
    # gauge
    gz=m.b(12,13,3,3,3,2); plate(gz,'br'); gz.F.stamp(0,0,''.join((T('st',6)*3,'\n',T('st',6),T('rd',2),T('st',5),'\n',T('br',5)*3)))
    cb=m.b(4,5,15,8,8,1); plate(cb,'br'); dark(cb.B,2,2,4,4,ring='ir')
    return m
def electrolyzer(on=False):
    """copper basin, two glass columns, brass bridge with the electrodes hanging in the water"""
    m=K('electrolyzer'+('_on' if on else ''),128)
    b=m.b(0,0,0,16,5,16); drum(b,'co',(0,)); casing(b,'co','TD')
    for k in 'FBRL':
        f=b.faces[k]; [f.set(x,y,T('co',3)) for x in(0,15) for y in range(5)]; [f.set(x,2 if 0 else 3,T('co',9.5)) for x in(3,12)]; [f.set(x,4,T('co',2)) for x in(3,12)]
    for i,x in enumerate((1,9)):
        g=m.b(x,5,5,6,7,6)
        for k in 'FBRL':
            f=g.faces[k]; lv=2+(i==0)
            def wat(a,b_,w,h,i=i):
                if b_<lv-1: return '.'
                if b_==lv-1: return T('wa',4)
                return T('wa',4 if on and (a*5+b_*3+i)%7==0 else 2.4-(a+1)/w*1.6+(a==0)*.8)
            window(f,0,0,6,7,wat)
        e=rod(m.b(x+2.5 if 0 else x+2,6,7,2,6,2),'gr' if i else 'st'); e.glow=False
        plate(m.b(x-.0,12,4.5 if 0 else 5,6,1,6),'br')
    br=m.b(0,13,4,16,3,8); casing(br,'br',t=1); 
    for k in'FB':
        f=br.faces[k]; rim(f,'br',rnd(br,k),1); [f.set(x,1,T('dw',3+(x%3))) for x in range(1,15)]
    T_=br.T; [T_.set(x,y,T('ir',3)) for x in range(6,10) for y in range(2,6)]; rod(m.b(7,16,7,2,1,2),'ir')
    # pipe between columns, collar at the back
    p=drum(m.b(6,1,10,4,14,4) if 0 else m.b(6,5,11,4,8,4),'co',(0,-3),lv=6.8)
    for k,x in((0,-0),): pass
    dark(b.B,6,1,4,3,'bk','co')
    la=m.b(7,1,-1,2,2,1); plate(la,'br'); la.F.stamp(0,0,T('rd',4 if on else 1)*2+'\n'+T('rd',3 if on else 0)*2)
    return m
def atmosphere_collector(on=False):
    """andesite fan housing breathing in at the front, copper receiver on its back"""
    m=K('atmosphere_collector'+('_on' if on else ''),128)
    A='andesite_casing'; solid(m,0,0,7,16,16,9,None,F=None,B='gearbox',L=('andesite_casing',(7,0,16,16)),R=('andesite_casing',(0,0,9,16)),T=('andesite_casing',(0,7,16,16)),D=('andesite_casing',(0,0,16,9))); m.refs[-1][6].pop('F',None)
    # open drum around the fan
    for a in((0,0,0,16,2,7),(0,14,0,16,2,7),(0,2,0,2,12,7),(14,2,0,2,12,7)):
        c=m.b(*a); plate(c,'an',bev=False); 
        for k in'FBRLTD': 
            f=c.faces[k]; r=rnd(c,k)
            for x in range(f.w):
                for y in range(f.h):
                    e=(y if a[4]==2 and k=='F' else x if k=='F' else 3); 
                    if k=='F': out=(a[1]==0 and y==1) or (a[1]==14 and y==0) or (a[4]==12 and ((a[0]==0 and x==0) or (a[0]==14 and x==1))); dk=(a[1]==0) or (a[0]==14); f.set(x,y,T('an',(3.6 if dk else 6) if out else (7.2 if dk else 9.6)+r.choice((0,0,1,-1))))
        for k in 'RLTD':
            f=c.faces[k]
            for x in range(f.w):
                for y in range(f.h): 
                    if f.h>2 and f.w>2: f.set(x,y,T('wo',4.2-(x%3==2)*1.4+((x*3+y//3)%4)*.5) if 0<y<f.h-1 and 0<x<f.w-1 else T('an',6.5+(y==0)*2))
    bk=m.b(2,2,6,12,12,1); [bk.F.set(x,y,T('ir',2.2-(abs(x-5.5)+abs(y-5.5))/9)) for x in range(12) for y in range(12)]
    m.ref(0,0,.5,16,16,0,F=CR+'fan_casing',B=CR+'fan_casing')
    r1=drum(m.b(3,16,9,10,3,6),'co',(0,)); p=drum(m.b(6,19,10,4,2,4),'co',(0,),lv=6.6); dark(p.T,1,1,2,2,'co')
    return m
def fan_spin():
    """same propeller as Create's encased fan: stub of shaft and the four blades turned 22.5 degrees"""
    A=CR+'axis'; N_=CR+'axis_top'; q=lambda t,u,r=0:{k:v for k,v in dict(uv=u,texture=t,rotation=r).items() if v}
    M={'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'a':A,'t':N_,'f':CR+'fan_blades','particle':CR+'fan_blades'},'elements':[
     {'from':[6,6,1.2],'to':[10,10,6],'faces':{'north':q('#t',[6,6,10,10]),'east':q('#a',[6,0,10,4.8],90),'west':q('#a',[6,0,10,4.8],90),'up':q('#a',[6,0,10,4.8]),'down':q('#a',[6,0,10,4.8])}},
     {'from':[1,1,3.5],'to':[15,15,3.5],'rotation':{'angle':22.5,'axis':'z','origin':[8,8,8]},'faces':{'north':q('#f',[1,1,15,15])}}]}
    json.dump(M,open(ROOT+'models/block/atmosphere_collector_spin.json','w')); shutil.copy(ROOT+'textures/block/atmosphere_collector.png',ROOT+'textures/block/atmosphere_collector_spin.png')
def circuit_fabricator(on=False):
    """brass bench: tray with a board, two posts, gantry with a spout-like nozzle"""
    m=K('circuit_fabricator'+('_on' if on else ''),128)
    b=m.b(0,0,0,16,8,16); casing(b,'br'); plate(b,'br','T'); f=b.T; rim(f,'br',rnd(b,'T'));
    for x in range(2,14):
        for y in range(2,14): e=min(x-2,y-2,13-x,13-y); f.set(x,y,T('ir',[2,5.4,4.4,5.6,4.6,5][min(5,e)]+(x<y)*.7))
    pc=m.b(4,8,4,8,1,8); [pc.faces[k].rect(0,0,8,1,T('pc',0)) for k in'FBRL']; g=pc.T; [g.set(x,y,T('pc',1.4+((x*3+y*5)%4==0))) for x in range(8) for y in range(8)]
    g.stamp(0,0,''.join('........\n.b.bbbb.\n.b....b.\n.bbkk.b.\n...kkbb.\n.bbkk...\n.b...bb.\n........').replace('b',T('co',9)).replace('k',T('ir',1)))
    for x in(0,13): p=m.b(x,8,6,3,6,4); plate(p,'br'); [p.faces[k].rect(1,1,max(1,p.faces[k].w-2),4,T('dw',4)) for k in'FBRL']
    top=m.b(0,14,5,16,3,6); casing(top,'br',t=1); 
    for k in'FB': rim(top.faces[k],'br',rnd(top,k),1); [top.faces[k].set(x,1,T('dw',2.4+(x%4==0)*2)) for x in range(1,15)]
    hd=m.b(5,12,4,6,3,8) if 0 else m.b(5,12.5 if 0 else 13,4,6,5,8); plate(hd,'an'); nz=rod(m.b(7,10,7,2,3,2),'co',7); nt=rod(m.b(7.5,9,7.5,1,1,1),'st'); 
    if on: nt.glow=True; [nt.faces[k].set(0,0,T('fi',5)) for k in'FBRL']
    # south: shaft port as on Create's brass gearbox, lower half of a 16 block -> own collar on the bench back
    pl=m.b(4,1,15,8,8,1) if 0 else None
    bk=m.b(3,3,12,10,10,4); casing(bk,'br',t=1); dark(bk.B,2,2,6,6,ring='ir'); [bk.B.set(x,y,T('bk',0)) for x in range(2,8) for y in range(2,8)]
    ly=m.b(12,8,1,3,2,3); plate(ly,'ir'); ly.F.set(1,0,T('rd',4 if on else 1))
    return m
if __name__=='__main__':
    for f in(combustion_generator,electrolyzer,atmosphere_collector,circuit_fabricator):
        for on in(False,True): f(on).export()
    fan_spin()
    import subprocess
    R=json.load(open('/home/user/art/registry.json')); ids=[b['id'] for b in R['blocks']]; new=[f'zz_c{i}' for i in range(1,41)]
    if new[0] not in ids: R['blocks']+=[dict(id=i,type='block',solid=False) for i in new]; json.dump(R,open('/home/user/art/registry.json','w'),indent=1); print('REINICIAR')
