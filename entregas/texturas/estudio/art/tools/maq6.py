"""Sixth batch: creature drops, metals of the outer worlds, one disc per world, half-built parts. python3 maq6.py"""
from maq5 import *
import colorsys, glob
from PIL import Image
J={}
def nt(id,**p): J[id]=P({**Q,**p}); return J[id]
# ---- Moon
nt('earthshine_scale',**{'0':'#1C2648','1':'#33508C','2':'#4A74BC','3':'#6C94D8','4':'#A4C8F4','5':'#F0FAFF','6':'#D8D4C4'}).g(2,1,'''
     5
    544
   54433
  5443332
  4433322
 544333221
 443332221
 443322211
 433322211
  33222116
  6322116
   66116
    666''').l('5','7,4 7,9').p('2','8,5 8,7 8,9 6,6 6,8').out('0')
nt('tube_glow',**{'0':'#4A2A1C','1':'#8A5030','2':'#C47C44','3':'#F0B070','4':'#FFDC9C','5':'#FFFBE4','6':'#3C3A44','7':'#6A6874'}).g(3,1,'''
   676
  67776
  6 7 6
   333
  34433
 3445433
 3455543
2345554 
2344543 
 234432
  23321
   221
    1'''.replace('4 ','43').replace('3 \n','32\n')).out('0')
# ---- Mars
nt('desert_fur',**{'0':'#4A1E12','1':'#8C3E22','2':'#B25A30','3':'#D88850','4':'#F0B884','5':'#FFE6C4'}).g(1,1,'''
          55
      554455
    5544443
  55443334432
 544333443321
5433344333322
4334433322221
433433322332
33433223321
334322332211
3332233221
 33223321
 2323321
  22321
   221''').out('0')
nt('canyon_hide',**{'0':'#38120C','1':'#6A2818','2':'#94401F','3':'#C06A3C','4':'#E09A62','5':'#F6D4A4'}).g(1,1,'''
 44      44
 3344  44331
  33444433
  43333332
 5544333443
 2255445522
  222552221
  332222233
 4433333322
 3344433441
 2233444221
  222332211
 111    111
 11      11''').out('0')
nt('storm_feather',**{'0':'#0C0A10','1':'#1E1A24','2':'#2E2A38','3':'#4A4860','4':'#767A9C','5':'#D8CCB0'}).g(1,1,'''
           44
         4432
       443325
      4333252
     43 32522
    43332521
    4333522
   4 335221
   433 521
   33252 1
    3522
    5211
   5
  5
 5'''.replace('3 3','333').replace('4 3','443').replace('3 5','335').replace('2 1','211')).out('0')
# ---- Venus
nt('galena_wool',**{'0':'#2C2E3C','1':'#5A5E72','2':'#8488A0','3':'#B8BCC8','4':'#E0E4EC','5':'#FFFFFF'}).g(1,2,'''
   5  4   5
 5 43 34 43
  43543433 4
 443345443343
 534433453432
4344354334321
3453343344532
 34354334332
2334334543321
 33443343321
 2 3323322 1
   22 212 1
  1  1  1''').out('0')
nt('ember_shell',**{'0':'#160A0A','1':'#34181A','2':'#4A2018','3':'#6E3424','4':'#A05838','5':'#FF9A2E','6':'#FFE07A'}).g(1,2,'''
     4444
   44433333
  4433533332
 443356533322
 433335533522
44333335 5652
4353333566522
3565333355222
 356533335221
 335333355211
  3333336521
   222222511
     11111'''.replace('5 5','556')).out('0')
nt('buoyant_membrane',**{'0':'#7A6440','1':'#B89C6C','2':'#DCC498','3':'#F0E2C0','4':'#FFF8E4','5':'#FFFFFF','6':'#E8A08C'}).g(1,2,'''
    44444
  445533333
 45533363332
 4533363332 2
45333633332222
43336333322622
43363333226222
 33633322622 1
 336333226221
  3633226221
  2 33262211
     222211
       11'''.replace('2 2','222').replace('2 1','221').replace('2 3','223')).out('0')
nt('sulfur',**{'0':'#5A4210','1':'#987818','2':'#C8A428','3':'#E8D23C','4':'#FAF07C','5':'#FFFFD0'}).g(1,2,'''
      55
     5443
    544332
    443332
 55 443322  4
544344332 443
4433433225433
4433243324332
33322332 3322
332234433 222
2222443333221
122333332221
 11222211111'''.replace('5 4','554').replace('2 4','224').replace('2 3','223').replace('3 2','322')).out('0')
# ---- Europa
nt('biolume_gel',**{'0':'#0C3A4C','1':'#14748A','2':'#20B0B4','3':'#40E8D0','4':'#A0FFE8','5':'#FFFFFF'}).g(1,3,'''
     444
   4455433
  445543333
 44543333332
 443335333322
443333443333221
433533333353 21
333333333333321
 2333533333222
 1223333532221
  11222222211
     11111'''.replace('3 2','322')[1:] if 0 else '''
     444
   4455433
  445543333
 44543333332
 44333533332
4433334433322
4335333333532
3333333333321
2333533333221
 223333532211
  1222222111
    11111''').out('0')
nt('hunter_chitin',**{'0':'#26384C','1':'#5C7890','2':'#8CA8BC','3':'#C0D4E0','4':'#E8F0F4','5':'#FFFFFF','6':'#E05A78'}).g(1,1,'''
         55
       55443
     5544433
    54443322
   544433223
  5444332231
  443322344
 5443223443
 433224433 2
 43223443321
 3226443322
 226643321
 16 63321
  1 221
   111'''.replace('6 6','666').replace('1 2','122').replace('3 2','332')).out('0')
nt('sodium_salt',**{'0':'#6A4A50','1':'#B89498','2':'#D8BCBC','3':'#F4E4E0','4':'#FFFFFF'}).g(1,4,'''
      44
     4333
     43322 44
 44  433224332
4333443224322
433343332 322
332433333332 
22433344333221
2233343322331
 222333222321
  1122221111'''.replace('2 3','223').replace('2 \n','22\n').replace('2 4','224').replace('4  4','4334')).out('0')
# ---- belt
nt('ion_filament',**{'0':'#22184C','1':'#4A36A0','2':'#7C6CF0','3':'#B4AAFF','4':'#F0ECFF'}).g(1,1,'''
          43
    444    43
  44333332 32
 433    332321
 32  44  22321
 32 4332  2321
 32 32 21 2321
 32 32  2 321
 32 332  2321
 233 222221
  2332  332
   223333221
     22221
  42
 42''').out('0')
nt('pallasite_gem',**{'0':'#26282C','1':'#5A5E64','2':'#8C9298','3':'#C4CAD0','4':'#F4F8FA','5':'#3E6A18','6':'#74AA2C','7':'#A8DC50','8':'#E8FF9C'}).g(1,2,'''
    44433
  444873332
 4487663786
 487663876632
448663387665 2
33553876553321
3873376533872
8766335338762
7665387633652
 553876653322
 2338665322 1
  222553221
    1111'''.replace('5 2','522').replace('2 1','221')).out('0')
nt('alien_meat',**{'0':'#3C1020','1':'#782840','2':'#B05068','3':'#D8809A','4':'#F4B8C4','5':'#F4ECD4','6':'#C8BC98','7':'#7CC8B0'}).g(1,2,'''
      3444
    33443333
   3342237332
  334233332232
  342337333232
 334333324332
 32337333332
 323333 4321
 2233733321
  22333321
 552222211
555 1111
 565
  6'''.replace('3 4','334')).out('0')
# ---- metals: raw lumps drawn one by one, bars and plates from the same moulds
RAW={'nickel':('#4A4630','#7C7654','#A8A27C','#C9C39A','#E6E0BE','#FFFDEB'),'platinum':('#44505A','#7C8A94','#AEBAC2','#D2DADF','#EDF2F4','#FFFFFF'),'iridium':('#2C2A54','#5A5C90','#8890BC','#B8C0D8','#DCE4F4','#FFF4D8'),'chromium':('#1E3A40','#44707A','#74A2AA','#A4CCD0','#D0ECEC','#FFFFFF')}
SH={'nickel':'''
   555
  544443   55
 54443333 5443
 544333324433
54433332334332
44333322333222
4333 2553332221
333255443222 1
 3254443332211
 2144433322211
  114333222 1
    1222111'''.replace('3 2','332').replace('2 1','221'),'platinum':'''
     5554
    544433
 55 5443332
5443443332 54
444333332 5443
433333222 4332
43322221 43322
 3222 5544322
 122 5544332
   1 5443321
     433321 
      2221'''.replace('2 5','225').replace('2 4','224').replace('1 4','124').replace('1 5','155').replace('5  5','5555'),'iridium':'''
     555
    54443
   5444433 55
  5444433 5443
  444433 544332
 54443325443322
 44433254433221
 44332444332221
 4332244332211
 333224332222
 332213322221
  2211332211
   11 1111'''.replace('3 5','335').replace('3 55','3 55').replace('11 11','11111'),'chromium':'''
    55555
   5444433
  544444333
  4444433322
 555444332222
54443332255542
44433322544433
4433322 444332
3332221 433322
 22211  333221
  111   22211'''.replace('2 4','254').replace('1 4','144').replace('1  3','1333').replace('1   2','11 222')}
for m,p in RAW.items():
    p={str(i):c for i,c in enumerate(p)}; nt('raw_'+m,**p).g(1,2,SH[m]).out('0'); J[m+'_ingot']=ingot(p)
    for src,dst in (('aluminum_plate',m+'_plate'),('aluminum_dust',m+'_dust')):
        im=Image.open(ROOT+f'textures/item/{src}.png').convert('RGBA'); al=[rgb(c)[:3] for c in M['aluminum'].values()]; o=P({**Q,**p}); 
        for y in range(16):
            for x in range(16):
                q=im.getpixel((x,y))
                if q[3]: k=min(range(6),key=lambda i:sum((a-b)**2 for a,b in zip(al[i],q))); o.im.putpixel((x,y),rgb(list(p.values())[k]))
        J[dst]=o
# ---- one disc per world. The label is a small picture of the world, picked by hand from 8 layouts
LAB=dict(ball='LLHLmm/LHLLmmm/LHkkMmm/LLkkMmm/mmMMMnn/mmnnn',bands='LLLLLL/mmmmmmm/HHkkHHH/nnkknnn/LLLLLLL/MMMMM',half='LLLLnn/LHLLnnn/LLkkMnn/LLkkMnn/LLLLnnn/LLLnn',ring='mmmmmm/mLLLLLm/mLkkHLm/mLkkHLm/mLLLLLm/mmmmm',rift='LLLnLL/LHLnLLm/LnkkLmm/LnkkLnm/LLnLnmm/LLnmm',spots='LmLLML/LLHLLmL/MLkkLLL/LLkkMLm/LmLLLLL/LLMLL',core='MMMMMM/MmmmmmM/MmkkLmM/MmkkLmM/MmmmmmM/MMMMM',cap='HHHHHH/LHHHHLL/mLkkLmm/mmkkmmM/MmmmMMn/MMnnn',swirl='LLHHHL/LHmmmHL/LmkkMmL/mmkkMnM/mMMMnnL/LnnnL')
PIC=dict(venus='bands',europa='rift',asteroid_belt='spots',callisto='spots',ceres='cap',charon='cap',daybreak='half',deimos='ball',draugr='core',earth='swirl',enceladus='rift',endless_shelf='bands',farewell='core',ganymede='rift',gargantua_hole='ring',hardcloud='swirl',hd_189733_b='swirl',iapetus='half',io='spots',janssen='rift',jupiter='bands',kuiper_belt='spots',mercury='ball',miranda='rift',neptune='swirl',phobos='ball',planet_nine='core',pluto='cap',poltergeist='swirl',proxima_b='half',saturn='ring',shallows='bands',sirius_mirror='ring',sun='core',tarval='cap',titan='ring',trappist_1e='half',trappist_1f='cap',triton='cap',twinshade='half',uranus='ball')
lum=lambda c:sum(a*b for a,b in zip(rgb(c)[:3],(.3,.59,.11)))
for w,k in PIC.items():
    pal=sorted(json.load(open(f'/mnt/project-files/universo/mundos/{w}.json'))['palette'],key=lum); 
    while len(pal)<6: pal.insert(1,pal[0])
    n,MM,m,L,H=[pal[round(i*(len(pal)-1)/5)] for i in(1,2,3,4,5)]
    def lift(c,lo):  # the label must stand out from the black vinyl
        r,g,b=[v/255 for v in rgb(c)[:3]]; f=lum(c)
        if f<lo: q=(lo-f)/255; r,g,b=[min(1,v+q*(.6+.8*v)) for v in(r,g,b)]
        return '#%02X%02X%02X'%tuple(int(v*255) for v in(r,g,b))
    n,MM,m,L,H=[lift(c,lo) for c,lo in zip((n,MM,m,L,H),(74,96,122,150,190))]
    a=disc('music_disc_'+w,dict(L=L,H=H,m=m,M=MM,n=n,k='#17181F')); J['music_disc_'+w]=a; del IT['music_disc_'+w]
    for y,row in enumerate(LAB[k].split('/')):
        for x,c in enumerate(row): a.p(c,f'{5+x-(1 if len(row)==7 else 0)+(0 if len(row)>5 else 0)},{6+y}') if 0 else None
    base=[(6,6),(5,7),(5,8),(5,9),(5,10),(6,11)]
    img=a.im; rows=[]
    for y in range(16):
        xs=[x for x in range(16) if img.getpixel((x,y))[:3] in [rgb(c)[:3] for c in(L,H,m,MM,n)] or (4<x<11 and 5<y<12 and img.getpixel((x,y))[:3]==rgb('#17181F')[:3])]
        if xs and 4<y<13: rows.append((y,min(xs),max(xs)))
    for (y,x0,x1),row in zip(rows,LAB[k].split('/')):
        for x in range(x0,x1+1): img.putpixel((x,y),rgb(dict(L=L,H=H,m=m,M=MM,n=n,k='#17181F')[row[min(x-x0,len(row)-1)]]))
# ---- half-built parts for the assembly line: the finished part with one piece still missing
def half(id,holes,extra=()):
    a=P(Q); a.im=Image.open(ROOT+f'textures/item/{id}.png').convert('RGBA').copy()
    for op,c,pts in holes: getattr(a,op)(c,*pts) if op=='r' else getattr(a,op)(c,pts)
    J['incomplete_'+id]=a

nt('carbon_fiber',**{'6':'#101218','7':'#1E222C','8':'#343A48','9':'#525A6C'}).g(1,2,"""
    99887766
   9988776677
  99887766778
 998877667788
9988776677889
8877667788998
7766778899887
6677889988776
778899887766
88998877667
899887766
""").out('0')
nt('ion_thruster').g(1,1,"""
    GGGGGGd
   WWwwvvGGd
   WkkkkkkGd
  WkBBCCBBkGd
  WkBCccCBkGd
  WkCcLLcCkGd
  WkCcLLcCkGd
  WkBCccCBkGd
  wkBBCCBBkGd
   vkkkkkkGd
   vvvGGGGdD
   oooooOOO
    gd  dD
    gd  dD""").out('0')
nt('radiation_shielding').g(1,1,"""
 WWWWWWWWWWWv
WggggggggggvG
WgdddddddddGG
WgdAAAkAAAdGG
WgdaAAkAAAdGG
WgdkaakAAkdGG
WgdkkaaAkkdGG
WgdkkkzkkkdGG
WgdkkakAkkdGG
WgdkaakAAkdGG
WgdaaakAAAdGG
WgdddddddddGG
vGGGGGGGGGGGd
 GGGGGGGGGGd""").out('0')
nt('navigation_core').g(1,1,"""
     aaaA
   aazaaAAA
  az  cc  AA
 az  BCCb  AA
 a  BCccCb  A
az BCcLLcCb AA
a cCcLWWLcCcOA
a cCcLWWLcCcOA
aA bCcLLcCb AA
 A  bCccCb  A
 AA  bCCb  AA
  AA  cc  AA
   AAAAAAAA
     gGGd
    gGGGGd""".replace("  cc  ","kkcckk").replace("z  B","zkkB").replace("b  A","bkkA").replace("a  B","akkB").replace("z B","zkB").replace("b A","bkA").replace("a c","akc").replace("A b","Akb").replace("A  b","Akkb").replace("AA  bC","AAkkbC")).out('0')
a=nt('quantum_circuit'); a.im=IT['advanced_circuit'].im.copy()
for y in range(16):
    for x in range(16):
        p=a.im.getpixel((x,y))
        for u,v in (('B','#2E1C50'),('C','#8E68C4'),('c','#C49AF0'),('b','#1C1030'),('Q','#2A8FB0'),('p','#D8FFFF'),('q','#17415C')):
            if p[3] and p==rgb(Q[u]): a.im.putpixel((x,y),rgb(v)); break
nt('fusion_core').g(1,1,"""
     WWwv
   WWggGGvv
  WgkkOOkkGv
 WgkOyyyyOkGd
 WkOyzzzzyOkd
WgkyzWWWWzykGd
WGOyzWWWWzyOGd
wGOyzWWWWzyOGd
wgkyzWWWWzykGd
 vkOyzzzzyOkd
 vgkOyyyyOkGd
  vGkkOOkkGd
   GGddddDD
     oooO""").out('0')
nt('life_support_core').g(2,0,"""
    oooO
   GGGGdd
  WWwwvvGG
 WkkkkkkkGd
 WkCccCCCkGd
 WkcEFcCCkGd
 WkcEEFcCkGd
 WkCcEEFckGd
 WkCcFEEckGd
 WkCCcEccCkd
 wkBCCeCCBkd
 wkkkkkkkGd
  vvGGGGdd
   GGGddd
  oooooOOO""".replace('ccCkd','cckGd').replace('CCBkd','CBkGd')).out('0')
nt('ship_welder').g(1,1,"""
          zW
         aWz
         kaz
        GGk
       gGdk
 WWWWWWgGd
WwwwwwwwGd
WwoooooOGd
WwwvvvvGGd
 GGGGGGGd
  kdD kD
  kdD
 kddD
 kdD
 kkk""").out('0')
nt('repair_plate').g(1,1,"""
 WWWWWWWWWWWW
WwwwwwwwwwwwvG
WwKwwwwwwwwKvG
Wwwwwwoowwwwwv
WwwwwwoOwwwwvG
WwwwwwoOwwwwvG
WwwooooooooOvG
WwwoOOooOOOOvG
WwwwwwoOwwwwvG
WwwwwwoOwwwwvG
WwwwwwOOwwwwvG
WwKwwwwwwwwKvG
vvvvvvvvvvvvGd
 GGGGGGGGGGGd""".replace('wwwwwv\n','wwwwvG\n')).out('0')
# r(color,x0,y0,x1,y1) on the finished drawing; '.' erases
def half(id,ops,g=None):
    a=P(Q); src=J.get(id); a.im=(src.im if src else Image.open(ROOT+f'textures/item/{id}.png').convert('RGBA')).copy()
    for c,x0,y0,x1,y1 in ops:
        for y in range(y0,y1+1):
            for x in range(x0,x1+1):
                if a.im.getpixel((x,y))[3] or c!='.': a.im.putpixel((x,y),(0,0,0,0) if c=='.' else rgb({**Q}[c]))
    if g: a.g(*g)
    J['incomplete_'+id]=a
half('electric_motor',[('.',13,5,15,10),('K',12,5,12,10),('k',3,5,10,10),('G',3,7,10,8),('d',3,8,10,8),('g',3,7,4,7)])
half('pressure_valve',[('.',0,0,15,4),('K',5,5,10,5)])
half('pump',[('.',14,5,15,10),('K',13,6,13,10),('k',5,5,9,9),('.',5,0,10,1),('K',5,2,9,2)])
half('gyroscope',[('k',5,4,10,9),('k',4,5,11,8),('d',7,4,8,9),('G',7,4,7,9)])
half('battery_cell',[('.',3,0,11,4),('K',4,4,10,4),('k',6,6,7,11),('d',6,8,7,8)])
half('solar_cell',[('k',8,3,12,12),('k',3,8,6,12),('G',8,7,12,7),('d',9,10,12,10),('d',3,10,6,10)])
half('oxygen_filter',[('k',4,4,11,10),('G',3,4,3,10),('d',6,4,6,10),('d',9,4,9,10)])
half('flight_computer',[('k',3,4,11,9),('d',3,6,6,6),('d',9,8,11,8),('E',5,7,9,7),('a',5,5,5,5),('k',2,12,12,12)])
half('combustion_chamber',[('k',4,5,10,9),('d',4,7,10,7),('.',2,12,12,15)],None)
half('heat_shield_tile',[('.',8,2,15,6),('K',8,7,14,7)],None)
half('aerospace_frame',[('.',3,3,12,12),('K',3,3,12,3),('K',3,3,3,12),('K',3,12,12,12),('K',12,3,12,12)],(3,3,"""
gK      Kg
KgK    KgK
 K      K





 K      K
KgK    KgK
gK      Kg"""))
half('ion_thruster',[('k',3,3,10,10),('d',6,3,6,10),('d',4,6,10,6)],None)
half('radiation_shielding',[('K',4,4,10,11),('d',4,7,10,7),('d',7,4,7,11)],None)
half('navigation_core',[],(5,5,"""
kkkkkk
kddddk
kdkkdk
kdkkdk
kddddk
kkkkkk"""))
if __name__=='__main__':
    for k,v in J.items(): save(v.im,'item/'+k); dump('models/item/'+k,{"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/"+k}})
    p='/home/user/art/registry.json'; R=json.load(open(p)); R['items']+=[k for k in J if k not in R['items']]; json.dump(R,open(p,'w'),indent=1)
    ks=[k for k in J if not k.endswith(('_ingot','_dust'))]+['music_disc_moon','music_disc_mars']; ks.sort(key=lambda k:('disc' in k,'incomplete' in k))
    c=["difficulty easy","kill @e[type=!player]","fill 1180 -61 15 1215 -61 32 smooth_stone","fill 1180 -60 24 1215 -50 30 air","fill 1180 -60 28 1215 -50 28 smooth_quartz","time set 4000"]
    W=14
    c+=['summon glow_item_frame %d %d 27 {Facing:2b,Item:{id:"spacecraft:%s",count:1},Fixed:1b,Invisible:1b}'%(1210-n%W,-53-n//W,k) for n,k in enumerate(ks)]
    json.dump({"commands":["tp @a 1203 -56 18"],"shots":[dict(name='it6_a',commands=c,pos=[1204,-54.2,22.6],look=[1204,-54.4,28],fov=70,wait=45),dict(name='it6_b',commands=[],pos=[1204,-57.4,22.6],look=[1204,-57.6,28],fov=70,wait=15)]},open('/tmp/it6.json','w'))
