from lib import *
def wallw(w,h48=True):
    """parede de tanque com largura w<=48: metade esquerda + metade direita da folha 3x3"""
    def fn(f,i,j,ni,nj):
        if f in('up','down'): return None
        return S(FT,16 if i==0 else 48 if i==ni-1 else 32,16*(j if j<2 or nj<3 else (2 if j==nj-1 else 1)))
    return fn
def tanksec(m,c,w,y0,y1):
    """trecho de tanque de cobre quadrado: paredes com a moldura inteira. w=32 ou 24."""
    x,z=c;h=w/2
    H=y1-y0; rows=[];y=y1
    # cima, meio(s), baixo
    n=math.ceil(H/16)
    for j in range(n):
        yb=y1-16*j;ya=max(y0,yb-16);v=0 if j==0 else 32+16-(yb-ya) if j==n-1 else 16
        for f,(a,b) in {'north':((x-h,ya,z-h),(x+h,yb,z-h+1)),'south':((x-h,ya,z+h-1),(x+h,yb,z+h)),'west':((x-h,ya,z-h),(x-h+1,yb,z+h)),'east':((x+h-1,ya,z-h),(x+h,yb,z+h))}.items():
            ax=0 if f in('north','south') else 2
            for half in (0,1):
                p=list(a);q=list(b);mid=(x,0,z)[ax]
                if half==0:q[ax]=mid
                else:p[ax]=mid
                left=(half==0) if f in('south','west') else (half==1)
                u=16 if left else 64-h
                m.box(p,q,{f:S(FT,u,v)})
def tower():
    m=Model()
    for x in (0,38):
        for z in (0,38):
            foot(m,x,z); leg(m,x+1,z+1,2,14)
    for a,b in (((9,9,2),(39,13,6)),((9,9,42),(39,13,46))): m.tiled(a,b,lambda f,i,j,ni,nj:S('girder',0,8 if f in('up','down') else 0) if f in('north','south','up','down') else None)
    for a,b in (((2,9,9),(6,13,39)),((42,9,9),(46,13,39))): m.tiled(a,b,lambda f,i,j,ni,nj:S('girder',0,8 if f in('up','down') else 0,90 if f in('up','down') else 0) if f in('east','west','up','down') else None)
    casing(m,(0,14,0),(48,20,48),'copper_casing')
    c=(24,24)
    brassring(m,7,7,41,41,20,2)
    tanksec(m,c,32,22,54); brassring(m,7,7,41,41,54,2)
    tanksec(m,c,32,56,88-4)
    brassring(m,7,7,41,41,84,2)
    # telhado de telhas em degraus
    m.tiled((10,86,10),(38,90,38),lambda f,i,j,ni,nj:S('copper/copper_tiles',0,0))
    tanksec(m,c,20,90,104); m.tiled((13,104,13),(35,106,35),lambda f,i,j,ni,nj:S('brass_block',0,0))
    m.box((17,106,17),(31,109,31),S('copper/copper_tiles',0,0))
    pipe(m,'y',(24,24),109,118); flange(m,'y',(24,24),118)
    # visores, um por andar
    for f,pl in (('north',8),('south',40)): 
        window(m,f,24,30 if f=='south' else 62,pl); 
    window(m,'south',24,62,40); window(m,'west',24,34,8);window(m,'east',24,34,40);window(m,'east',24,62,40)
    # bocas e canos
    flange(m,'z',(24,40),0); pipe(m,'z',(24,40),2,8)                 # petroleo, frente
    flange(m,'x',(56,24),0); pipe(m,'x',(56,24),2,8)                 # querosene, esquerda alto
    flange(m,'z',(24,56),46); pipe(m,'z',(24,56),40,46)              # nafta, atras alto
    for sx,x in ((-1,0),(1,46)):                                      # diesel (esq.) e oleo pesado (dir.), baixo
        flange(m,'x',(24+2,38 if 0 else 24),x)
    pipe(m,'x',(26,24),2,8);pipe(m,'x',(26,24),40,46)
    # cano de refluxo, sobe pelo canto e entra no topo
    pipe(m,'y',(43,43),20,92,6 if 0 else 8); elbow(m,(43,96,43)); pipe(m,'x',(96,43),24,39); elbow(m,(24,96,43),8.4); pipe(m,'z',(24,96),34,39)
    for y in (38,70): flange(m,'y',(43,43),y)
    # escada de latao
    for y in range(20,84,16):
        h=min(16,84-y); m.box((2,y,5.5),(18-0,y+h,5.6),{'north':S('ladder_brass',0,16-h),'south':S('ladder_brass',0,16-h)}) if 0 else m.box((10,y,5.9),(24-2,y+h,6),{'north':S('ladder_brass',2,16-h),'south':S('ladder_brass',2,16-h)}) if 0 else None
    # passarela com guarda-corpo
    m.tiled((1,54,1),(47,55.5,7),lambda f,i,j,ni,nj:S('industrial_iron_block_top',0,0) if f in('up','down') else S('brass_block',0,0))
    def rail(a,b,f):
        m.tiled(a,b,lambda g,i,j,ni,nj:S('bars/brass_bars',0,0),skip=[q for q in F if q not in f])
    rail((1,55.5,1.2),(47,71.5,1.3),('north','south')); rail((1.2,55.5,1),(1.3,71.5,7),('west','east')); rail((46.7,55.5,1),(46.8,71.5,7),('west','east')) 
    # relogio de pressao
    gauge(m,'east',40,74,24) ; gauge(m,'west',8,74,24)
    return m
def gauge(m,f,pl,y,cx):
    """moldura do relogio da caldeira; o ponteiro fica no codigo"""
    if f=='east': a,b=(pl,y-7,cx-7),(pl+3,y+7,cx+7)
    elif f=='west': a,b=(pl-3,y-7,cx-7),(pl,y+7,cx+7)
    elif f=='north': a,b=(cx-7,y-7,pl-3),(cx+7,y+7,pl)
    else: a,b=(cx-7,y-7,pl),(cx+7,y+7,pl+3)
    sd=S('boiler_gauge',21,17); o={g:sd for g in('north','south','east','west') if g!=f and {g,f} not in ({'north','south'},{'east','west'})}
    if f in('east','west'): o['up']=o['down']=S('boiler_gauge',21,17,0)
    else: o['up']=o['down']=S('boiler_gauge',21,17,90); 
    m.box(a,b,o)
    k=2 if f in('north','south') else 0; p=list(a);q=list(b); s=-1 if f in('west','north') else 1
    e=b[k] if s>0 else a[k]; p[k]=q[k]=e-s*.9; m.box(p,q,{f:S('boiler_gauge',1,17)}); p[k]=q[k]=e; m.box(p,q,{f:S('boiler_gauge',1,1)})
def legs4(m,h=14):
    for x in (0,38):
        for z in (0,38): foot(m,x,z); leg(m,x+1,z+1,2,h)
    G=lambda f,i,j,ni,nj:S('girder',0,8 if f in('up','down') else 0)
    for z in (2,42): m.tiled((9,h-5,z),(39,h-1,z+4),G,skip=('east','west'))
    R=lambda f,i,j,ni,nj:S('girder',0,8,90) if f in('up','down') else S('girder',0,0)
    for x in (2,42): m.tiled((x,h-5,9),(x+4,h-1,39),R,skip=('north','south'))
def reactor():
    m=Model();c=(24,24)
    legs4(m); casing(m,(0,14,0),(48,20,48),'andesite_casing')
    octring(m,c,41,20,22,S('brass_block',2,2))
    octcap(m,c,22,41,S('brass_block',2,2))
    v=lambda n,j:S('vault/vault_side_large',32,16*j)
    oct16(m,c,22,50,lambda n,j:S('vault/vault_side_large',32,0 if j==0 else 16+4))
    octring(m,c,41,50,52,S('brass_block',2,2)); octcap(m,c,52,41,S('brass_block',2,2)); octcap(m,c,50,41,S('brass_block',2,2),True)
    octring(m,c,34,52,56,S('vault/vault_side_large',32,1)); octcap(m,c,56,34,S('vault/vault_top_large',34,8))
    # cabecote do misturador
    casing(m,(16,56,16),(32,64,32),'andesite_casing',skip=('down',)); shafthole(m,'up',(24,24),64)
    m.box((14,56,14),(34,58,34),None,**{f:None for f in F}) if 0 else None
    for f,p in (('north',24-19.3),('south',24+19.3)): pass
    # visor grande na frente
    window(m,'north',24,31,24-19.3); 
    for d in (0,1): 
        flange(m,'x',(24,24),46*d); pipe(m,'x',(24,24),2 if d==0 else 42,6 if d==0 else 46)
        flange(m,'z',(24,24),46*d); pipe(m,'z',(24,24),2 if d==0 else 42,6 if d==0 else 46)
    gauge(m,'west',4.7,40,24); gauge(m,'east',43.3,40,24)
    # canos de cobre que sobem dos cantos ate a cabeca
    for x,z in ((41,41),(7,41)):
        pipe(m,'y',(x,z),20,58); flange(m,'y',(x,z),36); elbow(m,(x,61.5,z)); 
        pipe(m,'x',(61.5,z),(28 if x>24 else 11),(37 if x>24 else 20)) if 0 else None
        pipe(m,'z',(x,61.5),24,37); elbow(m,(x,61.5,24)); pipe(m,'x',(61.5,24),*((32,37) if x>24 else (11,16)))
    return m
def cryo():
    m=Model()
    casing(m,(0,0,0),(48,16,48),'brass_casing'); shafthole(m,'south',(24,8),48,'brass_gearbox')
    # caixa fria: torre quadrada de aco azul atras
    for f,(a,b,u) in {'north':((26,16,26),(46,48,27),16),'south':((26,16,45),(46,48,46),16),'west':((26,16,26),(27,48,46),16),'east':((45,16,26),(46,48,46),16)}.items():
        for j,v in ((0,0),(1,32)):
            p=list(a);q=list(b);p[1]=48-16*(j+1);q[1]=48-16*j
            ax=0 if f in('north','south') else 2
            for h in (0,1):
                P=list(p);Q=list(q);mid=a[ax]+10
                if h==0:Q[ax]=mid
                else:P[ax]=mid
                left=(h==0) if f in('south','west') else h==1
                m.box(P,Q,{f:S('vault/vault_front_large',16 if left else 54,v)})
    m.tiled((26,47.9,26),(46,48,46),lambda f,i,j,ni,nj:S('vault/vault_top_large',22,3),skip=[q for q in F if q!='up'],step=20) if 0 else None
    for X,u in ((26,16),(36,54)):
        for Z,v in ((26,0),(36,38)): m.box((X,47,Z),(X+10,48,Z+10),{'up':S('vault/vault_front_large',u,v)})
    # ventilador de entrada, na frente a esquerda de quem olha
    m.tiled((30,16,2),(46,32,18),lambda f,i,j,ni,nj:S('fan_side',0,0) if f in('east','west','up') else S('fan_casing',0,0) if f=='north' else S('gearbox',0,0),skip=('down',))
    # serpentina de cobre
    for i,y in enumerate((20,27,34,41)):
        for a,b in (((4,y,26),(22,y+4,30)),((4,y,42),(22,y+4,46))): m.tiled(a,b,lambda f,i,j,ni,nj:S('pipes',0,2,90) if f in('north','south') else S('pipes',2,0,90),skip=('east','west'))
        for a,b in (((2,y,26),(6,y+4,46)),((20,y,26),(24,y+4,46))): m.tiled(a,b,lambda f,i,j,ni,nj:S('pipes',0,2,90) if f in('east','west') else S('pipes',2,0) if f in('up','down') else S('copper_underside',4,4))
    for x in (4,20): 
        for z in (28,44): m.box((x-1,16,z-1) if x>10 else (x-1,16,z-1),(x+1,46,z+1),None,side=None) if 0 else None
    pipe(m,'y',(13,36),16,46); flange(m,'y',(13,36),46)
    # cano da serpentina para a caixa fria
    # compressor deitado: tambor octogonal de latao e cobre
    x0,x1=4,28;cy,cz=25,12
    for ang in (0,45):
        t=8;w=19.3;r=('x',ang,((x0+x1)/2,cy,cz)) if ang else None
        for a,b in ((x0,16),(16,x1)):
            m.box((a,cy-t/2,cz-w/2),(b,cy+t/2,cz+w/2),{'north':S(FT,34,20,90) ,'south':S(FT,34,20,90)},rot=r)
            m.box((a,cy-w/2,cz-t/2),(b,cy+w/2,cz+t/2),{'up':S(FT,34,20,90),'down':S(FT,34,20,90)},rot=r)
    for x in (x0-1,14.5,x1-2):
        for ang in (0,45):
            t=8.6;w=20.8;r=('x',ang,(x+1.5,cy,cz)) if ang else None; e=.01*(ang>0)
            m.box((x+e,cy-t/2,cz-w/2),(x+3-e,cy+t/2,cz+w/2),{'north':S('brass_block',2,2),'south':S('brass_block',2,2)},rot=r)
            m.box((x+e,cy-w/2,cz-t/2),(x+3-e,cy+w/2,cz+t/2),{'up':S('brass_block',2,2),'down':S('brass_block',2,2)},rot=r)
            for p,q in ((w,t),(t,w)): 
                y=cy;m.box((x+e+(.01 if p>q else 0),cy-p/2,cz-q/2),(x+3-e-(.01 if p>q else 0),cy+p/2,cz+q/2),None,rot=r,east=S('copper/copper_tiles',0,0) if 0 else None) if 0 else None
    for ang in (0,45):
        for n,(p,q) in enumerate(((20.8,8.6),(8.6,20.8))):
            r=('x',ang,(14,cy,cz)) if ang else None
            for i in range(math.ceil(p/16)):
                for k in range(math.ceil(q/16)):
                    a=(x0-1+.02*n+.01*(ang>0),cy-p/2+16*i,cz-q/2+16*k);b=(x1+1-.02*n-.01*(ang>0),min(cy+p/2,a[1]+16),min(cz+q/2,a[2]+16))
                    m.box(a,b,{'west':S('brass_block',2 if b[2]-a[2]<14 else 0,2 if b[1]-a[1]<14 else 0),'east':S('brass_block',2 if b[2]-a[2]<14 else 0,2 if b[1]-a[1]<14 else 0)},rot=r)
    pipe(m,'y',(13,12),35,40); elbow(m,(13,43,12)); pipe(m,'z',(13,43),16,32); 
    # bocas: gas entra pela esquerda (oeste), oxigenio sai pela direita (leste), nitrogenio pela frente
    flange(m,'x',(24,24),0);pipe(m,'x',(24,24),2,6)
    flange(m,'x',(24,24),46);pipe(m,'x',(24,24),24,46)
    flange(m,'z',(24,24),0) if 0 else None
    gauge(m,'north',36,39,26)
    return m
def sphere():
    m=Model();c=(24,24)
    # pernas inclinadas ficam retas, com pes
    for x in (2,38):
        for z in (2,38): foot(m,x-1,z-1); leg(m,x,z,2,30)
    G=lambda f,i,j,ni,nj:S('girder',0,8 if f in('up','down') else 0)
    R=lambda f,i,j,ni,nj:S('girder',0,8,90) if f in('up','down') else S('girder',0,0)
    for z in (4,40): m.tiled((10,14,z),(38,18,z+4),G,skip=('east','west'))
    for x in (4,40): m.tiled((x,14,10),(x+4,18,38),R,skip=('north','south'))
    R_=24;cy=40;h=3;n=16
    for i in range(n):
        y0=16+h*i;ym=y0+h/2-cy;w=max(16,2*math.sqrt(R_**2-ym**2))
        belt=i in (7,8)
        if belt: w=48
        lum=S('vault/vault_top_large' if y0>=cy else 'vault/vault_side_large',32,8+(i%2)*4)
        octring(m,c,w,y0,y0+h,S('brass_block',2,2+3*(i-7)) if belt else lum)
        cp=S('brass_block',2,2) if belt else S('vault/vault_top_large',32,9)
        if y0+h>cy-1: octcap(m,c,y0+h,w,cp)
        if y0<cy+1: octcap(m,c,y0,w,cp,True)
    # rebites na cinta
    for x in (17,29):
        for z,f in ((-.6,0),(47.6,1)): m.box((x,38.5,z),(x+2,41.5,z+1),S('industrial_iron_block',0,0)) if 0 else None
    # escada ate a valvula
    for y in range(18,34,16): m.box((41.9,y,16),(42,y+16,32),{'east':S('ladder_brass',0,0),'west':S('ladder_brass',0,0)}) if 0 else None
    gauge(m,'north',0,40,24)
    # valvula de cima e coletor de baixo
    pipe(m,'y',c,64,70); flange(m,'y',c,64);
    casing(m,(16,0,16),(32,10,32),'copper_casing'); pipe(m,'y',c,10,16)
    for d in (0,1): flange(m,'x',(8,24),14 if d==0 else 32); flange(m,'z',(24,8),14 if d==0 else 32)
    return m
def fuel_tower():
    m=Model()
    casing(m,(0,0,0),(48,16,48),'copper_casing'); shafthole(m,'south',(24,8),48,'gearbox')
    for f,x in (('x',0),('x',46)): flange(m,'x',(8,24),x)
    # reservatorio de mistura, na frente
    # mastro de vigas com travessas
    X=(14,28);Z=(26,40)
    for x in X:
        for z in Z: leg(m,x,z,16,108,6) if 0 else None
    for x in (13,29):
        for z in (25,41):
            for y in range(16,112,16): m.box((x,y,z),(x+6,min(112,y+16),z+6),S('girder_pole_side',5,0),top=S('girder_pole',9,1))
    for y in range(22,112,16):
        G=lambda f,i,j,ni,nj:S('girder',2,9 if f in('up','down') else 1)
        for z in (26,42): m.box((19,y,z),(29,y+4,z+4),S('girder',2,1),top=S('girder',2,9),skip=('east','west'))
        for x in (14,30): m.box((x,y,31),(x+4,y+4,41),{'side':S('girder',2,1),'top':S('girder',2,9,90)},skip=('north','south'))
    for y in range(26,100,16):
        for z in (27.9,44.1): m.box((18,y+5.0,z),(30,y+6.99,z+.01),None,None) if 0 else None
    # tubos de cobre por dentro do mastro
    pipe(m,'y',(24,36),16,100)
    for y in (32,64): flange(m,'y',(24,36),y)
    # topo: casa da roldana
    casing(m,(12,108,24),(36,114,48),'brass_casing') if 0 else m.tiled((12,110,24),(36,114,48),lambda f,i,j,ni,nj:S('brass_casing',4 if 0 else 0,0) if f in('up','down') else S('brass_casing',0,0),step=12)
    m.box((22,114,34),(26,120,38),S('girder_pole_side',4,0)); 
    # tanque de mistura na frente, com visor
    tanksec(m,(24,12),20,16,46); brassring(m,13,1,35,23,46,2); m.box((16,48,4),(32,50,20),S('copper/copper_tiles',0,0)); window(m,'north',24,24,2) ; pipe(m,'z',(24,40),22,32)
    gauge(m,'east',34,34,12);gauge(m,'west',14,34,12)
    # escada
    for y in range(16,112,16): m.box((16,y,47.2),(32,min(110,y+16),47.3),{'south':S('ladder_brass',0,0 if y<96 else 2),'north':S('ladder_brass',0,0 if y<96 else 2)})
    # braco giratorio (parte movel): pivo no eixo do mastro
    a=m.part('arm',(24,92,36))
    a.box((16,86,28),(32,100,44),S('railway_casing',0,0)) 
    for z0 in (-20,-4,12):
        for x in (18,26): a.box((x,92,z0),(x+4,96,z0+16),{'side':S('girder',0,1,0),'top':S('girder',2,8,90) if 0 else S('girder',0,8,90)},skip=() if z0<0 and z0==-20 else ('north',))
        a.box((18,89,z0+6),(30,92,z0+9),S('brass_block',2,2))
        pipe(a,'z',(24,98),z0,z0+16)
    flange(a,'z',(24,98),12) if 0 else None
    a.box((17,88,-24),(31,102,-16),S('copper_casing',1,1),)
    # mangueira com bico
    h=m.part('hose',(24,88,-20)); 
    h.box((20,72,-24),(28,88,-16),{'side':S('hose_pulley_coil',0,0),'top':S('hose_pulley_coil',0,0)},skip=('up',)); h.box((19,66,-25),(29,72,-15),S('pipes',22,22),side=S('spout',1,0)) 
    h.box((21,62,-23),(27,66,-17),S('industrial_iron_block',4,4))
    return m
def engine():
    m=Model()
    # carter
    casing(m,(0,0,0),(48,4,48),'railway_casing')
    casing(m,(6,4,0),(42,16,48),'andesite_casing') if 0 else m.tiled((8,4,2),(40,14,46),lambda f,i,j,ni,nj:S('railway_casing_connected',16*((0,2)[1 if i==ni-1 else 0] if 0 else 1),48),step=16) if 0 else casing(m,(8,4,0),(40,16,48),'industrial_iron') if 0 else None
    m.tiled((8,4,1),(40,16,47),lambda f,i,j,ni,nj:S('industrial_iron_block' if f not in('up',) else 'industrial_iron_block_top',0,0))
    shafthole(m,'south',(24,8),47,'brass_gearbox'); shafthole(m,'north',(24,8),1,'brass_gearbox')
    brassring(m,7,0,41,48,16,1)
    # cilindros em V: 3 de cada lado, inclinados
    for s_ in (-1,1):
        for z in (2,17,32):
            x=24+s_*9;r=('z',-22.5*s_,(x,17,z+7))
            m.box((x-6,16,z),(x+6,30,z+14),S(FT,34,18),rot=r,top=S('copper_underside',2,1))
            for y in (18,22,26): m.box((x-7,y,z-.5),(x+7,y+2,z+14.5),S('industrial_iron_block',0,3),rot=r,top=S('industrial_iron_block',0,0))
            m.box((x-6.5,30,z+.5),(x+6.5,33,z+13.5),S('brass_block',2,2) if 0 else S('brass_block',1,1),rot=r)
            m.box((x-2,33,z+5),(x+2,35,z+9),S('industrial_iron_block',4,4),rot=r)
    # coletor de admissao no vale do V
    pipe(m,'z',(24,28),4,44); 
    for z in (3,23,43): flange(m,'z',(24,28),z)
    # escape: canos laterais subindo para tras
    for s_,x in ((-1,3),(1,45)):
        for z0 in (4,20): m.box((x-3,18 if 0 else 8,z0),(x+3,14,z0+16),{'side':S('girder',0,1),'top':S('girder',0,9,90)}) 
        m.box((x-3,8,36),(x+3,14,42),S('industrial_iron_block',5,5)); 
        for y in (14,30): m.box((x-3,y,36),(x+3,y+16,42),S('chute',5,0) if 0 else S('girder_pole_side',5,0),top=S('girder_pole',9,1))
        m.box((x-4,44,35),(x+4,46,43),S('industrial_iron_block',4,4))
    flange(m,'x',(24,24),0) if 0 else None
    # bocas de combustivel nas laterais, embaixo
    for d in (0,1): flange(m,'x',(8 if 0 else 8,24),0 if d==0 else 46) if 0 else None
    return m
def pumpjack():
    m=Model()
    # base de vigas, 3 x 5 blocos; poco na frente (z=0..16), motor atras
    casing(m,(8,0,18),(40,4,80),'andesite_casing') if 0 else None
    for x in (6,34):
        for z in range(16,80,16): m.box((x,0,z),(x+8,8,z+16),{'side':S('girder',0,0),'top':S('girder',0,8,90) if 0 else S('girder',0,8)},skip=() )
    for z in (16,44,72): 
        for x0 in (14,): m.tiled((14,1,z),(34,7,z+6),lambda f,i,j,ni,nj:S('girder',0,1 if f not in('up','down') else 9),skip=('east','west'))
    # casa do motor, atras
    casing(m,(8,8,56),(40,24,80),'andesite_casing') if 0 else m.tiled((8,8,48),(40,24,80),lambda f,i,j,ni,nj:ct('andesite_casing_connected',i,j,ni,nj))
    casing(m,(0,0,64),(48,8,80),'andesite_casing') if 0 else None
    shafthole(m,'south',(24,16),80,'gearbox')
    # torre em A
    for sx in (-1,1):
        x=24+sx*9
        for sz in (-1,1):
            r=('x',sz*22.5*-1,(x,56,38))
            for y in (8,24,40): m.box((x-3,y-3 if 0 else y,35),(x+3,min(56,y+16),41),S('girder_pole_side',5,0),rot=r,top=S('girder_pole',9,1))
    m.tiled((12,28,36),(36,32,40),lambda f,i,j,ni,nj:S('girder',0,2 if f not in('up','down') else 9),skip=('east','west'))
    m.box((13,53,33),(35,59,43),S('industrial_iron_block',0,3)) if 0 else None
    for x in (13,30): m.box((x,52,33),(x+5,62,43),S('industrial_iron_block',3,3),top=S('industrial_iron_block',3,3))
    # viga que balanca (movel). pivo (24,58,38)
    b=m.part('beam',(24,58,38))
    for z in (6,22,38,54): b.box((20,56,z),(28,64,z+16 if z<54 else 70),{'east':S('railway_casing_connected',48+0,56),'west':S('railway_casing_connected',48,56),'up':S('brass_block',2,2) if 0 else S('industrial_iron_block_top',4,0),'down':S('industrial_iron_block',4,0)},skip=('north','south'))
    for y in (55,63): 
        for z in (6,22,38,54): b.box((19,y,z),(29,y+2,min(70,z+16)),{'side':S('brass_block',0,3),'top':S('brass_block',3,0)},skip=() if z in(6,54) else ('north','south'))
    b.box((14,56,36),(34,60,40),S('axis',6,0,90) if 0 else S('industrial_iron_block',0,4) if 0 else None,side=None) if 0 else b.tiled((12,56,36),(36,60,40),lambda f,i,j,ni,nj:S('axis',6,0,90) if f not in('east','west') else S('axis_top',6,6))
    # cabeca de cavalo: arco em degraus, centro no pivo, raio 38
    for i in range(9):
        y0=46+3*i; d=(y0+1.5-58);zf=38-math.sqrt(max(0,39**2-d*d)); zf=round(zf*2)/2; zb=10 if abs(i-4)<3 else 8
        b.box((19,y0,zf),(29,y0+3,zb),{'side':S('copper_casing_connected',48+3 if 0 else 51,48+0) if 0 else S('copper/copper_tiles',0,(3*i)%12),'top':S('copper/copper_tiles',0,0)})
        b.box((18,y0,zf-1),(30,y0+3,zf+1),S('brass_block',2,2+(i%3)*3))
    # contrapeso e manivela (movel), eixo em (24,16.. ) lateral
    k=m.part('crank',(24,24+4,62)) 
    for x in (3,39):
        k.box((x+(2 if x<24 else 0),24,58),(x+(6 if x<24 else 4),40,66),S('industrial_iron_block',4,0)) 
        k.box((x,6+4,55),(x+6,26,69),S('dark_metal_block',1,0) if 0 else S('dark_metal_block',0,0)); k.box((x-(1 if x<24 else 0),12,57),(x+(6 if x<24 else 7),24,67),S('brass_block',2,2))
    k.tiled((3,26,60),(45,30,64),lambda f,i,j,ni,nj:S('axis',6,0,90) if f not in('east','west') else S('axis_top',6,6))
    for x in (12,31): m.box((x,24,57),(x+5,33,67),S('andesite_casing',1,1),top=S('andesite_casing',2,2))
    # bielas (moveis, da manivela ao fim da viga)
    q=m.part('rod',(24,38,62))
    for x in (1,43): q.box((x+(0),36,60),(x+4,52,64),{'side':S('girder_pole_side',6,0),'top':S('girder_pole',10,2)}); q.box((x,52,60),(x+4,62,64),{'side':S('girder_pole_side',6,0),'top':S('girder_pole',10,2)})
    q.tiled((1,58,60),(47,62,64),lambda f,i,j,ni,nj:S('axis',6,0,90) if f not in('east','west') else S('axis_top',6,6))
    # cabeca do poco
    casing(m,(16,0,0),(32,6,16),'copper_casing'); pipe(m,'y',(24,8),6,22); flange(m,'y',(24,8),6);flange(m,'y',(24,8),14);flange(m,'y',(24,8),22); 
    pipe(m,'x',(12,8) if 0 else (8+2,8),14,20) if 0 else None
    # bocas: petroleo para os dois lados
    for d in (0,1): pipe(m,'x',(11.0,8),28 if d else 14,34 if d else 20) if 0 else None
    # cabo e haste polida
    c=m.part('cable',(24,58,-1))
    for y in (26,42): c.box((22.5,y,6.5),(25.5,min(58,y+16),9.5),S('pulley_rope',0,0))
    c.box((21,22,5),(27,27,11),S('brass_block',2,2))
    return m
if __name__=='__main__':
    import sys
    n=sys.argv[1]; m=globals()[n](); q=allq(m)
    a=[]
    for i,(y,p) in enumerate(((35,20),(215,20))): preview(q,f'/tmp/{n}{i}.png',y,p,size=760); a.append(Image.open(f'/tmp/{n}{i}.png'))
    o=Image.new('RGB',(1520,760)); o.paste(a[0],(0,0));o.paste(a[1],(760,0)); o.save(n+'.png'); print(len(q),'faces')
