from prev import *
M=sky(); PRE=(moderngl.ONE,moderngl.ONE_MINUS_SRC_ALPHA)
# outro ceu: nebulosa quente
o=np.frombuffer(M.read(),'u1').reshape(1024,1536,4).copy(); o=np.roll(o,300,1); rgb=o[...,:3].astype('f4'); o[...,:3]=np.clip(rgb*np.array([2.2,1.3,.8])+np.array([16,6,2]),0,255)
O=ctx.texture((1536,1024),4,o.tobytes()); O.filter=(moderngl.NEAREST,)*2
def shot(name,k,turn=0,edge=None):
    c=norm((0,-.1,-1)); f=norm(c+turn*np.cross(c,(0,1,0))); m=matrix(f)
    a=target(); draw('fundo.fsh',m,{'MapN':512.},{'Map':M},a); b=target(); draw('fundo.fsh',m,{'MapN':512.},{'Map':M},b)
    reach=min(1.45,math.atan(7/max(abs(k),.01)))if k>0 else 3.2
    p=dict(MapN=512.,OtherN=512.,Live=1.,BodyC=c,BodyGeo=(k,0,.0029,.0078),Throat=(.5,.35),Edge=math.cos(reach) if k>1.5 else -1.5,Time=9.,Axis=c)
    src_=src('minhoca.fsh')
    prog=dict(p); 
    draw2(m,prog,{'Map':M,'Scene':a.color_attachments[0],'Other':O},b)
    save(b,name)
def draw2(m,u,tex,fb):
    p=ctx.program(vertex_shader=src('ceu.vsh'),fragment_shader=src('minhoca.fsh')); fb.use(); ctx.enable(moderngl.BLEND); ctx.blend_func=PRE
    p['SkyMat'].write(m.T.astype('f4').tobytes())
    if 'OtherRot' in p: p['OtherRot'].write(np.eye(3,dtype='f4').tobytes())
    for i,(k,t) in enumerate(tex.items()): t.use(i); p[k]=i
    for k,v in u.items():
        if k in p: p[k]=tuple(v) if hasattr(v,'__len__') else v
    B=[(*norm((.25,.05,-1)),.16),(*norm((-.6,.3,-.8)),.05),(0,0,1,0),(0,0,1,0)]
    C=[(1,.62,.25,-1.),(1,.85,.6,.5),(0,0,0,0),(0,0,0,0)]
    p['Beyond'].write(np.array(B,'f4').tobytes()); p['BeyondCol'].write(np.array(C,'f4').tobytes())
    ctx.vertex_array(p,[(ctx.buffer(cube.tobytes()),'3f','Position')]).render()
shot('wh_a.png',6); shot('wh_b.png',2.2,.2); shot('wh_c.png',.8,.4); shot('wh_d.png',-.6,.4)
