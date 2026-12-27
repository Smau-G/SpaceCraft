from bicho import *
# carapace: cold iron violet; belly: raw rust; hooks: bone; mouth: ember; sail: petrol film
P=dict(a='#0E0D16',b='#191826',c='#272637',d='#383749',e='#4F4F62',f='#70727F',g='#9DA1A6',h='#D3D3CB',
 i='#2A1418',j='#43201F',k='#653029',l='#8A4633',m='#AF6643',
 n='#6B5C4E',o='#978570',p='#C2B196',q='#E6DAC0',r='#FBF5E2',
 s='#5A1A10',t='#A83C16',u='#F0842A',v='#FFC45C',w='#FFF2C0',
 A='#0C2430',B='#123A48',C='#1C5563',D='#2F7A82',E='#5DB0A8',F='#A9E2CC')
m=Model('hull_ripper',256,128,P,['abcdefgh','ijklm','nopqr','stuvw','ABCDEF'])
m.g=dict(s='#2A0804',t='#8A2A0A',u='#E07820',v='#FFB850',w='#FFE8B0',D='#06191B',E='#14403C',F='#2C6A5C')
AR='abcdefgh';RU='ijklm';BO='nopqr';SA='ABCDEF'
def plate(c,lv,seed,front=True):
    """one shell plate: bright worn lip in front, dark tuck behind, scored lines from old hulls"""
    c.fill(AR,lv,seed,dens=.12,ln=(3,6)); r=random.Random(seed); T=c.T
    for x in range(T.w):
        T.set(x,T.h-1,AR[min(7,lv+3)] if r.random()<.75 else AR[lv+2]); T.set(x,0,AR[max(0,lv-1)])
        if T.h>5 and r.random()<.7: T.set(x,T.h-2,AR[lv+2])
    for k in 'LR':
        f=c.faces[k]
        for x in range(f.w):
            f.set(x,0,AR[min(7,lv+2)]); f.set(x,f.h-1,AR[max(0,lv-2)])
    F_=c.F
    for x in range(F_.w): F_.set(x,0,AR[min(7,lv+4)] if r.random()<.6 else AR[lv+3])
    return c
def scratch(f,x,y,n,dx=1,dy=1,hi='f',lo='c'):
    for i in range(n): f.set(x+i*dx,y+i*dy,hi if i%4!=3 else 'f'); f.set(x+i*dx,y+i*dy+1,lo)
# ---------------------------------------------------------------- body, low and wide, plates overlap like roof tiles
m.bone('body',(0,10,0),(0,0,0))
core=m.cube('body',(-6,-3,-9),(12,7,20)); core.fill(RU,2,3,dens=.2,top=0,bot=-1,low=-1)
# ribs under the belly
for z in range(1,19,3): core.D.rect(1,z,10,1,'l'); core.D.rect(2,z+1,8,1,'i')
for k in 'LR':
    for x in range(2,19,3): core.faces[k].rect(x,3,1,4,'l'); core.faces[k].rect(x+1,4,1,3,'i')
m.bone('plate_1',(0,-3,-8),(9,0,0),'body'); p1=plate(m.cube('plate_1',(-8,-3,-2),(16,4,10)),3,11)
m.bone('plate_2',(0,-4,-1),(5,0,0),'body'); p2=plate(m.cube('plate_2',(-9,-3,-1),(18,4,9)),2,12)
m.bone('plate_3',(0,-3,6),(-4,0,0),'body'); p3=plate(m.cube('plate_3',(-7,-3,-1),(14,4,8)),3,13)
m.bone('plate_4',(0,-1.5,12),(-13,0,0),'body'); p4=plate(m.cube('plate_4',(-4,-2,-1),(8,3,7)),2,14)
# spine keel: one ridge running back, with a hot vent on every plate
for p,n in ((p1,16),(p2,18),(p3,14)):
    T=p.T; c=n//2-1
    for y in range(1,T.h-1): T.set(c,y,'f'); T.set(c+1,y,'d')
    for y in range(2,T.h-2,2):
        T.set(c-1,y,'b'); T.set(c+2,y,'b')
scratch(p1.T,2,2,5); scratch(p2.T,12,1,5,1,1); scratch(p2.T,3,4,3,1,-1); scratch(p3.T,2,2,3)
for p in (p1,p2,p3):
    for k in 'LR':
        f=p.faces[k]
        for x in range(1,f.w-1,3): f.set(x,2,'a'); f.set(x+1,2,'e')
# stolen hull scrap fused to the shell: pale panel with an orange stripe, the only straight lines on it
m.bone('scrap',(4.5,-3.6,4),(4,17,7),'plate_2'); S=m.cube('scrap',(-3,-1,-3),(6,1,6))
P.update({'1':'#8C8E93','2':'#B9BABA','3':'#DEDCD5','4':'#F08A2E','5':'#B5561C','6':'#50555F'}); m.ramps.append('6123')
S.T.stamp(0,0,'222232\n2616_2\n344443\n255552\n261612\n11211_'); 
for k in 'FBLR': S.faces[k].stamp(0,0,'131211')
S.D.rect(0,0,6,6,'6')
# ---------------------------------------------------------------- head: a drill, not a face
m.bone('neck',(0,0,-8),(6,0,0),'body'); N=m.cube('neck',(-4,-3,-5),(8,7,6)); N.fill(RU,1,21,dens=.2)
for k in 'LRT':
    f=N.faces[k]
    for x in range(0,f.w if k!='T' else f.h,2):
        (f.rect(x,0,1,f.h,'k') if k!='T' else f.rect(0,x,f.w,1,'k'))
m.bone('head',(0,.5,-5),(4,0,0),'neck')
hd=m.cube('head',(-6,-6,-5),(12,12,6)); hd.fill(AR,2,22,dens=.14)
hd.F.stamp(0,0,'''
.ffgffffgff.
fdcbbbbbbcdf
fcbiiiiiibce
gbijjjjjjibe
fbijkkkkjibd
ebijkssKjibd
ebijkssKjibd
dbijkkkkjibc
dbijjjjjjibc
dcbiiiiiibcc
ccbbbbbbbbcb
.ccbccccbcb.'''.replace('K','k'))
for k in 'LR': hd.faces[k].stamp(0,0,'ffeedd\needdcc\nddcccb\ndccbcb\ndcbbcb\ncccbcb\nccbbcb\ncbcbbb\nccbbba\nbbbbba\nbbabaa\nabaaaa')
hd.T.stamp(0,0,'''
bbbcddddcbbb
ccddeeeeddcc
cdeeffffeedc
ddefggggfedd
eeffgffgffee
fgghhgghhggf''')
# brow plate leans over the mouth
m.bone('brow',(0,-6,-3),(-16,0,0),'head'); BW=plate(m.cube('brow',(-7,-2,-5),(14,3,7)),3,23)
BW.F.stamp(0,0,'hggfghhhgfgghg\nfeeddeeeeddeef\nccbbccccccbbcc')
scratch(BW.T,3,1,4)
# eyes: three small pits each side, frosted, not on the front
for n,sx in (('r',-1),('l',1)):
    f=hd.faces['R' if sx<0 else 'L']; q=(lambda x:x) if sx>0 else (lambda x:5-x)
    for (x,y) in ((1,3),(3,4),(2,6)):
        f.set(q(x),y,'F'); f.set(q(x),y+1,'D'); f.set(q(x)+(1 if sx>0 else -1),y,'a')
# two rings of teeth that spin against each other
def ring(name,z,R,cnt,L,seed,par,TI):
    m.bone(name,(0,0,z),(0,0,0),par); sh=None
    for i in range(cnt):
        b=f'{name}_{i+1}'; m.bone(b,(0,0,0),(0,0,360/cnt*i),name); j=b+'t'
        m.bone(j,(0,-R,0),(TI,0,0),b)
        c=m.cube(j,(-1,-1,-L),(2,3,L),share=sh)
        if not sh:
            sh=c
            for k in 'LR':
                f=c.faces[k]
                for x in range(f.w):
                    t=x if k=='R' else f.w-1-x # 0 = root on R
                    t=(f.w-1-x) if k=='L' else x
                    for y in range(3): f.set(x,y,'nopqr'[min(4,t*5//f.w+(1 if y==0 else 0))])
                # point: cut the lower corner of the tip
                tip=f.w-1 if k=='R' else 0; f.set(tip,2,'.'); f.set(tip,1,'r')
            for y in range(L): c.T.rect(0,y,2,1,'rqqpoon'[min(6,y*7//L)] if False else 'nopqr'[min(4,y*5//L)])
            for y in range(L): c.D.rect(0,y,2,1,'nnoop'[min(4,y*5//L)])
            c.F.stamp(0,0,'rq\nqr\n..'); c.B.rect(0,0,2,3,'n')
ring('teeth_out',-5,6,8,7,1,'head',14); ring('teeth_in',-5,3.6,6,3,2,'head',10)
m.bone('gullet',(0,0,-5),(0,0,0),'head'); g=m.cube('gullet',(-3,-3,-.5),(6,6,1)); g.F.stamp(0,0,'sttuts\ntuvuut\nuvwwvt\ntvwwvu\ntuuvut\nststts'); 
for k in 'LRTD': g.faces[k].rect(0,0,g.faces[k].w,g.faces[k].h,'t')
# ---------------------------------------------------------------- four grapples: thin arm, thick forearm, pick
UA=FA=PK=TH=None
for n,sz,pz,yaw in (('front',1,-5,-34),('back',-1,7,34)):
    for s,sx in (('right',-1),('left',1)):
        u=f'arm_{n}_{s}'; m.bone(u,(sx*6,0,pz),(0,sx*(-yaw) if True else 0,sx*-24),'body')
        m.bone(u+'_a',(0,0,0),(0,0 if sx>0 else 180,0),u)
        c=m.cube(u+'_a',(0,-1.5,-1.5),(13,3,3),share=UA)
        if not UA:
            UA=c; c.fill(RU,2,31,dens=.25,low=-1)
            for k in 'FBT':
                f=c.faces[k]
                for x in range(1,13,4): f.rect(x,0,1,f.h,'j')
            c.T.stamp(0,0,'mlmmllmmllmll')
        e=u+'_fore'; m.bone(e,(sx*12.5,0,0),(0,0,sx*82),u); m.bone(e+'_a',(0,0,0),(0,0 if sx>0 else 180,0),e)
        c=m.cube(e+'_a',(-1,-2.5,-2.5),(14,5,5),share=FA)
        if not FA:
            FA=plate(c,2,32); FA.T.stamp(0,0,'gfeeffeeefeedd\nfdccdccdccdccb\nedccccdccccdcb\nedcbccccbcccba\ndcbbbcbbbcbbaa')
            for k in 'FB':
                f=FA.faces[k]; f.rect(3,1,1,4,'b'); f.rect(8,1,1,4,'b'); f.rect(4,1,1,3,'e'); f.rect(9,1,1,3,'e')
        w=e+'_pick'; m.bone(w,(sx*13,0,0),(0,0,sx*24),e); m.bone(w+'_a',(0,0,0),(0,0 if sx>0 else 180,0),w)
        c=m.cube(w+'_a',(-1,-1.5,-1),(8,3,2),share=PK)
        if not PK:
            PK=c
            for k in 'FB':
                t='npqqqrr.\nnoppqqrr\n.nooop..'; 
                c.faces[k].stamp(0,0,t if k=='F' else '\n'.join(r[::-1] for r in t.split('\n')))
            c.T.stamp(0,0,'npqqqrr.\noppqqqr.'); c.D.stamp(0,0,'.noopp..\n.nnoop..')
        w2=w+'_tip'; m.bone(w2,(sx*6.5,0,0),(0,0,sx*58),w); m.bone(w2+'_a',(0,0,0),(0,0 if sx>0 else 180,0),w2)
        c=m.cube(w2+'_a',(-1,-1,-.5),(7,2,1),share=TH)
        if not TH:
            TH=c
            for k in 'FB':
                t='pqqqrr.\noppqqrr'; c.faces[k].stamp(0,0,t if k=='F' else '\n'.join(r[::-1] for r in t.split('\n')))
            c.T.stamp(0,0,'pqqqrr.'); c.D.stamp(0,0,'noppqqr')
# ---------------------------------------------------------------- two light sails, folded back, ribs of bone
def sail(): 
    rows=[]
    r=random.Random(5); W,H=38,24
    g=[['.']*W for _ in range(H)]
    for x in range(W):
        top=0; bot=int(23-(x/37)**1.5*13)+(1 if x%6 in(2,3) else 0)-(1 if x%6==5 else 0)
        for y in range(top,min(H,bot+1)):
            d=(y-top)/max(1,bot); v=3-int(d*2.6)+(1 if x%6 in(1,2) else 0)
            g[y][x]=SA[max(0,min(5,v))]
        if bot<H: g[min(H-1,bot)][x]='E' if x%2 else 'D'
    # ribs fan out from the shoulder
    for a in (0,.24,.5,.82):
        for x in range(W):
            y=int(round(x*a*.62));
            if y<H and g[y][x]!='.': g[y][x]='q' if x<12 else 'p' if x<26 else 'o'
            if y+1<H and g[y+1][x] in SA: g[y+1][x]='A'
    # tears
    for x,y in ((27,8),(27,9),(28,9),(28,10),(29,10),(17,17),(17,18),(18,18),(18,19),(9,15),(9,16)):
        if g[y][x]!='.': g[y][x]='.'
    return '\n'.join(''.join(q) for q in g)
SL=sail()
for s,sx in (('right',-1),('left',1)):
    b='sail_'+s; m.bone(b,(sx*5,-5,3),(0,sx*-34,sx*-34),'body')
    m.bone(b+'_a',(0,0,0),(-90,0,0),b)
    c=m.cube(b+'_a',(0 if sx>0 else -38,-24,0),(38,24,0)); t=SL.split('\n')[::-1]
    c.F.stamp(0,0,'\n'.join(q if sx>0 else q[::-1] for q in t))
# ---------------------------------------------------------------- tail: short hose with a hooked anchor
par='body'; piv=(0,1,11); T1=None
for i in range(1,5):
    b=f'tail_{i}'; m.bone(b,piv,((-8,8,10,12)[i-1],0,0),par); q=(4,3,3,2)[i-1]
    c=m.cube(b,(-q/2,-q/2,0),(q,q,8)); c.fill(RU,2,40+i,dens=.2)
    for k in 'LRTD':
        f=c.faces[k]
        for z in range(0,8,2):
            (f.rect(z,0,1,f.h,'j') if k in 'LR' else f.rect(0,z,f.w,1,'j'))
    par=b; piv=(0,0,7.5)
m.bone('anchor',(0,0,7.5),(10,0,0),'tail_4')
for i in range(3):
    b=f'anchor_{i+1}'; m.bone(b,(0,0,0),(0,0,i*120),'anchor'); m.bone(b+'_h',(0,-1,0),(35,0,0),b)
    c=m.cube(b+'_h',(-.5,-1,0),(1,2,6),share=T1)
    if not T1: T1=c; c.L.stamp(0,0,'opqqrr\nnoopq.'); c.R.stamp(0,0,'rrqqpo\n.qpoon'); c.T.stamp(0,0,'r\nr\nq\nq\np\no'); c.D.rect(0,0,1,6,'n'); c.F.rect(0,0,1,2,'o'); c.B.rect(0,0,1,2,'r')
if __name__=='__main__': m.build().sheet(span=62,cy=10,ground=(52,54,66),views=((0,8),(38,22),(90,6),(205,34)),night=True)
