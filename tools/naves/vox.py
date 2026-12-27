"""vox.py: escultor de naves em pixels. 1 voxel = 1 pixel = 1/16 de bloco.
Eixos: x direita, y para cima, z para tras (nariz em -z). Origem no chao, no meio da nave.
Cada osso e um volume de materiais. As faces a mostra viram retangulos, cada um com seu pedaco de textura pintado pixel a pixel.
Sai: ships/ID.mesh.json (ossos e retangulos) e ships/ID.png (R = material, G = tom, B = brilho, A)."""
import json, os, math, hashlib, zlib
import numpy as np
from PIL import Image
OUT='/home/user/ship/out/assets/spacecraft/ships/'
def R(s): return [tuple(int(c[i:i+2],16) for i in (0,2,4)) for c in s.split()]
# material: (rampa clara->escura, indice base). Sombras puxam para azul/violeta, luzes para o quente.
MATS=[('vazio',None,0),
 ('casco',R('FFFBF0 F4F1E8 E9E7E0 DCDAD5 CFCEC9 BCBDBF A9ABAE 9295A0 7C8088 626671 50555F 3E424E'),2),     # pintura 1
 ('faixa',R('FFE0A0 FFC066 F8A545 F08A2E DC7526 C76521 B5561C 91431F 6E3324 4F2828'),3),                     # pintura 2
 ('detalhe',R('BFE3EE 8CC4DC 5E9FC6 437FAE 356694 2C527C 254266 1F3552 1A2940 151E30'),3),                   # pintura 3
 ('escuro',R('9AA0AC 7C8088 666B76 565B66 484D59 3D424E 343845 2B2E3A 22242F 1B1C26'),4),
 ('metal',R('E2E3E2 CFCEC9 B9BBBE A0A3A9 8A8E97 747883 5F646F 4B505C 3A3E4A 2B2E3A'),3),
 ('ouro',R('FFEFA8 FFD766 FBBE46 EDA233 D4832B B2652A 8A4928 643428 432629'),3),
 ('banco',R('E0A070 C98052 AE663F 925035 783F30 5F322C 482829 361F25'),3),
 ('dentro',R('9A9FA9 7F848F 696E7A 575C68 484C59 3B3F4C 30333F 262833 1D1F29'),3),
 ('solar',R('A8E4F4 5FA9DC 3F7CC4 2F5DA6 284A8A 233C70 1E2F5A 192546'),4),
 ('ladrilho',R('6E6A78 575462 474552 3B3945 312F3B 282732 201F2A 191822'),3),                                 # escudo termico
 ('cobre',R('F6C29C E39B70 CC7B52 AE6142 8E4C3A 703C35 552F30 3D252B'),3),
 ('luz',R('FFFFFF D8FFFF A6F4FA 6FE3F0 43BFDA 2A8FB0 1F6585'),2),                                            # luz pintavel
 ('brasa',R('FFFBE0 FFE79A FFC24A FF9430 EE6424 B83E20 7E2820'),3),
 ('vermelha',R('FFE3D0 FF9C80 FF5A48 E02F34 A81F30 701A2B'),2),
 ('verde',R('E4FFD0 A8F08A 62D060 35A552 257A4A 1B5540'),2),
 ('planta',R('B8DC78 8FC255 6BA544 4F873C 3C6C38 2D5333 213D2D'),3),
 ('branco',R('FFFFFF F6F3EC E4E2DE C9C9CC A8AAB2 868A96 666A78'),1),
 ('borracha',R('5A5D68 474A55 393B46 2D2F3A 23242E 1A1B24 13131B'),3),
 ('vidro',R('F2FFFF C4F0F4 8AD0DC 5AA6BC 3F7F9A 2F5F7C 24475F'),3),
 ('madeira',R('D9B07A C2955F A97B4B 8F653E 775135 5F3F2D 482F26'),3),
]
ID={m[0]:i for i,m in enumerate(MATS)}
GLOW={ID[n] for n in('luz','brasa','vermelha','verde')}
GLASS=ID['vidro']
SEG={'casco','faixa','detalhe','escuro','metal','ouro','ladrilho','cobre'}   # recebem chapas e riscos
def h01(*k):
    """hash vetorial -> [0,1)"""
    v=np.uint32(2166136261)
    out=np.zeros(np.broadcast(*[np.asarray(a) for a in k]).shape,np.uint32)+v
    for a in k:
        out=(out^(np.asarray(a).astype(np.int64)&0xFFFFFFFF).astype(np.uint32))*np.uint32(16777619); out^=out>>np.uint32(13)
    out*=np.uint32(0x5bd1e995); out^=out>>np.uint32(15)
    return (out&0xFFFFF)/1048576.
def seed(s): return zlib.crc32(s.encode())&0xFFFF
class Bone:
    def __init__(s,ship,name,lo,hi,parent=None,pivot=(0,0,0),rot=(0,0,0),**k):
        s.ship,s.name,s.parent,s.pivot,s.rot=ship,name,parent,tuple(map(float,pivot)),tuple(map(float,rot))
        s.lo=np.array(lo); s.n=np.array(hi)-s.lo; assert (s.n>0).all(),(name,lo,hi)
        s.g=np.zeros(s.n,np.uint8); s.k=k; s.cuts=k.get('cuts',{}); s.stamps=[]; s.plain=np.zeros(s.n,bool) if k.get('flat') is None else np.ones(s.n,bool)
        s.group=k.get('group','corpo'); s.nrm=None; s.soft={}
    def _ax(s):
        return [np.arange(s.n[i])+s.lo[i]+.5 for i in range(3)]
    def grid(s,step=(1,1,1),off=(0,0,0)):
        """centros de celula; step > 1 deixa a forma em degraus"""
        if isinstance(step,int): step=(step,)*3
        a=[np.floor((np.arange(s.n[i])+s.lo[i]-off[i])/step[i])*step[i]+step[i]/2+off[i] for i in range(3)]
        # simetria: degraus espelhados em x
        if step[0]>1: x=np.arange(s.n[0])+s.lo[0]+.5; a[0]=np.sign(x)*(np.floor(np.abs(x)/step[0])*step[0]+step[0]/2)
        return np.meshgrid(*a,indexing='ij',sparse=True)
    def sl(s,x0,x1,y0,y1,z0,z1):
        r=[]
        for (a,b),l,n in zip(((x0,x1),(y0,y1),(z0,z1)),s.lo,s.n):
            assert b>a,(s.name,x0,x1,y0,y1,z0,z1)
            assert a>=l and b<=l+n,(s.name,'fora do volume',x0,x1,y0,y1,z0,z1,'lo',s.lo,'hi',s.lo+s.n)
            r.append(slice(int(a-l),int(b-l)))
        return tuple(r)
    def box(s,x0,x1,y0,y1,z0,z1,mat='casco',flat=False):
        q=s.sl(x0,x1,y0,y1,z0,z1); s.g[q]=ID[mat]; s.plain[q]=flat; return s
    def mbox(s,x0,x1,*a,**k): s.box(x0,x1,*a,**k); s.box(-x1,-x0,*a,**k); return s     # par espelhado
    def cut(s,x0,x1,y0,y1,z0,z1): s.g[s.sl(x0,x1,y0,y1,z0,z1)]=0; return s
    def mcut(s,x0,x1,*a): s.cut(x0,x1,*a); s.cut(-x1,-x0,*a); return s
    def where(s,cond,mat=None,step=1,only=None,flat=None):
        """cond(X,Y,Z)->bool em toda a grade. mat None apaga. only: so troca voxels ja cheios (True) ou deste material"""
        X,Y,Z=s.grid(step); m=np.broadcast_to(cond(X,Y,Z),tuple(s.n))
        if only is True: m=m&(s.g>0)
        elif only: m=m&(s.g==ID[only])
        s.g[m]=0 if mat is None else ID[mat]
        if flat is not None: s.plain[m]=flat
        return s
    def loft(s,secs,mat='casco',step=(2,2,4),shell=None,p=2.6):
        """secs: [(z, meia_largura, y_baixo, y_topo, potencia?)...] interpoladas; secao superelipse. step = degraus."""
        X,Y,Z=s.grid(step); z=Z.ravel(); q=np.array([(a+(p,))[:5] if len(a)<5 else a for a in secs],float)
        def it(c):
            # hermite suave entre secoes (monotono)
            from numpy import interp; return interp(z,q[:,0],q[:,c])
        w,b,t,pp=(it(c)[None,None,:] for c in(1,2,3,4)); cy=(b+t)/2; hh=np.maximum((t-b)/2,1e-3); w=np.maximum(w,1e-3)
        m=(np.abs(X)/w)**pp+(np.abs(Y-cy)/hh)**pp<=1
        m=m&((Z>=q[0,0])&(Z<=q[-1,0]))
        s.g[m]=ID[mat]; return s
    def ell(s,c,r,mat='casco',step=1,p=2):
        X,Y,Z=s.grid(step); m=np.abs((X-c[0])/r[0])**p+np.abs((Y-c[1])/r[1])**p+np.abs((Z-c[2])/r[2])**p<=1
        s.g[m]=0 if mat is None else ID[mat]; return s
    def cyl(s,axis,c,r,a0,a1,mat='metal',step=1,p=2,r2=None):
        """cilindro ao longo do eixo; c = centro nos outros dois eixos (na ordem xyz); r2 = raio no fim"""
        G=s.grid(step); ax='xyz'.index(axis); o=[i for i in range(3) if i!=ax]; A=np.arange(s.n[ax])+s.lo[ax]+.5
        sh=[1,1,1]; sh[ax]=-1; A=A.reshape(sh); rr=r if r2 is None else np.maximum(.01,np.round((r+(r2-r)*(A-a0)/(a1-a0))*2)/2)
        rr=rr if isinstance(rr,(tuple,list)) else (rr,rr)
        m=(np.abs(G[o[0]]-c[0])/rr[0])**p+(np.abs(G[o[1]]-c[1])/rr[1])**p<=1; m=m&(A>=a0)&(A<=a1)
        m=np.broadcast_to(m,tuple(s.n)); s.g[m]=0 if mat is None else ID[mat]; return s
    def greeble(s,side,u0,u1,v0,v1,n,seed=1,mats=('casco','casco','escuro','metal'),big=(14,30),avoid=()):
        """chapas em camadas, grades, tubos e fileiras de janelinhas sobre um casco ja pronto. side 'x' (os dois lados) ou 'y' (topo).
        (u,v) = (z,y) para 'x' e (z,x>0) para 'y'."""
        R=np.random.RandomState(seed); ax=0 if side=='x' else 1; cen=int(-s.lo[0]) if ax==0 else 0; base=s.g.copy()
        half=base[cen:] if ax==0 else base[int(-s.lo[0]):].transpose(1,0,2)   # (altura, v, u)
        lv=s.lo[1] if ax==0 else 0; full=half>0; top=np.where(full.any(0),full.shape[0]-1-full[::-1].argmax(0),-1); used=np.zeros(top.shape,bool)
        def put(h,v,u,m):
            """h alturas absolutas (indices), v e u em indices da grade; escreve nos dois lados"""
            for x in((cen+h,cen-1-h) if ax==0 else (v+int(-s.lo[0]),-v-1+int(-s.lo[0]))):
                if ax==0:
                    if 0<=x<s.n[0]: s.g[x,v,u]=ID[m]
                elif h<s.n[1]: s.g[x,h,u]=ID[m]
        def rect(a,b,c,d,h0,h1,m):
            for h in range(h0,h1):
                for v in range(c,d): put(h,v,slice(a,b),m)
        k=0
        for _ in range(n*12):
            if k>=n: break
            L=int(R.randint(big[0],big[1])//2*2); H=int(R.randint(big[0]//2,max(big[0]//2+1,big[1]*2//3))//2*2); u=int(R.randint(u0,max(u0+1,u1-L))); v=int(R.randint(v0,max(v0+1,v1-H))); a,b,c,d=u-s.lo[2],u+L-s.lo[2],v-lv,v+H-lv
            if any(u<q[1] and u+L>q[0] and v<q[3] and v+H>q[2] for q in avoid): continue
            t=top[c:d,a:b]
            if t.size==0 or used[max(0,c-2):d+2,max(0,a-2):b+2].any() or t.min()<0 or t.max()-t.min()>5: continue
            h=int(t.max())+1; lo=int(t.min())
            if h+4>=(full.shape[0]): continue
            used[c:d,a:b]=True; k+=1; kind=R.randint(0,7); m=mats[R.randint(len(mats))]
            rect(a,b,c,d,lo,h+1,m)
            if kind<=1: rect(a+3,b-3,c+2,d-2,h+1,h+3,mats[R.randint(len(mats))])                 # chapa sobre chapa
            elif kind==2:
                for q in range(a+2,b-3,4): rect(q,q+2,c+2,d-2,h+1,h+2,'escuro')                    # grade
            elif kind==3:
                for q in range(a+2,b-3,5): rect(q,q+2,(c+d)//2,(c+d)//2+2,h,h+1,'luz')             # janelinhas
            elif kind==4:
                for q in range(c+1,d-2,4): rect(a-1,b+1,q,q+2,h+1,h+3,'metal')                      # tubos
                rect(a+3,a+5,c,d,h+1,h+4,'escuro'); rect(b-5,b-3,c,d,h+1,h+4,'escuro')
            elif kind==5:                                                                          # escotilha com faixa de aviso
                for i in range(a,b):
                    for j in range(c,min(c+4,d)): put(h,j,slice(i,i+1),'detalhe' if (i+j)//3%2 else 'escuro')
            else: rect(a+2,a+4,c+2,c+4,h+1,h+2,'luz'); rect(b-8,b-2,c+2,d-2,h+1,h+2,'escuro')
        return s
    def mirror(s):
        """copia o lado +x para -x (volume simetrico)"""
        assert s.lo[0]==-(s.lo[0]+s.n[0]); h=s.n[0]//2; s.g[:h]=s.g[h:][::-1]; s.plain[:h]=s.plain[h:][::-1]; return s
    def stamp(s,d,a,b,txt,pal,depth=None,mirror=False):
        """decalque desenhado: projeta na primeira face vista da direcao d ('+y','-x',...).
        (a,b) = canto de cima a esquerda, em coordenadas do volume: para ±x (z,y), para ±y (x,z), para ±z (x,y).
        txt sempre como se ve de fora. pal: letra -> (material, tom)."""
        rows=txt.strip('\n').split('\n'); s.stamps.append((d,a,b,rows,pal,depth)); return s
    def copyx(s,name,**k):
        """irmao espelhado em x (asa esquerda a partir da direita)"""
        lo=(-(s.lo[0]+s.n[0]),s.lo[1],s.lo[2]); hi=(-s.lo[0],s.lo[1]+s.n[1],s.lo[2]+s.n[2])
        kk=dict(s.k); kk.update(k); par=kk.pop('parent',s.parent)
        b=Bone(s.ship,name,lo,hi,par,(-s.pivot[0],s.pivot[1],s.pivot[2]),(s.rot[0],-s.rot[1],-s.rot[2]),**kk)
        b.g=s.g[::-1].copy(); b.plain=s.plain[::-1].copy(); b.twin=s; s.ship.bones[name]=b
        for d,a,bb,rows,pal,dep in s.stamps:
            w=max(map(len,rows)); 
            if d[1]=='x': b.stamps.append((('-' if d[0]=='+' else '+')+'x',a,bb,rows if not kk.get('fliptext') else [r[::-1] for r in rows],pal,dep))
            else: b.stamps.append((d,-(a+w),bb,[r.ljust(w)[::-1] for r in rows],pal,dep))
        return b
def plate_x(b,z0,z1,y):
    """meia largura do costado (8 px de altura) entre z0 e z1, em px"""
    q=b.g[:,int(y-b.lo[1]):int(y-b.lo[1])+8,int(z0-b.lo[2]):int(z1-b.lo[2])]; i=np.nonzero(q.any((1,2)))[0]; return int(max(i.max()+1+b.lo[0],-(i.min()+b.lo[0])))
PATTERNS=['racing','feathers','jaguar','chevron','dazzle','stars','marajoara','fade']
MAR=[r for r in '''
##########..
#........#..
#.######.#..
#.#....#.#..
#.#.##.#.#..
#.#..#.#.#..
#.####.#.#..
#......#.#..
########.#.#
.........#.#
##########.#
............'''.strip().split('\n')]
MAR=np.array([[c=='#' for c in r] for r in MAR])
JAG=np.array([[c=='#' for c in r] for r in '''
................
...###..........
..#...#.....##..
..#.#.......###.
......#......#..
..##.##.........
...##......###..
.........##...#.
.#.......#..#...
###......#....#.
.##.......##.##.
...........##...
....##..........
...####......#..
...###......###.
.............#..'''.strip().split('\n')])
def patterns(f,x):
    """8 desenhos de pintura ao mesmo tempo, um por bit, a partir da posicao (centro do pixel) na nave"""
    X,Y,Z=x[:,0],x[:,1],x[:,2]; ax=np.abs(X); side=f[1]=='x'; top=f[1]=='y'; u=np.floor(Z).astype(int); v=np.floor(Y if not top else ax).astype(int); o=np.zeros(len(X),np.uint8)
    if f[1]=='z': u=np.floor(ax).astype(int)
    r=((ax>5)&(ax<11))|((ax>13)&(ax<15)) if not side else np.zeros(len(X),bool); o|=np.where(r,1,0).astype(np.uint8)
    # penas: escamas em fileiras de 8, ponta arredondada
    row=np.floor(u/8).astype(int); c=(v+(row%2)*6)%12-5.5; q=(u%8)-np.array([0,0,0,1,2,4,6])[np.minimum(np.abs(c).astype(int),6)]*0; tip=np.array([7,7,6,5,4,2,0])[np.minimum(np.abs(c).astype(int),6)]
    o|=np.where((u%8==tip)|((np.abs(c)<1)&(u%8<4)&(u%8>1)),2,0).astype(np.uint8)
    o|=np.where(JAG[v%16,u%16],4,0).astype(np.uint8)
    d=(u+np.where(top,ax,np.abs(Y-40))).astype(int)%28; o|=np.where((d<7)|((d>9)&(d<12)),8,0).astype(np.uint8)
    cell=np.floor((Z*1.0+ax*.7+Y*.4)/38).astype(int); c2=np.floor((Z*.35-ax-Y*.9)/23).astype(int); o|=np.where((cell+c2)%2==0,16,0).astype(np.uint8)
    g=h01(np.floor(u/7).astype(int),np.floor(v/7).astype(int),5); sx=(h01(np.floor(u/7).astype(int),np.floor(v/7).astype(int),6)*5+1).astype(int); du=np.abs(u%7-sx); dv=np.abs(v%7-3); o|=np.where((g<.42)&(((du==0)&(dv<=(g<.1)))|((dv==0)&(du<=(g<.1)))),32,0).astype(np.uint8)
    o|=np.where(MAR[v%12,u%12],64,0).astype(np.uint8)
    t=np.clip((Z+40)/220,0,1); n=h01(np.floor(u/3).astype(int),np.floor(v/2).astype(int),9); o|=np.where(n<t,128,0).astype(np.uint8)
    return o
# faces: normal, tangente i (para a direita visto de fora), tangente j (para baixo)
FACES={'+y':((0,1,0),(1,0,0),(0,0,1)),'-y':((0,-1,0),(1,0,0),(0,0,-1)),'+x':((1,0,0),(0,0,-1),(0,-1,0)),'-x':((-1,0,0),(0,0,1),(0,-1,0)),
       '-z':((0,0,-1),(-1,0,0),(0,-1,0)),'+z':((0,0,1),(1,0,0),(0,-1,0))}
ORI={'+y':-1,'-y':3,'+x':0,'-x':0,'-z':0,'+z':1}
def cuts(n,lo,a,b,sd):
    """cortes irregulares: chapas de a..b pixels, como quem mede na mao"""
    r=[];p=-7
    i=0
    while p<n+b:
        r.append(p); i+=1; p+=a+int(h01(np.array([sd]),np.array([i]))[0]*(b-a+1))
    e=np.zeros(n,int); 
    for k,c in enumerate(r): e[max(0,c):]=k
    st=np.array(r); return e, np.arange(n)-st[e]
class Ship:
    def __init__(s,id,plates=((18,34),(10,18)),wear=1.): s.id=id; s.bones={}; s.plates=plates; s.wear=wear; s.meta={}
    def bone(s,name,lo,hi,parent=None,pivot=(0,0,0),rot=(0,0,0),**k): b=Bone(s,name,lo,hi,parent,pivot,rot,**k); s.bones[name]=b; return b
    # ---------------------------------------------------- pintura de um osso
    def shade(s,b):
        """para cada direcao: lista de voxels a mostra e o (material, tom) de cada pixel"""
        P=3; g=np.pad(b.g,P); pl=np.pad(b.plain,P); op=(g>0)&(g!=GLASS); sd=seed(s.id+(b.twin.name if hasattr(b,'twin') else b.name)); out={}
        base=np.array([m[2] for m in MATS]); ln=np.array([0 if m[1] is None else len(m[1]) for m in MATS])
        seg=np.array([m[0] in SEG for m in MATS]); paint=np.array([m[0] in('casco','faixa','detalhe') for m in MATS]); dark=np.array([m[0] in('escuro','ladrilho','borracha') for m in MATS]); glow=np.array([i in GLOW for i in range(len(MATS))])
        cs={}
        flip=hasattr(b,'twin'); soft=getattr(s,'soft',False)
        for a in range(3):
            z=b.k.get('plates',s.plates); lo=int(b.lo[a]); n=int(b.n[a]); cs[a]=(z[0] if a==2 else z[1])
        for f,(n,ti,tj) in FACES.items():
            n,ti,tj=(np.array(v) for v in(n,ti,tj)); sh=tuple(-n)
            nb=np.roll(g,sh,(0,1,2)); full=g>0
            exp=full&np.where(g==GLASS,nb==0,(nb==0)|(nb==GLASS))
            I=np.argwhere(exp)
            if not len(I): continue
            m=g[tuple(I.T)].astype(int); at=lambda d,G=g: G[tuple((I+d).T)]
            k=base[m]+ORI[f]*np.where(m==GLASS,0,1)
            if soft:
                # normal da curva: gradiente do volume borrado; o tom segue a curva e nao o degrau
                if b.nrm is None:
                    v=op.astype(np.float32)
                    for ax in range(3):
                        c=np.cumsum(np.pad(v,[(4,3) if q==ax else (0,0) for q in range(3)]),ax,dtype=np.float32); z=op.shape[ax]; v=(np.take(c,range(7,7+z),ax)-np.take(c,range(z),ax))/7
                    b.nrm=-np.stack(np.gradient(v),-1)
                N=b.nrm[tuple(I.T)]+b.nrm[tuple((I+n).T)]; N=N/np.maximum(np.linalg.norm(N,axis=1),1e-6)[:,None]; bad=(N@n)<-.1; N[bad]=n; b.soft[f]=(I-P,N)
                ny=N[:,1]; k=base[m]+np.where(m==GLASS,0,np.round(np.where(ny>0,-ny*1.4,-ny*3)).astype(int))
            C=I-P; cx=C+b.lo
            if flip: C=C.copy(); C[:,0]=b.n[0]-1-C[:,0]; cx=cx.copy(); cx[:,0]=-1-cx[:,0]
            flat=at(0*n,pl)|~seg[m]
            # ---- chapas irregulares e desencontradas
            aL=int(np.nonzero(tj if abs(ti[2])==0 and abs(tj[2]) else ti)[0][0]) if n[2]==0 else 0   # eixo comprido
            aS=[q for q in range(3) if q!=aL and n[q]==0][0]
            e,du=cuts(int(b.n[aS]),0,*cs[aS] if n[2]==0 else cs[1],sd+aS*7+3); row=e[C[:,aS]]; dS=du[C[:,aS]]
            nr=e.max()+1; T=[cuts(int(b.n[aL]),0,*cs[aL],sd+aL*11+31*r) for r in range(nr)]
            col=np.zeros(len(I),int); dL=np.zeros(len(I),int)
            for r in range(nr):
                q=row==r
                if q.any(): col[q]=T[r][0][C[q,aL]]; dL[q]=T[r][1][C[q,aL]]
            line=((dS==0)|(dL==0))&~flat; hi=((dS==1)|(dL==1))&~flat&~line
            pr=h01(row,col,sd+ord(f[1])); var=np.where(pr<.2,1,np.where(pr>.9,-1,0)); k=k+np.where(flat,0,np.where(dark[m],np.minimum(var,0)*-1,var))
            # rebites nos cantos da chapa
            nxt=lambda d,ax: 0
            riv=(dS==3)&(dL%6==3)&~flat&paint[m]&(pr<.55); k=k+riv*2; riv2=(dS==2)&(dL%6==3)&~flat&paint[m]&(pr<.55); k=k-riv2*1
            # riscos escovados de 3 a 7 px
            o=cx[:,aS]; L=3+(h01(o,sd+5)*5).astype(int); r=h01(o,sd+9,np.floor((cx[:,aL]+h01(o,sd+6)*9)/L).astype(int)); k=k+np.where(~flat&~riv&~riv2,np.where(r<.07*s.wear,1,np.where(r>.95,-1,0)),0)
            # ---- quinas e sombra de contato
            ao=np.zeros(len(I),int); up=np.zeros(len(I),bool); dn=up.copy(); fr=up.copy(); bk=up.copy(); sidee=up.copy()
            for t in(ti,-ti,tj,-tj):
                a1=op[tuple((I+n+t).T)]; a2=op[tuple((I+n+2*t).T)]; yy=t[1]>0
                # casco liso: degrau de 1 px faz parte da curva, so parede alta faz sombra
                if soft: a1=a1&op[tuple((I+2*n+t).T)]; a2=a2&op[tuple((I+2*n+2*t).T)]
                ao=np.maximum(ao,np.where(a1,2 if yy else 1,0)); ao=np.maximum(ao,np.where(a2&yy,1,0))
                cv=~full[tuple((I+t).T)]
                if soft: cv=cv&~full[tuple((I+t-n).T)]&~full[tuple((I+2*t-n).T)]
                if t[1]>0: up|=cv
                elif t[1]<0: dn|=cv
                elif t[2]<0: fr|=cv
                elif t[2]>0: bk|=cv
                else: sidee|=cv
            conv=up|dn|fr|bk|sidee; line&=~conv; hi&=~conv
            k=k+np.where(line,np.where(dark[m],2,3),0)-np.where(hi,1,0)
            ed=np.where(up|(sidee&(f=='+y')),-1,np.where(dn,1,np.where(fr&~bk,-1,np.where(bk&~fr,1,0))))
            k=k+np.where(m==GLASS,0,ed)
            # quina gasta: a tinta sai e mostra metal claro, em pedacos de 2 a 5 px
            along=cx[:,aL]; w=h01(along//4,o//3,sd+77); worn=conv&paint[m]&(w<.10*s.wear)&~at(0*n,pl)
            k=np.where(m==GLASS,k,k+ao)
            # vidro: reflexo em diagonal
            if (m==GLASS).any():
                q=(cx[:,aL]+cx[:,aS])%22; q2=np.where((q<3)|((q>5)&(q<7)),-2,0); k=k+np.where(m==GLASS,q2,0)
            k=np.where(glow[m],np.clip(base[m]+np.where(conv,1,0),0,None),k)
            if s.meta.get('fade'): k=s.meta['fade'](b,f,cx,m,k)
            m=np.where(worn,ID['metal'],m); k=np.where(worn,2+ao,k)
            k=np.clip(k,0,ln[m]-1)
            w3=(cx+.5 if f[1]!='q' else cx)-0; pb=np.where((m==ID['casco'])&~at(0*n,pl),patterns(f,w3),0) if s.meta.get('patterns') else np.zeros(len(I),np.uint8)
            out[f]=[I-P,m,k,pb]
        # ---- decalques
        for d,a,bb,rows,pal,dep in b.stamps:
            if d not in out: continue
            I,m,k,pb=out[d]; ax='xyz'.index(d[1]); W=I+b.lo; w=max(map(len,rows)); hgt=len(rows)
            # primeira face vista de fora em cada coluna
            if ax==0: i=(W[:,2]-a) if d=='-x' else (a+w-1-W[:,2]); j=bb-1-W[:,1]
            elif ax==1: i=W[:,0]-a if d=='+y' else W[:,0]-a; j=W[:,2]-bb if d=='+y' else bb+hgt-1-W[:,2]
            else: i=(W[:,0]-a) if d=='+z' else (a+w-1-W[:,0]); j=bb-1-W[:,1]
            q=np.nonzero((i>=0)&(i<w)&(j>=0)&(j<hgt))[0]
            if not len(q): continue
            dsg=I[q,ax]*(1 if d[0]=='+' else -1); best={}
            for t,qq in enumerate(q):
                key=(i[qq],j[qq])
                if key not in best or dsg[t]>best[key][0]: best[key]=(dsg[t],qq)
            top=max(v[0] for v in best.values())
            for (x,y),(dd,qq) in best.items():
                if dep is not None and top-dd>dep: continue
                r=rows[y]; ch=r[x] if x<len(r) else ' '
                if ch in pal:
                    v=pal[ch]
                    if v[0] is None: k[qq]=np.clip(k[qq]+v[1],0,ln[m[qq]]-1)      # so escurece/clareia
                    else: m[qq]=ID[v[0]]; k[qq]=v[1]
        return out
    # ---------------------------------------------------- retangulos e atlas
    def build(s,width=1024,quiet=False):
        rects=[]; bones=[]
        for b in s.bones.values():
            sh=s.shade(b); par=s.bones[b.parent] if b.parent else None; q=[]
            for f,(I,m,k,pb) in sh.items():
                n,ti,tj=(np.array(v) for v in FACES[f]); ax=int(np.nonzero(n)[0][0]); ai=int(np.nonzero(ti)[0][0]); aj=int(np.nonzero(tj)[0][0]); si,sj=ti[ai],tj[aj]
                order=np.argsort(I[:,ax],kind='stable'); I,m,k=I[order],m[order]+pb[order].astype(int)*256,k[order]; lay,st=np.unique(I[:,ax],return_index=True); st=list(st)+[len(I)]
                for li,L in enumerate(lay):
                    J=I[st[li]:st[li+1]]; mm=m[st[li]:st[li+1]]; kk=k[st[li]:st[li+1]]; Wd,Ht=int(b.n[ai]),int(b.n[aj])
                    u=J[:,ai] if si>0 else Wd-1-J[:,ai]; v=J[:,aj] if sj>0 else Ht-1-J[:,aj]
                    M=np.zeros((Ht,Wd),np.uint16); K=np.zeros((Ht,Wd),np.uint8); M[v,u]=mm; K[v,u]=kk
                    # vidro e opaco em retangulos separados
                    for gl in(False,True):
                        A=((M>0)&(((M&255)==GLASS)==gl))
                        if not A.any(): continue
                        for (x,y,w,h) in greedy(A):
                            d=0
                            if f in b.soft:
                                NM=nmap(b,f,ai,aj,si,sj,Wd,Ht,ax,int(L)); c=NM[y:y+h,x:x+w].reshape(-1,3).mean(0); c=np.round(c/max(1e-6,np.abs(c).max())*2).astype(int)
                                if np.abs(c)@(1-np.abs(n))>0: d=1+(c[0]+2)*25+(c[1]+2)*5+c[2]+2
                            q.append((f,int(L),x,y,w,h,gl,d)); rects.append((len(bones),len(q)-1,M[y:y+h,x:x+w],K[y:y+h,x:x+w]))
            bones.append((b,q))
        # atlas: iguais compartilham; espelhado nao, para a luz ficar certa
        uniq={}; slot=[]
        for bi,qi,M,K in rects:
            key=(M.shape,M.tobytes(),K.tobytes()); slot.append(key); uniq.setdefault(key,(M,K))
        items=sorted(uniq.items(),key=lambda t:(-t[1][0].shape[0],-t[1][0].shape[1])); pos,H=pack([(k,v[0].shape[1],v[0].shape[0]) for k,v in items],width)
        H=int(math.ceil(H/64)*64); tex=np.zeros((H,width,4),np.uint8); pat=np.zeros((H,width),np.uint8)
        for key,(M,K) in uniq.items():
            x,y=pos[key]; h,w=M.shape; pat[y:y+h,x:x+w]=M>>8; M=M&255; tex[y:y+h,x:x+w,0]=M; tex[y:y+h,x:x+w,1]=K; tex[y:y+h,x:x+w,2]=np.isin(M,list(GLOW))*255; tex[y:y+h,x:x+w,3]=np.where(M>0,255,0)
        js=dict(texture=[width,H],meta={k:v for k,v in s.meta.items() if k!='fade'},bones=[]); r=0; nq=0
        for b,q in bones:
            Q=[]
            for (f,L,x,y,w,h,gl,d) in q:
                n,ti,tj=(np.array(v) for v in FACES[f]); ax=int(np.nonzero(n)[0][0]); ai=int(np.nonzero(ti)[0][0]); aj=int(np.nonzero(tj)[0][0])
                p=np.zeros(3); p[ax]=b.lo[ax]+L+(1 if n[ax]>0 else 0); p[ai]=b.lo[ai]+(x if ti[ai]>0 else b.n[ai]-x); p[aj]=b.lo[aj]+(y if tj[aj]>0 else b.n[aj]-y)
                p=p-np.array(b.pivot); u,v=pos[slot[r]]; r+=1
                Q+= [list(FACES).index(f)+(8 if gl else 0)+16*int(d)]+[round(float(c)*4) for c in p]+[w,h,u,v]; nq+=1
            pv=np.array(b.pivot)-(np.array(s.bones[b.parent].pivot) if b.parent else 0)
            js['bones'].append(dict(name=b.name,parent=b.parent,group=b.group,pivot=[round(float(c),3) for c in pv],rot=list(b.rot),q=Q))
        os.makedirs(OUT,exist_ok=True); json.dump(js,open(OUT+s.id+'.mesh.json','w'),separators=(',',':')); Image.fromarray(tex).save(OUT+s.id+'.png')
        if pat.any(): Image.fromarray(np.dstack([pat,pat*0,pat*0,pat*0+255])).save(OUT+s.id+'.pattern.png')
        if not quiet: print(s.id,'ossos',len(bones),'faces',nq,'atlas',width,'x',H)
        return tex
_NM=[None,None]
def nmap(b,f,ai,aj,si,sj,Wd,Ht,ax,L):
    if _NM[0]!=(id(b),f,L):
        I,N=b.soft[f]; q=I[:,ax]==L; J=I[q]; M=np.zeros((Ht,Wd,3)); M[J[:,aj] if sj>0 else Ht-1-J[:,aj],J[:,ai] if si>0 else Wd-1-J[:,ai]]=N[q]; _NM[:]=[(id(b),f,L),M]
    return _NM[1]
def greedy(A):
    A=A.copy(); H,W=A.shape; out=[]
    for y in range(H):
        row=A[y]
        if not row.any(): continue
        d=np.diff(np.concatenate(([0],row.view(np.uint8) if row.dtype==bool else row,[0])).astype(np.int8)); st=np.nonzero(d==1)[0]; en=np.nonzero(d==-1)[0]
        for a,e in zip(st,en):
            h=1
            while y+h<H and A[y+h,a:e].all() and not ((a>0 and A[y+h,a-1] and False)): h+=1
            A[y:y+h,a:e]=False; out.append((int(a),y,int(e-a),h))
    return out
def pack(items,W):
    """prateleiras com sobras: simples e bom o bastante"""
    pos={}; y=0; free=[]
    for k,w,h in items:
        assert w<=W,('face larga demais',w)
        bi=None
        for i,(fx,fy,fw,fh) in enumerate(free):
            if w<=fw and h<=fh and (bi is None or fh*fw<free[bi][2]*free[bi][3]): bi=i
        if bi is None: free.append((0,y,W,h)); y+=h; bi=len(free)-1
        fx,fy,fw,fh=free.pop(bi); pos[k]=(fx,fy)
        if fw-w>0: free.append((fx+w,fy,fw-w,fh if fw-w>=fh-h else h)) 
        if fh-h>0: free.append((fx,fy+h,w if fw-w>=fh-h else fw,fh-h))
    return pos,y
def materials():
    json.dump([dict(name=m[0],ramp=['%02X%02X%02X'%c for c in (m[1] or [])],base=m[2],glow=i in GLOW) for i,m in enumerate(MATS)],open(OUT+'materials.json','w'))
def flat_preview(tex,path):
    lut=np.zeros((32,16,3),np.uint8)
    for i,m in enumerate(MATS):
        for t,c in enumerate(m[1] or []): lut[i,t]=c
    Image.fromarray(lut[tex[...,0],tex[...,1]]).save(path)
