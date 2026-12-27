import sys; sys.path.insert(0,'/home/user/ship/tools')
from vox import *
from uirapuru import blade,nozzle,wing_pair
A=np.abs
def an(s): return s.meta.setdefault('anim',[])
def add(s,b,a,sig,k,**kw): an(s).append(dict(b=b,a=a,s=sig,k=k,**kw))
def canopy(s,z0,z1,w,y0,y1,parent='body',slope=2,ribs=(),mat='escuro',back=True,name='canopy',open_=48):
    """cabine de vidro em degraus com armacao; dobradica atras"""
    c=s.bone(name,(-w-2,y0-1,z0-2),(w+2,y1+3,z1+3),parent,(0,y0+2,z1)); n=(z1-z0)//8
    for i in range(n):
        z=z0+i*8; t=y1-max(0,(slope-i))*((y1-y0)//(slope+1)); 
        if back and i==n-1: t-=2
        ww=w-(2 if i==0 else 0); c.box(-ww,ww,y0,t,z,min(z+8,z1),'vidro')
    for i in range(n):
        z=z0+i*8; t=y1-max(0,(slope-i))*((y1-y0)//(slope+1)); p=y1-max(0,(slope-i+1))*((y1-y0)//(slope+1)); q=(p if i else y0+2)-2
        if back and i==n-1: q-=0; q=min(q,t-4)
        if q>y0: c.g[c.sl(-w+2,w-2,y0,q,z+(2 if i==0 else 0),min(z+8,z1))]=0
    c.box(-w-1,w+1,y0-1,y0+1,z0,z1+1,mat); c.cut(-w+2,w-2,y0-1,y0+1,z0+2,z1-1)
    c.box(-w,w,y0,y1-1,z1,z1+2,mat)
    for z in ribs: c.mbox(w-1,w+1,y0,y1-1,z,z+2,mat); c.box(-w+1,w-1,y1-1,y1+1,z,z+2,mat)
    add(s,name,'xRot','open',open_); return c
def cockpit(b,z,y,seats=((0,0),),w=12,L=36):
    """poco com painel e bancos; z = frente do poco, y = fundo"""
    b.cut(-w,w,y,y+34,z,z+L) if 0 else None
    b.g[b.sl(-w,w,y,min(y+40,b.lo[1]+b.n[1]),z,z+L)]=0; b.box(-w-1,w+1,y-3,y,z-1,z+L+1,'dentro')
    b.box(-w,w,y,y+9,z,z+4,'dentro'); b.box(-w+1,w-1,y+9,y+11,z+1,z+5,'escuro'); b.box(-w+2,-1,y+4,y+9,z+4,z+5,'luz'); b.box(1,w-4,y+4,y+9,z+4,z+5,'luz'); b.box(w-3,w-1,y+4,y+6,z+4,z+5,'brasa'); b.box(w-3,w-1,y+7,y+9,z+4,z+5,'verde')
    for x,dz in seats: b.box(x-5,x+5,y,y+4,z+14+dz,z+26+dz,'banco'); b.box(x-5,x+5,y+4,y+18,z+24+dz,z+27+dz,'banco'); b.box(x-4,x+4,y+18,y+22,z+24+dz,z+27+dz,'escuro')
def ladder(s,x,z,h,parent='body',sg=1):
    l=s.bone('ladder',(min(x,x+sg*3)-1,0,z-8),(max(x,x+sg*3)+1,h+4,z+8),parent,(x,h,z),(0,0,sg*5)); a,b=sorted((x,x+sg*2)); l.box(a,b,2,h,z-7,z-5,'metal'); l.box(a,b,2,h,z+5,z+7,'metal')
    for y in range(6,h-2,8): l.box(a,b,y,y+2,z-5,z+5,'ouro')
    s.meta['board']=dict(type='ladder',x=x,z=z,y=h); add(s,'ladder','y','up',h-8); add(s,'ladder','hide','up',.5)
def wheel(s,n,x,z,h,r=6,w=4,rot=-95,door=None,parent='body',side=0):
    g=s.bone('gear_'+n,(x-w-6,0,z-r-4),(x+w+6,h+4,z+r+4),parent,(x,h,z),flat=1); g.box(x-2,x+2,r,h+2,z-2,z+2,'metal'); g.box(x-3,x+3,h-8,h-2,z-3,z+3,'escuro'); g.cyl('x',(r,z),r,x-w,x+w,'borracha',step=(1,2,2)); g.cyl('x',(r,z),r-3,x-w-1,x+w+1,'metal',step=(1,2,2)); g.box(x-w-1,x-2,r+2,r+4,z-1,z+1,'metal') ; add(s,'gear_'+n,'xRot' if not side else 'zRot','up',rot if not side else side); add(s,'gear_'+n,'y','squash',3); add(s,'gear_'+n,'hide','up',.97)
def claw(s,n,x,z,h,k=1.,parent='body'):
    """garra: coxa, canela e dedos, dobra como passaro"""
    R=lambda v:int(round(v*k)); V=lambda v:int(round(v*h/36.)); t=s.bone('leg_'+n,(x-R(9),h-V(26),z-R(10)),(x+R(9),h+V(5),z+R(10)),parent,(x,h,z),(14,0,0),flat=1); t.box(x-R(6),x+R(6),h-V(22),h+V(2),z-R(7),z+R(7),'escuro'); t.box(x-R(7),x+R(7),h-V(10),h-V(4),z-R(8),z+R(8),'detalhe')
    q=s.bone('shin_'+n,(x-R(5),1,z-R(6)),(x+R(5),h-V(14),z+R(6)),'leg_'+n,(x,h-V(20),z),(-26,0,0),flat=1); q.box(x-R(3),x+R(3),V(4),h-V(18),z-R(3),z+R(3),'metal'); q.box(x-R(4),x+R(4),V(9),V(12),z-R(4),z+R(4),'ouro')
    f=s.bone('foot_'+n,(x-R(17),0,z-R(25)),(x+R(17),R(9),z+R(19)),'shin_'+n,(x,V(4),z),(12,0,0),flat=1); f.box(x-R(5),x+R(5),R(2),R(7),z-R(6),z+R(6),'escuro'); f.box(x-R(3),x+R(3),R(1),R(5),z-R(18),z-R(6),'escuro'); f.box(x-R(2),x+R(2),0,R(3),z-R(23),z-R(18),'ouro'); f.box(x-R(2),x+R(2),R(1),R(4),z+R(6),z+R(14),'escuro'); f.box(x-R(1),x+R(1),0,R(2),z+R(14),z+R(18),'ouro')
    for e in(1,-1):
        for i in range(5): f.box(*sorted((x+e*R(3+i),x+e*R(8+i))),R(1),R(5),z-R(8)-R(i*2),z-R(3)-R(i*2),'escuro')
        f.box(*sorted((x+e*R(9),x+e*R(13))),0,R(3),z-R(21),z-R(15),'ouro')
    add(s,'leg_'+n,'xRot','up',-100,de=.15,ate=1); add(s,'shin_'+n,'xRot','up',150,de=0,ate=.8); add(s,'foot_'+n,'xRot','up',-60); add(s,'leg_'+n,'hide','up',.985); add(s,'leg_'+n,'xRot','squash',10)
def wing(s,name,x0,x1,y,le,te,th=3,parent=None,piv=None,rot=(0,0,0),step=(4,1,4),tip=None,band=None,mat='casco',under='escuro',lead='detalhe'):
    """asa direita: le/te = (raiz, ponta) do bordo de ataque e de fuga em z"""
    z0=min(le)-2; z1=max(te)+2; r=s.bone(name,(int(x0)-2,int(y-th-2),int(z0)),(int(x1)+2,int(y+th+4),int(z1)),parent,piv or(x0,y,(le[0]+te[0])/2),rot); X,Y,Z=r.grid(step); t=np.clip((X-x0)/(x1-x0),0,1); L=le[0]+t*(le[1]-le[0]); T=te[0]+t*(te[1]-te[0]); h=np.maximum(1.6,np.round(th*(1-t*.55)))
    m=np.broadcast_to((X>x0)&(X<x1)&(Z>L)&(Z<T)&(A(Y-y)<h),r.g.shape); r.g[m]=ID[mat]
    if under: r.where(lambda X,Y,Z:Y<y-.6,under,only=mat)
    if lead: r.g[m&np.broadcast_to(Z<L+7,r.g.shape)]=ID[lead]
    if band: r.where(lambda X,Y,Z:(X>x0+band[0]*(x1-x0))&(X<x0+band[1]*(x1-x0)),band[2],only=mat)
    if tip: r.where(lambda X,Y,Z:(X>x0+tip[0]*(x1-x0)),tip[1],only=True)
    return r
# ------------------------------------------------------------------ Andorinha
def swallow():
    s=Ship('swallow',plates=((20,36),(10,16)),wear=.4); s.meta['patterns']=True
    b=s.bone('body',(-40,10,-104),(40,72,104)); b.loft([(-100,5,26,34),(-84,12,22,40),(-60,19,19,46),(-30,25,18,50),(10,28,18,52),(60,28,18,52),(92,24,22,50)],step=(4,4,8),p=3.2)
    b.where(lambda X,Y,Z:(Y<26),'ladrilho',only=True); b.where(lambda X,Y,Z:(Y>=26)&(Y<30)&(Z>-84),'detalhe',only='casco'); b.where(lambda X,Y,Z:(Y>=30)&(Y<32)&(Z>-84),'faixa',only='casco')
    b.where(lambda X,Y,Z:Z<-84,'escuro',only='casco'); cockpit(b,-64,40,((0,0),(0,20)),w=11,L=48)
    b.box(-8,8,50,56,-14,84,'casco'); b.box(-5,5,56,58,-10,30,'escuro'); 
    for z in range(-8,28,6): b.box(-4,4,58,59,z,z+3,'metal')
    b.mbox(22,34,28,42,4,70,'casco'); b.mbox(24,32,30,40,0,4,'detalhe'); b.mcut(25,31,31,39,0,10); b.mbox(25,31,31,39,10,11,'escuro')
    b.mbox(13,20,14,19,-30,-14,'escuro'); b.mbox(14,19,15,17,-29,-15,'brasa'); b.mbox(13,20,14,19,44,60,'escuro'); b.mbox(14,19,15,17,45,59,'brasa'); b.mcut(14,19,14,15,-29,-15); b.mcut(14,19,14,15,45,59)
    b.mbox(8,12,24,28,-92,-86,'luz')
    b.box(-24,24,22,50,88,94,'escuro')
    for sx in(1,-1): nozzle(b,(sx*13,37),9,84,6,st=3)
    b.stamp('+x',-22,46,"""
.#....#..
##...#.#.
.#.....#.
.#....#..
###..###.""",{'#':('escuro',4)},depth=8)
    canopy(s,-66,-14,13,46,62,slope=2,ribs=(-42,)); ladder(s,-27,-40,40,sg=-1)
    w=wing(s,'wing_r',24,100,34,(-26,58),(56,78),4,rot=(0,0,-4),band=(.55,.68,'faixa'),tip=(.93,'escuro')); w.box(94,98,33,36,62,66,'luz')
    f=s.bone('flap_r',(36,31,54),(92,38,86),'wing_r',(60,34,62),(0,-16,0)); f.box(38,88,33,36,63,76,'detalhe'); add(s,'flap_r','xRot','pitch',-20); add(s,'flap_r','xRot','roll',18)
    add(s,'wing_r','yRot','vacuum',-34); add(s,'wing_r','zRot','vacuum',10); add(s,'wing_r','zRot','roll',-3)
    t=s.bone('tail_r',(14,40,60),(34,96,146),None,(20,48,84),(0,0,-22)); X,Y,Z=t.grid((1,4,4)); m=(A(X-20)<2.5)&(Y>44)&(Y<92)&(Z>66+(Y-44)*.95)&(Z<100+(Y-44)*.78); t.g[np.broadcast_to(m,t.g.shape)]=ID['detalhe']; t.where(lambda X,Y,Z:(Y>76)&(Y<82),'faixa',only=True); t.where(lambda X,Y,Z:(Y>=88),'casco',only=True); add(s,'tail_r','yRot','yaw',10)
    # forquilha: duas pontas compridas de andorinha
    p=s.bone('prong_r',(16,34,86),(34,44,190),None,(24,39,90),(0,8,0)); 
    for i in range(12): z=90+i*8; w_=max(1,6-i//2); p.box(24-w_,24+w_,37,40,z,z+8,'detalhe' if i<9 else 'escuro')
    add(s,'prong_r','yRot','boost',10); add(s,'prong_r','xRot','pitch',8); add(s,'prong_r','xRot','sway',1,f=.25)
    wing_pair(s,[('wing',None),('flap','wing'),('tail',None),('prong',None)],an(s))
    wheel(s,'f',0,-66,22,5,3); wheel(s,'r',20,34,22,6,3,side=80); wheel(s,'l',-20,34,22,6,3,side=-80)
    s.meta['jets']=[[13,37,92,7],[-13,37,92,7]]; s.meta['lift']=[[x,14,z,4] for x in(-16,16) for z in(-22,52)]; s.meta['head']=[0,58,-46]; return s
# ------------------------------------------------------------------ Gaviao
def hawk():
    s=Ship('hawk',plates=((22,40),(12,20)),wear=.6); s.meta['patterns']=True
    b=s.bone('body',(-64,16,-184),(64,122,140))
    b.loft([(-128,18,38,72),(-100,26,34,84),(-64,34,30,92),(-10,42,26,96),(50,44,26,96),(100,38,28,92),(132,30,34,84)],step=(4,4,12),p=3.6)
    # bico em gancho: desce e afina ate a ponta
    for i in range(24):   # fatias de 2 px, para a curva sair lisa
        t=i/23; w=max(2,round(17*(1-t**1.7))); y1=round(73-6*t-26*t**3.2); y0=round(42+2*t-14*max(0,t-.62)*2.2); y0=min(y0,y1-6); z=-132-i*2
        b.box(-w,w,y0,y1,z,z+3,'faixa' if t<.55 else 'escuro'); b.box(-w,w,y0,y0+3,z,z+3,'escuro')
    b.box(-13,13,37,43,-150,-128,'escuro'); b.box(-8,8,39,43,-158,-150,'escuro'); b.mbox(11,14,58,62,-146,-139,'borracha')
    b.where(lambda X,Y,Z:(Y<38)&(Z>-128),'escuro',only=True); b.where(lambda X,Y,Z:(Y>=38)&(Y<42)&(Z>-116),'metal',only='casco')
    b.where(lambda X,Y,Z:(Z<-124),'faixa',only='casco'); b.where(lambda X,Y,Z:(Z<-124)&(Y<48),'escuro',only='faixa'); b.where(lambda X,Y,Z:(Z>=-124)&(Z<-118),'detalhe',only=True)
    # olhar de gaviao: vidros inclinados dos lados do bico
    for i in range(6): b.mbox(int(np.interp(-116+i*6,[-128,-100,-64],[15,25,32]))-5,int(np.interp(-116+i*6,[-128,-100,-64],[15,25,32]))+3,62+i*2,70+i*2,-116+i*6,-110+i*6,'luz'); b.mbox(int(np.interp(-116+i*6,[-128,-100,-64],[15,25,32]))-5,int(np.interp(-116+i*6,[-128,-100,-64],[15,25,32]))+4,70+i*2,74+i*2,-118+i*6,-110+i*6,'faixa')
    cockpit(b,-88,78,((0,0),),w=13,L=36)
    b.box(-14,14,94,102,-44,96,'casco'); b.box(-10,10,102,104,-40,40,'escuro'); 
    for z in range(-36,38,10): b.box(-8,8,104,106,z,z+6,'metal')
    b.box(-6,6,102,108,52,88,'detalhe'); b.box(-2,2,108,118,80,84,'metal'); b.box(-2,2,118,121,80,84,'vermelha')
    for z in(-30,-6,18): b.mbox(38,46,64,76,z,z+12,'metal'); b.mbox(42,47,67,73,z+3,z+9,'luz')
    b.mbox(40,47,44,56,40,90,'cobre'); 
    for z in(46,62,78): b.mbox(40,48,42,58,z,z+4,'ouro')
    b.box(-28,28,34,82,130,136,'escuro'); b.box(-16,16,40,74,136,140,'metal'); b.box(-14,14,42,50,139,140,'brasa')
    for z in(-60,70): b.mbox(14,28,20,27,z,z+20,'escuro'); b.mcut(16,26,20,22,z+2,z+18); b.mbox(16,26,22,23,z+2,z+18,'brasa')
    b.stamp('+x',52,86,"""
..##.....##..
.####...####.
######.######
..#########..
....#####....
.....###.....
......#......""",{'#':('faixa',2)},depth=8)
    canopy(s,-90,-50,15,90,106,slope=2,ribs=(-72,)); ladder(s,-39,-66,76,sg=-1)
    # asa de gaivota: ombro sobe, ponta desce
    r=wing(s,'wing_r',40,92,68,(-34,6),(84,86),6,rot=(0,0,10),under='escuro',band=(.6,.8,'faixa')); o=wing(s,'tip_r',92,176,68,(6,70),(86,104),4,parent='wing_r',piv=(92,68,46),rot=(0,0,-24),band=(.72,.82,'faixa'),tip=(.9,'escuro'))
    for i in range(3): blade(s,'q%d_r'%i,'tip_r',(168-i*6,68,82+i*7),(0,-26-i*14,0),34-i*4,12,band='faixa',tip='escuro'); add(s,'q%d_r'%i,'yRot','roll',12); add(s,'q%d_r'%i,'yRot','gear',-14)
    add(s,'wing_r','zRot','gear',14); add(s,'tip_r','zRot','gear',-44); add(s,'tip_r','zRot','main',6); add(s,'tip_r','zRot','sway',.7,f=.2); add(s,'wing_r','zRot','roll',-3)
    # motores de ion pendurados no cotovelo
    e=s.bone('ion_r',(70,28,-20),(118,78,124),'wing_r',(94,60,40)); c=(94,50); e.cyl('z',c,16,0,84,'casco',step=(2,2,1)); e.cyl('z',c,17,-6,2,'detalhe',step=(2,2,1)); e.cyl('z',c,11,-6,8,None); e.cyl('z',c,11,8,10,'luz'); e.cyl('z',c,4,-4,8,'metal'); e.cyl('z',c,17.5,40,46,'faixa',step=(2,2,1))
    for z in(60,70,80): e.cyl('z',c,18,z,z+4,'escuro',step=(2,2,1)); e.cyl('z',c,16.5,z+4,z+8,'luz',step=(2,2,1))
    nozzle(e,c,14,88,7,'luz',4); e.box(88,100,62,68,20,66,'escuro'); add(s,'ion_r','xRot','vertical',-14); add(s,'ion_r','xRot','pitch',8)
    t=s.bone('tail_r',(16,84,84),(40,146,164),None,(24,90,110),(0,0,-30)); X,Y,Z=t.grid((1,4,4)); m=(A(X-26)<3)&(Y>86)&(Y<142)&(Z>94+(Y-86)*.75)&(Z<136+(Y-86)*.4); t.g[np.broadcast_to(m,t.g.shape)]=ID['casco']; t.where(lambda X,Y,Z:(Y>116)&(Y<124),'faixa',only=True); t.where(lambda X,Y,Z:Y>=136,'escuro',only=True); add(s,'tail_r','yRot','yaw',14)
    wing_pair(s,[('wing',None),('tip','wing'),('q0','tip'),('q1','tip'),('q2','tip'),('ion','wing'),('tail',None)],an(s))
    claw(s,'f',0,-96,38,1.1); claw(s,'r',30,56,36,1.2); claw(s,'l',-30,56,36,1.2)
    s.meta['ion']=True; s.meta['jets']=[[94,50,108,12,'wing_r'],[-94,50,108,12,'wing_l']]; s.meta['lift']=[[x,20,z,6] for x in(-21,21) for z in(-50,80)]; s.meta['head']=[0,98,-68]; return s
# ------------------------------------------------------------------ Arara
def macaw():
    s=Ship('macaw',plates=((26,48),(14,22)),wear=1.1); s.meta['patterns']=True
    h=s.bone('body',(-48,20,-244),(48,150,-90))   # cabeca
    h.loft([(-200,20,44,100),(-184,30,36,116),(-160,38,32,126),(-128,42,30,130),(-92,40,30,126)],'faixa',step=(4,4,12),p=3.4)
    # bico enorme, curvo, preto em cima e claro embaixo
    for i in range(20):
        t=i/19; w=max(3,round(18*(1-t**2.2))); y1=round(100-34*t**2.1-22*t**9); y0=round(56-6*t-22*max(0,t-.35)/.65); y0=min(y0,y1-8); z=-202-i*2
        h.box(-w,w,y0,y1,z,z+3,'escuro' if t>.12 else 'metal'); h.box(-max(1,w-6),max(1,w-6),y1,y1+1,z,z+3,'escuro')
    for i in range(10): w=max(5,13-i//2); h.box(-w,w,40+i//3,54-i//2,-202-i*2,-198-i*2,'borracha')
    # mancha branca do rosto com riscos e o olho
    h.where(lambda X,Y,Z:(A(X)>16)&(((Y-84)/22.)**2+((Z+168)/20.)**2<1),'branco',only='faixa')
    for sg in('+x','-x'):
        h.stamp(sg,-186,92,"""
.....................
..###................
.....................
....#####............
.....................
..#######............""",{'#':('faixa',4)},depth=14)
    for sx in(1,-1):
        X,Y,Z=h.grid(1); r=np.sqrt((Y-92)**2+(Z+160)**2); XX=X*sx; solid=np.argwhere(np.broadcast_to((r<1)&(XX>0),h.g.shape)&(h.g>0)); xs=solid[:,0]+h.lo[0]; top=max(abs(xs))+1
        h.g[np.broadcast_to((r<9)&(XX>top-3)&(XX<top+2),h.g.shape)]=ID['escuro']; h.g[np.broadcast_to((r<7)&(XX>top-3)&(XX<top+1),h.g.shape)]=ID['luz']; h.g[np.broadcast_to((r<7)&(XX>=top+1),h.g.shape)]=0; h.g[np.broadcast_to((r<3)&(XX>top-3)&(XX<top+2),h.g.shape)]=ID['borracha']
    # ponte de comando no alto da cabeca
    h.box(-30,30,118,140,-172,-118,'casco'); h.box(-26,26,122,136,-176,-172,'vidro'); h.box(-26,26,122,136,-172,-170,'dentro'); 
    for x in(-10,8): h.box(x,x+2,122,136,-177,-172,'escuro')
    for z in(-164,-146,-130): h.mbox(29,31,124,134,z,z+12,'luz')
    h.box(-32,32,140,144,-178,-116,'escuro'); h.box(-4,4,144,146,-160,-124,'metal'); h.box(12,14,144,149,-140,-138,'metal')
    # porao: tubo quadrado com costelas
    m=s.bone('hold',(-76,16,-92),(76,150,132),'body'); m.loft([(-92,44,28,126),(-76,60,22,134),(-40,64,20,138),(100,64,20,138),(128,56,24,132)],step=(8,4,12),p=6)
    m.where(lambda X,Y,Z:(Y>108),'faixa',only='casco'); m.where(lambda X,Y,Z:(Y>=94)&(Y<=108),'ouro',only='casco'); m.where(lambda X,Y,Z:(Y<32),'escuro',only=True); m.where(lambda X,Y,Z:(Y>=32)&(Y<=94),'detalhe',only='casco')
    for z in(-60,-20,20,60,100):
        for d,q in((4,'metal'),): 
            X,Y,Z=m.grid((4,4,1)); k=np.broadcast_to((A(X)/68)**6+(A(Y-79)/63)**6<=1,m.g.shape)&np.broadcast_to((Z>z)&(Z<z+7),m.g.shape); m.g[k&(m.g==0)]=ID[q]
    for z in(-44,-4,36,76): m.mbox(60,67,62,86,z,z+18,'metal'); m.mbox(64,69,66,82,z+3,z+15,'luz')
    m.box(-24,24,136,144,-70,90,'escuro')
    for z in range(-64,86,14): m.box(-20,20,144,147,z,z+9,'cobre')
    m.box(-46,46,28,30,-20,-19,'escuro') if 0 else None
    for z in(-70,84): m.mbox(24,44,15+1,21,z,z+26,'escuro'); m.mcut(27,41,16,18,z+3,z+23); m.mbox(27,41,18,19,z+3,z+23,'brasa')
    m.stamp('+x',-14,58,"""
###...#...###...#...###...#..
#.#..#.#..#.#..#.#..#.#..#.#.
###..#.#..###..#.#..###..#.#.
#.#..###..##...###..##...###.
#.#..#.#..#.#..#.#..#.#..#.#.""",{'#':('branco',1)},depth=6)
    # quatro motores atras em volta da porta de carga
    e=s.bone('rear',(-80,20,124),(80,150,200),'body'); e.box(-52,52,30,128,126,140,'escuro'); 
    for sx in(1,-1):
        for y in(48,112): c=(sx*48,y); e.cyl('z',c,20,132,160,'casco',step=(4,4,1),p=3); e.cyl('z',c,22,140,146,'detalhe',step=(4,4,1),p=3); nozzle(e,c,17,160,8,st=4)
    # porao de verdade atras da rampa, com luzes no teto
    e.cut(-22,22,33,96,126,140); m.cut(-22,22,33,96,84,132)
    for x in(-20,16): m.box(x,x+4,95,96,88,126,'luz')
    m.box(-22,22,32,33,84,132,'metal'); m.box(-16,16,33,57,84,90,'cobre'); m.box(-14,-2,57,69,84,90,'ouro')
    d=s.bone('ramp',(-26,28,136),(26,100,146),'body',(0,32,140)); d.box(-24,24,32,96,139,143,'metal'); d.box(-20,20,36,92,143,145,'escuro'); 
    for y in range(40,90,8): d.box(-18,18,y,y+3,145,146,'ouro')
    add(s,'ramp','xRot','open',119); s.meta['board']=dict(type='ramp',x=0,z=140,y=32)
    # leques: cinco laminas de radiador por lado, vermelho, amarelo e azul
    r=s.bone('root_r',(58,84,-40),(92,116,60),'body',(62,100,10)); r.box(62,82,90,110,-34,54,'casco'); r.box(82,88,92,108,-28,48,'escuro'); r.cyl('y',(84,10),14,88,113,'ouro',step=(2,1,2))
    for i in range(6):
        op=[34,14,-6,-26,-46,-64][i]; b=blade(s,'f%d_r'%i,'root_r',(84,104-i*2,10),(0,op,6-i),[146,158,160,150,134,112][i],30,th=3,mat='faixa',band='ouro',tip='detalhe'); b.where(lambda X,Y,Z:(X>90)&(X<130)&(A(Z-10)>4)&((np.floor(Z/3)%2)==0),'cobre',only='faixa')
        add(s,'f%d_r'%i,'yRot','gear',-(80+op)*.93); add(s,'f%d_r'%i,'zRot','sway',.8,f=.2,d=-i*.5); add(s,'f%d_r'%i,'zRot','main',4); add(s,'f%d_r'%i,'zRot','roll',-5)
    wing_pair(s,[('root','body')]+[('f%d'%i,'root') for i in range(6)],an(s)); s.bones['root_l'].parent='body'
    # penas longas da cauda
    for i,(a,L,q) in enumerate(((0,190,'detalhe'),(9,170,'faixa'),(-9,170,'faixa'),(18,140,'detalhe'),(-18,140,'detalhe'))): blade(s,'t%d'%i,'body',(0,138-abs(a)//9*2,128),(0,-90-a,3),L,22,mat=q,band='ouro',tip='detalhe' if q=='faixa' else 'faixa'); add(s,'t%d'%i,'yRot','gear',a*.5); add(s,'t%d'%i,'zRot','pitch',10); add(s,'t%d'%i,'zRot','sway',.8,f=.16,d=i*.4); add(s,'t%d'%i,'yRot','yaw',8)
    claw(s,'f',0,-130,36,1.5); claw(s,'r',46,30,34,1.7); claw(s,'l',-46,30,34,1.7)
    s.meta['jets']=[[sx*48,y,184,15] for sx in(1,-1) for y in(48,112)]; s.meta['lift']=[[x,16,z,8] for x in(-34,34) for z in(-57,97)]; s.meta['head']=[0,132,-150]; return s
# ------------------------------------------------------------------ Harpia
def harpy():
    s=Ship('harpy',plates=((30,56),(16,26)),wear=.5); s.meta['patterns']=True
    # cabeca: bico, disco facial cinza e a ponte de vidro na testa
    h=s.bone('body',(-60,40,-372),(60,196,-200)); h.loft([(-324,24,74,124),(-304,36,66,146),(-272,46,60,162),(-240,48,58,166),(-200,44,62,160)],'faixa',step=(4,4,12),p=3.4)
    for i,(w,y0,y1) in enumerate(((22,78,122),(20,76,118),(18,74,113),(15,72,107),(12,68,100),(9,62,92),(6,54,84),(4,46,72))): z=-330-i*5; h.box(-w,w,y0,y1,z,z+6,'escuro'); h.box(-2,2,y1,y1+2,z,z+6,'detalhe'); h.box(-w,w,y0,y0+4,z,z+6,'borracha')
    h.where(lambda X,Y,Z:Y<74,'escuro',only='faixa')
    for sx in(1,-1):
        X,Y,Z=h.grid(1); XX=X*sx; dz=Z+290; dy=Y-116; r=np.sqrt(dy**2+dz**2); sh=h.g.shape; bc=lambda m:np.broadcast_to(m,sh); top=44; side=XX>30
        h.g[bc(side&(r<17)&(XX<top))&(h.g==0)]=ID['escuro']; h.g[bc(side&(r<17)&(r>=14)&(XX>=top-1)&(XX<top+1))]=ID['detalhe']; h.g[bc(side&(r<14)&(XX>=top-3))]=0; h.g[bc(side&(r<14)&(XX>=top-6)&(XX<top-3))]=ID['borracha']; h.g[bc(side&(r<11)&(XX>=top-5)&(XX<top-2))]=ID['luz']; h.g[bc(side&(A(dz+1)<2)&(A(dy)<9)&(XX<top-1)&(XX>=top-5))]=ID['borracha']
        lid=np.floor(dz/6)*6*.36+6; h.g[bc(side&(A(dz)<26)&(dy>lid)&(dy<lid+9)&(XX<top+5-np.maximum(0,(-dz-12)*.6)))]=ID['faixa']; h.g[bc(side&(A(dz)<26)&(dy>lid)&(dy<lid+2)&(XX<top+5-np.maximum(0,(-dz-12)*.6)))]=ID['detalhe']
    for i in range(9): z=-300+i*8; w=min(26,18+i*2); y1=min(186,150+i*7); h.box(-w,w,140,y1,z,z+8,'vidro'); h.box(-w+2,w-2,142,y1-3 if i<8 else y1-6,z,z+8,'dentro')
    for i in range(9):
        z=-300+i*8; w=min(26,18+i*2); y1=min(186,150+i*7); q=min(186,150+max(0,i-1)*7)-2; h.g[h.sl(-w+2,w-2,150,max(151,q),z+(2 if i==0 else 0),z+8)]=0
        if i%3==0: h.mbox(w-1,w+1,140,y1,z,z+2,'metal'); h.box(-w,w,y1-1,y1+1,z,z+2,'metal')
    h.box(-28,28,136,142,-304,-226,'escuro'); h.box(-28,28,142,184,-230,-226,'escuro'); h.box(-10,10,150,160,-286,-280,'escuro'); h.box(-8,8,160,161,-285,-281,'luz'); h.box(-7,7,150,154,-268,-254,'banco'); h.box(-7,7,154,174,-256,-252,'banco')
    # duas cristas que abrem
    for sx,n in((1,'r'),(-1,'l')):
        for i in range(4):
            b=blade(s,'c%d_%s'%(i,n),'body',(sx*(12+i*5),180-i*5,-224+i*4),(90*1.0,-90,-28-i*9),88-i*12,18,mat='faixa' if i%2 else 'casco',band='detalhe',tip='luz' if i==0 else 'escuro'); add(s,b.name,'zRot','main',-22-i*3); add(s,b.name,'zRot','open',10); add(s,b.name,'yRot','main',sx*8); add(s,b.name,'zRot','sway',1,f=.2,d=i*.5)
    k=s.bone('neck',(-60,40,-204),(60,190,-120),'body'); k.loft([(-204,44,60,160),(-160,44,54,154),(-120,54,46,156)],step=(4,4,12),p=3.6); k.where(lambda X,Y,Z:(Y<66),'escuro',only='casco')
    for z in(-196,-180): X,Y,Z=k.grid((4,4,1)); q=np.broadcast_to((A(X)/54)**4+(A(Y-108)/58)**4<=1,k.g.shape)&np.broadcast_to((Z>z)&(Z<z+8),k.g.shape)&(k.g==0); k.g[q]=ID['detalhe']
    m=s.bone('hull',(-96,28,-124),(96,190,130),'body'); m.loft([(-124,54,46,156),(-70,74,36,164),(0,82,32,168),(80,78,34,166),(130,68,38,160)],step=(4,4,16),p=4.); 
    t=s.bone('stern',(-80,30,126),(80,176,320),'body'); t.loft([(126,68,38,160),(190,58,44,150),(250,46,54,138),(300,34,64,122)],step=(4,4,16),p=3.8)
    for b in(m,t):
        b.where(lambda X,Y,Z:(Y<56),'escuro',only='casco'); b.where(lambda X,Y,Z:(Y>=56)&(Y<62),'faixa',only='casco')
        b.where(lambda X,Y,Z:(Y>=98)&(Y<100)&(np.floor(Z/6)%5<4),'luz',only='casco')
    m.box(-22,22,162,176,-116,130,'casco'); m.box(-16,16,176,179,-110,20,'escuro'); m.box(-14,14,176,184,34,110,'vidro'); m.box(-12,12,172,182,36,108,'planta'); m.cut(-12,12,178,182,36,108); 
    for z in(34,58,82,106): m.box(-15,15,176,186,z,z+3,'detalhe')
    for z in range(-104,16,16): m.box(-12,12,179,181,z,z+10,'metal')
    for z in range(-60,110,34):
        for y in(78,112): m.mbox(66,79,y,y+12,z,z+18,'metal'); m.mbox(74,82,y+3,y+9,z+3,z+15,'luz')
    m.mbox(60,86,100,132,-60,60,'escuro')
    for z in(-84,84): m.mbox(28,52,30,37,z,z+30,'escuro'); m.mcut(31,49,30,33,z+3,z+27); m.mbox(31,49,33,34,z+3,z+27,'brasa')
    t.box(-14,14,140,158,130,290,'casco')
    # camadas de blindagem, grades, tubos e janelinhas: de perto a nave e uma cidade
    win=((-62,96,74,126),(-62,64,96,136)); m.greeble('x',-112,124,64,150,46,3,avoid=win); m.greeble('y',-112,30,26,62,20,5); m.greeble('y',36,126,18,62,12,6); t.greeble('x',132,292,64,140,30,8,avoid=((126,300,96,102),)); t.greeble('y',136,284,16,48,14,9)
    for z in range(-116,120,9): m.mbox(28,30,30,33,z,z+3,'luz') if m.g[int(29-m.lo[0]),int(34-m.lo[1]),int(z-m.lo[2])] else None
    for z,y in((60,188),(96,186)): m.box(-1,1,184,min(190,y),z,z+2,'metal')
    # asas de rapina em tres partes com sete penas longas
    r=wing(s,'wing_r',70,150,118,(-70,-20),(96,118),10,parent='hull',rot=(0,0,8),step=(4,2,8),band=(.55,.7,'faixa')); o=wing(s,'mid_r',150,236,118,(-20,50),(118,132),7,parent='wing_r',piv=(150,118,50),rot=(0,0,-12),step=(4,1,8),band=(.3,.42,'faixa'))
    r.where(lambda X,Y,Z:(A(Y-126)<1.5)&(X>76)&(X<140)&(A(Z-30)<20),'escuro',only=True)
    for i in range(7):
        op=[2,-10,-22,-34,-46,-58,-70][i]; b=blade(s,'f%d_r'%i,'mid_r',(232-i*5,117-i,62+i*8),(0,op,-1),[150,158,154,142,126,106,86][i],30-i,mat='casco' if i%2==0 else 'faixa',band='faixa' if i%2==0 else 'casco',tip='escuro',curve=.1); add(s,b.name,'yRot','gear',-(58+op)*.8); add(s,b.name,'zRot','sway',.8,f=.16,d=-i*.4); add(s,b.name,'zRot','roll',-5); add(s,b.name,'yRot','boost',-8)
    add(s,'wing_r','zRot','gear',10); add(s,'mid_r','zRot','gear',-52); add(s,'mid_r','zRot','main',5); add(s,'wing_r','zRot','sway',.4,f=.12)
    e=s.bone('eng_r',(96,60,-30),(150,118,190),'wing_r',(122,100,40)); c=(122,86); e.cyl('z',c,22,0,120,'casco',step=(4,4,2),p=3); e.cyl('z',c,25,-8,4,'detalhe',step=(4,4,2),p=3); e.cyl('z',c,16,-8,12,None); e.cyl('z',c,16,12,14,'luz'); e.cyl('z',c,6,-4,12,'metal'); e.box(114,130,104,116,20,100,'escuro')
    for z in(60,76,92): e.cyl('z',c,25,z,z+6,'escuro',step=(4,4,2),p=3); e.cyl('z',c,23,z+6,z+10,'luz',step=(4,4,2),p=3)
    nozzle(e,c,19,120,12,'luz',5)
    # leque da cauda, listrado como o da harpia
    for i,(a,L) in enumerate(((0,170),(14,164),(-14,164),(28,148),(-28,148),(42,126),(-42,126))):
        b=blade(s,'t%d'%i,'stern',(0,112-abs(a)//14*3,292),(0,-90-a,3),L,34,mat='casco',band='casco',tip='detalhe'); b.where(lambda X,Y,Z:(np.floor((X+0)/22)%2==0)&(X>30),'faixa',only='casco'); add(s,b.name,'yRot','gear',a*.6); add(s,b.name,'yRot','boost',a*.3); add(s,b.name,'zRot','pitch',10); add(s,b.name,'zRot','sway',.8,f=.15,d=i*.4); add(s,b.name,'yRot','yaw',8)
    wing_pair(s,[('wing','x'),('mid','wing')]+[('f%d'%i,'mid') for i in range(7)]+[('eng','wing')],an(s)); s.bones['wing_l'].parent='hull'
    # popa: grade de bocas acesas em vez de um bocal so
    t.box(-34,34,70,116,296,308,'escuro'); t.box(-36,36,68,72,292,310,'metal'); t.box(-36,36,114,118,292,310,'metal')
    for x in range(-30,30,12):
        for y in(76,96): t.cut(x+1,x+11,y,y+16,302,308); t.box(x+1,x+11,y,y+16,300,302,'brasa')
    claw(s,'f',0,-160,54,2.); claw(s,'r',58,20,42,2.2,parent='hull'); claw(s,'l',-58,20,42,2.2,parent='hull'); 
    # elevador de carga sob o pescoco: a placa desce ate o chao quando a porta abre
    q=s.bone('lift',(-20,30,-118),(20,46,-74),'hull',(0,38,-96)); q.box(-18,18,35,39,-114,-78,'metal'); q.box(-16,16,39,40,-112,-80,'escuro')
    for x in(-17,15): q.box(x,x+2,40,41,-114,-78,'luz')
    add(s,'lift','y','open',-35); s.meta['board']=dict(type='lift',x=0,z=-96,y=41)
    s.meta['ion']=True; s.meta['jets']=[[122,86,172,17,'wing_r'],[-122,86,172,17,'wing_l'],[-18,92,310,9],[0,92,310,9],[18,92,310,9]]; s.meta['lift']=[[x,30,z,11] for x in(-40,40) for z in(-69,99)]; s.meta['head']=[0,176,-262]; return s
# ------------------------------------------------------------------ Carcara, o caca
def carcara():
    s=Ship('carcara',plates=((20,34),(9,15)),wear=.6); s.meta['patterns']=True
    b=s.bone('body',(-40,14,-124),(40,72,96)); b.loft([(-96,8,28,42),(-78,12,25,48),(-50,16,23,52),(-16,18,22,54),(30,18,22,54),(84,16,24,50)],step=(2,2,4),p=3)
    # cara do carcara: bico cinza-azulado, face laranja, boné escuro
    for i in range(13): t=i/12; w=max(1,round(8*(1-t**1.6))); y1=round(42-4*t-7*t**3); y0=min(round(28+1*t-6*max(0,t-.7)),y1-4); z=-97-i*2; b.box(-w,w,y0,y1,z,z+3,'metal'); b.box(-w,w,y0,y0+2,z,z+3,'escuro')
    b.where(lambda X,Y,Z:(Z<-52)&(Y>=47),'escuro',only='casco'); b.where(lambda X,Y,Z:(Z<-64)&(Y<46),'detalhe',only='casco'); b.where(lambda X,Y,Z:(Z>=-64)&(Z<-58),'faixa',only='casco'); b.where(lambda X,Y,Z:(Y<28)&(Z>-58),'faixa',only='casco')
    for sg in('+x','-x'): b.stamp(sg,-88,46,"""
##############
.###ooX####...
..###oo##.....""",{'#':('escuro',5),'o':('luz',1),'X':('borracha',4)},depth=10)
    cockpit(b,-56,42,((0,0),),w=8,L=34)
    b.box(-6,6,52,60,-20,76,'casco'); b.box(-3,3,60,62,-14,40,'escuro')
    # tomadas de ar quadradas dos cacas, com labio inclinado
    b.mbox(18,32,26,48,-26,70,'casco'); b.mbox(18,33,25,49,-28,-24,'detalhe'); b.mcut(20,31,28,46,-28,-14); b.mbox(20,31,28,46,-14,-13,'borracha'); b.mbox(30,32,30,34,-10,60,'faixa')
    b.box(-30,30,24,48,70,78,'escuro')
    for sx in(1,-1): nozzle(b,(sx*15,37),11,74,7,st=3)
    canopy(s,-58,-20,10,50,66,slope=2,ribs=()); ladder(s,-19,-38,46,sg=-1)
    w=wing(s,'wing_r',28,108,42,(-24,52),(66,74),3.4,rot=(0,0,-2),band=(.5,.7,'faixa'),tip=(.95,'escuro'),under='faixa'); w.box(104,108,38,46,30,74,'escuro'); w.cyl('z',(106,42),2,24,30,'vermelha')
    f=s.bone('flap_r',(34,39,58),(98,46,90),'wing_r',(60,42,66)); f.box(36,94,41,44,67,80,'detalhe'); add(s,'flap_r','xRot','pitch',-24); add(s,'flap_r','xRot','roll',22); add(s,'wing_r','yRot','boost',-22); add(s,'wing_r','zRot','roll',-3)
    # misseis nos cabides
    for i,x in enumerate((52,76)):
        q=s.bone('mis%d_r'%i,(x-6,24,-12),(x+6,42,60),'wing_r',(x,34,20)); q.box(x-1,x+1,34,41,10,34,'escuro'); q.cyl('z',(x,31),3,-2,48,'branco'); q.cyl('z',(x,31),2,-8,-2,'vermelha'); q.box(x-5,x+5,30,32,38,48,'escuro'); q.box(x-1,x+1,26,36,38,48,'escuro')
    c=s.bone('canard_r',(14,38,-52),(50,46,-14),None,(18,42,-38)); X,Y,Z=c.grid((2,1,2)); c.g[np.broadcast_to((X>16)&(X<46)&(A(Y-42)<1.6)&(Z>-46+(X-16)*.7)&(Z<-24+(X-16)*.25),c.g.shape)]=ID['detalhe']; add(s,'canard_r','xRot','pitch',26)
    t=s.bone('tail_r',(20,46,44),(36,104,112),None,(26,48,70),(0,0,-20)); X,Y,Z=t.grid((1,4,4)); m=(A(X-28)<2.5)&(Y>46)&(Y<100)&(Z>50+(Y-46)*.7)&(Z<88+(Y-46)*.32); t.g[np.broadcast_to(m,t.g.shape)]=ID['casco']; t.where(lambda X,Y,Z:(Y>78)&(Y<92)&(np.floor(Y/4)%2==0),'faixa',only=True); t.where(lambda X,Y,Z:(Y>=96),'detalhe',only=True); add(s,'tail_r','yRot','yaw',16)
    e=s.bone('elev_r',(22,28,70),(70,38,118),None,(28,33,84)); X,Y,Z=e.grid((4,1,4)); e.g[np.broadcast_to((X>26)&(X<66)&(A(Y-33)<2)&(Z>74+(X-26)*.6)&(Z<98+(X-26)*.35),e.g.shape)]=ID['faixa']; e.where(lambda X,Y,Z:X>58,'detalhe',only=True); add(s,'elev_r','xRot','pitch',-24); add(s,'elev_r','xRot','roll',14)
    wing_pair(s,[('wing',None),('flap','wing'),('mis0','wing'),('mis1','wing'),('canard',None),('tail',None),('elev',None)],an(s))
    wheel(s,'f',0,-56,26,5,3); wheel(s,'r',22,22,26,6,3,side=80); wheel(s,'l',-22,22,26,6,3,side=-80)
    s.meta['jets']=[[15,37,84,9],[-15,37,84,9]]; s.meta['head']=[0,62,-34]; return s
# ------------------------------------------------------------------ Beija-Flor: asas que batem, bronze e vapor
def beija_flor():
    s=Ship('beija_flor',plates=((16,28),(8,14)),wear=.5); s.meta['patterns']=True
    b=s.bone('body',(-28,12,-100),(28,74,92)); b.loft([(-52,9,34,52),(-40,14,28,58),(-14,17,22,60),(10,15,22,56),(30,9,28,48)],step=(4,4,8),p=3)
    b.where(lambda X,Y,Z:(Y<34)&(Z>-44),'faixa',only='casco'); b.where(lambda X,Y,Z:(Y>=34)&(Y<37)&(Z>-44),'detalhe',only='casco')
    for i in range(6): r=[4,3,3,2,2,1][i]; b.box(-r,r,41-(r+1)//2,42+r//2,-58-i*7,-50-i*7,'escuro' if i else 'detalhe')
    b.box(-1,1,40,42,-98,-92,'luz')
    for sx in(1,-1): b.box(*sorted((sx*8,sx*13)),47,53,-46,-38,'escuro'); b.box(*sorted((sx*8,sx*13)),46,54,-45,-39,'escuro'); b.box(*sorted((sx*12,sx*14)),48,52,-45,-39,'luz'); b.box(*sorted((sx*12,sx*14)),47,53,-44,-40,'luz'); b.box(*sorted((sx*13,sx*15)),49,51,-43,-41,'borracha')
    cockpit(b,-34,44,((0,0),),w=9,L=30)
    b.box(-12,12,38,62,2,16,'metal'); b.box(-13,13,46,52,0,18,'ouro'); b.cyl('x',(55,9),8,-14,14,'cobre',step=(1,2,2)); b.box(-3,3,60,70,12,16,'cobre'); b.box(-4,4,70,72,11,17,'ouro')
    # estrutura de bronze ate a cauda
    b.box(-4,4,34,42,28,70,'metal'); 
    for z in(34,46,58): b.box(-6,6,32,44,z,z+4,'ouro')
    canopy(s,-36,0,11,54,70,slope=2,ribs=()); ladder(s,-18,-18,46,sg=-1)
    # duas asas por lado que batem em contratempo
    for j,(z,a,L) in enumerate(((2,16,92),(14,-20,78))):
        n='w%d_r'%j; w=s.bone(n,(8,54,z-22),(16+L+4,64,z+40),None,(12,58,z),(0,a,6)); X,Y,Z=w.grid((2,1,2)); t=np.clip((X-14)/L,0,1); wd=7+17*np.sin(np.pi*np.minimum(1,t*.9+.12)); m=(X>14)&(X<14+L)&(A(Y-58)<1.1)&(Z-z>-4-t*3)&(Z-z<wd); w.g[np.broadcast_to(m,w.g.shape)]=ID['vidro']
        vein=((np.floor((X-14))%16)<2)|(Z-z<-1-t*3)|((Z-z>8)&(Z-z<10)); w.g[np.broadcast_to(m&vein,w.g.shape)]=ID['ouro']; w.cyl('z',(12,58),4,z-6,z+8,'ouro'); w.where(lambda X,Y,Z:X>14+L*.9,'faixa',only='vidro')
        add(s,n,'zRot','flap',34*(1 if j==0 else -1)); add(s,n,'yRot','gear',-62 if j==0 else -42); add(s,n,'xRot','flap2',14)
    for i,(a,L) in enumerate(((0,52),(18,60),(-18,60),(34,46),(-34,46))): blade(s,'t%d'%i,None,(0,40-abs(a)//17,68),(0,-90-a,2),L,14,mat='casco' if i%2 else 'faixa',band='detalhe',tip='faixa'); add(s,'t%d'%i,'zRot','pitch',22); add(s,'t%d'%i,'yRot','yaw',16); add(s,'t%d'%i,'yRot','gear',a*.5)
    wing_pair(s,[('w0',None),('w1',None)],an(s))
    for n,x,z in(('r',12,-6),('l',-12,-6)): claw(s,n,x,z,26,.7)
    g=s.bone('skid',(-3,0,40),(3,40,70),None,(0,36,56),(-20,0,0),flat=1); g.box(-1,1,4,36,55,57,'metal'); g.box(-2,2,1,5,52,64,'escuro'); add(s,'skid','xRot','up',-60)
    s.meta['lift']=[[0,20,-2,4]]; s.meta['jets']=[]; s.meta['head']=[0,66,-12]; return s
def plate(s,bone,z0,z1,y):
    """onde o nome vai escrito: a face mais larga do costado nesta faixa"""
    from vox import plate_x; s.meta['plate']=[plate_x(s.bones[bone],z0,z1,y),y,z0,z1]
PLATE=dict(swallow=('body',-20,40,36),hawk=('body',-40,36,54),macaw=('hold',-50,60,118),harpy=('neck',-168,-124,140),carcara=('body',-22,40,38),beija_flor=('body',-28,8,42))
ALL=dict(swallow=swallow,hawk=hawk,macaw=macaw,harpy=harpy,carcara=carcara,beija_flor=beija_flor)
if __name__=='__main__':
    for n in (sys.argv[1:] or ALL): q=ALL[n](); plate(q,*PLATE[n]); q.build(1024)
