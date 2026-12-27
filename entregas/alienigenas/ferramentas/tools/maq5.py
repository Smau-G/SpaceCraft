"""Fifth batch: stairs/slabs/walls of Moon and Mars rocks, tier 2 parts, ruin finds, discs. python3 maq5.py"""
from maq_items import *
import json, os
Q={**T,'h':'#CFCEC9','0':'#2A2D3A','e':'#2E7D46','E':'#55B862','F':'#A7E58A','a':'#F2B33C','A':'#A8691C','z':'#FFF3C4','q':'#5B3E86','Q':'#8E68C4','p':'#D9A8F4',
   'r':'#7A3420','R':'#A84E2C','s':'#C96F42','S':'#E8A878','u':'#4A2018','1':'#6E5A3C','2':'#A08A5C','3':'#C8B890','4':'#E6DAB8','5':'#FBF5DF'}
IT={}
def it(id): IT[id]=P(Q); return IT[id]
# ---- tier 2 parts
it('advanced_circuit').f('B','1,8 8,3 14,7 7,12').l('c','1,8 8,3').l('C','8,3 14,7').l('b','1,9 7,13').g(1,3,'''
       C
     CCaC
   CCaCaCCC
 CCCCkkkcaCC
CaCckQQkkCaC
 CaCkQpQkCaC
   CakkkCaC
     CaC''').l('a','2,10 6,13').l('a','8,12 13,9').p('L','5,7 10,6').out('0')
a=it('thermal_fabric'); a.r('a',1,2,14,12)
for x,c in zip(range(1,15),'zaaAazaaAazaaA'): a.l(c,f'{x},2 {x},12')
a.r('W',1,2,14,3).l('v','1,3 14,3').r('W',1,8,14,9).l('v','1,9 14,9').l('A','1,4 14,4').l('A','1,10 14,10')
a.f('W','8,12 14,6 14,12').f('v','10,12 14,8 14,12').l('g','8,12 14,6').p('.','14,2').out('0')
a=it('heat_shield_tile'); a.f('d','1,8 8,3 14,7 14,9 7,14 1,10').f('D','7,12 14,7 14,9 7,14').f('K','1,8 7,12 7,14 1,10').f('G','1,8 8,3 14,7 7,12')
a.l('g','1,8 8,3').l('g','8,3 11,5').l('d','4,6 10,10').l('d','4,10 11,5').p('g','8,5 5,8 9,9').l('o','1,10 7,14').l('O','7,14 14,9').out('0')
it('landing_gear').g(2,1,'''
 GGGGGGGG
 gddddddG
  dWwvGd
   WwvG
   WwvG
   oyoO
   ooOO
    gG
    gG   d
    gG dd
   dgGd
  dGGGGd
 WwwwwwvG
WwwwwwwvGG
dddddddddD''').out('0')
it('radar_dish').g(1,1,'''
 WWW
WwwvWW     oo
Wwvvgvww  oyO
WvvggGgwv GO
 wvgGGGGgG
 WvgGGGGg
  wvgGGgGg
  WwvggGggg
   wvvvggggG
    GGwvggGG
      dGGG
      dGd
     dgGGd
    WwwwvvG
    dddddddD''').out('0')
it('aerospace_frame').g(1,1,'''
WWWWWWWWWWWWWv
WggggggggggggG
WgdWv      dgG
Wg WWv    Wv G
Wg  WWv  Wvd G
Wg   WWvWvd  G
Wg    oooO   G
Wg    oyoO   G
Wg   Wooood  G
Wg  WvdOOWv  G
Wg Wvd   WWv G
WgWvd     WWvG
WgggggggggggGG
vGGGGGGGGGGGGd''').out('0')
# ---- ruin finds
it('star_chart_fragment').g(1,1,'''
  55     44
 5544445443
 54bbbbbbbb3
5bbbLbbbCb3
4bcbbCbbbb3
4bbCbbbcbb43
4bbbCbbCbbb3
4bLbbCCbyb43
4bbbbbCbbC3
44CbbbbCbb3
 4bCbLbbbb43
 4bbbCbbcb3
 34bb44bb43
  333 3333''').out('0')
it('signal_recorder').g(1,1,'''
           g
           G
           g
WWWWWWWWWWWWWv
WwwwwwwwwwwwvG
WGGGGGGGGGGGvG
WGdgggddgggdvG
WGgdKdgGdKdgvG
WGgKoKggKoKgvG
WGgdKdgGdKdgvG
WGdgggddgggdvG
WGGGGGGGGGGGvG
WoOwcwwKKKKKvG
vvvvvvvvvvvvGG''').out('0')
def log(id,em):
    a=it(id); a.g(2,1,'''
 ooooooooooO
ooyyyyyyyyoO
ooooooooooOO
oooooooooo5O
oooooooooo5O
oooooooooo5O
oooooooooo5O
oooooooooo5O
oooooooooo5O
oooooooooo5O
ooyyyyyyooOO
oOOOOOOOOO4O
O55444444443
 OOOOOOOOOOO'''); a.l('O','4,1 4,11').l('y','3,2 3,10') if 0 else a.l('O','4,2 4,11'); a.g(5,4,em); return a.out('0')
log('mission_log_moon','''
 WWv
WwvvG
WvgvG
vwvGG
 GGG''')
log('mission_log_mars','''
 SSs
SssRR
sRRsr
RssRr
 rrr''')
def disc(id,pal):
    a=IT[id]=P({'0':'#17181F','1':'#262831','2':'#3A3D49','3':'#565A69',**pal}); a.g(1,3,'''
    222221
  2233111111
 223111111111
22311LLLLm1111
2111LLHLmmm111
2111LHkkMmm112
1111LLkkMmm132
1111mmMMMnn322
 1111mmnnn322
  1111112222
    111111''')
    return a.out('0')
disc('music_disc_moon',dict(L='#E3E2DD',H='#FFFFFF',m='#A9AAAD',M='#7B7C81',n='#6F7075',k='#17181F')).p('M','6,7 9,6').p('n','10,9')
disc('music_disc_mars',dict(L='#E0A070',H='#F0CFA8',m='#C96F42',M='#A84E2C',n='#7A3420',k='#17181F')).p('n','6,7 9,6').p('H','8,11')
# generated worlds: layer0 = vinyl with violet star glints, layer1 = pale label that the code tints with the ground colour
a=disc('music_disc_uncharted',dict(L='#6B5A98',H='#8E7CC4',m='#54467C',M='#433764',n='#352B50',k='#17181F')); a.p('H','3,9 12,7').p('m','4,6 11,11')
a=IT['music_disc_uncharted_label']=P({'L':'#E8E8E8','H':'#FFFFFF','m':'#BEBEBE','M':'#9C9C9C','n':'#7E7E7E'}); a.g(1,3,'''

      
      
     LLLL
    LLHLmmm
    LH  Mmm
    LL  Mmm
    mmMMMnn
     mmnnn''')
it('star_sextant').g(1,1,'''
       aA
      zaaA
     za aA
     aA  aA
    za cc aA
    aALLLC aA
   za cCC  aA
   aA  oA   aA
  za   oA   aA
  aA    oA   aA
 zaaaaaaaAaaaaA
 aA1A1A1AooA1aA
  aa1A1A1AoA1aA
   aaaaaaaaaaA
     AAAAAAA''').out('0')
S_='spacecraft:block/'
dump=lambda p,o:(os.makedirs(os.path.dirname(ROOT+p),exist_ok=True),json.dump(o,open(ROOT+p+'.json','w')))
FAM={'moon_rock':'slw','moon_basalt':'slw','mars_sandstone':'slw','mars_rock':'slw','mars_basalt':'sl'}
if __name__=='__main__':
    for k,v in IT.items(): save(v.im,'item/'+k); dump('models/item/'+k,{"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/"+k}})
    dump('models/item/music_disc_uncharted',{"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/music_disc_uncharted","layer1":"spacecraft:item/music_disc_uncharted_label"}}); os.remove(ROOT+'models/item/music_disc_uncharted_label.json')
    V=lambda n:open(f'/tmp/van3/assets/minecraft/blockstates/cobblestone_{n}.json').read()
    p='/home/user/art/registry.json'; R=json.load(open(p)); have={x['id'] for x in R['blocks']}; new=[]
    for k,f in FAM.items():
        t=dict(zip(('top','bottom','side'),[S_+k+x for x in(('_top','_bottom','_side') if k=='mars_sandstone' else ('','',''))]))
        fix=lambda n:json.loads(V(n).replace('minecraft:block/cobblestone',S_+k))
        for s,par in(('_stairs','stairs'),('_stairs_inner','inner_stairs'),('_stairs_outer','outer_stairs'),('_slab','slab'),('_slab_top','slab_top')): dump('models/block/'+k+s,{"parent":"minecraft:block/"+par,"textures":t})
        dump('blockstates/'+k+'_stairs',fix('stairs')); dump('blockstates/'+k+'_slab',fix('slab')); new+=[(k+'_stairs','stairs'),(k+'_slab','slab')]
        for s in('_stairs','_slab'): dump('models/item/'+k+s,{"parent":S_+k+s})
        if 'w' in f:
            for s,par in(('_wall_post','template_wall_post'),('_wall_side','template_wall_side'),('_wall_side_tall','template_wall_side_tall'),('_wall_inventory','wall_inventory')): dump('models/block/'+k+s,{"parent":"minecraft:block/"+par,"textures":{"wall":t['side']}})
            dump('blockstates/'+k+'_wall',fix('wall')); dump('models/item/'+k+'_wall',{"parent":S_+k+'_wall_inventory'}); new.append((k+'_wall','wall'))
    for i,ty in new:
        if i not in have: R['blocks'].append(dict(id=i,type=ty))
    R['items']+=[k for k in IT if k not in R['items'] and not k.endswith('_label')]; json.dump(R,open(p,'w'),indent=1)
    c=["difficulty easy","kill @e[type=!player]","fill 1190 -61 15 1215 -61 32 spacecraft:moon_regolith","fill 1190 -60 24 1215 -53 30 air","fill 1190 -60 28 1215 -54 28 spacecraft:ship_hull","time set 4000"]
    c+=['summon item_frame %d %d 27 {Facing:2b,Item:{id:"spacecraft:%s",count:1},Fixed:1b}'%(1212-n%5,-56-n//5,k) for n,k in enumerate(IT)]
    for n,(k,f) in enumerate(FAM.items()):
        x=1204-n*3
        c+=[f"setblock {x} -60 27 spacecraft:{k}",f"setblock {x} -59 27 spacecraft:{k}_slab[type=top]",f"setblock {x-1} -60 27 spacecraft:{k}_stairs[facing=east]",f"setblock {x-1} -60 25 spacecraft:{k}_slab"]
        if 'w' in f: c+=[f"setblock {x+1} -60 25 spacecraft:{k}_wall[east=low,up=true]" if 0 else f"setblock {x} -60 25 spacecraft:{k}_wall",f"setblock {x+1} -60 25 spacecraft:{k}_wall[west=low,up=true]"]
    json.dump({"commands":["tp @a 1202 -58 20"],"shots":[dict(name='rev5_itens',commands=c,pos=[1210,-57,23.9],look=[1210,-57,28],fov=60,wait=45),dict(name='rev5_fam',commands=[],pos=[1198.5,-56.6,18.6],look=[1198.3,-59.2,27],fov=62,wait=15)]},open('/tmp/rev10.json','w'))
