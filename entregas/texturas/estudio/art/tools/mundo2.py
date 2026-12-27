"""mundo2.py: rest of the Solar System. Same rules as mundo.py. python3 mundo2.py [world...]"""
import mundo
from mundo import *
def band(sd,R,a,b,prof,wob=0,nz=1.2,brk=0,w=(4,4)):
    """parallel cuts along any direction that closes on the tile: phase=(a*x+b*y)%16 looks up a hand-made profile of 16 tones"""
    n=N(sd,8,8); q=N(sd+5,*w); r=N(sd+8,4,4)
    def fn(x,y):
        p=int(a*x+b*y+(q(x,y)-.5)*2*wob)%16; v=prof[p]; m=(len(R)-1)/2
        if brk and r(x,y)>1-brk: v*=.25
        return pk(R,m+v+(n(x,y)-.5)*nz*2)
    return new(fn)
def tuft(sd,n,R,ax=1.3,flat=.0,vol=1.9,rot=0):
    """cloud: overlapping round heaps, nearest heap in front, lit from above, never an outline"""
    P=sorted(seeds(n,sd,ax,math.radians(rot)),key=lambda p:p[1]); r=random.Random(sd); T_=[r.uniform(-.5,.5) for _ in P]; f=N(sd+4,8,8); rad=math.sqrt(256/n/math.pi)*1.35
    def fn(x,y):
        best=None
        for i,p in enumerate(P):
            d,dx,dy=dist((x+.5,y+.5),p,ax,math.radians(rot))[:3]
            if d<rad*(.85+.3*f(x,y)): 
                k=(p[1]*7+i*3)%5
                if best is None or k>best[0]: best=(k,dx,dy,i,d)
        if best is None: return pk(R,.4+(f(x,y)-.5))
        k,dx,dy,i,d=best; return pk(R,(len(R)-1)*.55+T_[i]-vol*(dy*.9+dx*.35)/rad+(f(x,y)-.5)*.9)
    return new(fn)
def nub(im,sd,pats,R,n): return put(im,sd,pats,R,n)
BUB=['.cd.\nc..b\nb..b\n.ba.','cd\nba','.c.\nc.b\n.b.','d\nb']
@world
def callisto():
    o={}; A=[ramp('#1A1716','#2E2925','#4A4039'),ramp('#201A17','#352C26','#524539')]
    o['callisto_dust']=[rock(1100+i,30,1.4,-10,A,.35,1.35,.8,(3,1)) for i in V4]
    ds=[rock(1110+i,17,3.0,3,[ramp('#3A322D','#5E5249','#85786B'),ramp('#4A4642','#77736E','#A3A09A')],.4,1.7,.8,(2,1)) for i in V4]
    o['callisto_dirty_ice']=[put(d,i+4,['bc\n0b','c\n0','.b\nb0'],{'0':'#1E1917','b':'#8D7A62','c':'#B8A588'},4) for i,d in enumerate(ds)]
    def fan(sd):
        r=random.Random(sd); P=seeds(3,sd,1,0); R_=ramp('#8C9AA2','#C2CDD2','#F2F7F8',n=7); f=N(sd,8,8)
        def fn(x,y):
            d,dx,dy=min(dist((x+.5,y+.5),p,1,0)[:3] for p in P); a=math.atan2(dy,dx); k=int((a+math.pi)*2.4); return pk(R_,3.2+((k*37+int(d>4)*11)%5-2)*.95+(f(x,y)-.5)*1.4-(1.4 if d<1.1 else 0))
        return new(fn)
    o['callisto_bright_ice']=[facet(1120+i,13,ramp('#9AA8AE','#C6D0D4','#F4F8F8'),2.6,2.4,[25,-30,60,-60][i]) for i in V4]
    o['callisto_annal_stone']=[put(lay(1130+i,ramp('#2C2622','#584C42','#92846F',n=7),(1,2,2,3),1.7,.35),i,['a'],{'a':'#E8A040'},1) for i in V4]
    o['callisto_ancient_ice_ore']=[ore(ds[0],131,BUB[:3],'#141A2E','#26408C','#5478C8','#C4DCFF',6)]
    o['callisto_meteor_nickel_ore']=[ore(ds[1],132,CUB[:3]+NUG[:2],'#5A3018','#9C9466','#D0C894','#FFFCE0',5)]
    a=o['callisto_annal_stone'][1].copy()
    ir=lambda q,s:put(q,s,['abcd','bcde','defa','cde'],dict(a='#E070A0',b='#F0B060',c='#D8E070',d='#70D8C0',e='#7098F0',f='#B080E8'),6)
    o['callisto_iridium_speck_ore']=[ir(a,3),ir(o['callisto_annal_stone'][2],9)]
    return o
@world
def charon():
    o={}; R=[ramp('#6A2820','#8E3E2E','#B4604A'),ramp('#5C2420','#7E362A','#A05240')]
    o['charon_red_sand']=[dune(1200+i,ramp('#7C3226','#98452F','#B86048',n=5),2,1.15,slope=-1,jit=1.1) for i in V4]
    G=ramp('#7A787C','#9C9A9D','#C4C1C1',n=7); 
    def sq(sd):   # irregular squares, worn: pieces of 3 to 6 px that fit
        r=random.Random(sd); g=[[None]*16 for _ in range(16)]; k=0; t=[]
        for y in range(16):
            for x in range(16):
                if g[y][x] is None:
                    s=r.choice((3,4,4,5,6)); t.append(r.uniform(-1.2,1.2))
                    for j in range(s):
                        for i in range(s):
                            if g[(y+j)%16][(x+i)%16] is None: g[(y+j)%16][(x+i)%16]=(k,i,j,s)
                    k+=1
        f=N(sd,8,8)
        return new(lambda x,y:pk(G,3+t[g[y][x][0]]+(1.1 if g[(y-1)%16][x][0]!=g[y][x][0] else -1.3 if g[(y+1)%16][x][0]!=g[y][x][0] and f(x,y)>.35 else 0)+(f(x,y)-.5)*1.5))
    o['charon_grey_ice']=[sq(1210+i) for i in V4]
    o['charon_dock_stone']=[new(lambda x,y,f=N(1220+i,8,8),w=N(1225+i,2,2),h=(0,8,3,11)[i]:pk(ramp('#241C1C','#3C3030','#5C4C49',n=7),3+(1.7 if y%8==0 else -2.4 if y%8==7 or (x-(h if y<8 else h+8))%16==0 else .9 if 2<y%8<6 and w(x,y)>.45 else 0)+(f(x,y)-.5)*1.7)) for i in V4]
    o['charon_ammonia_glaze']=[band(1230+i,ramp('#8E8480','#B4ABA6','#DAD4CE',n=7),1,2,[1.4,.6,0,-.2,0,.3,-1.8,1.5,.7,.2,0,-.3,.4,-.2,.2,-1.9],2.6,.5,.35,(2,2)) for i in V4]
    o['red_tholin_ore']=[ore(o['charon_grey_ice'][1],141,DRP+NUG[:1],'#3E0E0C','#A8241C','#E04A30','#FFB890',6)]
    o['charon_iron_ore']=[ore(o['charon_dock_stone'][0],142,['c.c.c\nb.b.b\na0a0a','cb\nba\n.0','c.c\nb.b\n0.0'],'#1C1010','#A8542A','#D8824A','#FFC08A',6)]
    return o
@world
def deimos():
    o={}; o['deimos_dust']=[rock(1300+i,24,1.7,8,[ramp('#B98F7A','#CDA58F','#E0BDA6'),ramp('#BE9680','#D2AC94','#E6C4AC')],.2,1.1,.6) for i in V4]
    o['deimos_pale_dust']=[band(1310+i,ramp('#D0AE92','#E6CAAE','#FAE6CC',n=6),1,0,[random.Random(i*40+k).uniform(-1.7,1.7) for k in range(16)],1.4,.8,.3,(2,3)) for i in V4]
    R=[ramp('#5A423B','#80625A','#A8887A'),ramp('#614A42','#8A6C60','#B49684')]; q=[rock(1320+i,11,1.2,20,R,.5,2.0,.5,(3,1)) for i in V4]
    o['deimos_rock']=[put(b,i+2,['cd\nbc','d\nb'],{'b':'#A08070','c':'#D4B49C','d':'#F0D6BE'},4) for i,b in enumerate(q)]
    o['deimos_carbon_ore']=[ore(q[1],151,NUG[:3],'#120E0E','#221C1C','#403636','#8C7E7A',6)]
    o['deimos_clay_ore']=[ore(o['deimos_dust'][1],152,['.cccd.\nccbbcc\n0bbbbc\n.0aa0.','.cd.\nbbcc\n0ab0'],'#86685A','#8E949A','#AEB4B8','#D0D6D8',5)]
    return o
@world
def enceladus():
    o={}; o['enceladus_powder']=[tuft(1400+i,9,ramp('#BCD6EA','#E2EEF6','#FFFFFF',n=6),1.7,vol=1.5) for i in V4]
    o['enceladus_ice']=[band(1410+i,ramp('#7CC4E0','#A8DCEE','#E0F6FC',n=7),-1,3,[1.8,.8,.2,-.2,-.6,-1.2,-1.9,0,1.3,.5,.1,-.3,-1.6,.9,.2,-.9],2.2,.7,.2,(3,3)) for i in V4]
    st=[.3,1.9,2.2,1.0,-.5,-1.4,-1.9,-.8,.6,-.4,-1.7,1.5,2.0,.4,-1.2,-1.8]
    o['enceladus_stripe_ice']=[band(1420+i,ramp('#1A4C8C','#2C7ABC','#58B8E6','#B4ECFC',n=8),1,0,st,1.3,.9,.2,(2,4)) for i in V4]
    o['enceladus_vent_rim']=[lay(1430+i,ramp('#A8BCC8','#D6E2E8','#FFFFFF',n=7),(2,3,3),1.0,1.6) for i in V4]
    s=o['enceladus_stripe_ice']; o['enceladus_silica_ore']=[ore(s[0],161,['.cd.cd\n.ba.ba\ncd0cd.\nba.ba0','cd\nba\n.0','cd.\nbacd\n.0ba'],'#123A6C','#B8C8D0','#E4ECF0','#FFFFFF',5)]
    o['enceladus_salt_ore']=[ore(s[1],162,FLK,'#184478','#C8D0CC','#ECECE0','#FFFFFF',7)]; o['enceladus_quartz_ore']=[ore(o['enceladus_ice'][1],163,NEE,'#5C9CBC','#D0BEC0','#F0E2E0','#FFFFFF',7)]
    return o
@world
def ganymede():
    o={}; I=ramp('#4A5672','#6E7E9A','#9CACC4','#C8D4E4',n=8); pr=[2.2,1.2,.3,-1.8,1.5,.4,-2.0,1.9,1.0,.2,-.3,-2.2,1.4,.2,-1.7,-.6]
    o['ganymede_groove_ice']=[band(1500+i,I,0,1,pr,.0,.8,.18) for i in V4]
    o['ganymede_dark_ice']=[rock(1510+i,14,1.6,-20,[ramp('#262C40','#3E475E','#5E6A86'),ramp('#342E30','#4E4644','#6E645E')],.4,1.8,.7,(3,1)) for i in V4]
    o['ganymede_rock']=[rock(1520+i,28,2.6,32,[ramp('#4C5870','#6E7C96','#98A6BE'),ramp('#5E6272','#868C9C','#B4B8C4'),ramp('#343C50','#4C566C','#6A768C')],.25,1.3,.8,(3,2,2)) for i in V4]
    def lode(sd):
        f=N(sd,8,8)
        def fn(x,y):
            d=math.hypot(x-7.5,(y-7.5)*1.0); a=abs(math.sin(d*1.25+.6*math.cos(math.atan2(y-7.5,x-7.5)*2))); return pk(ramp('#11141E','#20263A','#3A4460','#5E6C90',n=7),1.3+a*3.6+(f(x,y)-.5)*1.4)
        return new(fn)
    a=lode(1531).copy()
    for x,y,c in((6,0,'#E86AB8'),(7,0,'#FFB0DC'),(8,0,'#FFB0DC'),(9,0,'#E86AB8'),(7,1,'#B84890'),(8,1,'#B84890'),(6,15,'#2EB878'),(7,15,'#4FE0A0'),(8,15,'#4FE0A0'),(9,15,'#2EB878'),(7,14,'#A8FFD4'),(8,14,'#A8FFD4')): a.putpixel((x,y),rgb(c))
    o['ganymede_lodestone']=[a]
    o['ganymede_polar_frost']=[band(1540+i,ramp('#8FA8BC','#C0D6DE','#F6FFFC',n=7),1,0,[random.Random(i*31+k).uniform(-2.3,2.3) for k in range(16)],.5,1.1,.25,(8,2)) for i in V4]
    o['ganymede_magnet_ore']=[ore(o['ganymede_rock'][0],171,['c.b.c.\n.cbbc.\ncb00bc\n.b00b.\nc.bb.c','c.c\n.b.\nb0b\n.b.'],'#0C0E16','#262C3C','#5C6680','#C0CCE4',5)]
    o['ganymede_iron_ore']=[ore(o['ganymede_dark_ice'][0],172,['.cd..\nb..c.\na0..c\n....b','.cc.\nd..b\n0..a','cd\n.b'],'#181C2A','#B08468','#DCB49A','#F6DCC8',7)]
    o['ganymede_deuterium_ore']=[put(o['ganymede_groove_ice'][1],173,['cd.cd.d\nba.ba.b','cd.d\nba.b','cd\nba'],oreramp('#3A4464','#A48CF4','#7A64D8','#F4ECFF'),7)]
    return o
@world
def iapetus():
    o={}; o['iapetus_dark_crust']=[plates(1600+i,9,ramp('#1A1211','#2C201D','#48362F',n=5),['#0C0808','#0C0808','#120C0B','#120C0B','#1A1210','#C8BFB2'],1.0,15,.6,.9,.6) for i in V4]
    o['iapetus_white_ice']=[cracks(facet(1610+i,7,ramp('#CFC7BA','#E4DED2','#F8F4EA',n=6),1.4,1.9,20),i+7,['#B4AA9C','#C6BDB0'],4,(3,6),lit='#FFFCF4') for i in V4]
    def key(sd,ps):   # cut stones that lock, no mortar
        f=N(sd,8,8); g=ps.split(); t={c:random.Random(sd+ord(c)).uniform(-.9,.9) for l in g for c in l}
        return new(lambda x,y:pk(ramp('#3A2E27','#5E4E44','#86746A',n=7),3+t[g[y][x]]+(-2.4 if g[(y+1)%16][x]!=g[y][x] or g[y][(x+1)%16]!=g[y][x] else 1.4 if g[(y-1)%16][x]!=g[y][x] or g[y][x-1]!=g[y][x] else 0)+(f(x,y)-.5)*1.3))
    K1='\n'.join(['aaaaaabbbbbbbbbb']*3+['aaaaaabbbbcccccc']*3+['aaaaaaaaaacccccc']*2+['dddddaaaaacccccc']*3+['dddddeeeeeeeeccc']*2+['dddddddddeeeeeee']*3)
    K2='\n'.join(['aaaaaaaaabbbbbbb']*4+['aaaadddddbbbbbbb']*3+['ccccdddddddddbbb']*3+['ccccccccddddeeee']*3+['ccccccccccceeeee']*3)
    o['iapetus_ridge_stone']=[key(1620,K1),key(1621,K2),key(1622,'\n'.join(l[::-1] for l in K1.split()))]
    e=slab_big(ramp('#3A2E27','#5E4E44','#86746A',n=7),1630,0).copy()
    for y,l in enumerate(['................']*3+['.....000000.....','...00wwwwww00...','..0wWWWWWWWWw0..','.0wWWWW00WWWWs0.','.0wWWW0000WWWs0.','.0wWWW0h00WWWs0.','.0wWWWW00WWWss0.','..0wWWWWWWWss0..','...00ssssss00...','.....000000.....']):
        for x,c in enumerate(l):
            if c!='.': e.putpixel((x,y),rgb({'0':'#120C0B','w':'#C8C0B2','W':'#F2ECE0','s':'#A89E92','h':'#E8E4DA'}[c]))
    o['iapetus_eye_tile']=[e]
    o['iapetus_dark_dust_ore']=[ore(o['iapetus_dark_crust'][0],181,['.bccb.\nb0000c\n000000\nb0000b\n.b00b.','.cb.\nb00b\nb00c\n.bb.'],'#020102','#3A2C28','#6C564C','#8C7468',4)]
    o['iapetus_clear_ice_ore']=[ore(o['iapetus_white_ice'][0],182,['.aaaa.\nacbbba\nabbcba\n0bcbba\n.0aa0.','.aa.\nacba\n0bb0'],'#8C8478','#7CB0C4','#D8F4FC','#FFFFFF',5)]
    o['iapetus_ridge_quartz_ore']=[ore(o['iapetus_ridge_stone'][0],183,['d.d.d\nc.c.c\nb.b.b\n0.0.0','d.d\nc.c\nb.b\n0.0'],'#2A1F1A','#B8A8A0','#E4D8D0','#FFFFFF',5)]
    return o
@world
def jupiter():
    o={}; o['jupiter_cream_cloud']=[tuft(1700+i,10,ramp('#C8A07C','#E6CCA6','#FBF2E0',n=7),1.4) for i in V4]
    o['jupiter_rust_cloud']=[band(1710+i,ramp('#7C3A26','#A85A38','#CC8454','#E8B484',n=8),1,3,[2,1.2,.4,-.4,-1.4,-2,.6,1.6,.7,-.2,-1.5,-2.2,.2,1.5,.3,-1.3],3.2,.7,.15,(3,2)) for i in V4]
    o['jupiter_storm_cloud']=[tuft(1720+i,9,ramp('#0E0E1E','#1E1E36','#38385C','#5C5C8A',n=8),1.6,vol=2.3) for i in V4]
    o['jupiter_ammonia_ice']=[plates(1730+i,12,ramp('#BCD0C0','#DCE8DA','#FAFFF6',n=6),['#98B4A4','#A8C2B2'],.7,30,.7,.8,.9) for i in V4]
    o['jupiter_deuterium_ore']=[ore(o['jupiter_rust_cloud'][0],191,['.cddc.\ncb..bc\nb.dc.b\nb.b..b\n.bbbb.','.cd.\ncb.c\n.bb.'],'#6A2A2A','#D07898','#F0A8C0','#FFE4F0',4)]
    o['jupiter_helium_ore']=[ore(o['jupiter_storm_cloud'][1],192,['..d\n..c\n.c.\n.b.\nb..','.d\n.c\nb.','d\nc\nb'],'#10101E','#C08A30','#F0C050','#FFF2B0',8)]
    return o
@world
def saturn():
    o={}; ri=[rock(1800+i,24,1.2,20,[ramp('#B4C2CC','#D8E2E8','#FAFEFF'),ramp('#C2C4C4','#E2E4E2','#FFFFFF')],.35,1.3,.6,(3,1)) for i in V4]; o['saturn_ring_ice_block']=ri
    o['saturn_ring_rubble']=[rock(1810+i,12,1.2,-20,[ramp('#7A5E50','#A88A76','#D2B6A0'),ramp('#A8BCC8','#D0DEE6','#F6FCFF')],.75,2.1,.4,(3,1)) for i in V4]
    o['saturn_gold_cloud']=[band(1820+i,ramp('#B48A50','#D8B274','#F2DCA8',n=7),1,2,[2,1.4,.8,.2,-.4,-1,-1.6,-2,.4,1.6,1,.2,-.6,-1.4,-1.9,1.1],3.4,.5,0,(2,2)) for i in V4]
    o['saturn_blue_cloud']=[new(lambda x,y,f=N(1830+i,8,8),s=i*4:pk(ramp('#5C86B0','#8CB2D4','#C4DEF0',n=7),3+[2,1,0,-1.6,1.4,.3,-.5,-2][int(y+abs(((x+s)%16)-7.5)*.9)%8]+(f(x,y)-.5)*1.3)) for i in V4]
    o['saturn_ring_ice_ore']=[ore(ri[0],201,['.cddc.\ncbbbbd\nbbccbb\n0bbbb0\n.0aa0.','.cd.\nbccb\n0bb0'],'#8CA8B8','#8CCCE4','#C8F0FC','#FFFFFF',4)]
    q=o['saturn_ring_rubble']; o['saturn_ring_iron_ore']=[ore(ri[1],202,NUG,'#8C6C64','#B06850','#E0A08C','#FFDCD0',6)]
    o['saturn_helium_ore']=[ore(o['saturn_gold_cloud'][0],203,['..d\n..c\n.d.\n.c.\nb..','.d\n.c\nc.','d\nc\nb'],'#A07838','#F0C848','#FFF088','#FFFFE8',9)]
    return o
@world
def uranus():
    o={}; o['methane_slush']=[rock(1900+i,22,1.1,0,[ramp('#7CB8B4','#A8D8D0','#D8F4EA'),ramp('#8CC4BC','#B8E2D8','#E8FCF4')],.35,1.5,.6,(2,1)) for i in V4]
    o['uranus_pale_ice']=[lay(1910+i,ramp('#8CC8C8','#BCE4DE','#F0FFFA',n=7),(1,2,3,4),1.2,.5) for i in V4]
    d=[rock(1920+i,15,1.4,15,[ramp('#17383F','#2A5760','#457A84'),ramp('#1C4048','#336670','#528C94')],.4,1.7,.6) for i in V4]
    o['uranus_deep_slush']=[put(b,i+3,['cd\n0c','cd\n0c'],{'0':'#102A30','c':'#6CA8AE','d':'#B8E4E0'},4) for i,b in enumerate(d)]
    o['diamond_gravel']=[put(rock(1930+i,20,1.2,-15,[ramp('#1C2A2E','#33474C','#52696E'),ramp('#24282E','#3E444C','#606872')],.6,1.9,.6),i+6,['.d\ndc\nc.','d.\ncd','.d.\ndcb'],{'b':'#7CC4D4','c':'#B4ECF4','d':'#FFFFFF'},4) for i in V4]
    o['diamond_hail_ore']=[ore(d[1],211,['..d..\n.dcb.\ndccba\n.cba.\n..a0.','.d.\ndcb\n.a.','d.\ncb\n0.'],'#0E2228','#5CC0D4','#A4ECF4','#FFFFFF',5)]
    o['uranus_sulfide_ore']=[ore(d[2],212,FLK+NUG[3:],'#16302C','#A8A838','#D8DC68','#FCFFC0',6)]
    return o
@world
def miranda():
    o={}; o['miranda_frost']=[rock(2000+i,24,1.8,-8,[ramp('#A4B2C0','#CCD6DC','#F2F8FA'),ramp('#98A6B6','#C0CCD6','#E8F0F6')],.25,1.3,.7) for i in V4]
    P1,P2=ramp('#4E5864','#717D89','#97A4B0',n=6),ramp('#8290A0','#A8B4C0','#D4DEE6',n=6)
    def patch(sd):
        a=[facet(sd,8,P1,1.8,1.4,30),facet(sd+1,8,P2,1.8,1.4,-20)]; n=N(2010,3,3); w=N(sd+2,16,16); g=[[n(x,y)+(w(x,y)-.5)*.0>.5 for x in range(16)] for y in range(16)]
        def fn(x,y):
            s=g[y][x]; 
            if s and not(g[(y+1)%16][x] and g[y][(x+1)%16]): return '#363E48'
            return '#%02X%02X%02X'%a[s].getpixel((x,y))[:3]
        return new(fn)
    o['miranda_patch_ice']=[patch(2010+i*3) for i in V4]
    o['miranda_groove_ice']=[band(2030+i,ramp('#5A6672','#86929E','#B2BEC8','#DCE6EC',n=8),1,1,[2.2,1,-.2,-2.4,1.9,.6,-.5,-2.4,2.2,.8,-.6,-2.5,.2,.4,-.2,.3],0,.8,.0) for i in V4]
    o['miranda_fault_rock']=[band(2040+i,ramp('#23282F','#3E4650','#5E6974','#84909A',n=8),1,0,[random.Random(i*17+k).uniform(-2.4,2.4) for k in range(16)],1.5,1.0,.2,(2,2)) for i in V4]
    f=o['miranda_fault_rock']; o['fractured_quartz_ore']=[ore(f[0],221,['.d...\ndcb..\ncb0d.\n.0dcb\n..cba\n...a0','d..\ncb.\n0dc\n.ba'],'#191D24','#8C6CB8','#C4A4E4','#F6ECFF',5)]
    o['miranda_ice_ore']=[ore(o['miranda_patch_ice'][0],222,VEI,'#38424E','#58A0D0','#98D4F4','#F0FCFF',7)]
    return o
@world
def neptune():
    o={}; o['neptune_carved_ice']=[band(2100+i,ramp('#1C46A0','#3468C8','#5E94E8','#A4CCFA',n=8),1,4,[2.2,.9,.2,-.4,-1.2,-2,.8,1.8,.4,-.5,-1.8,.2,1.6,.3,-.7,-1.9],3,.6,.2,(2,2)) for i in V4]
    o['neptune_cirrus']=[band(2110+i,ramp('#8CAEE4','#BCD2F4','#F4F9FF',n=7),-1,3,[2,1.7,.6,-.4,-1.2,-1.8,-.6,.9,1.9,1.1,0,-1,-1.9,-1.2,.2,1.3],3.4,1.0,0,(3,2)) for i in V4]
    sg=[facet(2120+i,8,ramp('#060F30','#0C1F5A','#1A3A8C'),2.4,1.5,30+i*30) for i in range(3)]
    o['neptune_storm_glass']=[put(s,i+3,['.cd.\nc..c\nb.dc\n.b..','.cc\nd..\n.b.'],{'b':'#2C5CC0','c':'#5C94F0','d':'#D0E6FF'},3) for i,s in enumerate(sg)]
    dk=[ramp('#050A1C','#0C1632','#1A294E')]; o['neptune_deep_crust']=[cracks(rock(2130+i,11,1.3,25,dk,.4,1.5,.6),i+7,['#8CD0FF','#3C80F0','#1C46B4'],3,(7,12),lit='#0C2A70') for i in V4]
    o['superionic_ice_ore']=[ore(rock(2135,11,1.3,25,dk,.4,1.5,.6),231,['bbbbb\nb000a\nb0d0a\nb000a\naaaaa','bbbb\nb0da\nb00a\naaaa'],'#020308','#3C5CA0','#6C94DC','#FFFFFF',4)]
    o['neptune_deuterium_ore']=[ore(o['neptune_carved_ice'][0],232,['cd..\nba.d\n...b','cd.cd\nba.ba','d\nb'],'#1A3A8C','#8870E0','#B8A0FF','#FAF4FF',7)]
    return o
@world
def triton():
    o={}
    def rind(sd):   # melon skin: raised pale net over sunken green-grey cells
        P=seeds(9,sd,1.2,.3); f=N(sd,8,8); C=ramp('#5E6E6C','#7E908C','#9CAEA8',n=5); L=ramp('#C4A8A4','#E8D0C8','#FBECE4',n=4)
        def fn(x,y):
            D=sorted((dist((x+.5,y+.5),p,1.2,.3)[:3] for p in P),key=lambda t:t[0]); e=D[1][0]-D[0][0]
            if e<1.25: return pk(L,1.6+(f(x,y)-.5)*3)
            return pk(C,2+(-1.4 if D[0][2]<-.8 and e<2.6 else 1.1 if D[0][2]>1 else 0)+(f(x,y)-.5)*1.4)
        return new(fn)
    o['triton_rind']=[rind(2200+i) for i in V4]
    o['triton_pink_frost']=[put(rock(2210+i,26,1.4,10,[ramp('#CC9A9C','#E2B8B6','#F6DAD4')],.25,1.3,.7),i,['d','dc','d'],{'d':'#FFFFFF','c':'#FCEAE6'},5) for i in V4]
    o['triton_clear_nitrogen']=[put(facet(2220+i,6,ramp('#D49CA8','#E6BCC2','#F8DEDE',n=6),1.5,1.7,25),i+4,['.00.\n0110\n.00.','01\n10','0'],{'0':'#A06A7E','1':'#744A60'},4) for i in V4]
    o['triton_soot']=[band(2230+i,ramp('#1E1624','#342838','#50404E',n=6),2,1,[1.6,.6,-.2,-1.3,-1.8,0,1.4,.2,-1.1,-1.7,.4,1.7,.5,-.6,-1.6,.9],1.6,1.1,.25,(4,4)) for i in V4]
    o['triton_bedrock_ice']=[rock(2240+i,8,1.4,-25,[ramp('#5C5264','#7E7284','#A49AA8','#D0CCD4',n=7)],.35,2.6,.6) for i in V4]
    o['triton_nitrogen_ore']=[ore(o['triton_clear_nitrogen'][0],241,['d.d.d\n.ccc.\n.bcb.\n..0..','d.d\n.c.\n.b.\n.0.','d..\ncb.\n.0.'],'#8C5C70','#D8C8E0','#F4ECF8','#FFFFFF',5)]
    o['triton_tholin_ore']=[ore(o['triton_rind'][0],242,NUG[:3],'#3A2024','#7C4440','#AC6C60','#E8B0A0',5)]
    return o
@world
def kuiper_belt():
    o={}; o['kuiper_red_ice']=[put(rock(2300+i,15,1.4,20,[ramp('#5A2422','#7E3A33','#A25A4C'),ramp('#4E2222','#70342F','#925046')],.4,1.7,.6,(2,1)),i,['d','c'],{'c':'#C88C78','d':'#EAC8B8'},4) for i in V4]
    cr=[put(rock(2310+i,18,1.2,-10,[ramp('#100E10','#1F1B1D','#363033')],.4,1.5,.7),i+1,['00\n0d','000\n0e0','0d'],{'0':'#070607','d':'#7CC8E0','e':'#D8F6FF'},5) for i in V4]; o['comet_crust']=cr
    b=facet(2320,12,ramp('#90BED4','#BCDEEA','#EAFAFF',n=6),2.0,1.2,30); b2=facet(2321,12,ramp('#90BED4','#BCDEEA','#EAFAFF',n=6),2.0,1.2,-20)
    for q in(b,b2):
        for x,y,c in((7,7,'#FFFFFF'),(8,8,'#FFFFFF'),(7,8,'#FFFFFF'),(8,7,'#FFFFFF'),(6,7,'#E8FCFF'),(9,8,'#E8FCFF'),(7,6,'#E8FCFF'),(8,9,'#E8FCFF'),(5,7,'#A0D4E8'),(10,8,'#A0D4E8'),(7,5,'#A0D4E8'),(8,10,'#A0D4E8')): q.putpixel((x,y),rgb(c))
    o['kuiper_blue_core']=[b,b2]
    o['kuiper_neck_dust']=[rock(2330+i,30,1.7,5,[ramp('#B8A48C','#D2C0A8','#EADCC8')],.25,1.2,.7) for i in V4]
    o['comet_ice_ore']=[ore(cr[0],251,VEI+FLK[:2],'#0A0C10','#4CB4CC','#94E8F0','#F0FFFF',6)]; o['kuiper_tholin_ore']=[ore(o['kuiper_red_ice'][0],252,NUG,'#1C0A0A','#3E1C16','#6E3626','#E0A080',6)]
    return o
@world
def planet_nine():
    o={}; o['nine_dark_ground']=[rock(2400+i,26,1.4,-20,[ramp('#0E0B16','#1A1526','#2B233C'),ramp('#130C18','#241830','#3A284A')],.35,1.5,.8,(3,1)) for i in V4]
    o['nine_heavy_stone']=[lay(2410+i,ramp('#0E0C16','#1E1A2C','#352D48','#54486E',n=8),(1,2,2,3),1.6,2.6) for i in V4]
    dk=[ramp('#0C0A10','#1A161E','#2E2832')]; o['nine_ember_rock']=[cracks(rock(2420+i,10,1.3,15,dk,.4,1.5,.6),i+5,['#FFB060','#FF6A2A','#B83418','#6A1A10'],3,(7,13),lit='#3A1410') for i in V4]
    o['nine_glass_trunk']=[band(2430+i,ramp('#0A0E1A','#161E34','#2A3858','#6C86B4',n=8),1,0,[-1.8,-.6,.2,2.9,1.2,-.2,-1,-1.9,-.4,.6,1.3,-.4,-1.4,-2,-.6,.8],.8,.7,.2,(2,3)) for i in range(2)]
    h=o['nine_heavy_stone']; o['dark_ice_ore']=[ore(h[0],261,['.0000.\n000000\nb0000b\n.bccb.','.00.\n0000\n.bb.','000\n.c0'],'#000000','#463C64','#7C6CA4','#B8A8E0',6)]
    o['nine_diamond_ore']=[ore(h[1],262,['.ccdc.\nabbbba\n.0000.','cdc\nbba\n.0.','.cd\nbb.'],'#08060E','#3C78B0','#78C0E8','#E0F8FF',7)]
    return o
@world
def sun():
    o={}; B=ramp('#6E3410','#9C5418','#CC8030','#F0B860',n=8)
    a=slab_big(B,2500,0).copy(); b=slab_big(B,2501,1).copy()
    for q in(a,b):
        for x,y in((2,2),(13,2),(2,12),(13,12)): q.putpixel((x,y),rgb('#FFDC98')); q.putpixel((x,y+1),rgb('#5A280C'))
    o['sunworn_plate']=[a,b]
    G=ramp('#C07818','#E8A42C','#FFD45A','#FFF2B8',n=8); o['golden_sail_foil']=[facet(2510+i,16,G,3.4,1.2,20+30*i) for i in V4]
    return o
if __name__=='__main__':
    ws=sys.argv[1:] or [w for w in W if w in globals() and W[w].__module__=='__main__']
    for w in ws: print(w,len(out(w)))
