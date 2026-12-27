"""Kit de modelos: caixas em pixels (16 = 1 bloco) vestidas com texturas do Create, sempre 1:1. Gera JSON por celula e previa."""
import json, math, os
import numpy as np
from PIL import Image
CR='/root/cr/assets/create/textures/'; MY='/root/fk/res/assets/spacecraft/textures/'
MC='/root/fk/mc/assets/minecraft/textures/'
_c={}
def tex(n):
    if n not in _c:
        ns,p=n.split(':'); f={'create':CR,'spacecraft':MY,'minecraft':MC}[ns]+p+'.png'
        im=Image.open(f).convert('RGBA'); 
        if os.path.exists(f+'.mcmeta'): im=im.crop((0,0,im.width,im.width))
        _c[n]=np.asarray(im)
    return _c[n]
def T(n): return n if ':' in n else 'create:block/'+n
F=('north','south','east','west','up','down')
def dims(f,a,b):
    dx,dy,dz=(b[i]-a[i] for i in range(3))
    return {'north':(dx,dy),'south':(dx,dy),'east':(dz,dy),'west':(dz,dy),'up':(dx,dz),'down':(dx,dz)}[f]
class Skin:
    """regiao de textura por face. at=(x,y) canto; a face usa os seus w x h pixels a partir dali. rot em graus."""
    def __init__(s,t,x=0,y=0,rot=0,anchor=None,flip=False): s.t=T(t);s.x=x;s.y=y;s.rot=rot;s.a=anchor;s.flip=flip
class Model:
    def __init__(s): s.e=[]; s.parts={}
    def part(s,name,pivot): p=s.parts.setdefault(name,Model()); p.pivot=pivot; return p
    def box(s,a,b,skin,rot=None,skip=(),grow=0,**over):
        """skin: Skin ou dict face->Skin ('side','top' valem). rot=(eixo,angulo,origem)."""
        a=list(a);b=list(b); fc={}
        for f in F:
            if f in skip: continue
            k=over.get(f) or (over.get('side') if f not in('up','down') else over.get('top')) or skin
            if k is None: continue
            if isinstance(k,dict): k=k.get(f) or k.get('side' if f not in('up','down') else 'top')
            if k is None: continue
            w,h=dims(f,a,b); im=tex(k.t); H,W=im.shape[:2]
            if k.rot%180: tw,th=h,w
            else: tw,th=w,h
            assert k.x+tw<=W+1e-6 and k.y+th<=H+1e-6,(k.t,f,'pede',k.x,k.y,tw,th,'tem',W,H)
            u0,v0,u1,v1=k.x,k.y,k.x+tw,k.y+th
            if k.flip: u0,u1=u1,u0
            fc[f]=dict(t=k.t,uv=(u0,v0,u1,v1),rot=k.rot,W=W,H=H)
        s.e.append(dict(a=[v-grow for v in a],b=[v+grow for v in b],f=fc,rot=rot)); return s
    def tiled(s,a,b,fn,skip=(),rot=None,step=16):
        """corta a caixa em pedacos de `step`; fn(face,i,j,ni,nj)->Skin do pedaco (i horizontal visto de fora, j de cima p/ baixo)."""
        n=[max(1,math.ceil((b[k]-a[k])/step)) for k in range(3)]
        for ix in range(n[0]):
            for iy in range(n[1]):
                for iz in range(n[2]):
                    i=(ix,iy,iz); aa=[a[k]+i[k]*step for k in range(3)]; bb=[min(b[k],aa[k]+step) for k in range(3)]
                    o={}; jy=n[1]-1-iy
                    if iz==0: o['north']=fn('north',n[0]-1-ix,jy,n[0],n[1])
                    if iz==n[2]-1: o['south']=fn('south',ix,jy,n[0],n[1])
                    if ix==n[0]-1: o['east']=fn('east',n[2]-1-iz,jy,n[2],n[1])
                    if ix==0: o['west']=fn('west',iz,jy,n[2],n[1])
                    if iy==n[1]-1: o['up']=fn('up',ix,iz,n[0],n[2])
                    if iy==0: o['down']=fn('down',ix,n[2]-1-iz,n[0],n[2])
                    o={k:v for k,v in o.items() if k not in skip and v}
                    if o: s.box(aa,bb,None,rot=rot,**o)
        return s
    def tube(s,axis,c,w,lo,hi,skin,cap=None,side=None):
        """octogono de largura w ao longo de axis; c = centro nos outros dois eixos (ordem xyz sem o eixo)."""
        t=2*round(w*0.4142/2) or 2
        k='xyz'.index(axis); o=[q for q in range(3) if q!=k]
        for n,(p,q) in enumerate(((w,t),(t,w))):
            for ang in (0,45):
                a=[0]*3;b=[0]*3; e=0.01*(ang>0)+0.005*n
                a[k]=lo+e;b[k]=hi-e
                a[o[0]]=c[0]-p/2;b[o[0]]=c[0]+p/2;a[o[1]]=c[1]-q/2;b[o[1]]=c[1]+q/2
                org=[0]*3;org[k]=(lo+hi)/2;org[o[0]]=c[0];org[o[1]]=c[1]
                wide=o[0] if n==0 else o[1]
                ends={0:('west','east'),1:('down','up'),2:('north','south')}
                fs=list(ends[wide]); caps=list(ends[k]) if cap else []
                sk={f:skin for f in fs}; sk.update({f:cap for f in caps})
                s.box([round(v,3) for v in a],[round(v,3) for v in b],{'side':None,'top':None,**sk},rot=(axis,ang,org) if ang else None)
        return s
# ---------------------------------------------------------------- saida
def quads(m,xf=None):
    out=[]
    for e in m.e:
        a,b=e['a'],e['b']
        for f,d in e['f'].items():
            x0,y0,z0=a;x1,y1,z1=b
            P={'north':[(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)],'south':[(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)],
               'east':[(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)],'west':[(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)],
               'up':[(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)],'down':[(x0,y0,z1),(x1,y0,z1),(x1,y0,z0),(x0,y0,z0)]}[f]
            P=np.array(P,float)
            if e['rot']:
                ax,an,o=e['rot'];an=math.radians(an);c,s_=math.cos(an),math.sin(an);o=np.array(o,float);Q=P-o
                R={'x':[[1,0,0],[0,c,-s_],[0,s_,c]],'y':[[c,0,s_],[0,1,0],[-s_,0,c]],'z':[[c,-s_,0],[s_,c,0],[0,0,1]]}[ax]
                P=Q@np.array(R).T+o
            u0,v0,u1,v1=d['uv']; uv=[(u0,v0),(u1,v0),(u1,v1),(u0,v1)]
            r=(d['rot']//90)%4; uv=[uv[(i-r)%4] for i in range(4)]
            if xf is not None: P=xf(P)
            out.append((P,uv,d['t']))
    return out
def preview(qs,path,yaw=35,pitch=22,size=900,scale=None,bg=(150,190,235),center=None,ground=True):
    y,p=math.radians(yaw),math.radians(pitch)
    pts=np.concatenate([q[0] for q in qs]); c=center if center is not None else (pts.min(0)+pts.max(0))/2
    # camera olha para +z girada: vista da frente (norte)
    r=np.array([-math.cos(y),0,-math.sin(y)]); fwd=np.array([-math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p)]); up=np.cross(fwd,r)*1.0
    if up[1]<0: up=-up
    D=max(np.ptp(pts,axis=0))*3.2; ext=np.abs((pts-c)@np.array([r,up]).T).max()
    sc=scale or size*0.46/ext
    img=np.zeros((size,size,3),np.float32)+np.array(bg); zb=np.full((size,size),1e9,np.float32)
    if ground:
        g=pts[:,1].min(); 
        G=np.array([(c[0]-60,g,c[2]-60),(c[0]+60,g,c[2]-60),(c[0]+60,g,c[2]+60),(c[0]-60,g,c[2]+60)],float); qs=[(G,None,None)]+qs
    for P,uv,t in qs:
        Q=P-c; z=Q@fwd+D; k=D/z; sx=size/2+(Q@r)*k*sc; sy=size/2-(Q@up)*k*sc
        n=np.cross(P[1]-P[0],P[3]-P[0]); n=n/(np.linalg.norm(n)+1e-9); 
        if t and n@(P.mean(0)-(c-fwd*D))>0 : n=-n; 
        x0,x1=int(max(0,sx.min())),int(min(size-1,sx.max())+1);y0,y1=int(max(0,sy.min())),int(min(size-1,sy.max())+1)
        if x1<=x0 or y1<=y0: continue
        A=np.array([[a_ for a_ in row] for row in [[0,0,1],[1,0,1],[1,1,1],[0,1,1]]],float)
        M=[];B=[]
        for (s_,t_,_),X,Y in zip(A,sx,sy): M+= [[X,Y,1,0,0,0,-s_*X,-s_*Y],[0,0,0,X,Y,1,-t_*X,-t_*Y]];B+=[s_,t_]
        try: h=np.linalg.solve(np.array(M),np.array(B))
        except np.linalg.LinAlgError: continue
        xs,ys=np.meshgrid(np.arange(x0,x1)+.5,np.arange(y0,y1)+.5); w=h[6]*xs+h[7]*ys+1
        a_=(h[0]*xs+h[1]*ys+h[2])/w;b_=(h[3]*xs+h[4]*ys+h[5])/w
        ok=(a_>=0)&(a_<=1)&(b_>=0)&(b_<=1)
        if not ok.any(): continue
        iz=1/((1/z[0])*(1-a_)*(1-b_)+(1/z[1])*a_*(1-b_)+(1/z[2])*a_*b_+(1/z[3])*(1-a_)*b_)
        # profundidade exata pelo plano
        nn=np.cross(P[1]-P[0],P[3]-P[0]); ray=fwd*D+0; dx=(xs-size/2)/sc/D;dy=-(ys-size/2)/sc/D
        den=nn@fwd+dx*(nn@r)+dy*(nn@up); num=nn@(P[0]-(c-fwd*D)); iz=num/np.where(abs(den)<1e-9,1e-9,den)
        an=np.abs(n); sh=1.0 if an[1]>.9 and n[1]>0 else .5 if an[1]>.9 else (.8*an[2]**2+.6*an[0]**2+1*an[1]**2)
        if t is None: col=np.zeros(ok.shape+(3,))+np.array([112,150,78]); al=np.ones(ok.shape)
        else:
            U=np.array(uv,float);u=U[0,0]+(U[1,0]-U[0,0])*a_+(U[3,0]-U[0,0])*b_;v=U[0,1]+(U[1,1]-U[0,1])*a_+(U[3,1]-U[0,1])*b_
            im=tex(t); ui=np.clip(np.floor(u),0,im.shape[1]-1).astype(int);vi=np.clip(np.floor(v),0,im.shape[0]-1).astype(int); px=im[vi,ui]; col=px[...,:3]*sh; al=px[...,3]/255
        ok&=(iz<zb[y0:y1,x0:x1]-1e-3)&(al>.1)
        img[y0:y1,x0:x1][ok]=(col*al[...,None]+img[y0:y1,x0:x1]*(1-al[...,None]))[ok]; zb[y0:y1,x0:x1][ok]=iz[ok]
    Image.fromarray(img.clip(0,255).astype(np.uint8)).save(path)
def allq(m,moves={}):
    q=quads(m)
    for n,p in m.parts.items(): q+=quads(p,moves.get(n))
    return q
def split(m,origin,cells):
    """distribui os elementos: cada celula (x,y,z em blocos) cobre de -16 a 32 px. Corta caixas retas longas em y."""
    out={}
    for e in m.e:
        best=None
        for c in cells:
            lo=[c[k]*16-16 for k in range(3)];hi=[c[k]*16+32 for k in range(3)]
            if all(e['a'][k]>=lo[k]-1e-6 and e['b'][k]<=hi[k]+1e-6 for k in range(3)):
                d=sum(abs((e['a'][k]+e['b'][k])/2-c[k]*16-8) for k in range(3))
                if best is None or d<best[0]: best=(d,c)
        assert best,('elemento sem celula',e['a'],e['b'])
        out.setdefault(best[1],[]).append(e)
    return out
def js(els,off,extra=None):
    tx={};E=[]
    for e in els:
        d={'from':[round(e['a'][k]-off[k],3) for k in range(3)],'to':[round(e['b'][k]-off[k],3) for k in range(3)],'faces':{}}
        if e['rot']: d['rotation']={'axis':e['rot'][0],'angle':e['rot'][1],'origin':[round(e['rot'][2][k]-off[k],3) for k in range(3)]}
        for f,q in e['f'].items():
            k=tx.setdefault(q['t'],str(len(tx))); u=q['uv']
            g={'uv':[round(u[0]*16/q['W'],4),round(u[1]*16/q['H'],4),round(u[2]*16/q['W'],4),round(u[3]*16/q['H'],4)],'texture':'#'+k}
            if q['rot']: g['rotation']=q['rot']%360
            d['faces'][f]=g
        E.append(d)
    t={v:k for k,v in tx.items()}; t['particle']=next(iter(tx),'create:block/copper_underside')
    return {'ambientocclusion':False,'render_type':'minecraft:cutout_mipped','textures':t,'elements':E,**(extra or {})}
