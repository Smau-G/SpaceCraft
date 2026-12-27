"""Voxel-aware box modeller + texel painter. Coordinates: x (+ = ship's left), h = height over ground (px), z (- = front)."""
import json, os, math, hashlib
import numpy as np
from PIL import Image
RES='/home/user/art/resources/assets/spacecraft/'
def hx(s): return tuple(int(s[i:i+2],16) for i in (0,2,4))
def R(s): return [hx(c) for c in s.split()]
def rnd(*k): return int(hashlib.md5(repr(k).encode()).hexdigest()[:8],16)/2**32
# ramp, base index
RAMPS={
 'white':(R('FFFBF0 F4F1E8 E9E7E0 DCDAD5 CFCEC9 BCBDBF A9ABAE 9295A0 7C8088 626671 50555F 3E424E'),2),
 'orange':(R('FFE0A0 FFC066 F8A545 F08A2E DC7526 C76521 B5561C 91431F 6E3324 4F2828'),3),
 'dark':(R('9AA0AC 7C8088 666B76 565B66 484D59 3D424E 343845 2B2E3A 22242F 1B1C26'),4),
 'metal':(R('E2E3E2 CFCEC9 B9BBBE A0A3A9 8A8E97 747883 5F646F 4B505C 3A3E4A 2B2E3A'),3),
 'gold':(R('FFEFA8 FFD766 FBBE46 EDA233 D4832B B2652A 8A4928 643428 432629'),3),
 'seat':(R('E0A070 C98052 AE663F 925035 783F30 5F322C 482829 361F25'),3),
 'inner':(R('9A9FA9 7F848F 696E7A 575C68 484C59 3B3F4C 30333F 262833 1D1F29'),3),
 'solar':(R('A8E4F4 5FA9DC 3F7CC4 2F5DA6 284A8A 233C70 1E2F5A 192546'),4),
 'crown':(R('C3C8D0 A9AFBA 8F96A4 78808F 656C7C 545A6A 454A59 383C49 2B2E3A'),3),
}
class Cube:
    def __init__(s,**k): s.__dict__.update(k)
DIRS={'top':(0,1,0),'bottom':(0,-1,0),'west':(-1,0,0),'east':(1,0,0),'north':(0,0,-1),'south':(0,0,1)}
class Model:
    OFF=np.array([72,24,72]); DIM=(144,112,144)
    def __init__(s,id,tw,th): s.id,s.tw,s.th=id,tw,th; s.bones={}; s.cubes=[]; s.by={}; s.lines={}; s.zone=None
    def bone(s,n,parent=None,pivot=(0,0,0),rot=(0,0,0)): s.bones[n]=dict(parent=parent,pivot=pivot,rot=rot); return n
    def box(s,b,n,x0,x1,h0,h1,z0,z1,mat='white',**k):
        assert x1>x0 and h1>h0 and z1>z0 and all(float(v-w).is_integer() for v,w in((x1,x0),(h1,h0),(z1,z0))),n
        assert n not in s.by,n
        c=Cube(bone=b,name=n,lo=(x0,h0,z0),hi=(x1,h1,z1),size=(int(x1-x0),int(h1-h0),int(z1-z0)),mat=mat,base=k.get('base',0),k=k); s.cubes.append(c); s.by[n]=c; return c
    # ---- atlas
    def layout(s):
        cs=sorted(s.cubes,key=lambda c:(-(c.size[1]+c.size[2]),-(c.size[0]+c.size[2])))
        sky=[0]*s.tw # skyline packer: footprint of a box net = full rect (d+w+max(w,..)..)
        for c in cs:
            w,h,d=c.size; W,H=2*(w+d),h+d; best=None
            for x in range(0,s.tw-W+1):
                y=max(sky[x:x+W])
                if best is None or y<best[0]: best=(y,x)
            y,x=best; assert y+H<=s.th,('atlas cheio',c.name,y+H)
            c.uv=(x,y)
            for i in range(x,x+W): sky[i]=y+H
        s.used=max(sky)
    # ---- voxels
    def vox(s):
        s.V={}
        for c in s.cubes:
            g=s.V.setdefault(c.bone,np.zeros(s.DIM,np.int16)); a=[int(math.floor(v+1e-6))+o for v,o in zip(c.lo,s.OFF)]; e=[p+q for p,q in zip(a,c.size)]
            g[a[0]:e[0],a[1]:e[1],a[2]:e[2]]+=1 if not c.k.get('nov') else 0
    def solid(s,b,x,h,z):
        i=(int(math.floor(x))+s.OFF[0],int(math.floor(h))+s.OFF[1],int(math.floor(z))+s.OFF[2])
        if any(v<0 or v>=d for v,d in zip(i,s.DIM)): return False
        return s.V[b][i]>0
    def face(s,c,f):
        """texture rect and mapping (i,j)->3D centre on surface"""
        w,h,d=c.size; u,v=c.uv; x0,h0,z0=c.lo; x1,h1,z1=c.hi
        if f=='top': return u+d,v,w,d,lambda i,j:(x0+i+.5,h1,z1-j-.5)
        if f=='bottom': return u+d+w,v,w,d,lambda i,j:(x0+i+.5,h0,z1-j-.5)
        if f=='west': return u,v+d,d,h,lambda i,j:(x0,h1-j-.5,z1-i-.5)
        if f=='north': return u+d,v+d,w,h,lambda i,j:(x0+i+.5,h1-j-.5,z0)
        if f=='east': return u+d+w,v+d,d,h,lambda i,j:(x1,h1-j-.5,z0+i+.5)
        if f=='south': return u+2*d+w,v+d,w,h,lambda i,j:(x1-i-.5,h1-j-.5,z1)
    def paint(s):
        s.vox(); s.tex=np.zeros((s.th,s.tw,4),np.uint8); s.glow=np.zeros((s.th,s.tw,4),np.uint8); s.hidden=set(); seen={}; s.own=np.zeros((s.th,s.tw),np.int32)-1
        for ci,c in enumerate(s.cubes):
            for f,n in DIRS.items():
                U,VV,W,H,P=s.face(c,f)
                assert (s.own[VV:VV+H,U:U+W]==-1).all(),'uv overlap '+c.name
                s.own[VV:VV+H,U:U+W]=ci
                ex=[t for t in((1,0,0),(0,1,0),(0,0,1)) if sum(a*b for a,b in zip(t,n))==0]
                for j in range(H):
                    for i in range(W):
                        p=P(i,j); q=tuple(a+.5*b for a,b in zip(p,n))
                        if s.solid(c.bone,*q): s.hidden.add((U+i,VV+j)); continue
                        key=(c.bone,f)+tuple(round(a*2) for a in p)
                        if key in seen: s.hidden.add((U+i,VV+j)); continue
                        seen[key]=c.name
                        t=s.texel(c,f,n,p,q,ex)
                        if t is None: continue
                        s.tex[VV+j,U+i]=t+(255,)
    def edgeinfo(s,c,n,p,q,ex):
        """returns (list of convex edge dirs, contact-shadow strength)"""
        conv=[];ao=0
        for t in ex:
            for sg in(1,-1):
                e=tuple(sg*a for a in t)
                if s.solid(c.bone,*(a+b for a,b in zip(q,e))): ao=max(ao,2 if e[1]==1 else 1)
                elif s.solid(c.bone,*(a+2*b for a,b in zip(q,e))) and e[1]==1: ao=max(ao,1)
                if not s.solid(c.bone,*(a-m*1.0+b for a,m,b in zip(q,n,e))): conv.append(e)
        return conv,ao
    def texel(s,c,f,n,p,q,ex):
        mat,d,flat=s.zone(c,f,p); ramp,b=RAMPS[mat]
        k=b+c.base+d+{'top':-1,'bottom':3,'north':0,'south':0,'west':-1 if mat in('white','orange','crown') else 0,'east':-1 if mat in('white','orange','crown') else 0}[f]
        conv,ao=s.edgeinfo(c,n,p,q,ex); line=False
        if not flat:
            L=s.lines.get(c.bone,{}); pid=[]
            for ax,nm in enumerate('xhz'):
                if n[ax]: continue
                v=math.floor(p[ax]+1e-6)
                for l in L.get(nm,()):
                    if v==l and not conv: line=True
                    elif v==l+1 and not line and not conv: k-=1 if ax!=1 else 0
                pid.append(sum(v>l for l in L.get(nm,())))
            r=rnd(s.id,c.bone,f,pid); k+= 1 if r<.28 else 0
            # brushed streaks, 3-7 px long, along the ship
            a=p[2] if not n[2] else p[0]; o=p[1] if not n[1] else p[0]
            row=math.floor(o); ln=3+int(rnd(row,f,c.bone)*5); r=rnd('s',row,f,c.bone,math.floor((a+rnd(row)*9)/ln))
            k+=1 if r<.10 else (-1 if r>.93 else 0)
        if line: k+=3 if mat!='dark' else 2
        elif conv:
            up=any(e[1]>0 for e in conv); dn=any(e[1]<0 for e in conv); fr=any(e[2]<0 for e in conv); bk=any(e[2]>0 for e in conv)
            if up: k-=1
            elif dn: k+=1
            elif fr and not bk: k-=1
            elif bk and not fr: k+=1
        k+=ao
        return ramp[max(0,min(len(ramp)-1,k))]
    # ---- hand painting on a face, coords in texels from the face's top-left seen from outside
    def put(s,name,f,i,j,col,glow=None,force=False):
        c=s.by[name]; U,V,W,H,P=s.face(c,f)
        if f=='bottom': pass
        if not(0<=i<W and 0<=j<H): return
        x,y=U+i,V+j
        if (x,y) in s.hidden and not force: return
        if col is not None: s.tex[y,x]=(hx(col)+(255,)) if col else (0,0,0,0)
        if glow is not None: s.glow[y,x]=(hx(glow)+(255,)) if glow else (0,0,0,0)
    def rect(s,name,f,i,j,w,h,col,glow=None):
        for a in range(w):
            for b in range(h): s.put(name,f,i+a,j+b,col,glow)
    def art(s,name,f,i,j,txt,pal,gl={}):
        for b,r in enumerate(txt.strip('\n').split('\n')):
            for a,ch in enumerate(r):
                if ch in pal: s.put(name,f,i+a,j+b,pal[ch],gl.get(ch))
                elif ch in gl: s.put(name,f,i+a,j+b,None,gl[ch])
    def tone(s,name,f,i,j,d):
        c=s.by[name]; U,V,W,H,P=s.face(c,f)
        if not(0<=i<W and 0<=j<H) or (U+i,V+j) in s.hidden: return
        cur=tuple(int(v) for v in s.tex[V+j,U+i,:3])
        for r,_ in RAMPS.values():
            if cur in r: s.tex[V+j,U+i,:3]=r[max(0,min(len(r)-1,r.index(cur)+d))]; return
    def dim(s,name,f): c=s.by[name]; return s.face(c,f)[2:4]
    # ---- files
    def data(s):
        out=[]
        for n,b in s.bones.items():
            p=b['pivot']; q=s.bones[b['parent']]['pivot'] if b['parent'] else (0,24,0)
            e=dict(name=n,pivot=[p[0]-q[0],q[1]-p[1],p[2]-q[2]],rotation=list(b['rot']))
            if b['parent']: e['parent']=b['parent']
            e['cubes']=[{'from':[c.lo[0]-p[0],p[1]-c.hi[1],c.lo[2]-p[2]],'size':list(c.size),'uv':list(c.uv)} for c in s.cubes if c.bone==n]
            for a in e['cubes']: a['from']=[round(v,4) for v in a['from']]
            e['pivot']=[round(v,4) for v in e['pivot']]
            out.append(e)
        return dict(texture=[s.tw,s.th],bones=out)
    def save(s):
        os.makedirs(RES+'art_models',exist_ok=True); os.makedirs(RES+'textures/entity',exist_ok=True)
        json.dump(s.data(),open(RES+f'art_models/{s.id}.json','w'),indent=1)
        s.tex[s.tex[...,3]==0]=0; s.glow[s.glow[...,3]==0]=0
        Image.fromarray(s.tex).save(RES+f'textures/entity/{s.id}.png'); Image.fromarray(s.glow).save(RES+f'textures/entity/{s.id}_glow.png')
        print(s.id,len(s.cubes),'cubes',len(s.bones),'bones atlas',s.tw,s.th,'used h',s.used)
def rotm(r):
    a,b,c=[math.radians(v) for v in r]; ca,sa,cb,sb,cc,sc=math.cos(a),math.sin(a),math.cos(b),math.sin(b),math.cos(c),math.sin(c)
    X=np.array([[1,0,0],[0,ca,-sa],[0,sa,ca]]);Y=np.array([[cb,0,sb],[0,1,0],[-sb,0,cb]]);Z=np.array([[cc,-sc,0],[sc,cc,0],[0,0,1]])
    return Z@Y@X
def quads(model,pose={}):
    """from the json: list of (P0,du,dv,W,H,U,V,normal) in model space with h up"""
    T={}; out=[]
    for b in model['bones']:
        M0,t0=T[b['parent']] if 'parent' in b else (np.eye(3),np.zeros(3))
        r=[a+c for a,c in zip(b['rotation'],pose.get(b['name'],(0,0,0)))]
        M=M0@rotm(r); t=t0+M0@np.array(b['pivot'],float); T[b['name']]=(M,t)
        for c in b['cubes']:
            x,y,z=c['from'];w,h,d=c['size'];u,v=c['uv']
            for (p,e1,e2,W,H,U,V) in [((x,y,z+d),(1,0,0),(0,0,-1),w,d,u+d,v),((x,y+h,z+d),(1,0,0),(0,0,-1),w,d,u+d+w,v),((x,y,z+d),(0,0,-1),(0,1,0),d,h,u,v+d),((x,y,z),(1,0,0),(0,1,0),w,h,u+d,v+d),((x+w,y,z),(0,0,1),(0,1,0),d,h,u+d+w,v+d),((x+w,y,z+d),(-1,0,0),(0,1,0),w,h,u+2*d+w,v+d)]:
                out.append((M@np.array(p,float)+t,M@np.array(e1,float),M@np.array(e2,float),W,H,U,V,b['name']))
    return out,T
def render(id,eye,look,fov=40,size=(900,640),pose={},night=False,bg=None):
    """quick preview. eye/look in (x,h,z)."""
    m=json.load(open(RES+f'art_models/{id}.json')); tex=np.array(Image.open(RES+f'textures/entity/{id}.png')); gl=np.array(Image.open(RES+f'textures/entity/{id}_glow.png'))
    Q,_=quads(m,pose); E=np.array([eye[0],24-eye[1],eye[2]],float); L=np.array([look[0],24-look[1],look[2]],float)
    f=L-E; f/=np.linalg.norm(f); up=np.array([0,-1,0.]); r=np.cross(f,up); r/=np.linalg.norm(r); 
    # screen right: entity space (x,y down) is a rotation of world -> right-handed, so mirrored cross is not needed
    u=np.cross(r,f); W,H=size; F=H/2/math.tan(math.radians(fov/2))
    bgc=(20,22,34) if night else (150,178,214)
    img=np.zeros((H,W,3),float)+bgc; Z=np.full((H,W),1e9)
    gy,gx=np.mgrid[0:H,0:W]; D=(f[None,None]*F+r[None,None]*(gx-W/2+.5)[...,None]-u[None,None]*(gy-H/2+.5)[...,None])
    # ground
    tt=(24-E[1])/np.where(abs(D[...,1])<1e-9,1e-9,D[...,1]); g=tt>0; hit=E+D*tt[...,None]
    ck=((np.floor(hit[...,0]/16)+np.floor(hit[...,2]/16))%2); gc=(np.array([92,128,62])if not night else np.array([14,20,14]))
    img[g]=(gc+ck[...,None]*8)[g]; Z[g]=tt[g]; glows=[]
    for (P,a,b,w,h,U,V,bn) in Q:
        n=np.cross(a,b); pts=np.array([P,P+a*w,P+b*h,P+a*w+b*h])-E; dz=pts@f
        if (dz<=.5).any(): x0,x1,y0,y1=0,W,0,H
        else:
            sx=pts@r/dz*F+W/2; sy=-(pts@u)/dz*F+H/2; x0,x1=max(0,int(sx.min())),min(W,int(sx.max())+2); y0,y1=max(0,int(sy.min())),min(H,int(sy.max())+2)
        if x0>=x1 or y0>=y1: continue
        d=D[y0:y1,x0:x1]; den=d@n; den=np.where(abs(den)<1e-9,1e-9,den); t=((P-E)@n)/den; hp=E+d*t[...,None]-P; i=np.floor(hp@a).astype(int); j=np.floor(hp@b).astype(int)
        ok=(t>0)&(i>=0)&(i<w)&(j>=0)&(j<h)&(t<Z[y0:y1,x0:x1]); I=np.clip(i,0,w-1)+U; J=np.clip(j,0,h-1)+V
        c=tex[J,I]; o=ok&(c[...,3]>0)
        nn=np.array([-n[0],n[1],-n[2]]); 
        l=min(1,.4+.6*(max(0,nn@np.array([.16,.81,-.56]))+max(0,nn@np.array([-.16,.81,.56])))) *(.16 if night else 1)
        img[y0:y1,x0:x1][o]=c[...,:3][o]*l; Z[y0:y1,x0:x1][o]=t[o]; glows.append((y0,y1,x0,x1,t,gl[J,I],ok))
    for y0,y1,x0,x1,t,c,ok in glows:
        o=ok&(c[...,3]>0)&(t<=Z[y0:y1,x0:x1]+1e-9); img[y0:y1,x0:x1][o]+=c[...,:3][o]
    return Image.fromarray(np.clip(img,0,255).astype(np.uint8))
def board(id,views,out,cols=2,size=(760,520),**k):
    ims=[render(id,*v[:2],**{**dict(size=size),**k,**(v[2] if len(v)>2 else {})}) for v in views]; rows=-(-len(ims)//cols)
    S=Image.new('RGB',(cols*size[0],rows*size[1]))
    for n,i in enumerate(ims): S.paste(i,(n%cols*size[0],n//cols*size[1]))
    S.save(out)
