from bicho import *
P=dict(a='#33191F',b='#542522',c='#7A3424',d='#A04A2A',e='#C26A3C',f='#DC9560',g='#F0C493',
 m='#3E2A33',n='#5E4244',o='#80605A',p='#A48477',
 r='#8E4634',s='#C98A66',t='#E6B78E',u='#F4D8B2',v='#FDF0D6', x='#4E8C94',y='#86C3BE',
 k='#17101A',w='#FFFFFF',j='#7C4B2A')
R='abcdefg'
m=Model('rust_strider',128,128,P,[R,'mnop','rstuv'])
def plate(c,lv,seed):
    """one rust plate: bright worn lip, calm face, darker rust creeping up from the eaten lower edge in ragged tongues"""
    c.fill(R,lv,seed,dens=.05,ln=(2,4),low=0,rim=False); r=random.Random(seed+9); G=lambda v:R[max(0,min(6,v))]
    T_=[2,2,3,3,2,1,1,2,2,1,1,2,3,2,1,1]
    for k in 'FBRL':
        f=c.faces[k]; o=r.randrange(16)
        for x in range(f.w):
            f.set(x,0,G(lv+2) if (x+seed)%7 else G(lv+1))
            if f.h>=5:
                t=T_[(x+o)%16]*f.h//7+1
                for y in range(f.h-t,f.h): f.set(x,y,G(lv-1))
                if t>2: f.set(x,f.h-2,G(lv-2))
            f.set(x,f.h-1,G(lv-2))
        if f.h>=6 and f.w>=6:   # rivet-like pits with a lit lower lip, and one long scratch
            x=1+r.randrange(f.w-4); f.stamp(x,2,f'{G(lv+1)}{G(lv+1)}{G(lv+1)}'); f.set(x+3,3,G(lv+1))
    t=c.T
    for x in range(t.w): t.set(x,t.h-1,G(lv+2)); t.set(x,0,G(lv-1))
    for y in range(t.h-1): t.set(0,y,G(lv+1))
    return c
# --- trunk: soft hide under three overlapping plates
m.bone('body',(0,3,0),(0,0,0))
b=m.cube('body',(-3,-4,-7),(6,8,14)); b.fill('mnop',1,2,dens=.2,vert=True)
# lower row first (tucked under), then the three big saddle plates
plate(m.cube('body',(-4.5,-1,-7),(9,4,5)),3,14)
plate(m.cube('body',(-4,-1,-2),(8,4,4)),3,15)
plate(m.cube('body',(-4.5,-1,2.5),(9,4,5)),3,16)
plate(m.cube('body',(-5,-6,-8),(10,6,6)),4,11)
plate(m.cube('body',(-4.5,-6.5,-3),(9,6,6)),5,12)
plate(m.cube('body',(-5,-6,2),(10,6,6)),4,13)
m.bone('keel',(0,-4,-8),(12,0,0),'body')
kc=plate(m.cube('keel',(-2,-1,-1),(4,8,2)),4,17)
# --- tail: two little plates
m.bone('tail',(0,-4,8),(-42,0,0),'body'); t=plate(m.cube('tail',(-1.5,-1,-1),(3,3,5)),3,20)
m.bone('tail_tip',(0,.5,4),(-22,0,0),'tail'); t=m.cube('tail_tip',(-1,-.5,0),(2,1,6)); t.fill(R,4,21); t.T.stamp(0,4,'fg\ng_'); t.D.stamp(0,0,'_b\ncb')
# --- neck and head
m.bone('neck',(0,-3,-6),(26,0,0),'body')
nk=m.cube('neck',(-2,-12,-2),(4,14,4)); nk.fill('mnop',2,4,dens=.2,vert=True)
for y in (3,6,9): 
    for f in (nk.F,): f.rect(0,y,4,1,'n')
for i,(y,w) in enumerate(((-4,6),(-7,5),(-10,5))):
    c=plate(m.cube('neck',(-w/2,y,-1.5 if w==5 else -1),(w,4,4)),4 if i%2==0 else 3,30+i)
m.bone('head',(0,-11.5,-.5),(-20,0,0),'neck')
h=m.cube('head',(-3,-4,-4),(6,5,6)); h.fill(R,4,40,dens=.15,low=0,rim=False)
mz=m.cube('head',(-2,-2,-9),(4,3,5)); mz.fill('mnop',2,41,dens=.1,low=0,rim=False)
mz.T.stamp(0,0,'offo\npoop\npoop\npoop\nopop'); mz.F.stamp(0,0,'pppp\nmppm\nonno')
mz.L.stamp(0,0,'ppppo\nooooo\nnnnnm'); mz.R.stamp(0,0,'opppp\nooooo\nmnnnn')
h.F.stamp(0,0,'gffffg\neeffee\nknnnnk\nknnnnk\ndnnnnd')
h.L.stamp(0,0,'''
gfgfff
eeefee
wkkeed
kkkjdd
cddccb'''); h.R.stamp(0,0,'''
fffgfg
eefeee
deekkw
ddjkkk
bccddc''')
h.T.stamp(0,0,'deeeed\neeffee\neffffe\neffgfe\nffggfe\ngfgggf')
# brow visor
bw=plate(m.cube('head',(-3.5,-5,-4.5),(7,2,4)),5,43)
bw.F.stamp(0,0,'ggggggg\nedfffde'); 
m.bone('jaw',(0,1,-3.5),(9,0,0),'head'); j=m.cube('jaw',(-1.5,0,-5),(3,1,6)); j.fill('mnop',1,44,dens=0,rim=False); j.F.stamp(0,0,'nnn')
for n,sx in (('r',-1),('l',1)):   # ear blades
    m.bone('ear_'+n,(sx*3,-3.5,.5),(-30,0,sx*38),'head')
    if sx<0:
        E_=m.cube('ear_'+n,(-1,-5,-.5),(2,5,1)); E_.F.stamp(0,0,'_g\nfg\nce\nbe\nbd'); E_.B.stamp(0,0,'f_\nfe\nee\ned\ndd'); E_.R.stamp(0,0,'_\nf\ne\ne\nd'); E_.L.stamp(0,0,'g\nf\ne\nd\nd'); E_.T.stamp(0,0,'_g')
    else: m.cube('ear_'+n,(-1,-5,-.5),(2,5,1),mirror=True,share=E_)
# --- sail: four webs chained along the spine, each hangs from its own rib; a light yaw makes it belly out
webs=[(5,[9,10,11,12,12]),(5,[13,13,13,13,12]),(5,[12,12,11,11,10]),(4,[9,8,6,4])]
art=['''
.....
.....
....v
...vv
..vuu
.vuyu
vuyxy
uuuyu
uttuu
tttut
tssts
ssrss
rrsrr''','''
vvvv.
vuuvv
uuuuv
uyuuu
yxyuu
uyuut
uuutt
tuuut
ttutt
tttst
stsst
ssrss
rsrrs''','''
.....
vvv..
uuvvv
uyuuv
yxyuu
uyuut
uuutt
tuutt
ttuts
sttts
tssts
srsss
rrsrr''','''
....
....
....
....
vv..
uuv.
uuuv
tuuv
ttuu
stts
tsts
srss
rrsr''']
par='body'; pv=(0,-6.5,-6.5)
for i,(d,hs) in enumerate(webs):
    n='sail_%d'%(i+1); m.bone(n,pv,(0 if i else -4,(-10,9,9,9)[i],0),par)
    H_=[10,14,13,10][i]
    rb=m.cube(n,(-.5,-H_,-.5),(1,H_+1,1))
    for k in 'FBRL':
        f=rb.faces[k]
        for y in range(f.h): f.set(0,y,'gfe'[min(2,y//2)] if y<6 else 'd' if y<f.h-3 else 'c')
    rb.T.set(0,0,'g')
    c=m.cube(n,(0,-13,.0),(0,13,d))
    c.L.stamp(0,0,art[i]); 
    for y in range(13): c.R.a[y]=c.L.a[y][::-1]
    par,pv=n,(0,(0,0,0,0)[i],d)
# --- stick legs with rusty knee caps; every leg caught at another moment of the stride
UU=LL=KK=FF=None
for nm,z,poses in (('front',-5.5,((-13,16),(9,6))),('back',5.5,((14,-20),(-9,-9)))):
    for (n,sx),(a1,a2) in zip((('r',-1),('l',1)),poses):
        b='leg_%s_%s'%(nm,n); k=dict(mirror=sx>0)
        m.bone(b+'_upper',(sx*3,4,z),(a1,0,-sx*2)); m.bone(b+'_lower',(0,10,0),(a2,0,0),b+'_upper')
        u=m.cube(b+'_upper',(-1,-1,-1),(2,11,2),share=UU,**k)
        kn=m.cube(b+'_lower',(-1.5,-1.5,-1.5),(3,3,3),share=KK,**k)
        l=m.cube(b+'_lower',(-1,1,-1),(2,8,2),share=LL,**k)
        m.bone(b+'_foot',(0,9,0),(-a1-a2,0,sx*2),b+'_lower')
        ft=m.cube(b+'_foot',(-1.5,-1,-2),(3,2,4),share=FF,**k)
        if not UU:
            UU,LL,KK,FF=u,l,kn,ft
            for f in 'FBRL':
                q=u.faces[f]
                for y in range(11): q.stamp(0,y,('ed','ee','dd','dd','dc','oc','on','on','on','on','nn')[y])
                q=l.faces[f]
                for y in range(8): q.stamp(0,y,('on','oo','oo','po','oo','on','nn','nm')[y])
            for f in 'FBRL': kn.faces[f].stamp(0,0,'gfg\need\ndcc')
            kn.T.rect(0,0,3,3,'f'); kn.D.rect(0,0,3,3,'c')
            for f in 'RL': ft.faces[f].stamp(0,0,'ddcd\nmbmb')
            ft.F.stamp(0,0,'ede\nmam'); ft.B.stamp(0,0,'cdc\nmbm'); ft.T.rect(0,0,3,4,'e'); ft.T.stamp(0,0,'ddd'); ft.D.rect(0,0,3,4,'a')
# --- saddle: teal blanket with a cream hem, padded leather seat, metal stirrups. Hidden by the code when not saddled
P.update(B='#2F5F6C',C='#24485A',l='#8A5A34',L='#B07A48',q='#5E3A26',Q='#3E2720',z='#A9ABAE',Z='#6B707C')
m.bone('saddle',(0,-6.5,-2.5),(0,0,0),'body')
SB=m.cube('saddle',(-5.5,-.6,-4),(11,1,8))
SB.T.stamp(0,0,'''
uvvvvvvvvvu
vyyxyyyxyyv
vyxBxyxBxyv
vyyxyyyxyyv
vyyxyyyxyyv
vyxBxyxBxyv
vyyxyyyxyyv
uttttttttts''')
for k in 'FB': SB.faces[k].stamp(0,0,'uvvvvvvvvvt')
for k in 'RL': SB.faces[k].stamp(0,0,'tvvvvvvt')
SB.D.rect(0,0,11,8,'C')
FL="""
yyxyyxyy
xyyxyyxy
BxBBxBBx
vuvvuvvu
s_ts_t_s"""
for sx,sh in((-1,None),(1,1)):
    c=m.cube('saddle',(-6 if sx<0 else 5,.4,-4),(1,5,8))
    for k in 'RL': c.faces[k].stamp(0,0,FL)
    for k in 'FB': c.faces[k].stamp(0,0,'y\nx\nB\nv\n.')
SE=m.cube('saddle',(-3,-2.5,-3),(6,2,6)); SE.T.stamp(0,0,'LLLLLl\nLllllq\nLlqqlq\nLlqqlq\nLllllq\nlqqqqq')
for k in 'FBRL': SE.faces[k].stamp(0,0,'LLLLLl\nqqqqqQ')
PO=m.cube('saddle',(-2,-4.5,-4),(4,4,2)); PO.T.stamp(0,0,'LLLl\nLLll')
for k in 'FB': PO.faces[k].stamp(0,0,'LLLl\nLzzl\nlqqq\nqqqQ')
for k in 'RL': PO.faces[k].stamp(0,0,'Ll\nlq\nlq\nqQ')
CA=m.cube('saddle',(-3,-4.5,3),(6,4,1)); CA.T.stamp(0,0,'LLLLLl')
for k in 'FB': CA.faces[k].stamp(0,0,'LLLLLl\nLllllq\nlqqqqq\nqqqqQQ')
for k in 'RL': CA.faces[k].stamp(0,0,'L\nl\nq\nQ')
for sx in(-1,1):
    c=m.cube('saddle',(-7 if sx<0 else 6,1,-1),(1,6,2))
    for k in 'FBRL': c.faces[k].stamp(0,0,'\n'.join(('ll','lq','lq','zz','z_','zZ') if c.faces[k].w==2 else 'llqzzZ'))
m.build().sheet(span=52,cy=3,ground=(186,104,66))
