"""eight more creatures of Mars"""
from bicho import *
from bicho_lua2 import hide,pair
from ruido import noise
import sys
RU=dict(a='#3E1710',b='#642818',c='#8C3E22',d='#B25A30',e='#CF7C48',f='#E6A672',g='#F6D4A8',k='#140A08',w='#FFFFFF')
R='abcdefg'
def four(m,mk,xs,zs,y,h,**k): pass
def fox():
    P=dict(RU,h='#2A1C1E',i='#46302E',j='#6A4C44',q='#F0A494'); m=Model('dust_fox',64,64,P,[R,'hij'])
    m.bone('body',(0,14.5,0)); b=hide(m.cube('body',(-2.5,-3,-6),(5,5,12)),(-2,0,-6),1,3.6,3); hide(m.cube('body',(-3,-3.5,-6.5),(6,5,5)),(-3,0,-6),2,4,2.5); b.D.rect(0,0,5,12,'g'); [f.rect(0,4,12,1,'f') for f in (b.L,b.R)]
    for x in range(1,11,3): b.T.rect(2,x,1,2,'c')
    m.bone('head',(0,-3,-6),(0,0,0),'body'); h=hide(m.cube('head',(-3,-3,-4),(6,5,5)),(-3,0,0),3,4,2.5); h.F.stamp(0,0,'edeede\ndedded\nfkddkf\ngfeefg\n.gggg.'.replace('.','f')); h.F.stamp(1,1,'w....w'[:0] or 'd'); 
    for f,l in ((h.L,1),(h.R,0)): f.rect(0,3,5,2,'g'); f.set(0 if l else 4,2,'k')
    n=m.cube('head',(-1,-.5,-7),(2,2,3)); n.fill(R,5,1); n.F.stamp(0,0,'kk\ngg'); n.T.stamp(0,0,'ee\nee\nkk'); n.D.rect(0,0,2,3,'g')
    E=None
    for s,sx in pair():
        m.bone('ear_'+s,(sx*2,-2.5,-1),(0,sx*-16,sx*20),'head'); 
        c=m.cube('ear_'+s,(-6 if sx<0 else -1,-8,0),(7,9,1),mirror=sx>0,**({'share':E} if E else {}))
        if not E:
            E=c; F='''
.ee....
edqe...
edqqe..
eqqpqe.
eqcqpqe
.eqcqqe
.eqqcqe
..eqqqe
...eee.'''.replace('p','q'); c.F.stamp(0,0,F.replace('q','f').replace('c','e').replace('d','g')); c.B.stamp(0,0,'\n'.join(r[::-1] for r in F.strip().replace('q','d').split('\n'))); c.L.stamp(0,3,'d\nd\nd\nd\nd'); c.T.rect(1,0,2,1,'e')
    m.bone('tail_right_1',(-1.2,-2,6),(-24,-18,0),'body'); m.bone('tail_right_2',(0,0,6),(-14,0,0),'tail_right_1'); m.bone('tail_left_1',(1.2,-2,6),(-24,18,0),'body'); m.bone('tail_left_2',(0,0,6),(-14,0,0),'tail_left_1')
    T=hide(m.cube('tail_right_1',(-1.5,-1.5,0),(3,3,6)),(0,0,0),5,3.8,2.5); T2=m.cube('tail_right_2',(-2,-2,-1),(4,4,8)); hide(T2,(0,0,0),6,4,2.5)
    for k in 'LRT':
        f=T2.faces[k]
        if k=='T': f.rect(0,0,4,3,'g'); f.stamp(0,3,'g.gg')
        else: x=5 if k=='L' else 0; f.rect(x,0,3,4,'g'); f.set(4 if k=='L' else 3,1,'g'); f.set(4 if k=='L' else 3,3,'g')
    T2.B.rect(0,0,4,4,'g')
    m.cube('tail_left_1',(-1.5,-1.5,0),(3,3,6),mirror=True,share=T); m.cube('tail_left_2',(-2,-2,-1),(4,4,8),mirror=True,share=T2)
    L=None
    for a,z in (('front',-4.5),('back',4.5)):
        for s,sx in pair():
            m.bone(f'leg_{a}_{s}',(sx*1.8,1.5,z),(0,0,0),'body')
            if not L: L=m.cube(f'leg_{a}_{s}',(-1,0,-1),(2,8,2)); L.fill(R,3,4); [L.faces[k].stamp(0,4,'ih\nhh\nhh\nhi') for k in 'FBRL']; L.D.rect(0,0,2,2,'h')
            else: m.cube(f'leg_{a}_{s}',(-1,0,-1),(2,8,2),mirror=sx>0,share=L)
    return m,(36,14)
def sail():
    P=dict(RU,o='#5A6430',p='#8A9040',q='#C0B45C',r='#EAD88C',s='#FFF4C0'); m=Model('sail_crab',64,32,P,[R,'opqrs'])
    m.bone('body',(0,20,0)); b=m.cube('body',(-4,-1,-3),(8,2,6)); b.fill(R,3,1); t=m.cube('body',(-3,-2,-2),(6,1,4)); t.fill(R,4,2); t.T.stamp(0,0,'gffffg\nfeccef\nfecdef\ngffffg'); b.F.stamp(0,0,'fkeefkee'[:0] or 'feekkeef')
    # a dry translucent leaf on its back, veins to every tip
    m.bone('sail',(0,-2,.5),(0,18,0),'body'); L=m.cube('sail',(-5,-12,0),(10,12,0)); L.F.stamp(0,0,'''
......s...
....srrs..
...srqprs.
..srqrprq.
.srrqpqrs.
.rqrppprrs
srrqpqrqrs
.rrqpprqr.
.srrqpqrs.
..srqprs..
...srps...
....po....''')
    for s,sx in pair():
        m.bone('eye_'+s,(sx*1.5,-1,-3),(18,0,sx*8),'body'); e=m.cube('eye_'+s,(-.5,-3,-.5),(1,3,1)); e.fill(R,4,1); [e.faces[k].set(0,0,'k') for k in 'FBRL']; e.T.set(0,0,'w')
        m.bone('claw_'+s,(sx*4,0,-3),(0,sx*30,0),'body'); c=m.cube('claw_'+s,(-1.5,-1.5,-4),(3,2,4)); c.fill(R,4,6); c.F.stamp(0,0,'gkg\nfkf'); c.T.rect(1,2,1,2,'k')
        for i,z in enumerate((-1.5,.5,2.5),1):
            n=f'leg_{s}_{i}'; m.bone(n,(sx*4,.5,z),(0,sx*(16-i*14)*-1 if False else sx*(28-i*14),sx*38),'body'); c=m.cube(n,(-5 if sx<0 else 0,-.5,-.5),(5,1,1)); c.fill(R,3,i); x=0 if sx<0 else 4; c.F.set(x,0,'g'); c.T.set(x,0,'g'); c.B.set(4-x,0,'g')
    return m,(26,15)
def goat():
    P=dict(RU,h='#2A1C1E',i='#4A3630',o='#7A6A50',p='#B09C74',q='#DCC89C'); m=Model('cliff_goat',64,64,P,[R,'opq','hi']); B=['f','e','e','c','g','d','d','b','e','f','c','c','d']
    def strata(c,oy,s=0):
        """same bands as the canyon wall, bent a little"""
        def fn(X,Y,Z,k):
            y=Y+oy+.9*math.sin((X+Z)*.45+s); ch=B[int(y//1.3)%13]; i=R.index(ch)+(k=='T')-(k=='D'); n=(X*7+Y*3+Z*5)%11; i+= (n==0)-(n==5); return R[max(0,min(6,i))]
        return c.each(fn)
    m.bone('body',(0,13,0)); strata(m.cube('body',(-4,-5,-7),(8,8,14)),0); strata(m.cube('body',(-3,-6,-5),(6,1,10)),12); 
    m.bone('neck',(0,-3,-6),(-24,0,0),'body'); strata(m.cube('neck',(-2.5,-7,-2),(5,8,5)),3,1); m.bone('head',(0,-6,0),(30,0,0),'neck'); h=strata(m.cube('head',(-2.5,-4,-6),(5,5,7)),5,2); sn=m.cube('head',(-2,-2,-8),(4,3,2)); sn.fill(R,5,1); sn.F.stamp(0,1,'kffk\ngbbg')
    for f,l in ((h.L,1),(h.R,0)): x=2 if l else 4; f.set(x,1,'q'); f.set(x+(1 if l else -1),1,'k'); f.rect(min(x,x+(1 if l else -1)),0,2,1,'b')
    bd=m.cube('head',(-1,1,-7),(2,3,1)); bd.fill(R,5,2,vert=True)
    H=None
    for s,sx in pair():
        m.bone('ear_'+s,(sx*2.5,-2.5,-1),(0,0,sx*20),'head'); c=m.cube('ear_'+s,(-3 if sx<0 else 0,0,-.5),(3,1,2)); c.fill(R,4,1)
        # stepped horns: three blocks going up and back like stairs
        m.bone('horn_'+s,(sx*1.5,-4,-2),(-6,0,sx*10),'head')
        for i,(y,z,w) in enumerate(((-3,-1.5,3),(-5,.5,3),(-7,2.5,2))):
            c=m.cube('horn_'+s,(-1 if w>2 else -.5,y,z),(2 if w>2 else 1,3,w)); c.fill('opq',1,i); [c.faces[k].rect(0,0,c.faces[k].w,1,'q') for k in 'FBRL']; [c.faces[k].rect(0,2,c.faces[k].w,1,'o') for k in 'FBRL']; c.T.rect(0,0,c.T.w,c.T.h,'q')
    m.bone('tail',(0,-4,7),(-40,0,0),'body'); c=m.cube('tail',(-1,-1,0),(2,2,3)); c.fill(R,5,1)
    L=None
    for a,z in (('front',-5),('back',5)):
        for s,sx in pair():
            n=f'leg_{a}_{s}'; m.bone(n,(sx*2.5,2,z),(0,0,0),'body')
            if not L: L=strata(m.cube(n,(-1.5,0,-1.5),(3,7,3)),8); F=m.cube(n,(-2,6,-2),(4,3,4)); F.fill('hi',1,1); F.F.stamp(0,0,'iihi\nikki\nhkkh'); F.D.stamp(0,0,'qppq\npkkp\npkkp\nqppq')
            else: m.cube(n,(-1.5,0,-1.5),(3,7,3),mirror=sx>0,share=L); m.cube(n,(-2,6,-2),(4,3,4),mirror=sx>0,share=F)
    return m,(44,10)
def shrimp():
    P=dict(a='#8A5A78',b='#B47E98',c='#D8A8B8',d='#F0D0D6',e='#FBECEC',f='#FFFFFF',o='#6E90B0',p='#A8CCE0',q='#E4F8FF',k='#1A1420'); I='abcdef'; m=Model('frost_shrimp',32,32,P,[I,'opq']); m.g=dict(q='#304850',f='#3A3840')
    par=None; pv=(0,20,-3); 
    for i,(w,h,l,rx) in enumerate(((4,4,4,0),(4,3,2,-4),(3,3,2,-6),(3,2,2,8),(2,2,2,14)),1):
        n=f'segment_{i}'; m.bone(n,pv,(rx,0,0),par); par=n; pv=(0,0,l); c=m.cube(n,(-w/2,-h/2-.5,0),(w,h,l)); c.fill(I,3,i); c.T.rect(0,0,w,1,'f'); 
        for f in (c.L,c.R): f.rect(0,0,f.w,1,'e'); f.rect(0,f.h-1,f.w,1,'b'); f.set(1 if f.w>2 else 0,1,'q')
    m.bone('tail_fan',(0,0,2),(-10,0,0),par); c=m.cube('tail_fan',(-2.5,-.5,0),(5,0,3)); c.T.stamp(0,0,'qe.eq\npdedp\n.cdc.')
    m.bone('head',(0,0,0),(0,0,0),'segment_1'); c=m.cube('head',(-1.5,-2,-2),(3,3,2)); c.fill(I,4,8); c.F.stamp(0,0,'fef\nkdk\ncbc'); r=m.cube('head',(-.5,-2.5,-4),(1,1,3)); r.fill('opq',2,1)
    L=None
    for s,sx in pair():
        m.bone('antenna_'+s,(sx*1,-1,-2),(-20,sx*-24,0),'head'); a=m.cube('antenna_'+s,(0,0,-6),(0,1,6)); a.R.stamp(0,0,'dcdced')
        for i in range(1,6):
            n=f'leg_{s}_{i}'; m.bone(n,(sx*1.2,1,.3+(i-1)*1.05-(1 if i>3 else 0)*0),(16-i*7,0,sx*22),'segment_1'); 
            if not L: L=m.cube(n,(-.5,0,-.5),(1,3,1)); [L.faces[k].stamp(0,0,'d\nc\na') for k in 'FBRL']
            else: m.cube(n,(-.5,0,-.5),(1,3,1),mirror=sx>0,share=L)
    # dry ice crust that smokes
    for x,y,z in ((-1.5,-3.5,1),(.5,-3.2,2)): c=m.cube('segment_1',(x,y,z),(1,1,1)); c.fill('opq',2,1)
    return m,(18,20)
def tusker():
    P=dict(a='#1C1719',b='#2E2628',c='#443A3A',d='#5C4F4C',e='#776760',f='#96847A',g='#B8A596',o='#122C70',p='#1F50B4',q='#3E86E8',r='#8CC4FF',s='#E0F4FF',t='#4A1A10',u='#8A3A20',k='#0A0808',w='#FFD890'); B='abcdefg'; m=Model('olympus_tusker',256,256,P,[B,'opqrs','tu']); m.g=dict(q='#0C2048',r='#20406A',w='#FFC060')
    def bas(c,o,s=0,lv=2.6):
        """cracked basalt hide: plates split by dark seams, worn pale on the ridges, rust in the deep folds"""
        q=random.Random(s); w,h,d=c.s
        def cell(x,y,z):
            best=(9e9,0);sec=9e9;S=5.2
            X,Y,Z=x/S,y/S,z/S; ix,iy,iz=math.floor(X),math.floor(Y),math.floor(Z)
            for i in(-1,0,1):
                for j in(-1,0,1):
                    for l in(-1,0,1):
                        a,b_,e=ix+i,iy+j,iz+l; hsh=random.Random((a*73856093)^(b_*19349663)^(e*83492791)); D=(a+hsh.random()-X)**2+(b_+hsh.random()-Y)**2+(e+hsh.random()-Z)**2; v=hsh.random()
                        if D<best[0]: sec=best[0]; best=(D,v)
                        elif D<sec: sec=D
            return math.sqrt(sec)-math.sqrt(best[0]),best[1]
        def fn(X,Y,Z,k):
            x,y,z=X+o[0]+.5,Y+o[1]+.5,Z+o[2]+.5; e,v=cell(abs(x),y,z)
            if e<.10: return 't' if noise(x/6,y/6,z/6)>.64 else 'a'
            n=noise(x/3,y/3,z/3); t=lv+(v-.5)*1.7+(k=='T')*1.2-(k=='D')*1.4+(e<.22)*-.6+(.30<e<.42 and y%5<2)*.9+(n>.66)*.7
            return B[max(0,min(6,int(round(t))))]
        return c.each(fn)
    def bx(bone,o,p,size,s=0,lv=2.6): return bas(m.cube(bone,tuple(a-b for a,b in zip(p,o)),size),p,s,lv)
    O=(0,-6,0); m.bone('body',O); bx('body',O,(-14,-20,-16),(28,26,36),1); bx('body',O,(-11,-26,-18),(22,6,24),2,3); bx('body',O,(-7,-29,-14),(14,3,14),3,3.4); bx('body',O,(-16,-14,-12),(2,16,26),4); bx('body',O,(14,-14,-12),(2,16,26),5); bx('body',O,(-10,6,-12),(20,3,26),6,1.8)
    OH=(0,-14,-17); m.bone('head',(0,-8,-17),(6,0,0),'body'); h=bx('head',OH,(-9,-27,-31),(18,20,15),7,2.8); bx('head',OH,(-7,-31,-29),(14,4,11),8,3.3); bx('head',OH,(-10,-22,-33),(20,3,3),9,3.4)
    for f,l in ((h.L,1),(h.R,0)):
        x=lambda i:i if l else 14-i
        for a,b,c in ((3,8,'k'),(4,8,'k'),(5,8,'k'),(3,9,'w'),(4,9,'k'),(5,9,'k'),(2,9,'f'),(6,9,'f'),(3,10,'e'),(4,10,'f'),(5,10,'e'),(3,7,'a'),(4,7,'a'),(5,7,'a')): f.set(x(a),b,c)
    # trunk chain
    pv=(0,6,-14); par='head'; 
    for i,(w,l) in enumerate(((9,9),(7,9),(6,8),(5,7)),1):
        n=f'trunk_{i}'; m.bone(n,pv,((-8,6,8,14)[i-1],0,0),par); c=bas(m.cube(n,(-w/2,0,-w/2),(w,l,w)),(-w//2,i*9,0),10+i,2.6); par=n; pv=(0,l-1,0)
        for k in 'FBRL':
            for y in range(2,l,3): c.faces[k].rect(0,y,w,1,'a' if y%2 else 'b')
    # four cobalt tusks, two long, two short
    for s,sx in pair():
        for nm,x,y,z,seg,rx,ry in (('tusk_upper_'+s,6,2,-13,((4,9),(3,9),(2,7)),-70,14),('tusk_lower_'+s,4,7,-10,((3,6),(2,6)),-52,4)):
            par='head'; pv=(sx*x,y,z); 
            for j,(w,l) in enumerate(seg,1):
                n=f'{nm}_{j}'; m.bone(n,pv,((rx if j==1 else -26),(sx*-ry if j==1 else 0),0),par); c=m.cube(n,(-w/2,0,-w/2),(w,l,w)); par=n; pv=(0,l-.6,0)
                for k in 'FBRL':
                    f=c.faces[k]
                    for yy in range(l):
                        for xx in range(w): t=j-1+yy/l*1.3+(xx==0)*1.2-(xx==w-1)*.8+((yy*3+xx*5)%7==0)*.9; f.set(xx,yy,'opqrs'[max(0,min(4,int(round(t))))])
                c.D.rect(0,0,w,w,'s' if j==len(seg) else 'q'); c.T.rect(0,0,w,w,'p')
        m.bone('ear_'+s,(sx*9,-9,-6),(0,sx*28,0),'head'); c=bas(m.cube('ear_'+s,(-1 if sx>0 else -1,0,0),(2,12,9)),(sx*9,-22,-20),20,2.4)
    LG=None
    for a,z in (('front',-10),('back',13)):
        for s,sx in pair():
            n=f'leg_{a}_{s}'; m.bone(n,(sx*8.5,10,z),(0,0,0),'body')
            if not LG: LG=bas(m.cube(n,(-5,0,-5),(10,20,10)),(-13,4,-15),30,2.4); LG2=bas(m.cube(n,(-6,15,-6),(12,5,12)),(-14,18,-16),31,2.8); LG2.F.stamp(1,3,'fg.fgf.gf.'); LG2.F.stamp(1,4,'gg.ggg.gg.')
            else: m.cube(n,(-5,0,-5),(10,20,10),mirror=sx>0,share=LG); m.cube(n,(-6,15,-6),(12,5,12),mirror=sx>0,share=LG2)
    m.bone('tail',(0,-8,20),(14,0,0),'body'); c=bas(m.cube('tail',(-1.5,0,-1),(3,14,3)),(0,0,0),40,2.6)
    return m,(110,-4)
def ghost():
    P=dict(a='#7A5638',b='#A8794C',c='#D2A268',d='#ECC88E',e='#FBE6BA',f='#FFFBEA',o='#C8E4F0',p='#F4FCFF',k='#2A1C18'); D='abcdef'; m=Model('lake_ghost',64,64,P,[D,'op']); m.g=dict(c='#241608',d='#4A3416',e='#7A6030',f='#C0AC78',o='#88A8B8',p='#D8ECF4')
    def dust(c,z0,seed,fade=0):
        """fish of dust: skin breaks up into grains towards the tail; the bright spine shows through"""
        q=random.Random(seed); w,h,d=c.s
        def fn(X,Y,Z,k):
            z=Z+z0; n=noise(X/2+seed,Y/2,z/3)
            if k in 'RL':
                if abs(Y-h//2)<.6: return 'p' if z%3 else 'o'                       # spine
                if z%3==1 and 1<=Y<h-1: return 'o' if n>.35 else 'f'                # ribs
            if q.random()<max(0,(z-10)/34)+fade: return None
            v=3+(k=='T')*1.2-(k=='D')*1.2+(n>.6)-(n<.4)+(Y<1)-(Y>h-2)*1; return D[max(0,min(5,int(round(v))))]
        return c.each(fn)
    m.bone('body',(0,16,-4)); dust(m.cube('body',(-2.5,-4,-3),(5,8,9)),0,1); dust(m.cube('body',(-1.5,-5,-2),(3,1,7)),0,2); dust(m.cube('body',(-1.5,4,-1),(3,1,6)),0,3)
    m.bone('head',(0,0,-3),(0,0,0),'body'); h=m.cube('head',(-2,-3,-5),(4,6,5)); h.fill(D,3,3); h.L.stamp(0,1,'..e..\n.fkf.\n..e..'); h.R.stamp(0,1,'..e..\n.fkf.\n..e..'); sn=m.cube('head',(-1.5,-1,-7),(3,3,2)); sn.fill(D,4,5); sn.F.stamp(0,1,'kkk')
    m.bone('jaw',(0,2,-1),(10,0,0),'head'); j=m.cube('jaw',(-1.5,0,-5),(3,1,5)); j.fill(D,3,6)
    par='body'; pv=(0,0,6)
    for i,(w,hh,l) in enumerate(((4,7,6),(3,5,6),(2,3,6)),1): n=f'tail_{i}'; m.bone(n,pv,(0,0,0),par); dust(m.cube(n,(-w/2,-(hh//2)-.5,0),(w,hh,l)),9+(i-1)*6,4+i); par=n; pv=(0,0,l)
    m.bone('tail_fin',(0,0,6),(0,0,0),par); f=m.cube('tail_fin',(0,-6,-1),(0,12,8)); f.R.stamp(0,0,'fe......\n.fedc...\nf.fecb..\n..fedcb.\n...edccb\n.f..edcb\n..f.edcb\n...fdccb\n..fedcb.\nf.fecb..\n.fedc...\nfe..f...')
    f=m.cube('body',(0,-10,-2),(0,5,10)); f.R.stamp(0,0,'..fe......\n.fedce....\nfedcdced..\n.edcbdcdce\nedcbcbcdcd')
    for s,sx in pair(): m.bone('fin_'+s,(sx*2.5,1,-1),(0,sx*28,sx*24),'body'); f=m.cube('fin_'+s,(-5 if sx<0 else 0,0,0),(5,0,6),mirror=sx>0); f.T.stamp(0,0,'fe...\n.fed.\nfeddc\n.fdcc\n..ecb\n...cb')
    return m,(40,14)
def viper():
    P=dict(a='#8A8494',b='#B8B4C0',c='#DCDAE0',d='#F4F2F2',e='#FFFFFF',o='#1C4E8A',p='#2C8CC8',q='#3CD0C0',r='#8CF0A0',s='#F0A0D8',k='#1C1424',t='#C83C6C'); O='abcde'; m=Model('opal_viper',128,32,P,[O,'opqrs']); m.g=dict(o='#050E1A',p='#0A2A3A',q='#0E443E',r='#2C5838',s='#503048')
    def scal(c,z0,ks='FBRLTD'):
        def fn(X,Y,Z,k):
            z=Z+z0
            if k=='D': return 'b' if z%2 else 'c'
            u=(X if k in 'TFB' else Y); q=(z+(u%2))%4; n=noise(u/2.5,z/5,3)
            if q==0: return 'opqrs'[int(noise(z/6,u/3,8)*5.6)%5] if n>.30 else 'a'
            if q==1: return 'pqrsp'[int(noise(z/5+4,u/3,2)*5.6)%5] if n>.58 else 'c'
            return 'e' if q==2 else 'd'
        return c.each(fn,ks)
    par=None; pv=(0,22,-6); yaw=(0,34,40,-10,-48,-44,6,40,30)
    for i,(w,h) in enumerate(((4,3),(4,3),(5,4),(5,4),(5,4),(4,3),(3,3),(2,2),(2,2)),1):
        n=f'body_{i}'; m.bone(n,pv,(0,yaw[i-1],0),par); scal(m.cube(n,(-w/2,2-h if i>1 else 2-h,-.5),(w,h,6)),i*5); par=n; pv=(0,0,5)
    r=m.bone('rattle',(0,1,5),(0,0,0),par); c=m.cube('rattle',(-.5,-1,0),(1,1,4)); c.fill('opqrs',2,1)
    m.bone('neck',(0,1,0),(-38,0,0),'body_1'); scal(m.cube('neck',(-1.5,-3,-6),(3,3,7)),40); m.bone('head',(0,-1.5,-5.5),(40,0,0),'neck')
    h=scal(m.cube('head',(-3.5,-1.5,-4),(7,2,5)),50); h2=scal(m.cube('head',(-2.5,-1.5,-7),(5,2,3)),55); h3=m.cube('head',(-1.5,-2.5,-3),(3,1,3)); h3.fill(O,4,2)
    for f,l in ((h.L,1),(h.R,0)): f.set(0 if l else 4,0,'t'); f.set(1 if l else 3,0,'k'); f.rect(0,1,5,1,'k')
    h2.F.stamp(0,0,'dkdkd\nkkkkk'); m.bone('jaw',(0,.5,0),(8,0,0),'head'); j=m.cube('jaw',(-3,0,-6.5),(6,1,6)); j.fill(O,1,3); j.T.rect(0,0,6,6,'t'); j.T.stamp(0,5,'e....e')
    m.bone('tongue',(0,.2,-6),(0,0,0),'head'); c=m.cube('tongue',(-1,0,-3),(2,0,4)); c.T.stamp(0,0,'t.\n.t\nt.\nt.'.replace('.','.')); c.T.stamp(0,0,'tt\ntt\ntt\n..'); c.T.stamp(0,3,'t.')
    return m,(46,18)
def crow():
    P=dict(a='#0E0C12',b='#1A1822',c='#282634',d='#3A394C',e='#565870',f='#7E829C',o='#8A7A62',p='#C0AE90',q='#E6D8BC',r='#FAF2DE',s='#FF3A28',t='#7A1810',k='#050408'); B='abcdef'; m=Model('storm_crow',64,64,P,[B,'opqr']); m.g=dict(s='#FF3A28',t='#5A100A')
    m.bone('body',(0,16.8,0),(-16,0,0)); b=m.cube('body',(-2.5,-3,-4),(5,5,9)); b.fill(B,2,1,dens=.3); b2=m.cube('body',(-3,-2.5,-3),(6,4,5)); b2.fill(B,2,2,dens=.3)
    for f in (b.T,): [f.rect(x,y,1,2,'d') for x,y in ((1,1),(3,2),(2,4),(0,5),(4,6),(1,7))]
    m.bone('head',(0,-3,-4),(16,0,0),'body'); h=m.cube('head',(-2,-3,-3),(4,4,4)); h.fill(B,2,3)
    # bone mask, laid over the face, long beak
    k=m.cube('head',(-2.5,-3.5,-3.6),(5,4,1)); k.F.stamp(0,0,'qrrrq\nrsqsr\nqtqtq\n.pqp.'); k.T.rect(0,0,5,1,'q'); k.L.stamp(0,0,'q\nr\nq'); k.R.stamp(0,0,'r\nq\np'); k.B.stamp(0,0,'ooooo\nooooo\nooooo\n.ooo.')
    bk=m.cube('head',(-1,-1,-7.5),(2,2,4)); bk.fill('opqr',2,2); bk.T.stamp(0,0,'pq\nqr\nqr\nqr'); m.bone('jaw',(0,1,-3),(8,0,0),'head'); j=m.cube('jaw',(-.5,0,-3.5),(1,1,4)); j.fill('opqr',1,2)
    cr=m.cube('head',(0,-6,-1),(0,4,5)); cr.R.stamp(0,0,'f....\nef.f.\n.eded\n..ccc')
    WW='''
.cddccc....
cbbdddcccc.
bbbcbbdddcc
cbbbcbbbddf
.cbcbccbcef
..c.cbdc.ef
....c.e..f.'''.strip().split('\n')
    for s,sx in pair():
        for nm,z,ry,rz,y in (('wing_front_'+s,-2,-14,-20,-2),('wing_back_'+s,2,26,-8,-1)):
            m.bone(nm,(sx*2.5,y,z),(0,sx*ry,sx*rz),'body'); c=m.cube(nm,(-11 if sx<0 else 0,0,-2),(11,0,7),mirror=sx>0)
            for y_ in range(7):
                for x in range(11):
                    ch=WW[y_][10-x]
                    if ch!='.': c.T.set(x,6-y_,ch)
        m.bone('leg_'+s,(sx*1.3,2,1),(16,0,0),'body'); c=m.cube('leg_'+s,(-.5,0,-.5),(1,4,1)); c.fill('opqr',0,1); c=m.cube('leg_'+s,(-1,4,-2),(2,1,3)); c.fill('opqr',0,2); c.T.stamp(0,0,'oo\no.\no.'.replace('.','p'))
    m.bone('tail',(0,-1.5,5),(-8,0,0),'body'); t=m.cube('tail',(-2.5,0,0),(5,0,7)); t.T.stamp(0,0,'f.e.f\needed\nddcdd\nccdcc\nbccdb\n.bcb.\n.bbb.')
    return m,(38,15)
ALL=[fox,sail,goat,shrimp,tusker,ghost,viper,crow]
if __name__=='__main__':
    for f in ALL:
        if len(sys.argv)>1 and f.__name__ not in sys.argv[1:]: continue
        m,(sp,cy)=f(); m.build().sheet(sp,cy,ground=(170,96,60),views=((25,10),(205,28)),W=330)
        P=np.array([p for q in m.quads() for p in(q[0],q[0]+q[1]+q[2])]); print('   chao em',P.max(0)[1].round(1),'(24)')
