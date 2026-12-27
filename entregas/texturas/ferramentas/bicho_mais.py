"""nine more: Venus, Europa, asteroid belt"""
from bicho import *
from bicho_lua2 import hide,pair
from ruido import noise
import sys
def clampi(r,v): return r[max(0,min(len(r)-1,int(round(v))))]
def drake():
    P=dict(a='#5A3A10',b='#8A6014',c='#B88A1C',d='#DDB52C',e='#F2D850',f='#FFF29A',o='#6A2414',p='#A8401C',q='#E0742C',r='#FFB45A',h='#2A1710',i='#4A2C1C',k='#140A06',w='#FFFFFF'); Y='abcdef'; m=Model('sulfur_drake',128,64,P,[Y,'opqr','hi']); m.g=dict(q='#8A3A10',r='#E08838')
    def sc(c,s,lv=3):
        def fn(X,Yy,Z,k):
            u=X if k in'TDFB' else Yy; q=(Z+(u%2)*1)%3; v=lv+(k=='T')*.8-(k=='D')*1.4+(q==0)*-.9+(q==1)*.4+(noise(X/3+s,Yy/3,Z/3)-.5)*2.4
            if k in'RL' and Yy>=c.s[1]-1: v+=1
            return clampi(Y,v)
        return c.each(fn)
    m.bone('body',(0,16,0)); b=sc(m.cube('body',(-4,-4,-6),(8,7,13)),1); [b.D.rect(1,y,6,1,'e' if y%2 else 'd') for y in range(13)]
    for i,z in enumerate((-5,-1,3)): c=m.cube('body',(-.5,-6 if i<2 else -5,z),(1,2 if i<2 else 1,3)); c.fill('opqr',1,i)
    m.bone('neck',(0,-2,-5),(-22,0,0),'body'); sc(m.cube('neck',(-2.5,-3,-6),(5,5,7)),2); m.bone('throat',(0,1,-3),(0,0,0),'neck'); t=m.cube('throat',(-3,-1,-3),(6,5,6)); t.each(lambda X,Yy,Z,k:'r' if (Yy+Z)%3==0 else 'q' if noise(X/2,Yy/2,Z/2)>.45 else 'p')
    m.bone('head',(0,-1,-6),(22,0,0),'neck'); h=sc(m.cube('head',(-3,-3,-4),(6,4,5)),3); s=sc(m.cube('head',(-2,-1.5,-9),(4,2,5)),4); s.F.stamp(0,0,'keek'); s.T.stamp(0,0,'k..k')
    for f,l in((h.L,1),(h.R,0)): f.rect(1 if l else 2,1,2,1,'w' if 0 else 'r'); f.set(1 if l else 3,1,'k'); f.rect(0,0,5,1,'b')
    m.bone('jaw',(0,.8,-3),(8,0,0),'head'); j=m.cube('jaw',(-2,0,-5.5),(4,1,6)); j.fill(Y,4,2); j.T.rect(0,0,4,6,'p'); j.T.stamp(0,0,'f..f\n....\nf..f')
    par='body'; pv=(0,-1,7)
    for i,(w,l) in enumerate(((5,6),(3,6),(2,6)),1): n=f'tail_{i}'; m.bone(n,pv,(-6 if i==1 else 5,0,0),par); sc(m.cube(n,(-w/2,-w/2,0),(w,w,l)),4+i); par=n; pv=(0,0,l)
    m.bone('tail_fin',(0,0,5),(0,0,0),par); f=m.cube('tail_fin',(-4,0,0),(8,0,7)); f.T.stamp(0,0,'..q..q..\n.pq..qp.\npqqqqqqp\npqpqqpqp\n.pqppqp.\n..pqqp..\n...pp...')
    W=None
    for n,sx in pair():
        m.bone('horn_'+n,(sx*2,-3,1),(30,0,sx*14),'head'); c=m.cube('horn_'+n,(-.5,-3,-.5),(1,3,1)); c.fill('hi',1,1)
        m.bone('wing_'+n+'_1',(sx*4,-3,-3),(0,sx*-6,sx*-12),'body'); m.bone('wing_'+n+'_2',(sx*7,0,0),(0,sx*-14,sx*16),'wing_'+n+'_1')
        if not W:
            W=m.cube('wing_right_1',(-7,-1,-2),(7,2,3)); sc(W,8); A=m.cube('wing_right_1',(-7,0,1),(7,0,8)); B=m.cube('wing_right_2',(-8,0,-1),(8,0,9)); C=m.cube('wing_right_2',(-8,-.5,-1.5),(8,1,1)); sc(C,9,4)
            A.T.stamp(0,0,'.pqpqp.\n.pqpqpp\npqqpqqp\npqrpqqp\nqqrqqrq\nqrrqrrq\ndddcddc\nbbbabba'.replace('b','c').replace('a','c')); B.T.stamp(0,0,'......pp\n....pppq\n..ppqqpq\n.pqqqpqq\n.pqrqpqr\npqqrqqrr\npqrrqqrq\nqqrqqrrq\nddddcddc')
        else: m.cube('wing_left_1',(0,-1,-2),(7,2,3),mirror=True,share=W); m.cube('wing_left_1',(0,0,1),(7,0,8),mirror=True,share=A); m.cube('wing_left_2',(0,0,-1),(8,0,9),mirror=True,share=B); m.cube('wing_left_2',(0,-.5,-1.5),(8,1,1),mirror=True,share=C)
    L=None
    for a,z in(('front',-4),('back',4)):
        for n,sx in pair():
            g=f'leg_{a}_{n}'; m.bone(g,(sx*3.5,2,z),(0,0,0),'body')
            if not L: L=sc(m.cube(g,(-1.5,0,-1.5),(3,5,3)),12); F=m.cube(g,(-2,5,-3),(4,1,5)); F.fill(Y,3,3); F.T.stamp(0,4,'hdhh'); F.F.stamp(0,0,'hdhh')
            else: m.cube(g,(-1.5,0,-1.5),(3,5,3),mirror=sx>0,share=L); m.cube(g,(-2,5,-3),(4,1,5),mirror=sx>0,share=F)
    return m,(46,15)
def petal():
    P=dict(a='#8A5A34',b='#C08A54',c='#E2B880',d='#F4DCB0',e='#FFF2D6',f='#FFFFFF',o='#A83C48',p='#D8707A',q='#F4AEA4',s='#4A5A1C',t='#74882C',u='#A8B84C',v='#C8F0D8'); C='abcdef'; m=Model('acid_petal',128,64,P,[C,'opq','stu'],); m.g=dict(v='#60A880',f='#201C18')
    m.bone('body',(0,6,0)); hb=m.cube('body',(-2,-2,-2),(4,4,4)); hb.fill('stu',1,1)
    for i in range(3):
        ry=i*120; m.bone(f'petal_{i+1}',(0,0,0),(0,ry,0),'body'); n=f'petal_{i+1}_gas'; m.bone(n,(0,-1,-1),(-16,0,0),f'petal_{i+1}')
        if i==0:
            A=m.cube(n,(-4,-9,-7),(8,9,7)); B=m.cube(n,(-3,-11,-6),(6,2,5)); D=m.cube(n,(-3,-7,-8),(6,6,1))
            def fn(X,Y,Z,k,c=None):
                v=3.2-(Y/9)*1.4+(k=='T')*.8-(k=='D')*1.6+(noise(X/3,Y/4,Z/3)-.5)*1.6
                if X in(1,4,6) and Y>1 and (Y+X)%4: return 'q' if Y<5 else 'p'
                return clampi(C,v)
            A.each(fn); B.each(lambda X,Y,Z,k:clampi(C,4.2-Y*.5+(X%3==0)*-.8)); D.each(lambda X,Y,Z,k:'f' if (X,Y)in((1,1),(1,2),(2,1)) else 'q' if X in(3,5) and Y>1 else clampi(C,4-Y*.35))
        else: m.cube(n,(-4,-9,-7),(8,9,7),share=A); m.cube(n,(-3,-11,-6),(6,2,5),share=B); m.cube(n,(-3,-7,-8),(6,6,1),share=D)
    st=m.cube('body',(-1,-9,-1),(2,7,2)); st.fill('opq',1,2); 
    S=None
    for i in range(3):
        n=f'sepal_{i+1}'; m.bone(n,(0,1,0),(24,60+i*120,0),'body')
        if not S: S=m.cube(n,(-2,0,-7),(4,0,7)); S.T.stamp(0,0,'.uu.\n.tu.\nttut\ntsut\ntsut\n.st.\n.st.')
        else: m.cube(n,(-2,0,-7),(4,0,7),share=S)
    R=None
    for i in range(5):
        a=i*72*math.pi/180; x,z=1.4*math.sin(a),1.4*math.cos(a); m.bone(f'root_{i+1}_1',(round(x,2),2,round(z,2)),(math.cos(a)*10,0,-math.sin(a)*10),'body'); m.bone(f'root_{i+1}_2',(0,6,0),(0,0,0),f'root_{i+1}_1')
        if not R: R=m.cube('root_1_1',(-.5,0,-.5),(1,6,1)); R.fill('stu',1,3,vert=True); R2=m.cube('root_1_2',(-.5,0,-.5),(1,6,1)); [R2.faces[k].stamp(0,0,'t\ns\nt\nb\nc\nv') for k in'FBRL']; R2.D.set(0,0,'v')
        else: m.cube(f'root_{i+1}_1',(-.5,0,-.5),(1,6,1),share=R); m.cube(f'root_{i+1}_2',(-.5,0,-.5),(1,6,1),share=R2)
    return m,(40,8)
def yak():
    P=dict(a='#2E303E',b='#4C5064',c='#747A92',d='#A0A6BA',e='#CCD2DE',f='#F4F8FC',h='#1E1820',i='#3A2E38',j='#5C4A50',o='#6E5430',p='#A88854',q='#DCC48C',k='#08060A',w='#FFB040'); S='abcdef'; m=Model('galena_yak',128,128,P,[S,'hij','opq']); m.g=dict(w='#A06020')
    def nee(c,o,s=0,lv=2.6):
        """cubic lead needles: vertical slivers of different length, each with a bright tip and a dark gap"""
        def fn(X,Y,Z,k):
            x=X+o[0]; z=Z+o[2]; y=Y+o[1]
            if k in'TD': r=random.Random((x//2)*97+(z//2)*31+s); v=lv+(r.random()-.5)*2.6+(1.1 if k=='T' else -1.5)+((x%2==0)and(z%2==0))*.8; return clampi(S,v)
            u=x if k in'FB' else z; r=random.Random(u*131+(7 if k in'FB' else 0)+s); L=r.randint(4,7); q=(y+r.randint(0,6))%L; v=lv+(r.random()-.5)*1.6-(Y/c.s[1])*.9+(1.6 if q==0 else .5 if q==1 else -1.3 if q==L-1 else 0); return clampi(S,v)
        return c.each(fn)
    m.bone('body',(0,8,0)); nee(m.cube('body',(-7,-7,-11),(14,14,22)),(0,0,0)); nee(m.cube('body',(-6,-10,-11),(12,3,13)),(1,-3,0),3,3.1)
    sk=None
    for n,sx in pair():
        m.bone('fringe_'+n,(sx*7,5,0),(0,0,0),'body'); f=m.cube('fringe_'+n,(-.5 if 0 else 0,0,-10),(0,7,20)); r=random.Random(5)
        for x in range(20):
            L=r.randint(3,7)
            for y in range(L): c=clampi(S,2.4+(x%2)*.9-y*.25+(y==L-1)*2); f.R.set(x,y,c); f.L.set(x,y,c)
    m.bone('head',(0,-1,-11),(14,0,0),'body'); h=m.cube('head',(-4,-3,-7),(8,9,7)); h.fill('hij',1,3,dens=.2); nee(m.cube('head',(-5,-5,-7.5),(10,4,7)),(3,0,0),9,3); mz=m.cube('head',(-3,3,-9),(6,4,3)); mz.fill('hij',2,4); mz.F.stamp(0,0,'jjjjjj\nkkjjkk\njjiijj\nihhhhi')
    h.F.set(0,3,'w'); h.F.set(1,3,'k'); h.F.set(7,3,'w'); h.F.set(6,3,'k'); h.L.set(0,3,'w'); h.L.set(1,3,'w'); h.R.set(6,3,'w'); h.R.set(5,3,'w')
    H=None
    for n,sx in pair():
        # horns go out, then turn DOWN
        m.bone('horn_'+n,(sx*5,-3,-4),(0,sx*-10,sx*14),'head')
        if not H: H=[m.cube('horn_right',(-4,-1.5,-1.5),(4,3,3)),m.cube('horn_right',(-6,-1,-1.5),(3,6,3)),m.cube('horn_right',(-5.5,5,-1),(2,4,2))]; H[0].fill('opq',0,1); H[1].fill('opq',1,2); H[2].fill('opq',2,3); [H[1].faces[k].rect(0,y,3,1,'o') for k in'FBRL' for y in(1,3)]
        else: m.cube('horn_left',(0,-1.5,-1.5),(4,3,3),mirror=True,share=H[0]); m.cube('horn_left',(3,-1,-1.5),(3,6,3),mirror=True,share=H[1]); m.cube('horn_left',(3.5,5,-1),(2,4,2),mirror=True,share=H[2])
        m.bone('ear_'+n,(sx*4,1,-2),(0,0,sx*24),'head'); c=m.cube('ear_'+n,(-3 if sx<0 else 0,0,-.5),(3,2,1)); c.fill('hij',1,6)
    m.bone('tail',(0,-5,11),(12,0,0),'body'); c=m.cube('tail',(-1,0,0),(2,6,1)); c.fill('hij',1,1); nee(m.cube('tail',(-1.5,6,-.5),(3,5,2)),(0,0,0),4,3)
    L=None
    for a,z in(('front',-7),('back',7)):
        for n,sx in pair():
            g=f'leg_{a}_{n}'; m.bone(g,(sx*4,7,z),(0,0,0),'body')
            if not L: L=m.cube(g,(-2,0,-2),(4,9,4)); L.fill('hij',1,8); [L.faces[k].rect(0,7,4,2,'k') for k in'FBRL']; L.F.stamp(0,7,'hkkh'); A=nee(m.cube(g,(-2.5,0,-2.5),(5,4,5)),(0,2,0),7,2.4)
            else: m.cube(g,(-2,0,-2),(4,9,4),mirror=sx>0,share=L); m.cube(g,(-2.5,0,-2.5),(5,4,5),mirror=sx>0,share=A)
    return m,(52,8)
def vent():
    P=dict(a='#6A7484',b='#98A4B2',c='#C4CED8',d='#E4EAEE',e='#FAFCFC',o='#7A3010',p='#BC5418',q='#F08A28',r='#FFC45C',k='#1A1E2C',s='#D87A7A'); W='abcde'; m=Model('vent_crab',64,64,P,[W,'opqr']); m.g=dict(p='#30140A',q='#70380C',r='#A87830')
    m.bone('body',(0,19,0)); b=hide(m.cube('body',(-5,-3,-4),(10,4,8)),(-5,0,-4),1,3.2,2.5); b.F.stamp(0,0,'.........\n.k......k.\n..cbkkbc..'); t=hide(m.cube('body',(-4,-4,-3),(8,1,6)),(-4,0,-3),2,3.8,2); fr=m.cube('body',(-5.5,0,-4.5),(11,3,9)); 
    for k in'FBRL':
        f=fr.faces[k]; r=random.Random(ord(k))
        for x in range(f.w):
            for y in range(r.randint(1,3)): f.set(x,y,'d' if x%2 else 'b')
    C=None
    for n,sx in pair():
        m.bone('eye_'+n,(sx*2,-3,-4),(20,0,0),'body'); e=m.cube('eye_'+n,(-.5,-1.5,-.5),(1,2,1)); e.fill(W,3,1); e.F.set(0,0,'k')
        m.bone('arm_'+n,(sx*5,-1,-3),(0,sx*34,sx*-22),'body'); m.bone('claw_'+n,(sx*4,0,0),(0,sx*-58,0),'arm_'+n); m.bone('pincer_'+n,(sx*0,-1,-4),(-14,0,0),'claw_'+n)
        if not C:
            C=[m.cube('arm_right',(-5,-1,-1),(5,2,2)),m.cube('claw_right',(-2,-2,-5),(4,4,6)),m.cube('pincer_right',(-1.5,-1,-4),(3,1,4)),m.cube('claw_right',(-1.5,1,-9),(3,1,4)),m.cube('claw_right',(-2.5,-4,-4),(5,3,5)),m.cube('claw_right',(0,-7,-4),(0,4,5))]
            hide(C[0],(0,0,0),3,3,2); hide(C[1],(0,0,0),4,3.2,2); hide(C[2],(0,0,0),5,3.4,2); hide(C[3],(0,0,0),6,3,2)
            def gar(X,Y,Z,k):  # bacteria garden: orange tufts of uneven height
                hh=random.Random(X*17+Z*5).randint(0,1) if k!='T' else 0
                if Y<hh and k!='T': return None
                return clampi('opqr',2-Y*.6+(noise(X/1.5,Y,Z/1.5)-.5)*3+(k=='T'))
            C[4].each(gar); C[5].R.stamp(0,0,'.r..r\nqr.qr\nqqrqq\npqqpq'); C[5].L.stamp(0,0,'r..r.\nrq.rq\nqqrqq\nqpqqp')
        else:
            for c,(bn,fx) in zip(C,(('arm_left',0),('claw_left',-2),('pincer_left',-1.5),('claw_left',-1.5),('claw_left',-2.5),('claw_left',0))): o=c.f; m.cube(bn,(fx,o[1],o[2]),c.s,mirror=True,share=c)
    L=None
    for i,(z,ry) in enumerate(((-1.5,14),(1,-8),(3.4,-32)),1):
        for n,sx in pair():
            g=f'leg_{n}_{i}'; m.bone(g,(sx*5,0,z),(0,sx*ry,sx*-24),'body'); m.bone(g+'_lower',(sx*4,0,0),(0,0,sx*80),g)
            if not L: L=hide(m.cube(g,(-4,-1,-1),(4,2,2)),(0,0,0),7,3,2); L2=m.cube(g+'_lower',(-5.6,-.5,-.5),(6,1,1)); L2.fill(W,3,2); [L2.faces[k].set(0,0,'k') for k in'FT']
            else: m.cube(g,(-4 if sx<0 else 0,-1,-1),(4,2,2),mirror=sx>0,share=L); m.cube(g+'_lower',(-5.6 if sx<0 else -.4,-.5,-.5),(6,1,1),mirror=sx>0,share=L2)
    return m,(38,17)
def eel():
    P=dict(a='#123048',b='#24587C',c='#4C8CB0',d='#88C0D8',e='#C8ECF4',f='#FFFFFF',r='#FF3848',s='#FF9A94',t='#8A1828',k='#060A14'); m=Model('ribbon_eel',128,64,P,['abcdef','trs']); m.g=dict(r='#FF3848',s='#FF9A94',t='#4A0C14',d='#0C1C24',e='#14282C')
    par=None; pv=(0,18,-40); N=14; yaw=[0,-16,-14,8,26,26,6,-22,-30,-18,10,26,22,8]
    for i in range(1,N+1):
        n=f'body_{i}'; H=(6,8,9,10,10,10,10,9,9,8,7,6,5,4)[i-1]; m.bone(n,pv,(0,yaw[i-1],0),par); par=n; pv=(0,0,8)
        c=m.cube(n,(-.5,-H/2,0),(1,H,8)); r=random.Random(i)
        def fn(X,Y,Z,k):
            if k in'RL':
                if Y in(1,H-2): return 's' if (Z+(Y>1)*2+i*3)%5==0 else 'r'
                if Y in(0,H-1): return 'e' if (Z+i)%3 else 'f'
                if (Z+i*8)%4==0 and Y==H//2: return 'c'
                return None if r.random()<.10 else ('c' if (Z+Y)%5==0 else 'b' if noise(Y/2,Z/3,i)>.5 else 'a' if 0 else 'c')
            return 'd'
        c.each(fn)
        # fins above and below ripple like silk
        if i>1:
            g=m.cube(n,(0,-H/2-3,0),(0,3,8)); t='.f..f...\nedfedf.e\ndcddcded' if i%2 else 'f..f..f.\ndf.edfed\ncdedcddc'; g.R.stamp(0,0,t); g.L.stamp(0,0,'\n'.join(x[::-1] for x in t.split('\n')))
            g=m.cube(n,(0,H/2,0),(0,2,8)); t='dcddcded\n.d..e.d.'; g.R.stamp(0,0,t); g.L.stamp(0,0,'\n'.join(x[::-1] for x in t.split('\n')))
    m.bone('head',(0,0,0),(0,0,0),'body_1'); h=m.cube('head',(-1.5,-3,-6),(3,4,7)); h.fill('abcdef',3,2); 
    for f,l in((h.L,1),(h.R,0)): f.rect(2 if l else 3,1,2,1,'k'); f.set(2 if l else 4,1,'f'); f.rect(0,0,7,1,'r')
    m.bone('jaw',(0,1,0),(12,0,0),'head'); j=m.cube('jaw',(-1,0,-5.5),(2,1,6)); j.fill('abcdef',2,1); j.T.stamp(0,0,'ff\nkk\nff\nkk\nkk\nkk')
    c=m.cube('head',(0,-7,-3),(0,4,6)); c.R.stamp(0,0,'.....r\n...rs.\n.rrt..\nrtrrt.'.replace('t','d')); c.L.stamp(0,0,'r.....\n.sr...\n..drr.\n.drrdr')
    m.bone('tail_fin',(0,0,8),(0,0,0),par); f=m.cube('tail_fin',(0,-3,0),(0,6,8)); t='rf......\nerrf....\ndcedrrf.\ndcedrrf.\nerrf....\nrf......'; f.R.stamp(0,0,'\n'.join(x[::-1] for x in t.split('\n'))); f.L.stamp(0,0,t)
    return m,(74,18)
def skater():
    P=dict(a='#5A6C80',b='#8EA2B4',c='#C0CEDA',d='#E6EEF2',e='#FFFFFF',o='#8A4426',p='#C07048',q='#E8A878',h='#26344A',i='#486482',j='#8CB4D0',k='#0C1220',s='#C8F4FF'); W='abcde'; m=Model('ice_skater',64,64,P,[W,'opq','hijs']); m.g=dict(s='#406878')
    m.bone('body',(0,7.2,0),(-8,0,0)); b=hide(m.cube('body',(-2.5,-3,-4),(5,5,8)),(-2,0,-4),1,3.2,2.2); hide(m.cube('body',(-2,-4,-3),(4,1,6)),(-2,0,-3),2,3.6,2); [b.faces[k].shr(0,3,8,2,-1) for k in'RL']
    for f in(b.L,b.R): f.stamp(1,1,'p.p.p.\n.o.o..')
    m.bone('neck',(0,-2,-4),(-18,0,0),'body'); n=m.cube('neck',(-1,-5,-1),(2,6,2)); n.fill(W,3,1); m.bone('head',(0,-5,0),(26,0,0),'neck'); h=m.cube('head',(-1.5,-3,-2.5),(3,3,4)); h.fill(W,3,2); bk=m.cube('head',(-.5,-1.5,-7.5),(1,1,5)); bk.fill('hij',1,1)
    for f,l in((h.L,1),(h.R,0)): f.set(0 if l else 3,1,'k'); f.set(2 if l else 1,1,'k'); f.rect(0,0,4,1,'p')
    cr=m.cube('head',(0,-6,-1),(0,4,5)); cr.R.stamp(0,0,'e...e\n.d.ec\n.cedc\n..pp.'); cr.L.stamp(0,0,'e...e\nce.d.\ncdec.\n.pp..')
    m.bone('tail',(0,-2,4),(22,0,0),'body'); t=m.cube('tail',(-2.5,0,0),(5,0,6)); t.T.stamp(0,0,'e.e.e\nd.d.d\ndcecd\ncdcdc\n.cbc.\n.bcb.')
    L=None
    for i,(z,ry) in enumerate(((-2.5,42),(0,0),(2.5,-42)),1):
        for s,sx in pair():
            g=f'leg_{s}_{i}'; m.bone(g,(sx*2,0,z),(0,sx*ry,sx*-34),'body'); m.bone(g+'_lower',(sx*9,0,0),(0,0,sx*112),g); m.bone(g+'_blade',(sx*18.3,0,0),(0,0,sx*-78),g+'_lower')
            if not L: L=[m.cube(g,(-9,-1,-1),(9,2,2)),m.cube(g+'_lower',(-19,-.5,-.5),(19,1,1)),m.cube(g+'_blade',(0,-.5,-4),(0,2,8))]; hide(L[0],(0,0,0),3,3,2); L[1].fill(W,3,2); [L[1].faces[k].rect(8,0,2,1,'p') for k in'FBTD']; [f.stamp(0,0,t) for f,t in((L[2].R,'.iiiiiij\nssssssss'),(L[2].L,'jiiiiii.\nssssssss'))]
            else: m.cube(g,(-9 if sx<0 else 0,-1,-1),(9,2,2),mirror=sx>0,share=L[0]); m.cube(g+'_lower',(-19 if sx<0 else 0,-.5,-.5),(19,1,1),mirror=sx>0,share=L[1]); m.cube(g+'_blade',(0,-.5,-4),(0,2,8),share=L[2])
    return m,(56,8)
RK=dict(a='#1E1B1A',b='#3A3432',c='#5C524C',d='#857767',e='#B0A088',f='#D8CCB4',o='#2C4A14',p='#5C8C26',q='#9ED14B',r='#E0FFA0',k='#080606')
def rock(c,o,s=0,lv=3,cell=4.2,R='abcdef'):
    """packed angular lumps, lit from above, with real craters left to the caller"""
    def fn(X,Y,Z,k):
        x,y,z=[(v+w+.5)/cell for v,w in zip((X,Y,Z),o)]; ix,iy,iz=map(math.floor,(x,y,z)); b=(9e9,0,0); sec=9e9
        for i in(-1,0,1):
            for j in(-1,0,1):
                for l in(-1,0,1):
                    q=random.Random(((ix+i)*73856093)^((iy+j)*19349663)^((iz+l)*83492791)^s); a=(ix+i+q.random(),iy+j+q.random(),iz+l+q.random()); D=(a[0]-x)**2+(a[1]-y)**2+(a[2]-z)**2; v=q.random()
                    if D<b[0]: sec=b[0]; b=(D,v,a[1]-y)
                    elif D<sec: sec=D
        e=math.sqrt(sec)-math.sqrt(b[0]); return clampi(R,lv+(b[1]-.5)*1.8+(k=='T')*.8-(k=='D')*1.3+b[2]*1.6-(e<.12)*1.3)
    return c.each(fn)
def tumble():
    P=dict(RK); m=Model('tumble_crab',64,64,P,['abcdef','opqr']); m.g=dict(q='#3A5418',r='#80A050')
    m.bone('body',(0,16,0)); b=rock(m.cube('body',(-4,-4,-4),(8,8,8)),(0,0,0),1,3.6,3.4)
    for k in'FBRLTD': b.faces[k].stamp(2,2,'.bb.\nbkqb\nbqrb\n.bb.')
    # six equal legs, one per side of a die
    D=dict(front=(-90,0,0),back=(90,0,0),right=(0,0,90),left=(0,0,-90),up=(180,0,0),down=(0,0,0)); T=dict(front=(0,0,-4),back=(0,0,4),right=(-4,0,0),left=(4,0,0),up=(0,-4,0),down=(0,4,0)); L=None
    for n in D:
        m.bone('leg_'+n,T[n],D[n],'body')
        if not L:
            L=[rock(m.cube('leg_'+n,(-2.5,-.5,-2.5),(5,1,5)),(9,0,0),2,2.6,3),rock(m.cube('leg_'+n,(-1,0,-1),(2,3,2)),(4,0,0),3,4,2)]; m.bone('foot_'+n,(0,2,0),(0,0,0),'leg_'+n); L+=[rock(m.cube('foot_'+n,(-2,0,-2),(4,1,4)),(7,3,1),4,3.6,2.6)]+[m.cube('foot_'+n,(x,1,z),(1,1,1)) for x,z in((-2,-2),(1,-2),(-2,1),(1,1))]; [c.fill('abcdef',2,1) for c in L[3:]]
        else:
            m.bone('foot_'+n,(0,2,0),(0,0,0),'leg_'+n)
            for i,c in enumerate(L): m.cube(('leg_' if i<2 else 'foot_')+n,c.f,c.s,share=c)
    return m,(30,16)
def barnacle():
    P=dict(a='#2C3036',b='#4C525A',c='#727A82',d='#9CA4AA',e='#C8CED0',f='#F0F2EE',o='#4A0E1C',p='#8E1C2C',q='#D03A40',r='#FF8078',k='#0C0608'); m=Model('hull_barnacle',64,32,P,['abcdef','opqr'])
    m.bone('body',(0,24,0))
    def pl(c,s):
        def fn(X,Y,Z,k):
            if k in'TD': return 'c'
            u=X if k in'FB' else Z; r=random.Random(u*7+s); return clampi('abcdef',2.6+(u%3-1)*1.1-Y*.25+(Y==0)*1.4+(r.random()-.5))
        return c.each(fn)
    pl(m.cube('body',(-5,-2,-5),(10,2,10)),1); pl(m.cube('body',(-4,-5,-4),(8,3,8)),2); t=pl(m.cube('body',(-3,-7,-3),(6,2,6)),3); t.T.stamp(0,0,'eefeee\nekkkke\nfkppke\nekppkf\nekkkke\neefeee')
    A=None
    for i in range(5):
        a=i*72; m.bone(f'tongue_{i+1}_1',(0,-6.5,0),(0,a,0),'body'); m.bone(f'tongue_{i+1}_2',(0,0,-1.2),(-22,0,0),f'tongue_{i+1}_1'); m.bone(f'tongue_{i+1}_3',(0,-5,0),(-46,0,0),f'tongue_{i+1}_2')
        if not A:
            A=[m.cube('tongue_1_2',(-1,-5,-.5),(2,5,1)),m.cube('tongue_1_3',(-1.5,-4,-.5),(3,4,1))]; A[0].fill('opqr',1,1,vert=True); A[1].fill('opqr',2,2); A[0].B.stamp(0,0,'qr\nqr\nqr\npq\npq'); A[1].B.stamp(0,0,'rrr\nqrq\nqrq\nqrq'); A[1].F.stamp(0,0,'qqq\npqp\nppp\nppp')
            tp=m.cube('tongue_1_3',(-.5,-6,0),(1,2,0)); tp.F.stamp(0,0,'r\nr'); tp.B.stamp(0,0,'r\nr'); A.append(tp)
        else: m.cube(f'tongue_{i+1}_2',(-1,-5,-.5),(2,5,1),share=A[0]); m.cube(f'tongue_{i+1}_3',(-1.5,-4,-.5),(3,4,1),share=A[1]); m.cube(f'tongue_{i+1}_3',(-.5,-6,0),(1,2,0),share=A[2])
    return m,(26,18)
def whale():
    P=dict(RK,s='#142040',t='#223664',u='#30508C',v='#4870B4',w='#7090CC',x='#A8C0F0',y='#FFF8D0'); m=Model('lode_whale',512,512,P,['abcdef','opqr','stuvwx']); m.g=dict(q='#6A9030',r='#B0D070',y='#FFE890',x='#4A64A0'); BL='stuvw'
    def two(c,o,s,split,cr=()):
        """asteroid back over a smooth dark blue belly; ragged border like rock crusting over skin"""
        rock(c,o,s,2.9,6.5)
        def fn(X,Y,Z,k):
            x,y,z=X+o[0],Y+o[1],Z+o[2]; edge=split+(noise(x/5,z/6,s)-.5)*9
            if k=='D' or y>edge:
                g=(z+int(noise(x/7,y/7,2)*3))%7; v=1.4+(noise(x/6,y/5,z/12)-.5)*1.6-(k=='D')*.5+(g==0)*-.9+(y-edge<1.5 and k!='D')*-1
                return 'x' if (x*31+y*17+z*7)%211==0 else clampi(BL,v)
            for (cx,cz,R) in cr:
                if k=='T':
                    d=math.hypot(X-cx,Z-cz)+(noise(X/3,Z/3,5)-.5)*1.4
                    if d<R-2: return 'a' if (X-cx)-(Z-cz)<-1 else 'b'
                    if d<R-1: return 'b'
                    if d<R: return 'f' if (X-cx)+(Z-cz)>0 else 'e'
            return None
        return c.each(fn)
    m.bone('body',(0,-8,0)); two(m.cube('body',(-24,-22,-34),(48,42,58)),(0,0,40),1,20,((14,16,8),(34,38,6),(30,10,4))); rock(m.cube('body',(-18,-29,-28),(36,7,44)),(0,-9,4),2,3.3,6.5); rock(m.cube('body',(-10,-34,-20),(22,5,24)),(3,-20,0),3,3.6,6.5); rock(m.cube('body',(-28,-14,-24),(4,16,36)),(-4,4,0),4,2.7,6); rock(m.cube('body',(24,-16,-20),(4,17,34)),(52,4,0),5,2.7,6)
    q=[c for c in m.cubes()][1].T
    for cx,cy,R in((10,12,6),(26,30,7)):
        for y in range(44):
            for x in range(36):
                d=math.hypot(x-cx,y-cy)+(noise(x/3,y/3,7)-.5)*1.4
                if d<R-1: q.set(x,y,'a' if x-cx+y-cy<0 else 'b')
                elif d<R: q.set(x,y,'f' if x+y>cx+cy else 'd')
    # head
    m.bone('head',(0,0,-34),(4,0,0),'body'); two(m.cube('head',(-21,-18,-32),(42,26,34)),(3,2,0),6,17,((12,14,6),(30,22,4))); rock(m.cube('head',(-14,-23,-24),(28,5,24)),(9,-6,0),7,3.3,6)
    m.bone('jaw',(0,8,0),(5,0,0),'head'); j=two(m.cube('jaw',(-20,0,-31),(40,11,33)),(3,40,0),8,0); 
    for k in'FRL':
        f=j.faces[k]
        for x in range(f.w):
            if x%4==0: f.rect(x,2,1,8,'s')
            elif x%4==2: f.rect(x,3,1,6,'v')
        f.rect(0,0,f.w,1,'w')
    j.T.rect(0,0,40,33,'s')
    for n,sx in pair():
        m.bone('eye_'+n,(sx*21,0,-15),(0,0,0),'head'); e=m.cube('eye_'+n,(-1.5 if sx<0 else .0,-3,-4),(2,6,8)); e.fill(BL,1,1); f=e.R if sx<0 else e.L; f.stamp(0,0,'..uuuu..\n.uwyywu.\nuwykkywu\nuwykkywu\n.uwyywu.\n..uuuu..')
        # long flippers in two joints
        m.bone('fin_'+n+'_1',(sx*23,10,-18),(0,sx*24,sx*24),'body'); m.bone('fin_'+n+'_2',(sx*26,0,2),(0,sx*16,sx*-14),'fin_'+n+'_1')
        A=m.cube('fin_'+n+'_1',(-26 if sx<0 else 0,-2,-8),(26,4,20)) if n=='right' else m.cube('fin_'+n+'_1',(0,-2,-8),(26,4,20),mirror=True,share=FA); 
        if n=='right': FA=two(A,(0,0,0),9,1); FB=two(m.cube('fin_right_2',(-24,-1,-7),(24,2,14)),(0,0,0),10,-3); [FB.T.rect(0,y,24,1,'u') for y in(3,8)]; FB.T.rect(0,0,24,1,'w'); FB.T.rect(0,0,2,14,'v')
        else: m.cube('fin_left_2',(0,-1,-7),(24,2,14),mirror=True,share=FB)
    par='body'; pv=(0,-2,24)
    for i,(w,h,l) in enumerate(((38,33,26),(26,23,24),(14,13,24)),1):
        n=f'tail_{i}'; m.bone(n,pv,(-3,0,0),par); c=two(m.cube(n,(-w//2,-h//2-2,-1),(w,h,l+1)),(i*11,i*3,i*7),10+i,i*3+h*.5,((w//2,l//2,5),) if i<3 else ()); par=n; pv=(0,-1,l)
        if i<3: rock(m.cube(n,(-w//4,-h//2-6,3),(w//2,4,l-7)),(i*9,-20,0),20+i,3.4,5.5)
    m.bone('fluke',(0,0,22),(4,0,0),par); f=two(m.cube('fluke',(-9,-2,0),(18,4,10)),(0,0,0),30,-2)
    for n,sx in pair():
        m.bone('fluke_'+n,(sx*8,0,3),(0,sx*30,0),'fluke')
        if n=='right': FL=two(m.cube('fluke_right',(-26,-1,-4),(28,2,13)),(0,0,0),31,-3); FL.T.rect(0,0,28,1,'w'); [FL.T.rect(0,y,28,1,'u') for y in(4,8)]
        else: m.cube('fluke_left',(-2,-1,-4),(28,2,13),mirror=True,share=FL)
    # olivine crystals stand out of the ore back
    i=0
    for bn,x,y,z,h,rx,rz in(('body',-12,-28,-12,11,-10,-18),('body',-8,-29,-9,7,14,8),('body',13,-28,8,13,8,20),('body',9,-28,12,8,-16,-6),('body',4,-33,-10,9,0,14),('head',8,-22,-10,8,-12,16),('tail_1',-5,-21,12,9,10,-14),('tail_2',3,-16,10,6,12,14)):
        i+=1; m.bone(f'crystal_{i}',(x,y,z),(rx,20*i,rz),bn); c=m.cube(f'crystal_{i}',(-2,-h,-2),(4,h+2,4)); c.each(lambda X,Y,Z,k:'r' if Y==0 or k=='T' or X==0 and Y<h-2 else 'q' if (X+Y)%5 and k in'FL' else 'p' if Y<h-1 else 'o')
    return m,(230,-10)
ALL=[drake,petal,yak,vent,eel,skater,tumble,barnacle,whale]
if __name__=='__main__':
    for f in ALL:
        if len(sys.argv)>1 and f.__name__ not in sys.argv[1:]: continue
        m,(sp,cy)=f(); m.build().sheet(sp,cy,ground=(120,110,100),views=((25,10),(205,28)),W=330)
        P=np.array([p for q in m.quads() for p in(q[0],q[0]+q[1]+q[2])]); print('   chao em',P.max(0)[1].round(1),'(24)')
