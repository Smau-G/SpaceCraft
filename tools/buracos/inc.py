from prev import *
DAY='''#version 150
in vec3 dir; out vec4 o; void main(){vec3 d=normalize(dir); o=vec4(mix(vec3(.75,.85,1),vec3(.47,.65,1),smoothstep(0.,.5,d.y))*(d.y<0.?.5:1.),1);}'''
BALL='''#version 150
uniform vec3 C; uniform float R; in vec3 dir; out vec4 o; void main(){float k=acos(dot(normalize(dir),C)); o=vec4(.25,.4,.7,1)*step(k,R);}'''
import prev
_s=prev.src
prev.src=lambda n:{'day':DAY,'ball':BALL}.get(n) or _s(n)
PRE=(moderngl.ONE,moderngl.ONE_MINUS_SRC_ALPHA)
def shot(name,p,rad,pulse=99.):
    m=matrix((0,.45,-1),fov=80); c=norm((.15,.8,-1)); b=target()
    draw('day',m,{},{},b); draw('incursao.fsh',m,dict(SisterC=c,SisterGeo=(1/math.sin(rad),rad,1.,4.),Up=(0.,1.,0.),Progress=p,Time=12.,Pulse=(pulse,1.,0.,1.)),{},b,PRE)
    draw('ball',m,{'C':c,'R':rad},{},b,PRE); save(b,name)
shot('in_a.png',.3,.05); shot('in_b.png',.6,.12); shot('in_c.png',.8,.42,1.); shot('in_d.png',.95,.9,99.)
