"""bicho.py : creature kit. Model + auto box-UV + face painting by hand + quick software preview.
Faces: F front(-z) B back(+z) R (x min) L (x max) T top D bottom. Every face is painted as seen from outside, y down.
A pixel is a char; pal maps char -> hex. Ramps are strings dark->light."""
import re, json, math, os, random, sys
import numpy as np
from PIL import Image
from px import rgb, ROOT
class Face:
    def __init__(s,cube,k,w,h): s.c,s.k,s.w,s.h=cube,k,w,h; s.a=[['.']*w for _ in range(h)]
    def get(s,x,y): return s.a[y][x] if 0<=x<s.w and 0<=y<s.h else '.'
    def set(s,x,y,c):
        if 0<=x<s.w and 0<=y<s.h: s.a[y][x]=c
    def rect(s,x,y,w,h,c):
        for j in range(h):
            for i in range(w): s.set(x+i,y+j,c)
    def stamp(s,x,y,t):
        """ascii motif, '.' keeps what is below, '_' erases to transparent"""
        for j,r in enumerate(t.strip('\n').split('\n')):
            for i,c in enumerate(r.strip()):
                if c=='_': s.set(x+i,y+j,'.')
                elif c!='.': s.set(x+i,y+j,c)
        return s
    def sh(s,x,y,d):
        """shift tone within its ramp"""
        c=s.get(x,y)
        for r in s.c.m.ramps:
            if c in r: s.set(x,y,r[max(0,min(len(r)-1,r.index(c)+d))]); return
    def shr(s,x,y,w,h,d):
        for j in range(h):
            for i in range(w): s.sh(x+i,y+j,d)
        return s
    def pos(s,x,y):
        """pixel -> voxel coordinate (X,Y,Z) in cube space"""
        w,h,d=s.c.s
        return {'F':(x,y,0),'B':(w-1-x,y,d-1),'R':(0,y,d-1-x),'L':(w-1,y,x),'T':(x,0,d-1-y),'D':(x,h-1,d-1-y)}[s.k]
class Cube:
    def __init__(s,m,bone,fr,size,mirror=False,inflate=0,share=None,name=None):
        s.m,s.bone,s.f,s.s,s.mirror,s.i,s.share,s.name=m,bone,fr,size,mirror,inflate,share,name
        w,h,d=size
        if share: s.faces=share.faces; assert share.s==size
        else: s.faces={'F':Face(s,'F',w,h),'B':Face(s,'B',w,h),'R':Face(s,'R',d,h),'L':Face(s,'L',d,h),'T':Face(s,'T',w,d),'D':Face(s,'D',w,d)}
    def __getattr__(s,k):
        if k in 'FBRLTD' and len(k)==1: return s.faces[k]
        raise AttributeError(k)
    def each(s,fn,ks='FBRLTD'):
        """fn(X,Y,Z,k) -> char or None. Voxel coordinates, so marks run on across the edges."""
        for k in ks:
            f=s.faces[k]
            for y in range(f.h):
                for x in range(f.w):
                    c=fn(*f.pos(x,y),k)
                    if c: f.set(x,y,c)
        return s
    def fill(s,ramp,lv,seed=0,dens=.16,ln=(2,4),vert=False,top=1,bot=-1,rim=True,low=-1,ks='FBRLTD',th=1):
        """flat tone + deliberate 1-tone clusters, lit from above. lv=base index in ramp."""
        r=random.Random(seed); n=len(ramp)-1; cl=lambda v:ramp[max(0,min(n,v))]
        for k in ks:
            f=s.faces[k]; b=lv+(top if k=='T' else bot if k=='D' else 0)
            g=[[b]*f.w for _ in range(f.h)]
            for _ in range(int(f.w*f.h*dens/2.5)+ (1 if f.w*f.h>12 else 0)):
                x,y,l,v=r.randrange(f.w),r.randrange(f.h),r.randint(*ln),r.choice((1,-1,-1,1))
                for i in range(l):
                    for t in range(th):
                        X,Y=(x+t,y+i) if vert else (x+i,y+t)
                        if X<f.w and Y<f.h: g[Y][X]=b+v
            if k in 'FBRL' and f.h>=4:
                if rim:
                    for x in range(f.w):
                        if r.random()<.8: g[0][x]=b+1
                if low:
                    dep=max(1,f.h//5)
                    for x in range(f.w):
                        e=dep+(r.random()<.45)
                        for y in range(f.h-e,f.h): g[y][x]=min(g[y][x],b)+low
            for y in range(f.h):
                for x in range(f.w): f.set(x,y,cl(g[y][x]))
        return s
class Model:
    def __init__(s,id,w,h,pal,ramps,glow=''):
        s.id,s.w,s.h,s.pal,s.ramps,s.glow=id,w,h,pal,ramps,glow; s.bones=[]; s.g={}
    def bone(s,name,pivot,rot=(0,0,0),parent=None): s.bones.append(dict(name=name,parent=parent,pivot=list(pivot),rot=list(rot),cubes=[])); return name
    def cube(s,bone,fr,size,**k):
        c=Cube(s,bone,fr,size,**k); next(b for b in s.bones if b['name']==bone)['cubes'].append(c); return c
    def cubes(s): return [c for b in s.bones for c in b['cubes']]
    def pack(s):
        """shelf/skyline packing of the box footprints, no overlap"""
        cs=[c for c in s.cubes() if not c.share]; cs.sort(key=lambda c:(-(c.s[1]+c.s[2]),-(c.s[0]+c.s[2])))
        occ=np.zeros((s.h,s.w),bool)
        for c in cs:
            w,h,d=c.s; W,H=2*(w+d),h+d; ok=False
            def mask():
                m=np.zeros((H,W),bool); m[:d,d:d+2*w]=1; m[d:,:]=1; return m
            m=mask()
            for y in range(0,s.h-H+1):
                for x in range(0,s.w-W+1):
                    if not (occ[y:y+H,x:x+W]&m).any(): occ[y:y+H,x:x+W]|=m; c.uv=(x,y); ok=True; break
                if ok: break
            assert ok,f'{s.id}: atlas cheio em {c.bone} {c.s}'
        for c in s.cubes():
            if c.share: c.uv=c.share.uv
        s.used=occ.mean()
    def rects(s,c):
        u,v=c.uv; w,h,d=c.s
        return {'T':(u+d,v),'D':(u+d+w,v),'R':(u,v+d),'F':(u+d,v+d),'L':(u+d+w,v+d),'B':(u+2*d+w,v+d)}
    def build(s):
        s.pack(); im=Image.new('RGBA',(s.w,s.h)); gl=Image.new('RGBA',(s.w,s.h)); used=False
        for c in s.cubes():
            if c.share: continue
            # zero-thick sheets: ONE painted face only. Render type does not cull, so it shows from both sides; painting both z-fights in game
            if c.s[2]==0: c.faces['B'].a=[['.']*c.s[0] for _ in range(c.s[1])]
            if c.s[0]==0: c.faces['L'].a=[['.']*c.s[2] for _ in range(c.s[1])]
            for k,(x0,y0) in s.rects(c).items():
                f=c.faces[k]
                for y in range(f.h):
                    for x in range(f.w):
                        ch=f.a[y][x]
                        if ch=='.': continue
                        if ch in s.pal: im.putpixel((x0+x,y0+y),rgb(s.pal[ch]))
                        if ch in s.g: gl.putpixel((x0+x,y0+y),rgb(s.g[ch])); used=True
        s.im,s.gl=im,gl if used else None
        os.makedirs(ROOT+'textures/entity',exist_ok=True); im.save(ROOT+f'textures/entity/{s.id}.png')
        gp=ROOT+f'textures/entity/{s.id}_glow.png'
        if used: gl.save(gp)
        elif os.path.exists(gp): os.remove(gp)
        o={'texture':[s.w,s.h],'bones':[]}
        for b in s.bones:
            e={'name':b['name']}
            if b['parent']: e['parent']=b['parent']
            e['pivot']=b['pivot']; e['rotation']=b['rot']; e['cubes']=[]
            for c in b['cubes']:
                q={'from':list(c.f),'size':list(c.s),'uv':list(c.uv)}
                if c.mirror: q['mirror']=True
                if c.i: q['inflate']=c.i
                e['cubes'].append(q)
            o['bones'].append(e)
        def ren(n):
            if not n: return n
            S={'r':'right','l':'left'}
            if s.id=='dust_hopper': n=re.sub(r'^leg_([rl])_upper$',lambda m:'leg_'+S[m[1]],n); n=re.sub(r'^leg_([rl])_lower$',lambda m:'shin_'+S[m[1]],n); n=re.sub(r'^foot_([rl])$',lambda m:'foot_'+S[m[1]],n)
            if s.id=='tube_stalker': n=re.sub(r'^leg_(front|mid|back)_([rl])_(upper|lower)$',lambda m:'leg_%s_%d%s'%(S[m[2]],{'front':1,'mid':2,'back':3}[m[1]],'' if m[3]=='upper' else '_lower'),n); n=re.sub(r'^jaw_([rl])$',lambda m:'fang_'+S[m[1]],n)
            if s.id=='rust_strider': n=re.sub(r'^leg_(front|back)_([rl])_(\w+)$',lambda m:'leg_%s_%s%s'%(m[1],S[m[2]],{'upper':'','lower':'_lower','foot':'_lower_foot'}[m[3]]),n)
            if s.id=='canyon_ray': n=re.sub(r'^wing_([rl])_',lambda m:'wing_%s_'%S[m[1]],n)
            if s.id=='dune_maw': n=re.sub(r'^body_','segment_',n)
            return n
        for e in o['bones']:
            e['name']=ren(e['name'])
            if 'parent' in e: e['parent']=ren(e['parent'])
        json.dump(o,open(ROOT+f'art_models/{s.id}.json','w'),indent=1)
        print(s.id,'uso do atlas %.0f%%'%(s.used*100),'bones',len(s.bones)); return s
    # --- preview ---
    def quads(s):
        M={}; out=[]
        for b in s.bones:
            a=[math.radians(v) for v in b['rot']]; cx,sx,cy,sy,cz,sz=[f(v) for v in a for f in (math.cos,math.sin)]
            R=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
            m=np.eye(4); m[:3,:3]=R; m[:3,3]=b['pivot']
            if b['parent']: m=M[b['parent']]@m
            M[b['name']]=m
            for c in b['cubes']:
                x0,y0,z0=[v-c.i for v in c.f]; x1,y1,z1=[a+l+c.i for a,l in zip(c.f,c.s)]
                xa,xb=(x1,x0) if c.mirror else (x0,x1)
                # origin(top-left), u-end, v-end , normal
                q={'F':((xa,y0,z0),(xb,y0,z0),(xa,y1,z0)),'B':((xb,y0,z1),(xa,y0,z1),(xb,y1,z1)),'R':((xa,y0,z1),(xa,y0,z0),(xa,y1,z1)),
                   'L':((xb,y0,z0),(xb,y0,z1),(xb,y1,z0)),'T':((xa,y0,z1),(xb,y0,z1),(xa,y0,z0)),'D':((xa,y1,z1),(xb,y1,z1),(xa,y1,z0))}
                n={'F':(0,0,-1),'B':(0,0,1),'R':(1 if c.mirror else -1,0,0),'L':(-1 if c.mirror else 1,0,0),'T':(0,-1,0),'D':(0,1,0)}
                for k,(o,u,v) in q.items():
                    f=c.faces[k]
                    if f.w==0 or f.h==0: continue
                    P=[(m@np.array([*p,1]))[:3] for p in (o,u,v)]
                    out.append((P[0],P[1]-P[0],P[2]-P[0],m[:3,:3]@np.array(n[k]),s.rects(c)[k],f.w,f.h))
        return out
    def view(s,yaw,pitch,W=420,H=420,span=40,cy=10,night=False,bg=(120,118,116)):
        """orbit camera; yaw 0 looks at the front, positive shows the L side"""
        ya,pi=math.radians(yaw),math.radians(pitch); dist=span*2.6
        fw=np.array([-math.sin(ya)*math.cos(pi),math.sin(pi),math.cos(ya)*math.cos(pi)]); 
        rt=np.array([math.cos(ya),0,math.sin(ya)]); dn=np.cross(fw,rt); eye=np.array([0,cy,0])-fw*dist
        k=span/dist/H; X,Y=np.meshgrid((np.arange(W)-W/2+.5)*k,(np.arange(H)-H/2+.5)*k)
        D=fw+X[...,None]*rt+Y[...,None]*dn
        amb=.16 if night else 1
        img=np.zeros((H,W,3))+np.array(bg)*amb*(.55 if night else 1); Z=np.full((H,W),1e9)
        t=(24-eye[1])/np.where(abs(D[...,1])<1e-6,1e-6,D[...,1]); g=t>0; gx=eye[0]+t*D[...,0]; gz=eye[2]+t*D[...,2]
        ck=((np.floor((gx+8)/16)+np.floor((gz+8)/16))%2); img[g]=(np.array(s.ground)*(.92+.08*ck[...,None]))[g]*amb; Z[g]=t[g]
        A=np.asarray(s.im).astype(float); G=np.asarray(s.gl).astype(float) if s.gl else None
        glow=np.zeros((H,W,3)); Q=s.quads(); hits=[]
        for o,u,v,n,(tx,ty),fw_,fh_ in Q:
            nn=np.cross(u,v); den=D@nn; tt=((o-eye)@nn)/np.where(abs(den)<1e-9,1e-9,den)
            p=eye+tt[...,None]*D-o; a=(p@u)/(u@u); b=(p@v)/(v@v)
            ok=(tt>0)&(a>=0)&(a<1)&(b>=0)&(b<1)&(tt<=Z+1e-4)
            if not ok.any(): continue
            px=(tx+np.floor(a[ok]*fw_)).astype(int); py=(ty+np.floor(b[ok]*fh_)).astype(int)
            hits.append((ok,px,py,tt[ok]))
            al=A[py,px,3]>25; yy,xx=np.nonzero(ok); yy,xx=yy[al],xx[al]
            n=n/np.linalg.norm(n); l0=np.array([.16,-.81,-.565]); l1=np.array([-.16,-.81,.565])
            L=min(1,.4+.6*(max(0,n@l0)+max(0,n@l1)))
            img[yy,xx]=A[py[al],px[al],:3]*L*amb; Z[yy,xx]=tt[ok][al]
        if G is not None:
            for ok,px,py,t in hits:
                yy,xx=np.nonzero(ok); vis=t<=Z[yy,xx]+1e-3; glow[yy[vis],xx[vis]]+=G[py[vis],px[vis],:3]
            img+=glow
        return Image.fromarray(np.clip(img,0,255).astype('uint8'))
    def sheet(s,span=40,cy=10,ground=(140,140,144),night=False,views=((0,8),(38,18),(90,6),(205,28)),W=430):
        s.ground=ground; v=[s.view(a,b,W,W,span,cy) for a,b in views]
        if night: v.append(s.view(30,12,W,W,span,cy,night=True))
        z=max(1,W//s.h); at=Image.new('RGBA',(s.w*z,s.h*z),(70,72,84,255)); a=s.im.resize((s.w*z,s.h*z),0); at.alpha_composite(a)
        v.append(at.convert('RGB')); c=3; r=-(-len(v)//c); S=Image.new('RGB',(c*W,r*W),(70,72,84))
        for i,x in enumerate(v): S.paste(x.crop((0,0,W,W)),(i%c*W,i//c*W))
        S.save(f'/tmp/bp/{s.id}.png')
