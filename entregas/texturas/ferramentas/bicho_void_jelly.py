from bicho import *
from ruido import noise
P=dict(a='#1A1444',b='#2C2470',c='#453C9C',d='#6A62C4',e='#9A98E4',f='#CCD0FA',g='#F2F6FF',o='#5A2A8C',p='#9A4ACC',q='#DE8CF0',r='#FFE0FF')
m=Model('void_jelly',256,256,P,['abcdefg','opqr']); m.g=dict(a='#04030E',b='#080618',c='#0E0C2A',d='#17163E',e='#343268',f='#6C72A8',g='#A8B0D8',o='#30164C',p='#6A3094',q='#B468CC',r='#F0C8F4')
R='abcdefg'
def bell(c,ox,oz,top,H):
    """ribs of light run from the crown to the rim, the skin between them darkens towards the middle"""
    def fn(X,Y,Z,k):
        x,z=X+ox+.5,Z+oz+.5; y=Y+top; an=math.atan2(z,x); q=(an/(2*math.pi)*16)%1; n=noise(x/6+5,y/5,z/6)
        t=y/H; v=1.3+t*1.6+(n>.6)-(n<.35)*.6
        if k=='D': return 'opqp'[int(n*9)%4] if math.hypot(x,z)<9 else R[1 if n<.5 else 2]
        if abs(q-.5)<.09+.10*(k=='T'): v+=2
        if y>=H-2: v+=1.4
        if y>=H-1: v=5
        if k=='T' and math.hypot(x,z)<5: return 'q' if n>.45 else 'p'
        return R[max(0,min(6,int(round(v))))]
    return c.each(fn)
m.bone('bell',(0,-16,0))
H=24
for (w,d,y,h) in ((22,22,-4,3),(32,32,-1,7),(40,28,6,9),(28,40,6,9)): bell(m.cube('bell',(-w//2,y,-d//2),(w,h,d)),-w//2,-d//2,y+4,H)
for (w,d) in ((42,24),(24,42)): bell(m.cube('bell',(-w//2,14,-d//2),(w,4,d)),-w//2,-d//2,18,H)
# skirt, hangs in scallops, one bone each side so that it can pulse
for n,rot,pv in (('front',0,(0,17,-20)),('back',180,(0,17,20)),('right',90,(-20,17,0)),('left',-90,(20,17,0))):
    m.bone('skirt_'+n,pv,(0,rot,0),'bell'); s=m.cube('skirt_'+n,(-12,0,0),(24,6,0))
    for x in range(24):
        L=3+round(2.4*abs(math.sin((x+.5)*math.pi/6)))
        for y in range(L): s.F.set(x,y,'g' if y==L-1 else 'e' if y==L-2 else 'd' if x%6 in(2,3) else 'c')
# heart
m.bone('core',(0,18,0),(0,0,0),'bell'); c=m.cube('core',(-5,-3,-5),(10,9,10)); 
def cf(X,Y,Z,k): n=noise(X/2.5,Y/2.5,Z/2.5+3); return 'opqr'[min(3,int(n*4.6))]
c.each(cf)
# frilled arms in the middle: 4 chains of 3; thin tentacles at the rim: 8 chains of 4
AR=[];TE=[]
for i,(x,z,ry) in enumerate(((-3,-3,45),(3,-3,-45),(3,3,45),(-3,3,-45)),1):
    par='core'; pv=(x,5,z)
    for j in range(1,4):
        nm=f'arm_{i}_{j}'; m.bone(nm,pv,(0,ry if j==1 else 0,0),par); par=nm; pv=(0,14,0)
        if i==1:
            w=(9,7,5)[j-1]; a=m.cube(nm,(-w/2,0,0),(w,14,0)); AR.append((a,w))
            for y in range(14):
                k=round(1.2*math.sin(y*.9+j)); 
                for xx in range(w):
                    e=min(xx+(k<0),w-1-xx+(k>0)); 
                    if e==0 and (y+xx)%3==0: continue
                    a.F.set(xx,y,'r' if e==0 else 'q' if e==1 else 'p' if (y+xx)%4 else 'o')
        else: a,w=AR[j-1]; m.cube(nm,(-w/2,0,0),(w,14,0),share=a)
for i in range(8):
    t=math.radians(i*45+22.5); par='bell'; pv=(round(17*math.cos(t)),18,round(17*math.sin(t)))
    for j in range(1,5):
        nm=f'tentacle_{i+1}_{j}'; m.bone(nm,pv,(0,0,0),par); par=nm; pv=(0,9,0)
        if i==0:
            a=m.cube(nm,(-.5,0,-.5),(1,9,1)); TE.append(a)
            for k in 'FBRL':
                for y in range(9): a.faces[k].set(0,y,'g' if (y+j)%5==0 else 'f' if (y+j)%5==1 else 'de'[y%2])
            a.D.set(0,0,'g'); a.T.set(0,0,'d')
        else: m.cube(nm,(-.5,0,-.5),(1,9,1),share=TE[j-1])
if __name__=='__main__': m.build().sheet(100,8,ground=(40,38,50),night=True)
