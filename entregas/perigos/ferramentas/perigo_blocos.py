from px import *
import json
H={'0':'#3E424F','1':'#5F6470','2':'#7F838C','3':'#989A9E','4':'#AFAFAD','5':'#C6C3BB','6':'#DCD8CD','r':'#6E4030','R':'#93573A','o':'#E88A34','p':'#C4682A','q':'#8F4626','k':'#1E1E28','K':'#2C2C38','j':'#3A3843'}
# ---- outer hull: one big plate, a bright worn top edge, a dent, one weeping rivet
plating='''
5665556656555661
6444344444444431
5443444444434421
5402344444440231
5423444434442321
6444444344444431
5444444444344421
4434444444444431
5444443334444421
5444432223444431
4444443355444421
5344444444443431
5402444444440231
5423344444342321
4333333323333321
1111111111111110'''
save(grid(plating,H),'block/wreck_plating')
p1=plating.replace('5423444434442321','54R3444434442321'); L=[list(r) for r in p1.strip().split('\n')]
for y,c in ((4,'r'),(5,'R'),(6,'R'),(7,'r'),(8,'R')): L[y][2]=c
L[4][3]='R'; L[5][3]='R'
for y,x,c in ((8,6,'4'),(8,7,'4'),(8,8,'4'),(9,5,'4'),(9,6,'4'),(9,7,'4'),(9,8,'4'),(9,9,'4'),(10,6,'4'),(10,7,'4'),(10,8,'4'),(10,9,'4'),(6,10,'3'),(6,11,'2'),(7,11,'2'),(7,12,'3'),(8,12,'2'),(7,10,'5'),(8,11,'5')): L[y][x]=c
save(grid('\n'.join(map(''.join,L)),H),'block/wreck_plating_1')
strip='''
5665556656555661
6444344444444431
5443444444434421
5402344444440231
5423444434442321
oooooooRoooooop1
opppppprppppppp1
pppppqpppppppqp1
qqqqqqqqqrqqqqq1
5444443444444431
4444444444344421
5344444444443431
5402444444440231
5423344444342321
4333333323333321
1111111111111110'''
save(grid(strip,H),'block/striped_wreck_plating')
sc='''
3323332213332231
3221222111222211
3211111211111210
210011111100110k
31011kk110111110
2111kKkk01112110
211kKjKk0011110k
321kKjKkk0111110
3211kKKkk0010110
21110kkk00111110
211110000111kk1k
321111011110Kk10
2100111111100010
211011121111100k
2110110011100110
kkk0kk0kkkk0kkkk'''
save(grid(sc,{**H,'0':'#2B2B33','1':'#3A3A42','2':'#4F4E53','3':'#6F6A68','k':'#24232A','K':'#302F36','j':'#353238'}),'block/scorched_wreck_plating')
# ---- inside: quilted cloth panel, buttons, yellowed by smoke
C={'a':'#6F6655','b':'#8B806A','c':'#A79A80','d':'#BDB093','e':'#D0C4A7','f':'#E0D6BC','s':'#5A5346','t':'#C9A24E'}
pan='''
efffeebaefffeeba
fedddcbafedddcba
fddddcbafddddcba
eddddcaaeddddcaa
eddccbaaeddccbaa
bccbbaasbccbbaas
abbaaassabbaaass
aaassstaaaassssa
efffeebaefffeeba
fedddcbafeddccba
fddddcbafddcccba
eddddcaaedddccaa
eddccbaaeddccbaa
bccbbaasbccbbaas
abbaaassabbaaass
aassssaaaassssaa'''
save(grid(pan,C),'block/wreck_panel')
# ---- deck: tread plate, vanilla-size diamonds, worn path down the middle
D={'0':'#2A2D37','1':'#3B3F4B','2':'#4C515D','3':'#5E636E','4':'#747982','5':'#8D9197'}
dk='''
3333333333333331
3225222252222211
3252222522225211
3222222222252211
3222522222222211
3225222522222211
3252225222252211
3222222222522211
3225222222222211
3252222522225211
3222225222252211
3222222222222211
3222522252222211
3225222522225211
3222222222252211
1111111111111110'''
g=grid(dk,D); 
for y in range(1,15):
    for x in range(1,15):
        if dk.strip().split('\n')[y][x]=='5' : 
            if (x+1<15) and dk.strip().split('\n')[y][x+1]=='2': g.putpixel((x+1,y),rgb(D['1']))
save(g,'block/wreck_deck')
# ---- girder: open truss look, solid block
G={'0':'#191B24','1':'#2E323E','2':'#4A4F5C','3':'#686D78','4':'#8A8E95','5':'#A9ABAD'}
gi='''
4530000000000342
4530000000003432
4533000000034032
4532300000340032
4530230003400032
4530023034000032
4530002340000032
4530003423000032
4530034002300032
4530340000230032
4533400000023032
4534000000002332
4540000000000232
4533000000003332
4532111111112232
4531222222221132'''
save(grid(gi,G),'block/wreck_girder')
ge='''
4555555555555543
5433333333333332
5320000000000132
5302100000012032
5300210000120032
5300021001200032
5300002112000032
5300001441000032
5300001441000032
5300002112000032
5300021001200032
5300210000120032
5302100000012032
5320000000000132
4332222222222221
3222222222222210'''
save(grid(ge,G),'block/wreck_girder_top')
# ---- vent: slats, one bent open. somebody left that way
ve='''
5665555655565551
6111111111111131
5100000000000121
5134444444444131
51000kkkkkk00121
5133334444444131
51000kkkkkk00121
5134444kkk333131
5100kkkkkkkk0121
51334kkkkkk44131
5100kkkkkkkk0121
5134443kkk444131
51000kkkkkk00121
5134444444433131
4311111111111121
1111111111111110'''
save(grid(ve,H),'block/wreck_vent')
# ---- console: cracked screen, one line still alive
S={**H,'g':'#0E1C22','h':'#143039','i':'#1E4E58','c':'#6FE3F0','C':'#2A8FB0','w':'#D8FFFF','y':'#E8A33A','x':'#7A2A20','X':'#D8432C'}
co='''
5665556656555661
6111111111111131
51gggghggggig121
51ggghwgggigg131
51cccwhggiggg121
51gggghwCCgCg131
51ggghgghgggg121
51igghgggwggg131
51ghggggghggg121
5111111111111121
5333333333333331
52KKy2KKK2XK2321
5211k2k1k2kk2321
52KK2KK2KKK23321
4333333333333321
1111111111111110'''
save(grid(co,S),'block/dead_console')
cg='\n'.join(''.join(c if c in 'cCw' and 2<=y<=8 else 'X' if c=='X' else '.' for c in r) for y,r in enumerate(co.strip().split('\n')))
# ---- lamp
La={**H,'a':'#FFF6D8','b':'#FFE3A0','c':'#F5BE62','d':'#C98A3A','e':'#8E8A7E','f':'#A6A294','g':'#6F6C66'}
def lamp(on):
    t='''
5665556656555661
61111111111111 1
51cbbbbbbbbbbc21
51baaaaaaaaaab31
51baaaaaaaaaab21
51baaaaaaaaaab31
51cbbbbbbbbbbc21
51dccccccccccd31
51cbbbbbbbbbbc21
51baaaaaaaaaab31
51baaaaaaaaaab21
51baaaaaaaaaab31
51cbbbbbbbbbbc21
5111111111111131
4333333333333321
1111111111111110'''.replace(' ','3')
    if not on: t='\n'.join(r[:2]+''.join({'a':'f','b':'e','c':'g','d':'1'}.get(c,c) for c in r[2:14])+r[14:] if 0<i<13 else r for i,r in enumerate(t.strip().split('\n')))
    return grid(t,La)
save(lamp(1),'block/failing_lamp_on'); im=lamp(0)
for x,y in ((5,4),(6,5),(7,5),(8,4),(9,3)): im.putpixel((x,y),rgb('#3E424F'))
save(im,'block/failing_lamp')
# ---- locker
Lk={**H,'a':'#23424A','b':'#2F5A62','c':'#3F737A','d':'#558C90','e':'#77A9A8','t':'#C9A24E','T':'#8A6A2E'}
fr='''
5665556656555661
6111111111111131
51eeeeeeeeeed121
51eccccccccca131
51ec0000000ca121
51ecbbbbbbbca131
51ec0000000ca121
51eccccccccca131
51oooooooooop121
51ecccccccTTa131
51ecccccccttk121
51eccbccccTtk131
51ecccccccTTa121
51daaaaaaaaaa131
4311111111111121
1111111111111110'''
save(grid(fr,Lk),'block/wreck_locker_front')
op='''
5665556656555661
6111111111111131
51kkkkkkkkkkk121
51kKKKKKKKKKk131
51kKKKKKKKKKk121
51kKjjKKKKKKk131
51k22222222kk121
51kKKKKKKKKKk131
51kKKKKKKKKKk121
51kKKKKKKjjKk131
51k22222222kk121
51kKKKKKKKKKk131
51kKKjjjKKKKk121
51kkkkkkkkkkk131
4311111111111121
1111111111111110'''
save(grid(op,Lk),'block/wreck_locker_front_open')
save(grid('''
5665556656555661
61bbbbbbbbbbbb31
51bccccccccccb21
51bcccccccccca31
51bcccccccccca21
51bcccbccccccb31
51bcccccccccca21
51bcccccccccca31
51bccccccccbca21
51bcccccccccca31
51bcccccccccca21
51bccbbcccccca31
51bcccccccccca21
51aaaaaaaaaaaa31
4333333333333321
1111111111111110''',Lk),'block/wreck_locker_side')
# ---- flame and bolt, additive
def rows(w,h,fn,path):
    im=Image.new('RGBA',(w,h),(0,0,0,0))
    for y in range(h):
        for x in range(w):
            c=fn(x,y)
            if c: im.putpixel((x,y),rgb(c))
    p=ROOT+'textures/entity/'+path+'.png'; im.save(p)
r=random.Random(3); jag=[r.randint(-2,2) for _ in range(32)]
def fl(x,y):
    d=abs(x-7.5); R=7.5*(1-(y/31)**1.4)+jag[y]*.35*(y/31)
    if d>R: return None
    q=d/max(R,.1)*.6+y/31*.75
    return '#FFF0C8' if q<.22 else '#FFC860' if q<.45 else '#F08028' if q<.72 else '#8A3010' if q<1.02 else '#381006'
rows(16,32,fl,'raider_flame')
rows(4,16,lambda x,y:(('#401004','#C85018','#C85018','#401004') if y<5 else ('#A83C10','#FFB040','#FFB040','#A83C10') if y<11 else ('#F08020','#FFF0C0','#FFF0C0','#F08020') if y<15 else (None,'#FFC060','#FFC060',None))[x],'raider_bolt')
# ---- models
B=ROOT+'models/block/'; I=ROOT+'models/item/'; S_=ROOT+'blockstates/'; N='spacecraft:block/'
def J(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=1)
def cube(n): J(B+n+'.json',{'parent':'block/cube_all','textures':{'all':N+n}})
for n in ('wreck_plating','wreck_plating_1','scorched_wreck_plating','striped_wreck_plating','wreck_panel','wreck_deck','failing_lamp','failing_lamp_on'): cube(n)
rot=lambda n:[{'model':N+n},{'model':N+n,'y':180}]
J(S_+'wreck_plating.json',{'variants':{'':[{'model':N+'wreck_plating','weight':3},{'model':N+'wreck_plating_1'}]}})
J(S_+'scorched_wreck_plating.json',{'variants':{'':[{'model':N+'scorched_wreck_plating',**({'y':r} if r else {}),**({'x':x} if x else {})} for r in (0,90,180,270) for x in (0,90,180)]}})
for n in ('striped_wreck_plating','wreck_panel','wreck_deck'): J(S_+n+'.json',{'variants':{'':{'model':N+n}}})
J(B+'wreck_girder.json',{'parent':'block/cube_column','textures':{'side':N+'wreck_girder','end':N+'wreck_girder_top'}}); J(B+'wreck_girder_horizontal.json',{'parent':'block/cube_column_horizontal','textures':{'side':N+'wreck_girder','end':N+'wreck_girder_top'}})
J(S_+'wreck_girder.json',{'variants':{'axis=y':{'model':N+'wreck_girder'},'axis=z':{'model':N+'wreck_girder_horizontal','x':90},'axis=x':{'model':N+'wreck_girder_horizontal','x':90,'y':90}}})
for n in ('wreck_vent','dead_console'): J(B+n+'.json',{'parent':'block/orientable_with_bottom','textures':{'front':N+n,'side':N+'wreck_plating','top':N+'wreck_plating','bottom':N+'wreck_plating'}})
face=lambda mdl:{f'facing={d}':{'model':mdl,**r} for d,r in dict(north={},south={'y':180},west={'y':270},east={'y':90},up={'x':270},down={'x':90}).items()}
for n in ('wreck_vent','dead_console'): J(S_+n+'.json',{'variants':face(N+n)})
J(S_+'failing_lamp.json',{'variants':{'lit=true':{'model':N+'failing_lamp_on'},'lit=false':{'model':N+'failing_lamp'}}})
for s in ('','_open'): J(B+'wreck_locker'+s+'.json',{'parent':'block/orientable_with_bottom','textures':{'front':N+'wreck_locker_front'+s,'side':N+'wreck_locker_side','top':N+'wreck_locker_side','bottom':N+'wreck_locker_side'}})
J(S_+'wreck_locker.json',{'variants':{f'{k},open={o}':v for o,s in (('false',''),('true','_open')) for k,v in face(N+'wreck_locker'+s).items()}})
IDS=('wreck_plating','scorched_wreck_plating','striped_wreck_plating','wreck_panel','wreck_deck','wreck_girder','wreck_vent','dead_console','failing_lamp','wreck_locker')
for n in IDS: J(I+n+'.json',{'parent':N+(n if n!='failing_lamp' else 'failing_lamp_on')})
for n in ('hull_ripper','star_eater','wreck_stowaway','raider','raider_captain','raider_skiff','castaway'): J(I+n+'_spawn_egg.json',{'parent':'item/template_spawn_egg'})
# contact sheet, 4x4 tiled
T=['wreck_plating','striped_wreck_plating','scorched_wreck_plating','wreck_panel','wreck_deck','wreck_girder','wreck_girder_top','wreck_vent','dead_console','failing_lamp_on','failing_lamp','wreck_locker_front','wreck_locker_front_open','wreck_locker_side']
S=Image.new('RGB',(7*200,2*200),(40,40,50))
for i,n in enumerate(T):
    a=Image.open(ROOT+f'textures/block/{n}.png').convert('RGB'); t=Image.new('RGB',(48,48)); b=Image.open(ROOT+'textures/block/wreck_plating_1.png').convert('RGB') if n=='wreck_plating' else a
    for u in range(3):
        for v in range(3): t.paste(b if (u,v) in((1,1),(2,0)) else a,(u*16,v*16))
    S.paste(t.resize((192,192),0),(i%7*200+4,i//7*200+4))
S.save('/tmp/bp/s.png')
# ---- items
K={'k':'#14141E','0':'#272637','1':'#3A3850','2':'#565470','3':'#7D7B96','4':'#A9A8BA','o':'#F0842A','O':'#FFC060','r':'#A8441C',
 'b':'#6A4A20','B':'#A8742C','c':'#D8A848','C':'#F2D488','s':'#0D2420','g':'#1C5040','G':'#46C890','W':'#C8FFE0','n':'#5A5F6C','m':'#8A8F98',
 'd':'#0B0C16','D':'#141628','e':'#20243E','f':'#343A5E','w':'#DFF0FF','v':'#7FB6E0'}
save(grid('''
................
.....kkkk.......
...kk3443kk.....
..k34432233k....
..k43k..kk23k...
.k43k.....k12k..
.k33k......k12k.
.k23k......k12k.
.k122k....k012k.
..k112k..k0011k.
..k0112k..kkkk..
...k001rk.......
...k0orOok......
....korook......
.....kkkk.......
................''',K),'item/ripper_hook')
save(grid('''
................
...ddddd........
..deeffeedd.....
.dDefwfeeeed....
.dDDeefeeDDed...
..dDDeeeDvDeed..
..ddDeeDDDDefd..
.dDDDDeeDDeefed.
.dDwDDDeeeeffed.
.ddDDDDDeeefeDd.
..dDvDDDDeeeDd..
..dDDDDwDDeDd...
...ddDDDDDDdd...
.....dDDvDDd....
......dddDd.....
.........d......''',K),'item/starless_hide')
save(grid('''
..........bb....
..........cb....
...bbbbbbbcbb...
..bcCCCCCCccBb..
..bCssssssscBb..
..bCsgGGGgscBb..
..bCgGsssGgcBb..
..bCGsgWgsGcBb..
..bCgssgssgcBb..
..bCsssgssscBb..
..bcccccccccBb..
..bBnmBnmBroBb..
..bBnnBnnBrrBb..
...bBBBBBBBBb...
....bbbbbbbb....
................''',K),'item/motion_tracker')
for n in ('ripper_hook','starless_hide','motion_tracker'): J(I+n+'.json',{'parent':'item/generated','textures':{'layer0':'spacecraft:item/'+n}})
S=Image.new('RGB',(600,200),(139,139,139))
for i,n in enumerate(('ripper_hook','starless_hide','motion_tracker')): t=Image.open(ROOT+f'textures/item/{n}.png').convert('RGBA').resize((192,192),0); S.paste(t,(i*200+4,4),t)
S.save('/tmp/bp/items.png')
