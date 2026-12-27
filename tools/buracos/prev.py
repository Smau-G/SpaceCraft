import moderngl,numpy as np,sys,re,json,math
from PIL import Image
S='/home/user/mod/src/main/resources/assets/spacecraft/shaders/'
def src(n):
    t=open(S+'core/'+n).read()
    return re.sub(r'#moj_import <spacecraft:(\w+\.glsl)>',lambda m:open(S+'include/'+m[1]).read(),t)
ctx=moderngl.create_standalone_context()
W,H=960,540
def norm(v): v=np.array(v,float); return v/np.linalg.norm(v)
def matrix(f,up=(0,1,0),fov=70):
    f=norm(f); r=norm(np.cross(f,up)); u=np.cross(r,f)
    V=np.eye(4); V[0,:3]=r; V[1,:3]=u; V[2,:3]=-f
    t=1/math.tan(math.radians(fov)/2); P=np.zeros((4,4)); P[0,0]=t*H/W; P[1,1]=t; P[2,2]=-1; P[2,3]=-.1; P[3,2]=-1
    return P@V
cube=np.array([[s if a==k else (p if (a+1)%3==k else q) for k in range(3)] for a in range(3) for s in(-1,1) for p,q in((-1,-1),(1,-1),(1,1),(-1,-1),(1,1),(-1,1))],'f4')
def target(): return ctx.framebuffer([ctx.texture((W,H),4)])
def draw(fsh,mat,uni,tex={},fb=None,blend=None,vsh='ceu.vsh'):
    p=ctx.program(vertex_shader=src(vsh),fragment_shader=src(fsh))
    fb.use()
    if blend: ctx.enable(moderngl.BLEND); ctx.blend_func=blend
    else: ctx.disable(moderngl.BLEND)
    p['SkyMat'].write(mat.T.astype('f4').tobytes())
    for i,(k,t) in enumerate(tex.items()):
        t.use(i)
        if k in p: p[k]=i
    for k,v in uni.items():
        if k in p: p[k]=tuple(v) if hasattr(v,'__len__') else v
    ctx.vertex_array(p,[(ctx.buffer(cube.tobytes()),'3f','Position')]).render()
def sky(n=512):
    # galaxia inventada so para o ensaio
    rng=np.random.default_rng(3); out=np.zeros((2*n,3*n,4),'f4')
    g=(np.arange(n)+.5)/n; s=np.tan((g*2-1)*math.pi/4); t,s=np.meshgrid(s,s,indexing='ij'); o=np.ones_like(s)
    F=[(o,t,s),(-o,t,s),(s,o,t),(s,-o,t),(s,t,o),(s,t,-o)]
    for f,(x,y,z) in enumerate(F):
        l=np.sqrt(x*x+y*y+z*z); x,y,z=x/l,y/l,z/l
        b=np.exp(-((y*.8+x*.5)/.22)**2)*(.7+.3*np.sin(9*z+5*x))
        c=np.stack([.02+.16*b,.022+.13*b,.05+.17*b],-1)
        st=rng.random((n,n)); c+=((st>.9985-.002*b)*rng.random((n,n))**.5)[...,None]
        out[(f//3)*n:(f//3+1)*n,(f%3)*n:(f%3+1)*n,:3]=c
    t=ctx.texture((3*n,2*n),4,(np.clip(out,0,1)*255).astype('u1').tobytes()); t.filter=(moderngl.NEAREST,)*2
    return t
def save(fb,name): Image.frombytes('RGBA',(W,H),fb.read(components=4)).transpose(1).convert('RGB').save(name)
