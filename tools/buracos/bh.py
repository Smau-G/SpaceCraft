from prev import *
import sys
M=sky(); PRE=(moderngl.ONE,moderngl.ONE_MINUS_SRC_ALPHA)
def shot(name,pos,turn=0,t=30.):
    pos=np.array(pos,float); k=np.linalg.norm(pos); c=-pos/k
    f=norm(c+turn*np.cross(c,(0,1,0))); m=matrix(f)
    a=target(); draw('fundo.fsh',m,{'MapN':512.},{'Map':M},a)
    b=target(); draw('fundo.fsh',m,{'MapN':512.},{'Map':M},b)
    reach=min(1.35,math.atan(26/k))
    draw('buraco_negro.fsh',m,{'MapN':512.,'BodyC':c,'BodyGeo':(k,k-1,.0039*.75,.0078),'RingN':norm((.10,.99,.06)),'Disk':(2.3,11.),'Edge':math.cos(reach),'Time':t,'Live':1.},{'Map':M,'Scene':a.color_attachments[0]},b,PRE)
    save(b,name)
import time
s=time.time()
shot('bh_a.png',(0,1.6,19)); shot('bh_b.png',(22,10,40)); shot('bh_c.png',(3,.5,6.5),.25)
print(time.time()-s)
