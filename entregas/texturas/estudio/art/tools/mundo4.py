"""mundo4.py: the famous systems. python3 mundo4.py [world...]"""
from plantas import *
import mundo3
from mundo3 import DIRT,CUT,TRL
FAM='trappist_1e trappist_1f proxima_b hardcloud hd_189733_b janssen twinshade draugr poltergeist daybreak farewell shallows endless_shelf gargantua_hole sirius_mirror tarval'.split()
def gr(o,k,top,dirt,sd,name,lo=2,hi=5): DIRT[k]=name; grass(o,k,top,dirt,sd,lo,hi)
def al(im,f):
    im=im.copy()
    for y in range(16):
        for x in range(16): p=im.getpixel((x,y)); im.putpixel((x,y),p[:3]+(f(x,y,sum(p[:3])/3),))
    return im
def logb(sd,R,P,wob=1.1,n=2): return [band(sd+i,R,1,0,P[i*5:]+P[:i*5],wob,.95,.2,(2,2)) for i in range(n)]
BP=[2.4,1,-.4,-2.6,1.6,.6,.1,-.7,-2.8,2.2,1.2,-2.4,1.3,.4,-.6,-2.6]
@world
def trappist_1e():
    o={}; D=ramp('#3A2C62','#564284','#7864A8',n=8)
    gv=[put(rock(4000+i,16,1.2,-10,[ramp('#241C42','#3E3468','#5C5088'),ramp('#2E2450','#4C4078','#6E6098')],.6,2.1,.6),i+3,['.d\ncb','d\nb'],{'b':'#3E9C98','c':'#68C8C0','d':'#B4F4EC'},2) for i in V4]; o['dusk_gravel']=gv
    so=[rock(4005+i,24,1.3,10,[ramp('#2E2450','#463870','#5E4E8C')],.35,1.4,.7) for i in V4]
    gr(o,'lilac_turf',[blades(4010+i,ramp('#5E3C74','#8C60A0','#B688C2','#DCB4E0',n=7),68,1.6,-.3,(4,5),flop=.35) for i in V4],so,4015,'lilac_turf_bottom')
    st=[put(lay(4020+i,D,(1,2,3),1.4,.7),i+3,['00\n.c','0\nc','000'],{'0':'#281C48','c':'#8C78BC'},4) for i in V4]; o['dusk_stone']=st
    a=rock(4030,14,1.5,10,[ramp('#A85C7C','#CC7C94','#F0A8B4')],.35,1.5,.6); b=rock(4031,14,1.5,-10,[ramp('#A85C7C','#CC7C94','#F0A8B4')],.35,1.5,.6); H={'0':'#3A1430','1':'#5E2444','d':'#FFD4D4','c':'#E89CAC'}
    o['singing_stone']=[stamp3(q,p,'.cc.\n1001\n1000\n.dd.',H) for q,p in((a,((2,3),(9,2),(6,10))),(b,((3,9),(10,8),(7,2))))]
    o['dusk_neodymium_ore']=[ore(st[0],301,['cd.cd\nbc.bc\nbc.bc\nab.ab\n0..0.','cdcd\nbcbc\nabab\n0.0.','dcdc\ncbcb\n.0.0'],'#221840','#B07488','#E0B0B8','#FFF0F0',5)]; o['dusk_gold_ore']=[ore(st[1],302,NUG,'#221840','#D09028','#F8CC50','#FFF6B4',6)]
    bk=ramp('#4A2A40','#74485C','#A47884',n=7); o['lean_log']=logb(4040,bk,BP); o['lean_log_top']=[rings(4045,bk,ramp('#B4787C','#D8A49C','#F4CCBC',n=6),9,7,.5)]; LG.add('lean_log')
    o['lean_leaves']=[foliage(4050+i,ramp('#9A3E50','#D0686C','#F49C88','#FFD0AC',n=7),['..cd\n.bcd\nabc.','.ccd\nbbc.\na...','bccd\n.abb'],30) for i in V4]; LV.add('lean_leaves'); return o
def stamp3(im,ps,p,R):
    for x,y in ps:
        for j,l in enumerate(p.split('\n')):
            for i,c in enumerate(l):
                if c in R: im.putpixel(((x+i)%16,(y+j)%16),rgb(R[c]))
    return im
@world
def trappist_1f():
    o={}; sl=[band(4100+i,ramp('#143E42','#22605E','#3A8274',n=7),1,3,[1.6,.7,0,-.8,-1.7,1.2,.5,-.4,-1.5,1.7,.8,.1,-1.6,.9,.1,-1],2.2,1,.2,(3,2)) for i in V4]; o['tide_silt']=sl
    gr(o,'mat_moss',[put(tuft(4110+i,10,ramp('#3A7048','#5C9A5E','#8CC480','#C4E8A0',n=8),1.0,vol=2.6),i+2,['e','de'],{'d':'#D4F4C0','e':'#F4FFE8'},3) for i in V4],sl,4115,'tide_silt',4,7)
    R1=ramp('#26392E','#456250','#6A8A6C','#96B08C',n=8); f=N(4120,8,8)
    def tw(i):
        def fn(x,y):
            a=(x+y+i*8)%16; b=(x-y+i*8)%16; ov=((x+y+i*8)//16+(x-y+i*8)//16+(y//8))%2; s=lambda t:(2.6 if t<1 else 1.2 if t<3 else .2 if t<5 else -1 if t<7 else None); va,vb=s(a),s(b); v=(va if va is not None else vb) if ov else (vb if vb is not None else va); return pk(R1,.5+f(x,y)*1.4 if v is None else 3.8+v+(f(x,y)-.5)*1.6)
        return new(fn)
    o['mat_root']=[tw(0),tw(1)]; o['mat_root_top']=[rings(4125,R1[:6],ramp('#4E6C54','#7A9A74','#AAC494',n=6),7.5,7.5,.4)]; LG.add('mat_root')
    ts=[lay(4130+i,ramp('#1E343C','#36586A' if 0 else '#365660','#5C8088','#9CBCB8',n=8),(2,2,3,1),1.4,.35) for i in V4]; o['tide_stone']=ts
    bk=ramp('#7A5432','#A87C4E','#D0A472',n=7); o['trunk_wood']=logb(4140,bk,BP,.8); o['trunk_wood_top']=[rings(4145,bk,ramp('#B48854','#D8B07C','#F4D8A8',n=6),7.5,8.5,1.2)]; LG.add('trunk_wood')
    o['tide_lithium_ore']=[ore(ts[0],311,['d.d.d\n.ccc.\n.bcb.\n..a..\n..0..','d..d\n.cc.\n.bb.\n..0.','.d.d\n.cc.\n.b0.'],'#142A30','#C87890','#F0B0BC','#FFF0F0',5)]; o['tide_zinc_ore']=[ore(ts[1],312,CUB,'#142A30','#B87C28','#E8B04C','#FFE8A8',5)]; return o
@world
def proxima_b():
    o={}; s0=[rock(4200+i,24,1.3,10,[ramp('#33141C','#54262E','#763C44')],.35,1.4,.7) for i in V4]; so=[put(cracks(s,i+2,['#160A10','#1E0E16'],3,(6,10)),i,['c'],{'c':'#8E5054'},3) for i,s in enumerate(s0)]; o['proxima_soil']=so
    gr(o,'proxima_velvet_turf',[blades(4210+i,ramp('#0E0911','#22141F','#3A2032','#5A3450',n=7),66,.8,-1,(3,5),('#A8708C',.22),flop=.5) for i in V4],so,4215,'proxima_soil',2,5)
    def oval(sd):
        P=seeds(10,sd,1.5,0); R_=ramp('#571C1E','#8A302E','#B4484A','#D87264',n=8); f=N(sd,8,8)
        def fn(x,y):
            d,dx,dy=min((dist((x+.5,y+.5),p,1.5,0)[:3] for p in P),key=lambda t:t[0]); return pk(R_,(1.4 if d>2.7 else 3.6-dx*.75-(1 if d>2.1 and dx>0 else 0))+(f(x,y)-.5)*1.4)
        return new(fn)
    st=[oval(4220+i) for i in V4]; o['proxima_red_stone']=st
    bk=ramp('#120C16','#2A1E32','#48364F','#6C5674',n=8)
    def arc(sd):
        f=N(sd,8,8); return new(lambda x,y:pk(bk,3+[2,.9,0,-1.8][int(math.hypot(((x+sd*5)%16)-7.5,(y%16)-20)*.94)%4]+(f(x,y)-.5)*1.7))
    o['fan_wood']=[arc(4230),arc(4231)]; o['fan_wood_top']=[rings(4235,bk,ramp('#4A2A48','#74466A','#A06C90',n=6),7.5,12,.6,.2)]; LG.add('fan_wood')
    def fl(op):
        def fn(x,y):
            d=math.hypot(x-7.5,17-y); a=math.degrees(math.atan2(x-7.5,17-y)); k=int((a+90)//(12 if op else 7)); return pk(ramp('#0C0810','#22182A','#3E2C48','#7A5678',n=8),(4.4 if k%2 else 1.8)+(2 if d>14.6 and op else 0)-(3 if d<4 else 0)+((x*7+y*3)%5==0)*.8)
        im=new(fn)
        if not op:
            for y in range(16):
                for x in range(16):
                    if abs(x-7.5)>1.5+y*0+(15-y)*.32+.5: im.putpixel((x,y),(0,0,0,0))
        else:
            for x,y in((0,0),(1,0),(0,1),(15,0),(14,0),(15,1),(0,15),(15,15),(1,15),(14,15),(0,14),(15,14)): im.putpixel((x,y),(0,0,0,0))
        return im
    o['fan_leaf']=[fl(True)]; o['fan_leaf_folded']=[fl(False)]; LV.update(('fan_leaf','fan_leaf_folded'))
    o['proxima_niobium_ore']=[ore(st[0],321,['eee.\nedce\necbe\n.ee0','ee.\ncbe\nbae\n.00'],'#3A1216','#4C6C94','#84A8CC','#E0F0FF',5)]
    for i,q in enumerate(o['proxima_niobium_ore']): o['proxima_niobium_ore'][i]=put(st[0],321,['eeee.\nedcbe\necbae\n0eee0','eee\ncbe\nbae\n000'],dict(zip('0abcde',('#3A1216','#36507A','#4C6C94','#84A8CC','#E0F0FF','#D8A448'))),5)
    o['resin_clot']=[put(so[0],322,['.cb.\ncdbb\nbbba\n.ba0','cb\nba\n.0','.c.\nbdb\nabb\n.a.'],oreramp('#1C0C10','#E89030','#A8541C','#FFE0A0'),5)]; o['proxima_copper_ore']=[ore(st[1],323,NUG+FLK[:1],'#3A1216','#30946C','#60D0A0','#D0FFE4',6)]; return o
@world
def hardcloud():
    o={}; o['packed_cloud']=[tuft(4300+i,8,ramp('#BCCCD8','#E2EAEE','#FFFFFF',n=7),1.2,vol=2.0) for i in V4]
    def arcs(sd):
        r=N(sd,3,3); f=N(sd+1,8,8); return new(lambda x,y:pk(ramp('#7E96AA','#A8BAC8','#D4E0E8',n=8),3.4+[1.8,.6,-.2,-.9,-1.9][int(math.hypot(x-7.5+(r(x,y)-.5)*5,(y+22)-(sd%4)*4)*.9)%5]+(f(x,y)-.5)*1.5))
    ci=[lay(4310+i,ramp('#7E96AA','#A8BAC8','#D8E4EC',n=8),(2,3,3,4),1.3,3.4) for i in V4]; o['cloud_ice']=ci
    o['thin_cloud']=[put(tuft(4320+i,8,ramp('#D8CCC0','#F0EAE2','#FFFFFF',n=7),1.2,vol=1.6),i+3,['00\n0c','0\nc','.0\n00\ncc'],{'0':'#BCA894','c':'#FFFFFF'},6) for i in V4]
    o['ammonia_frost']=[put(rock(4330+i,22,1.3,0,[ramp('#B08A66','#D4B08C','#F0D8BC')],.3,1.2,.7),i+2,['d...d\n.d.d.\nb.c.b\n.bcb.\n..c..','..d.\nd.cd\n.dc.\n.bcb','d.d\n.c.\nbcb'],{'b':'#D88A4A','c':'#F0B880','d':'#FFF0DC'},4) for i in V4]
    o['ammonia_ice_ore']=[ore(ci[0],331,['.cc.\nbcdc\nbbcb\n.ab.','cdb\nbba','.c\nbb\n.a'],'#90806E','#D07C38','#F0A868','#FFE4C0',6)]; o['cloud_quartz_ore']=[ore(ci[1],332,['..d..\n.cdc.\nddddd\n.cdb.\n..d..','.d.\nddd\n.d0','d.d\n.c.\nd.b'],'#6E8498','#C8D0D8','#E8F0F4','#FFFFFF',6)]; return o
@world
def hd_189733_b():
    o={}; B=ramp('#0A2468','#164098','#2E62C0','#6C9CE4',n=8)
    gp=[put(rock(4400+i,12,2.6,2,[B],.3,1.8,.6),i+3,['.ddd.\nd000d\n.000.','ddd\n000','.dd\nd00'],{'0':'#081C54','d':'#88B4F0'},5) for i in V4]; o['glass_pumice']=gp
    pal=[ramp('#3C78C4','#5C9CE4','#8CC4F8',n=5),ramp('#1C4CA4','#2A6ED8','#5494EC',n=5),ramp('#94C4E8','#C8ECFF','#F0FCFF',n=5),ramp('#D8A868','#FFD9A0','#FFF0D0',n=5)]
    def vit(sd):
        P=seeds(9,sd,1.2,.5); r=random.Random(sd); q=[r.choices(pal,(4,3,2,1.2))[0] for _ in P]
        def fn(x,y):
            D=sorted((dist((x+.5,y+.5),p,1.2,.5)[:3]+(i,) for i,p in enumerate(P)),key=lambda t:t[0]); return '#0C2050' if D[1][0]-D[0][0]<.75 else pk(q[D[0][3]],2+(1.6 if D[0][1]*.6-D[0][2]*.8>1 else -.8 if D[0][2]>1 else 0))
        return al(new(fn),lambda x,y,p:255 if p<60 else 185)
    o['vitral_glass']=[vit(4410+i) for i in V4]; TRL.add('vitral_glass')
    o['cobalt_haze_block']=[put(tuft(4420+i,9,ramp('#040C28','#0A1E58','#183C88','#3060B0',n=8),1.5,vol=2.1),i+2,['d','c'],{'c':'#5080D0','d':'#A8C8FF'},4) for i in V4]
    o['pumice_beryllium_ore']=[ore(gp[0],341,['.cd\n.bc\n.bc\n.ab\n.0.','dc..\nbcb.\n.bcb\n..ba\n...0','cd\nbc\nab\n0.'],'#06163C','#38A494','#78DCC8','#E8FFF8',6)]; o['rain_glass_drift']=[ore(gp[1],342,['..d\n.dc\ndcb\ncb.\na..','.d\ndc\nb.','...d\n..dc\n.cb.\nca..'],'#06163C','#5CA0E0','#A8D8FC','#FFFFFF',7)]; return o
@world
def janssen():
    o={}; G=[ramp('#141118','#2B2731','#4C4654','#8A8494',n=8)]; gr_=[lay(4500+i,G[0],(1,1,2,2),1.7,2.2) for i in V4]; gr_=[band(4500+i,G[0],1,2,[2.6,.8,-.2,-1.4,.9,.2,-.6,-1.8,1.8,.4,-.4,-1.6,.6,-.3,-1.2,-1.9],1.8,1,.3,(2,2)) for i in V4]; o['graphite_rock']=gr_
    def slag(sd):
        a=facet(sd,9,ramp('#2C1416','#5A2822','#8A3E2C',n=7),2.6,1.2,40); P=seeds(9,sd,1.2,math.radians(40)); 
        def fn(x,y):
            D=sorted((dist((x+.5,y+.5),p,1.2,math.radians(40))[:3]+(i,) for i,p in enumerate(P)),key=lambda t:t[0]); return pk(ramp('#E05418','#FF9A28','#FFE08C',n=4),2.6-D[0][0]*.8) if D[0][3]==sd%9 else '#%02X%02X%02X'%a.getpixel((x,y))[:3]
        return new(fn)
    o['facet_slag']=[slag(4510+i) for i in V4]
    o['cinder_glass']=[al(put(facet(4520+i,7,ramp('#544E5C','#7C7484','#A8A0B0',n=7),1.7,1.8,20),i+2,['.dd.\nd..c\n.cc.','.dc\nd.c\n.b.'],{'b':'#5C5664','c':'#8C8494','d':'#D0C8D8'},4),lambda x,y,p:215) for i in V4]; TRL.add('cinder_glass')
    o['diamond_lattice']=[al(facet(4530+i,13,ramp('#5CA0C4','#98D0EC','#D4F2FF','#FFFFFF',n=8),3.2,1.5,70),lambda x,y,p:235) for i in range(3)]; TRL.add('diamond_lattice')
    o['janssen_rhenium_ore']=[ore(gr_[0],351,['.cd.\nccdb\nbcba\n.a0.','cd\nba','.c.\ncdb\n.a.'],'#0C0A10','#A48C7C','#DCC8B4','#FFF8EC',6)]
    v=cracks(gr_[1],3,['#08070A','#120F16','#0C0A10'],3,(12,16),lit='#D8500F'); v2=cracks(gr_[2],8,['#08070A','#120F16','#0C0A10'],3,(12,16),lit='#A85028'); o['janssen_graphite_vein']=[v,v2]
    o['janssen_diamond_ore']=[ore(gr_[3],352,['..d..\n.dcb.\ndccba\n.bba.\n..a..','.d.\ndcb\n.a.','d\nb'],'#0C0A10','#48A8CC','#98E0F4','#FFFFFF',7)]; return o
@world
def twinshade():
    o={}; W_=ramp('#DCC8B4','#F2E6D8','#FFFFFF',n=7)
    def hx(i):
        f=N(4600+i,8,8)
        from gerados import hexg
        def fn(x,y): b=hexg(x,y); e=b[1][0]-b[0][0]; return pk(W_,6.2 if e<1 else 1.4 if e<2 and b[0][3]+b[0][4]<0 else 3.4+(f(x,y)-.5)*1.8)
        return new(fn)
    def big(i):   # one raised hexagon per tile, half cells on the sides so neighbours close the pattern
        f=N(4600+i,8,8)
        def fn(x,y):
            D=[]
            for cx,cy in((0,0),(16,0),(0,16),(16,16),(8,8)): dx,dy=abs(x+.5-cx),abs(y+.5-cy); D.append((max(dx,dx*.5+dy*.866*1.0),cx,cy))
            D.sort(); e=D[1][0]-D[0][0]; dx,dy=x+.5-D[0][1],y+.5-D[0][2]; return pk(W_,6.3 if e<1.3 else (1.3 if dx+dy<0 else 3) if e<2.6 else 3.6+(f(x,y)-.5)*2.4)
        return new(fn)
    o['hex_salt']=[big(i) for i in V4]
    sr=[lay(4610+i,ramp('#C48C7C','#E8BEAC','#FCE8DC',n=8),(2,3,4),1.4,2.2) for i in V4]; o['salt_rock']=sr
    o['ivory_sand']=[dune(4620+i,ramp('#D8B890','#EED6B4','#FFF2DC',n=6),2,1.2,slope=1,jit=1.2) for i in V4]
    o['ivory_sandstone']=[lay(4630+i,ramp('#B8845C','#DCAC84','#F6D2AC',n=8),(1,2,3,2),1.4,3.6) for i in V4]
    fr=[band(4640+i,ramp('#6E4638','#A06C56','#CC9480','#F0C4B0',n=8),1,0,[2.6,1.4,-2.4,-1,.2,2.4,1,-2.6,-1.2,2.8,1.6,.4,-2.2,-.8,2,-2.4],1.3,.9,.15,(3,2)) for i in V4]; o['fin_rock']=fr
    o['fin_thorium_ore']=[put(ore(fr[0],361,NUG[1:],'#3A221A','#2C2C34','#686C78','#C8CCD8',6),9,['g','g'],{'g':'#7CD468'},6)]; o['twin_salt_ore']=[put(sr[0],362,['.dcC.\ndcbCB\ncbaBA\n.a0A.','dcC\ncbB\n.0A','cC\nbB'],{'0':'#9C6858','a':'#D06C20','b':'#EC9040','c':'#FFBC74','d':'#FFECD0','A':'#8C1C3C','B':'#C83A5A','C':'#F07C8C'},5)]; return o
@world
def draugr():
    o={}; o['grave_dust']=[band(4700+i,ramp('#2E3A36','#47544F','#687871',n=7),1,-2,[1.5,.4,-.3,.2,-1.7,1.2,.1,-.4,.3,-1.6,.8,.2,-.3,.5,-.6,-1.2],1.4,1.2,.5,(4,4)) for i in V4]
    rv=[put(rock(4710+i,13,1.5,65,[ramp('#121916','#242E2A','#3E4C47')],.4,1.6,.6),i+3,['..c\n.cb\ncb.\nb..','.c\ncb\nb.','c.\nb\nb'],{'b':'#6A766C','c':'#A4AE9C'},4) for i in V4]; o['revenant_rock']=rv
    o['pale_ash_turf']=[put(tuft(4720+i,12,ramp('#8C988C','#B2BEB2','#D8E0D4',n=7),1.4,vol=1.5),i+2,['c.c\n.b.','b.c\nbb.','.c.c\n.bb.'],{'b':'#6C6A50','c':'#948C68'},4) for i in V4]
    base=[facet(4730+i,7,ramp('#4A7860','#74A08A','#A4CCB4',n=7),1.8,1.7,20) for i in range(3)]; sil=['.00.\n.00.\n0000\n0.00\n.00.\n.0.0','00..\n0000\n..00','.0.\n000\n.0.\n0.0']
    o['fused_bone_glass']=[al(put(b,i+4,sil,{'0':'#345648'},2),lambda x,y,p:220) for i,b in enumerate(base)]; TRL.add('fused_bone_glass')
    o['draugr_osmium_ore']=[ore(rv[0],371,CUB,'#0C1210','#4C6C94','#84A4CC','#DCECFF',6)]; o['draugr_bone_ore']=[ore(rv[1],372,['dc..cd\ncccccb\nbb..ba','.cdc.\nc0.0b\nc.0.b\n.bba.','cd.\n.cc\n..b'],'#0C1210','#A8A48C','#D8D4BC','#F8F6E4',4)]; return o
@world
def poltergeist():
    o={}; sl0=[lay(4800+i,ramp('#1E1030','#38225A' if 0 else '#352150','#563A7C','#7E5CA8',n=8),(1,2,2,2,3),1.4,4.2) for i in V4]; o['lodestone_slate']=sl0
    so=[rock(4805+i,22,1.3,10,[ramp('#1E1230','#342050','#4E3470')],.35,1.4,.7) for i in V4]
    gr(o,'haunt_moss',[blades(4810+i,ramp('#3A2256','#603E88','#8E64B4','#C8A0E4',n=7),72,.0,-1,(4,6),flop=.35) for i in V4],so,4815,'haunt_moss_bottom',2,6)
    o['iron_filing_sand']=[put(rock(4820+i,30,1.2,0,[ramp('#2E2A38','#4A4656','#6A6678')],.25,1.2,.7),i+3,[['d\nc\nb'],['..d\n.c.\nb..'],['bcd'],['b..\n.c.\n..d']][i],{'b':'#7A768A','c':'#A8A4B8','d':'#DCD8EC'},9) for i in V4]
    o['hovering_brick']=[bricks(ramp('#74668A','#9A8AA8','#C4B6D0',n=7),4830+i,2,8,8,'#E8D440') for i in range(2)]
    o['polter_gadolinium_ore']=[ore(sl0[0],381,NEE+['d\nc\nb\na\n0'],'#160A24','#8C90A8','#C8CCE0','#FFFFFF',6)]; o['polter_static_ore']=[ore(sl0[1],382,['..d\n.dc\ndcdc\n..cb\n.cb.\n.b..','.d\ndc\n.dc\n.b.','d.\ncd\nb.'],'#160A24','#D0A820','#F8E448','#FFFFD0',5)]; return o
@world
def daybreak():
    o={}; o['hope_dust']=[rock(4900+i,28,1.4,-15,[ramp('#B88A5A','#D8AC78','#F2D4A8'),ramp('#C4925E','#E2B884','#FBE2BC')],.3,1.35,.8,(3,1)) for i in V4]
    so=[rock(4905+i,24,1.3,10,[ramp('#46301F','#684A38','#8A6850')],.35,1.4,.7) for i in V4]
    def st(i,n): return put(put(so[i%4],i+7,['.d\ncd\nc.','d.d\n.c.\n.c.','d\nc'],{'c':'#5C9048','d':'#A0D084'},n),i+40,['d'],{'d':'#C8EC9C'},n//3+1)
    gr(o,'living_soil',[blades(4910+i,ramp('#4E7A3C','#76A85C','#A4CC80','#D0EEA8',n=7),44,.8,-1,(3,4),base=so[i],flop=.8) for i in V4],so,4915,'living_soil_bottom',2,4)
    for k,n in((1,5),(2,10)): o[f'living_soil_early_{k}']=[st(i+k*4,n) for i in range(3)]
    ds=[lay(4920+i,ramp('#98683E','#C48E60','#E8BC8C',n=7),(2,3,4),1.0,2.0) for i in V4]; o['daybreak_stone']=ds
    o['daybreak_scandium_ore']=[put(ds[0],391,['.cde\nbcd.\nab..','..e\n.dc\ncb0','cde\nab.'],{'0':'#6E4A2C','a':'#8C8C94','b':'#B0B4BC','c':'#D4D8DC','d':'#F4F6F8','e':'#FFE068'},6)]
    o['daybreak_iron_ore']=[ore(ds[1],392,NUG,'#6E4A2C','#A85838','#D88460','#FFD0B0',7)]; o['daybreak_coal_ore']=[ore(ds[2],393,FLK+NUG[:2],'#5A3C24','#282420','#48423C','#7C746C',6)]; return o
@world
def farewell():
    o={}; cl=[put(rock(5000+i,16,1.8,8,[ramp('#5C2A18','#7E3E26','#A65E3E')],.3,1.4,.6),i+3,['c.b','cb'],{'b':'#5A2816','c':'#C07C58'},3) for i in V4]; o['farewell_clay']=cl
    lf=['..d..\n.cdc.\nccdcc\n.bcb.\n..b..','cd.\nbcd\n.bc\n..b','.cc.\nbddc\n.bb.']
    def lit(sd):
        r=random.Random(sd); im=new(lambda x,y,f=N(sd,8,8):pk(ramp('#7A3A1C','#96501F',n=3),f(x,y)*2)); RR=[ramp('#B4641E','#E09430','#F8C458','#FFE8A0',n=5),ramp('#96481C','#C06C28','#E49440','#F8C078',n=5),ramp('#D0A03C','#ECC45C','#FCE08C','#FFF6CC',n=5)]
        for a,b in [q for l in range(3) for q in seeds(8,sd*5+l,1,0)]:
            p=r.choice(lf).split('\n'); R=r.choices(RR,(4,3,2))[0]
            for j,l in enumerate(p):
                for i,c in enumerate(l):
                    if c!='.': im.putpixel((int(a+i)%16,int(b+j)%16),rgb(pk(R,'abcd'.index(c)+r.choice((0,0,.6)))))
        return im
    gr(o,'leaf_litter_turf',[lit(5010+i) for i in V4],cl,5015,'farewell_clay',2,4)
    o['amber_silt']=[band(5020+i,ramp('#A4662C','#CE8C44','#F0B878',n=7),1,3,[1.8,.6,-.2,-1.2,1.4,.4,-.5,-1.8,1.1,.2,-.8,1.6,.5,-.3,-1.5,-.2],3.0,.8,.15,(2,2)) for i in V4]
    def mos(sd):
        r=random.Random(sd); im=new(lambda x,y:'#8E8068'); C_=ramp('#AC9C82','#CCBCA4','#ECE0CC',n=6)
        bl=r.randint(0,24); k=0
        for j in range(5):
            for i in range(5):
                x0,y0=i*3+(i>2),j*3+(j>2); t=r.uniform(1.4,4)
                for y in range(3 if 0 else 2+(j%2==0 and j<4)*0+1*(j in(2,))):
                    for x in range(2+1*(i in(2,))): 
                        c=pk(C_,t+(1 if x+y==0 else -.4)); 
                        if k==bl: c=('#A8C0E8','#7C98CC','#5C78AC','#6C88BC')[min(3,x+y)]
                        if x0+x<16 and y0+y<16: im.putpixel((x0+x,y0+y),rgb(c))
                k+=1
        return im
    o['avenue_tile']=[mos(5030+i) for i in V4]
    o['farewell_technetium_ore']=[ore(cl[0],401,['.ccc.\nbddcb\n.aaa0','ccd\nabb\n.00','cd\nba'],'#3A180C','#7C90B8','#B8CCEC','#F4FBFF',6)]; o['farewell_redstone_ore']=[ore(cl[1],402,['c....\nbc.c.\n.bcb.\n..b..\n.a.b.\na...a','.c.c\n..b.\n.b.a','c.\nbc\na.'],'#3A180C','#B81C14','#F04030','#FFA890',6)]
    bk=ramp('#5C5854','#868078','#B4ACA0',n=7); o['pulse_maple_log']=logb(5040,bk,BP,1.0); o['pulse_maple_log_top']=[rings(5045,bk,ramp('#9C8C74','#C4B498','#E8DCC0',n=6),7,8,.5)]; LG.add('pulse_maple_log')
    o['pulse_maple_leaves']=[foliage(5050+i,ramp('#8C4C14','#D08828','#F4BC48','#FFE898',n=7),['..d..\n.cdc.\nbcdcc\n.abb.','.dc.\nccbb\n.ba.','cd\nbc\n.a'],24) for i in V4]; LV.add('pulse_maple_leaves'); return o
@world
def shallows():
    o={}; o['ripple_sand']=[band(5100+i,ramp('#5E7C82','#86A2A4','#BCD0CA',n=7),0,1,[1.9,1.1,-.2,-1.8,1.6,.6,-.8,-1.9,2,1,-.3,-1.7,1.5,.4,-.9,-1.9],1.5,.7,.1,(2,2)) for i in V4]
    ws=[cracks(rock(5110+i,7,2.2,-8,[ramp('#2A3C44','#48606A','#6C8690',n=7)],.2,1.7,.5),i+3,['#9CB8BC','#7C9CA4','#C4D8D4'],2,(9,14)) for i in V4]; o['wave_stone']=ws
    o['foam_crust']=[put(tuft(5120+i,13,ramp('#C0CCC4','#E0E6DC','#FFFFFA',n=7),1.0,vol=1.6),i+3,['.cc.\nc00c\n.cc.','cc\n0c','0'],{'0':'#94A8A4','c':'#FFFFFF'},5) for i in V4]
    o['wave_hafnium_ore']=[ore(ws[0],411,NUG,'#1C2C34','#8C7C54','#C8B480','#FFF4CC',6)]; o['wave_prismarine_ore']=[ore(ws[1],412,['d.d.d\n.ccc.\ndcdcd\n.cbc.\nd.b.d','.d.\ndcd\n.d.','d.d\n.c.\nd.b'],'#1C2C34','#5C9C94','#A0D8CC','#F0FFF8',5)]; return o
@world
def endless_shelf():
    o={}; o['light_beam_block']=[band(5200+i,ramp('#5A3A18','#A06C30','#E0A858','#FFE4AC','#FFFBEC',n=10),1,0,[4.5,1,-3,-4,3,.5,-3.6,4.4,2,-2.8,-4,3.6,-3.4,1.6,4.5,-3.8],.35,.8,.12,(2,3)) for i in V4]
    def mem(i):
        w=[3,2,4,2,3,2]; xs=[]; 
        for k,q in enumerate(w): xs+=[(k,j,q) for j in range(q)]
        r=random.Random(5210+i); h=[r.randint(1,4) for _ in w]; b=[r.randint(6,11) for _ in w]
        def fn(x,y):
            k,j,q=xs[x]; return '#C8DEF8' if y==h[k] or (y>h[k] and j==0) else '#FFE4AC' if y in(b[k],b[k]+1) and 0<j<q else '#88A8D4' if y==15 or (j==q-1 and y>h[k]) else '#A8C8F0'
        return al(new(fn),lambda x,y,p:200 if p>215 else 170 if y==15 or y==h[xs[x][0]] else 125 if xs[x][1]==0 else 60)
    o['memory_glass']=[mem(i) for i in range(3)]; TRL.add('memory_glass')
    bp=[lay(5220+i,ramp('#C0A678','#E6D6B0','#FFF8E6',n=8),(1,1,2,1,2),1.9,.5) for i in V4]; o['blank_page_block']=bp
    o['loose_thread_knot']=[ore(bp[0],421,['.cdc..\nc...bd\nb.cdc.\n.bb.b.\nc..ba.','cd.\nb.c\n.ba','.dc\nc.b'],'#A08454','#B87C20','#E8B040','#FFE8A0',4)]; o['faded_page_stack']=[put(bp[1],422,['ccccc\nb.b.b\nccccc\nbb.b.','cccc\nb.bb\ncccc','ccc\n.bb'],{'b':'#5C74A4','c':'#A8C0E4'},5)]; return o
@world
def gargantua_hole():
    o={}; ds=[band(5300+i,ramp('#2E100A','#5E2412','#8E4220','#D8782A','#FFC874',n=9),1,4,[-1,.2,-1.6,3.6,.4,-.8,-2,.6,-.4,-1.8,4.4,1,-1,-1.6,.3,-.6],2.6,1.1,.35,(2,2)) for i in V4]; o['disk_slag']=ds
    def drops(sd):
        im=Image.new('RGBA',(16,16)); r=random.Random(sd); base=new(lambda x,y:pk(ramp('#B8702C','#E8A050','#FFD08A','#FFF4D8',n=8),2.4+(N(sd,8,3)(x,y)-.5)*3))
        S_={'0':'#8C4C18','a':'#C47830','b':'#EEAC5C','c':'#FFDC9C','d':'#FFFFF0'}; return al(put(base,sd,['.dcccbb..\ndccccbbbaa\n.bbbbaa0..','.dccbb.\ndccbbaa\n.baa0..','dccba\n.ba0.'],S_,4),lambda x,y,p:215)
    o['stretched_glass']=[drops(5310+i) for i in range(3)]; TRL.add('stretched_glass')
    o['horizon_stone']=[rock(5320+i,12,1.5,-20,[ramp('#030203','#0A070C','#17111A')],.4,1.5,.6) for i in V4]
    hs=o['horizon_stone'][0].copy(); f=N(5325,8,2)
    for x in range(16):
        for y in range(4):
            c=['#FFF0C8','#FFD08A','#B8702C','#4A2410'][y]
            if y<2 or f(x,y)>.35: hs.putpixel((x,y),rgb(c))
    o['horizon_stone_edge']=[hs]
    o['disk_event_ore']=[ore(ds[0],431,['.dccd.\nc0000b\n000000\nc0000b\n.dbba.','.dc.\nd00b\nc00b\n.ba.'],'#000000','#B86820','#F0A848','#FFE4A4',4)]
    o['disk_iridium_ore']=[put(ore(ds[1],432,['.cdc\ncbb.','cdcd\n.bb0','.cd\ncb.'],'#1E0A06','#8C90B4','#C4C8E4','#FFFFFF',6),5,['x','y','z'],{'x':'#C8A0E8','y':'#90E0D8','z':'#F090B0'},7)]; return o
@world
def sirius_mirror():
    o={}; f=N(5400,8,8)
    o['mirror_metal']=[new(lambda x,y,i=i:'#8AA2C4' if min(15-x,15-y)==0 else '#F8FCFF' if min(x,y)==0 or (x+y+i*5)%16 in(4,) else pk(ramp('#E4F0FA','#C4D6EA','#98B0D0',n=9),y*.5+(0 if (x+y+i*5)%16!=5 else -1.6)+(N(5400,8,8)(x,y)-.5)*.9)) for i in range(3)]
    o['brushed_alloy']=[band(5410+i,ramp('#4A608A','#7088B0','#9CB2D2',n=8),0,1,[random.Random(i*30+k).uniform(-1.9,1.9) for k in range(16)],0,.8,.35,(4,8)) for i in range(2)]+[band(5414+i,ramp('#4A608A','#7088B0','#9CB2D2',n=8),1,0,[random.Random(i*37+k+9).uniform(-1.9,1.9) for k in range(16)],0,.8,.35,(8,4)) for i in range(2)]
    CR_=ramp('#18223E','#2E3E64','#4C6090','#7C94C4',n=8)
    def cr(i):
        g=N(5420+i,8,8); return new(lambda x,y:pk(CR_,3.2+(2 if (x in(5,10) or y in(5,10)) and not(x<5 and y<5) and 0 else 0)+(lambda c:(2.2 if (x==6 and (y<6 or y>9)) or (y==6 and (x<6 or x>9)) else -2.6 if (x==9 and (y<6 or y>9)) or (y==9 and (x<6 or x>9)) else 1.0 if c else -.6))(6<=x<=9 or 6<=y<=9)+(g(x,y)-.5)*1.6))
    ca=[cr(i) for i in V4]; o['core_alloy']=ca
    o['blue_oxide']=[rock(5430+i,26,1.6,-20,[ramp('#142C70','#2850A8','#5488D8')],.35,1.6,.8) for i in V4]
    o['mirror_rhodium_ore']=[ore(ca[0],441,FLK,'#101830','#98A8C4','#D0DCF0','#FFFFFF',6)]; o['mirror_lapis_ore']=[ore(ca[1],442,['cd.cd.cd\nba.ba.ba','cd.cd\nba.ba','cd\n..\ncd'],'#101830','#2458D0','#5C94FF','#D0E4FF',5)]; return o
@world
def tarval():
    o={}; so=[band(5500+i,ramp('#321A34','#4C2C4A','#6E466A',n=7),1,2,[1.4,.3,-.3,-1.7,.8,.2,-.4,.3,-1.8,1.6,.4,-.2,.2,-1.6,1,-.5],3.4,1.3,.35,(3,3)) for i in V4]; o['tarval_plum_soil']=so
    def shell(sd):   # growth lines: arcs fan out from the block's foot, so neighbours read as scallops
        g=N(sd,8,8); return new(lambda x,y:pk(ramp('#4C2438','#7A4A5C','#A87084','#D4A0A8',n=8),3.3+[2,1,.1,-.6,-2][int(math.hypot((x-7.5)*.95,(17-y))*.86+sd%5*0)%5]-(1.4 if math.hypot((x-7.5)*.95,17-y)>16.4 else 0)+(g(x,y)-.5)*1.7))
    ss=[shell(5510+i) for i in V4]; o['tarval_shell_stone']=ss
    gr(o,'tarval_verdigris_grass',[blades(5520+i,ramp('#2C5A4C','#4C8C78','#78B49C','#A8D8C0',n=7),68,1.0,-.9,(4,5),('#DC9C5C',.3),flop=.6) for i in V4],so,5525,'tarval_plum_soil',3,6)
    o['tarval_felt_moss']=[tuft(5530+i,15,ramp('#4A3852','#6C5674','#92789A',n=7),1.0,vol=1.5) for i in V4]
    def lis(i):
        g=N(5540+i,8,8); G_=ramp('#264C40','#4C8C78','#84C0A8',n=8)
        im=new(lambda x,y:pk(G_,3.4+2.2*math.cos((x-5)/16*2*math.pi)+(g(x,y)-.5)*1.6-(2 if y==15 else 0)+(1.5 if y==0 else 0))); 
        for y in(3,8,13) if i==0 else(2,7,12):
            for x in(2,6,10,14) : im.putpixel((x,y),rgb('#142A24')); im.putpixel((x,(y+1)%16),rgb('#D89C60')); im.putpixel((x-1,y),rgb('#B87840'))
        return im
    o['tarval_listening_copper']=[lis(0),lis(1)]
    o['tarval_copper_ore']=[ore(ss[0],451,['.cdc.\nc...b\nd.c.b\nc...a\n.bba.','.dc.\nc..b\nb..a\n.ba.','cd\nba'],'#38182A','#3C9478','#6CCCA8','#D8FFEC',5)]; o['tarval_silver_ore']=[ore(ss[1],452,FLK,'#38182A','#74707C','#A8A4B0','#E0DCE8',6)]; return o
if __name__=='__main__':
    for w in sys.argv[1:] or FAM: print(w,len(out3(w)))
