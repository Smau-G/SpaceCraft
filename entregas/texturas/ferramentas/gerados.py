"""gerados.py: the 67 grey base drawings of universo/gerador/texturas-base.json. The game multiplies each by the planet's colour.
Same shapes as the hand-made worlds, 5-6 tones, light from top-left. File names: gen/<id>_<variant>[ _s1].png as the spec asks (block/<id>_<v>.png)."""
from plantas import *
SPEC={t['id']:t for t in json.load(open('/mnt/project-files/universo/gerador/texturas-base.json'))['textures']}
g=lambda *v:['#%02X%02X%02X'%(int(x),)*1 if 0 else '#%02X%02X%02X'%(int(x),int(x),int(x)) for x in v]
Q=ramp('#5A5A5A','#A0A0A0','#F4F4F4',n=8); D3=ramp('#404040','#B8B8B8'); TR=(0,0,0,0)
def norm(im,mean,lo=90):
    """stretch the greys so the visible pixels average `mean` and stay inside lo..255"""
    px_=[im.getpixel((x,y)) for y in range(im.height) for x in range(im.width)]; L=[(p[0]+p[1]+p[2])/3 for p in px_ if p[3]>8]
    if not L: return im
    m=sum(L)/len(L); M=mean*255; k=min((255-M)/max(1,max(L)-m),(M-lo)/max(1,m-min(L)),1.25); o=Image.new('RGBA',im.size)
    for i,p in enumerate(px_):
        if p[3]>8: v=round(max(lo,min(255,M+((p[0]+p[1]+p[2])/3-m)*k))); o.putpixel((i%im.width,i//im.width),(v,v,v,p[3]))
    return o
def ov(sd,pats,n,R=None): return put(Image.new('RGBA',(16,16)),sd,pats,R or dict(zip('0abcde',g(110,150,190,215,238,255))),n)
def mask(fn,val):
    im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            if fn(x,y): im.putpixel((x,y),rgb(pk(Q,val(x,y))))
    return im
def alpha(im,f): 
    im=im.copy()
    for y in range(16):
        for x in range(16): p=im.getpixel((x,y)); im.putpixel((x,y),p[:3]+(f(x,y,p[0]),))
    return im
X={}
def t(f): X['gen_'+f.__name__]=f; return f
ROCK=lambda sd,n=18,ax=1.8,rot=-20,c=.42,v=1.7,va=.6:rock(sd,n,ax,rot,[Q],c,v,va)
@t
def dust(v): return ov_on(rock(5000+v,30,1.6,-10,[Q[2:]],.2,1.0,.6),v,['e','d'],5)
def ov_on(im,sd,p,n,R=None): return put(im,sd,p,R or dict(zip('0abcde',g(96,140,180,215,238,255))),n)
@t
def regolith(v): return rock(5010+v,30,1.5,-20,[Q],.3,1.35,.85)
@t
def sand(v): return dune(5020+v,Q[1:7],3,1.2,slope=1,jit=1.1)
@t
def glass_sand(v): return dune(5030+v,Q[2:7],2,1.0,slope=-1,jit=1.0),ov(5030+v,['.e\ndc\nb.','e.\ndc','.e.\ndcb'],5)
@t
def gravel(v): return rock(5040+v,15,1.2,-15,[Q],.75,2.2,.7)
@t
def metal_scree(v): return rock(5050+v,20,2.8,28,[Q],.5,1.8,.8),ov(5050+v,['..de\n.dc.','de.\nc..'],5)
@t
def ash(v): return tuft(5060+v,14,Q[2:6],1.5,vol=1.4)
@t
def snow(v): return ov_on(tuft(5070+v,7,Q[4:],1.7,vol=1.2),v,['e'],7)
@t
def salt_crust(v): 
    a=plates(5080+v,8,Q[4:],g(250,255),1.1,10,.5,.5,edge=False); return a
@t
def cracked_soil(v): return plates(5090+v,7,Q[2:],g(84,100),1.1,10,.75)
@t
def mud(v): return ov_on(rock(5100+v,11,2.2,5,[Q[1:6]],.3,1.4,.6),v,['.ede\nd...','ed\n.c','.de.\nc..d'],4)
@t
def moss_ground(v):
    top=tuft(5110+v,15,Q,1.0,vol=2.2); s=rock(5115+v,24,1.3,10,[Q],.35,1.4,.6); fr=Image.new('RGBA',(16,16)); r=random.Random(v+3); h=5
    for x in range(16):
        h=max(3,min(6,h+r.choice((-1,0,1,1,-1))))
        for y in range(h): p=top.getpixel((x,y)); fr.putpixel((x,y),tuple(int(q*(.8 if y==h-1 else 1)) for q in p[:3])+(255,))
        s.putpixel((x,h),rgb('#505050'))
    return dict(s0=s,s1=fr,top_s1=top)
@t
def spore_carpet(v):
    s=rock(5120+v,24,1.3,10,[Q],.35,1.4,.6); top=Image.new('RGBA',(16,16)); top.paste(rock(5123+v,20,1,0,[Q[:4]],.4,1.2,.5)); b='.d.\ndec\nbcb'; top=ov_on(top,v+4,[b,'de\ncb','.de.\ndccb\nbbba'],9); fr=Image.new('RGBA',(16,16))
    for x in range(16):
        k=[5,6,6,5,3,4,5,5,4,2,4,6,7,6,4,3][(x+v*5)%16]
        for y in range(k): fr.putpixel((x,y),rgb(pk(Q,6-(y==k-1)*3-(x%3==2)*1.4)))
        s.putpixel((x,k),rgb('#505050'))
    return dict(s0=s,s1=fr,top_s1=top)
def worms(sd,R,k=1.15):
    """labyrinth: threshold of a banded noise, ridges lit on the upper-left side"""
    a=N(sd,5,5); h=lambda x,y:math.sin(a(x,y)*math.pi*2*3.2*k)
    return new(lambda x,y:pk(R,(len(R)-1)*(.5+.36*h(x,y))+(h(x,y)-h(x-1,y-1))*-1.1))
@t
def coral_ground(v): return worms(5130+v,Q[2:]),ov(5130+v,['.e.\ne0e\n.d.','ee\nd0'],4)
@t
def smooth_rock(v): return rock(5140+v,13,2.2,6,[Q[1:7]],.25,1.5,.6)
@t
def layered_rock(v): return lay(5150,Q,(2,3,3),1.3,1.2) if v==0 else lay(5150+v,Q,(2,3),1.3,1.6)
@t
def porous_rock(v): return ov_on(rock(5160+v,16,1.4,10,[Q[2:]],.3,1.3,.5),v,['.00.\n0000\n0000\n.ee.','.0.\n000\n.e.','00\n00\nee'],7,{'0':'#464646','e':'#F0F0F0'})
@t
def deep_rock(v): return rock(5170+v,9,1.5,-20,[Q[:6]],.4,1.9,.6)
@t
def basalt(v): return ov_on(band(5180+v,Q[:7],1,0,[random.Random(v*7+k).uniform(-2,2) for k in range(16)],1.2,1.0,.2,(3,2)),v,['00\n.c','0\nc'],5,{'0':'#383838','c':'#C0C0C0'})
@t
def column_side(v):
    P=[-2.6,1.8,1.4,.6,.2,-2.4,2.2,1.6,.9,.4,-2.6,2,1.2,.6,.1,-.6]; f=N(5190+v,8,8)
    return new(lambda x,y:pk(Q,3.6+P[x]+(f(x,y)-.5)*1.6+(-2 if (y+(x//5)*3+v*2)%8==7 else 1 if (y+(x//5)*3+v*2)%8==0 else 0)))
@t
def column_top(v):
    f=N(5200+v,6,6)
    def fn(x,y):
        a,b=abs(x-7.5),abs(y-7.5); d=max(b*1.12,a*.97+b*.56); return pk(Q,(1 if d>8.3 else 6.2 if d>6.9 and x+y<16 else 4.6 if d>6.9 else 3.4-(d<3.5)*.9)+(f(x,y)-.5)*2)
    return new(fn)
@t
def crystal_rock(v): return ROCK(5210+v),ov(5210+v,['..e..\n.edc.\nedccb\n.dcb.\n..b..','.e.\nedc\ndcb\n.b.','e.\ndc\n.b'],5)
CK=['cde','ed.','.de']
def crk(sd,n,L): 
    im=Image.new('RGBA',(16,16)); return cracks(im,sd,g(255,226,190),n,L)
@t
def glow_rock(v): 
    c=crk(5220+v,3,(8,13)); fr=[]
    for k in(1,.93,.86,.93): fr.append(Image.eval(c.convert('RGB'),lambda q,k=k:int(q*k)).convert('RGBA')); fr[-1].putalpha(c.getchannel('A'))
    return rock(5220+v,11,1.3,15,[Q[:6]],.45,1.6,.6),fr
@t
def glass_rock(v): return alpha(new(lambda x,y:pk(Q,6.6 if (x+y+v*4)%16 in(3,4,5,9) else 5.4 if (x+y+v*4)%16 in(6,10) else 3.6 if min(x,y,15-x,15-y)==0 else 4.4)),lambda x,y,p:230 if min(x,y,15-x,15-y)==0 else 190 if p>215 else 130)
@t
def fulgurite(v): 
    b=lay(5230+v,Q,(2,3),1.2,2.4); f=N(5233+v,3,6); return b,mask(lambda x,y:abs(x-7.5+(f(y,3)-.5)*4)<1.2+f(x,y)*1.6 and f(y,y)>.3,lambda x,y:7-abs(x-7.5)*.5)
@t
def bone_side(v): return band(5240+v,Q[1:],1,0,[(1.6-abs(k-7.5)*.32)+random.Random(k+v*20).uniform(-1.3,1) for k in range(16)],.8,.9,.2,(2,2))
@t
def bone_top(v):
    c=plates(5250,14,g(120,140,160),g(230,245),1,0,1.2,.6); f=N(5251,8,8)
    return new(lambda x,y:'#%02X%02X%02X'%c.getpixel((x,y))[:3] if math.hypot(x-7.5,y-7.5)<5.4 else pk(Q,5.4+(f(x,y)-.5)*2+(.9 if x+y<14 else -.7)))
@t
def ice(v): return alpha(cracks(facet(5260+v,6,Q[3:],1.4,1.8,20),v+3,g(255,240),2,(7,12)),lambda x,y,p:225 if p>240 else 185)
@t
def deep_ice(v): 
    a=facet(5270+v,9,Q[1:],1.8,1.5,-25); return ov_on(a,v,['.e\ne.\n..\n.e','ed\ndb','e\n.\ne'],4)
@t
def glacier_layer(v): return lay(5280+v,Q,(1,3,4,5),1.5,1.6)
@t
def wax(v): return band(5290+v,Q[2:],1,0,[1.6,1,.3,-.5,-1.2,-1.6,.8,1.7,1.1,.4,-.4,-1.3,.5,1.4,.2,-1],1.2,.4,0,(2,3))
def hexg(x,y,s=5.33):
    best=[]
    for j in range(-1,4):
        for i in range(-1,5): cx=i*s+(j%2)*s/2; cy=j*16/3; best.append((math.hypot(x+.5-cx,(y+.5-cy)),i%3,j%3,x+.5-cx,y+.5-cy))
    best.sort(); return best
@t
def hex_comb(v):
    def fn(x,y): b=hexg(x,y); e=b[1][0]-b[0][0]; return pk(Q,6-(b[0][4]>0)*.8 if e<1.4 else 2.6-(b[0][4]+b[0][3])*-.35)
    r=random.Random(v); on={(i,j) for i in range(3) for j in range(3) if r.random()<.42}
    return new(fn),mask(lambda x,y:(lambda b:b[1][0]-b[0][0]>=1.4 and b[0][1:3] in on)(hexg(x,y)),lambda x,y:6.5-hexg(x,y)[0][0]*.7)
@t
def gel(v): return alpha(ov_on(new(lambda x,y:pk(Q,6.8 if min(x,y)==0 else 5.8 if min(15-x,15-y)==0 else 4.6+(N(5300+v,3,3)(x,y)-.5)*2)),v,['ed\nd.','.d\nde'],5),lambda x,y,p:215 if min(x,y,15-x,15-y)==0 or p>238 else 165)
@t
def amber(v):
    a=N(5310+v,2,3); q=ov_on(new(lambda x,y:pk(Q,4.4+math.sin(a(x,y)*13)*1.7)),v,['0','e','0'],6,{'0':'#606060','e':'#FFFFFF'}); return alpha(q,lambda x,y,p:200)
def panel(sd,extra=None):
    f=N(sd,8,8); w=N(sd+1,16,2)
    def fn(x,y):
        e=min(x,y,15-x,15-y); a=(x<=y and x<15-y) or (y<=x and y<15-x); return pk(Q,(6 if a else 1.4) if e==0 else 4.3+(w(y,x)-.5)*1.8+(f(x,y)-.5)*.8+(-.9 if e==1 and not a else 0))
    return new(fn)
@t
def metal_plate(v):
    a=panel(5320+v); S={'0':'#505050','e':'#FFFFFF','c':'#C4C4C4','a':'#808080'}; 
    for x,y in(((2,2),(12,12)) if v==0 else ((12,2),(2,12))): a=stamp_(a,x,y,'ec\nc0',S)
    for x in range(16): 
        if 0<x<15: a.putpixel((x,8),rgb('#6E6E6E')); a.putpixel((x,9),rgb('#E8E8E8' if x%3 else '#C8C8C8'))
    for i in range(5): a.putpixel((5+i+v,5-i//2),rgb('#F4F4F4'))
    return a
def stamp_(im,x,y,p,R):
    im=im.copy()
    for j,l in enumerate(p.split('\n')):
        for i,c in enumerate(l):
            if c in R and 0<=x+i<16 and 0<=y+j<16: im.putpixel((x+i,y+j),rgb(R[c]))
    return im
@t
def rust_metal(v): 
    n=N(5330+v,5,5); d=lambda x,y:n(x,y)*1.1-min(x,y,15-x,15-y)*.075; f=N(5334+v,8,8); return panel(5330+v),mask(lambda x,y:d(x,y)>.42,lambda x,y:2+f(x,y)*3.4-(d(x,y)<.48)*1.2)
@t
def gear_side(v):
    fr=[]
    for k in range(4):
        f=N(5340,8,8); fr.append(new(lambda x,y:pk(Q,(lambda q:5.8 if q==0 else 4.6 if q==1 else 3.8 if q==2 else 1)((x+k)%4)+(f((x+k),y)-.5)*1.2-(2.6 if y in(7,8) else 1.2 if y in(0,15) else -.6 if y in(1,9) else 0))))
    return fr
@t
def hull_panel(v): 
    a=panel(5350+v); w=N(5353+v,8,8); y0=(10,3,6)[v]; return a,mask(lambda x,y:0<x<15 and y0<=y<y0+3 and w(x,y)>.28,lambda x,y:5.6-(y-y0)*.8+(w(x,y)-.5)*1.4)
def rb(sd,bad=None):
    f=N(sd,8,8); r=random.Random(sd); T_={}
    def fn(x,y):
        j=y//4; xx=(x+(4 if j%2 else 0))%16; i=xx//8; a,b=xx%8,y%4; tn=T_.setdefault((i,j),r.uniform(-.8,.8))
        if b==3 or a==7: return pk(Q,.6+f(x,y))
        if (i,j)==bad and a+b*1.5>4.5: return pk(Q,1+f(x,y)*1.2)
        return pk(Q,4.4+tn+(1.2 if b==0 or a==0 else -1 if b==2 or a==6 else 0)+(f(x,y)-.5)*1.8)
    return new(fn)
@t
def ruin_brick(v): return rb(5360+v,[(0,1),(1,2),(1,0)][v])
GL=['.eeee.\ne....e\ne.ee.e\ne.e..e\ne..ee.\n.e....\n..eeee','..ee..\n.e..e.\ne.ee.e\n.e..e.\n..ee..\n..ee..\neeeeee','e.ee.e\ne.ee.e\neeeeee\n..ee..\n.e..e.\ne....e\ne.ee.e','eeeeee\n....e.\n...e..\neeeeee\n..e...\n.e....\neeeeee','..ee..\n..ee..\neeeeee\n..ee..\ne.ee.e\ne.ee.e\n.eeee.','e....e\n.e..e.\n..ee..\ne.ee.e\ne.ee.e\ne....e\n.eeee.']
@t
def ruin_glyph(v): 
    a=slab_big(Q,5370+v,0); s=Image.new('RGBA',(16,16)); G=GL[v].split('\n')
    for j,l in enumerate(G):
        for i,c in enumerate(l):
            if c=='e': 
                s.putpixel((5+i,4+j),rgb('#FFFFFF' if (i+j)%4 else '#E4E4E4')); a.putpixel((5+i,4+j),rgb('#4A4A4A'))
                if j+1<len(G) and G[j+1][i]=='e': pass
                else: a.putpixel((5+i,5+j),rgb('#EEEEEE'))
    return a,s
@t
def trunk_side(v): return band(5380+v,Q,1,0,[[2.2,1.2,.2,-2.6,1.8,.9,0,-.7,-2.5,2,1,.1,-2.5,1.5,.4,-2.2],[1.6,.4,-2.5,2.1,1.2,.3,-.6,-2.6,1.7,.6,-2.4,2.2,1,.1,-.8,-2.5]][v],1.3,.9,.2,(2,3)),ov(5380+v,['.cd\nbcd\n.b.','dc\n.b','cdc\nbab'],4)
@t
def trunk_top(v): return rings(5390,Q[:6],Q[2:],6.2,8.4,.5)
@t
def leaves(v): return foliage(5400+v,Q,['.cd.\nbccd\n.ab.','.cd\nbcc\nab.','dc.\nccb\n.ba'],27)
@t
def broad_cap(v): return tuft(5410+v,7,Q[2:7],1.4,vol=1.3),ov(5410+v,['.dee.\ndeeed\ndeedc\n.dcc.','.ed.\needc\n.dc.','ed\ndc'],4)
@t
def cap_gills(v): return new(lambda x,y:pk(Q,6.2 if int((math.atan2(y+3,x-7.5)*18))%3==0 else 4.4 if int((math.atan2(y+3,x-7.5)*18))%3==1 else 1.6))
@t
def cap_stem(v): 
    b=band(5420+v,Q[2:],1,0,[(1.5-abs(k-6)*.25)+random.Random(k+v*9).uniform(-.9,.7) for k in range(16)],.7,.7,.2,(2,2)); 
    for x in range(16): b.putpixel((x,5),rgb('#FAFAFA')); b.putpixel((x,6),rgb('#D8D8D8' if x%3 else '#EEEEEE')); b.putpixel((x,7),rgb('#7A7A7A'))
    return b
@t
def vine(v):
    s=Sp(); a=v*1.3; f=lambda y,p:7.5+2*math.sin((y/16)*2*math.pi+p+a)
    for p in(0,math.pi):
        for y in range(16):
            if p and abs(f(y,0)-f(y,math.pi))<1: continue
            for k in(0,1): s.p(f(y,p)+k,y,pk(Q,5-k*2-(1 if p else 0)))
    for i,(x,y) in enumerate(((2,1),(10,4),(1,8),(11,11),(3,13))): s.art(x,y+(v*2)%3,'.de\ncdd\nbc.' if i%2 else 'ed.\nddc\n.cb',dict(zip('bcde',g(130,170,205,240))))
    return s.im
@t
def grass_tuft(v):
    s=Sp(); r=random.Random(v*3+1)
    for i in range(9): x=1.5+i*1.6; h=r.randint(5,14)-abs(i-4)*.5; s.path([(x,15),(x+r.uniform(-.6,.6),15-h*.5),(x+r.uniform(-2.4,2.4),15-h)],Q,2 if i%2 else 1,'#FFFFFF')
    return s.im
@t
def tall_frond(v):
    s=Sp(16,32); s.path([(8,31),(7+v%2,20),(8,8)],Q,3)
    for y,l in((26,5),(21,6),(16,7),(11,6),(8,5)):
        for d in(-1,1):
            o=(1+v)*(d>0)%3; s.path([(8,y+o),(8+d*l*.5,y-4+o),(8+d*l,y-3+o),(8+d*(l+1),y+o)],Q,2); [s.p(8+d*(l*.5+k),y-3+o+k%2,pk(Q,4-k*.5)) for k in range(3)]
    s.path([(8,8),(7,4),(9,1)],Q); return s.im
def leafy(s,R=Q): s.path([(8,15),(7,11),(8,7)],R,2); s.path([(7,14),(4,11),(2,12)],R,2); s.path([(8,13),(11,10),(13,11)],R,2)
PT=['..dd..\n.deed.\nde00ec\ncd00dc\n.cddb.\n..cb..','d.dd.d\ndeeedc\n.e00d.\n.d00c.\ncddccb\nc.cb.b','...e...\n..edc..\n.eedcc.\n.ed0cb.\n.edccb.\n..dcb..\n...b...','.e.e.e.\n.dededc\ndeedcc.\n.d000cb\n..ccb..','eed.ddc\nedd.dcb\n.dd0cb.\n..000..\n.ec0cb.\nedc.cbb\ndc...bb']
@t
def flower(v): 
    s=Sp(); leafy(s); q=Sp(); w=len(PT[v].split('\n')[0]); q.art(8-w//2,1,PT[v],dict(zip('0bcde',g(150,178,208,235,255)))); return s.im,q.im
@t
def ember_flower(v):
    s=Sp(); leafy(s,Q[:6]); fr=[]
    for k in range(4): q=Sp(); q.art(4 if v==0 else 5,1 if v==0 else 0,'..e.....\n.ed.e.d.\n.edde.dc\ndeeeddcb\n.deedcb.\n..dccb..' if v==0 else '..e...\n.eed..\n.eddc.\neeedcc\needdcb\n.ddcb.\n..cb..',{c:'#%02X%02X%02X'%((int(m*(1,.95,.9,.95)[k]),)*3) for c,m in zip('bcde',(180,210,238,255))}); fr.append(q.im)
    return s.im,fr
@t
def coral_block(v):
    a=N(5430+v,4,4); b=N(5434+v,4,4); h=lambda x,y:math.sin(((x+y)*.5+a(x,y)*9)*math.pi/2.67*1.0) if 0 else math.sin(a(x,y)*21+b(x,y)*5); return new(lambda x,y:pk(Q,(5.6 if h(x,y)>.0 else 1.7)+(1.2 if h(x,y)>0>=h(x-1,y-1) else -1.2 if h(x,y)>0>=h(x+1,y+1) else 0)))
@t
def coral_fan(v):
    s=Sp(); r=random.Random(v+2); tp=Sp(); n=N(v+60,8,8)
    for y in range(1,14):
        for x in range(16):
            dx,dy=x-7.5,14.5-y; d=math.hypot(dx*(1,.85,1.15)[v],dy); a=math.atan2(dx,dy)
            if d>13+math.sin(a*7+v*2)*1.2 or abs(a)>1.15: continue
            vein=abs(((a*4.5+v*.3)%1)-.5)<.2; ring=(d%3.2)<1.1
            if vein or ring: s.p(x,y,pk(Q,3+d*.22+(1 if vein else 0)-(dx>2)*.8))
            if d>11.2 and (vein or ring): tp.p(x,y,pk(Q,6+(n(x,y)>.5)))
    s.path([(8,15),(7,12)],Q,2); return s.im,tp.im
@t
def kelp(v):
    fr=[]; gl=[]
    for k in range(6):
        s=Sp(16,32); b=Sp(16,32); ph=k/6*2*math.pi
        for y in range(32):
            c=7.5+1.8*math.sin(y/16*2*math.pi+ph+v); w=2.4+.8*math.sin(y/8*2*math.pi+v)
            for x in range(16):
                if abs(x-c)<=w: e=(x-c)/w; s.p(x,y,pk(Q,5.6 if abs(x-c)<.6 else 4.4-e*1.5-(1.2 if (x*2+y)%5==0 else 0)))
        for y in range(4,32,8): c=7.5+1.8*math.sin(y/16*2*math.pi+ph+v); b.art(round(c)-1+(2 if (y//8)%2 else -2),y-1,'de.\nedc\n.cb',dict(zip('bcde',g(205,230,245,255))))
        fr.append(s.im); gl.append(b.im)
    return fr,gl
def shard(s,x,b,h,w,l=0):
    """one crystal needle: lit left face, dark right face, pointed"""
    for i in range(h):
        y=b-i; ww=w if i<h-w-1 else max(1,h-i-(0)); ww=min(w,ww); cx=x+l*i/h*3
        for k in range(ww): X_=round(cx-ww/2+k); s.p(X_,y,pk(Q,7 if k==0 or i==h-1 else 5.6 if k<ww/2 else 3 if k<ww-1 else 1.8))
@t
def crystal_cluster(v):
    s=Sp(); r=random.Random(v+8)
    for x,h,w,l in((3+v%2,7+v,2,-1),(12,8-v%2,3,1),(9+v%2,11,3,.5),(6,14-v,4,-.3),(9,5+v%3,2,.3)): shard(s,x,15,h,w,l)
    return s.im
@t
def crystal_trunk(v):
    P=[1.4,2.2,1.2,.6,.2,-1,2.4,1.4,.8,.2,-.6,-1.8,.9,.3,-.8,-2]; f=N(5440+v,4,3); b=new(lambda x,y:pk(Q,4+P[(x+v*5)%16]*.95+(f(x,y)-.5)*1.2)); fr=[]
    for k in range(8): fr.append(mask(lambda x,y:(y+k*2+[0,3,9,5][((x+v*5)%16)//6])%16 in(0,1,2) and (x+v*5)%16 not in(5,11,15),lambda x,y:7-abs((y+k*2)%3-1)*.6))
    return b,fr
@t
def balloon_skin(v): 
    q=ov_on(band(5450+v,Q[2:],1,0,[1.8,1.4,.8,.2,-.6,-1.4,-2.4,-2,1.8,1.4,.8,.2,-.6,-1.4,-2.4,-2],.5,.4,0,(2,2)),v,['e\ne\nd'],2); return alpha(q,lambda x,y,p:225 if (x%8)>5 else 200)
@t
def glow_bulb(v):
    s=Sp(); r=(6.2,5.4)[v]; cx,cy=7.5,8.5
    for y in range(16):
        for x in range(16):
            d=math.hypot((x-cx)*(1,1.12)[v],(y-cy)*(1,.9)[v])
            if d<=r: rib=min(abs(x-cx-o*(1-(abs(y-cy)/r)**2)) for o in(-3.4,0,3.4))<.7; s.p(x,y,pk(Q,(6 if rib else 3.8)-(x-cx+y-cy)*.22-(1.4 if d>r-.9 and x+y>16 else 0)))
    s.path([(8,2),(7,0)],Q,2); fr=[]
    for k in range(4):
        q=Sp(); R_=(2.6,2.9,3.2,2.9)[k]
        for y in range(16):
            for x in range(16):
                d=math.hypot(x-cx,y-cy-1)
                if d<=R_: q.p(x,y,pk(Q,7.4-d*.8))
        fr.append(q.im)
    return s.im,fr
def tn(sd,px,py,pt):
    """noise that also loops in time"""
    A=[N(sd+i,px,py) for i in range(pt)]
    def f(x,y,q): i=math.floor(q*pt); u=q*pt-i; u=u*u*(3-2*u); return A[i%pt](x,y)*(1-u)+A[(i+1)%pt](x,y)*u
    return f
def fluid(n,fn,s=16):
    o=[]
    for k in range(n):
        im=Image.new('RGBA',(s,s)); [im.putpixel((x,y),rgb(fn(x,y,k/n))) for y in range(s) for x in range(s)]; o.append(im)
    return o
W1=tn(5500,3,4,4); W2=tn(5520,5,8,6)
@t
def fluid_still(v): return fluid(32,lambda x,y,q:pk(Q[2:],3+(W1(x,y,q)-.5)*5+(W2(x,y,q)-.5)*2.6+(1.4 if .47<W1(x,y,q)<.53 else 0)))
@t
def fluid_flow(v): 
    a=N(5540,6,3); b=N(5541,8,6)
    return fluid(32,lambda x,y,q:pk(Q[2:],3+(a(x/2,(y-q*32-abs(x%16-8)*.8)/2)-.5)*5+(b(x/2,(y-q*32)/2)-.5)*2.4),32)
W3=tn(5560,2,3,4)
@t
def fluid_thick(v): 
    f=lambda x,y,q:math.sin(W3(x,y,q)*7.5)
    return fluid(24,lambda x,y,q:pk(Q[1:],3+f(x,y,q)*1.7+(f(x,y,q)-f(x-1,y-1,q))*-1.6))
W4=tn(5580,4,4,5); W5=tn(5590,8,8,5)
@t
def fluid_molten(v): return fluid(20,lambda x,y,q:pk(Q,2.4+(W5(x,y,q)-.5)*2 if W4(x,y,q)>.64 else 4.4 if W4(x,y,q)>.58 else 6.9-(W5(x,y,q)-.5)*2.4))
@t
def ore_specks(v): return ov(5600+v,['.de\ndcb\n.b0','de\ncb','.d.\ncb.\n.0.'],7)
@t
def ore_vein(v):
    s=Sp(); r=random.Random(v+2); y=1.0
    for x in range(16): 
        for k,c in enumerate((5.8,4,.6)): s.p(x if v!=1 else 15-x,y+k,pk(Q,c+(7 if k==0 and x%4==1 else 0)*.2))
        y+=r.choice((0,1,1,1,2)) if y<12.5 else r.choice((0,-1))
    s.art(3,10,'de\ncb',dict(zip('bcde',g(130,170,210,245)))) if v!=1 else s.art(3,3,'de\ncb',dict(zip('bcde',g(130,170,210,245)))); s.art(11,2,'d\nb',dict(zip('bcde',g(130,170,210,245)))) if v!=1 else s.art(12,11,'d\nb',dict(zip('bcde',g(130,170,210,245)))); return s.im
@t
def ore_crystal(v): return ov(5620+v,['..e.\n.ed.\n.edb\nedcb\ndcb0\n.00.','.e..\n.de.\nbdce\nbccd\n0bc.\n.00.','e..\ndce\ncbd\n0b.'],4)
@t
def ore_plates(v): return ov(5630+v,['eed\nedc\ndcb\n000','.ddc\n.dcb\n.cba\n.00.','ed\ncb\n00'],6)
@t
def ore_rare(v):
    s=Sp(); s.art(5,4,'..ee..\n.edd..\n.eddc.\neddccb\neddcbb\n.dccb.\n.dcbb.\n..cb..',dict(zip('bcde',g(150,190,225,255)))); fr=[]; m={(x,y) for x in range(16) for y in range(16) if s.im.getpixel((x,y))[3]}
    for k in range(8):
        q=Image.new('RGBA',(16,16)); a=(70,110,150,190,215,190,150,110)[k]
        for x,y in m:
            for d in((1,0),(-1,0),(0,1),(0,-1)):
                z=(x+d[0],y+d[1])
                if z not in m: q.putpixel(z,(255,255,255,a))
        fr.append(q)
    return s.im,fr
def strip(fr,mean,lo):
    if not isinstance(fr,list): return norm(fr,mean,lo),1
    w,h=fr[0].size; S=Image.new('RGBA',(w,h*len(fr))); [S.paste(f,(0,h*i)) for i,f in enumerate(fr)]; return norm(S,mean,lo),len(fr)
MIN={'gen_deep_rock':60,'gen_basalt':60}
def out_g():
    prev=[]; d=ROOT+'textures/block/'
    for id,sp in SPEC.items():
        row=[]
        for v in range(sp['variants']):
            r=X[id](v); lo=MIN.get(id,90); sl=sp['slots']
            if isinstance(r,dict): L=[('',r['s0'],0),('_s1',r['s1'],1),('_top_s1',r['top_s1'],1)]
            elif isinstance(r,tuple): L=[('',r[0],0),('_s1',r[1],1)]
            else: L=[('',r,0)]
            for suf,im,i in L:
                q,n=strip(im,sl[i]['mean'],lo); p=f'{d}{id}_{v}{suf}.png'; q.save(p)
                if n>1: json.dump({'animation':{'frametime':{'gen_fluid_still':2,'gen_fluid_flow':1,'gen_fluid_thick':5,'gen_fluid_molten':6,'gen_gear_side':3}.get(id,4),'interpolate':id in('gen_glow_rock','gen_glow_bulb','gen_ore_rare','gen_fluid_molten','gen_fluid_thick')}},open(p+'.mcmeta','w'))
                row.append((q.crop((0,0,q.width,q.height//n)),i))
        prev.append((id,row))
    return prev
def liquids():
    C={'liquid_methane':(ramp('#1C120C','#33221A','#4E3628','#7A5A44',n=6),205),'ceres_brine':(ramp('#1E8A86','#36AEA8','#66D2CA','#C4F6EE',n=6),215)}
    a=N(5540,6,3); b=N(5541,8,6)
    for k,(R,al) in C.items():
        st=fluid(32,lambda x,y,q:pk(R,1.6+(W1(x,y,q)-.5)*4+(W2(x,y,q)-.5)*2.4+(1.6 if .485<W1(x,y,q)<.525 else 0)))
        fl=fluid(32,lambda x,y,q:pk(R,1.7+(a(x/2,(y-q*32-abs(x%16-8)*.8)/2)-.5)*5+(b(x/2,(y-q*32)/2)-.5)*2.4),32)
        for n,fr,ft in(('still',st,3 if k=='liquid_methane' else 2),('flow',fl,1)):
            w=fr[0].width; S=Image.new('RGBA',(w,w*32)); [S.paste(f,(0,w*i)) for i,f in enumerate(fr)]; S.putalpha(al); p=ROOT+f'textures/block/{k}_{n}.png'; S.save(p); json.dump({'animation':{'frametime':ft}},open(p+'.mcmeta','w'))
if __name__=='__main__':
    liquids()
    miss=set(SPEC)-set(X); print('faltam',miss,'sobram',set(X)-set(SPEC)); pr=out_g(); from PIL import ImageDraw
    C=[('#BF7593','#6AFDFC'),('#8FA86A','#F0C050'),('#B88A5A','#66D0A8'),('#7C8CB4','#F4F0C0')]; tile=lambda im,c:Image.merge('RGBA',[im.getchannel(k).point(lambda q,m=m:q*m//255) for k,m in zip('RGB',rgb(c)[:3])]+[im.getchannel('A')])
    S=Image.new('RGBA',(12*52,6*62),(58,60,70,255)); D=ImageDraw.Draw(S)
    for i,(id,row) in enumerate(pr):
        x,y=i%12*52+2,i//12*62+2; c=C[i%4]; b=[q for q,k in row if k==0]; s1=[q for q,k in row if k==1]; h=48
        for a in range(3):
            for e in range(3 if b[0].height==16 else 1):
                k=(a*2+e)%len(b); m=b[k].crop((0,0,16,min(48,b[k].height))); S.alpha_composite(tile(m,c[0]),(x+a*16,y+e*16))
                if s1 and SPEC[id]['shape']!='top_side': S.alpha_composite(tile(s1[k%len(s1)].crop((0,0,16,min(48,s1[0].height))),c[1]),(x+a*16,y+e*16))
                elif s1: S.alpha_composite(tile(s1[(k*2)%len(s1)+(1 if e==0 else 0)],c[1]),(x+a*16,y+e*16))
        D.text((x,y+48),id[4:13],fill='#DDD')
    S.resize((S.width*3,S.height*3),0).convert('RGB').save('/tmp/ger.png')
