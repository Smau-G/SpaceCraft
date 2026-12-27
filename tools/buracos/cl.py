from prev import *
import prev
BALLS='''#version 150
uniform vec3 A,B,L; in vec3 dir; out vec4 o; float h(vec3 c,vec3 d){float b=dot(c,d),k=1.-dot(c-d*b,c-d*b);return k<0.?1e9:b-sqrt(k);}
void main(){vec3 d=normalize(dir);float a=h(A,d),b=h(B,d),t=min(a,b);if(t>1e8)discard;vec3 n=d*t-(a<b?A:B);o=vec4((a<b?vec3(.3,.5,.8):vec3(.8,.85,.95))*(max(dot(n,L),0.)+.03),1);}'''
_s=prev.src; prev.src=lambda n:BALLS if n=='balls' else _s(n)
M=sky(); PRE=(moderngl.ONE,moderngl.ONE_MINUS_SRC_ALPHA)
def gap(p): return 24000*(1-p)**2.6/300
def shot(name,p,ct=0.,z=-1.,dist=7.,t=5.):
    ax=norm((1,.1,.15)); sep=2*(1-.42*ct*ct)+gap(p); m=matrix((0,0,-1)); mid=np.array((0,.1,-dist)); A=mid-ax*sep/2; B=mid+ax*sep/2
    if z>=0: A=B=mid
    b=target(); draw('fundo.fsh',m,{'MapN':512.},{'Map':M},b)
    if z<0: draw('balls',m,dict(A=A,B=B,L=norm((-.2,.5,1))),{},b,PRE)
    draw('choque.fsh',m,dict(A=A,B=B,Stage=(p,ct,z,t)),{},b,PRE); save(b,name+'.png')
N=[('c1',.85),('c2',.94),('c3',1.,.05),('c4',1.,.45),('c5',1.,.8),('c6',1.,1.),('c7',1.,1.,2.),('c8',1.,1.,5.),('c9',1.,1.,8.),('c10',1.,1.,8.9)]
for n in N: shot(*n)
