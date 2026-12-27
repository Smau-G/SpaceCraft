"""vapor.py: steampunk machine kit. Same painting as the creatures, exported as vanilla block models (elements, 4 texture pixels per uv unit)."""
from bicho import *
M_=dict(a='#17140F',b='#2A241C',c='#3E362B',d='#554A3B',e='#6E614E',f='#8A7B64',g='#A99A80',        # wood-brown iron
 h='#3B2412',i='#6A4319',j='#976423',k='#C08A34',l='#DEB04E',m='#F4D47C',n='#FFF2BC',                # brass
 o='#3C1A10',p='#6B2F1C',q='#96472A',r='#BE6640',s='#DE8C62',t='#F4B892',                           # copper
 A='#2E2F31',B='#45474A',C='#5E6163',D='#787B7B',E='#949691',F='#B1B2A9',G='#CFCFC2',               # andesite grey
 u='#8E8672',v='#B8AF97',w='#D8D0B8',x='#ECE6D2',y='#FAF7EA',                                       # enamel
 I='#101012',J='#1D1E21',K='#2C2D31',L='#3F4045',N='#585A60',O='#7C7F86',                           # cast iron
 P='#1E4C9A',Q='#2A62B8',R='#4A8AD8',S='#8CC0F0',T='#D8F0FF',                                       # water
 U='#7A1C10',V='#C8421C',W='#F28A2A',X='#FFC850',Y='#FFF0B0',Z='#241A10')
IRON,BRASS,COP,AND,ENA,CAST,WAT_,FIRE='abcdefg','hijklmn','opqrst','ABCDEFG','uvwxy','IJKLNO','PQRST','UVWXY'
class V(Model):
    def __init__(s,id,sz=64): super().__init__(id,sz,sz,M_,[IRON,BRASS,COP,AND,ENA,CAST,WAT_,FIRE]); s.bone('root',(0,24,0))
    def b(s,x,y,z,w,h,d,bone='root',**k):
        """x,z from the block's left-front corner seen from the front, y up from the ground"""
        if bone=='root': return s.cube('root',(x-8,-y-h,z-8),(w,h,d),**k)
        return s.cube(bone,(x,y,z),(w,h,d),**k)
    def export(s,lit=''):
        s.pack(); im=Image.new('RGBA',(s.w,s.h))
        for c in s.cubes():
            if c.share: continue
            for k,(x0,y0) in s.rects(c).items():
                f=c.faces[k]
                for y in range(f.h):
                    for x in range(f.w):
                        if f.a[y][x] in s.pal: im.putpixel((x0+x,y0+y),rgb(s.pal[f.a[y][x]]))
        im.save(ROOT+f'textures/block/{s.id}.png'); el=[]; q=16/s.w
        for b in s.bones:
            for c in b['cubes']:
                p=b['pivot'] if b['name']!='root' else [0,24,0]
                x0,y0,z0=[a+t for a,t in zip(c.f,p)]; w,h,d=c.s
                e={'from':[8-x0-w,24-y0-h,8+z0],'to':[8-x0,24-y0,8+z0+d],'faces':{}}
                rot=b['rot']; ax=[i for i in range(3) if rot[i]]
                if ax: e['rotation']={'origin':[8-p[0],24-p[1],8+p[2]],'axis':'xyz'[ax[0]],'angle':rot[ax[0]]*(1 if ax[0]==2 else -1)}
                glow=getattr(c,'glow',False)
                if glow: e['neoforge_data']={'block_light':15,'sky_light':15}; e['shade']=False
                R_=s.rects(c)
                for k,n in dict(F='north',B='south',L='west',R='east',T='up',D='down').items():
                    f=c.faces[k]
                    if f.w==0 or f.h==0 or all(ch=='.' for r in f.a for ch in r): continue
                    u,v=R_[k]; a=[u*q,v*q,(u+f.w)*q,(v+f.h)*q]
                    if k=='T': a=[a[2],a[3],a[0],a[1]]
                    if k=='D': a=[a[2],a[1],a[0],a[3]]
                    e['faces'][n]={'uv':a,'texture':'#t'}
                if e['faces']: el.append(e)
        json.dump({'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'t':'spacecraft:block/'+s.id,'particle':'spacecraft:block/'+s.id},'elements':el},open(ROOT+f'models/block/{s.id}.json','w'))
        json.dump({'parent':f'spacecraft:block/{s.id}'},open(ROOT+f'models/item/{s.id}.json','w'))
        json.dump({'variants':{'':{'model':f'spacecraft:block/{s.id}'}}},open(ROOT+f'blockstates/{s.id}.json','w'))
        print(s.id,len(el),'pecas, atlas %.0f%%'%(s.used*100))
def met(c,R,lv=3,seed=0,riv='',ks='FBRLTD',strokes=.10):
    """worked metal: lit top edge, dark lower edge, few long brush strokes, optional rivets every 3 or 4 pixels"""
    r=random.Random(seed*31+7); n=len(R)-1; g=lambda v:R[max(0,min(n,v))]
    for k in ks:
        f=c.faces[k]; b=lv+(1 if k=='T' else -1 if k=='D' else 0); f.rect(0,0,f.w,f.h,g(b))
        for _ in range(int(f.w*f.h*strokes/3)):
            x,y,l,v=r.randrange(f.w),r.randrange(f.h),r.randint(2,5),r.choice((1,-1,-1)); f.rect(x,y,l,1,g(b+v))
        if f.h>1:
            f.rect(0,0,f.w,1,g(b+2)); f.rect(0,f.h-1,f.w,1,g(b-2))
            if f.w>2: f.rect(0,1,1,f.h-2,g(b+1)); f.rect(f.w-1,1,1,f.h-2,g(b-1))
        elif f.w>1: f.rect(0,0,f.w,1,g(b+1)); f.set(f.w-1,0,g(b))
        if k in riv and f.w>=6 and f.h>=6:
            for x in (1,f.w-2):
                for y in (1,f.h-2): f.set(x,y,g(b+3)); f.set(x,y+1 if y==1 else y-0,g(b-2) if y==1 else g(b+2))
    return c
GAUGE='''
.jlk.
lyUyk
lyIyj
kyyxi
.jih.'''
DIAL7='''
..kmmk..
.lyyyyj.
kZyyUyZi
myyyUyyj
kyyIIyyj
jZyyyyZi
.jxyyxi.
..jiih..'''
def cog(m,cx,y,cz,R=BRASS,axis='z',r=5,t=2,seed=0,name='cog'):
    """gear from two crossed bodies plus four tooth bars; axis z = faces the viewer, y = lies flat, x = on the side"""
    def cube(bone,a,b):    # a,b half sizes in the gear plane
        fr,sz={'z':((-a,-b,-t/2),(2*a,2*b,t)),'y':((-a,-t/2,-b),(2*a,t,2*b)),'x':((-t/2,-a,-b),(t,2*a,2*b))}[axis]
        return m.cube(bone,fr,tuple(int(v) for v in sz))
    i='xyz'.index(axis); face={'z':'FB','y':'TD','x':'RL'}[axis]
    for q,ang in enumerate((0,45,22.5,-22.5)):
        rot=[0,0,0]; rot[i]=ang; bn=f'{name}_{q}'; m.bone(bn,(cx-8,24-y,cz-8),tuple(rot))
        if q<2:
            c=met(cube(bn,r-1,r-1),R,3,seed+q)
            if q==0:
                for k in face:
                    f=c.faces[k]; w=f.w
                    f.rect(1,1,w-2,w-2,R[2]); f.rect(2,2,w-4,w-4,R[1])
                    f.rect(w//2-1,1,2,w-2,R[4]); f.rect(1,w//2-1,w-2,2,R[4]); f.rect(w//2-1,1,1,w-2,R[5]); f.rect(1,w//2-1,w-2,1,R[5])
                    f.stamp(w//2-2,w//2-2,'.NO.\nNOLK\nNLKJ\n.KJ.')
        ang2=ang
        for a,b in ((r+1,1),(1,r+1)): 
            c=met(cube(bn,a,b),R,3 if q%2 else 4,seed+5+q)
            for k in face:
                f=c.faces[k]; 
                if f.w>f.h: f.rect(2,0,f.w-4,f.h,'.')
                else: f.rect(0,2,f.w,f.h-4,'.')
            for k in 'FBRLTD':
                if k in face: continue
                f=c.faces[k]
                if max(f.w,f.h)>=2*r:
                    if f.w>f.h: f.rect(2,0,f.w-4,f.h,'.')
                    else: f.rect(0,2,f.w,f.h-4,'.')
def bath(c,seed=1,lv=1,ks='FBRL',rods=()):
    """water behind glass with rising bubbles"""
    r=random.Random(seed)
    for k in ks:
        f=c.faces[k]; f.rect(0,0,f.w,f.h,'Q'); f.rect(0,0,f.w,1,'T'); f.rect(0,1,f.w,1,'S')
        for _ in range(f.w*f.h//8): x,y=r.randrange(f.w),r.randrange(2,f.h); f.rect(x,y,r.randint(2,3),1,r.choice('PPR'))
        for x in rods:
            f.rect(x,0,2,f.h-1,'l'); f.rect(x,0,1,f.h-1,'n'); f.set(x+1,f.h-2,'j')
            for y in range(1,f.h-1,2): f.set(x-1+(y//2%2)*3,y,'T')
        f.rect(0,0,1,f.h,'S')
    c.T.rect(0,0,c.T.w,c.T.h,'S'); return c
# ------------------------------------------------------------------ 1 OFICINA : andesite, brass and open gears
def el1():
    m=V('zz_v1_electrolyzer'); met(m.b(0,0,0,16,3,16),AND,3,1,'FBRL')
    met(m.b(1,3,1,14,1,14),BRASS,3,2)
    g=bath(m.b(3,4,3,10,8,8),3,rods=(2,6))
    for x in (2,12):
        for z in (2,10): met(m.b(x,4,z,2,8,2),BRASS,3,4+x+z)
    met(m.b(1,12,1,14,2,11),AND,4,6,'FRL')
    for x,s in ((3,7),(9,8)): met(m.b(x,14,4,4,2,4),COP,3,s); 
    met(m.b(4,16,5,2,2,2),BRASS,4,9); met(m.b(10,16,5,2,2,2),BRASS,4,10)
    # copper pipes down the back
    for x,s in ((4,11),(10,12)): met(m.b(x,16,7,2,2,6),COP,3,s); met(m.b(x,4,12,2,13,2),COP,3,s+4)
    met(m.b(3,8,11,10,2,4),AND,3,15)
    cog(m,8,9,15,BRASS,'z',5,2,3)
    d=met(m.b(6,0,-1,5,3,1),BRASS,3,20); d2=m.b(5.5,11,0,5,5,1); d2.F.stamp(0,0,GAUGE); 
    for k in 'RLTDB': d2.faces[k].rect(0,0,d2.faces[k].w,d2.faces[k].h,'j')
    return m
def cr1():
    m=V('zz_v1_crusher'); met(m.b(0,0,0,16,4,16),AND,3,1,'FBRL')
    for x in (0,14): met(m.b(x,4,1,2,9,14),AND,4,2+x,'RL')
    a=met(m.b(2,4,13,12,7,2),AND,2,5)
    for z,n in ((4.5,'ra'),(11,'rb')):       # toothed drums
        for q,ang in enumerate((0,45)):
            m.bone(f'{n}{q}',(0,24-9,z-8),(ang,0,0)); c=met(m.cube(f'{n}{q}',(-6,-2.5,-2.5),(12,5,5)),CAST,3,7+q)
            for k in 'FBTD':
                for x in range(q,12,3): c.faces[k].rect(x,0,1,5,'O'); c.faces[k].rect(x+1,0,1,5,'I')
    h=met(m.b(0,13,0,16,3,2),BRASS,3,9,'F'); met(m.b(0,13,14,16,3,2),BRASS,3,10); met(m.b(0,13,2,2,3,12),BRASS,3,11); met(m.b(14,13,2,2,3,12),BRASS,3,12)
    # chute with crushed ore at the front
    s=m.b(4,4,0,8,3,3); s.F.stamp(0,0,'jjjjjjjj\njrqsrqrj\njqsrrsqj'); s.T.rect(0,0,8,3,'q'); s.T.stamp(0,0,'rqsrqrsr\nqrrsqrqq\nsqrrqrsq'); s.R.rect(0,0,3,3,'j'); s.L.rect(0,0,3,3,'j')
    cog(m,-1,9,4.5,BRASS,'x',4,2,2,'ca'); cog(m,-1,9,11.5,AND,'x',4,2,3,'cb')
    met(m.b(16,8,7,2,2,2),CAST,3,1)
    d=m.b(5.5,8,-1,5,5,1)
    return m
# ------------------------------------------------------------------ 2 CALDEIRA : black cast iron, copper bands, fire
def drum(m,cx,cz,y,h,r,R,lv,seed,name,riv=False):
    """octagonal barrel: two crossed boxes and their 45 degree twins"""
    for q,ang in enumerate((0,45)):
        m.bone(name+str(q),(cx-8,24-y,cz-8),(0,ang,0)); w=round(r*.83)
        for j,(a,b) in enumerate(((r,w//1-1 if False else round(r*.42)),(round(r*.42),r))):
            c=met(m.cube(name+str(q),(-a,-h,-b),(2*a,h,2*b)),R,lv+(1 if q==0 else 0),seed+q*2+j,strokes=.05)
            if riv:
                for k in 'FBRL':
                    f=c.faces[k]
                    for x in range(1,f.w,3): f.set(x,1,R[min(len(R)-1,lv+2)])
def el2():
    m=V('zz_v2_electrolyzer'); 
    for x in (1,12):
        for z in (1,12): met(m.b(x,0,z,3,3,3),CAST,3,x+z)
    met(m.b(0,2,0,16,2,16),CAST,3,1,'')
    drum(m,8,8,4,2,7,COP,3,3,'b0',True)
    for q,ang in enumerate((0,45)):
        m.bone(f'gl{q}',(0,24-6,0),(0,ang,0))
        for a,b in ((6,3),(3,6)): bath(m.cube(f'gl{q}',(-a,-6,-b),(2*a,6,2*b)),4+q+a,rods=(2,) if a==3 else (3,7))
    drum(m,8,8,12,2,7,COP,3,9,'b1',True); drum(m,8,8,14,2,5,CAST,3,12,'b2')
    met(m.b(7,16,7,2,2,2),BRASS,3,1); met(m.b(5,18,7,6,1,2),BRASS,4,2); met(m.b(7,18,5,2,1,6),BRASS,4,3)     # valve wheel
    for x in (0,14): met(m.b(x,4,7,2,12,2),COP,3,5+x); met(m.b(x-(0 if x else 0),14,7,3 if x==0 else 2,2,2),COP,4,6+x)
    d=m.b(4,3,-1,8,8,1); d.F.stamp(0,0,DIAL7)
    for k in 'RLTDB': f=d.faces[k]; f.rect(2,0,max(1,f.w-4),1,'j') if k in 'TD' else f.rect(0,2,1,4,'j')
    return m
def cr2():
    m=V('zz_v2_crusher'); met(m.b(0,0,0,16,2,16),CAST,3,1); body=met(m.b(2,2,3,12,8,11),CAST,3,2,'FBRL')
    # furnace mouth
    f=m.b(4,3,2,8,6,1); f.F.stamp(0,0,'kllllllj\nkIVWVUIj\nkVXYXWUj\nkIIIIIIj\nkWXWVXVj\njiiiiiih'); f.glow=False
    for k in 'RLTDB': f.faces[k].rect(0,0,f.faces[k].w,f.faces[k].h,'j')
    met(m.b(1,10,2,14,1,13),COP,3,3); 
    for x in (3,9): met(m.b(x,11,6,3,5,4),CAST,4,x); met(m.b(x-.5,14,5.5,4,1,5),BRASS,3,x+1)   # stampers
    met(m.b(2,16,7,12,2,2),BRASS,3,8); met(m.b(6,11,10,4,8,4),CAST,4,9); met(m.b(5,19,9,6,2,6),COP,3,10)      # beam and chimney
    cog(m,15.5,8,8,CAST,'x',6,2,4,'fly')      # flywheel
    g=m.b(5.5,10.5,1,5,5,1); g.F.stamp(0,0,GAUGE)
    for k in 'RLTDB': g.faces[k].rect(0,0,g.faces[k].w,g.faces[k].h,'j')
    s=m.b(1,2,0,14,1,3); met(s,BRASS,3,14)
    return m
# ------------------------------------------------------------------ 3 ASTRONAUTA A VAPOR : enamel like the ships, brass instruments
def el3():
    m=V('zz_v3_electrolyzer'); met(m.b(0,0,0,16,2,16),IRON,3,1); b=met(m.b(1,2,2,14,12,13),ENA,3,2,strokes=.03)
    for k in 'FBRL': f=b.faces[k]; f.rect(0,9,f.w,2,'W'); f.rect(0,9,f.w,1,'X'); f.rect(0,11,f.w,1,'V'); f.rect(f.w//2,1,1,8,'v')
    for x in (0,14):
        for z in (1,13): met(m.b(x,2,z,2,12,2),BRASS,3,x+z)
    met(m.b(0,14,1,16,2,14),BRASS,3,5,'FBRL'); met(m.b(3,16,4,10,1,8),ENA,3,6)
    for x in (4,9): met(m.b(x,17,6,3,2,3),COP,3,x)
    w=m.b(3,5,1,10,8,1); bath(w,5,ks='F',rods=(2,6)); w.F.rect(0,0,10,1,'l'); w.F.rect(0,7,10,1,'i'); w.F.rect(0,0,1,8,'l'); w.F.rect(9,0,1,8,'j'); w.F.stamp(0,0,'m........k')
    for k in 'RLTD': w.faces[k].rect(0,0,w.faces[k].w,w.faces[k].h,'k')
    for x,sd in ((3,1),(8,2)): 
        d=m.b(x,0,-.5+.5,5,5,1); d.F.stamp(0,0,GAUGE)
        for k in 'RLTD': d.faces[k].rect(1,0,max(1,d.faces[k].w-2),1,'j')
    return m
def cr3():
    m=V('zz_v3_crusher'); met(m.b(0,0,0,16,2,16),IRON,3,1); b=met(m.b(1,2,2,14,9,13),ENA,3,2,strokes=.03)
    for k in 'FBRL': f=b.faces[k]; f.rect(0,6,f.w,2,'W'); f.rect(0,6,f.w,1,'X'); f.rect(0,8,f.w,1,'V')
    for x in (0,14):
        for z in (1,13): met(m.b(x,2,z,2,9,2),BRASS,3,x+z)
    met(m.b(0,11,1,16,2,14),BRASS,3,5,'FBRL')
    for (x,z,w,d) in ((1,2,14,2),(1,12,14,2),(1,4,2,8),(13,4,2,8)): met(m.b(x,13,z,w,3,d),ENA,3,x+z)
    for z in (6,10):
        m.bone(f'r{z}',(0,24-13.5,z-8),(45 if z==6 else 0,0,0)); c=met(m.cube(f'r{z}',(-5,-1.5,-1.5),(10,3,3)),CAST,4,z)
        for k in 'FBTD':
            for x in range(0,10,3): c.faces[k].rect(x,0,1,3,'O')
    w=m.b(4,3,1,8,7,1); w.F.stamp(0,0,'mlllllll\nlIIIIIIk\nlrIqIsIk\nlIsIrIrk\nlqrsqrsk\nlsqrrqrk\nkjjjjjji')
    for k in 'RLTD': w.faces[k].rect(0,0,w.faces[k].w,w.faces[k].h,'k')
    cog(m,16,7,8,BRASS,'x',4,2,3,'c'); d=m.b(5.5,10,0,5,5,1); d.F.stamp(0,0,GAUGE)
    for k in 'RLTD': d.faces[k].rect(1,0,max(1,d.faces[k].w-2),1,'j')
    return m
ALL=[el1,cr1,el2,cr2,el3,cr3]
if __name__=='__main__':
    R=json.load(open('/home/user/art/registry.json')); have={b['id'] for b in R['blocks']}
    for f in ALL:
        m=f(); 
        try: m.export()
        except AssertionError: m.w=m.h=128; m.export()
        if m.id not in have: R['blocks'].append({'id':m.id,'glass':True} if False else {'id':m.id,'type':'machine'} if False else {'id':m.id})
    json.dump(R,open('/home/user/art/registry.json','w'),indent=1)
