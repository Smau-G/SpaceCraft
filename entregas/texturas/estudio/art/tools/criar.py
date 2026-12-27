"""criar.py: machines that sit next to Create. Rules measured on Create's own blocks:
 rim 2 px (outer line dull, inner line bright; dull on top/left, darkest at bottom-right), panel sunk behind it with its own dark ring and
 long planks; copper drums are lit in the middle; nothing saturated, no outlines, no white. Standard casing faces POINT at Create's textures (required mod)."""
from vapor import *
import zlib
C={'an':'353B39 404543 494C4A 505351 585B58 60635F 686C68 707570 828784 8F9691 9AA49D A8B3AB','wo':'553A1F 5A4424 614B2E 684E2E 70522E 7A5A34 82613A 886539','br':'592424 724731 9E6947 B9824E CEA05A E4B763 F7CB6C FFEB8C','dw':'1E1208 291A0C 301E0E 3A2411 442B15 492F17 4F3218 53381A 5A3E1E','co':'3D161E 5B2924 793B2B 904931 9A5038 A75A40 B26247 C26B4C C87456 D67B5B E3826C F0A184','gr':'363433 444140 4B4948 555453 5E5B5A 67625F 726C69','ir':'1C1C1F 2B2B2E 353438 3F3E42 444444 494848 4F4F4F 595858 676161 757171 8D8B8B 989797','st':'5C5C5C 707070 797979 868686 A5A5A5 B0B0B0 CDCDCD E4E4E4','gl':'5E97A6 7FB4C2 A5CDD8 CDE6EA EFF8F8','wa':'24406A 30558A 416CA6 6289BE 94B2D8','fi':'5A1410 9C2C10 D8571A F28C2C FFC45A FFE9A8','rd':'2A0000 4C0000 760404 A81010 E03028','gn':'20401C 33622A 4C8438 6FA84C 9CCB68','bk':'000000 0A090B 141216 201D22','bl':'161B26 212938 2E394C 415068 62748A 93A4B2','pc':'18241C 203026 2A3D30 3A5240'}
PAL={}; R_={}; _n=0x4E00
for k,v in C.items():
    R_[k]=''
    for h in v.split(): ch=chr(_n); _n+=1; PAL[ch]='#'+h; R_[k]+=ch
def T(k,v): r=R_[k]; return r[max(0,min(len(r)-1,int(round(v))))]
class K(V):
    def __init__(s,id,sz=64): Model.__init__(s,id,sz,sz,PAL,list(R_.values())); s.bone('root',(0,24,0)); s.refs=[]
    def ref(s,x,y,z,w,h,d,**f):
        """box whose faces use Create's own textures: F='create:block/x' or ('create:block/x',(u0,v0,u1,v1)); default uv = position"""
        s.refs.append((x,y,z,w,h,d,f)); return s
    def export(s,spin=None):
        super().export(); p=ROOT+f'models/block/{s.id}.json'; M=json.load(open(p)); tx=M['textures']
        for x,y,z,w,h,d,f in s.refs:
            # kit x runs left->right seen from the front (north), block x runs the other way
            fr=[16-x-w,y,z]; to=[16-x,y+h,z+d]; e={'from':fr,'to':to,'faces':{}}
            for k,v in f.items():
                t,uv=(v,None) if isinstance(v,str) else v; key='r%d'%(zlib.crc32(t.encode())%9999); tx[key]=t
                if uv is None: uv={'F':(16-to[0],16-to[1],16-fr[0],16-fr[1]),'B':(fr[0],16-to[1],to[0],16-fr[1]),'R':(16-to[2],16-to[1],16-fr[2],16-fr[1]),'L':(fr[2],16-to[1],to[2],16-fr[1]),'T':(fr[0],fr[2],to[0],to[2]),'D':(fr[0],16-to[2],to[0],16-fr[2])}[k]
                n=dict(F='north',B='south',L='west',R='east',T='up',D='down')[k]
                e['faces'][n]={'uv':list(uv),'texture':'#'+key}
            M['elements'].append(e)
        if s.refs: tx['particle']=list(s.refs[0][6].values())[0] if isinstance(list(s.refs[0][6].values())[0],str) else list(s.refs[0][6].values())[0][0]
        json.dump(M,open(p,'w'))
def rnd(c,k): return random.Random(zlib.crc32(repr((c.m.id,c.f,c.s,k)).encode()))
def rim(f,mat,r,t=2):
    """Create's frame: outer dull line, inner bright line"""
    w,h=f.w,f.h; J=lambda a:r.choice((0,0,0,1,-1))*a
    for x in range(w):
        for y in range(h):
            e=min(x,y,w-1-x,h-1-y)
            if e>=t: continue
            br=(w-1-x==e and x>y) or (h-1-y==e and y>x)
            if mat=='an': v=(3.4 if br else 6.0)+J(.9) if e==0 else (7.2 if br else 9.4)+J(1.1)
            elif mat=='br': v=(1 if br else 2) if e==0 else (4.3 if br else 6.4)+J(.7)
            elif mat=='co': v=(3.4 if br else 5.6)+J(.8) if e==0 else (6.6 if br else 8.8)+J(.8)
            elif mat=='ir': v=(.8 if br else 1.6) if e==0 else (4.2 if br else 8)+J(1)
            f.set(x,y,T(mat,v))
    if t>1 or mat in('an','br'):
        f.set(0,0,T(mat,{'an':3,'br':0,'co':5,'ir':1}[mat])); f.set(w-1,0,T(mat,{'an':1,'br':0,'co':5,'ir':0}[mat])); f.set(0,h-1,T(mat,{'an':1,'br':0,'co':3,'ir':0}[mat])); f.set(w-1,h-1,T(mat,{'an':0,'br':0,'co':3,'ir':0}[mat]))
def planks(f,mat,r,x0,y0,w,h,vert,lv,sp):
    """sunk panel: dark ring, then long boards with grain"""
    L=(w if vert else h); g=[]; v=lv
    for i in range(L):
        if i%3==0: v=lv+r.choice((-1.6,-.6,.4,1.2))*sp
        g.append(v)
    for y in range(h):
        for x in range(w):
            e=min(x,y,w-1-x,h-1-y); i,j=(x,y) if vert else (y,x); q=g[i]+((zlib.crc32(bytes((i,j//3)))%5)-2)*.45*sp
            if i%3==2: q-=.9*sp
            if e==0: q=lv-2.6*sp+r.random()
            f.set(x0+x,y0+y,T(mat,q))
FILL=dict(an=('wo',True,4.2,1.0),br=('dw',False,4.6,1.1),co=('gr',True,3.4,.9),ir=('ir',False,6.6,.7))
def casing(c,mat='an',ks='FBRLTD',fill=None,t=2):
    for k in ks:
        f=c.faces[k]; r=rnd(c,k)
        if min(f.w,f.h)<=2*t: plate(c,mat,k); continue
        rim(f,mat,r,t); m,v,lv,sp=FILL[fill or mat]; planks(f,m,r,t,t,f.w-2*t,f.h-2*t,v,lv,sp)
        if mat=='co':
            for x,y in((t,t),(f.w-1-t,t),(t,f.h-1-t),(f.w-1-t,f.h-1-t)): f.set(x,y,T('co',5))
    return c
MID=dict(an=8,br=5,co=7.4,ir=6.4,st=4.4,gr=3.4,dw=4,wo=4.2)
def plate(c,mat='an',ks='FBRLTD',lv=None,bev=True):
    lv=MID[mat] if lv is None else lv
    for k in ks:
        f=c.faces[k]; r=rnd(c,k); b=lv+(.6 if k=='T' else -1.2 if k=='D' else 0)
        for y in range(f.h):
            for x in range(f.w): f.set(x,y,T(mat,b+r.choice((0,0,0,0,.8,-.8))))
        if bev and f.h>2:
            for x in range(f.w): f.set(x,0,T(mat,b+1.6+r.random()*.5)); f.set(x,f.h-1,T(mat,b-1.8))
            if f.w>2:
                for y in range(1,f.h-1): f.set(0,y,T(mat,b+1)); f.set(f.w-1,y,T(mat,b-1.2))
        elif bev and f.w>3: f.set(0,0,T(mat,b+1)); f.set(f.w-1,f.h-1,T(mat,b-1.4))
    return c
def drum(c,mat='co',bands=(0,),ks='FBRL',lv=None,cap=True):
    """Create tank: columns lit in the middle, one hard dark line under each band"""
    lv=MID[mat] if lv is None else lv
    for k in ks:
        f=c.faces[k]; r=rnd(c,k)
        for x in range(f.w):
            d=abs((x+.5)/f.w*2-1); v=lv+1.6-3.6*d*d+(-.7 if x%3==0 else 0)
            for y in range(f.h): f.set(x,y,T(mat,v))
        for b in bands:
            for x in range(f.w):
                d=abs((x+.5)/f.w*2-1); y=b if b>=0 else f.h+b
                f.set(x,y,T(mat,lv+2.6-2.4*d)); 
                if y+1<f.h: f.set(x,y+1,T(mat,lv+1.2-2.4*d))
                if y+2<f.h: f.set(x,y+2,T(mat,lv-3.6-(d>.8)))
        for x in range(f.w): f.set(x,f.h-1,T(mat,lv-3.4-(abs((x+.5)/f.w*2-1)>.8)))
    if cap:
        for k in 'TD':
            f=c.faces[k]; r=rnd(c,k); 
            for y in range(f.h):
                for x in range(f.w):
                    e=min(x,y,f.w-1-x,f.h-1-y); f.set(x,y,T(mat,lv+(2 if e==0 and (x<=y) else 1 if e==0 else -1.8 if e==1 else .2)+(k=='D')*-1.4))
    return c
def window(f,x,y,w,h,back=None):
    """framed glass as on the fluid tank: pale line lit from top-left, two glints"""
    for j in range(h):
        for i in range(w):
            e=min(i,j,w-1-i,h-1-j)
            if e==0: f.set(x+i,y+j,T('gl',2.2 if (i<=j and j<h-1) or j==0 else 3.2) if (i,j) not in((0,0),(w-1,0),(0,h-1),(w-1,h-1)) else T('co',2))
            elif back: f.set(x+i,y+j,back(i-1,j-1,w-2,h-2))
            else: f.set(x+i,y+j,'.')
def dark(f,x,y,w,h,mat='bk',ring=None):
    for j in range(h):
        for i in range(w): f.set(x+i,y+j,T(mat,0 if j else 1.2))
    if ring:
        for i in range(-1,w+1): f.set(x+i,y-1,T(ring,1)); f.set(x+i,y+h,T(ring,5))
        for j in range(0,h): f.set(x-1,y+j,T(ring,2)); f.set(x+w,y+j,T(ring,4))
def rod(c,mat='st',lv=None):
    lv=MID[mat] if lv is None else lv
    for k in 'FBRL':
        f=c.faces[k]
        for x in range(f.w):
            for y in range(f.h): f.set(x,y,T(mat,lv+[1.6,.4,-.6,-1.4,-1.8,-2][min(5,int(x*4/f.w))]-(.6 if y%5==4 else 0)))
    for k in 'TD': plate(c,mat,k,lv+.4)
    return c
CR='create:block/'
def shaftback(m,kind='gearbox',y=0,h=16): return CR+kind
def solid(m,x,y,z,w,h,d,tex,side=None,**f):
    d_=dict(F=tex,B=tex,L=tex,R=tex,T=tex,D=tex); d_.update(f); return m.ref(x,y,z,w,h,d,**{k:(CR+v if isinstance(v,str) else (CR+v[0],v[1])) for k,v in d_.items() if v})
