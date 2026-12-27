"""Second machine batch (names from the survival catalogue) + rare ores + solar panel. python3 maq2.py"""
import maq
from maq import *
from maq_blocks import frame, swap, rows, H
import json
X={**H,'1':'#1B3F9E','2':'#2F63CE','3':'#6B9CF0','e':'#2E7D46','E':'#55B862','F':'#A7E58A','m':'#7A2418','n':'#4A1614','N':'#C2481F',
   'q':'#5B3E86','Q':'#8E68C4','R':'#D9A8F4','s':'#8A6236','i':'#A9DAF2','I':'#EAF8FF','j':'#6CB0DB','a':'#F2B33C','A':'#C4761E','z':'#FFF3C4'}
new=lambda n:B.setdefault(n,P(X,fill='w'))
REL={}
def machine(id,off,on,x0,y0,depth=1,trim=None,side_=None,top_=None):
    side(id); top(id); bottom(id); fr=[]
    for n,t in ((id+'_front',off),(id+'_front_on',on)):
        a=new(n); a.pal=X; frame(a); fr.append(a)
        R=rows(x0,y0,t); xs=[p[0] for p in R]; ys=[p[1] for p in R]; X0,X1,Y0,Y1=min(xs),max(xs),min(ys),max(ys)
        a.l('G',f'{X0},{Y0-1} {X1},{Y0-1}').l('G',f'{X0-1},{Y0} {X0-1},{Y1}').l('W',f'{X1+1},{Y0} {X1+1},{Y1}').l('W',f'{X0},{Y1+1} {X1},{Y1+1}')
        a.g(x0,y0,t)
        if trim: trim(a,n.endswith('_on'))
    REL[id]=(rows(x0,y0,off),depth)
    for s,fn in (('_side',side_),('_top',top_)):
        if fn: B[id+s].pal=X; fn(B[id+s])
def leds(*xy):
    def f(a,on):
        for (x,y),c in zip(xy,'co'): a.p(c if on else {'c':'B','o':'O'}[c],f'{x},{y}')
    return f
# ---- electrolyzer: two glass columns, oxygen (pale) and hydrogen (blue), electrodes inside
machine('electrolyzer','''
gGGGgkkgGGGg
dkkkdkkdkkkd
dBkkdkkdBkkd
dBkkdkkdBkkd
dkkkdGGdkkkd
dkkkdkkdkkkd
dkkkdkkdkkkd
dBkkdkkdkkkd
dkkkdGGdkkkd
gGGGgkkgGGGg''','''
gGGGgbbgGGGg
dbbbdbbdbbbd
dLcCdbbd332d
dcLCdbbd3I2d
dccCdGGd322d
dcCCdbbd321d
dLCCdbbdI21d
dcCCdbbd221d
dCCCdGGd211d
gGGGgbbgGGGg''',2,2,trim=leds((7,12),(8,12)),
 side_=lambda a:a.r('d',4,4,6,10).r('C',5,4,5,10).p('L','5,4').r('d',9,4,11,10).r('2',10,4,10,10).p('3','10,4').l('G','4,7 6,7').l('G','9,7 11,7'),
 top_=lambda a:a.r('d',4,5,6,10).r('k',5,6,5,9).r('d',9,5,11,10).r('k',10,6,10,9).l('o','7,7 8,7').l('O','7,8 8,8'))
# ---- suit station: a helmet and shoulders waiting in a lit alcove
machine('suit_station','''
kkkkkkkkkk
kkkgvvgkkk
kkgbbbbgkk
kkgbBbbgkk
kkgbbbbgkk
kkkGggGkkk
kkgvddvgkk
kgvvOOvvgk
kGgvddvgGk
kGkgvvgkGk'''.replace('O','O'),'''
CCCCCCCCCC
CbbvWWvbbC
bbvCLcCvbb
bbvLcCCvbb
bbvcCCBvbb
bbbgvvgbbb
bbvWddWvbb
bvWWooWWvb
bgvWddWvgb
bgbvWWvbgb''',3,2,depth=2,trim=lambda a,on:(a.l('c' if on else 'B','1,4 1,9'),a.l('c' if on else 'B','14,4 14,9')) and None,
 side_=lambda a:a.r('d',5,3,10,10).l('g','6,4 6,9').l('o','7,4 7,9').l('O','8,4 8,9').l('G','9,4 9,9').p('y','7,4'),
 top_=lambda a:a.r('g',5,5,10,10).r('d',6,6,9,9).p('c','7,7').p('C','8,8 7,8 8,7'))
# ---- crusher: two toothed rollers biting into each other
machine('crusher','''
gwgGGgwgGGgw
GgGddGgGddGg
kGkkkkGkkkkG
kkkkkkkkkkkk
kkkkkkkkkkkk
kkkkkkkkkkkk
kkkkkkkkkkkk
kkkgkkkkgkkk
kkgGdkkgGdkk
dgGGddgGGddg''','''
wgGGgwgGGgwg
GGddGGGddGGG
Gkkkk GkkkkGk
kkskkkkNkkkk
kNosksoNyksk
NyozAoyzooAN
kosNyokNosok
kkgkkkkgkkkk
kgGdkkgGdkkg
gGGddgGGddgG'''.replace('Gkkkk GkkkkGk','GkkkkGkkkkGk'),2,1,depth=2,trim=lambda a,on:a.p('c' if on else 'B','13,12').l('o','2,12 4,12') and None,
 side_=lambda a:a.r('d',4,3,11,10).r('G',5,3,10,10).r('G',4,4,11,9).r('g',6,5,9,8).r('W',7,6,8,7).p('d','5,4 10,4 5,9 10,9'),
 top_=lambda a:a.r('d',3,3,12,12).r('k',4,5,11,10).l('G','4,4 11,4').g(4,6,'gkgkgkgk\nGgGgGgGg') )
# ---- circuit fabricator: a green board under a placing needle
machine('circuit_fabricator','''
kkkkkkkkkkkk
GGGGGGGGGGGG
kkkkkdGkkkkk
kkkkkdGkkkkk
kkkkkkGkkkkk
kkkkkkkkkkkk
keeeeeeeeeek
keDDekkeDeek
keeeeeeeeeek
ddddddddddd d'''.replace(' ','').replace('ddddddddddd','ddddddddddd')+'','''
bbbbbbbbbbbb
gggGgggggggg
bbbkwGkbbbbb
bbbkwGkbbbbb
bbbbbyLbbbbb
bbbbbLbbbbbb
bEFFEyEEFEEb
bEddEzEaDaEb
beEEeEeEEeeb
dddddddddddd''',2,2,trim=leds((12,12),(13,12)),
 side_=lambda a:a.r('e',4,4,10,9).l('E','4,4 10,4').p('a','5,6 7,6 9,6 5,8 6,8 8,8').r('d',7,7,8,7).l('W','4,10 11,10'),
 top_=lambda a:a.r('d',4,4,11,11).l('g','5,4 5,11').l('g','10,4 10,11').r('w',5,7,10,8).r('o',7,7,8,8))
# ---- combustion generator: firebox behind bars, gauge and exhaust
machine('combustion_generator','''
kkkkkkkk
kGkGGkGk
kGkGGkGk
kGkGGkGk
kGkGGkGk
kGDGGDGk
dGddddGd'''.replace('kGkGGkGk','kGkGkGkG').replace('kGDGGDGk','kGDGDGDG').replace('dGddddGd','dddddddd'),'''
nnnnnnnn
nGnGmGnG
mGoGmGnG
NGyGoGmG
oGzGyGoG
yGzGzGyG
NoyyoyoN''',2,4,depth=2,
 trim=lambda a,on:(a.g(11,3,' GGG \nGWWWG\nGWWWG\n GGG '.replace('\n','\n')) if 0 else a.r('G',11,2,14,5).r('W',12,3,14,5).p('o' if on else 'D','14,3' if on else '12,5').p('D','13,4').p('D','13,3' if on else '12,4'), a.r('d',12,8,14,11).l('g','12,8 14,8').l('G','12,10 14,10').l('G','2,2 9,2').p('o','3,2 4,2')) and None,
 side_=lambda a:a.r('d',4,3,11,10).r('G',5,4,6,10).l('g','5,4 5,10').r('G',9,4,10,10).l('g','9,4 9,10').r('o',4,6,11,6).l('O','4,7 11,7'),
 top_=lambda a:a.r('d',5,5,10,10).r('k',6,6,9,9).l('g','5,5 10,5').l('g','5,5 5,10').p('G','3,3 12,3 3,12 12,12'))
# ---- battery bank: four cells that fill one by one
side('battery_bank'); top('battery_bank'); bottom('battery_bank')
for n in range(5):
    a=new(f'battery_bank_front_{n}'); a.pal=X; frame(a)
    a.l('G','2,1 13,1').l('G','1,2 1,11').l('W','14,2 14,11').l('W','2,12 13,12').r('k',2,2,13,11)
    for i in range(4):
        x=2+3*i; on=i<n; a.r('d',x,3,x+2,10).l('g',f'{x},3 {x},10').l('G',f'{x},2 {x+1},2').l('D',f'{x+2},3 {x+2},11')
        a.r('C' if on else 'b',x+1,4,x+1,9)
        if on: a.r('c',x+1,4,x+1,7).p('L',f'{x+1},4')
        a.p('o' if on else 'O',f'{x+1},2')
    REL['battery_bank']=({(i,j) for i in range(2,14) for j in range(2,12)},1)
a=B['battery_bank_side']; a.pal=X; a.g(5,3,'   yy\n  yo\n yo\nyoooo\n  oO\n oO\noO')
a=B['battery_bank_top']; a.r('o',4,4,6,6).r('y',4,4,5,5).r('G',9,9,11,11).r('g',9,9,10,10)
# ---- fusion generator: plasma ring
RING='''
  kddddk
 kdkkkkdk
kdkkkkkkdk
dkkkDDkkkd
dkkDkkDkkd
dkkDkkDkkd
dkkkDDkkkd
kdkkkkkkdk
 kdkkkkdk
  kddddk'''
RINGL='''
  dqqqqd
 dqQRRQqd
dqQRzzRQqd
qQRdDDdRQq
qRzDkkDzRq
qRzDkkDzRq
qQRdDDdRQq
dqQRzzRQqd
 dqQRRQqd
  dqqqqd'''
def ftrim(a,on):
    a.l('G','5,1 10,1').p('G','3,3 4,2 11,2 12,3').l('G','2,4 2,9').l('g','13,4 13,9').p('g','3,10 12,10 4,11 11,11').l('W','5,12 10,12').p('o','1,1 14,1 1,11 14,11')
def rnd(id,off,on,tr):
    side(id); top(id); bottom(id)
    for n,t in((id+'_front',off),(id+'_front_on',on)): a=new(n); a.pal=X; frame(a); tr(a,t is on); a.g(3,2,t)
    REL[id]=(rows(3,2,off),2)
rnd('fusion_generator',RING,RINGL,ftrim)
a=B['fusion_generator_side']; a.pal=X; a.r('d',3,5,12,8).l('G','3,5 12,5').r('q',4,6,11,7).l('Q','4,6 9,6').p('R','5,6 6,6').l('W','3,9 12,9').p('o','4,3 5,3')
a=B['fusion_generator_top']; a.pal=X; a.r('d',5,4,10,11).r('d',4,5,11,10).r('k',5,5,10,10).r('q',6,5,9,10).r('Q',7,6,8,9).p('R','7,7')
# ---- refinery: distilling column with three fractions
machine('refinery','''
kkkgGkkkkkk
kGGgGGGkkkk
kGkgGkGkkkk
kGkgGkGGGGk
kGkgGkkkkGk
kGGgGkgggGg
kkkgGkgkkkg
kGGgGkgkkkg
kGkgGkgkkkg
gggggggGGGg'''.replace('gggggggGGGg','gggggGgGGGg'),'''
bbbgGbbbbbb
bGGgGGGbbbb
bGbyobGbbbb
bGbyobGGGGb
bGbaAbbbbGb
bGGaAbgggGg
bbbaAbgkkkg
bGGNmbgyaAg
bGbNmbgaaAg
gggggGgGGGg''',2,2,trim=leds((13,2),(13,4)),
 side_=lambda a:a.r('d',4,3,5,10).l('g','4,3 4,10').r('d',7,3,8,10).l('g','7,3 7,10').r('d',10,3,11,10).l('g','10,3 10,10').l('o','4,6 11,6').l('O','4,7 11,7'),
 top_=lambda a:a.r('d',4,4,8,8).r('k',5,5,7,7).l('g','4,4 8,4').r('d',10,10,12,12).p('o','11,11'))
# ---- ice melter: a block of ice over a red-hot coil
machine('ice_melter','''
kkkkkkkkkk
kkjjjjjjkk
kkjiiijjkk
kkjijjjjkk
kkjjjjjjkk
kkjjjjjjkk
kkkkkkkkkk
kGGGGGGGGk
kkkkkkkkkk'''.replace('j','#').replace('#','j'),'''
bbbbbbbbbb
bbIIIIiibb
bbIiiIijbb
bbIiIiijbb
bbiiiijjbb
bbbjijCbbb
bCbbCbbBbb
NoyyooyyoN
CCcCCCcCCC''',3,2,trim=leds((7,12),(9,12)),
 side_=lambda a:a.r('b',5,3,10,10).r('B',5,6,10,10).l('C','5,6 10,6').p('i','6,3 7,3 6,4').l('W','5,11 10,11'),
 top_=lambda a:a.r('d',4,4,11,11).r('j',5,5,10,10).f('i','5,5 9,5 5,9').p('I','5,5 6,5 5,6'))
# ---- atmosphere collector: wide intake louvres drawing a stream
machine('atmosphere_collector','''
gggggggggggg
dkkkkkkkkkkk
kkkkkkkkkkkk
gggggggggggg
dkkkkkkkkkkk
kkkkkkkkkkkk
gggggggggggg
dkkkkkkkkkkk
kkkkkkkkkkkk
GGGGGGGGGGGG''','''
gggggggggggg
bbCCcbbbbBCC
bBbbbCcLcCbb
gggggggggggg
cLcCbbbBCCcc
bbbbCccCbbbb
gggggggggggg
bBCcLcCbbbbb
CCbbbbbBCcCC
GGGGGGGGGGGG''',2,2,depth=2,trim=lambda a,on:a.p('c' if on else 'B','8,12').p('o','2,12 3,12') and None,
 side_=lambda a:a.r('d',4,3,11,4).r('d',4,6,11,7).r('d',4,9,11,10).l('W','4,5 11,5').l('W','4,8 11,8'),
 top_=lambda a:a.r('k',4,4,11,11).r('d',5,5,10,10).g(5,5,' gG  \ngG  g\nG  gG\n gG  ').r('w',7,7,8,8))
# ---- hydroponic bay: sprouts under a grow lamp
machine('hydroponic_bay','''
dddddddddddd
kkkkkkkkkkkk
kkkkkkkkkkkk
kkkkkkkkkkkk
kkkkekkkkkkk
kekeekkekkek
keekekeekeek
kkekekekkekk
ssssssssssss
bbbbbbbbbbbb''','''
RzRRzRRzRRzR
qQQQqqqQQQqq
bbqqbEbqqbbb
bEbbEFEbbEbb
bFEbbEbbEFEb
EbEFbEbFEbEb
bEeEbeEeEbEE
bbeEbebbeEeb
sssssAssssAs
CCcCCCCcCCCC''',2,2,trim=leds((13,12),(2,12)),
 side_=lambda a:a.r('b',4,4,11,9).l('Q','4,4 11,4').p('E','5,7 6,6 8,6 9,7 10,6').p('e','5,8 6,7 6,8 8,7 8,8 9,8 10,7 10,8').l('s','4,9 11,9').l('W','4,10 12,10'),
 top_=lambda a:a.r('d',4,4,11,11).r('b',5,5,10,10).g(5,5,'EebeEb\neFEbeF\nbeebEe\nEbeFeb\nFEbeeE\nebEebe'))
# ---- thermal regulator: cold side, warm side, needle on 21 degrees
machine('thermal_regulator','''
  kkkkkkkk
 kkkkkkkkkk
kkbbkkkknnkk
kbbkkggkknnk
kbkkkggkkknk
kbkkkggkkknk
kkkkgGGgkkkk
kkkkkddkkkkk''','''
  bbCCaabb
 bCcckkyyob
bCckkkkkkyob
bCckkWokkyob
CckkkWokkkoN
CCkkkWokkkoN
CBkkgWOgkkNm
bbkkkddkkkmm'''.replace('bbkkkddkkkmm','bbkkkddkkkbb').replace('  bbCCaabb','  bCccyyob'),2,2,trim=lambda a,on:(a.l('C' if on else 'B','2,11 6,11'),a.l('o' if on else 'O','9,11 13,11')) and None,
 side_=lambda a:a.r('d',4,3,6,10).r('C',5,4,5,10).r('d',9,3,11,10).r('o',10,4,10,10).p('L','5,4').p('y','10,4'),
 top_=lambda a:a.r('d',4,4,11,11).f('C','5,5 10,5 5,10').f('o','10,6 10,10 6,10').l('w','5,10 10,5'))
# ---- fluid tank: tall window, level drawn by the code's fluid renderer or shown empty
machine('fluid_tank','''
kkkkkkkk
kdkkkkkk
kdkkkkGk
kdkkkkkk
kdkkkkGk
kkkkkkkk
kdkkkkGk
kkkkkkkk
kkkkkkGk
DDDDDDDD''','''
bbbbbbbb
bBbbbbbb
bBbbbbgb
CCcCCCCC
CcCCCCgC
CCCCCCCC
CcCCCCgC
CCCCCcCC
CCCCCCgC
BBBBBBBB''',4,2,trim=lambda a,on:(a.r('d',1,3,2,4).r('d',1,9,2,10).p('g','1,3 1,9').l('o','13,3 13,6').l('O','13,7 13,8')) and None,
 side_=lambda a:a.r('k',5,3,10,10).l('d','6,4 6,8').l('W','5,11 10,11'),
 top_=lambda a:a.r('d',5,5,10,10).r('G',6,6,9,9).p('g','6,6 7,6 6,7').r('o',7,7,8,8).p('O','8,8'))
# ---- names of the first batch in the catalogue
ALIAS=dict(oxygen_generator='oxygen_distributor',electric_furnace='arc_furnace',ship_assembler='vehicle_assembler')
# ---- solar panel, 6 px high
a=new('solar_panel_top'); a.im=B['solar_generator_panel'].im.copy(); a.d=ImageDraw.Draw(a.im); a.pal=X
bottom('solar_panel')
a=new('solar_panel_side'); a.pal=X; a.r('w',0,0,15,9).r('w',0,10,15,10).l('W','0,10 15,10').l('v','0,11 15,11').r('D',0,12,15,12).r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15')
for x in (3,11): a.r('g',x,12,x+1,15).p('W',f'{x},12')
a.p('o','7,11 8,11')
if __name__=='__main__':
    for k,v in B.items(): save(v.im,'block/'+k)
    d5=lambda h:h
    base=lambda k:Image.open(ROOT+'textures/block/'+k+'.png').convert('RGBA')
    a=P({'1':'#38465E','2':'#6CB0DB','3':'#A9DAF2','4':'#EAF8FF','5':'#FFFFFF','y':'#FFF0A0','v':'#8E7CD8','V':'#B49CF0','k':'#2F3038'},im=base('moon_rock_1'))
    a.g(3,1,'''
     11
    1431
    1431
   154321
   143321
  15433V21
  1433yV21
 154yy5yV21
 143y55yV21
 1433yyVv21
 1333VVVv21
  12VVvv21
   122221k
    1111k'''); a.g(0,2,'121\n231\n11'); a.g(13,12,' 12\n123\n 11'); a.g(1,13,'11\n231\n11'); save(a.im,'block/lunar_tear_ore')
    a=P({'0':'#4A1A12','1':'#A58AA8','2':'#D9C6E2','4':'#FFF8F2','b':'#4A8FF0','c':'#4FD6E0','g':'#6FE08C','y':'#FFD766','o':'#FF9A48','p':'#FF6A90'},im=base('mars_rock'))
    a.g(0,1,'''
   0000
  0444200    00
 044bc4220  042
 04cbg44210044b
 0244yy421004cb
 00224op2100241
   0012110  000
    0000
         000
  000   04420
 044200044cb420
 04gb2004cbg4210
 024y20024yo4210
  0110 0224p2100
   000  002110
          000'''); save(a.im,'block/mars_opal_ore')
    for o in('lunar_tear_ore','mars_opal_ore'): dump('models/block/'+o,{"parent":"minecraft:block/cube_all","textures":{"all":S+o}}); dump('blockstates/'+o,{"variants":{"":{"model":S+o}}}); itemblock(o)
    def emit(id,states):
        rec,d=REL[id]
        for suf,fr,lit in states:
            t={k:S+id+'_'+k for k in('side','top','bottom')}; t['front']=S+id+fr; t['particle']=S+id+'_side'
            dump('models/block/'+id+suf,{"parent":"minecraft:block/block","textures":t,"elements":[cube((0,0,d),(16,16,16))]+relief(rec,d,0,0,16,lit)})
    F=(('north',0),('east',90),('south',180),('west',270))
    ids=[k for k in REL if k!='battery_bank']
    for id in ids:
        emit(id,[('','_front',False),('_on','_front_on',True)]); itemblock(id)
        dump('blockstates/'+id,{"variants":{f"facing={f},lit={str(l).lower()}":{"model":S+id+('_on' if l else ''),**({"y":r} if r else {})} for f,r in F for l in(False,True)}})
    emit('battery_bank',[(f'_{n}',f'_front_{n}',n>0) for n in range(5)]); dump('models/item/battery_bank',{"parent":S+'battery_bank_4'})
    dump('blockstates/battery_bank',{"variants":{f"facing={f},lit={str(l).lower()}":{"model":S+'battery_bank_'+('4' if l else '2'),**({"y":r} if r else {})} for f,r in F for l in(False,True)}})
    dump('models/block/solar_panel',{"parent":"minecraft:block/block","textures":{**{k:S+'solar_panel_'+k for k in('top','side','bottom')},'particle':S+'solar_panel_side'},"elements":[box((0,0,0),(16,6,16),dict(n='side',s='side',e='side',w='side',u='top',d='bottom'))]})
    dump('blockstates/solar_panel',{"variants":{"":{"model":S+'solar_panel'}}}); itemblock('solar_panel')
    R=json.load(open('/home/user/art/registry.json')); have={b['id'] for b in R['blocks']}
    for id in ids+['battery_bank']:
        if id not in have: R['blocks'].append(dict(id=id,type='machine',light=8))
    if 'solar_panel' not in have: R['blocks'].append(dict(id='solar_panel',solid=False))
    for o in('lunar_tear_ore','mars_opal_ore'):
        if o not in have: R['blocks'].append(dict(id=o))
    json.dump(R,open('/home/user/art/registry.json','w'),indent=1); print(ids)
