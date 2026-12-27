"""Armas de nave: penduradas pelo topo em (0,0,0), cano para -Z. Uma malha para a direita e a esquerda."""
import sys,json,os,glob,math
from vox import *
def new(n,lo,hi):
    s=Ship('arm_'+n,wear=.45); s.meta['anim']=[]; b=s.bone('base',lo,hi); return s,b,s.meta['anim']
def pylon(b,h=6,z0=-8,z1=12):
    b.box(-2,2,-h,0,z0,z1,'escuro'); b.box(-3,3,-2,0,z0+2,z1-2,'metal'); b.box(-3,3,-h,-h+1,z0-2,z1+2,'metal')
def cannon():
    s,b,an=new('cannon',(-9,-24,-44),(9,0,26)); pylon(b)
    b.box(-6,6,-18,-6,-12,16,'casco'); b.box(-7,7,-16,-9,-6,4,'faixa'); b.box(-5,5,-17,-7,16,22,'escuro'); b.box(-6,6,-19,-17,-10,12,'escuro')
    b.cyl('x',(-15,9),7,6,9,'ouro'); b.cyl('x',(-15,9),3,8,9,'escuro'); b.cyl('x',(-15,9),7,-9,-6,'ouro')
    for z in(-4,0): b.box(-7,7,-13,-12,z,z+2,'escuro')
    g=s.bone('barrel',(-7,-20,-46),(7,-6,-4),'base',(0,-13,-12))
    for sx in(1,-1):
        g.cyl('z',(sx*3,-13),2.4,-34,-10,'metal'); g.cyl('z',(sx*3,-13),3,-42,-34,'escuro'); g.cyl('z',(sx*3,-13),1.2,-43,-39,'brasa')
        for z in(-30,-26,-22): g.cyl('z',(sx*3,-13),3,z,z+2,'escuro')
    g.box(-6,6,-17,-9,-18,-14,'casco'); an.append(dict(b='barrel',a='z',s='fire_r',k=7)); s.meta['mouth']=[0,-13,-44]; return s
def laser():
    s,b,an=new('laser',(-9,-24,-44),(9,0,30)); pylon(b)
    b.cyl('z',(0,-14),7.5,-14,20,'casco',step=(1,1,2)); b.cyl('z',(0,-14),8.4,-10,-6,'detalhe'); b.cyl('z',(0,-14),8.4,14,18,'escuro')
    for z in(-2,3,8): b.cyl('z',(0,-14),8.4,z,z+3,'cobre')
    b.cyl('z',(0,-14),5,20,26,'escuro',step=(1,1,2)); b.cyl('z',(0,-14),3,25,27,'luz')
    b.cyl('z',(0,-14),5,-34,-14,'escuro'); b.cyl('z',(0,-14),6,-20,-16,'ouro'); b.cyl('z',(0,-14),6.4,-40,-32,'metal'); b.cyl('z',(0,-14),4.4,-41,-37,'luz'); b.cut(-3,3,-17,-11,-41,-40)
    b.box(-1,1,-7,-6,-30,-14,'metal'); b.mbox(5,7,-15,-13,-34,-14,'ouro'); s.meta['mouth']=[0,-14,-41]; return s
def tesla():
    s,b,an=new('tesla',(-13,-28,-42),(13,0,24)); pylon(b)
    b.box(-6,6,-20,-6,-4,18,'casco'); b.box(-7,7,-18,-14,0,14,'faixa'); b.box(-5,5,-19,-7,18,21,'escuro')
    b.cyl('z',(0,-13),4,-24,-4,'escuro')
    for i,z in enumerate((-7,-11,-15,-19)): b.cyl('z',(0,-13),7-i*.7,z,z+2,'cobre')
    b.ell((0,-13,-28),(4.6,4.6,4.6),'luz')
    for k in range(3):
        a=math.pi/2+k*2*math.pi/3
        for z in range(-36,-20):
            r=9.5-max(0,(-28-z))*.7; x,y=round(math.cos(a)*r),round(math.sin(a)*r)-13; b.box(x-1,x+1,y-1,y+1,z,z+1,'ouro')
    b.cyl('z',(0,-13),10.5,-21,-19,'ouro'); b.cyl('z',(0,-13),8.5,-21,-19,'cobre'); b.mbox(6,8,-12,-8,2,10,'metal'); s.meta['mouth']=[0,-13,-34]; return s
def rail():
    s,b,an=new('rail',(-9,-26,-60),(9,0,34)); pylon(b,z0=-10,z1=16)
    b.box(-6,6,-21,-6,-10,26,'casco'); b.box(-7,7,-19,-16,-6,20,'detalhe'); b.box(-5,5,-20,-7,26,31,'escuro'); b.box(-3,3,-16,-11,30,32,'luz')
    for z in range(-6,22,7): b.mbox(6,8,-15,-8,z,z+4,'cobre')
    b.box(-4,4,-11,-7,-54,-10,'metal'); b.box(-4,4,-20,-16,-54,-10,'metal'); b.box(-3,3,-8,-7,-56,-10,'escuro'); b.box(-3,3,-20,-19,-56,-10,'escuro')
    b.box(-1,1,-15,-12,-48,-10,'luz')
    for z in(-52,-38,-24): b.box(-5,5,-12,-6,z,z+4,'escuro'); b.box(-5,5,-21,-15,z,z+4,'escuro'); b.mbox(3,5,-15,-12,z,z+4,'ouro')
    b.cut(-1,1,-15,-12,-54,-49); s.meta['mouth']=[0,-14,-56]; an.append(dict(b='base',a='z',s='fire_r',k=6)); return s
def _missile(b,c,r,z0,z1,body='branco',band='vermelha'):
    b.cyl('z',c,r,z0+6,z1,body)
    for i in range(6): b.cyl('z',c,r*(i+1.2)/7,z0+i,z0+i+1,band)
    b.cyl('z',c,r+.05,z0+10,z0+12,'escuro'); b.cyl('z',c,r-.8,z1,z1+2,'escuro'); x,y=c
    for z in range(z1-7,z1+1):
        f=min(4,(z-z1+8)//2+1); b.box(x-int(r)-f,x+int(r)+f,y,y+1,z,z+1,'escuro'); b.box(x,x+1,y-int(r)-f,y+int(r)+f,z,z+1,'escuro')
def missile():
    s,b,an=new('missile',(-16,-26,-34),(16,0,26)); pylon(b,5); b.box(-11,11,-8,-5,-8,12,'casco'); b.mbox(6,10,-10,-8,-6,10,'metal')
    for sx,n in((1,'m0'),(-1,'m1')):
        m=s.bone(n,(sx*8-8,-24,-32),(sx*8+8,-6,24),None,(sx*8,-14,0)); _missile(m,(sx*8,-14),3.2,-28,18)
    s.meta['mouth']=[0,-14,-30]; return s
def swarm():
    s,b,an=new('swarm',(-12,-30,-26),(12,0,24)); pylon(b,5)
    b.box(-10,10,-25,-5,-20,18,'casco'); b.box(-11,11,-24,-6,-22,-18,'escuro'); b.box(-11,11,-24,-6,12,16,'escuro'); b.box(-10,10,-16,-14,-16,12,'faixa'); b.box(-7,7,-22,-8,18,21,'escuro')
    for x in(-6,0,6):
        for y in(-19,-11):
            b.cyl('z',(x,y),2.5,-23,-16,'metal'); b.cut(x-2,x+2,y-2,y+2,-23,-17)
            for i in range(3): b.box(x-1-(i>0),x+1+(i>0),y-1-(i>0),y+1+(i>0),-22+i*2,-20+i*2,'vermelha' if i<2 else 'branco')
    s.meta['mouth']=[0,-15,-24]; return s
def torpedo():
    s,b,an=new('torpedo',(-14,-30,-44),(14,0,40)); pylon(b,5,-12,14); b.box(-6,6,-8,-5,-14,16,'metal')
    m=s.bone('m0',(-14,-30,-42),(14,-2,38),None,(0,-16,0)); c=(0,-16); m.cyl('z',c,8,-24,22,'casco')
    for i in range(12): m.cyl('z',c,8*math.sqrt(1-((12-i)/12.6)**2),-36+i,-35+i,'escuro')
    m.cyl('z',c,8.4,-24,-20,'ouro'); m.cyl('z',c,8.4,-8,-5,'faixa'); m.cyl('z',c,8.4,-2,1,'faixa'); m.cyl('z',c,3,-38,-36,'vermelha')
    for i in range(8): m.cyl('z',c,8-i*.6,22+i,23+i,'escuro')
    m.cyl('z',c,4.5,29,34,'metal'); m.cyl('z',c,3,33,35,'luz')
    for z in range(18,32):
        f=min(13,8+(z-17)//2); m.box(-f,f,-17,-15,z,z+1,'metal'); m.box(-1,1,-16-f,-16+f,z,z+1,'metal')
    s.meta['mouth']=[0,-16,-38]; return s
ALL=dict(cannon=cannon,laser=laser,tesla=tesla,rail=rail,missile=missile,swarm=swarm,torpedo=torpedo)
# ---- onde cada nave leva armas: x, z e osso; a altura sai da propria malha
M=dict(swallow=dict(gun=[(46,4,'wing_r')],pod=[(76,30,'wing_r')]),hawk=dict(gun=[(60,-4,'wing_r')],pod=[(112,44,'tip_r')]),macaw=dict(gun=[(26,-186,'body')],pod=[(80,8,'root_r')]),
 harpy=dict(gun=[(100,-30,'wing_r'),(128,-22,'wing_r')],pod=[(112,56,'wing_r'),(138,56,'wing_r')]),carcara=dict(gun=[(44,2,'wing_r')],pod=[(74,28,'wing_r')]),beija_flor=dict(gun=[(12,-34,'body')]),
 uirapuru=dict(gun=[(40,-84,'body')],pod=[(54,34,'body')]))
F=[(1,0,0,0,0,1),(1,0,0,0,0,-1),(0,0,-1,0,-1,0),(0,0,1,0,-1,0),(-1,0,0,0,-1,0),(1,0,0,0,-1,0)]
import numpy as np
def turn(r):
    a,b,c=[math.radians(v) for v in r]; C,S=math.cos,math.sin
    return np.array([[C(c),-S(c),0],[S(c),C(c),0],[0,0,1]])@np.array([[C(b),0,S(b)],[0,1,0],[-S(b),0,C(b)]])@np.array([[1,0,0],[0,C(a),-S(a)],[0,S(a),C(a)]])
def posed(m):
    T={}
    for b in m['bones']:
        R,t=T[b['parent']] if b['parent'] else (np.eye(3),np.zeros(3)); t=t+R@np.array(b['pivot'],float); R=R@turn(b['rot']); T[b['name']]=(R,t); q=np.array(b['q'],float).reshape(-1,8)
        if len(q):
            d=np.array([F[int(k)%8] for k in q[:,0]],float); o=q[:,1:4]/4; yield b['name'],int(0),o@R.T+t,(o+d[:,:3]*q[:,4:5]+d[:,3:]*q[:,5:6])@R.T+t
def mounts():
    for n,k in M.items():
        p=OUT+n+'.mesh.json'; m=json.load(open(p)); P=list(posed(m)); out={}
        for slot,l in k.items():
            out[slot]=[]
            for x,z,bone in l:
                while x>8:
                  y=min((np.minimum(a,b)[i,1] for nm,_,a,b in P if nm==bone for i in np.nonzero((np.minimum(a,b)[:,0]<=x+1)&(np.maximum(a,b)[:,0]>=x-1)&(np.minimum(a,b)[:,2]<=z+4)&(np.maximum(a,b)[:,2]>=z-4))[0]),default=None)
                  if y is not None: break
                  x-=3
                assert y is not None,(n,slot,x,z); out[slot].append([x,round(float(y),1),z,bone])
        m['meta']['mounts']=out; lo=np.min([np.minimum(a,b).min(0) for _,_,a,b in P],0); hi=np.max([np.maximum(a,b).max(0) for _,_,a,b in P],0)
        m['meta']['span']=round(float(hi[0]-lo[0])/16,1); json.dump(m,open(p,'w'),separators=(',',':')); print(n,out,m['meta']['span'])
if __name__=='__main__':
    for n in (sys.argv[1:] or list(ALL)):
        if n!='mounts': ALL[n]().build(128)
    mounts()
