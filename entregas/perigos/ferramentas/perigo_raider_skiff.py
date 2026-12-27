from perigo_star_eater import Big
from bicho import *
import random
P=dict(a='#1C1A22',b='#2B2A34',c='#3D3D48',d='#53545F',e='#6E707A',f='#8E9096',g='#B4B4B2',      # dark patched steel
 A='#5F5B56',B='#8A8478',C='#B0AA9D',D='#CFCABD',E='#E6E1D3',F='#F6F1E2',                       # somebody's white hull
 h='#3E1510',i='#64201A',j='#8E3020',k='#B8482C',l='#DB6E40',                                   # red paint
 m='#4E3212',n='#855A1A',o='#BC8428',p='#E6B24A',q='#FBE29A',                                   # brass
 r='#1E2F5A',s='#284A8A',t='#3F7CC4',u='#7FBCE8', O='#F08A2E',Q='#B5561C',
 S='#FFB43C',T='#FFF0C0',U='#C4541A',W='#7A2A10',V='#FF4A3A')
def make():
    m=Big('raider_skiff',512,128,P,['abcdefg','ABCDEF','hijkl','mnopq','rstu'])
    m.g=dict(S='#F0981E',T='#FFE8B0',U='#A83C10',W='#401004',V='#FF4030')
    DK='abcdefg';WH='ABCDEF';RD='hijkl';BR='mnopq'
    def hull(b,fr,sz,rp=DK,lv=3,seed=0,seam=(11,8),stripe=None,rust=True,rivet=True):
        c=m.cube(b,fr,sz); r=random.Random(seed+99); n=len(rp)-1; tone={}
        def px(X,Y,Z,k):
            u,v=(X,Y) if k in 'FB' else (Z,Y) if k in 'LR' else (Z,X); W=c.faces[k].w; 
            pu,pv=(u+seed)//seam[0],(v+seed*3)//seam[1]; b0=lv+(1 if k=='T' else -2 if k=='D' else 0)
            t=tone.setdefault((k in 'TD',pu,pv),r.choice((0,0,0,1,-1)))
            v_=b0+t
            if (u+seed)%seam[0]==0 or (v+seed*3)%seam[1]==0: v_-=1
            elif (u+seed)%seam[0]==1 and k!='D': v_+=0
            if k in 'FBLR' and Y==0: v_=b0+1
            if k in 'FBLR' and Y==c.s[1]-1: v_=b0-1
            return rp[max(0,min(n,v_))]
        c.each(px)
        for k in 'FBLRT':
            f=c.faces[k]
            if rivet and f.w>9 and f.h>6:
                for x in range(2,f.w-1,4):
                    f.sh(x,1,1); f.sh(x,2,-1)
            if stripe and k in 'LRT':
                y=int(f.h*stripe) if k!='T' else None
                if k in 'LR':
                    for x in range(f.w):
                        if (x*7+seed)%13!=0: f.set(x,y,'O'); f.set(x,y+1,'Q')
            if rust and f.w*f.h>80:
                for _ in range(f.w*f.h//130):
                    x,y,L=r.randrange(f.w),r.randrange(f.h-3),r.randint(2,5)
                    for i in range(L): f.sh(x,y+i,-1) if i else f.set(x,y,'j' if rp!=RD else 'c')
        return c
    def patch(c,k,x,y,w,h,rp,seed):
        """a plate riveted over a hole, slightly the wrong colour"""
        f=c.faces[k]
        for j in range(h):
            for i in range(w):
                e=i in(0,w-1) or j in(0,h-1); f.set(x+i,y+j,rp[3 if j==0 or i==0 else 1 if e else 2])
        for i,j in ((1,1),(w-2,1),(1,h-2),(w-2,h-2)): f.set(x+i,y+j,rp[-1])
    # -------- cockpit: the pressure ball of a mining pod, porthole and all
    m.bone('hull',(0,6,0)); H=hull('hull',(-11,-11,-12),(22,20,40),DK,3,1,stripe=None)
    hull('hull',(-8,-15,-6),(16,4,30),RD,2,2,(9,9)); hull('hull',(-7,9,-8),(14,4,30),DK,2,3)
    m.bone('cockpit',(0,-1,-12),(0,0,0),'hull'); C=hull('cockpit',(-9,-9,-11),(18,17,12),BR,2,4,(20,20),rust=False)
    C.F.stamp(0,0,'''
nnnooooppppoooonnn
noooppppqqppppooon
nopppnnnnnnnnpppon
oppnnUUWWWWUUnnppo
opnnUaaaaaaaaUnnpo
opnUaaaaUUaaaaUnpo
ppnWaaaUSSUaaaWnpp
pqnWaaaSTTSaaaWnqp
pqnWaaaSTTSaaaWnqp
ppnWaaaUSSUaaaWnpp
opnUaaaaUUaaaaUnpo
opnnUaaaaaaaaUnnpo
oppnnUUWWWWUUnnppo
nopppnnnnnnnnpppon
noooppppppppppooon
nnnoooooooooooonnn
mmmnnnnnnnnnnnnmmm''')
    # painted beak and teeth under the glass
    m.bone('beak',(0,8,-12),(-9,0,0),'cockpit'); K=hull('beak',(-7,-3,-14),(14,6,16),RD,2,5,(20,20),rust=False)
    for k in 'LR':
        t='................\n.F..F..F..F..F..\nFFFFFFFFFFFFFFFF\nahahahahahahahah\n.F..F..F..F..F..\n................'
        K.faces[k].stamp(0,0,t)
        e='.gggg.\ngaaVag\ngaaaag\n.gggg.'; C.faces[k].stamp(4 if k=='R' else 2,2,e if k=='R' else '\n'.join(q[::-1] for q in e.split('\n')))
    K.F.stamp(0,0,'jkkllllllllkkj\nF..F..FF..F..F\nFFFFFFFFFFFFFF\nahahahahahahah\nF..F..FF..F..F\nhiiijjjjjjiiih')
    # ram: a mast sharpened on an asteroid
    m.bone('ram',(3,1,-13),(4,-5,0),'beak'); hull('ram',(-1.5,-1.5,-20),(3,3,22),DK,4,6,(7,9),rivet=False,rust=False); hull('ram',(-.5,-.5,-29),(1,1,9),DK,6,7,(20,9),rivet=False,rust=False)
    # -------- left: an engine off a rich man's ship, twice too big
    m.bone('pylon_left',(11,0,10),(0,0,4),'hull'); hull('pylon_left',(0,-3,-6),(9,6,14),DK,2,8)
    m.bone('engine_left',(17,-1,10),(0,0,0),'pylon_left'); E=hull('engine_left',(-9,-10,-18),(18,20,38),WH,4,9,(12,10),stripe=.3)
    patch(E,'L',20,9,9,8,DK,1); patch(E,'T',4,6,8,9,RD,2); hull('engine_left',(-7,-8,-22),(14,16,4),DK,3,10,rivet=False).F.stamp(2,2,'''
..aaaaaa..
.abbccbba.
abdabbadba
abadccdaba
acbcppcbca
acbcppcbca
abadccdaba
abdabbadba
.abbccbba.
..aaaaaa..'''); hull('engine_left',(-8,-9,20),(16,18,5),DK,2,11,rivet=False)
    # -------- right: a small tired one, tied on with cable
    m.bone('pylon_right',(-11,2,12),(0,0,-9),'hull'); hull('pylon_right',(-6,-2,-4),(6,4,10),RD,2,12)
    m.bone('engine_right',(-11,1,11),(0,0,0),'pylon_right'); G=hull('engine_right',(-5,-6,-12),(11,12,26),RD,3,13,(10,20)); patch(G,'R',5,3,6,6,WH,3)
    for k in 'LRTD':
        f=G.faces[k]
        for a in (4,18):
            for i in range(12 if k in 'LR' else 11):
                (f.set(a,i,'opqpn'[i%5]) if k in 'LR' else f.set(i,a+1,'opqpn'[i%5]))
    def nozzle(b,par,p,R):
        m.bone(b,p,(0,0,0),par); c=hull(b,(-R,-R,0),(2*R,2*R,6),DK,3,14,rivet=False,rust=False); f=c.B
        for y in range(2*R):
            for x in range(2*R):
                d=max(abs(x-R+.5),abs(y-R+.5)); q=((x-R+.5)**2+(y-R+.5)**2)**.5/R
                f.set(x,y,'f' if d>R-1 else 'b' if q>.95 else 'W' if q>.78 else 'U' if q>.55 else 'S' if q>.28 else 'T')
        for k in 'LRTD':
            g=c.faces[k]
            for x in range(g.w):
                for y in range(g.h):
                    t=(x if k=='L' else g.w-1-x) if k in 'LR' else (g.h-1-y if k=='T' else g.h-1-y)
                    if t%3==2: g.sh(x,y,-1)
        m.bone('flame_'+b.split('_')[1],(0,0,6),(0,0,0),b)
    nozzle('nozzle_left','engine_left',(0,0,25),8); nozzle('nozzle_right','engine_right',(.5,0,14),5)
    # -------- one wing of stolen solar panel, two pieces gone; the other side has only the stumps
    r=random.Random(4); W,HH=44,30; g=[['.']*W for _ in range(HH)]
    for y in range(HH):
        for x in range(W):
            if x+y*.35>47 or (x>25 and 9<y<19 and x<35): continue
            cx,cy=x%11,y%10
            g[y][x]='o' if cx==0 else 'g' if cy==0 else ('t' if (cx+cy)%9==2 else 's' if ((x//11+y//10)%2) else 'r')
    for x,y in ((17,3),(18,4),(18,5),(19,6),(20,6),(7,22),(8,23),(8,24)): g[y][x]='u'
    m.bone('wing_right',(-17,2,4),(0,8,10),'hull'); m.bone('wing_right_s',(0,0,0),(90,0,0),'wing_right'); c=m.cube('wing_right_s',(-44,0,0),(44,30,0)); c.F.stamp(0,0,'\n'.join(''.join(q)[::-1] for q in g))
    hull('wing_right',(-40,-1,-2),(40,3,3),DK,4,15,(13,9),rust=False)
    m.bone('wing_tip',(-40,0,0),(0,0,-34),'wing_right'); hull('wing_tip',(-3,-9,-4),(3,18,12),RD,3,16,(20,20))
    # -------- tail feathers cut from three different ships
    for i,(x,rz,rp,L) in enumerate(((-6,-24,RD,18),(0,0,WH,23),(6,22,DK,17)),1):
        b=f'tail_{i}'; m.bone(b,(x,-12,22),(-38,0,rz),'hull'); hull(b,(-1,-L,-4),(2,L,10),rp,3,20+i,(20,7),rivet=False)
    # -------- cargo claw, cannon, junk on the roof, lamps
    m.bone('cannon',(-7,12,-10),(0,0,0),'hull'); hull('cannon',(-3,-2,-6),(6,5,12),DK,2,30); m.bone('barrel',(0,.5,-6),(0,0,0),'cannon'); c=hull('barrel',(-1.5,-1.5,-14),(3,3,14),BR,2,31,(5,9),rivet=False,rust=False); c.F.stamp(0,0,'pqp\nqaq\npqp')
    m.bone('crate',(-1,-15,8),(0,14,0),'hull'); c=hull('crate',(-5,-6,-5),(10,6,10),BR,2,32,(20,20),rust=False)
    for k in 'FBLR': c.faces[k].rect(0,0,10,1,'p'); c.faces[k].rect(0,5,10,1,'m'); c.faces[k].rect(4,0,2,6,'j'); 
    c.T.rect(4,0,2,10,'k'); c.T.rect(0,4,10,2,'k')
    m.bone('mast',(6,-15,16),(-9,0,8),'hull'); hull('mast',(-.5,-16,-.5),(1,16,1),DK,4,33,(20,4),rivet=False,rust=False)
    m.bone('flag',(0,-15,.5),(0,0,0),'mast'); c=m.cube('flag',(0,0,0),(0,9,15)); c.R.stamp(0,0,'\n'.join(q[::-1] for q in '''
jkkjjkkkjjkkj..
jkkjFFFFFjkkjj.
jkjFFaFaFFjkkj.
jkjFFFFFFFjkk..
jkkjFaFaFjjkkj.
jkkjjFFFjjkkjjj
ijjiijjjiijj.j.
ij.i.jj..ij....
.....j.........'''.strip().split('\n')))
    m.bone('lamp_1',(9,-12,-10),(0,0,0),'hull'); m.bone('lamp_2',(0,-10,0),(0,0,0),'wing_tip')
    for b in ('lamp_1','lamp_2'):
        c=m.cube(b,(-1,-2,-1),(2,2,2)); [f.rect(0,0,2,2,'V') for f in c.faces.values()]
    m.bone('claw',(9,14,14),(0,0,0),'hull'); hull('claw',(-2,-3,-2),(4,4,4),DK,2,40,rivet=False)
    for i in range(3):
        b=f'claw_{i+1}'; m.bone(b,(0,1,0),(0,i*120,0),'claw'); m.bone(b+'_a',(0,0,-1),(38,0,0),b); hull(b+'_a',(-1,0,-1),(2,8,2),BR,2,41,rivet=False,rust=False)
        m.bone(b+'_b',(0,7.5,0),(-74,0,0),b+'_a'); hull(b+'_b',(-1,0,-1),(2,7,2),DK,4,42,rivet=False,rust=False)
    return m
if __name__=='__main__':
    m=make(); m.build().sheet(span=135,cy=4,ground=(60,62,76),views=((0,8),(38,18),(-90,6),(205,26)),night=True)
