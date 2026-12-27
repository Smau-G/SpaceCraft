"""mundo.py [world...]: terrain of every world in the "Natural" direction. One recipe per kind of ground; each world has its own forms, not a recolour.
A recipe is a list of variants. python3 mundo.py -> textures, models, blockstates + /tmp/mu_<world>.png"""
from estilo import rock,dune,seeds,dist
from px import *
import math,sys,json
from functools import lru_cache
def mix(a,b,t): A,B=rgb(a),rgb(b); return '#%02X%02X%02X'%tuple(round(A[i]+(B[i]-A[i])*t) for i in range(3))
def ramp(*c,n=6):
    o=[]
    for i in range(n): t=i/(n-1)*(len(c)-1); k=min(len(c)-2,int(t)); o.append(mix(c[k],c[k+1],t-k))
    return o
def hue(R,c,t): return [mix(x,c,t) for x in R]
class N:
    """tiling value noise"""
    def __init__(s,sd,px,py): r=random.Random(sd); s.px,s.py=px,py; s.g=[[r.random() for _ in range(px)] for _ in range(py)]
    def __call__(s,x,y):
        x=x/16*s.px; y=y/16*s.py; i,j=math.floor(x),math.floor(y); u,v=x-i,y-j; u,v=u*u*(3-2*u),v*v*(3-2*v); G=lambda a,b:s.g[b%s.py][a%s.px]
        return (G(i,j)*(1-u)+G(i+1,j)*u)*(1-v)+(G(i,j+1)*(1-u)+G(i+1,j+1)*u)*v
def new(fn):
    im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16): im.putpixel((x,y),rgb(fn(x,y)))
    return im
pk=lambda R,v:R[max(0,min(len(R)-1,round(v)))]
def lay(sd,R,hh=(2,3,4),amp=1.0,wob=1.2,alt=None):
    """stacked beds of uneven thickness, each with a lit upper edge and a broken shadow under it"""
    r=random.Random(sd); n=N(sd,3,2); f=N(sd+9,8,16); B=[]; y=0
    while y<16: h=min(r.choice(hh),16-y); h=h if 16-y-h!=1 else h+1; B+=[(i,h,len(set(B)) ,r.uniform(-1,1)) for i in range(h)]; y+=h
    def fn(x,y):
        q=(y+(n(x,y)-.5)*2*wob)%16; i,h,k,t=B[int(q)%16]; m=(len(R)-1)/2; v=m+t*amp+(1.2 if i==0 else -1.4 if i==h-1 and f(x,y)>.3 else 0)+(f(x,y)-.5)*1.6; return pk(alt if alt and k%3==0 else R,v)
    return new(fn)
def plates(sd,n,R,gap,ax=1,rot=0,crack=.8,vol=.7,var=.5,edge=True):
    """dry plates: flat faces, open joints in another colour, lit rim towards the light"""
    P=seeds(n,sd,ax,math.radians(rot)); r=random.Random(sd); T_=[r.uniform(-var,var) for _ in P]; f=N(sd+3,8,8)
    def fn(x,y):
        D=sorted((dist((x+.5,y+.5),p,ax,math.radians(rot))+(i,) for i,p in enumerate(P)),key=lambda t:t[0]); d,dx,dy,i=D[0]; e=D[1][0]-d
        if e<crack: return pk(gap,(len(gap)-1)*(f(x,y)))
        ux,uy=D[1][1]-dx,D[1][2]-dy; l=math.hypot(ux,uy) or 1; s=(ux*.55+uy*.83)/l
        return pk(R,(len(R)-1)*.5+T_[i]*1.6+(f(x,y)-.5)*vol*2.2+((-1.3 if s<0 else 1.0)*-1 if 0 else (1.2 if s>.2 else -1.1 if s<-.2 else 0))*(edge and e<crack+1.1))
    return new(fn)
def facet(sd,n,R,vol=2.2,ax=1.2,rot=30,crack=.0):
    """ice/crystal: flat facets, each facet one tone by its angle, few bright edges"""
    P=seeds(n,sd,ax,math.radians(rot)); r=random.Random(sd); t=[r.uniform(-1,1) for _ in P]
    def fn(x,y):
        D=sorted((dist((x+.5,y+.5),p,ax,math.radians(rot))+(i,) for i,p in enumerate(P)),key=lambda q:q[0]); d,dx,dy,i=D[0]; e=D[1][0]-d; side=1 if dx*.7-dy*.9>0 else -1
        return pk(R,(len(R)-1)/2+t[i]*vol*.6+side*vol*.35+(1.6 if e<.35 and side>0 else 0))
    return new(fn)
def smooth(sd,R,px=3,py=3,k=1.6,det=.5,warp=0):
    a,b,w=N(sd,px,py),N(sd+1,8,8),N(sd+2,4,4)
    return new(lambda x,y:pk(R,(len(R)-1)*(.5+(a(x+(w(x,y)-.5)*warp,y+(w(y,x)-.5)*warp)-.5)*k)+(b(x,y)-.5)*det*2))
def put(im,sd,pat,R,n,sp=4,flip=True):
    """n copies of small motifs, spread on the torus, never aligned"""
    sd+=OFF; im=im.copy(); r=random.Random(sd); P=seeds(n,sd,1,0); pats=[p.strip('\n').split('\n') for p in pat]; r.shuffle(pats)
    for i,(cx,cy) in enumerate(P):
        p=pats[i%len(pats)]; p=[q[::-1] for q in p] if flip and r.random()<.0 else p
        for j,l in enumerate(p):
            for k,c in enumerate(l):
                if c in R: im.putpixel(((int(cx)+k)%16,(int(cy)+j)%16),rgb(R[c]))
    return im
def cracks(im,sd,R,n=3,L=(7,11),v=False,lit=None):
    im=im.copy(); r=random.Random(sd); P=seeds(n,sd,1,0)
    for (x,y) in P:
        dx=r.choice((-1,1)); dy=r.choice((-1,1)); 
        for i in range(r.randint(*L)):
            X,Y=int(x)%16,int(y)%16; im.putpixel((X,Y),rgb(R[min(len(R)-1,abs(i%4-1))])); 
            if lit and i%3: im.putpixel((X,(Y+1)%16),rgb(lit))
            if r.random()<(.35 if v else .8): x+=dx
            if r.random()<(.9 if v else .45): y+=dy
            if r.random()<.12: dx=-dx
    return im
# ore clusters, drawn by hand: loose groups of uneven size, light from top-left. 0 = shadow pit, a<b<c<d ramp
NUG=['.cb.\ncdba\n.ba0\n..0.','cb.\ndba\n.a0','.bc.b.\nbdcab0\n.aa0a.\n..0...','bc\na0','c.\nba\n.0']
NEE=['...d\n..cb\n.dc0\ncb0.\na0..','d..\ncb.\n.ca\n..b\n..0','.d.c\n.cbb\nacb0\nba0.','cd\nba']
CUB=['.dd.\ndccb\ncbba\n.aa0','dcb\ncba\n.a0','dc\nba','ddc...\ncbadc.\nbaacb0\n.0.a0.']
FLK=['.cdc..\ncbbbc.\n.aabb0\n...00.','ccd\nabb\n.00','.cd\ncba\n.0.','dcc.b.\n.abbca\n..0a0.']
DRP=['.d.\ncdb\ncba\n.a0','d.\ncb\na0','.d\ncb','.dc.\n.bb0\nd.a.\nb0..']
VEI=['cd....\n.bcc..\n..abdc\n....a0','..dc\n.cb.\ndb0.\na0..','cdc\n.ba','.d..\nccb.\n.0bc\n...a']
def oreramp(p,l,m,h): return {'0':p,'a':mix(m,p,.45),'b':m,'c':l,'d':h}
def ore(base,sd,pat,pit,mid,lit,hi,n=6): return put(base,sd,pat,oreramp(pit,lit,mid,hi),n)
def bricks(R,sd,rows=4,off=8,wid=8,joint=None,vol=1):
    f=N(sd,8,8); r=random.Random(sd); h=16//rows; T_={}
    def fn(x,y):
        j=y//h; xx=(x+(off if j%2 else 0))%16; i=xx//wid; a,b=xx%wid,y%h; t=T_.setdefault((i,j),r.uniform(-.8,.8)); m=(len(R)-1)/2
        if b==h-1 or a==wid-1: return joint or pk(R,0+(f(x,y)>.6))
        return pk(R,m+t+(1.3 if b==0 or a==0 else -1.0 if b==h-2 or a==wid-2 else 0)+(f(x,y)-.5)*1.8*vol)
    return new(fn)
def slab_big(R,sd,kind=0):
    """polished: four different cuts, one per rock"""
    f=N(sd,6,6); m=(len(R)-1)/2
    def fn(x,y):
        e=min(x,y,15-x,15-y); n=(f(x,y)-.5)*1.6
        if kind==0: v=m+n+(1.5 if e==0 and (x<=y and x<15-y or y<=x and y<15-x) else -1.8 if e==0 else 0)      # one frame
        elif kind==1:                                                                                        # split in two boards
            a=y%8; v=m+n+(1.4 if a==0 else -1.9 if a==7 else 0)+(-.6 if y>7 else 0)
        elif kind==2:                                                                                        # corner cut
            d=min(x+y,30-x-y,15-x+y,15-y+x); v=m+n+(-1.9 if d==4 else 1.3 if d==5 else -.7 if d<4 else 0)
        else: a,b=x%8,y%8; q=(x//8+y//8)%2; v=m+n+(1.3 if a==0 or b==0 else -1.7 if a==7 or b==7 else 0)+q*.7
        return pk(R,v)
    return new(fn)
W={}; OFF=0
def world(f): W[f.__name__]=f; return f
V4=range(4)
@world
def moon():
    R=[ramp('#5E5E67','#83838A','#A9A8A6'),ramp('#645E62','#89817F','#AEA6A0'),ramp('#58616C','#7D868D','#A2A8AA')]; G=[ramp('#85858D','#A6A6A9','#CAC7C2'),ramp('#8A878B','#ABA5A2','#CDC7BF')]; D=[ramp('#4B4B55','#66666F','#84848A'),ramp('#504A50','#6B6568','#888280')]; BA=[ramp('#25262D','#3A3B43','#56575F'),ramp('#2B262C','#403A3F','#5B5557')]
    o={}
    o['moon_regolith']=[rock(131+i,30,1.5,-20,G,.3,1.35,.85,(3,1)) for i in V4]; o['moon_dark_regolith']=[put(rock(141+i,28,1.5,20,D,.35,1.3,.8,(3,1)),i+3,['c','d','c0'],{'c':'#A8B2C8','d':'#E6EEFF','0':'#3C3C46'},3) for i in V4]
    o['moon_frosted_regolith']=[put(rock(151+i,30,1.5,-20,[hue(q,'#A8C4E0',.22) for q in G],.3,1.2,.8,(3,1)),i+5,['.d.\ndcd\n.d.','dc\ncd','d.\ncb'],{'d':'#EAF6FF','c':'#C2DEF4','b':'#94BADC'},5) for i in V4]
    o['moon_rock']=[rock(41+i,18,2.0,-20,R,.45,1.85,.65,(5,2,1)) for i in V4]
    o['moon_basalt']=[put(rock(161+i,14,1.4,35,BA,.4,1.4,.7,(3,1)),i+1,['00\n.b','0\nb','00.\n00b\n.bb'],{'0':'#17171C','b':'#6A6B74'},6) for i in range(3)]
    o['lunar_glass']=[put(rock(171,26,1.3,10,[ramp('#6A625C','#8E857B','#B0A698')],.3,1.1,.6),3,['.dc.\ndcba\ncba0\n.00.','dc\nb0','.d.\ncba\n.0.'],{'0':'#4A1E08','a':'#A84610','b':'#DD6A18','c':'#F89A38','d':'#FFE0A0'},8)]
    m=o['moon_rock'][1]; o['moon_ilmenite_ore']=[ore(m,31,CUB[:3]+FLK,'#26222E','#4E4364','#7E6C9C','#C8B4E8',6)]
    o['helium3_regolith']=[put(o['moon_regolith'][i],i+20,['.d.\ndcd\n.db','d.\n.c','c\nd'],{'d':'#FFF2A8','c':'#FFFFE4','b':'#D8C47C'},6) for i in range(2)]
    o['moon_ice_ore']=[ore(o['moon_rock'][2+i],40+i,VEI,'#4A5468','#6FA4D0','#A8D4F0','#F0FBFF',6) for i in range(2)]; o['moon_iron_ore']=[ore(o['moon_rock'][0],52,NUG,'#4E4644','#B08468','#DCB49A','#F6DCC8',6)]
    r2=ramp('#4E4F5A','#7C7D84','#ABABAC',n=7); b2=ramp('#1C1D23','#36373F','#585962',n=7)
    o['moon_rock_bricks']=[bricks(r2,5,2,4,16,'#45464F')]; o['moon_basalt_bricks']=[bricks(b2,6,4,8,8,'#15161B')]; o['polished_moon_rock']=[slab_big(r2,7,0)]; o['polished_moon_basalt']=[slab_big(b2,8,1)]
    t=r2[2:]; o['lunar_tear_ore']=[ore(o['moon_basalt'][0],64,DRP,'#0E1220','#3E78C8','#8CC8FF','#FFFFFF',4)]
    return o
@world
def mars():
    R=[ramp('#6B2C22','#90452F','#B86A4A'),ramp('#5F2C2C','#86443B','#AE6850'),ramp('#76381F','#9C5830','#C48050')]; S=ramp('#B05628','#CB6E3C','#E28C58',n=5); BA=[ramp('#2A1418','#42242A','#63403F'),ramp('#33181A','#4C2A2A','#6E4640')]; o={}
    o['mars_sand']=[dune(5+i,S,3,1.15,slope=1,jit=1.1) for i in V4]; o['mars_rock']=[rock(61+i,18,1.6,24,R,.45,1.85,.65,(5,2,1)) for i in V4]
    LR=[ramp('#6E2C1E','#94452C','#B8683E'),ramp('#8A4426','#B0643A','#D48C58'),ramp('#A8653E','#CC9060','#EEC094'),ramp('#562420','#7A362A','#9C5038')]
    def strata(sd,B=((4,1),(2,3),(1,0),(3,2),(3,1),(1,3),(2,0))):   # same beds in every variant, so the stripes run on along the cliff
        n=N(sd,8,16); w=N(sd+7,5,3); Y=[(i,h,k) for h,k in B for i in range(h)]
        def fn(x,y):
            e=0 if x in(0,15) else round((w(x,y)-.5)*1.7); a,h,k=Y[(y+e)%16]; return pk(LR[k],2.4+(n(x,y)-.5)*2.4+(1.1 if a==0 else -1.2 if a==h-1 and h>1 else 0))
        return new(fn)
    o['mars_layered_rock']=[strata(80+i) for i in V4]
    o['mars_basalt']=[rock(91+i,13,1.5,-35,BA,.45,1.5,.7,(3,1)) for i in range(3)]; o['mars_clay']=[plates(95+i,7,ramp('#A8583A','#BE6C48','#D48660',n=5),['#5E2618','#75331F'],1.1,10,.75) for i in range(3)]
    o['mars_dry_ice']=[facet(99+i,11,ramp('#D8B4B0','#EED6D0','#FFF6F2',n=6),1.9,1.3,20) for i in range(3)]
    o['mars_iron_ore']=[ore(o['mars_rock'][1],33,NUG,'#3C1610','#C8602A','#EE9450','#FFD09A',6)]; o['mars_cobalt_ore']=[ore(o['mars_rock'][0],35,NEE+CUB[1:3],'#2A1026','#2F5CC4','#6C9CF0','#D0E8FF',6)]
    o['mars_zinc_ore']=[ore(o['mars_rock'][2],37,NUG[1:]+FLK[1:3],'#3E241C','#7EA890','#B0D8BC','#E8FFF0',6)]
    o['mars_opal_ore']=[put(ore(o['mars_basalt'][0],39,NUG[:3],'#1C0C12','#C8B8CC','#ECE4F0','#FFFFFF',4),41,['x','y','z'],{'x':'#58D8D0','y':'#F088C0','z':'#F8D060'},7)]
    o['perchlorate_crust']=[plates(101+i,9,ramp('#D8B49C','#ECD6C4','#FFF8F0',n=5),['#B05A34','#C87048'],1.2,-15,.7,.6) for i in range(3)]
    o['mars_buried_ice_top']=[o['mars_sand'][0]]; o['mars_buried_ice_side']=[]
    for i in V4:
        ic=facet(110+i,8,ramp('#A88C94','#CCBCC8','#F2ECF4'),1.8); a=o['mars_rock'][(3+i)%4].copy(); n=N(5+i*3,4,4); w=N(40+i,3,3)
        for x in range(16):   # lens edges meet at the same height on both sides, so the vein runs on whatever variant follows
            k=min(1,min(x,15-x)/4); c=8+(n(x,3)-.5)*8*k; h=3.4+((n(x+5,9)-.5)*4.6)*k
            for y in range(16):
                if abs(y-c)<h: a.putpixel((x,y),ic.getpixel((x,y)))
                elif abs(y-c)<h+1: a.putpixel((x,y),rgb('#4A2018' if y>c else '#D09070'))
        o['mars_buried_ice_side'].append(a)
    r2=ramp('#642818','#94482F','#C67A54',n=7); b2=ramp('#1E0E12','#3C2024','#64403E',n=7); s2=ramp('#A85230','#CC7848','#EEA878',n=7)
    o['mars_rock_bricks']=[bricks(r2,9,4,4,8,'#4C1C12')]; o['mars_basalt_bricks']=[bricks(b2,10,2,8,8,'#180A0D')]; o['polished_mars_rock']=[slab_big(r2,11,2)]; o['polished_mars_basalt']=[slab_big(b2,12,3)]
    o['mars_sandstone_side']=[lay(120,s2,(3,4,5),.9,.5)]; o['mars_sandstone_top']=[slab_big(s2,13,0)]; o['mars_sandstone_bottom']=[rock(14,20,1.3,10,[s2],.3,1.1,.6)]; o['cut_mars_sandstone']=[bricks(s2,15,2,0,16,'#9A4828',.7)]
    c=slab_big(s2,16,0).copy()   # carved: two moons over a dune
    for j,l in enumerate('................\n................\n....aa......a...\n...a..a....a.a..\n...a..a.....a...\n....aa..........\n................\n......aaa.......\n...aaa...aaa....\n..a.........aaa.\n................\n.....aaaaa......\n..aaa.....aaaa..\n................\n................'.split('\n')):
        for i,ch in enumerate(l):
            if ch=='a': c.putpixel((i,j),rgb('#8A3E22')); c.putpixel((i,j+1),rgb('#F2B68A')) if c.getpixel((i,j+1))!=rgb('#8A3E22') and l[i]=='a' else 0
    o['chiseled_mars_sandstone']=[c]; return o
@world
def venus():
    R=ramp('#3A2016','#6E4022','#A66C34'); R2=ramp('#33201C','#5E3A28','#90603A'); o={}
    o['venus_rock']=[rock(200+i,15,3.4,4,[R,R2],.42,1.9,.7,(3,1)) for i in V4]
    dk=[ramp('#1C1110','#33201A','#523426')]; o['venus_cracked_rock']=[cracks(rock(210+i,9,1.3,(20,-35,70,-5)[i],dk,.3,1.3,.6),(7,31,52,88)[i],['#FFD070','#F08A28','#C84A14'],(4,3,5,3)[i],((7,12),(9,14),(4,8),(8,13))[i],v=i in(1,3),lit='#5E2412') for i in V4]
    o['polished_venus_rock']=[slab_big(ramp('#4A2A18','#84522A','#BC8246',n=7),16,2)]; o['polished_venus_tessera_rock']=[slab_big(ramp('#5C361E','#945E30','#CC9654',n=7),17,3)]
    o['venus_tessera_rock']=[new(lambda x,y,n=N(220+i,8,8),t=random.Random(220+i):pk(ramp('#54301A','#88542A','#C08A48'),2.5+(n(x,y)-.5)*3+(-2 if (x+y)%8==0 or (x-y)%8==0 else 1.2 if (x+y)%8==1 or (x-y)%8==1 else 0)+(((x+y)//8+(x-y)//8)%2)*.8)) for i in V4]
    o['galena_frost']=[put(rock(230+i,26,1.1,0,[ramp('#7C8290','#A6ACB8','#D4D8E0')],.35,1.2,.8),i+2,CUB[1:3],{'d':'#FFFFFF','c':'#E0E6F0','b':'#A8B0C0','a':'#868EA0','0':'#6A7082'},4) for i in V4]
    o['venus_tungsten_ore']=[ore(o['venus_rock'][1],62,['dc\ncb\ncb\nba\na0','d\nc\nb\n0','cd.\nbcd\nabc\nabb\n.0a','c\nb\na'],'#1C100C','#5C6470','#949CA6','#D8DEE2',6)]
    o['venus_sulfur_ore']=[ore(o['venus_rock'][2],63,NEE,'#3E2410','#D0A81C','#F2D83C','#FFFAB8',6)]
    return o
@world
def europa():
    I=ramp('#9CC2D8','#C8E2EE','#F4FCFF'); o={}
    o['europa_ice']=[cracks(facet(300+i,7,ramp('#B4D4E4','#CFE6F0','#ECF8FC',n=6),1.5,1.9,12),i+4,['#7FAECB','#9CC6DD'],2,(9,14),lit='#F8FFFF') for i in V4]
    o['europa_deep_ice']=[facet(310+i,11,ramp('#2C6498','#4C88BA','#80B4DA'),1.9,1.7,-25) for i in V4]
    o['europa_red_ice']=[cracks(cracks(facet(320+i,8,ramp('#C8A294','#DEC4B8','#F2E4DE',n=6),1.5,1.8,-15),i+2,['#8E4C30','#A8623F'],2,(10,15)),i+30,['#B4785C','#C48E74'],3,(6,10)) for i in V4]
    o['europa_seabed']=[put(rock(350+i,16,1.5,15,[ramp('#141E2C','#26374A','#42586C'),ramp('#1E2228','#343A42','#525A62')],.45,1.6,.7,(3,1)),i+8,['bc\n.b','c','.b.\nbcb'],{'c':'#C89A6C','b':'#8A6248'},4) for i in V4]
    o['europa_deuterium_ore']=[ore(o['europa_ice'][1],66,['.cc.\nc..b\nc..b\n.bb.','cd\nba','.c.\nc.b\n.b.'],'#7090C0','#7A64D8','#A48CF4','#F4ECFF',6)]
    o['europa_salt_ore']=[ore(o['europa_seabed'][0],67,CUB,'#101824','#C08A90','#ECC4C4','#FFF4F0',5)]
    return o
@world
def asteroid_belt():
    R=[ramp('#4A423D','#6E645A','#968A7A'),ramp('#4E4440','#766660','#9E8C80')]; o={}
    o['asteroid_rock']=[put(rock(400+i,26,1.15,30,R,.4,1.5,.8,(3,1)),i+11,['cd\nbc','.c.\ncdb\n.b.'],{'d':'#D8CCB4','c':'#B6A88E','b':'#5A5048'},4) for i in V4]
    o['asteroid_carbon_rock']=[put(rock(410+i,16,1.3,-20,[ramp('#141212','#252121','#3E3836')],.4,1.4,.6),i+2,['c','d','c'],{'c':'#8A8480','d':'#E8E4DC'},6) for i in V4]
    M_=ramp('#5C5E62','#8E9196','#C6C9CC'); o['asteroid_metal']=[new(lambda x,y,n=N(420+i,8,8),a=N(424+i,2,2):pk(M_,2.5+(n(x,y)-.5)*1.2+(2.1 if (x+2*y+i*3)%16 in(0,1) or (2*x-y)%16==3 else -1.7 if (x+2*y+i*3)%16 in(2,) or (2*x-y)%16==4 or (x-3*y+i)%16==7 else 0)+(a(x,y)-.5)*1.4)) for i in range(3)]
    b=o['asteroid_rock']; ob=[rock(430+i,24,1.15,30,R,.4,1.5,.8,(3,1)) for i in range(5)]
    o['asteroid_nickel_ore']=[ore(ob[0],71,NUG,'#2C2622','#A8A070','#D4CE9C','#FFFCDC',6)]; o['asteroid_platinum_ore']=[ore(ob[1],72,DRP,'#2C2624','#A6B2BC','#DCE6EC','#FFFFFF',6)]
    o['asteroid_iridium_ore']=[put(ore(ob[2],73,FLK,'#241E2A','#7C86AC','#AEB8DC','#F4F0FF',5),9,['x','y','z'],{'x':'#C8A0E8','y':'#90E0D8','z':'#F8D8A0'},6)]
    o['asteroid_ice_ore']=[ore(ob[3],74,VEI,'#342E2C','#8A9CA4','#BACAD0','#ECF4F6',7)]; o['asteroid_zinc_ore']=[ore(ob[4],75,NUG[1:]+FLK[1:3],'#2E2A26','#78A48C','#A8D4B6','#E4FFEC',6)]
    return o
@world
def mercury():
    o={}; R=[ramp('#2E2420','#524239','#7E6656'),ramp('#322826','#574640','#846E62')]
    o['mercury_dust']=[put(dune(500+i,ramp('#5C4838','#76604C','#947A62',n=5),2,1.0,slope=-2,jit=1.0),i,['c.\n.d','d','c'],{'c':'#B09880','d':'#D8C4A8'},5) for i in V4]
    o['mercury_rock']=[facet(510+i,17,R[i%2],3.0,1.5,-30) for i in V4]
    o['mercury_graphite_rock']=[new(lambda x,y,s=[[random.Random(j*31+i*7+k).random() for k in range(4)] for j in range(16)]:pk(ramp('#121110','#23211F','#3C3936','#8A8680',n=7),1.6+(s[y][x//4]-.5)*3+(3.2 if s[y][(x+2)//4%4]>.82 and x%4<3 else 0))) for i in V4]
    H=ramp('#7CA4C4','#A4C6E0','#D4EAF6'); o['mercury_hollow_stone']=[put(smooth(520+i,H,4,4,1.2,.5),i+6,['.00.\n0110\n0110\n.dd.','00\n11\n.d','0\nd'],{'0':'#4A6C8C','1':'#30485E','d':'#EEFAFF'},7) for i in V4]
    o['mercury_sun_glaze']=[facet(530+i,9,ramp('#B8641A','#E6962E','#FAC860','#FFF0B0',n=7),2.6,1.6,40) for i in range(3)]
    q=o['mercury_rock']; o['mercury_chromium_ore']=[ore(q[0],81,CUB,'#1A1412','#7C9CB4','#BCD8EC','#FFFFFF',5)]; o['mercury_graphite_ore']=[ore(q[1],82,['cdc..\nbbbcb\n0a0bb\n..00.','dcb\nabb\n000','cdcb\n0bba\n.000'],'#0C0A0A','#24221F','#4C4844','#A8A49C',6)]
    o['mercury_sulfur_ore']=[ore(q[2],83,NUG[1:],'#1E1410','#C0A44C','#ECDC90','#FFFCD8',7)]; o['mercury_core_iron_ore']=[ore(q[3],84,['.ccb..\nccdcba\nbcbbba\nabbaa0\n.0a00.','.dcb.\ncbbba\nbba00','cb\na0'],'#201612','#8E7468','#C0A496','#F0DCD0',4)]
    return o
@world
def io():
    o={}
    o['io_yellow_sulfur']=[put(rock(600+i,20,1.2,10,[ramp('#C89A20','#E8C63C','#FAEC80'),ramp('#C88C24','#E8B43C','#F8DC74')],.3,1.3,.7,(3,1)),i+3,['.bb.\nb00b\nb0.d\n.dd.','bb\n0d'],{'b':'#B07A18','0':'#8A5410','d':'#FFF8BC'},4) for i in V4]
    o['io_red_sulfur']=[put(rock(610+i,28,1.7,-35,[ramp('#8E2412','#BC3C1C','#DE6634')],.3,1.2,.8),i+3,['d.\n.c','c','dc'],{'d':'#FFC050','c':'#F08A24'},5) for i in V4]
    o['io_sulfur_frost']=[put(rock(620+i,20,2.6,55,[ramp('#D8D8A4','#EEEEC8','#FFFFF4')],.35,1.2,.6),i+4,['..d\n.dc\ndcb\ncb.','d.\ncd\nb.'],{'d':'#FFFFFF','c':'#E4F090','b':'#B4CC54'},4) for i in V4]
    o['io_black_crust']=[plates(630+i,6,ramp('#17110F','#262020','#403634',n=5),['#E86A1C','#B83A12','#FFB040'],1.2,20,.55,1.0,.6) for i in V4]
    R=[ramp('#38301C','#5C5230','#867A4A'),ramp('#40341E','#665434','#907C50')]; o['io_rock']=[cracks(rock(640+i,16,1.6,-15,R,.4,1.7,.7,(2,1)),i+3,['#6E8E38','#8DAF4A'],2,(6,10)) for i in V4]
    q=o['io_rock']; base=[rock(650+i,16,1.6,-15,R,.4,1.7,.7,(2,1)) for i in range(3)]
    o['io_ionite_ore']=[ore(base[0],91,NEE,'#201830','#8850D8','#BC8CFF','#F4E4FF',5)]; o['io_sulfur_ore']=[ore(base[1],92,['d.c.b\n.cbc.\n..ba.\n..0..','d..\n.cb\n..0'],'#2C2410','#C8B018','#ECE040','#FFFFB0',6)]
    o['io_gold_ore']=[ore(base[2],93,['.cd..\nb..c.\nb0.cb\n.bba0','cdc.\n.0.b\n..ba'],'#2A2210','#D09820','#F8CC48','#FFF6B0',6)]
    return o
@world
def titan():
    o={}; o['titan_tholin_sand']=[dune(700+i,ramp('#5A3416','#7A4C22','#9C6A34',n=5),2,1.2,slope=1,jit=.9) for i in V4]
    o['titan_ice_bedrock']=[facet(710+i,10,ramp('#8A7450','#B49C74','#DCCBA4','#C8E0E4',n=7),2.4,1.3,15) for i in V4]
    o['titan_cobble_ice']=[rock(720+i,9,1.2,0,[ramp('#7A4A20','#C09866','#ECDCB8'),ramp('#7A4E28','#A8B0A4','#DCECE8')],.75,2.1,.4,(3,1)) for i in V4]
    o['titan_shore_mud']=[put(rock(730+i,16,1.8,8,[ramp('#0E0A08','#1C1410','#2E2620'),ramp('#0C0E0E','#162022','#28383A')],.35,1.3,.6,(2,1)),i+4,['.ccd.\nc...c\nb...c\n.bbb.','.cd.\nc...\n.b..','cd'],{'b':'#24474C','c':'#3E7A80','d':'#86C0C2'},4) for i in V4]
    o['titan_tholin_seam']=[lay(740+i,ramp('#4A1E0A','#863C10','#C46A1E','#F0A848',n=7),(4,5,6),1.0,2.2) for i in range(2)]; o['titan_salt_ore']=[ore(o['titan_ice_bedrock'][0],95,CUB,'#6A5434','#D0C8C0','#F0ECE8','#FFFFFF',5)]
    return o
@world
def pluto():
    o={}; o['pluto_glacier_ice']=[facet(800+i,6,ramp('#E2CFB6','#EFE2D0','#FCF6EC',n=6),1.3,2.2,18) for i in V4]
    o['pluto_water_ice']=[facet(810+i,8,ramp('#6C7888','#94A2B2','#C4D0DC'),2.4,1.3,40) for i in V4]
    o['pluto_blade_ice']=[new(lambda x,y,s=[random.Random(i*50+x).random() for x in range(17)],n=N(820+i,16,4):pk(ramp('#A88C74','#D4BEA4','#F8F0E4'),2.5+(s[x]-.5)*4.6+(n(x,y)-.5)*1.6-(y/15-.5)*1.2)) for i in V4]
    o['pluto_tar_dust']=[rock(830+i,24,1.1,0,[ramp('#3C1C12','#5E3220','#844C34'),ramp('#46241A','#6C402C','#965E44')],.45,1.6,.7,(3,1)) for i in V4]
    o['pluto_nitrogen_ore']=[ore(o['pluto_water_ice'][1],101,['.d.\ndcd\nbdb\n.0.','.d.d\ncdcb\n.bd0\n.0..','d.\ncd\n0.'],'#56647A','#B8C4E8','#E0E8FF','#FFFFFF',5)]; o['pluto_tholin_ore']=[ore(o['pluto_water_ice'][2],102,VEI+FLK[:1],'#3A2018','#7C3E22','#B4683C','#F0B080',6)]
    return o
@world
def ceres():
    o={}; C=[ramp('#2C3536','#465253','#667472'),ramp('#333834','#4E5650','#707A72')]
    o['ceres_clay']=[put(plates(900+i,14,C[0],['#1E2627','#283132'],1.3,10,.5,.9),i,['d','c'],{'c':'#A8BCB8','d':'#F0F8F4'},5) for i in V4]; o['ceres_mudrock']=[lay(910+i,ramp('#3A4644','#586866','#82938E'),(2,3),.9,2.6) for i in V4]
    o['ceres_salt_crust']=[plates(920+i,8,ramp('#CCD6D2','#E6ECE8','#FFFFFF',n=5),['#2FA8A2','#56D0C8'],1.1,0,.7,.7) for i in V4]
    o['ceres_cryolava']=[new(lambda x,y,s=N(930+i,8,1),t=N(934+i,8,3),n=N(938+i,16,8):pk(ramp('#64807C','#8CA6A2','#C0D4CE'),2.5+(s(x,0)-.5)*5+(t(x,y)-.5)*2.6+(n(x,y)-.5))) for i in V4]
    o['ceres_salt_ore']=[ore(o['ceres_mudrock'][0],111,CUB,'#1C2424','#B4C0BC','#E4ECE8','#FFFFFF',5)]; o['ceres_ammonia_clay']=[put(o['ceres_clay'][1],8,['.bcb..\nbcccb.\nbccccb\n.bccb.\n..bb..','.bb.\nbccb\n.bb.'],{'b':'#6E9A74','c':'#94C098'},4)]
    o['ceres_frost_lens']=[ore(o['ceres_mudrock'][2],113,['.cddcc.\ncbbdbbc\nbbdbbba\n.0aaa0.','.cdc.\nbbdba\n.000.'],'#2A3434','#88B8C4','#BCE0E8','#F6FFFF',4)]
    return o
@world
def phobos():
    o={}; R=[ramp('#2C201B','#48372E','#6A5344'),ramp('#30221E','#4E3A32','#72584A')]
    o['phobos_regolith']=[rock(1000+i,30,1.4,-15,[ramp('#40312A','#5C483C','#7E6654'),ramp('#463630','#644E44','#866C5E')],.35,1.3,.85,(3,1)) for i in V4]
    o['phobos_blue_regolith']=[cracks(rock(1010+i,28,1.6,60,[ramp('#4A505C','#666E7C','#88909C')],.35,1.2,.7),i+2,['#8E98A8','#A6B0BE'],3,(5,9),True) for i in V4]
    o['phobos_rock']=[new(lambda x,y,n=N(1020+i,8,8),b=rock(1030+i,14,1.8,-30,R,.4,1.5,.6,(2,1)):None or '#%02X%02X%02X'%tuple(max(0,min(255,v+(-20 if (x+2*y)%16 in(3,10) and n(x,y)>.3 else 16 if (x+2*y)%16 in(4,11) and n(x,y)>.3 else 0))) for v in b.getpixel((x,y))[:3])) for i in V4]
    o['phobos_slab_stone']=[put(smooth(1040+i,ramp('#0C0A0B','#131113','#1C191C',n=4),2,2,.9,.2),i+2,['d','c'],{'d':'#E8EEFF','c':'#6C7690'},2) for i in V4]
    o['phobos_carbon_ore']=[ore(o['phobos_rock'][0],121,NUG+FLK[1:3],'#0A0808','#181517','#34303A','#8C8898',6)]; o['phobos_nickel_ore']=[ore(o['phobos_rock'][1],122,DRP+NUG[3:],'#1C1410','#A89E6C','#D8D09C','#FFFCDC',6)]
    return o
ALIAS={'callisto_iridium_speck_ore':'callisto_iridium_speck','deimos_clay_ore':'deimos_clay_pocket','jupiter_deuterium_ore':'jupiter_deuterium_pocket','jupiter_helium_ore':'jupiter_helium_drizzle','saturn_helium_ore':'saturn_helium_rain','miranda_ice_ore':'miranda_ice_vein','diamond_hail_ore':'diamond_hail_cluster'}
SIDE={'mars_buried_ice':('mars_buried_ice_side','mars_buried_ice_top'),'mars_sandstone':None}
def out(w):
    global OFF
    T=W[w](); OFF=777; T2=W[w](); OFF=0
    for k in T:
        if k.endswith('_ore') and len(T[k])==1: T[k]=T[k]+T2[k]
    T={ALIAS.get(k,k):v for k,v in T.items()}
    J=lambda p,d:(os.makedirs(os.path.dirname(ROOT+p),exist_ok=True),json.dump(d,open(ROOT+p+'.json','w')))
    for k,v in T.items():
        n=[k]+[f'{k}_{i}' for i in range(1,len(v))]
        for a,im in zip(n,v): save(im,'block/'+a)
        if k.startswith(('mars_buried_ice','mars_sandstone')): continue
        for a in n: J('models/block/'+a,{'parent':'minecraft:block/cube_all','textures':{'all':'spacecraft:block/'+a}})
        turn=k.endswith(('regolith','_sand','_dust')) and 'layered' not in k
        J('blockstates/'+k,{'variants':{'':[{'model':'spacecraft:block/'+a} for a in n]}} if k!='mars_layered_rock' else json.load(open(ROOT+'blockstates/mars_layered_rock.json'))); J('models/item/'+k,{'parent':'spacecraft:block/'+k})
    if w=='mars':
        for i in V4: J('models/block/mars_buried_ice'+('' if i==0 else f'_{i}'),{'parent':'minecraft:block/cube_column','textures':{'end':'spacecraft:block/mars_buried_ice_top','side':'spacecraft:block/mars_buried_ice_side'+('' if i==0 else f'_{i}')}})
        J('blockstates/mars_buried_ice',{'variants':{'':[{'model':'spacecraft:block/mars_buried_ice'+('' if i==0 else f'_{i}')} for i in V4]}})
    S=Image.new('RGBA',(9*50,50*((len(T)+8)//9)),(40,40,46,255))
    for i,(k,v) in enumerate(T.items()):
        t=Image.new('RGBA',(48,48)); r=random.Random(i)
        for a in range(3):
            for b in range(3): t.paste(r.choice(v),(a*16,b*16))
        S.paste(t,(i%9*50+1,i//9*50+1))
    S.resize((S.width*4,S.height*4),0).save(f'/tmp/mu_{w}.png'); return list(T)
if __name__=='__main__':
    for w in sys.argv[1:] or W: print(w,len(out(w)))
