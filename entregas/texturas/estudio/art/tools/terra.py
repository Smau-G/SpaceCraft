"""Moon + Mars terrain. Works on 16x16 tone maps (0 dark .. 6 light), wraps at the edges, then applies a palette."""
import sys,os,json,random
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from px import *
P={ # dark/cool -> light/warm
'reg' :'#73747F #81828A #8D8E93 #98999C #A5A5A5 #B5B4B0 #C8C6BF'.split(),
'dreg':'#36363F #404149 #494A50 #525358 #5D5E61 #6E6E6E #8C8B88'.split(),
'mrock':'#484852 #565760 #636469 #6F7074 #7D7D81 #8E8D8F #A3A19F'.split(),
'mbas':'#1C1C23 #25252C #2D2E34 #36373C #424347 #525356 #67676A'.split(),
'sand':'#A04C2C #B25A35 #BF663C #C97043 #D47D4D #DF8E5B #EBA673'.split(),
'sstone':'#7C3322 #934226 #A34C2C #AF5733 #BD653D #CC774B #DE9262'.split(),
'rock':'#4A1D18 #5C271C #6B2F20 #793724 #87422B #985238 #B5704F'.split(),
'rbas':'#221719 #2C1F21 #372829 #423130 #503D39 #634D46 #7B625A'.split(),
'clay':'#A67E60 #C09874 #CDA780 #DAB48B #E4C29B #EFD0AC #F8E1C4'.split(),
'dry' :'#BFA3B8 #D2BBCB #E0CED8 #EBDFE5 #F4ECEF #FBF7F8 #FFFFFF'.split(),
}
class T:
    def __init__(s,base=3): s.g=[[base]*16 for _ in range(16)]
    def put(s,x,y,t): s.g[y%16][x%16]=t
    def get(s,x,y): return s.g[y%16][x%16]
    def copy(s): n=T(); n.g=[r[:] for r in s.g]; return n
    def stamp(s,txt,x,y):
        for j,r in enumerate(txt.strip('\n').split('/')):
            for i,c in enumerate(r):
                if c!='.': s.put(x+i,y+j,int(c))
        return s
    def scatter(s,seed,shapes,n,tone,near=1):
        """n little hand-drawn shapes ('#' = pixel); only over neighbouring tones so contrast stays soft"""
        r=random.Random(seed); k=0
        for _ in range(n*12):
            if k>=n: break
            sh=r.choice(shapes).split('/'); x,y=r.randrange(16),r.randrange(16)
            px=[(x+i,y+j) for j,q in enumerate(sh) for i,c in enumerate(q) if c=='#']
            ring={(a+dx,b+dy) for a,b in px for dx,dy in((0,0),(1,0),(-1,0),(0,1),(0,-1))}
            if any(abs(s.get(a,b)-tone)>near for a,b in px) or any(s.get(a,b)==tone for a,b in ring): continue
            for a,b in px: s.put(a,b,tone)
            k+=1
        return s
    def img(s,pal): return tone(s.g,P[pal])
def tone(g,p):
    im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16): im.putpixel((x,y),rgb(p[g[y][x]]))
    return im
def full(txt):
    t=T(); rows=txt.strip().split('\n'); assert len(rows)==16,len(rows)
    for y,r in enumerate(rows):
        assert len(r)==16,(y,r,len(r)); t.g[y]=[int(c) for c in r]
    return t
def over(im,txt,pal):
    rows=txt.strip('\n').split('\n'); assert len(rows)==16,len(rows)
    for y,r in enumerate(rows): assert len(r)==16,(y,r,len(r))
    return grid(txt,pal,im)
# ---------- files
B=ROOT+'blockstates/'; MB=ROOT+'models/block/'; MI=ROOT+'models/item/'
MADE=[]
def js(p,o):
    os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=2); MADE.append(p)
def sv(im,n): save(im,'block/'+n); MADE.append(ROOT+'textures/block/'+n+'.png')
def block(id,ims,weights=None,rot=False,parent='cube_all',tex=None,render=None,toponly=()):
    """ims: list of variants (first = ID.png). rot: also random y rotation like vanilla sand."""
    vs=[]
    for i,im in enumerate(ims):
        n=id+('_%d'%i if i else '')
        if im is not None: sv(im,n)
        o={'parent':'minecraft:block/'+parent,'textures':tex(n) if tex else {'all':'spacecraft:block/'+n}}
        if i in toponly: o={'parent':'minecraft:block/cube_bottom_top','textures':{'top':'spacecraft:block/'+n,'bottom':'spacecraft:block/'+id,'side':'spacecraft:block/'+id}}
        if render: o['render_type']='minecraft:'+render
        js(MB+n+'.json',o)
        for y in ((0,90,180,270) if rot and rot[i] else (0,)):
            v={'model':'spacecraft:block/'+n}
            if y: v['y']=y
            w=(weights[i] if weights else 1)*(1 if (rot and rot[i]) or not rot else 4)
            if w!=1: v['weight']=w
            vs.append(v)
    js(B+id+'.json',{'variants':{'':vs if len(vs)>1 else vs[0]}}); js(MI+id+'.json',{'parent':'spacecraft:block/'+id})
# ---------- shapes
DUST=['##','###','##/.#','#/#','.##/##.','###/.#.','##.']
BAR=['####','###','#####','##','.###/##..','####/..##']
STONE=['#####','####','###','######','.####/###..','###../.####','##']
PEB='54/41'; PEB2='55./542/.21'
CRAT5='.455./51124/41134/41344/.443.'      # small impact
CRAT7='..4555./.511124/5111234/4112334/4123344/.42344./..443..'
# ---------- MOON
def regolith(seed,extra=()):
    t=T(3).scatter(seed,DUST,13,2).scatter(seed+1,DUST,13,4).scatter(seed+2,['#','##'],4,1)
    for s,x,y in extra: t.stamp(s,x,y)
    return t
def reg_all():
    a=[regolith(11,[(PEB,3,4),(PEB,12,11)]),
       regolith(23,[(PEB,9,2),(PEB2,2,10),(PEB,13,13)]),
       regolith(37,[(CRAT5,8,7),(PEB,2,3)]),
       regolith(41,[(CRAT7,3,5),(PEB,13,2)])]
    block('moon_regolith',[t.img('reg') for t in a],[8,7,1,1],toponly=(2,3))
def dreg_t():
    return [regolith(101,[(PEB,11,3),(PEB,4,12)]),regolith(117,[(PEB,2,6),(PEB2,10,10)]),regolith(131,[(CRAT5,3,3),(PEB,12,12)]),regolith(149,[(PEB,7,8)])]
def dreg_all():
    a=dreg_t(); ims=[t.img('dreg') for t in a]
    for im,pts in zip(ims,([],[],[],[(3,3),(12,11)])):   # rare impact-glass glints
        for x,y in pts: im.putpixel((x,y),rgb('#B08A66')); im.putpixel((x+1,y+1),rgb('#6E5D54'))
    block('moon_dark_regolith',ims,[8,8,1,2],toponly=(2,))
FR={'d':'#5E7488','m':'#86A2B8','l':'#B0CDDF','w':'#E2F3FA'}
def frosted():
    c1=['....l.','..wlm.','.wlmd.','wlmmd.','.mmd..','..d...']; c2=['.l.','wlm','lmd','.d.']; c3=['.w..l','wlmlm','.mmd.','..d..']
    def mk(seed,pl,fr):
        t=T(3).scatter(seed,DUST,12,2).scatter(seed+1,DUST,9,4).scatter(seed+2,DUST,4,1)
        for x,y in fr: t.stamp('..555../.555555/5566555/.55555./...55..',x,y)
        im=t.img('fro')
        for c,x,y in pl: stamp(im,'\n'.join(c),FR,x,y)
        return im
    P['fro']='#565761 #62636C #6C6E76 #777A81 #82878F #8E9BA7 #A3B9C8'.split()
    block('moon_frosted_regolith',[mk(7,[(c1,3,2),(c2,9,4)],[(2,4),(9,11)]),mk(19,[(c3,9,9)],[(7,10),(0,1)]),mk(29,[(c1,9,8),(c3,3,12)],[(8,10)]),mk(43,[(c2,3,6)],[(1,8),(9,2)])],[2,3,2,3])
LUMP=['.5554./554443/544433/444333/443332/.32221','.554./54443/54433/43332/.221.','.122./122334/123344/223445/.34455/..455.','.55./5443/4432/.32.','.12./1234/2345/.45.']
def rock(seed,pl):
    t=T(3).scatter(seed,STONE,9,2).scatter(seed+1,STONE,7,4)
    for i,x,y in pl: t.stamp(LUMP[i],x,y)
    return t
def moonrock_t(): return [rock(5,[(0,1,1),(1,10,5),(2,4,9),(3,12,12)]),rock(16,[(2,2,2),(3,10,1),(0,8,8),(4,2,11)]),rock(27,[(1,7,1),(4,2,5),(0,9,9),(3,3,12)]),rock(33,[(3,3,2),(4,11,4),(1,4,10)])]
def bubbles(seed,pl):
    t=T(3).scatter(seed,STONE,9,2).scatter(seed+1,STONE,9,4)
    H=['0','01/13'.replace('3','5'),'.00./0014/0145/.45.','00/14']
    for i,x,y in pl: t.stamp(H[i],x,y)
    return t
def mbas_t(): return [bubbles(3,[(2,2,2),(1,10,4),(0,7,8),(1,3,11),(2,10,10),(0,14,1)]),bubbles(14,[(1,1,4),(2,8,1),(0,13,8),(1,6,9),(3,11,13),(0,2,13)]),bubbles(25,[(1,5,2),(0,11,3),(2,11,7),(3,2,8),(1,7,13),(0,14,14)])]
# ---------- masonry
def brick(t,x,y,w,h,m=0,seed=0,chips=()):
    """one stone with its own bevel. m = mortar row/col is NOT drawn here"""
    for j in range(h):
        for i in range(w):
            v=3
            if j==h-1: v=1
            elif i==w-1: v=2
            if j==0: v=5 if i<w-1 else 4
            elif i==0 and j<h-1: v=4
            t.put(x+i,y+j,v)
    r=random.Random(seed)
    for _ in range(max(1,w*h//18)):                     # soft strokes inside the face
        l=r.randint(2,4); a=r.randint(1,max(1,w-l-1)); b=r.randint(1,max(1,h-2)); c=r.choice((2,4))
        for i in range(l):
            if a+i<w-1 and b<h-1: t.put(x+a+i,y+b,c)
    for a,b,c in chips: t.put(x+a,y+b,c)
def wall(stones,seed):
    t=T(0)
    for k,s in enumerate(stones): brick(t,*s[:4],seed=seed+k,chips=s[4] if len(s)>4 else ())
    return t
def polished(seed,inner,n=5):
    t=T(3).scatter(seed,['####','###','##'],n,2).scatter(seed+1,['####','###','##'],n,4)
    for x,y,v in inner: t.put(x,y,v)
    for i in range(16): t.put(i,0,5); t.put(0,i,5); t.put(i,15,1); t.put(15,i,1)
    for i in range(1,15): t.put(i,14,2); t.put(14,i,2)
    t.put(15,0,3); t.put(0,15,3); t.put(0,0,6)
    return t
def masonry():
    s=lambda im:[im]
    block('moon_rock_bricks',s(wall([(0,0,15,7,((3,0,4),(4,0,4),(14,5,1),(0,6,0),(13,1,3))),(8,8,15,7,((0,0,4),(6,0,4),(7,0,4),(13,5,1)))],60).img('mrock')))
    block('polished_moon_rock',s(polished(61,[(4,4,2),(5,4,2),(5,5,4),(10,10,2),(11,10,2),(11,11,4)]).img('mrock')))
    block('moon_basalt_bricks',s(wall([(0,0,7,7),(8,0,7,7),(4,8,15,7,((10,3,0),(11,4,5)))],72).img('mbas')))
    block('polished_moon_basalt',s(polished(63,[]).img('mbas')))
    block('mars_rock_bricks',s(wall([(0,0,9,7),(10,0,5,7,((2,2,1),(2,3,1),(3,3,5))),(0,8,5,7),(6,8,9,7,((5,0,4),(8,0,3)))],84).img('rock')))
    block('polished_mars_rock',s(polished(65,[]).img('rock')))
    block('mars_basalt_bricks',s(wall([(0,0,15,3),(6,4,15,3),(11,8,15,3),(3,12,15,3)],90).img('rbas')))
    block('polished_mars_basalt',s(polished(67,[]).img('rbas')))
# ---------- MARS
RIP=['...55/.554./54.../2....','....555/.5554../54...../22.....','..55/554./2...','...55/.554./2....']
def marssand(seed,pl):
    t=T(3).scatter(seed,['##','.#/#.','#','.##/#..'],15,2).scatter(seed+1,['##','.#/#.','#','.##/#..'],14,4)
    R=['....444/..4452./4452.../22.....','...44/.452./42...','.....444/...4552/.4452../4422.../2......','..44/4452/22..']
    for i,x,y in pl: t.stamp(R[i],x,y)
    return t
def crackrock(seed,pl):
    t=T(3).scatter(seed,STONE,10,2).scatter(seed+1,STONE,8,4)
    K=['11...../.4111../..4411./....441','1.../11../411./.411/..44','...11/.1114/1144./44...','111.../44111./..444.','.11/114/14./1../4..']
    for i,x,y in pl: t.stamp(K[i],x,y)
    return t
def marsrock_t(): return [crackrock(8,[(0,1,3),(2,10,1),(3,8,8),(4,3,10),(3,11,13)]),crackrock(18,[(1,3,1),(0,8,5),(2,1,9),(3,9,12)]),crackrock(28,[(3,2,2),(4,12,2),(0,4,7),(1,10,9),(3,1,13)]),crackrock(38,[(2,5,3),(3,10,7),(0,2,11)])]
def marsbas_t():
    out=[]
    for sd in (4,15,26):
        out.append(T(3).scatter(sd,['..##/.##./##..','.##/##.','.###/##..','..#/.##/##.'],8,2).scatter(sd+1,['..##/.##.','.##/##.','.###/##..'],6,4).scatter(sd+2,['.##/##.','.#/#.'],3,1).scatter(sd+3,['##','.#/#.'],3,5))
    return out
LAY=[4,4,3,3,2,5,6,4,4,3,3,3,1,2,3,4]
def layered():
    P['lay']='#4A2018 #642C1D #78351F #8E4027 #A34C2D #BB693F #D48F60'.split()
    ims=[]
    for sd in (2,12,22,32):
        r=random.Random(sd); t=T()
        for y in range(16):
            for x in range(16): t.put(x,y,5 if LAY[y]==6 and sd in(12,32) else LAY[y])
        for y in range(16):                              # each bed bulges a few px over the one below, never at the seam
            if LAY[y]==LAY[(y+1)%16]: continue
            for _ in range(1 if y%3 else 2):
                l=r.randint(4,7); x=r.randint(1,14-l); d=r.choice((0,1))
                for i in range(l): t.put(x+i,y+d,LAY[y] if d else LAY[(y+1)%16])
        ims.append(t.img('lay'))
    block('mars_layered_rock',ims)
def planet(ch):
    import math
    for y in range(3,14):
        for x in range(1,15): ch.put(x,y,5 if x==1 else 4)
    ball={(x,y) for x in range(16) for y in range(16) if (x-7.5)**2+(y-8)**2<=12.5}
    for x,y in ball: ch.put(x,y,6 if (x-6.2)**2+(y-6.3)**2<2.2 else 5 if (x-6.4)**2+(y-6.6)**2<7.5 else 3)
    for x,y in ball:
        for a,b in((1,0),(0,1),(-1,0),(0,-1)):
            if (x+a,y+b) not in ball: ch.put(x+a,y+b,1 if a+b>0 else 2)
    ring=[]
    for k in range(200):
        t=k*math.pi/100; u=6.7*math.cos(t); w=2.0*math.sin(t); c,d=math.cos(-.5),math.sin(-.5)
        ring.append((round(7.5+u*c-w*d),round(8+u*d+w*c),math.sin(t)>=-.05))
    R={(x,y) for x,y,f in ring if (f or (x,y) not in ball) and 2<=x<=13 and 3<=y<=13}
    for x,y in R:
        if (x,y+1) not in R and y<13: ch.put(x,y+1,1)
    for x,y in R: ch.put(x,y,6)
def sandstones():
    side=full('''
6656666555666665
5555455555555545
4445444444454444
1121111211111121
3344333443333433
4433443334433344
3334443344333443
4444332233444433
2211122211122112
3443333443334433
4433444333443344
3344433443344333
2112221122211122
3433344333443334
4443333443334444
1112211111221111''')
    top=T(4).scatter(3,['##','###','.##/##.'],10,3).scatter(4,['##','###'],9,5)
    bot=full('''
4443344433344443
4332334432334432
3221223321223321
2334412234412234
3444431344431344
4443331244333124
3332212333221233
2221344122213441
3344443233444432
4444332244443322
4333221343332213
2222134422221344
4413344441334444
4443233444322344
3322123332212333
2213442221344222''')
    sv(side.img('sstone'),'mars_sandstone_side'); sv(top.img('sstone'),'mars_sandstone_top'); sv(bot.img('sstone'),'mars_sandstone_bottom')
    x='spacecraft:block/mars_sandstone'
    block('mars_sandstone',[None],parent='cube_bottom_top',tex=lambda n:{'top':x+'_top','bottom':x+'_bottom','side':x+'_side'})
    cut=T(4).scatter(5,['###','##','####'],7,3).scatter(6,['###','##'],6,5)
    for i in range(16): cut.put(i,0,6); cut.put(i,1,5); cut.put(i,2,2); cut.put(i,14,3); cut.put(i,15,1)
    for y in range(3,14): cut.put(0,y,5); cut.put(1,y,4); cut.put(15,y,1); cut.put(14,y,3)
    cut.put(0,2,4)
    end=lambda n:{'end':x+'_top','side':'spacecraft:block/'+n}
    block('cut_mars_sandstone',[cut.img('sstone')],parent='cube_column',tex=end)
    ch=full('''
6666566666656666
5555555555555555
1111111111111111
5444441111444441
5444415665144441
5444156665314441
5441165555311441
5416615553316541
5166666666666511
5415555555555141
5441111111111441
5444155543314441
5444415333144441
5444441111444441
4333333333333331
1111111111111111''')
    planet(ch)
    block('chiseled_mars_sandstone',[ch.img('sstone')],parent='cube_column',tex=end)
CLAY='''
4445144444451444
3344154443444154
4443415433344415
4444341544443341
5111411154444445
1443111415111554
4444315444144115
4434441543144441
3444441544415444
4443441554441543
1444411141441444
4111144415114433
4443154441544444
4444415415444344
4344441154443444
4444441544344411'''
def clay(): 
    # plates drawn as wrapped polygons: every pixel belongs to the nearest hand-set centre; variants share the edge centres
    edge=[(0,0),(8,1),(1,8)]
    ims=[]
    for sd,mid in ((1,[(5,5),(12,6),(6,11),(12,12)]),(2,[(5,4),(11,8),(5,12),(13,13)]),(3,[(6,6),(12,5),(10,12),(4,13)])):
        pts=edge+mid; t=T()
        def own(x,y): return min(range(len(pts)),key=lambda k:min(abs(x-pts[k][0]+a)**2+abs(y-pts[k][1]+b)**2 for a in(-16,0,16) for b in(-16,0,16)))
        O=[[own(x,y) for x in range(16)] for y in range(16)]
        tn={k:4 if k%3 else 3 for k in range(len(pts))}
        for y in range(16):
            for x in range(16):
                o=O[y][x]; cr=O[y][(x+1)%16]!=o or O[(y+1)%16][x]!=o; up=O[y][(x-1)%16]!=o or O[(y-1)%16][x]!=o
                j=len({O[(y+b)%16][(x+a)%16] for a in(0,1) for b in(0,1)}); t.put(x,y,(0 if j>2 else 1 if (x*3+y*5+sd)%7>2 else 2) if cr else 5 if up else 4)
        t.scatter(sd,['##','###','.##/##.'],6,3); ims.append(t.img('clay'))
    block('mars_clay',ims)
def dry():
    ims=[]
    for sd in (9,31,53):
        t=T(4).scatter(sd,['..##/.##./##..','.###/##..','...##/.###./##...'],6,3).scatter(sd+1,['..##/.##./##..','.##/##.','...##/.##../#....'],7,5).scatter(sd+2,['.##/##.','.#/#.'],4,2).scatter(sd+3,['.#/#.'],4,6)
        ims.append(t.img('dry'))
    block('mars_dry_ice',ims)
# ---------- ORES (drawn by hand over the host)
def host(pal,t): 
    d={str(i):c for i,c in enumerate(P[pal])}; return t.img(pal),d
def ores():
    im,d=host('mbas',mbas_t()[2])
    block('moon_ilmenite_ore',[over(im,'''
....0000........
...vvvvw........
..pkkkkv....vvw.
.pkkkkp....pkkv.
.0000.....pkkp..
..........000...
.vw....vvvvvw...
pkv...pkkkkkv...
kp...pkkkkkp....
0...pkkkkkp..vvw
....00000...pkkv
..vvw......pkkp.
.pkkv......000..
pkkp..vvvw......
000..pkkkv......
....pkkkp.......''',{**d,'w':'#D9B8FF','v':'#9A74D6','p':'#5F4390','k':'#120E1C'})])
    im,d=host('mrock',moonrock_t()[1])
    I={**d,'w':'#EAF8FF','a':'#A9DAF2','b':'#6CB0DB','c':'#3F78A8'}
    im2,_=host('mrock',moonrock_t()[3])
    # sealed pockets of ice: flat facets, a cold rim, a shadow under each lens
    block('moon_ice_ore',[over(im,'''
................
...bb...........
.baabbb...bwb1..
cawwabbc..cab1..
1aawabb1...11...
.cbbbbc1........
..1111......b...
..........baabb.
..b......baawbbb
bwab....baawwabc
cabbc...cbaaabb1
1cbc1...1cbbbc1.
.111.....11111..
......bb........
....cwabbc......
....1cbbc1..cac.''',I),over(im2,'''
..........bb....
.........cabc...
..cwc....1bb1...
..1b1.....11....
................
..bbb.......b...
baawabbb..bwabb.
cawwwabbb.cabbc1
1caaaabbc.1cbc1.
.1cbbbbc1..111..
...11111........
............bbb.
...b......baawbb
.bwabc....cawabb
.cabb1....1cbbbc
..1c1......11111''',I)])
    im,d=host('mrock',moonrock_t()[2])
    block('moon_iron_ore',[over(im,'''
................
..aab......wb...
.wabbc....wabc..
.abbc1....abc1..
..c11...........
.......aab......
......wwabbc....
.ab...aabbcc1...
wabc...bcc1..ab.
.c1.........wabc
.............bc1
....wab.........
...wabbc...ab...
...abbc1..wabbc.
....11....abbc1.
...........c1...''',{**d,'w':'#F0D3BC','a':'#DBB296','b':'#B48C70','c':'#7D6250'})])
    im,d=host('rock',marsrock_t()[3])
    block('mars_iron_ore',[over(im,'''
................
...rr......rrb..
..rooob...royob.
.royyob...roob..
.rooorb....bo...
..brob......b...
...ob..rrr......
...b..rooob.....
.....royywob.rr.
.rr..rooyoobroob
roob..brooob.rb.
.rb....bob.b..b.
........ob......
..rroob..b.rrob.
.rooyyob..rooyob
..brobb....brob.''',{**d,'w':'#F7BE8C','y':'#E68C4E','o':'#CE6830','r':'#A34420','b':'#4E1A14'})])
    im,d=host('rock',marsrock_t()[0])
    block('mars_cobalt_ore',[over(im,'''
....w......l....
....lm....wlm...
...wlmd...wmd...
...lmmd.l..md...
.l.lmd.wlm.0....
.lmlmd.lmd......
.mmdmd..d....w..
..d0d0......wlm.
.....w..l...lmd.
....wlm.lm..lmdl
....lmmdlmd.mmdm
.w..lmddmd..0d0d
.lm.0mdmd0....0.
.lmd.0d00..wl...
..d0......wlmd..
...........md0..''',{**d,'w':'#D6F1FF','l':'#62A6FF','m':'#2C62E8','d':'#1B2F9E'})])
def perch():
    """salt crust: flat angular flakes lifting off the sand, a few already gone"""
    ims=[]
    for sd,pts,gone,small in ((77,[(2,2),(8,1),(13,4),(4,7),(9,8),(14,10),(1,12),(7,13),(12,14)],{6},{4}),(78,[(1,1),(6,3),(12,2),(3,8),(9,8),(14,8),(5,13),(11,13),(15,13)],{5},{7,1}),(79,[(3,1),(10,2),(15,5),(6,6),(1,8),(11,9),(5,12),(14,14),(9,14)],{5},{2})):
        im=marssand(sd,[]).img('sand')
        def own(x,y): return min(range(len(pts)),key=lambda k:min(abs(x-pts[k][0]+a)*.9+abs(y-pts[k][1]+b)*1.1+.35*max(abs(x-pts[k][0]+a),abs(y-pts[k][1]+b)) for a in(-16,0,16) for b in(-16,0,16)))
        O=[[own(x%16,y%16) for x in range(16)] for y in range(16)]
        def solid(x,y):
            o=O[y%16][x%16]
            if o in gone or O[y%16][(x+1)%16]!=o or (O[(y+1)%16][x%16]!=o and O[y%16][(x-1)%16]==o): return False
            return not(o in small and (O[y%16][(x+2)%16]!=o or O[(y+2)%16][x%16]!=o or O[(y-1)%16][x%16]!=o))
        for y in range(16):
            for x in range(16):
                if solid(x,y):
                    tl=not solid(x-1,y) or not solid(x,y-1); br=not solid(x+1,y) or not solid(x,y+1)
                    c='#E2CFC0' if br else '#FFFCF4' if tl else '#F3E9DE' if (x*5+y*3+sd)%11 else '#E9DACC'
                elif solid(x-1,y) or solid(x,y-1) or solid(x-1,y-1): c='#B8633D'
                else: continue
                im.putpixel((x,y),rgb(c))
        ims.append(im)
    block('perchlorate_crust',ims)
def buried():
    C={'w':'#F4FBFF','a':'#CFE3EE','b':'#A3C2D6','c':'#7C8FA8','r':'#C48E78','k':'#5E2A22'}
    side=Image.open(ROOT+'textures/block/mars_sandstone_side.png').convert('RGBA'); top=Image.open(ROOT+'textures/block/mars_sandstone_top.png').convert('RGBA')
    sv(over(side,'''
................
................
kk....kkkk......
wwkkkkwwwakk...k
aawwwwwaaaawkkkw
aaaaawaaarraaaaa
awwaaaaarraabbba
wwaaabbbaaaabbbb
aaabbbbaawwaabbb
arraabbbwwaabbba
bbbbraabaabbbcbb
cbbbbbbbbbbcccck
kccckkccccckkkkk
kkkk55kkkkk55555
.55............5
................''',{**C,'5':P['sstone'][5]}),'mars_buried_ice_side')
    sv(over(top,'''
................
.....kkk....kk..
...kkwwakkkkwak.
..kwwaaaawwwaabk
..kwaaawwaaabbbk
.kwaaawwaaraabk.
.kaaaaaaarrbbk..
.kaarraaabbbbk..
kwaaaraawwaabbk.
kaaaaaawwaaabbck
kbaawwaaaabbbbck
.kbwwaabbbrbbck.
.kbbabbkkbbcck..
..kbbck..kkkk...
...kkk..........
................''',C),'mars_buried_ice_top')
    x='spacecraft:block/mars_buried_ice'
    block('mars_buried_ice',[None],parent='cube_column',tex=lambda n:{'end':x+'_top','side':x+'_side'})
def helium():
    H=['#8A7B52','#C9AE5E','#F2DC86','#FFF8D0']
    big=[(4,4),(12,9)]; small=[(9,1),(10,2),(14,3),(1,9),(2,8),(6,12),(7,13),(8,7),(14,14)]
    base=dreg_t()[3].img('dreg'); S=Image.new('RGBA',(16,64))
    for f in range(4):
        im=base.copy()
        def p(x,y,c): im.putpixel((x%16,y%16),rgb(H[c]))
        for k,(x,y) in enumerate(big):
            hot=(f==k*2)
            p(x,y,3 if hot else 2)
            for a,b in((1,0),(-1,0),(0,1),(0,-1)): p(x+a,y+b,1 if hot else 0)
            p(x+1,y+1,0)
        for k,(x,y) in enumerate(small):
            v=[2,1,2,3][(f+k)%4]; p(x,y,v); p(x+1,y,0 if v<3 else 1)
        S.paste(im,(0,16*f))
    block('helium3_regolith',[S])
    js(ROOT+'textures/block/helium3_regolith.png.mcmeta',{'animation':{'interpolate':True,'frametime':14}})
def glass():
    F='#F2B469DC';L='#FFDFA6EC';D='#A85320DC';M='#E08A3C78';N='#D07A3078'
    im=Image.new('RGBA',(16,16),rgb(M))
    for i in range(16):
        im.putpixel((i,0),rgb(L if i<11 else F)); im.putpixel((0,i),rgb(L if i<9 else F)); im.putpixel((i,15),rgb(D)); im.putpixel((15,i),rgb(D))
    b4='.ff./fwfo/ffod/.dd.'.replace('/','\n'); b3='wf./fod/.d.'.replace('/','\n'); b2='wo/od'.replace('/','\n')
    pal={'f':'#F2B469E6','w':'#FFF3D6F5','o':'#D9782EE6','d':'#9A4A1CE6'}
    for b,x,y in((b4,3,3),(b3,10,2),(b4,9,8),(b2,5,10),(b3,2,12),(b2,7,1),(b2,13,6),(b2,12,13),(b2,2,8)): stamp(im,b,pal,x,y)
    block('lunar_glass',[im],render='translucent')
if __name__=='__main__':
    reg_all(); dreg_all(); frosted()
    block('moon_rock',[t.img('mrock') for t in moonrock_t()]); block('moon_basalt',[t.img('mbas') for t in mbas_t()])
    masonry()
    block('mars_sand',[t.img('sand') for t in (marssand(6,[(0,1,2),(1,9,5),(3,3,10)]),marssand(17,[(2,4,3),(3,11,10)]),marssand(28,[(1,2,3),(0,8,8),(3,1,12)]),marssand(39,[(3,10,2),(1,4,8)]))])
    block('mars_rock',[t.img('rock') for t in marsrock_t()]); block('mars_basalt',[t.img('rbas') for t in marsbas_t()])
    layered(); sandstones(); clay(); dry(); ores(); perch(); buried(); helium(); glass()
    json.dump(sorted(set(MADE)),open('/tmp/terra_made.json','w')); print(len(set(MADE)))
