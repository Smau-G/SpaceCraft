import sys; sys.path.insert(0,'/home/user/ship/tools')
from vox import *
import numpy as np
A=np.abs
def blade(s,name,parent,piv,rot,L,W,th=3,mat='casco',band='faixa',tip='ouro',side=1,curve=.0,**k):
    """pena: lamina comprida em +x (ou -x), ponta arredondada, nervura no meio, barbas em degraus atras"""
    piv=(int(round(piv[0])),int(round(piv[1])),int(round(piv[2]))); w0=W//2; b=s.bone(name,(piv[0]-4,piv[1]-3,piv[2]-w0-4),(piv[0]+L+2,piv[1]+4,piv[2]+w0+10),parent,piv,rot,plates=(26,16) and ((22,40),(7,12)),**k)
    X,Y,Z=b.grid((2,1,2)); x=X-piv[0]; z=Z-piv[2]-curve*x*x/L; y=Y-piv[1]
    t=np.clip(x/L,0,1); wf=w0*(.62+.38*np.minimum(1,t*2.2)); lead=-wf; trail=wf*1.15
    r=np.clip((x-(L-w0))/w0,0,1); lead=lead*np.sqrt(np.clip(1-r**2,0,1)); trail=trail*np.sqrt(np.clip(1-(r*.96)**2.4,0,1))
    m=(x>=-4)&(x<=L)&(z>=lead)&(z<=trail)&(A(y)<=th/2.)
    b.g[np.broadcast_to(m,b.g.shape)]=ID[mat]
    # barbas: rasgos no bordo de fuga
    b.where(lambda X,Y,Z:(((X-piv[0])%26)<2)&(Z-piv[2]-curve*(X-piv[0])**2/L>wf*.55)&(X-piv[0]>L*.35)&(X-piv[0]<L-8),None,only=True)
    b.where(lambda X,Y,Z:(X-piv[0]>L*.70)&(X-piv[0]<L*.88),band,only=True)
    b.where(lambda X,Y,Z:(X-piv[0]>=L*.88),tip,only=True)
    b.where(lambda X,Y,Z:((X-piv[0]>L*.66)&(X-piv[0]<=L*.70)),'escuro',only=True)
    # nervura
    q=(np.broadcast_to((A(Z-piv[2]-curve*(X-piv[0])**2/L)<=1)&(x>=-4)&(x<L*.86)&(A(y)<=th/2.+1),b.g.shape)); b.g[q]=ID['metal']
    return b
def body():
    s=Ship('uirapuru',wear=.25,plates=((20,38),(10,18))); s.meta['patterns']=True
    b=s.bone('body',(-72,12,-196),(72,122,176))
    # cabeca redonda, pescoco, ombros largos, cauda fina
    b.loft([(-184,17,38,72),(-168,26,32,82),(-144,34,28,92),(-112,36,28,96),(-92,34,28,92),(-72,38,24,90),(-40,50,20,90),(0,56,20,92),(48,54,20,92),(96,44,24,88),(136,34,28,84),(168,28,36,80)],step=(4,4,12),p=3.4)
    b.where(lambda X,Y,Z:(Y<32)&(Z>-172),'ladrilho',only=True)
    b.where(lambda X,Y,Z:(Y>=32)&(Y<36)&(Z>-172),'escuro',only=True)
    # capuz vermelho com a borda em escamas
    ed=lambda Y,X:-70+6*(np.floor(((Y+A(X))%16)/4)%4>1)+np.where(Y>70,(Y-70)*1.6,0)
    b.where(lambda X,Y,Z:(Z<ed(Y,X))&(Y>=36),'faixa',only='casco',step=2)
    # linha dourada do bico ate a cauda, na altura da asa
    b.where(lambda X,Y,Z:(Y>=56)&(Y<59)&(Z>-20)&(Z<150),'detalhe',only='casco')
    # colar de ouro
    for z,g in((-66,2),(-58,1)):
        X,Y,Z=b.grid((4,4,1)); w=40+ (z+66)*.5; m=(A(X)/(w+g+3))**3.4+(A(Y-56)/(36+g+2))**3.4<=1; m=m&(Z>z-3)&(Z<z+3); b.g[np.broadcast_to(m,b.g.shape)&(b.g==0)]=ID['detalhe']
    # olho: fresta de luz sob a sobrancelha, em orbita escura com aro de ouro
    for sx in(1,-1):
        X,Y,Z=b.grid(1); XX=X*sx; dz=Z+148; dy=Y-66; r=np.sqrt(dy**2+dz**2); sh=b.g.shape; bc=lambda m:np.broadcast_to(m,sh)
        side=XX>24
        b.g[bc(side&(r<12)&(XX<38))&(b.g==0)]=ID['escuro']; b.g[bc(side&(r<12)&(XX>=37)&(XX<38))]=ID['escuro']
        b.g[bc(side&(r<12)&(r>=10)&(XX>=37)&(XX<39))]=ID['detalhe']
        b.g[bc(side&(r<10)&(XX>=36))]=0; b.g[bc(side&(r<10)&(XX>=33)&(XX<36))]=ID['borracha']
        b.g[bc(side&(r<8)&(XX>=34)&(XX<37))]=ID['luz']; b.g[bc(side&(A(dz+1)<1.6)&(A(dy)<6.5)&(XX>=34)&(XX<38))]=ID['borracha']
        # sobrancelha inclinada, cobre o alto do olho e desce para o bico
        lid=lambda dz:4.5+dz*.32
        b.g[bc(side&(A(dz)<18)&(dy>lid(np.floor(dz/4)*4))&(dy<lid(np.floor(dz/4)*4)+7)&(XX<42-np.maximum(0,(-dz-8)*.8)))]=ID['faixa']
        b.g[bc(side&(A(dz)<18)&(dy>lid(np.floor(dz/4)*4))&(dy<lid(np.floor(dz/4)*4)+2)&(XX<42-np.maximum(0,(-dz-8)*.8)))]=ID['detalhe']
    # poco da cabine
    b.cut(-16,16,72,100,-134,-92); b.box(-18,18,68,72,-136,-90,'dentro')
    b.box(-16,16,72,82,-134,-128,'dentro'); b.box(-14,14,82,84,-133,-128,'escuro'); b.box(-11,-3,78,84,-128,-127,'luz'); b.box(-1,7,78,84,-128,-127,'luz'); b.box(9,12,78,84,-128,-127,'brasa')
    b.box(-8,8,72,76,-114,-98,'banco'); b.box(-8,8,76,94,-100,-96,'banco'); b.box(-6,6,94,99,-100,-97,'escuro'); b.mbox(8,11,76,79,-114,-100,'escuro')
    # tomadas de ar nos ombros
    b.mbox(44,60,56,80,-34,-2,'casco'); b.mbox(46,58,58,78,-36,-34,'detalhe'); b.mcut(48,56,60,76,-36,-26); b.mbox(48,56,60,76,-26,-25,'escuro')
    for y in(63,67,71): b.mbox(48,56,y,y+1,-33,-31,'metal')
    # espinha e base da peca de cima
    b.box(-12,12,86,97,-64,132,'casco'); b.box(-8,8,97,99,-60,-6,'escuro'); b.box(-14,14,92,98,-4,64,'metal'); b.box(-12,12,98,99,-2,62,'escuro')
    for z in(-1,55): b.mbox(8,12,99,100,z,z+6,'ouro')
    b.box(-8,8,96,98,70,126,'escuro')
    for z in range(74,122,8): b.box(-6,6,98,99,z,z+4,'metal')
    # canos de cobre no flanco, com bracadeiras
    for y,r in((44,3),(50,2.1)):
        for sx in(1,-1):
            for z in range(52,140,4):
                w=int(np.interp(z,[44,92,136,168],[56,47,37,30])); b.cyl('z',(sx*w,y),r,z,z+5,'cobre')
    for z in(60,86,112,134):
        w=int(np.interp(z,[44,92,136,168],[56,47,37,30])); b.mbox(w-3,w+4,40,54,z,z+3,'ouro')
    # escotilha lateral com moldura e degrau
    for sx in(1,-1):
        x0,x1=(48,58) if sx>0 else(-58,-48)
        b.box(x0,x1,38,40,4,32,'metal'); 
    # antepara dos motores
    b.box(-26,26,38,76,168,174,'escuro'); b.box(-22,22,42,72,174,176,'metal')
    # raiz das asas
    b.mbox(50,62,58,74,2,60,'escuro'); b.mbox(60,64,60,72,6,56,'detalhe')
    # jatos de pouso na barriga
    for z in(-52,84): b.mbox(12,28,16,22,z,z+18,'escuro'); b.mcut(14,26,16,20,z+2,z+16); b.mbox(14,26,20,21,z+2,z+16,'brasa')
    # farois de pouso
    b.mbox(10,16,30,36,-172,-164,'escuro'); b.mbox(11,15,31,35,-174,-172,'luz')
    # vigias
    for z in(-24,84,100):
        w=int(np.interp(z,[-40,0,44,92,136],[50,57,55,45,34])); b.mbox(w-6,w+1,66,74,z,z+8,'ouro'); b.mbox(w-4,w+2,68,72,z+2,z+6,'luz')
    b.box(-2,2,99,101,-24,-20,'vermelha')
    # ---- decalques
    haz={'#':('escuro',5),'o':('ouro',2)}
    W={'#':('branco',1)}
    b.stamp('+y',-5,-190+120,'''
....#....
...###...
..#####..
.###.###.
##.....##''',{'#':('detalhe',2)})
    for sg in('+x','-x'): b.stamp(sg,-34,54,'''
..#....#..#.#.
.##...#.#.#.#.
#.#...#.#.###.
..#...#.#...#.
..#....#....#.''',W,depth=8)
    # ---- cabine de vidro, abre para tras
    c=s.bone('canopy',(-20,82,-142),(20,116,-88),'body',(0,92,-90)); 
    for i,(z,t,w) in enumerate(((-142,88,12),(-136,94,16),(-128,100,16),(-120,104,16),(-112,106,16),(-104,106,16),(-96,102,16))):
        z1=z+(6 if i==0 else 8); z1=min(z1,-90); c.box(-w,w,84,t,z,z1,'vidro')
    c.cut(-14,14,84,86,-134,-92)
    for i,(z,t,w) in enumerate(((-142,88,12),(-136,94,16),(-128,100,16),(-120,104,16),(-112,106,16),(-104,106,16),(-96,102,16))):
        z1=min(z+(6 if i==0 else 8),-90); y1=t-2; 
        if i>0: c.g[c.sl(-w+2,w-2,84,min(y1,[0,86,92,98,102,104,100][i] if i<5 else y1),z,z1)]=0
    c.box(-16,16,83,86,-142,-90,'escuro'); c.cut(-14,14,83,86,-138,-92)
    c.mbox(14,17,86,104,-104,-101,'escuro'); c.box(-17,17,104,107,-104,-101,'escuro')
    c.box(-16,16,84,102,-92,-89,'escuro'); c.box(-1,1,106,108,-112,-96,'ouro'); c.mbox(14,17,86,102,-124,-122,'escuro'); c.box(-17,17,102,105,-124,-122,'escuro')
    # ---- escada
    l=s.bone('ladder',(-44,2,-124),(-34,66,-104),'body',(-36,64,-114),(0,0,-6))
    l.box(-40,-38,4,64,-122,-120,'metal'); l.box(-40,-38,4,64,-108,-106,'metal')
    for y in range(8,62,8): l.box(-40,-38,y,y+2,-120,-108,'ouro')
    # ---- pernas de passaro: coxa, canela, tres dedos na frente e um atras
    def leg(n,x,z,h,scale):
        t=s.bone('leg_'+n,(x-8,h-24,z-9),(x+8,h+4,z+9),'body',(x,h,z),(14,0,0),flat=1); t.box(x-6,x+6,h-22,h+2,z-7,z+7,'escuro'); t.box(x-7,x+7,h-10,h-4,z-8,z+8,'ouro')
        q=s.bone('shin_'+n,(x-4,2,z-5),(x+4,h-16,z+5),'leg_'+n,(x,h-20,z),(-26,0,0),flat=1); q.box(x-3,x+3,4,h-18,z-3,z+3,'metal'); q.box(x-4,x+4,8,11,z-4,z+4,'ouro')
        f=s.bone('foot_'+n,(x-16,0,z-24),(x+16,8,z+18),'shin_'+n,(x,4,z),(12,0,0),flat=1); f.box(x-5,x+5,2,7,z-6,z+6,'escuro')
        f.box(x-3,x+3,1,5,z-18,z-6,'escuro'); f.box(x-2,x+2,0,3,z-23,z-18,'ouro'); f.box(x-2,x+2,1,4,z+6,z+13,'escuro'); f.box(x-1,x+1,0,2,z+13,z+17,'ouro')
        for e in(1,-1):
            for i in range(5): f.box(*sorted((x+e*(4+i),x+e*(7+i))),1,5,z-7-i*2,z-3-i*2,'escuro')
            f.box(*sorted((x+e*9,x+e*12)),0,3,z-20,z-15,'ouro')
    leg('f',0,-104,32,1); leg('r',34,62,32,1); leg('l',-34,62,32,1)
    an=s.meta['anim']=[]
    def a(b,ax,sig,k,**kw): an.append(dict(b=b,a=ax,s=sig,k=k,**kw))
    a('canopy','xRot','open',52); a('ladder','y','up',50); a('ladder','hide','up',.5)
    for n in 'frl':
        a('leg_'+n,'xRot','up',-100,de=.15,ate=1); a('shin_'+n,'xRot','up',150,de=0,ate=.8); a('foot_'+n,'xRot','up',-60); a('leg_'+n,'hide','up',.985)
        a('shin_'+n,'y','squash',5); a('leg_'+n,'xRot','squash',10)
    s.meta['board']=dict(type='ladder',x=-39,z=-114,y=64); s.meta['head']=[0,88,-108]; s.meta['lift']=[[x,18,z,5] for x in(-20,20) for z in(-43,93)]
    from vox import plate_x; s.meta['plate']=[plate_x(b,-34,26,42),42,-34,26]
    return s
def wings_feather():
    s=Ship('uirapuru_wings_feather',wear=.25,plates=((22,40),(8,14))); s.meta['patterns']=True
    r=s.bone('arm_r',(54,56,-6),(122,80,64),None,(60,67,30),(0,0,5))
    r.loft([(-2,1,64,68),(2,1,64,68)],step=1) if 0 else None
    # braco em degraus: grosso na raiz, fino no pulso
    for i,x in enumerate(range(60,120,6)):
        z0=4+i*1; z1=54-i*2; y0=61+i//4; y1=75-i//3; r.box(x,x+6,y0,y1,z0,z1,'casco'); r.box(x,x+6,y0+3,y1-3,z0-3,z0,'detalhe')
    r.where(lambda X,Y,Z:(X>84)&(X<92),'faixa',only='casco'); r.box(64,82,75,76,16,40,'escuro'); r.box(68,78,76,77,20,36,'metal')
    r.cyl('y',(114,26),9,59,77,'ouro'); r.cyl('y',(114,26),5,77,79,'escuro')
    an=s.meta['anim']=[]
    n=7; Ls=[132,136,130,118,102,86,70]
    for i in range(n):
        # abertas: leque; fechadas: dobradas para tras
        op=[4,-10,-23,-36,-48,-60,-72][i]; x0=112-i*2; b=blade(s,'f%d_r'%i,'arm_r',(x0,71-i*1.6,26+i*1.5),(0,op,3-i*.6),Ls[i],22-i,side=1,curve=.12)
        an.append(dict(b='f%d_r'%i,a='yRot',s='gear',k=-(74+op)*.93+(-i*1.0))); an.append(dict(b='f%d_r'%i,a='zRot',s='sway',k=.7+.15*i,f=.23,d=-i*.5)); an.append(dict(b='f%d_r'%i,a='zRot',s='roll',k=-6)); an.append(dict(b='f%d_r'%i,a='yRot',s='boost',k=-9-i*1.0))
    an.append(dict(b='arm_r',a='zRot',s='gear',k=8)); an.append(dict(b='arm_r',a='zRot',s='main',k=-5))
    L=r.copyx('arm_l')
    for i in range(n): s.bones['f%d_r'%i].copyx('f%d_l'%i,parent='arm_l')
    for q in list(an):
        q=dict(q); q['b']=q['b'].replace('_r','_l'); q['k']=-q['k'] if not(q['s']=='roll') else q['k']; an.append(q)
    return s
def engines_twin():
    s=Ship('uirapuru_engines_twin',wear=.25); s.meta['patterns']=True
    e=s.bone('eng_r',(30,22,64),(82,80,196))
    c=(58,48); e.box(38,60,44,58,96,150,'escuro')
    for z in range(72,176,4):
        t=(z-72)//8*8/104; rr=[16,16,18,18,20,20,20,20,20,20,18,18,18,16,16,16][min(15,int(t*16))]; e.cyl('z',c,rr,z,z+4,'casco',step=(4,4,1),p=3)
    e.cyl('z',c,17,68,72,'detalhe',step=(2,2,1),p=2.4); e.cyl('z',c,13,66,86,None,p=2.4); e.cyl('z',c,13,86,88,'escuro',p=2.4); e.cyl('z',c,5,72,86,'metal',r2=5); e.cyl('z',c,3,68,72,'ouro')
    for k in range(4): 
        e.box(c[0]-13,c[0]+13,c[1]-1,c[1]+1,80,83,'metal'); e.box(c[0]-1,c[0]+1,c[1]-13,c[1]+13,80,83,'metal')
    e.cyl('z',c,20,100,106,'faixa',step=(2,2,1),p=2.4); e.cyl('z',c,19.5,140,143,'detalhe',step=(2,2,1),p=2.4)
    # aneis de brilho
    for z in(148,156): e.cyl('z',c,18,z,z+4,'escuro',step=(2,2,1),p=2.4); e.cyl('z',c,17,z+4,z+6,'luz',step=(2,2,1),p=2.4)
    # bocal
    for i,z in enumerate(range(170,194,3)): e.cyl('z',c,14+i*.5,z,z+3,'escuro' if i%2 else 'metal',p=2.4)
    e.cyl('z',c,11.5,178,196,None,p=2.4); e.cyl('z',c,11.5,176,178,'brasa',p=2.4); e.cyl('z',c,6,178,179,'luz')
    e.box(54,62,66,74,92,132,'escuro'); e.box(56,60,74,75,96,128,'cobre')
    e.stamp('+x',108,58,'''
###.###.###.###.###.
.###.###.###.###.###
..###.###.###.###.##''',{'#':('escuro',5),'.':('ouro',2)})
    e.copyx('eng_l')
    s.meta['jets']=[[58,48,178,11],[-58,48,178,11]]
    return s
def tail_fan():
    s=Ship('uirapuru_tail_fan',wear=.25); s.meta['patterns']=True; an=s.meta['anim']=[]
    h=s.bone('hub',(-20,60,150),(20,90,196)); h.box(-16,16,66,82,152,184,'casco'); h.box(-14,14,82,84,156,180,'escuro'); h.box(-18,18,70,78,164,176,'detalhe'); h.cyl('y',(0,184),12,68,81,'ouro')
    for i,(a,L) in enumerate(((0,104),(16,100),(-16,100),(32,90),(-32,90),(48,76),(-48,76))):
        n='t%d'%i; blade(s,n,'hub',(0,79-abs(a)//16*2,184),(0,-90-a,4),L,24,curve=0); an.append(dict(b=n,a='yRot',s='gear',k=a*.62)); an.append(dict(b=n,a='yRot',s='boost',k=a*.35)); an.append(dict(b=n,a='zRot',s='pitch',k=14)); an.append(dict(b=n,a='zRot',s='sway',k=.9,f=.19,d=abs(a)*.03)); an.append(dict(b=n,a='yRot',s='yaw',k=10))
    return s
def bow_lance():
    s=Ship('uirapuru_bow_lance',wear=.25); s.meta['patterns']=False
    b=s.bone('beak',(-20,30,-244),(20,80,-168))
    b.loft([(-236,1,53,56),(-228,3,51,58),(-212,7,48,62),(-192,14,42,68),(-174,19,37,73)],'detalhe',step=(2,2,6),p=2.6)
    b.where(lambda X,Y,Z:(Y<52),'escuro',only='detalhe'); b.where(lambda X,Y,Z:(Y>=51)&(Y<53)&(Z>-226),'borracha',only=True)
    b.box(-1,1,54,56,-243,-234,'metal'); b.box(-1,1,54,56,-244,-243,'luz')
    b.mbox(12,17,58,62,-190,-184,'borracha'); b.box(-3,3,68,74,-196,-172,'ouro')
    return s
def spine_crest():
    s=Ship('uirapuru_spine_crest',wear=.25); an=s.meta['anim']=[]
    h=s.bone('base',(-14,98,-8),(14,112,66)); h.box(-10,10,99,105,0,58,'casco'); h.box(-8,8,105,107,4,54,'detalhe'); h.box(-3,3,107,110,40,50,'escuro')
    for i,L in enumerate((62,56,48,40,32)):
        n='c%d'%i; blade(s,n,'base',(0,107,8+i*9),(90,-90,-62+i*7),L,13,mat='faixa',band='detalhe',tip='luz' if i==0 else 'ouro'); an.append(dict(b=n,a='zRot',s='main',k=26-i*2)); an.append(dict(b=n,a='zRot',s='open',k=-20+i*2)); an.append(dict(b=n,a='zRot',s='sway',k=1.2,f=.31,d=i*.6))
    return s

def bow_ram():
    s=Ship('uirapuru_bow_ram',wear=.5); b=s.bone('beak',(-28,28,-228),(28,82,-168))
    for i,(z,w,y0,y1) in enumerate(((-224,4,38,58),(-216,8,36,62),(-208,12,34,66),(-200,16,33,70),(-192,20,32,73),(-184,23,31,76),(-176,24,30,78))):
        b.box(-w,w,y0,y1,z,z+8,'metal'); b.box(-w,w,y0,y0+4,z,z+8,'escuro'); b.box(-3,3,y1,y1+3,z,z+8,'ouro')
        b.mbox(w-2,w+2 if w<24 else w+3,46,52,z,z+8,'faixa')
    for z in range(-206,-170,12):
        for y in(40,58,68): b.mbox(19,21,y,y+2,-190,-188,'ouro') if z==-206 else None
    b.box(-24,24,34,38,-176,-174,'ouro'); 
    b.stamp('+x',-200,46,"""
..#.#.#.#.#.#.
.#.#.#.#.#.#..""",{'#':('escuro',6)})
    return s
def bow_drill():
    s=Ship('uirapuru_bow_drill',wear=.6); an=s.meta['anim']=[]
    b=s.bone('beak',(-24,30,-190),(24,80,-168)); b.box(-20,20,36,76,-180,-170,'detalhe'); b.box(-16,16,40,72,-188,-180,'escuro'); b.mbox(20,23,48,64,-184,-172,'cobre')
    d=s.bone('drill',(-18,38,-252),(18,74,-186),'beak',(0,56,-186))
    X,Y,Z=d.grid((2,2,1))
    for i,z in enumerate(range(-250,-188,4)):
        r=1.5+i*1.05; d.cyl('z',(0,56),r,z,z+4,'metal',step=(2,2,1))
    ang=np.arctan2(Y-56,X); rr=np.sqrt(X*X+(Y-56)**2); lim=1.5+(Z+250)/4*1.05
    for k in(0,1,2):
        ph=((ang+Z*.11+k*2.0944)%(2*np.pi)); d.g[np.broadcast_to((ph<.75)&(rr<=lim+2.2)&(rr>lim-2)&(Z>-246)&(Z<-190),d.g.shape)]=ID['ouro']
    d.box(-1,1,55,57,-252,-248,'luz')
    an.append(dict(b='drill',a='zRot',s='drill',k=360))
    return s
def bow_cannon():
    s=Ship('uirapuru_bow_cannon',wear=.4); an=s.meta['anim']=[]
    b=s.bone('beak',(-30,28,-206),(30,82,-168)); 
    for z,w,y0,y1 in((-200,10,48,64),(-192,14,44,68),(-184,18,40,72),(-176,20,37,75)): b.box(-w,w,y0,y1,z,z+8,'detalhe'); b.box(-w,w,y0,y0+4,z,z+8,'escuro')
    b.mbox(17,28,42,56,-190,-168,'escuro'); b.mbox(18,27,56,58,-188,-170,'ouro'); b.box(-3,3,68,75,-198,-174,'ouro')
    for sx,n in((1,'r'),(-1,'l')):
        g=s.bone('gun_'+n,(min(sx*17,sx*29),42,-250),(max(sx*17,sx*29),56,-186),'beak',(sx*23,49,-188)); c=(sx*23,49)
        g.cyl('z',c,5,-206,-186,'metal'); g.cyl('z',c,3,-238,-206,'escuro'); g.cyl('z',c,4,-246,-238,'metal'); g.cyl('z',c,2.1,-248,-243,None); g.cyl('z',c,2.1,-243,-242,'brasa'); g.cyl('z',c,4.1,-226,-222,'ouro'); g.cyl('z',c,4.1,-216,-212,'luz')
        an.append(dict(b='gun_'+n,a='z',s='fire_'+n,k=8))
    return s
def wing_pair(s,bones,an):
    for n,par in bones: s.bones[n+'_r'].copyx(n+'_l',parent=None if par is None else par+'_l')
    for q in list(an):
        if q['b'].endswith('_r'):
            q=dict(q); q['b']=q['b'][:-2]+'_l'
            if q['a'] in('yRot','zRot','x') and q['s'] not in('roll',): q['k']=-q['k']
            if q['a']=='xRot' and q['s']=='roll': q['k']=-q['k']
            an.append(q)
def wings_delta():
    s=Ship('uirapuru_wings_delta',plates=((24,44),(12,20)),wear=.3); s.meta['patterns']=True; an=s.meta['anim']=[]
    r=s.bone('arm_r',(54,58,-70),(196,78,120),None,(60,67,30),(0,0,-3))
    X,Y,Z=r.grid((6,1,6)); t=(X-56)/136; le=-60+t*150; te=112-t*4; th=np.maximum(2,np.round(7-t*5)); m=(X>56)&(X<192)&(Z>le)&(Z<te)&(A(Y-67)<th); r.g[np.broadcast_to(m,r.g.shape)]=ID['casco']
    r.where(lambda X,Y,Z:(Z<le+10),'detalhe',only='casco',step=1); r.where(lambda X,Y,Z:(X>150)&(X<168),'faixa',only='casco'); r.where(lambda X,Y,Z:(X>172),'faixa',only='casco')
    r.where(lambda X,Y,Z:(Y<65),'ladrilho',only='casco'); r.box(72,120,73,75,10,60,'escuro'); 
    for x in range(76,118,8): r.box(x,x+4,75,76,14,56,'metal')
    r.box(186,194,58,76,88,118,'escuro'); r.box(187,193,64,68,85,88,'luz'); r.box(188,192,65,67,118,120,'vermelha')
    f=s.bone('flap_r',(80,64,106),(180,71,136),'arm_r',(80,67,110)); f.box(82,176,65,69,111,126,'casco'); f.box(82,176,65,69,126,132,'faixa'); f.box(82,176,66,68,108,111,'escuro')
    an+=[dict(b='flap_r',a='xRot',s='pitch',k=-22),dict(b='flap_r',a='xRot',s='roll',k=20),dict(b='arm_r',a='zRot',s='gear',k=52),dict(b='arm_r',a='zRot',s='sway',k=.5,f=.2)]
    wing_pair(s,[('arm',None),('flap','arm')],an); return s
def wings_cargo():
    s=Ship('uirapuru_wings_cargo',plates=((20,34),(12,18)),wear=.8); s.meta['patterns']=True; an=s.meta['anim']=[]
    r=s.bone('arm_r',(54,54,-10),(176,84,72),None,(60,67,30)); r.box(58,172,62,74,4,56,'casco'); r.box(58,172,64,72,0,4,'detalhe'); r.box(64,168,74,76,16,44,'escuro'); r.box(96,104,61,75,4,56,'faixa'); r.box(148,156,61,75,4,56,'faixa')
    for x in(70,112,132,160): r.box(x,x+4,76,78,18,42,'metal')
    for i,x in enumerate((84,136)):
        p=s.bone('pod%d_r'%i,(x-20,12,-34),(x+20,64,82),'arm_r',(x,62,30)); p.box(x-16,x+16,20,56,-24,72,'casco'); p.box(x-14,x+14,18,58,-28,76,'escuro'); p.box(x-16,x+16,20,56,-22,70,'casco')
        for z in(-22,20,62): p.box(x-17,x+17,19,57,z,z+8,'ouro' if z==20 else 'metal')
        p.box(x-4,x+4,56,62,8,40,'escuro'); p.box(x-10,x+10,28,48,-32,-28,'faixa'); p.box(x-3,x+3,36,40,-33,-32,'luz')
        p.stamp('+x',30,48,"""
.######.
#......#
#.#..#.#
#..##..#
#..##..#
#.#..#.#
#......#
.######.""",{'#':('branco',1)}); an.append(dict(b='pod%d_r'%i,a='zRot',s='roll',k=-5)); an.append(dict(b='pod%d_r'%i,a='xRot',s='main',k=4)); an.append(dict(b='pod%d_r'%i,a='y',s='sway',k=.5,f=.4,d=i))
    r.box(170,176,60,78,8,52,'escuro'); r.box(175,176,66,70,12,16,'luz')
    wing_pair(s,[('arm',None),('pod0','arm'),('pod1','arm')],an); return s
def wings_sail():
    s=Ship('uirapuru_wings_sail',plates=((20,34),(12,18)),wear=.3); s.meta['patterns']=True; an=s.meta['anim']=[]
    r=s.bone('arm_r',(54,56,-2),(104,80,64),None,(60,67,30)); r.box(58,98,61,74,4,56,'casco'); r.box(58,98,64,71,0,4,'detalhe'); r.box(80,86,60,75,4,56,'faixa'); r.cyl('z',(98,68),6,2,58,'ouro')
    prev='arm_r'; x=98
    for i in range(4):
        w=[40,38,34,28][i]; d=[70,64,56,44][i]; z0=30-d//2
        p=s.bone('v%d_r'%i,(x-2,64,z0-2),(x+w+3,73,z0+d+2),prev,(x,68,30),(0,0,0),flat=1); p.box(x+2,x+w-1,67,69,z0+2,z0+d-2,'solar'); p.box(x+1,x+w,66,70,z0,z0+3,'ouro'); p.box(x+1,x+w,66,70,z0+d-3,z0+d,'ouro'); p.box(x+1,x+3,66,70,z0,z0+d,'metal'); p.box(x+w-2,x+w,66,70,z0,z0+d,'metal'); p.box(x+1,x+w,66,70,29,31,'metal')
        rows='\n'.join(''.join('b' if (a%8 in(0,)) or (bb%8==0) else ('c' if (a%8+bb%8) in(3,4) else '.') for a in range(w-5)) for bb in range(d-6))
        p.stamp('+y',x+3,z0+3,rows,{'b':('solar',6),'c':('solar',2),'.':('solar',4)})
        an.append(dict(b='v%d_r'%i,a='zRot',s='gear',k=[78,-158,158,-158][i])); an.append(dict(b='v%d_r'%i,a='zRot',s='sway',k=1.2,f=.17,d=-i*.7)); prev='v%d_r'%i; x+=w
    wing_pair(s,[('arm',None),('v0','arm'),('v1','v0'),('v2','v1'),('v3','v2')],an); return s
def nozzle(b,c,r,z0,n=8,glow='brasa',st=3):
    for i in range(n): b.cyl('z',c,r+i*.5,z0+i*st,z0+i*st+st,'escuro' if i%2 else 'metal',p=2.4)
    b.cyl('z',c,r-2,z0+st*2,z0+n*st,None,p=2.4); b.cyl('z',c,r-2,z0+st*2-2,z0+st*2,glow,p=2.4); b.cyl('z',c,(r-2)/2,z0+st*2,z0+st*2+1,'luz')
def engines_trio():
    s=Ship('uirapuru_engines_trio',wear=.4); s.meta['patterns']=True
    e=s.bone('eng_r',(28,16,70),(88,84,190)); c=(58,48); e.box(36,60,42,60,96,146,'escuro')
    e.cyl('z',c,22,84,152,'casco',step=(4,4,1),p=3); e.cyl('z',c,23.5,84,90,'detalhe',step=(4,4,1),p=3); e.cyl('z',c,23.5,118,126,'faixa',step=(4,4,1),p=3); e.cyl('z',c,16,78,84,'escuro',step=(4,4,1),p=3); e.cyl('z',c,10,76,78,'luz',p=2.4)
    for z in(94,102,132,140): e.cyl('z',c,23.5,z,z+3,'cobre',step=(4,4,1),p=3)
    nozzle(e,c,17,152,9,st=4); e.copyx('eng_l')
    m=s.bone('eng_c',(-26,30,166),(26,84,204)); m.cyl('z',(0,57),20,168,176,'detalhe',step=(4,4,1),p=3); nozzle(m,(0,57),15,174,7,st=4)
    s.meta['jets']=[[58,48,184,16],[-58,48,184,16],[0,57,200,13]]; return s
def engines_nuclear():
    s=Ship('uirapuru_engines_nuclear',wear=.4); s.meta['patterns']=True; an=s.meta['anim']=[]
    e=s.bone('eng_c',(-60,14,120),(60,100,250)); c=(0,56)
    e.cyl('z',c,16,168,200,'metal',step=(4,4,1),p=3); e.cyl('z',c,24,176,184,'detalhe',step=(4,4,1),p=3); e.cyl('z',c,19,186,192,'verde',step=(2,2,1)); nozzle(e,c,16,200,12,'verde',4)
    for sx in(1,-1):
        for (cy,zz) in((48,130),(48,130)):
            q=(sx*46,48); e.cyl('z',q,11,126,192,'branco',step=(2,2,1)); e.cyl('z',q,8,122,126,'branco',step=(2,2,1)); e.cyl('z',q,8,192,196,'branco',step=(2,2,1)); e.cyl('z',q,12,140,145,'ouro',step=(2,2,1)); e.cyl('z',q,12,174,179,'ouro',step=(2,2,1))
        e.box(*sorted((sx*20,sx*40)),45,51,150,158,'escuro'); e.box(*sorted((sx*14,sx*46)),50,54,184,188,'cobre')
        e.stamp('+x' if sx>0 else '-x',150 if sx>0 else 150,53,"""
...####...
..######..
.#.####.#.
##..##..##
###.##.###
....##....
...####...
..######..""",{'#':('escuro',5)},depth=6)
    for i in range(4):
        n='fin%d'%i; f=s.bone(n,(-3,78,170),(3,116,204),'eng_c',(0,56,186),(0,0,45+i*90),flat=1); f.box(-1,1,78,114,174,200,'cobre'); f.box(-2,2,78,82,172,202,'metal'); f.box(-1,1,110,114,174,200,'brasa')
    s.meta['jets']=[[0,56,240,20]]; return s
def engines_ring():
    s=Ship('uirapuru_engines_ring',wear=.2); s.meta['patterns']=True; an=s.meta['anim']=[]
    c=(0,56); h=s.bone('hub',(-26,28,164),(26,84,216)); h.cyl('z',c,18,168,200,'escuro',step=(4,4,1),p=3); h.cyl('z',c,20,176,182,'ouro',step=(4,4,1),p=3); h.cyl('z',c,12,200,208,'metal'); h.cyl('z',c,9,207,210,'luz')
    r=s.bone('ring',(-92,-36,174),(92,148,206),'hub',(0,56,190)); X,Y,Z=r.grid((4,4,4)); rr=np.sqrt(X*X+(Y-56)**2); ang=np.degrees(np.arctan2(Y-56,X))%60
    m=(rr<88)&(rr>70)&(A(Z-190)<13); r.g[np.broadcast_to(m,r.g.shape)]=ID['casco']; r.g[np.broadcast_to((rr<88)&(rr>70)&(A(Z-190)<13)&(ang<16),r.g.shape)]=ID['detalhe']
    X,Y,Z=r.grid((2,2,1)); rr=np.sqrt(X*X+(Y-56)**2); r.g[np.broadcast_to((rr<71)&(rr>67)&(A(Z-190)<5),r.g.shape)]=ID['luz']; r.g[np.broadcast_to((rr<82)&(rr>76)&((Z>203)),r.g.shape)&(r.g==0)]=ID['luz']
    for i in range(3):
        a=math.radians(30+i*120); 
        for t in range(16,72): x,y=t*math.cos(a),56+t*math.sin(a); r.box(int(x)-2,int(x)+2,int(y)-2,int(y)+2,186,194,'metal')
    q=s.bone('ring2',(-62,-6,184),(62,118,198),'hub',(0,56,190)); X,Y,Z=q.grid((2,2,2)); rr=np.sqrt(X*X+(Y-56)**2); ang=np.degrees(np.arctan2(Y-56,X))%90; q.g[np.broadcast_to((rr<58)&(rr>50)&(A(Z-191)<5),q.g.shape)]=ID['ouro']; q.g[np.broadcast_to((rr<58)&(rr>50)&(A(Z-191)<7)&(ang<12),q.g.shape)]=ID['luz']
    an+=[dict(b='ring',a='zRot',s='spin',k=360),dict(b='ring2',a='xRot',s='time',k=40,t=9),dict(b='ring2',a='yRot',s='time',k=80,t=4.5),dict(b='ring',a='y',s='gear',k=34),dict(b='hub',a='y',s='gear',k=0)]
    s.meta['jets']=[[0,56,208,8]]; return s
def tail_fork():
    s=Ship('uirapuru_tail_fork',wear=.3); s.meta['patterns']=True; an=s.meta['anim']=[]
    for sx,n in((1,'r'),(-1,'l')):
        lo=(min(sx*18,sx*30),78,120); b=s.bone('fin_'+n,(min(sx*17,sx*31),76,112),(max(sx*17,sx*31),170,214),None,(sx*24,80,150),(0,0,-sx*24)); X,Y,Z=b.grid((1,4,4)); t=(Y-80)/86; m=(A(X-sx*24)<3)&(Y>78)&(Y<166)&(Z>118+t*56)&(Z<190+t*16)
        b.g[np.broadcast_to(m,b.g.shape)]=ID['casco']; b.where(lambda X,Y,Z:(Y>140)&(Y<152),'faixa',only='casco'); b.where(lambda X,Y,Z:(Y>=156),'detalhe',only='casco'); b.where(lambda X,Y,Z:Z<122+(np.floor((Y-78)/4)*4+2)/86*56+2,'detalhe',only='casco')
        q=s.bone('rud_'+n,(min(sx*21,sx*27),84,180),(max(sx*21,sx*27),150,222),'fin_'+n,(sx*24,84,192)); q.where(lambda X,Y,Z:(A(X-sx*24)<2)&(Y>86)&(Y<146)&(Z>190+(np.floor((Y-80)/4)*4)/86*16)&(Z<202+(np.floor((Y-80)/4)*4)/86*16),'faixa'); an.append(dict(b='rud_'+n,a='yRot',s='yaw',k=24))
        b.box(min(sx*22,sx*26),max(sx*22,sx*26),166,168,186,200,'luz'); an.append(dict(b='fin_'+n,a='zRot',s='boost',k=-sx*14))
    return s
def tail_streamer():
    """a cauda de fio do uirapuru-de-cauda-longa: dois fios que ondulam e terminam em raquete de luz"""
    s=Ship('uirapuru_tail_streamer',wear=.2); an=s.meta['anim']=[]
    h=s.bone('hub',(-20,60,150),(20,90,196)); h.box(-14,14,66,80,156,186,'casco'); h.box(-16,16,70,76,166,176,'detalhe'); h.mbox(6,14,68,78,186,190,'ouro')
    for sx,n in((1,'r'),(-1,'l')):
        prev='hub'; z=188
        for i in range(7):
            L=24; b=s.bone('w%d_%s'%(i,n),(sx*10-5,68,z-2),(sx*10+5,78,z+L+2),prev,(sx*10,73,z),(0,sx*4 if i==0 else sx*1.5,0),flat=1); w=[3,3,2,2,2,1,1][i]; b.box(sx*10-w,sx*10+w,72,74,z,z+L,'ouro' if i%2 else 'detalhe'); b.box(sx*10-w-1,sx*10+w+1,71,75,z,z+3,'metal'); prev=b.name; z+=L
            an+= [dict(b=b.name,a='xRot',s='sway',k=2.6+i*.4,f=.35,d=-i*.75),dict(b=b.name,a='yRot',s='sway',k=1.6*1,f=.22,d=-i*.6+sx),dict(b=b.name,a='xRot',s='gear',k=(-9 if i==0 else 1)),dict(b=b.name,a='yRot',s='yaw',k=5),dict(b=b.name,a='xRot',s='pitch',k=5)]
        b=s.bone('racket_'+n,(sx*10-14,70,z-4),(sx*10+14,76,z+34),prev,(sx*10,73,z),flat=1); X,Y,Z=b.grid((2,1,2)); m=((X-sx*10)/11.)**2+((Z-z-14)/16.)**2<=1; b.g[np.broadcast_to(m&(A(Y-73)<2),b.g.shape)]=ID['faixa']; m2=((X-sx*10)/7.)**2+((Z-z-14)/11.)**2<=1; b.g[np.broadcast_to(m2&(A(Y-73)<2),b.g.shape)]=ID['luz']; b.g[np.broadcast_to((A(X-sx*10)<1)&(A(Y-73)<2)&(Z>z)&(Z<z+28),b.g.shape)]=ID['ouro']
    return s
def spine_garden():
    s=Ship('uirapuru_spine_garden',wear=.3); an=s.meta['anim']=[]
    b=s.bone('base',(-22,96,-12),(22,140,74)); b.box(-18,18,99,104,-6,66,'casco'); b.box(-20,20,101,105,-8,68,'detalhe'); b.box(-16,16,104,106,-4,64,'madeira'); b.box(-14,14,106,107,-2,62,'planta')
    g=np.random.RandomState(4)
    for i in range(26):
        x,z=g.randint(-13,11),g.randint(-1,58); h=g.randint(2,7); b.box(x,x+2,107,107+h,z,z+2,'planta')
        if i%4==0: b.box(x,x+2,107+h,109+h,z,z+2,('faixa','ouro','luz')[i//4%3])
    b.box(-2,2,107,118,28,32,'madeira'); b.box(-9,9,118,124,20,40,'planta'); b.box(-6,6,124,128,23,37,'planta'); b.box(-3,3,115,118,25,35,'planta')
    b.box(-20,20,104,124,-8,68,'vidro') if 0 else None
    v=s.bone('dome',(-22,104,-12),(22,140,72),'base',flat=1)
    for (y0,y1,q) in((105,121,0),(121,127,3),(127,131,7)): v.box(-18+q,18-q,y0,y1,-6+q,66-q,'vidro'); 
    v.cut(-16,16,105,120,-4,64); v.cut(-13,13,120,126,-1,61); v.cut(-10,10,126,129,3,57)
    for z in(-7,28,65): v.mbox(17,19,105,121,z,z+3,'ouro'); v.box(-15,15,126,128,z+(4 if z<0 else -5 if z>60 else 0),z+3+(4 if z<0 else -5 if z>60 else 0),'ouro'); v.mbox(14,17,120,127,z+(3 if z<0 else -4 if z>60 else 0),z+3+(3 if z<0 else -4 if z>60 else 0),'ouro')
    v.box(-2,2,129,132,-2,62,'ouro'); return s
def spine_shield():
    s=Ship('uirapuru_spine_shield',wear=.3); an=s.meta['anim']=[]
    b=s.bone('base',(-18,98,-8),(18,124,68)); b.box(-14,14,99,104,0,60,'casco'); b.box(-15,15,101,103,-2,62,'detalhe'); b.cyl('y',(0,30),14,104,108,'escuro',step=(2,1,2)); b.cyl('y',(0,30),10,108,110,'luz',step=(2,1,2)); 
    for z in(2,52): b.mbox(6,12,104,116,z,z+6,'cobre'); b.mbox(7,11,116,118,z+1,z+5,'luz')
    o=s.bone('orb',(-12,114,18),(12,138,42),'base',(0,126,30)); o.ell((0,126,30),(9,9,9),'luz',step=2); o.where(lambda X,Y,Z:(A(Y-126)<2),'ouro',only=True)
    for i,(r,ax) in enumerate(((16,0),(20,2))):
        q=s.bone('hoop%d'%i,(-23,103,7),(23,149,53),'base',(0,126,30)); X,Y,Z=q.grid((2,2,2)); 
        if ax==0: rr=np.sqrt((Y-126)**2+(Z-30)**2); m=(rr<r+1.5)&(rr>r-1.5)&(A(X)<2)
        else: rr=np.sqrt((Y-126)**2+X**2); m=(rr<r+1.5)&(rr>r-1.5)&(A(Z-30)<2)
        q.g[np.broadcast_to(m,q.g.shape)]=ID['ouro']; an.append(dict(b=q.name,a='yRot' if i else 'zRot',s='time',k=[60,-45][i],t=[6,8][i])); an.append(dict(b=q.name,a='xRot',s='time',k=[45,60][i],t=[8,6][i]))
    an+=[dict(b='orb',a='y',s='sway',k=1.5,f=.4),dict(b='hoop0',a='y',s='sway',k=1.5,f=.4),dict(b='hoop1',a='y',s='sway',k=1.5,f=.4)]; return s
def spine_turret():
    s=Ship('uirapuru_spine_turret',wear=.5); an=s.meta['anim']=[]
    b=s.bone('base',(-16,98,-4),(16,108,64)); b.box(-14,14,99,103,2,58,'casco'); b.cyl('y',(0,30),13,103,106,'escuro',step=(2,1,2))
    t=s.bone('turret',(-20,104,4),(20,128,56),'base',(0,106,30)); t.box(-13,13,106,120,16,46,'casco'); t.box(-10,10,120,123,20,42,'detalhe'); t.box(-13,13,110,114,14,16,'faixa'); t.mbox(13,17,108,118,22,40,'escuro'); t.box(-3,3,123,126,34,40,'escuro'); t.box(-2,2,126,127,35,39,'vermelha'); t.box(-9,9,106,120,46,52,'metal')
    for sx,n in((1,'r'),(-1,'l')):
        g=s.bone('barrel_'+n,(sx*7-4,109,-26),(sx*7+4,117,18),'turret',(sx*7,113,16)); g.cyl('z',(sx*7,113),2.5,-20,16,'escuro'); g.cyl('z',(sx*7,113),3.5,-24,-18,'metal'); g.cyl('z',(sx*7,113),1.2,-26,-22,'brasa'); g.cyl('z',(sx*7,113),3.4,2,8,'ouro'); an.append(dict(b=g.name,a='z',s='fire_'+n,k=7)); an.append(dict(b=g.name,a='xRot',s='aim_pitch',k=1))
    an.append(dict(b='turret',a='yRot',s='aim_yaw',k=1)); return s
def belly_booster():
    s=Ship('uirapuru_belly_booster',wear=.6); s.meta['patterns']=True
    b=s.bone('boost_r',(24,-2,-30),(60,32,136)); c=(40,14); b.cyl('z',c,12,-14,110,'branco',step=(2,2,1)); 
    for i in range(5): b.cyl('z',c,11-i*2,-18-i*3+0,-14-i*3,'faixa',step=(2,2,1))
    for z in(4,60,98): b.cyl('z',c,13,z,z+6,'faixa' if z==60 else 'escuro',step=(2,2,1))
    nozzle(b,c,8,110,6); b.box(38,42,26,30,20,32,'escuro'); b.box(38,42,26,30,76,88,'escuro'); b.copyx('boost_l'); s.meta['boost']=[[40,14,122,8],[-40,14,122,8]]; return s
ALL={k:v for k,v in list(globals().items()) if callable(v) and (k=='body' or k.split('_')[0] in('bow','wings','engines','tail','spine','belly'))}
if __name__=='__main__':
    materials()
    for n in (sys.argv[1:] or ALL): ALL[n]().build(1024 if n=='body' else 512)
