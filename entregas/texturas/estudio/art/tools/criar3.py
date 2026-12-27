"""criar3.py: casing, navigation computer, airlock door, gas pipe and power cable in Create's language"""
from criar import *
def machine_casing():
    m=K('machine_casing',64); c=casing(m.b(0,0,0,16,16,16),'ir')
    for k in 'FBRLTD':
        f=c.faces[k]
        for x,y in((2,2),(13,2),(2,13),(13,13)): f.set(x,y,T('br',5.4)); 
        for x in range(4,12): f.set(x,7,T('ir',4.2)); f.set(x,8,T('ir',8.4))
    return m
def navigation_computer(on=False):
    """andesite desk, brass instrument box with a round-cornered chart glass, dial and copper mast"""
    m=K('navigation_computer'+('_on' if on else ''),128); solid(m,0,0,0,16,8,16,'andesite_casing',F=('andesite_casing',(0,8,16,16)),B=('andesite_casing',(0,8,16,16)),L=('andesite_casing',(0,8,16,16)),R=('andesite_casing',(0,8,16,16)))
    k=m.b(1,8,1,14,1,14); plate(k,'br'); b=m.b(1,9,6,14,7,9); casing(b,'br',t=1); f=b.F
    for y in range(1,6):
        for x in range(1,10): f.set(x,y,T('bl',1+(y<2)*.6))
    for x in range(1,10): f.set(x,1,T('br',2)) if x in(1,9) else 0; f.set(x,5,T('br',2)) if x in(1,9) else 0
    route=[(2,4),(3,3),(4,3),(5,2),(6,2),(7,3),(8,4)]
    for i,(x,y) in enumerate(route): f.set(x,y,T('fi',4) if on and i in(0,6) else T('gl',2.4 if on else 0) if i%2==0 else T('bl',3.6 if on else 2))
    for y,l in enumerate(('dwwd','wwrw','wrww','dwwd')):
        for x,c in enumerate(l): f.set(10+x-0 if x<3 else 13,1+y,{'d':T('br',2),'w':T('gl',4),'r':T('rd',3)}[c]) if x<3 else 0
    # sloped keyboard: brass keys on dark wood
    kb=m.b(2,9,1,12,1,4); plate(kb,'dw'); [kb.T.set(x,y,T('br',6.4 if (x+y)%3 else 4)) for x in range(1,11,2) for y in(1,2)]; kb.T.set(10,2,T('rd',4 if on else 1))
    drum(m.b(2,16,9,3,3,3),'co',(0,)); rod(m.b(3,19,10,1,4,1),'st'); plate(m.b(2,22,10,3,1,1),'br'); drum(m.b(10,16,8,4,2,4),'br',(0,),lv=5.4)
    return m
def tube(c,mat,lv,long,joint=()):
    """round feel on a square pipe: bright line off centre towards the light, dark edges; long = axis of the pipe"""
    for k in'FBRLTD':
        f=c.faces[k]; r=rnd(c,k)
        for y in range(f.h):
            for x in range(f.w):
                along=dict(z=(x if k in'RL' else y if k in'TD' else None),)[long]
                if along is None: e=min(x,y,f.w-1-x,f.h-1-y); f.set(x,y,T(mat,lv+(1.6 if e==0 and x<=y else .4 if e==0 else -2.6 if e==1 else -5))); continue
                a,n=(y,f.h) if k in'RL' else (x,f.w); d=(a+.5)/n*2-1; v=lv+1.8-3.4*(d+.25)**2+r.choice((0,0,.5,-.5))+(1 if k=='T' else -1.4 if k=='D' else 0)
                if along in joint: v-=1.8
                f.set(x,y,T(mat,v))
    return c
def gas_pipe_arm():
    m=K('gas_pipe_arm',64); tube(m.b(5,5,1,6,6,4),'ir',7.2,'z'); c=m.b(4,4,0,8,8,2); plate(c,'br')
    for k in'RLTD':
        f=c.faces[k]
        for x in range(f.w):
            for y in range(f.h): a=y if k in'TD' else x; f.set(x,y,T('br',(6.2 if a==0 else 3)-(1 if k=='D' else 0)+((x if k in'TD' else y)%3==0)*.6))
    for k in'FB': rim(c.faces[k],'br',rnd(c,k),1); 
    f=c.F; [f.set(x,y,T('ir',1 if min(x,y,7-x,7-y)==2 else 5)) for x in range(1,7) for y in range(1,7)]; [f.set(x,y,T('bk',1)) for x in range(3,5) for y in range(3,5)]
    return m
def gas_pipe_core():
    m=K('gas_pipe_core',64); c=m.b(5,5,5,6,6,6); plate(c,'ir',lv=7.4)
    for k in'FBRLTD': f=c.faces[k]; rim(f,'ir',rnd(c,k),1); [f.set(x,y,T('ir',9.4 if x==y else 7.4 if x+y==5 else 6.2)) for x in range(1,5) for y in range(1,5)]; [f.set(x,y,T('br',5 if x==y else 3)) for x in(2,3) for y in(2,3)]
    return m
def power_cable_arm():
    m=K('power_cable_arm',64); c=tube(m.b(6,6,0,4,4,6),'gr',2.2,'z')
    for z in(1,): 
        r=m.b(5.5,5.5,z,5,5,2); plate(r,'co',lv=7.6)
        for k in'RLTD':
            f=r.faces[k]
            for x in range(f.w):
                for y in range(f.h): a=y if k in'TD' else x; f.set(x,y,T('co',(9 if a==0 else 5.4)-(1.4 if k=='D' else 0)))
    return m
def power_cable_core():
    m=K('power_cable_core',64); c=m.b(5,5,5,6,6,6); plate(c,'co',lv=7)
    for k in'FBRLTD': f=c.faces[k]; rim(f,'co',rnd(c,k),1); [f.set(x,y,T('gr',1+(y==1))) for x in range(1,5) for y in range(1,5)]; f.set(2,2,T('br',6)); f.set(3,3,T('br',3)); f.set(3,2,T('br',5)); f.set(2,3,T('br',4))
    return m
def airlock_door():
    """iron leaf in a brass-edged frame, thick porthole above, spoked wheel and boards of sheet iron below"""
    from PIL import Image
    class F:
        w,h=16,32
        def __init__(s): s.p=[[None]*16 for _ in range(32)]
        def set(s,x,y,v): s.p[y][x]=v
    f=F(); r=random.Random(5); rim(f,'ir',r,2); planks(f,'ir',r,2,2,12,28,True,6.2,.6)
    for x in range(2,14): f.set(x,15,T('ir',8.8)); f.set(x,16,T('ir',4.6)); f.set(x,17,T('ir',1))
    hole=set()
    for y in range(16):
        for x in range(16):
            d=math.hypot(x-7.5,y-8)
            if d<2.9: hole.add((x,y))
            elif d<4.0: f.set(x,y,T('gl',1 if x+y<15.5 else 3))
            elif d<5.1: f.set(x,y,T('br',6.4 if x+y<14 else 2.6 if x+y>17 else 4.4))
            elif d<5.7: f.set(x,y,T('ir',2.4))
    for y in range(18,30):
        for x in range(16):
            d=math.hypot(x-7.5,y-23.5)
            if 3.0<=d<4.2: f.set(x,y,T('co',9 if x+y<30 else 6 if x+y<33 else 4))
            elif d<3.0 and (x-7 in(0,1) or y-23 in(0,1)): f.set(x,y,T('co',7.4 if x==7 or y==23 else 5))
            elif d<3.0: f.set(x,y,T('ir',.6))
            elif d<5 and d>=4.2 and x+y>31: f.set(x,y,T('ir',3))
    for x,y in((7,23),(8,24)): f.set(x,y,T('br',6))
    for x,y in((3,3),(12,3),(3,28),(12,28)): f.set(x,y,T('br',5.2))
    im=Image.new('RGBA',(16,32))
    for y in range(32):
        for x in range(16):
            if (x,y) in hole:
                if (x,y) in((6,6),(7,6),(6,7)): im.putpixel((x,y),(239,248,248,255))
                continue
            im.putpixel((x,y),rgb(PAL[f.p[y][x]]))
    im.crop((0,0,16,16)).save(ROOT+'textures/block/airlock_door_top.png'); im.crop((0,16,16,32)).save(ROOT+'textures/block/airlock_door_bottom.png'); im.save('/tmp/door.png')
def item(id):
    """inventory view of a pipe: core and two opposite arms in one model"""
    c,a=(json.load(open(ROOT+f'models/block/{id}_{q}.json')) for q in('core','arm')); ren=lambda M,p:[dict(e,faces={k:dict(f,texture='#'+p+f['texture'][1:]) for k,f in e['faces'].items()}) for e in M['elements']]
    A=ren(a,'a'); B=[]
    for e in A:
        f=e['faces']; g={dict(north='south',south='north',east='west',west='east').get(k,k):v for k,v in f.items()}   # half turn about y
        for k in('up','down'):
            if k in g: u=g[k]['uv']; g[k]=dict(g[k],uv=[u[2],u[3],u[0],u[1]])
        B.append(dict(e,**{'from':[16-e['to'][0],e['from'][1],16-e['to'][2]],'to':[16-e['from'][0],e['to'][1],16-e['from'][2]],'faces':g}))
    for e in A+B:
        for f in e['faces'].values(): f.pop('cullface',None)
    json.dump({'parent':'minecraft:block/block','textures':{**{'c'+k:v for k,v in c['textures'].items()},**{'a'+k:v for k,v in a['textures'].items()},'particle':c['textures'].get('particle')},'elements':ren(c,'c')+A+B,'display':{'gui':{'rotation':[30,225,0],'scale':[.9,.9,.9]}}},open(ROOT+f'models/item/{id}.json','w'))
if __name__=='__main__':
    machine_casing().export(); [navigation_computer(o).export() for o in(False,True)]; [g().export() for g in(gas_pipe_arm,gas_pipe_core,power_cable_arm,power_cable_core)]; airlock_door()
    for h in('bottom','top'):
        for s in('left','right'): json.dump({'parent':f'minecraft:block/door_{h}_{s}','render_type':'minecraft:cutout','textures':{'bottom':'spacecraft:block/airlock_door_bottom','top':'spacecraft:block/airlock_door_top'}},open(ROOT+f'models/block/airlock_door_{h}_{s}.json','w'))
    item('gas_pipe'); item('power_cable')
