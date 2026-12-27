"""Three directions for the terrain blocks. Lesson from vanilla: interlocking shapes must cover the WHOLE tile in one rhythm, never lone marks on an empty field."""
from px import *
import math
def seeds(n,sd,ax,rot):
    """points on the torus, spread by best-candidate in the stretched metric"""
    r=random.Random(sd); P=[]
    for k in range(n):
        best=max(((r.uniform(0,16),r.uniform(0,16)) for _ in range(60)),key=lambda q:min([dist(q,p,ax,rot)[0] for p in P] or [r.random()])); P.append(best)
    return P
def dist(a,b,ax,rot):
    c,s=math.cos(rot),math.sin(rot); B=None
    for ox in(-16,0,16):
        for oy in(-16,0,16):
            dx,dy=a[0]-b[0]+ox,a[1]-b[1]+oy; u,v=dx*c+dy*s,-dx*s+dy*c; d=math.hypot(u/ax,v)
            if B is None or d<B[0]: B=(d,dx,dy)
    return B
def rock(sd,n,ax,rot,ramps,crack=.55,vol=1.5,var=.7,mix=(1,)):
    """interlocked stones. ramps: one or more dark->light palettes of equal length; each stone takes one"""
    r=random.Random(sd*7+1); P=seeds(n,sd,ax,math.radians(rot)); ro=math.radians(rot); L=len(ramps[0])
    tone=[r.uniform(-var,var) for _ in P]; pal=[r.choices(range(len(ramps)),mix if len(mix)==len(ramps) else [1]*len(ramps))[0] for _ in P]; im=Image.new('RGBA',(16,16)); R=math.sqrt(256/n/math.pi/ax)
    for y in range(16):
        for x in range(16):
            D=sorted((dist((x+.5,y+.5),p,ax,ro)+(i,) for i,p in enumerate(P)),key=lambda t:t[0]); d,dx,dy,i=D[0]; e=D[1][0]-d
            lit=-(dx*.55+dy*.83)/(R*math.sqrt(ax))
            t=(L-1)*.52+tone[i]+vol*max(-1.2,min(1.2,lit))
            if e<crack: t-= 1.6 if lit<.1 else .2
            im.putpixel((x,y),rgb(ramps[pal[i]][max(0,min(L-1,round(t)))]))
    return im
def dune(sd,ramp,k=2,amp=1.2,per=16/3,slope=1,jit=.5):
    """wind ripples covering the tile, broken into short strokes"""
    r=random.Random(sd); im=Image.new('RGBA',(16,16)); L=len(ramp)
    ph=[r.uniform(-jit,jit) for _ in range(16)]; g={}
    for y in range(16):
        x=0
        while x<16:
            l=r.randint(2,4); v=r.choice((-.5,0,0,.5))
            for i in range(l): g[(x+i)%16,y]=v
            x+=l
    for y in range(16):
        for x in range(16):
            w=math.sin(2*math.pi*(k*y+slope*x)/16+1.1*math.sin(2*math.pi*x/16)+ph[y]*.6)
            im.putpixel((x,y),rgb(ramp[max(0,min(L-1,round((L-1)/2+amp*w+g[x,y])))]))
    return im
def cv(*s): return [c.split() for c in s]
A_moon=cv('#66666E #727279 #7E7E84 #8A8A8E #979799 #A6A5A3','#6B6468 #776F72 #837B7C #8F8887 #9C9592 #ABA39D','#5F6873 #6B747E #788089 #868E95 #949BA0 #A4AAAC')
A_rego=cv('#8C8C93 #97979C #A2A2A5 #ADACAD #B8B6B4 #C5C2BD','#8F898C #9A9495 #A59F9E #B0AAA7 #BCB6B0 #C9C3BB')
A_mars=cv('#6B2C22 #7B3527 #8A402E #994C36 #A95B40 #BC7050','#5F2C2C #6E3431 #7E3E37 #8E4A3F #9F5948 #B26C56','#76381F #864427 #96502F #A65E38 #B66E44 #C98456')
B_moon=cv('#3B3C48 #52535F #696A73 #828388 #9C9C9D #B8B6B1 #D0CDC4')
B_rego=cv('#74757F #888991 #9B9CA1 #AEAEB0 #C0BFBD #D2CFC9')
B_mars=cv('#3E1518 #5A2020 #782E27 #964030 #B0573D #CA7650 #E09A6C')
C_moon=cv('#4E4A7E #5D5A8F #6D6A9E #7F7CAE #9390BD #ABA8CC','#574A80 #675A90 #786B9F #8A7DAE #9E92BD #B5AACC','#475084 #555F95 #6570A4 #7782B3 #8C97C1 #A5AECF')
C_rego=cv('#A6A3C8 #B1AED0 #BCB9D7 #C8C5DE #D5D2E5')
C_mars=cv('#7A2140 #8E2A42 #A23643 #B64443 #C95644 #DC6D49','#6C2046 #7E284A #91334C #A5404E #B85050 #CB6455','#8C2C38 #A0373A #B4453B #C8563D #DA6A42 #EA834C')
def ore(im,t,pal): 
    im=im.copy()
    return grid(t.strip('\n'),pal,im)
T_COB_A='''
................
...aa...........
..acab......a...
..0bb0.....ab0..
....0....a.0b...
........acb.0...
.aa.....abb0....
acbb.....00...aa
0bb0..a......acb
.00..acb.....0b0
.....bb0..aa..0.
..a...0..acab...
.ab0......bbb0..
..0...aa...00...
.....0ab0.......
......00........'''
T_COB_B='''
................
...cc...........
..dcb.cc........
..dcbdcba....c..
.0dcbdcba0..dcb.
..acbdcba0..dcb0
..0abacb0...cba0
....0000.c...00.
.cc.....dcb.....
dcb0....dcbcc...
dcbcc...dcbdcb..
acbdcb..acbdcb0.
0abdcb0..abdcba0
.00cba0..0acba0.
....00.....000..
................'''
T_COB_C='''
................
.....dc.........
....dcb....cd...
...dcb0...cdb0..
..dcb0....db0...
..cb0.....b0..c.
..00.........dcb
....cc......dcb0
...dcb.....dcb0.
...cb0...c.cb0..
...00...dcb00...
.dc....dcb0.....
dcb0..dcb0..dc..
cb0...cb0...cb0.
00.....0.....0..
................'''
COB_A={'0':'#3A1A2A','a':'#5E92E8','b':'#2F5CC4','c':'#BFE0FF'}
COB_B={'0':'#1A1030','a':'#17206A','b':'#2743B4','c':'#4F83EE','d':'#C8E6FF'}
COB_C={'0':'#3A1030','b':'#1C3CC8','c':'#2E8CFF','d':'#C9F6FF'}
T_ILM_B='''
................
.dddcc..........
dccbbba...ddc...
0abbaaa0.dccba..
.0aaa00..0bbaa0.
..000.....0000..
.....dddcc......
....dccbbbba....
....0bbbbaaa0...
ddcc.0aaaaa0....
ccbba.00000..ddd
bbaaa0......dccb
0aaa0..ddcc.0bba
.000..dccbba.0aa
......0bbaaa0.00
.......0000.....'''
ILM_A={'0':'#34303E','a':'#8A76AC','b':'#4A3F62','c':'#D8C4F4'}
ILM_B={'0':'#17131F','a':'#231B34','b':'#3E3158','c':'#6F569C','d':'#D9BEFF'}
ILM_C={'0':'#241C44','b':'#6A1FC0','c':'#B45CFF','d':'#FBE2FF'}
flip=lambda t:'\n'.join(l[::-1] for l in t.strip('\n').split('\n'))
def styles(o=0):
    S={}
    S['a']=dict(regolith=rock(31+o,34,1.5,-20,A_rego,.3,1.15,.7,(4,1)),rock=rock(41+o,18,2.0,-20,A_moon,.45,1.75,.6,(5,2,1)),sand=dune(5+o,['#B4582F','#BF6236','#CA6C3E','#D47848','#DF8755'],3,1.1,slope=1,jit=1.1),mrock=rock(61+o,18,1.6,24,A_mars,.45,1.8,.6,(5,2,1)))
    S['b']=dict(regolith=rock(32+o,26,1.25,0,B_rego,.4,1.1,.5),rock=rock(42+o,9,1.45,-8,B_moon,.75,2.0,.6),sand=dune(6+o,['#AC5230','#B95D38','#C56941','#D0774C','#DC8959'],2,1.25,slope=1,jit=.9),mrock=rock(62+o,8,1.7,6,B_mars,.8,2.0,.6))
    S['c']=dict(regolith=dune(9+o,C_rego[0],2,1.1,slope=-1,jit=.9),rock=rock(43+o,14,1.7,40,C_moon,.5,1.75,.6,(4,2,2)),sand=dune(8+o,['#DE6A3E','#E77A42','#EF8B48','#F69C52','#FCB062'],2,1.2,slope=1,jit=.8),mrock=rock(63+o,14,1.7,-40,C_mars,.5,1.75,.6,(4,2,2)))
    for k,(tc,cp,ip) in dict(a=(T_COB_A,COB_A,ILM_A),b=(T_COB_B,COB_B,ILM_B),c=(T_COB_C,COB_C,ILM_C)).items():
        S[k]['cobalt']=ore(S[k]['mrock'],tc,cp); S[k]['ilmenite']=ore(S[k]['rock'],T_ILM_B if k=='b' else flip(tc),ip)
    return S
if __name__=='__main__':
    import sys
    os.makedirs('/tmp/est',exist_ok=True)
    for o in range(4):
        for s,d in styles(o).items():
            for k,im in d.items(): im.save(f'/tmp/est/{s}_{k}_{o}.png')
