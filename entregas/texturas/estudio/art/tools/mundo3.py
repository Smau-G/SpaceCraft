"""mundo3.py: the Earth cousins. Adds turf (top/side), logs and leaves to the kit of mundo.py/mundo2.py. python3 mundo3.py [world...]"""
from mundo2 import *
def hexes(c,n=6,k=1.0):
    """spec colours (base, dark, light, darkest or accent) -> ramp ordered by light"""
    L=sorted(c,key=lambda h:sum(rgb(h)[:3])); return ramp(*L,n=n)
def blades(sd,R,n=70,dx=1,dy=-1,L=(3,4),tip=None,base=None,flop=.5):
    """turf seen from above: short strokes thrown over each other, each one dark at the foot and light at the tip"""
    r=random.Random(sd); f=N(sd,6,6); im=base.copy() if base else new(lambda x,y:pk(R,(len(R)-1)*.3+(f(x,y)-.5)*2)); P=seeds(n,sd,1,0); r.shuffle(P)
    for px_,py_ in P:
        l=r.randint(*L); t=r.uniform(-.8,.8); x,y=px_,py_; ax,ay=dx+r.uniform(-flop,flop),dy+r.uniform(-flop,flop); m=max(abs(ax),abs(ay)) or 1
        for i in range(l):
            c=pk(R,(len(R)-1)*(.28+.62*i/(l-1))+t)
            if tip and i==l-1 and r.random()<tip[1]: c=tip[0]
            im.putpixel((int(x)%16,int(y)%16),rgb(c)); x+=ax/m; y+=ay/m
    return im
def fringe(dirt,top,sd,lo=2,hi=5,hang=None,R=None):
    """side of a turf block: the turf hangs over the soil in tongues of uneven length with a shadow under them"""
    r=random.Random(sd); im=dirt.copy(); h=[]; cur=r.randint(lo,hi)
    for x in range(16): cur=max(lo,min(hi,cur+r.choice((-2,-1,-1,0,1,1,2)))) if x%2==0 or r.random()<.35 else cur; h.append(cur)
    for x in range(16):
        for y in range(h[x]): im.putpixel((x,y),top.getpixel((x,y)))
        q=im.getpixel((x,h[x])); im.putpixel((x,h[x]),tuple(int(v*.62) for v in q[:3])+(255,))
        t=top.getpixel((x,h[x]-1)); im.putpixel((x,h[x]-1),tuple(int(v*.82) for v in t[:3])+(255,))
    return im
def rings(sd,bark,wood,cx=7.5,cy=7.5,gap=1.0,sq=.6):
    """log end: bark rim, year rings that follow the square, off-centre heart"""
    f=N(sd,6,6); r=random.Random(sd); tone=[r.uniform(-.7,.7) for _ in range(20)]
    def fn(x,y):
        e=min(x,y,15-x,15-y)
        if e==0: return pk(bark,(len(bark)-1)*(.65 if (x+y)%3 else .3)+(f(x,y)-.5)*2)
        d=(1-sq)*math.hypot(x-cx,y-cy)+sq*max(abs(x-cx),abs(y-cy)); k=d/(gap+1); w=k%1
        return pk(wood,(len(wood)-1)*.55+tone[int(k)]+(-1.7 if w<.5 and e>0 else .7)+(f(x,y)-.5)*.9-(1.2 if e==1 else 0))
    return new(fn)
def foliage(sd,R,pats,n=26,tip=None,gap=.35):
    """leaves: overlapping leaf shapes from dark (behind) to light (front); what no leaf covers stays open"""
    r=random.Random(sd); im=Image.new('RGBA',(16,16)); 
    for layer in range(3):
        P=seeds(n//3+(layer==0)*3,sd*3+layer,1,0)
        for a,b in P:
            p=r.choice(pats).strip('\n').split('\n'); t=layer*1.3-1.1+r.uniform(-.5,.5)
            for j,l in enumerate(p):
                for i,c in enumerate(l):
                    if c=='.': continue
                    v=(len(R)-1)*.42+t+dict(a=-1.2,b=0,c=1.1,d=2)[c] if c in'abcd' else 0
                    im.putpixel((int(a+i)%16,int(b+j)%16),rgb(tip) if c=='t' and tip and layer>0 else rgb(pk(R,v)))
    return im
GR={}; LG=set(); LV=set()   # what needs its own model shape
def grass(o,k,top,dirt,sd,lo=2,hi=5):
    o[k+'_top']=top; o[k+'_side']=[fringe(dirt[i%len(dirt)],top[i%len(top)],sd+i,lo,hi) for i in range(len(top))]; GR[k]=dirt
SP={}
@world
def kepler_452b():
    o={}; G=ramp('#4E5A28','#6E7C3C','#8E9C54','#AEB878',n=7); L=[rock(3000+i,26,1.2,-15,[ramp('#38291A','#544029','#735A3C'),ramp('#40301F','#5E4930','#7C6446')],.3,1.4,.7,(3,1)) for i in V4]
    L=[put(l,i+2,['cd\nbc','d\nc','c'],{'b':'#7E6A50','c':'#A08C6C','d':'#C8B690'},4) for i,l in enumerate(L)]; o['k452_loam']=L
    rt=[put(l,i+9,['.cc..\nc..cb\n....b','cb\n.cb\n..b','..c\n.cb\ncb.'],{'c':'#A08A62','b':'#6E5838'},3) for i,l in enumerate(L)]
    grass(o,'k452_olive_turf',[blades(3010+i,G,74,1.4,-.5,(3,5),flop=.45) for i in V4],rt,3015)
    o['k452_iron_loam']=[cracks(rock(3020+i,24,1.5,10,[ramp('#6E3820','#8E4E2E','#B26C46'),ramp('#7C4226','#9C5836','#BE7A52')],.3,1.35,.7,(3,1)),i+3,['#5A2A18','#6A331E'],2,(5,9)) for i in V4]
    g0=[rock(3030+i,20,1.15,20,[ramp('#887A6C','#A8988A','#C6B8AA'),ramp('#7A7270','#989290','#B8B4B2'),ramp('#987E70','#B89C8C','#D4BCAC')],.3,1.6,.7,(3,2,1)) for i in V4]
    o['k452_old_granite']=[put(q,i+4,['0','00','0\n0'],{'0':'#5E544C'},6) for i,q in enumerate(g0)]
    o['k452_shell_sand']=[put(rock(3040+i,34,1.5,-10,[ramp('#D2C4A4','#E2D6BA','#F2E8D2')],.2,1.1,.7),i+5,['.cd\nccb\n.b.','dc\n.b','cd'],{'b':'#C88C84','c':'#E8B4A8','d':'#FAD8CC'},4) for i in V4]
    bk=ramp('#46321F','#644A31','#82664A',n=7)
    pr=[2,1.2,.3,-.8,-2.4,1.9,1,-.2,-2.3,2,1.3,.5,-.3,-1.2,-2.6,.2]
    o['k452_barrel_log']=[band(3050+i,bk,0,1,pr,.75,1.0,.15,(3,2)) for i in range(2)]; o['k452_barrel_log_top']=[rings(3055,bk,ramp('#8A6A44','#AE8C60','#CCAC7E',n=6),gap=.25)]; LG.add('k452_barrel_log')
    o['k452_table_leaves']=[foliage(3060+i,ramp('#3C4A1C','#5C6C2C','#7E8E42','#A2B060',n=7),['.ccd\nbbcc\n.aab','ccd.\nabbc','.cd\nbbc\naa.'],30) for i in V4]; LV.add('k452_table_leaves')
    return o
@world
def kepler_442b():
    o={}; S=[rock(3100+i,24,1.3,15,[ramp('#20150F','#36251B','#503A2B'),ramp('#281A13','#402D22','#5A4334')],.35,1.4,.7,(3,1)) for i in V4]
    o['k442_root_soil']=[put(cracks(s,i+2,['#8E7454','#A88C68','#6E563C'],3,(7,12)),i+6,['cb\n.b'],{'c':'#B89C74','b':'#7A6246'},2) for i,s in enumerate(S)]
    lf=['.ccd.\nbcdcb\n.bbb.\n..a..','.cd.\nbcdc\nabbb\n.a..','cd.\nbcd\n.bb\n..a','..d.\n.cdc\nbcb.\nab..']
    def litter(sd):
        r=random.Random(sd); im=new(lambda x,y,f=N(sd,8,8):pk(ramp('#5A2E1C','#74402A',n=3),f(x,y)*2)); RR=[ramp('#6E3820','#94502C','#BA7042','#DC9A62',n=5),ramp('#7A2E1E','#A0452C','#C2603E','#E08C5C',n=5),ramp('#84542A','#AC743A','#CE964E','#EEBE74',n=5)]
        for a,b in [q for l in range(3) for q in seeds(9,sd*5+l,1,0)]:
            p=r.choice(lf).split('\n'); R=r.choices(RR,(4,2,2))[0]
            for j,l in enumerate(p):
                for i,c in enumerate(l):
                    if c!='.': im.putpixel((int(a+i)%16,int(b+j)%16),rgb(pk(R,'abcd'.index(c)+r.choice((0,0,0,.6)))))
        return im
    grass(o,'k442_leaf_litter',[litter(3110+i) for i in V4],S,3115,2,4)
    o['k442_glow_moss']=[put(tuft(3120+i,14,ramp('#4E5C24','#74843A','#9CAC58',n=7),1.1,vol=1.8),i+3,['d','d\nc','cd'],{'c':'#C4D060','d':'#F0F8A0'},5) for i in V4]
    o['k442_marsh_mud']=[put(rock(3130+i,12,2.2,5,[ramp('#2E251D','#463A2F','#605244')],.3,1.4,.6),i+3,['.ddc\nc...','dc','.dc.\nc..c'],{'c':'#7E705E','d':'#B0A48E'},4) for i in V4]
    o['k442_limestone']=[put(lay(3140+i,ramp('#B0A084','#CEC0A6','#EAE0CC',n=7),(3,4,5),.8,1.4),i+4,['00\n.d','0\nd','.00\n000\n.dd'],{'0':'#8E7E64','d':'#F6EEDC'},5) for i in V4]
    bk=ramp('#52261A','#7A3C2A','#A05A42','#C08064',n=8); o['k442_copper_log']=[band(3150+i,bk,1,0,[[2.4,1,-.4,-2.6,1.6,.6,.1,-.7,-2.8,2.2,1.2,-2.4,1.3,.4,-.6,-2.6],[1.4,.2,-2.7,2.2,1,.3,-.5,-1.3,-2.8,1.8,.5,-.4,-2.5,2,.6,-2.2]][i],1.1,.9,.2,(2,2)) for i in range(2)]
    o['k442_copper_log_top']=[rings(3155,bk,ramp('#A86E48','#CC9266','#E8B68A',n=6),6.5,8.5,.6)]; LG.add('k442_copper_log')
    o['k442_copper_leaves']=[foliage(3160+i,ramp('#5A1E22','#8A3E2A','#BA643A','#E09258',n=7),['.ccd.\nbccdc\n.bbb.\n..a..','.dc.\nccbb\n.bba\n..a.','.cd\nccb\nbba\n.a.'],24) for i in V4]; LV.add('k442_copper_leaves')
    return o
@world
def kepler_186f():
    o={}; sh=[lay(3200+i,ramp('#2C2432','#463C4E','#665A70',n=8),(1,2,2,2,3),1.5,1.6) for i in V4]; o['k186_dark_shale']=sh
    soil=[rock(3210+i,22,1.4,10,[ramp('#1E1826','#30283A','#463C54')],.35,1.4,.7) for i in V4]
    grass(o,'k186_needle_floor',[blades(3215+i,ramp('#16101C','#2A2134','#43374E',n=6),60,1,-.2,(4,6),('#A8788A',.16),flop=1.3) for i in V4],soil,3218,1,4)
    o['k186_rose_snow_block']=[tuft(3220+i,8,ramp('#D0A4A8','#E8C8C6','#FCEDE8',n=7),1.6,vol=1.7) for i in V4]
    o['k186_glacier_ice']=[put(facet(3230+i,8,ramp('#7490AE','#94AFC8','#BCD2E2',n=7),1.9,1.5,-20),i+2,['c.c.c','c..c\n0..0','c.c'],{'c':'#DCECF6','0':'#5E7A9A'},4) for i in V4]
    o['k186_mineral_crust']=[lay(3240+i,ramp('#A44C26','#D87042','#F6A874','#FFD8B4',n=8),(1,2,2,1,2),1.5,3.0) for i in V4]
    bk=ramp('#120D14','#221A24','#382E3C',n=6); q=[plates(3250+i,8,bk,['#7E4C58','#A86C76','#C88C94','#3A222C'],.7,90,.8,.8,.7) for i in range(2)]
    o['k186_black_log']=[plates(3250+i,9,bk,['#D49AA0','#A86C76','#5E3844','#1A1218','#120D14'],1.0,90,.8,.8,.7) for i in range(2)]; 
    o['k186_black_log_top']=[rings(3255,bk,ramp('#4A3240','#7A5464','#A87C88',n=6),7.5,7.5,.5)]; LG.add('k186_black_log')
    o['k186_black_needles']=[foliage(3260+i,ramp('#0E0A14','#1E182A','#352C46','#5A4C74',n=7),['d....\n.cd..\n..bc.\n...ba','..d\n.c.\ncb.\na..','dcba\n.b..','d.d\n.c.\n.b.\n.a.'],38) for i in V4]; LV.add('k186_black_needles')
    return o
@world
def toi_700d():
    o={}; si=[band(3300+i,ramp('#6E5A3A','#8E7850','#B09A6E',n=7),1,3,[1.6,.8,0,-.8,-1.6,-.4,.7,1.5,.6,-.3,-1.2,-1.8,.3,1.2,.2,-.9],2.2,.9,.15,(3,3)) for i in V4]; o['t700_silt']=si
    grass(o,'t700_bent_grass',[blades(3310+i,ramp('#6A6A34','#90904A','#B4B46A',n=7),66,1.8,-.15,(5,7),('#D6D28E',.3),flop=.25) for i in V4],si,3315,2,6)
    o['t700_wind_stone']=[put(lay(3320+i,ramp('#8E7246','#B8986A','#E0C696',n=8),(1,2,3),1.5,.6),i+3,['000\n.dd','00\n.d','0'],{'0':'#6E5632','d':'#F2DCB0'},4) for i in V4]
    o['t700_noon_sand']=[band(3330+i,ramp('#D0B478','#EAD49E','#FCEFC8',n=6),0,1,[1.6,.3,-1.4,1.4,.6,-.6,-1.6,1.7,.4,-1.3,1.2,.2,-.8,-1.7,1.5,-.4],1.1,.9,.25,(3,3)) for i in V4]
    o['t700_blown_ice']=[band(3340+i,ramp('#76889E','#9CB0C4','#C4D4E0','#EEF6FA',n=8),1,2,[2.8,1.4,.3,-.5,-1.2,-2.2,2.4,1,-.2,-1.4,-2.4,2.8,1.2,.2,-1,-2],2.4,.8,.1,(3,2)) for i in V4]
    bk=ramp('#5A4630','#806648','#A68A68',n=7); tw=[2,1.1,0,-1.2,-2.5]
    o['t700_anchor_log']=[band(3350+i,bk,2,1,[2.2,1.3,.5,-.4,-1.2,-2.4,1.8,.9,-.2,-2.5,2,1.2,.3,-.6,-1.5,-2.6],.9,.9,.1,(3,3)) for i in range(2)]; o['t700_anchor_log_top']=[rings(3355,bk,ramp('#96784E','#BA9C70','#DABE94',n=6),9.5,6.5,.7)]; LG.add('t700_anchor_log')
    o['t700_flag_leaves']=[foliage(3360+i,ramp('#4E5C22','#74843A','#98A856','#C2CE84',n=7),['bbccd\naabb.','abccdd\n.aab..','.bccd\nabb..','abcd'],34) for i in V4]; LV.add('t700_flag_leaves')
    return o
@world
def teegarden_b():
    o={}; pt=[rock(3400+i,24,1.3,-10,[ramp('#141014','#251E26','#3A313B'),ramp('#1C1416','#30242A','#46383E')],.35,1.4,.7,(3,1)) for i in V4]
    grass(o,'tee_black_peat',[blades(3410+i,ramp('#17121A','#2A2230','#40364A',n=6),60,.6,-1,(3,4),('#3AA88E',.13),flop=.8) for i in V4],pt,3415,1,4)
    def mat(sd):   # braided roots: over-under strands both ways
        R1=ramp('#241A1E','#46343A','#6A5054','#8E6C62',n=8); f=N(sd,8,8); q=N(sd+1,3,3)
        def fn(x,y):
            X=x+(q(x,y)-.5)*3; Y=y+(q(y,x)-.5)*3; a=(X+Y)%8; b=(X-Y)%8; ov=(int((X+Y)//8)+int((X-Y)//8))%2; s=lambda t:2.4-abs(t-3)*1.25 if t<5.6 else -3
            va,vb=s(a),s(b); v=(va if va>-2 else vb-.7) if ov else (vb if vb>-2 else va-.7); return pk(R1,3.4+v+(f(x,y)-.5)*1.5)
        return new(fn)
    o['tee_root_mat']=[mat(3420+i) for i in V4]
    o['tee_dark_tuff']=[put(rock(3430+i,18,1.2,20,[ramp('#30262A','#4A3E42','#665A5C')],.35,1.6,.6),i+4,['00\n0b','0\nb','r','rs'],{'0':'#1E171A','b':'#7A6C6E','r':'#A84638','s':'#D87058'},8) for i in V4]
    o['tee_thin_ice']=[cracks(facet(3440+i,6,ramp('#2E4450','#466070','#648294',n=7),1.6,1.6,20),i+5,['#A4C4CC','#7A9EAC'],2,(7,12)) for i in V4]
    bk=ramp('#38201C','#5A3630','#7E5248',n=7); lg=[band(3450+i,bk,1,0,[random.Random(i*9+k+4).uniform(-2.2,2.2) for k in range(16)],1.6,1.0,.2,(3,2)) for i in range(2)]
    o['tee_arch_log']=[put(l,i+3,['.cd\ncdc\n.b.','dc\nb.','c\nd'],{'b':'#1E5C54','c':'#3AA88C','d':'#9CF0D0'},4) for i,l in enumerate(lg)]; o['tee_arch_log_top']=[rings(3455,bk,ramp('#7E4638','#A46A58','#C69280',n=6),8.5,7.5,.7)]; LG.add('tee_arch_log')
    o['tee_lantern_leaves']=[foliage(3460+i,ramp('#121A1E','#223036','#374A50','#54707A',n=7),['.ccb\nbbbt\n.aa.','bc.\ncbb\n.bt','.cb.\nbbba\n.t..'],27,'#7CF0CC') for i in V4]; LV.add('tee_lantern_leaves')
    return o
@world
def kepler_62f():
    o={}; ba=[tuft(3500+i,9,ramp('#1E2428','#38424A','#56636A','#7A888C',n=8),1.45,vol=2.7) for i in V4]
    o['k62_pillow_basalt']=[rock(3500+i,8,1.7,[8,-10,5,-5][i],[ramp('#20272B','#3A454A','#5E6C72',n=6)],.8,2.9,.4) for i in V4]
    o['k62_black_sand']=[put(rock(3510+i,32,1.3,-10,[ramp('#1C1C20','#2C2C31','#424248')],.25,1.3,.8),i+3,['d','c','c','e'],{'c':'#6A6A74','d':'#A8ACB8','e':'#807868'},7) for i in V4]
    fl=[put(rock(3520+i,20,1.7,5,[ramp('#364646','#50605F','#6E7E7A')],.3,1.35,.7),i+4,['.cd\nccb\n.b.','dc\nb.','cdc\n.b.'],{'b':'#7C7468','c':'#B4AA98','d':'#E4DCC8'},3) for i in V4]; o['k62_sea_floor']=fl
    ms=[put(tuft(3530+i,13,ramp('#42542C','#62784A','#86A066','#AEC48A',n=8),1.0,vol=2.3),i+2,['d','d'],{'d':'#D8ECD0'},4) for i in V4]; grass(o,'k62_sea_moss',ms,o['k62_pillow_basalt'],3535,3,7)
    o['k62_berg_ice']=[lay(3540+i,ramp('#98BACA','#C4DAE4','#F2FAFC',n=8),(2,3,4,5),1.4,2.6) for i in V4]
    return o
DIRT={'k452_olive_turf':'k452_loam','k442_leaf_litter':'k442_root_soil','k186_needle_floor':'k186_needle_floor_bottom','t700_bent_grass':'t700_silt','tee_black_peat':'tee_black_peat_bottom','k62_sea_moss':'k62_pillow_basalt'}
CUT=set(); TRL=set()   # cutout / translucent cubes
def out3(w):
    T=W[w](); J=lambda p,d:(os.makedirs(os.path.dirname(ROOT+p),exist_ok=True),json.dump(d,open(ROOT+p+'.json','w'))); B='spacecraft:block/'; ids=[]
    for k,v in T.items():
        for i,im in enumerate(v): save(im,'block/'+(k if i==0 else f'{k}_{i}'))
    sx=lambda i:'' if i==0 else f'_{i}'
    for k in T:
        if k.endswith(('_top','_side')) and not k=='x':
            if k.endswith('_side'):
                g=k[:-5]; dirt=DIRT[g]
                if dirt.endswith('_bottom'): save(GR[g][0],'block/'+dirt)
                for i in range(4): J(f'models/block/{g}{sx(i)}',{'parent':'minecraft:block/cube_bottom_top','textures':{'top':B+g+'_top'+sx(i),'side':B+g+'_side'+sx(i),'bottom':B+dirt}})
                J('blockstates/'+g,{'variants':{'':[{'model':B+g+sx(i),'y':a} for i in range(4) for a in((0,90,180,270) if 'bent' not in g else (0,))]}}); J('models/item/'+g,{'parent':B+g}); ids.append(g)
            continue
        n=[k+sx(i) for i in range(len(T[k]))]; ids.append(k)
        if k in LG:
            for a in n: J('models/block/'+a,{'parent':'minecraft:block/cube_column','textures':{'end':B+k+'_top','side':B+a}}); J('models/block/'+a+'_horizontal',{'parent':'minecraft:block/cube_column_horizontal','textures':{'end':B+k+'_top','side':B+a}})
            h=[{'model':B+a+'_horizontal','x':90} for a in n]; J('blockstates/'+k,{'variants':{'axis=y':[{'model':B+a} for a in n],'axis=z':h,'axis=x':[dict(q,y=90) for q in h]}})
        else:
            for a in n: J('models/block/'+a,{'parent':'minecraft:block/cube_all',**({'render_type':'minecraft:cutout_mipped'} if k in LV else {'render_type':'minecraft:cutout'} if k in CUT else {'render_type':'minecraft:translucent'} if k in TRL else {}),'textures':{'all':B+a}})
            J('blockstates/'+k,{'variants':{'':[{'model':B+a} for a in n]}})
        J('models/item/'+k,{'parent':B+k})
    S=Image.new('RGBA',(9*50,50*((len(T)+8)//9)),(40,40,46,255))
    for i,(k,v) in enumerate(T.items()):
        t=Image.new('RGBA',(48,48)); r=random.Random(i)
        for a in range(3):
            for b in range(3): q=v[a%len(v)] if '_side' in k else r.choice(v); t.paste(q,(a*16,b*16))
        S.alpha_composite(t,(i%9*50+1,i//9*50+1))
    S.resize((S.width*4,S.height*4),0).save(f'/tmp/mu_{w}.png'); return ids
COUS='kepler_452b kepler_442b kepler_186f toi_700d teegarden_b kepler_62f'.split()
if __name__=='__main__':
    for w in sys.argv[1:] or COUS: print(w,out3(w))
