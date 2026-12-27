"""Fourth batch: door, window, lamp, cable, pipe, bauxite ores, consumables, suit modules. python3 maq4.py"""
from maq_items import *
from px import smear
import json, os
Q={**T,'h':'#CFCEC9','0':'#2A2D3A','r':'#C8452E','R':'#7A2418','e':'#2E7D46','E':'#55B862','F':'#A7E58A','a':'#F2B33C','A':'#C4761E','z':'#FFF3C4','s':'#8A6236','S':'#5A3E22','q':'#5B3E86','Q':'#8E68C4','p':'#D9A8F4','n':'#B08A54'}
BL={};IT={}
def b(id,fill=None): BL[id]=P(Q,fill=fill); return BL[id]
def it(id): IT[id]=P(Q); return IT[id]
# ---- airlock door: one heavy leaf, round porthole above, locking wheel below; the orange band crosses both halves
a=b('airlock_door_top','w'); a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','15,0 15,15').l('G','1,1 14,1').l('v','14,2 14,15').r('o',1,13,14,15).l('y','1,13 14,13').l('O','14,13 14,15')
a.g(3,2,'''
  GGGGGG
 GgvvvvgG
GgdkkkkdWG
GvkbbbbkWG
GvkbLcbkWG
GvkbcCbkWG
GvkbbbBkWG
GgdkkkkdWG
 GgWWWWgG
  GGGGGG''')
for q in('1,2','13,2','1,11','13,11'): a.p('G',q)
a=b('airlock_door_bottom','w'); a.l('W','0,0 0,15').l('g','15,0 15,15').l('v','14,0 14,12').r('o',1,0,14,0).l('O','1,1 14,1').l('W','1,2 14,2')
a.g(4,3,'''
  dGGd
 G WW G
GWGggGvG
d gGGg d
d gGGg d
GWGggGvG
 G vv G
  dGGd'''.replace(' WW ','hWWh').replace(' gGGg ','WgGGgv').replace(' vv ','hvvh'))
a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15')
for x in range(0,16,4): a.p('o',f'{x},14 {x+1},14').p('K',f'{x+2},14 {x+3},14')
for q in('1,3','13,3','1,11','13,11'): a.p('G',q)
it('airlock_door').g(4,0,'''
WWWWWWWg
WwGGGwvg
WGkkkGvg
WGbLbGvg
WGbCbGvg
WwGGGwvg
Wwwwwwvg
oyooooOO
oooooooO
WwwGGwvg
WwGggGvg
WwGgGGvg
WwwGGwvg
ooKKooKK
GGGGGGGd
dddddddD''')
IT['airlock_door'].im=IT['airlock_door'].im.crop((0,0,16,16)); 
# ---- window: thin frame, clear pane with two stepped glints
a=b('hull_window'); a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','15,1 15,15').l('g','1,15 15,15').l('G','1,1 14,1').l('G','1,1 1,14').l('v','14,2 14,14').l('v','2,14 14,14')
for q in('0,0','15,0','0,15','15,15'): a.p('d',q)
a.p('L','3,5 4,4 5,3 3,6 4,5').p('c','6,3 5,4').p('c','12,12 11,12 12,11')
# ---- lamp: four diffuser bars in a frame
for id,(x,y,z,g_) in {'led_lamp':('h','v','g','G'),'led_lamp_on':('l','z','y','a')}.items():
    a=b(id,'w'); a.pal={**Q,'l':'#FFFFFF'}; a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','15,1 15,15').l('g','1,15 15,15').r('d',2,2,13,13).l('G','2,2 13,2').l('G','2,2 2,13')
    for k in(3,8):
        for j in(3,8): a.r(y,k,j,k+4,j+4).r(x,k,j,k+3,j+2).l(z,f'{k},{j+4} {k+4},{j+4}').l(z,f'{k+4},{j} {k+4},{j+4}')
    a.l('d','3,8 12,8').l('d','8,3 8,12')
    for q in('1,1','14,1','1,14','14,14'): a.p('G',q)
# ---- cable and pipe: the horizontal band is the side view, the vertical band the top view, the centre the joint
def tube(id,w,cross,rings,joint):
    a=b(id); lo=8-w//2; W=len(cross)
    for i in range(16):
        c=next((r for p,r in rings.items() if i in p),cross)
        for j in range(W): a.p(c[j],f'{i},{lo+j}').p(c[j],f'{lo+j},{i}')
    a.g(lo,lo,joint)
tube('power_cable',4,'GdDK',{(0,15):'yooO',(3,4,11,12):'gGdD'},'gGGd\nGyod\nGoOd\ndddD')
tube('gas_pipe',6,'WWwvgG',{(0,15):'gGGddD',(1,14):'WwvgGd',(3,12):'cCCCCB',(4,11):'WWwvgG'},'WwwwvG\nwGGGGg\nwGccCg\nwGcCCg\nvGCCBg\nGgggGd')
# ---- bauxite ore of Earth: own stone drawn in the tones of the game's stone, so that it sits quietly beside it
ST=smear(11,['#7D7D7D','#747474','#878787','#6B6B6B','#8F8F8F'],[5,4,4,2,1],n=70,lmin=2,lmax=6)
DS=smear(23,['#4C4C50','#414145','#57575B','#36363B','#626266'],[5,4,4,3,1],n=74,lmin=3,lmax=8)
ORE='''
................
...344.....33...
..34453...3452..
..2453221.1321..
..1322211..11...
...1111.........
.........3443...
.33.....345432..
3452...34533211.
2321...13224521.
.11.....1123211.
..........111...
....344.......33
...34532.....345
...13221.....132
....111.......11'''
BP={'1':'#4E231B','2':'#8A4229','3':'#B4603C','4':'#D9966A','5':'#F6DDB6'}
for id,im in(('bauxite_ore',ST),('deepslate_bauxite_ore',DS)): a=b(id); a.im=im.copy(); a.pal=BP; a.g(0,0,ORE.replace('.',' '))
# ---- consumables
it('oxygen_canister').g(4,1,'''
  gGd
  wvG
 dGGGd
 WwwvG
WwwwvvG
oyooOOO
WwLcCvG
WwcCCvG
WwCCBvG
WwwwvvG
ooooOOO
WwwwvvG
 GGGGd''').out('0')
it('oxygen_candle').g(3,1,'''
     L
   c Lc
    LL
   cLLc
    cC
   gGGd
  WwwwvG
  WwwvvG
  oyooOO
  WwwvvG
  WwwvvG
 GGGGGGGd
 ddddddDD''').out('0')
it('seal_patch').g(1,2,'''
   WWWWWWWWW
  WwwwwwwwwvG
 WwoowwwwoowvG
WwwoowwwwoowwvG
WwwwwggggwwwwvG
WwwwgvvvvGwwwvG
WwwwgvwwvGwwwvG
WwwwgvwwvGwwwvG
WwwwwGGGGwwwvvG
WwoowwwwwoowvG
 woowwwwwoovG
  vvvvvvvvvG
   GGGGGGGG''').out('0')
it('leak_detector').g(3,0,'''
 g
 G    oo
 G   oyoO
 GWWWWwwvG
 WGGGGGGvG
 WGbbcbbvG
 WGbcLcbvG
 WGbbcbCvG
 WGCbbbbvG
 WGGGGGGvG
 WwowwcwvG
 WwwwwwwvG
 WGGwGGwvG
 vvvvvvvGG
  dddddddD''').out('0')
it('space_ration').g(1,3,'''
 g gg gg gg gg
 WWWWWWWWWWWWv
 WwwwwwwwwwwvG
 WoooooooooovG
 WyooOooOoooOG
 WwwwwwwwwwwvG
 WwswnnswwwevG
 WwnnznnwweEvG
 WwsnnsnwwwevG
 WwwwwwwwwwwvG
 vvvvvvvvvvvGG
 g gg gg gg gg'''.replace('\n ','\n')).out('0')
it('nutrient_paste').f('w','3,4 6,1 14,9 11,12').f('W','3,4 6,1 8,3 4,5').f('o','6,7 9,4 11,6 8,9').l('y','6,7 9,4').l('O','8,9 11,6').f('v','9,10 12,7 14,9 11,12').l('G','5,7 11,13').l('G','10,13 14,9').p('g','13,8 12,9 11,10 10,11').r('d',1,3,3,5).l('G','1,3 3,3').p('G','1,4').p('E','1,1 2,1').p('F','1,2').p('e','2,2').p('W','5,3 6,2').out('0')
it('algae').g(1,1,'''
     FE
  F  EEe  F
 FE  Ee  FE
 Ee  Ee EEe
  Ee EEeEe
  EeFEeEEe FE
F  EEEeEe FEe
EE  EeEEeFEe
 Ee EEEeEEe
  EeEEeEEe
  eEEEeEee
   eEEeEe
  sseeeess
 sSssssssSS
  SSSSSSSS''').out('0')
it('anti_radiation_pills').g(3,1,'''
  oooooO
  yooooO
  OOOOOO
  gGGGGd
 WwwwwwvG
 WwwwwwvG
 WaaaaaAG
 WaaaWWAG
 WaaWwWAG
 WaooOaAG
 WaoOaaAG
 WwwwwwvG
 vvvvvvGG
  dddddD''').out('0')
# ---- suit modules: one cartridge, its own emblem and connector
EM=dict(
 exo_legs='''
kkWWWgkk
kkWggGkk
kkkWgGkk
kkkoyoOk
kkkoOoOk
kkkWgGkk
kkWgGkkk
kWWWWWgk''',
 thermal_module='''
kkkLkkkk
kLkLkLky
kkCLCkyo
kLLcLyoo
kkCLyooO
kLkLyooO
kkkCkoOR
kkkkkkRk''',
 radiation_module='''
kaakkaak
aaakkaaa
aaakkaaa
kkkzzkkk
kkkzzkkk
kkkaakkk
kkaaaakk
kkaaaakk''',
 jet_module='''
kkWwwvkk
kkWwwvkk
kkoooOkk
kkGGGdkk
kgvggGdk
kkyzyykk
kkoyzokk
kkkoOkkk''',
 solar_module='''
WWWWWWWW
W3121312
W1212121
WWWWWWWW
W2131213
W1212121
WWWWWWWW
kkkgGkkk''',
 recycler_module='''
kkEEEEkk
kEekkeFk
EekkkEFF
Ekkkkkek
kEkkkkke
FFekkkeE
kFekkeEk
kkEEEEkk''',
 magnetic_module='''
krrkkrrk
krrkkrrk
kWgkkWgk
krRkkrRk
krRkkrRk
krrRRrRk
kkrrrRkk
kkkkkkkk''')
for k,e in EM.items():
    a=IT[k]=P({**Q,'1':'#1D3A7C','2':'#2C56A8','3':'#8FC0F4'}); a.r('w',2,1,13,12).l('W','2,1 13,1').l('W','2,1 2,12').l('g','13,2 13,12').l('v','3,12 12,12').r('d',3,2,12,11).l('G','3,2 12,2').l('G','3,2 3,11').g(4,3,e)
    a.r('G',4,13,11,14)
    for x in(4,6,8,10): a.l('a',f'{x},13 {x},14').p('z',f'{x},13')
    a.p('.','13,1').p('o','2,3 2,4').p('O','2,5').out('0')
S_='spacecraft:block/'
def dump(p,o): json.dump(o,open(ROOT+p+'.json','w'))
if __name__=='__main__':
    for k,v in BL.items(): save(v.im,'block/'+k)
    for k,v in IT.items(): save(v.im,'item/'+k); dump('models/item/'+k,{"parent":"minecraft:item/generated","textures":{"layer0":"spacecraft:item/"+k}})
    for k in('hull_window','led_lamp','led_lamp_on','bauxite_ore','deepslate_bauxite_ore'):
        dump('models/block/'+k,{"parent":"minecraft:block/cube_all",**({"render_type":"minecraft:cutout"} if k=='hull_window' else {}),"textures":{"all":S_+k}}); dump('models/item/'+k,{"parent":S_+k}); dump('blockstates/'+k,{"variants":{"":{"model":S_+k}}})
    # test-only shapes (names starting with zz_ are never delivered)
    def el(a,b,t,uv=None): 
        F={f:{"texture":"#t",**({"uv":uv[f]} if uv else {})} for f in('north','south','east','west','up','down')}; return {"from":a,"to":b,"faces":F}
    def test(id,tex,els): dump('models/block/'+id,{"parent":"minecraft:block/block","render_type":"minecraft:cutout","textures":{"t":S_+tex,"particle":S_+tex},"elements":els}); dump('blockstates/'+id,{"variants":{"":{"model":S_+id}}}); dump('models/item/'+id,{"parent":S_+id})
    full={f:[0,0,16,16] for f in('north','south')}|{f:[0,0,3,16] for f in('east','west')}|{f:[0,0,16,3] for f in('up','down')}
    for h in('top','bottom'): test('zz_door_'+h,'airlock_door_'+h,[el([0,0,6],[16,16,9],0,full)])
    for id,tx,l,h in(('zz_cable','power_cable',6,10),('zz_pipe','gas_pipe',5,11)):
        c=[l,l,h,h]; core={f:c for f in('north','south','east','west','up','down')}
        w=dict(core,north=[h,l,16,h],south=[0,l,l,h],up=[0,l,l,h],down=[0,l,l,h]); e=dict(core,north=[0,l,l,h],south=[h,l,16,h],up=[h,l,16,h],down=[h,l,16,h]); u=dict(core,**{f:[l,0,h,l] for f in('north','south','east','west')})
        test(id,tx,[el([l]*3,[h]*3,0,core),el([0,l,l],[l,h,h],0,w),el([h,l,l],[16,h,h],0,e)]); test(id+'_t',tx,[el([l]*3,[h]*3,0,core),el([0,l,l],[l,h,h],0,w),el([h,l,l],[16,h,h],0,e),el([l,h,l],[h,16,h],0,u)])
    p='/home/user/art/registry.json'; R=json.load(open(p)); have={x['id'] for x in R['blocks']}
    for k,o in {'hull_window':dict(type='glass',render='cutout'),'led_lamp':{},'led_lamp_on':dict(light=15),'bauxite_ore':{},'deepslate_bauxite_ore':{},**{z:dict(solid=False) for z in('zz_door_top','zz_door_bottom','zz_cable','zz_cable_t','zz_pipe','zz_pipe_t')}}.items():
        if k not in have: R['blocks'].append(dict(id=k,**o))
    R['items']+=[k for k in IT if k not in R['items']]; json.dump(R,open(p,'w'),indent=1)
    N=list(IT); c=["difficulty easy","kill @e[type=!player]","fill 1190 -61 15 1215 -61 32 spacecraft:landing_pad","fill 1190 -60 27 1215 -53 30 air","fill 1190 -60 28 1215 -54 28 spacecraft:ship_hull","time set 4000"]
    c+=['summon item_frame %d %d 27 {Facing:2b,Item:{id:"spacecraft:%s",count:1},Fixed:1b}'%(1208-n%6,-56-n//6,k) for n,k in enumerate(N)]
    c+=["fill 1199 -60 28 1201 -58 28 spacecraft:hull_window","setblock 1198 -60 28 spacecraft:zz_door_bottom","setblock 1198 -59 28 spacecraft:zz_door_top","setblock 1200 -57 28 spacecraft:led_lamp_on","setblock 1201 -57 28 spacecraft:led_lamp",
     "fill 1195 -60 27 1196 -59 28 minecraft:stone","setblock 1196 -59 27 spacecraft:bauxite_ore","setblock 1195 -60 27 spacecraft:bauxite_ore","fill 1193 -60 27 1194 -59 28 minecraft:deepslate","setblock 1194 -60 27 spacecraft:deepslate_bauxite_ore","setblock 1193 -59 27 spacecraft:deepslate_bauxite_ore",
     "fill 1197 -57 26 1193 -57 26 spacecraft:zz_cable","setblock 1195 -57 26 spacecraft:zz_cable_t","fill 1197 -58 26 1193 -58 26 spacecraft:zz_pipe","setblock 1196 -58 26 spacecraft:zz_pipe_t"]
    json.dump({"commands":["tp @a 1202 -58 22"],"shots":[dict(name='rev4_itens',commands=c,pos=[1205.5,-57,23.4],look=[1205.5,-57,28],fov=55,wait=45),dict(name='rev4_base',commands=[],pos=[1198,-58.2,22.4],look=[1197.2,-58.3,28],fov=58,wait=15)]},open('/tmp/rev7.json','w'))
