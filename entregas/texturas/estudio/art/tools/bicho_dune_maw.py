from bicho import *
P=dict(a='#4A2426',b='#74382C',c='#984A32',d='#BA6740',e='#D28354',f='#E6A673',g='#F8D3A2',
 k='#1E0813',l='#43101F',m='#74202D',n='#A83C40',o='#CF6458',p='#EC9A82',
 s='#8A7358',t='#C8B088',u='#EBDCB6',v='#FFF9E4')
R='abcdefg'
m=Model('dune_maw',128,128,P,[R,'klmnop','stuv'])
def per(X,Z,w,d,k): return {'F':X,'L':w+Z,'B':w+d+(w-1-X),'R':2*w+d+(d-1-Z)}[k]
WOB=[0,0,0,1,1,1,1,0,0,-1,-1,-1,0,0,0,0,1,1,0,0]
def rock(c,seed,bands,cracks=True):
    """sandstone: long quiet strata at one height round all four walls, a few wind-eaten pockets, one or two real cracks a wall"""
    w,h,d=c.s; r=random.Random(seed)
    def fn(X,Y,Z,k):
        if k in 'TD': return None
        q=per(X,Z,w,d,k); y=Y+(WOB[((q+seed*3)//2)%20] if 1<Y<h-2 else 0); return bands[max(0,min(h-1,y))]
    c.each(fn)
    for k in 'FBRL':
        f=c.faces[k]
        if h>=7:
            for i in range(f.w//9):   # pocket: shaded roof, lit floor
                x=1+i*9+r.randrange(3); y=2+(i+seed)%3; f.stamp(x,y,('bb.\n.ff','bbb\ncbc\n.ff','.b\nff')[(i+seed)%3])
        if cracks:
            x=f.w//2-3+(seed*4+ord(k))%7; L=h-2 if seed%2 else h-3
            if f.w>12:
                for y in range(L):
                    f.set(x,y,'b' if y in (0,L-1) else 'a'); f.set(x+1,y,'f' if y<h//2 else 'd')
                    if y in (1,3,6): x+=1 if (seed+ord(k))%2 else -1
    t=c.T
    for y in range(t.h):
        for x in range(t.w):
            e=min(x,y,t.w-1-x,t.h-1-y); t.set(x,y,'g' if e==0 else 'f' if e==1 else 'e' if e==2 else 'c')
    c.D.rect(0,0,c.D.w,c.D.h,'b'); return c
def ring(b,w,h,d,seed,bands,ch=3):
    """octagon out of two crossed boxes, so the worm reads round"""
    rock(m.cube(b,(-w//2,-h+1,-d//2+ch),(w,h,d-2*ch)),seed,bands)
    rock(m.cube(b,(-w//2+ch,-h+1,-d//2),(w-2*ch,h,d)),seed,bands)
JAG=[2,2,1,1,0,0,1,2,2,2,1,0,0,0,1,1,2,1,0,0,1,1,2,2,1,0,0]
def crown(b,w,h,d,seed,ch=3):
    """broken lip of the plate: ragged stone teeth standing on the ledge, cut out"""
    def draw(f,o):
        for x in range(f.w):
            j=JAG[(x+seed*5+o)%27]
            for y in range(2-j,2): f.set(x,y,'g' if y==2-j else 'e')
    n=w-2*ch; a=m.cube(b,(-n//2,-h-1,-d//2),(n,2,0)); m.cube(b,(-n//2,-h-1,d//2),(n,2,0),share=a); draw(a.F,0)
    n=d-2*ch; a=m.cube(b,(-w//2,-h-1,-n//2),(0,2,n)); m.cube(b,(w//2,-h-1,-n//2),(0,2,n),share=a); draw(a.R,11)
m.bone('body_1',(0,24,3),(4,0,0));             ring('body_1',22,10,20,1,'feedcedddb'); crown('body_1',22,10,20,1)
m.bone('body_2',(0,-8,0),(9,0,0),'body_1');    ring('body_2',20,8,18,2,'feedcedb'); crown('body_2',20,8,18,2)
m.bone('body_3',(0,-7,0),(13,0,0),'body_2');   ring('body_3',18,7,16,3,'feedceb'); crown('body_3',18,7,16,3)
# scutes along the spine
S=None
for b,y,z,ro in (('body_1',-7,9,-24),('body_2',-6,8,-20),('body_3',-5,7,-16)):
    n='scute_'+b[-1]; m.bone(n,(0,y,z),(ro,0,0),b); c=m.cube(n,(-3,-2,-1),(6,5,3),share=S)
    c2=m.cube(n,(-1.5,-4,0),(3,3,2),share=S2 if S else None)
    if not S:
        S,S2=c,c2; c.fill(R,4,5,dens=.1); c2.fill(R,5,6,dens=.05)
        for f in 'FBRL': c.faces[f].shr(0,4,6,1,-2)
        c.B.stamp(1,1,'c...\ndc..'); 
# head ring: four walls round a real pit
m.bone('head',(0,-8,0),(14,0,0),'body_3')
fw=m.cube('head',(-8,-4,-8),(16,6,3)); bw=m.cube('head',(-8,-4,5),(16,6,3)); lw=m.cube('head',(5,-4,-5),(3,6,10)); rw=m.cube('head',(-8,-4,-5),(3,6,10),mirror=True,share=lw)
for c,sd in ((fw,4),(bw,6),(lw,7)):
    rock(c,sd,'nmedcb',False); 
    for f in c.faces.values():
        if f.k=='T': f.rect(0,0,f.w,f.h,'n'); [f.set(x,y,'o') for x in range(f.w) for y in range(f.h) if (x+y*2)%5==0]
for f in (fw.B,bw.F,lw.R): f.rect(0,0,f.w,6,'m'); [f.set(x,y,'l') for x in range(f.w) for y in range(6) if y>2 or x%4==0]; [f.stamp(x,0,'v\nu\nt') for x in range(1,f.w-1,3)]
nk=m.cube('head',(-7,2,-7),(14,4,14))   # fold of flesh that closes the gap when the head tips
for k in 'FBRL': nk.faces[k].stamp(0,0,'mmmmmmmmmmmmmm\nllnnlllnnlllnn\nmmllmmmllmmmll\nllllllllllllll')
nk.T.rect(0,0,14,14,'l'); nk.D.rect(0,0,14,14,'l')
m.bone('throat',(0,0,0),(0,0,0),'head')
c=m.cube('throat',(-5,0,-5),(10,1,10)); c.T.stamp(0,0,'''
lmmlmmlmml
mllkllkllm
mlkkkkkklm
lkkkkkkkkl
mlkkkkkklm
mkkkkkkkkm
llkkkkkkll
mlkkkkkklm
mllkllkllm
lmmlmmlmml''')
# petals: outside is shell, inside is wet flesh with a pale tooth row. Hinge at the rim.
OUT='''
.ffeegfeeff.
fedddgfdddef
eddddfedddde
eddcdfeddcde
ddccdfedccdd
dcccddddcccd'''
INN='''
nooponnopoon
noopnmmnpoon
noonmmmmnoon
mnonmllmnonm
mnnmmllmmnnm
lmmmllllmmml'''
OUT2='''
.ffgfef.
feefeede
eddfeddd
edcfedcd
ddcfedcd'''
INN2='''
.noppon.
nopnnpon
noonnoon
noonmnon
noonmmon'''
pp=[('petal_1',0,(0,-3.5,-6.5),44),('petal_2',-90,(6.5,-3.5,0),52),('petal_3',180,(0,-3.5,6.5),40),('petal_4',90,(-6.5,-3.5,0),52)]
G=None
for n,yaw,pv,op in pp:
    m.bone(n,pv,(op,yaw,0),'head')
    g=G or [None]*9
    cs=[m.cube(n,(-6,-6,-1.5),(12,7,3),share=g[0])]
    m.bone(n+'_tip',(0,-5.5,0),(-24,0,0),n)
    cs+=[m.cube(n+'_tip',(-4,-6,-1),(8,6,2),share=g[1]),m.cube(n+'_tip',(-1,-10,-1),(2,5,2),share=g[2])]
    for i,(b,x,y) in enumerate(((n,-6,-5),(n,5,-5),(n,-6,-2),(n,5,-2),(n+'_tip',-4,-5),(n+'_tip',3,-5))):
        cs.append(m.cube(b,(x,y,1 if b==n else .5),(1,1,3),share=g[3] or (cs[3] if len(cs)>3 else None)))
    if not G:
        G=cs; A,B,C,T=cs[:4]
        A.F.stamp(0,0,OUT+'\nbccbbccbbccb'); A.B.stamp(0,0,INN+'\nllllllllllll')
        for f in 'RL': A.faces[f].stamp(0,0,'gfo\nfeo\neen\nedn\nddm\ndcm\ncbl' if f=='L' else 'ofg\noef\nnee\nnde\nmdd\nmcd\nlbc')
        A.T.stamp(0,0,'oppoppoppoop\nofeffeffeffo\ngfgfgfgfgfgf'); A.D.rect(0,0,12,3,'b')
        B.F.stamp(0,0,OUT2+'\ncddccddc'); B.B.stamp(0,0,INN2+'\nnnmmmmnn')
        for f in 'RL': B.faces[f].stamp(0,0,'\n'.join(a if f=='R' else a[::-1] for a in ('of','oe','oe','nd','nd','mc')))
        B.T.stamp(0,0,'_oppppo_\n_fgfggf_'); B.D.rect(0,0,8,2,'c')
        for f in 'FBRL': C.faces[f].stamp(0,0,'_v\nuv\nuv\ntu\nst' if f in 'FR' else 'v_\nvu\nvu\nut\nts')
        C.T.stamp(0,0,'vv\nvu'); C.D.rect(0,0,2,2,'t')
        T.R.stamp(0,0,'vut'); T.L.stamp(0,0,'tuv'); T.T.stamp(0,0,'v\nv\nu'); T.D.stamp(0,0,'u\nu\nt'); T.B.set(0,0,'v'); T.F.set(0,0,'t')
m.build().sheet(span=52,cy=6,ground=(186,104,66))
