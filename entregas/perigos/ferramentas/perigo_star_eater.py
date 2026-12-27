from bicho import *
import math
# hide: near black with a violet-blue lean; belly: bruised plum; bone: old ivory; ember baleen; wreck: pale hull
P=dict(a='#07070D',b='#0D0E18',c='#141625',d='#1D2033',e='#2A2E45',f='#3D4360',g='#5B6381',
 i='#1A0F1C',j='#2B1629',k='#432138',l='#653047',m='#8E4A58',
 n='#4B4238',o='#766A57',p='#A5967B',q='#CFC2A3',r='#F0E8CF',
 s='#4A130E',t='#8E2A12',u='#E0641E',v='#FFB44A',w='#FFF0C4',
 S='#DDF4FF',Q='#7FB6E0',
 **{'1':'#50555F','2':'#7C8088','3':'#A9ABAE','4':'#CFCEC9','5':'#E9E7E0','6':'#F08A2E','7':'#B5561C','8':'#FF4A3A','9':'#2F333D'})
class Big(Model):
    def pack(s):
        cs=[c for c in s.cubes() if not c.share]; cs.sort(key=lambda c:(-(c.s[1]+c.s[2]),-(c.s[0]+c.s[2]))); sky=[0]*s.w
        for c in cs:
            w,h,d=c.s; W=2*(w+d); H=h+d
            y,x=min((max(sky[x:x+W]),x) for x in range(0,s.w-W+1)); assert y+H<=s.h,('cheio',c.bone,y+H); c.uv=(x,y); sky[x:x+W]=[y+H]*W
        for c in s.cubes():
            if c.share: c.uv=c.share.uv
        s.used=max(sky)/s.h
m=Big('star_eater',512,256,P,['abcdefg','ijklm','nopqr','stuvw','123456'])
m.g=dict(S='#CFF0FF',Q='#3A6A90',t='#5A1808',u='#D05A18',v='#FFB048',w='#FFE8B8',**{'8':'#FF4030'}); m.g['s']='#1E0704'
HD='abcdefg';PL='ijklm';BO='nopqr'
def noise(seed):
    r=random.Random(seed); g=[[[r.random() for _ in range(24)] for _ in range(24)] for _ in range(24)]
    def f(x,y,z,s):
        x,y,z=x/s,y/s,z/s; X,Y,Z=int(x),int(y),int(z); a,b,c=x-X,y-Y,z-Z; t=0
        for i in(0,1):
            for j in(0,1):
                for k in(0,1): t+=g[(X+i)%24][(Y+j)%24][(Z+k)%24]*(a if i else 1-a)*(b if j else 1-b)*(c if k else 1-c)
        return t
    return f
def hide(c,seed,belly=.72,lv=2,stars=.006,ridge=True):
    """broad quiet facets, long scars, plum belly pleats like a whale's; false stars, few and clustered in size"""
    N=noise(seed); r=random.Random(seed); w,h,d=c.s
    def px(X,Y,Z,k):
        n=N(X,Y*1.6,Z*.55,7); low=Y/max(1,h-1)
        if k=='D' or (k in 'FBLR' and low>belly+.12*(n-.5)):
            v=1+(1 if n>.55 else 0); s=(X if k in 'DFB' else Y)%4
            return PL[max(0,v-1)] if s==0 else PL[min(4,v+(1 if s==1 else 0))]
        v=lv+(1 if k=='T' else 0)-(1 if low>.45 and k!='T' else 0)+(1 if n>.6 else -1 if n<.36 else 0)
        if k in 'FBLR' and Y==0: v=lv+2
        return HD[max(0,min(6,v))]
    c.each(px)
    for k in 'TLR':
        f=c.faces[k]
        for _ in range(int(f.w*f.h*stars)):
            x,y=r.randrange(1,f.w-1),r.randrange(1,max(2,int(f.h*(1 if k=='T' else belly-.1)))-0)
            f.set(x,y,'S' if r.random()<.45 else 'Q')
        for _ in range(2 if f.w*f.h>300 else 0): # healed scars, two tones
            x,y,L=r.randrange(f.w//2),r.randrange(2,max(3,f.h//2)),r.randint(7,13)
            for i in range(L): f.set(x+i,y+i//3,'g' if i%5 else 'f'); f.set(x+i,y+i//3+1,'a')
    return c
def edge(f,where,ch):
    pass
# ------------------------------------------------ body: five blocks that taper, each tucked under the one before
m.bone('body',(0,4,0)); hide(m.cube('body',(-20,-16,-18),(40,32,38)),1)
m.bone('body_top',(0,-16,0),(0,0,0),'body'); hide(m.cube('body_top',(-13,-5,-15),(26,6,34)),2,belly=9,lv=3)
prev='body'; pz=18
for i,(w,h,d,y) in enumerate(((32,26,34,-1),(24,20,32,-1),(16,13,30,-1),(9,8,26,0)),1):
    b=f'segment_{i}'; m.bone(b,(0,y,pz),((-2,3,3,2)[i-1],0,0),prev); hide(m.cube(b,(-w/2,-h/2,-2),(w,h,d)),10+i)
    prev=b; pz=d-4
# spine: tall vertebra blades, bone showing through
VS={}
def blade(b,n,z,h,L,y):
    q=f'{b}_blade_{n}'; m.bone(q,(0,y,z),(-32,0,0),b); k=(h,L); c=m.cube(q,(-1,-h,0),(2,h+3,L),share=VS.get(k))
    if k not in VS:
        VS[k]=c
        for s_ in 'LR':
            f=c.faces[s_]
            for x in range(f.w):
                t=x if s_=='L' else f.w-1-x; top=int((L-1-t)*.9) if t>L//3 else int((L//3-t)*1.2+ (L-L//3)*.55)
                for yy in range(f.h): f.set(x,yy,'.' if yy<max(0,h-3-int((1-abs(t-L*.55)/(L*.62))*h)) else 'nopqr'[max(0,min(4,4-(yy*5)//(f.h)+(0 if (x+yy)%5 else -1)))])
        c.F.rect(0,h-2,2,5,'p'); c.B.rect(0,h-2,2,5,'n')
for b,zs,y in (('body',((-12,9,10),(0,11,12),(13,10,10)),-20),('segment_1',((4,10,10),(17,9,10)),-12),('segment_2',((4,8,8),(16,7,8)),-9),('segment_3',((6,5,7),),-6)):
    for n,(z,h,L) in enumerate(zs,1): blade(b,n,z,h,L,y)
# ------------------------------------------------ head: upper skull and a jaw that hangs open like a drawbridge
m.bone('head',(0,0,-17),(4,0,0),'body')
hide(m.cube('head',(-22,-17,-40),(44,20,42)),21,belly=.93,lv=2,stars=.004)
m.bone('snout',(0,-6,-38),(9,0,0),'head'); hide(m.cube('snout',(-18,-8,-15),(36,15,16)),22,belly=.9,lv=3,stars=.003)
m.bone('crest',(0,-17,-30),(5,0,0),'head'); hide(m.cube('crest',(-11,-5,-2),(22,6,30)),23,belly=9,lv=3)
# eyes: small, milky, blind; three in a row on each side, deep in bone sockets
for s,sx in (('right',-1),('left',1)):
    b='eye_'+s; m.bone(b,(sx*22,-5,-30),(0,0,0),'head')
    c=m.cube(b,(-1,-4,-4),(2,8,20)); 
    for k in 'FBTD': c.faces[k].rect(0,0,c.faces[k].w,c.faces[k].h,'o')
    art='''
..ppqqqpp...........
.pqrrrqqqppp........
pqriiiirqqqpppp.....
pqiaaaaiqriirqpppp..
opiaSQaiqiaaiqriirqp
opiaQQaipiaSipqiiqpo
.opiiiipoppiiopppoo.
..ooooooo..oooo.....'''.strip().split('\n')
    c.L.stamp(0,0,'\n'.join(art)); c.R.stamp(0,0,'\n'.join(q[::-1] for q in art))
m.bone('jaw',(0,5,-4),(24,0,0),'head'); J=hide(m.cube('jaw',(-19,-1,-46),(38,11,46)),24,belly=.25,lv=2,stars=0)
J.T.each if False else None
def gum(c,face):
    f=c.faces[face]; N=noise(33)
    for y in range(f.h):
        for x in range(f.w):
            e=min(x,f.w-1-x,y if face=='T' else y); n=N(x,3,y*.6,6); g=(f.h-1-y) if face=='D' else y
            depth=y/f.h if face=='T' else (f.h-1-y)/f.h # 1 = towards the lips on T row 0
            c_='k' if e<2 else 'j' if n<.42 else 'k' if n<.6 else 'l'
            if abs(x-f.w/2+.5)<4 and (y//3)%2: c_='l'
            f.set(x,y,c_)
gum(J,'T'); H0=[c for c in m.cubes() if c.bone=='head'][0]; gum(H0,'D'); gum([c for c in m.cubes() if c.bone=='snout'][0],'D')
# furnace at the back of the throat: this is what you see when it opens
m.bone('furnace',(0,3,-7),(0,0,0),'head'); c=m.cube('furnace',(-16,-1,0),(32,13,2)); N=noise(44)
for k,f in c.faces.items():
    for y in range(f.h):
        for x in range(f.w):
            q=1-abs(x-f.w/2+.5)/(f.w/2)*.75-abs(y-6)/13+(N(x,y,1,3)-.5)*.8; f.set(x,y,'stuvw'[max(0,min(4,int(q*5.2)))])
# teeth: long needles in front, baleen curtain on the sides with embers caught in it
T=None
def tooth(b,n,x,y,z,L,rx,rz,up=False):
    q=f'{b}_tooth_{n}'; m.bone(q,(x,y,z),(rx+(180 if up else 0),0,rz),b); k=('t',L); c=m.cube(q,(-1.5,0,-1.5),(3,L,3),share=VS.get(k))
    if k not in VS:
        VS[k]=c
        for s_ in 'FBLR':
            f=c.faces[s_]
            for yy in range(L):
                v=min(4,yy*5//L); tone=BO[max(0,min(4,v+(0 if s_ in 'FL' else -1)))]
                for xx in range(3): f.set(xx,yy,tone if xx!=2 else BO[max(0,v-1)])
                if yy>=L-3: f.set(0 if s_ in 'FR' else 2,yy,'.')
                if yy>=L-1: f.set(1,yy,'.') if False else None
        c.T.rect(0,0,3,3,'n')
for i,x in enumerate((-15,-10,-5,0,5,10,15)): tooth('snout',i+1,x,6,-13+abs(x)*.15,(9,13,10,14,10,13,9)[i],8,-x*.5)
for i,x in enumerate((-16,-11.5,-6.5,-2,3,7.5,12,16)): tooth('jaw',i+1,x,1,-44+abs(x)*.12,(10,14,9,12,13,9,14,10)[i],-10,x*.5,True)
for s,sx in (('right',-1),('left',1)):
    b='baleen_'+s; m.bone(b,(sx*17,2,-36),(0,0,sx*6),'head'); c=m.cube(b,(0,0,0),(0,17,32)); r=random.Random(7)
    for x in range(32):
        L=r.randint(9,16)
        if x%4==3: continue
        for y in range(L):
            ch='onmp'[x%4] if False else ('o' if x%4==0 else 'p' if x%4==1 else 'n')
            if y>L-3: ch='o'
            if r.random()<.035: ch=r.choice('uv')
            c.R.set(x,y,ch)
# ------------------------------------------------ wings: ragged sheets, darker than the sky, with finger bones
def wing(W,H,seed,holes):
    r=random.Random(seed); N=noise(seed); rows=[['.']*W for _ in range(H)]; notch=[r.randint(0,5) for _ in range(W)]
    for x in range(W):
        t=x/(W-1); y0=int(t*t*H*.30); y1=int(H-1-t**1.4*H*.36)-(notch[x//3] if x%3!=1 else 0)
        for y in range(y0,y1+1):
            v=2+(1 if N(x,1,y,8)>.58 else -1 if N(x,1,y,8)<.4 else 0); rows[y][x]=HD[v]
            if y<=y0+1: rows[y][x]='f' if y==y0 else 'e'
            if y>=y1-1: rows[y][x]='k' if y==y1 else 'j'
    for a in (.10,.42,.78):
        for x in range(2,W-3):
            y=int(2+x*a*.72+ (x/W)**2*H*.1)
            if y+1<H and rows[y][x]!='.' and rows[y+1][x]!='.': rows[y][x]='g' if x%7 else 'f'; rows[y+1][x]='a'
    for (x,y,w,h) in holes:
        for j in range(h):
            for i in range(w):
                if (i in(0,w-1)) and (j in(0,h-1)): continue
                rows[y+j][x+i]='.'
    for _ in range(W*H//170):
        x,y=r.randrange(W),r.randrange(H)
        if rows[y][x] in 'bcd': rows[y][x]=r.choice('SQQ')
    return [''.join(q) for q in rows]
W1=wing(52,40,51,((30,20,5,3),(18,29,3,4))); W2=wing(44,34,52,((26,17,4,4),))
for s,sx in (('right',-1),('left',1)):
    b='wing_'+s; m.bone(b,(sx*19,0,-10),(0,0,sx*6),'body'); m.bone(b+'_s',(0,0,0),(90,0,0),b)
    c=m.cube(b+'_s',(0 if sx>0 else -52,-0,0),(52,40,0)); c.F.stamp(0,0,'\n'.join(q if sx>0 else q[::-1] for q in W1))
    t='wing_%s_tip'%s; m.bone(t,(sx*50,0,9),(0,sx*-14,sx*14),b); m.bone(t+'_s',(0,0,0),(90,0,0),t)
    c=m.cube(t+'_s',(0 if sx>0 else -44,0,0),(44,34,0)); c.F.stamp(0,0,'\n'.join(q if sx>0 else q[::-1] for q in W2))
    m.bone(b+'_arm',(0,0,1),(0,sx*-5,0),b); c=m.cube(b+'_arm',(0 if sx>0 else -50,-2,-2),(50,5,5)); hide(c,60+sx,belly=.9,lv=3,stars=.01)
    # tail fluke
    b='fluke_'+s; m.bone(b,(sx*2,0,20),(0,sx*24,sx*4),'segment_4'); m.bone(b+'_s',(0,0,0),(90,0,0),b)
    c=m.cube(b+'_s',(0 if sx>0 else -44,0,0),(44,34,0)); c.F.stamp(0,0,'\n'.join(q if sx>0 else q[::-1] for q in W2))
# ------------------------------------------------ what it swallowed and never finished: hulls grown into the hide, one lamp still calling
def hull(c,seed,stripe=False):
    r=random.Random(seed)
    for k,f in c.faces.items():
        b={'T':3,'D':0}.get(k,2)
        for y in range(f.h):
            for x in range(f.w):
                v=b-(1 if (x%8==0 or y%7==0) and f.w>4 else 0)-(1 if y==f.h-1 and k!='T' else 0)+(1 if y==0 else 0)
                f.set(x,y,'12345'[max(0,min(4,v))])
        if f.w>7 and f.h>5:
            for x,y in ((1,1),(f.w-2,1),(1,f.h-2),(f.w-2,f.h-2)): f.set(x,y,'1')
            for _ in range(f.w*f.h//60): # rust runs
                x,y=r.randrange(f.w),r.randrange(f.h-3); f.rect(x,y,1,r.randint(2,4),r.choice('7k'))
        if stripe and k in 'TLR':
            for x in range(f.w):
                if x%9!=4: f.set(x,2,'6'); f.set(x,3,'7')
    return c
m.bone('wreck_a',(9,-18,10),(14,28,17),'body'); hull(m.cube('wreck_a',(-7,-8,-11),(14,14,22)),71,True)
m.bone('wreck_a_fin',(3,-8,6),(-20,0,12),'wreck_a'); hull(m.cube('wreck_a_fin',(-1,-11,-4),(2,13,9)),72)
c=[c for c in m.cubes() if c.bone=='wreck_a'][0]
for k in 'F': c.faces[k].stamp(3,4,'11111111\n19999991\n199Q9991\n19Q99991\n19999991\n11111111')
m.bone('wreck_b',(-11,-13,12),(-8,-40,-24),'segment_1'); hull(m.cube('wreck_b',(-6,-6,-8),(12,9,17)),73)
m.bone('wreck_mast',(-2,-8,-6),(-12,0,-8),'wreck_a'); c=m.cube('wreck_mast',(-.5,-14,-.5),(1,14,1))
for k in 'FBLR': c.faces[k].rect(0,0,1,14,'2'); c.faces[k].set(0,3,'4')
m.bone('lamp',(0,-14,0),(0,0,0),'wreck_mast'); c=m.cube('lamp',(-1.5,-3,-1.5),(3,3,3))
for k in 'FBLRTD': c.faces[k].rect(0,0,3,3,'8')
if __name__=='__main__':
    m.build(); m.sheet(span=240,cy=0,ground=(26,28,40),views=((0,6),(38,20),(90,4),(215,34)),W=430,night=True)
