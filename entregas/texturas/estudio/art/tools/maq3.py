"""Third batch: space suit (items + worn layers), dusts, plates, tier 1 parts. python3 maq3.py"""
from maq_items import *
import json, os
I3={}
def it(id,pal=None): I3[id]=P({**T,'0':'#2A2D3A','r':'#C8452E','R':'#7A2418','e':'#2E7D46','E':'#55B862','F':'#A7E58A','u':'#8A4B2A','U':'#C9713F','q':'#F0A070','Q':'#FFD3A8','a':'#D9A93A','A':'#8C5F1E','h':'#CFCEC9',**(pal or {})}); return I3[id]
# ------------------------------------------------------------ suit, worn
pal={**T,'h':'#CFCEC9','n':'#2B4C6E'}
def faces(im,u,v,w,h,d,**f):
    R=dict(top=(u+d,v,w,d),bottom=(u+d+w,v,w,d),right=(u,v+d,d,h),front=(u+d,v+d,w,h),left=(u+d+w,v+d,d,h),back=(u+2*d+w,v+d,w,h))
    for k,t in f.items():
        x,y,W,H=R[k]; L=[l for l in t.strip('\n').split('\n')]; assert len(L)==H and all(len(l)==W for l in L),(k,W,H,[len(l) for l in L],len(L))
        for j,l in enumerate(L):
            for i,c in enumerate(l):
                if c!='.': im.putpixel((x+i,y+j),rgb(pal[c]))
mir=lambda t:'\n'.join(l[::-1] for l in t.strip('\n').split('\n'))
L1=Image.new('RGBA',(64,32)); L2=L1.copy()
side_='''
hwWWWWWW
hwwwwwwG
hwwoowGb
vwoyoOGb
vwoooOGb
vwwOOwGB
dvwwwwwG
dGGvvwwd'''
faces(L1,0,0,8,8,8,front='''
WWWooWWw
WGGGGGGv
GbbbbbbG
GbLcbbbG
GbcbbbnG
GbbbbnBG
wGGGGGGv
dvwoowvd''',right=side_,left=mir(side_),back='''
wwwoowwh
whhoohhv
whGGGGhv
whGddGhv
whGddGhv
whGGGGhv
vhhhhhhv
dGGGGGGd''',top='''
wwwoowwh
wWWooWwh
wWWooWwh
wWWooWwh
wWWooWwh
wWWooWwh
wWWooWWw
WWWooWWw''',bottom='dddddddd\n'*2+'dDDDDDDd\n'*4+'dddddddd\n'*2)
faces(L1,16,16,8,12,4,front='''
GooddooG
WwowwowG
WwowwowG
WGGGGGGG
WGkLckoG
WGkccoyG
WGGGGGGG
WwowwowG
WvowwovG
wooooooO
vdddddDd
........''',back='''
GooddooG
WWWWWWWG
WwGGGGwG
WwGoOGwG
gGgGgGGd
gWgGWgGd
gWgGWgGd
gwgGwgGd
gwgGwgGd
gGgGgGGd
vdddddDd
........''',right='''
hwwW
hwwW
vwwW
vwwW
ddDd
vwwW
vwwW
vwww
vhww
OOoo
Dddd
....''',left='''
Wwwh
Wwwh
Wwwv
Wwwv
ddDd
Wwwv
Wwwv
wwwv
wwhv
ooOO
dddD
....''',top='wwddddwh\nwWWddWwh\nwWWddWwh\nwwddddwh',bottom='dddddddd\n'*4)
arm=dict(front='''
wWWv
WWwv
yooO
oooO
Wwwv
Wwwv
ggGd
GGdd
Wwwv
Wwwv
oooO
dddD''',back='''
wwwh
Wwwv
oooO
oooO
Wwwv
Wwwv
ggGd
GGdd
Wwwv
Wwwv
oooO
dddD''',right='''
hwwW
vwwW
Oooy
Oooo
vwwW
vCcW
dGgg
ddGG
vwwW
vwwW
Oooo
Dddd''',left='''
hwwW
vwwW
Oooy
Oooo
vwwW
vwwW
dGgg
ddGG
vwwW
vwwW
Oooo
Dddd''',top='wWWw\nWWWw\nWWww\nwwwh',bottom='dddd\nddDD\nddDD\nDDDD')
faces(L1,40,16,4,12,4,**arm)
E6='....\n'*6
boot=dict(front=E6+'oooO\ngWgG\nWwwv\nGgGd\ndddD\nkKKk',back=E6+'oooO\nWwwv\nWwwv\nGGGd\ndddD\nkKKk',right=E6+'Oooo\nvwwW\nvwgW\ndGgg\nDddd\nkKKk',left=E6+'oooO\nWwwv\nWgwv\nggGd\ndddD\nkKKk',bottom='KkKk\nkkkk\nKkKk\nkkkk')
faces(L1,0,16,4,12,4,**boot)
leg=dict(front='''
Wwwv
Wwwv
WoOv
Wwwv
gggG
wWWv
wgGv
gggG
Wwwv
Wwwv
Wwwv
vhhv''',back='''
Wwwv
Wwwv
Wwwv
Wwwv
gggG
GGGd
gggG
GGGd
Wwwv
Wwwv
Wwwv
vhhv''',right='''
vowW
vowW
voGG
voGg
dOgg
vowW
vowW
dOgg
vowW
vowW
vowW
vvhh''',left='''
Wwov
Wwov
GGov
gGov
ggOd
Wwov
Wwov
ggOd
Wwov
Wwov
Wwov
hhvv''',top='wwww\n'*4)
faces(L2,0,16,4,12,4,**leg)
B7='........\n'*7; S7='....\n'*7
faces(L2,16,16,8,12,4,front=B7+'wwwwwwww\nWwwwwwwv\ndGGyyGGd\ndddooddD\nWwwwwwwv',back=B7+'wwwwwwww\nWwwwwwwv\ndGGGGGGd\ndddddddD\nWwwwwwwv',right=S7+'vwww\nvwwW\ndGoG\nDdOd\nvwwW',left=S7+'wwwv\nWwwv\nGoGd\ndOdD\nWwwv')
# ------------------------------------------------------------ suit, items
it('space_suit_helmet').g(2,1,'''
   WWWooWW
  WWWwoowwh
 WWwwwwwwwhg
 WwGGGGGGGhg
 WGbbbbbbbGg
WwGbLLcbbbGvG
WwGbLcbbbnGvo
WwGbcbbbnBGoO
WwGbbbbnBBGoO
 wGbbbbBBCGg
 wwGGGGGGGgg
  vwwwwwwhg
 GgvvvvvvgGd
 ddGGGGGGddd'''.replace('n','B')).out('0')
it('space_suit_chestplate').g(1,1,'''
 WWv dddd wWh
WWwwoGGGGowwhg
Wwwwo.dd.owwhg
oooWo    owhoO
OOOWWowwowhgOO
 dg WowwowggdD
    WGGGGGGg
    WGkLcoGg
    WGkccyGg
    WGGGGGGg
    Wwowwowg
    wwowwovg
    ooooyooO
    dddddddD'''.replace('.','D')).out('0')
it('space_suit_leggings').g(3,1,'''
WWwwwwwwhg
dGGGyyGGGd
OddddOddDD
WWwwhvwwhg
WoOwg WwoOg
WwwhG Wwwhg
gggGd gggGd
GWwvd GWwvd
gggGd gggGd
WwwhG Wwwhg
WowhG Wwohg
WowhG Wwohg
vhhgd vhhgd'''.replace('WWwwhvwwhg','WWwwhvWwwhg').replace('WWwwwwwwhg','WWwwwwwwwhg').replace('dGGGyyGGGd','dGGGyyyGGGd').replace('OddddOddDD','DddddOdddDD')).out('0')
it('space_suit_boots').g(1,3,'''
 oooO    oooO
 WwwG    WwwG
 WwhG    WwhG
 gggd    gggd
 WWhG    WWhG
WWwhG    WWwhG
Wwwhd    Wwwhd
GGGGd    GGGGd
KKKKK    KKKKK'''.replace('    W','   W').replace('WWwhG   WWwhG','WWwhG   WWwhG').replace('\n oooO    oooO','\n oooO   oooO').replace(' gggd    gggd',' gggd   gggd').replace('GGGGd    GGGGd','GGGGd   GGGGd').replace('KKKKK    KKKKK','KKKKK   KKKKK')).out('0')
# ------------------------------------------------------------ dusts: a different heap per metal
MM={**M,'steel':{'0':'#23262E','1':'#434955','2':'#646B78','3':'#8A919C','4':'#B4BAC2','5':'#EDF1F4'},
 'iron':{'0':'#3E3A3A','1':'#77706E','2':'#A29A96','3':'#C6BFBA','4':'#E2DDD8','5':'#FFFFFF'},
 'copper':{'0':'#4C1F16','1':'#853A25','2':'#B4553A','3':'#D9744F','4':'#F09A72','5':'#FFD0AE'},
 'gold':{'0':'#5C3208','1':'#9C5E12','2':'#D08E1E','3':'#F0B930','4':'#FFDD55','5':'#FFF9B8'}}
H1='''
      55
     4534
    44334 5
   5443332
  444334321
 45433323221
 443323322211
14332322321121
 11221211111'''
H2='''
        5
   5   445
  454 44334
  44344334321
 5443343322321
 443332332221
43323322132211
1221211211111'''
for n,(m,h) in enumerate((('aluminum',H1),('titanium',H2),('cobalt',H1),('tungsten',H2),('steel',H1),('iron',H2),('copper',H1),('gold',H2))):
    a=I3[m+'_dust']=P(MM[m]); a.g(1,4 if h is H1 else 5,h if n%4<2 else '\n'.join(l.ljust(14)[::-1] for l in h.strip('\n').split('\n')))
    a.p('4','3,3 12,4' if n%2 else '11,3 4,5').p('2','5,2' if n%2 else '12,6'); a.out('0')
a=I3['steel_ingot']=ingot(MM['steel'])
for m in('steel','iron','copper','gold'):
    a=sheet(m+'_plate',MM[m]); I3[m+'_plate']=I.pop(m+'_plate')
    if m=='steel': a.l('5','5,7 8,6').l('3','7,9 11,7').l('3','6,10 8,9')
    if m=='iron': a.f('3','6,7 9,6 11,8 8,9').l('5','6,7 9,6')
    if m=='copper': a.l('5','4,7 9,5').l('3','5,8 10,6').l('3','6,10 12,8')
    if m=='gold': a.f('5','6,7 8,6 9,7 7,8').p('5','10,8 4,8')
    a.p('1','3,7 9,4 12,8 6,11').out('0')
# ------------------------------------------------------------ tier 1 parts
it('copper_wire').g(1,2,'''
   gggggggg
  GdddddddGG
  qQqUuUqQUu
  UqQqUuUqQu
  quUqQqUuUu
  UqquUqQqUu
  QUuUqquUqu
  qQqUuUqQUu
  UqQqUuUqQu Q
  ggggggggGG qU
  GGGGGGGGdd  U
         uUqqU'''.replace('\n  qQ','\n  qQ')).out('0')
it('silicon',{'1':'#2A3346','2':'#46546E','3':'#6C7E9C','4':'#9DB0C8','5':'#E4F0FA'}).f('2','2,8 5,3 10,2 14,6 13,11 8,14 3,12').f('4','5,3 10,2 8,6 4,7').f('5','6,3 9,2 7,5').f('3','4,7 8,6 7,11 3,11').f('3','10,2 14,6 10,8 8,6').f('1','10,8 14,6 13,11 8,14').f('2','8,6 10,8 8,13 7,11').l('5','8,6 10,2').l('4','8,6 7,11').l('4','8,6 10,8').l('5','2,8 5,3').out('0')
a=it('silicon_wafer',{'1':'#2B2F52','2':'#3F4A86','3':'#5E72B8','4':'#8FA8E0','5':'#E2ECFF','p':'#8A62C0'}); a.f('2','5,1 10,1 14,5 14,10 10,14 5,14 1,10 1,5')
for i in(4,7,10): a.l('1',f'{i+1},1 {i+1},14').l('1',f'1,{i+1} 14,{i+1}')
a.f('3','2,5 5,2 7,2 2,7').f('p','9,13 13,9 13,10 10,13').l('4','2,8 8,2').l('4','2,7 7,2').p('5','3,5 4,4 5,3').p('.','7,14 8,14').out('0')
it('basic_circuit').f('e','1,8 8,3 14,7 7,12').l('F','1,8 8,3').l('E','8,3 14,7').l('e','1,9 7,13').g(1,3,'''
       F
     FFaE
   FFaEEEEE
 FFEEkkkaEEE
FaEEkgdkkEaE
 EEaEkkkEaE
   EEEaEaE
     EaE''').l('a','2,10 6,13').l('a','8,12 13,9').out('0')
it('battery_cell').g(4,1,'''
  gGd
 WwwvG
ooyooOO
oyoooOO
WWwwvGG
WwkkwvG
WwcckvG
WwcckvG
WwCckvG
WwCCkvG
WwkkwvG
wwwvvGG
dGGGddD''').out('0')
it('electric_motor').g(1,3,'''
   GgggggGG
  gwwvvvGGGd
 gUuUuUuUGGd
 wqUqUqUqugd gg
 wUuUuUuUuGdWWgG
 vqUqUqUqugdggGd
 vUuUuUuUuGd dd
 GqUqUqUqGdD
  oooooooOOD
   ddddddDD
  GGd    GGd''').out('0')
it('pressure_valve').g(1,1,'''
    rrrrrr
   rr r  Rr
   r rrRr R
   rrrRRrRR
    rRrRRR
      gG
      gG
 gg  wvGd  gG
WWgwWwwvGggWgd
WwGwwwvvGGGwGd
WvGvvvGGddGvGd
gGd  GGd  dGdD
     GdD
     ddD'''.replace('WWgwWwwvGggWgd','WWgwWwwvGGgWgd')).out('0')
it('pump').g(1,1,'''
     gGd
     wGd
  WWWwwwvvG
 WwggggggGvG
 wgkkkkkkdGg
 wgkCcCkkdGg
 wgkcLckkdGgwwG
 wgkCcCkkdGgvGG
 vgkkkkkkdGgdDD
 vGddddddDGG
  GvvvGGGGd
   oooooOO
  dddddddDD
 KKKKKKKKKKK''').out('0')
a=it('solar_cell',{'1':'#12224C','2':'#1D3A7C','3':'#2C56A8','4':'#5E90DC','5':'#B9DCFA'}); a.r('W',2,2,13,2).r('W',2,2,2,13).r('G',13,3,13,13).r('G',3,13,13,13).r('1',3,3,12,12)
for x in(3,8):
    for y in(3,8): a.r('2',x,y,x+4,y+4).l('3',f'{x},{y} {x+4},{y}').l('3',f'{x},{y} {x},{y+4}').l('g',f'{x},{y+2} {x+4},{y+2}')
a.l('1','7,3 7,12').l('1','3,7 12,7').p('5','4,4 5,3').p('4','3,5 4,3 3,4 6,3 9,9 10,8 8,10').p('5','9,8').r('o',5,14,6,14).r('d',9,14,10,14).out('0')
it('polymer',{'1':'#7A6A3C','2':'#B8A25C','3':'#DECB86','4':'#F4E8B8','5':'#FFFDEB'}).g(1,3,'''
    4455443
   455433332
  45543333221
 4554333322211
 443333322112
 43333322112
4443332211221
5443332112221
44333321122211
333322211 1121
 22211     11''').out('0')
it('pressure_fabric').g(1,2,'''
 WWWWWWWWWWWv
WwwvwwvwwvwwvG
WwvwwvwwvwwvwG
WvwwvwwvwwvwwG
ooooooooooooOO
WwvwwvwwvwwvwG
WvwwvwwvwwvwwG
WwwvwwvwwvwwvG
WwvwwvwwvwWWWv
wvwwvwwvwWhhvG
 vvvvvvvvhhvGG
  GGGGGGGGGGG''').out('0')
it('oxygen_filter').g(3,1,'''
  gggggG
 GGGGGGdd
WwwwwwvvGG
CwCwCwCvCG
cWcWcWcvCG
CwCwCwCvCG
cWcWcWcvCG
CwCwCwCvCG
cWcWcWcvCG
CwCwCwCvCG
WwwwwwvvGG
oooooooOOO
 GGGGGGdd
  dddddD''').out('0')
it('combustion_chamber').g(3,1,'''
   gGGd
  gwwvGd
 WWwwwvGd
WwwvvvGGGd
wuUuUuUuGd
wqQqyoRUGd
vUqyzoOuGd
vqQqyoRUGd
vuUuUuUuGd
WwvvvvGGGd
 vvGGGGdd
  GdOOdd
 GdOooOdD
 ddddddDD'''.replace('z','W')).out('0')
it('fuel_tank_part').g(2,1,'''
   WWwwvG
 WWWwwwwvvG
WWwwwwwwvvGG
wwwvvvvvvGGd
ooyooooooOOO
ooooooooOOOO
WwwwwwwwvvGG
WwwwoOwwvvGG
WwwoooOwvvGG
WwwoooOwvvGG
WwwwOOwwvvGG
wvvvvvvvvGGd
 GGGGGGGGdd
   dddddD''').out('0')
it('gyroscope').g(1,1,'''
     WWww
   Wwv  vGG
  Wv      Gd
 Wv  aaaa  Gd
 w  aQ  aA  G
Wv aQ oo aA Gd
w  a yooO A  d
w  a ooOO A  d
wv aA OO AA Gd
 v  aA  AA  d
 vG  AAAA  Gd
  vG  GG  Gd
   vGGGGGGd
     GGdd
    vGGGGd'''.replace('Q','y')).out('0')
it('flight_computer').g(1,2,'''
 WWWWWWWWWWWv
WGGGGGGGGGGGvG
WGbbbbCbbbbGvG
WGbbcbCbcbbGvG
WGbbbcLcbbbGvG
WGCCCLoLCCCGvG
WGbbbcLcbbbGvG
WGbbcbCbcbbGvG
WGGGGGGGGGGGvG
WwwwwwwwwwwwvG
WodyddcdddrdGG
vGGGGGGGGGGGGd
 ddddddddddddD'''.replace('r','o')).out('0')
a=it('parachute').g(1,1,'''
    ooWWWo
  oooWWWWooO
 yooWWwwwwooO
yoooWwwwwvoooO
oooWWwwwwvvooO
oO oWw wvO ooO''').out('0')
a.l('g','2,8 6,12').l('G','5,8 7,12').l('G','10,8 8,12').l('d','13,8 9,12')
b=P(a.pal).g(5,11,''' oWwO
wWwvG
wggGd
wwvGd''').out('0'); a.im.alpha_composite(b.im)
RT=ROOT
if __name__=='__main__':
    os.makedirs(ROOT+'textures/models/armor',exist_ok=True); L1.save(ROOT+'textures/models/armor/space_suit_layer_1.png'); L2.save(ROOT+'textures/models/armor/space_suit_layer_2.png')
    R=json.load(open('/home/user/art/registry.json')); R['armor']=['space_suit']
    for k,v in I3.items():
        save(v.im,'item/'+k); json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/"+k}},open(ROOT+'models/item/'+k+'.json','w'))
        if k not in R['items'] and not k.startswith('space_suit_'): R['items'].append(k)
    json.dump(R,open('/home/user/art/registry.json','w'),indent=1); print(len(I3),*I3)
