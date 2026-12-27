"""SpaceCraft metal blocks, hull and machines: textures and the relief models."""
from maq_items import *
B={}
def new(id,pal,fill): B[id]=P(pal,fill=fill); return B[id]
# ---------------------------------------------------------------- refined metal blocks
A=M['aluminum']; a=new('aluminum_block',A,'3')            # rolled bars
for y in (0,4,8,12):
    a.l('5',f'0,{y} 15,{y}').l('4',f'0,{y+1} 15,{y+1}').l('2',f'0,{y+3} 15,{y+3}')
a.l('3','4,1 7,1').l('3','11,5 13,5').l('3','2,9 5,9').l('3','9,13 12,13').l('4','1,2 5,2').l('4','8,6 11,6').l('4','10,10 14,10').l('4','3,14 6,14').l('4','6,0 8,0').l('4','1,8 3,8').l('4','12,12 14,12').l('4','9,4 10,4')
a.l('5','0,0 0,14').l('2','15,1 15,15').l('1','0,15 15,15')
a=new('titanium_block',{**M['titanium'],'a':'#A184D6','b':'#C9B6EC'},'3')  # four pressed plates, violet anodised edge
for x in (0,8):
    for y in (0,8):
        a.r('3',x,y,x+7,y+7).l('5',f'{x},{y} {x+6},{y}').l('5',f'{x},{y} {x},{y+6}').l('1',f'{x},{y+7} {x+7},{y+7}').l('1',f'{x+7},{y} {x+7},{y+7}').r('4',x+1,y+1,x+5,y+2).r('4',x+1,y+3,x+2,y+4).l('2',f'{x+3},{y+6} {x+6},{y+6}').l('2',f'{x+6},{y+4} {x+6},{y+6}').p('4',f'{x+3},{y+3}')
a.p('a','6,7 7,7 8,7 9,7 7,6 7,8 7,9 8,9 9,8').p('b','8,8').p('a','0,7 15,7 7,0 7,15')
a=new('cobalt_block',M['cobalt'],'2')                     # polished, framed, with a glass-like glare
a.r('3',1,1,14,14).l('4','0,0 15,0').l('4','0,0 0,15').l('5','0,0 5,0').l('1','15,1 15,15').l('1','1,15 15,15').r('1',2,2,13,13).r('2',3,3,13,13).f('3','3,3 12,3 3,12').f('4','3,7 7,3 9,3 3,9').l('5','3,6 6,3').f('3','9,13 13,9 13,11 11,13').l('4','13,3 13,12').l('4','3,13 13,13').p('5','13,13').p('1','2,13 13,2')
a=new('tungsten_block',{**M['tungsten'],'a':'#C98F62','b':'#7E604E'},'2')     # armour plate
a.l('4','0,0 15,0').l('4','0,0 0,15').l('1','15,1 15,15').l('1','1,15 15,15').r('3',1,1,13,2).r('3',1,1,2,13).r('1',3,3,12,12).r('2',4,4,12,12).l('a','4,12 12,12').l('a','12,4 12,12').p('5','12,12 11,12 12,11')
a.f('3','4,4 9,4 4,9').l('4','4,7 7,4').p('5','0,0 1,0 2,0 0,1 0,2').p('a','3,0 4,0 0,3 0,4')
for q in ('1,1','13,1','1,13','13,13'):
    x,y=map(int,q.split(',')); a.p('5' if q=='1,1' else '4',q).p('0',f'{x+1},{y+1}').p('1',f'{x+1},{y} {x},{y+1}')
# ---------------------------------------------------------------- raw blocks: lumps that wrap
a=new('raw_aluminum_block',M['aluminum'],'2')
L1='''
  5544
 5554433
554443322
444333221
 32222111
  111100'''
L2='''
 554
55443
544332
433221
 2111'''
L3='''
  44433
 5443322
54433322
43332221
 222111'''
for x,y,t in ((0,0,L1),(8,3,L3),(3,6,L1),(11,8,L2),(14,13,L2),(5,12,L3),(9,14,L2),(15,6,L2)): a.w(x,y,t)
a=new('raw_titanium_block',{**M['titanium'],'a':'#A184D6'},'1')
S1='''
     55
    543
   5432
  54432
 544321
 443210
 43210
  210'''
S2='''
5
544
5443
14432
 14322
  0321
   00'''
for x,y,t in ((0,0,S1),(8,1,S2),(4,6,S2),(9,8,S1),(1,9,S1),(13,5,S2),(6,13,S2),(12,14,S2)): a.w(x,y,t)
a.p('a','2,4 11,12 10,4 6,9 3,13')
a=new('raw_cobalt_block',{**M['cobalt'],'r':'#544C5E','R':'#7C7082','s':'#38303F'},'r')
a.w(0,0,'ssrrr').w(7,7,'RRrr').w(2,8,'RRR').w(12,0,'RR').w(9,15,'Rr').w(0,15,'ss').w(5,7,'ss').w(14,8,'ss')
C1='''
  55
554444
354421
332111
332111
s3211s
 ssss'''
C2='''
   55
 554444
55444444
35444421
33352111
33332111
33332111
s333111s
 ssssss'''
for x,y,t in ((10,13,C1),(0,0,C2),(9,3,C2),(2,9,C2),(11,12,C1)): a.w(x,y,t)
a.w(9,0,' RR\nRrr').w(0,10,'RR\nr').w(10,12,'s')
a=new('raw_tungsten_block',{**M['tungsten'],'a':'#C98F62','b':'#7E604E'},'1')
W1='''
  a5544
 a4443322
a44433322
433332221
333222211
 2221110
  00000'''
W2='''
 a544
a44332
4433221
3322210
 21100'''
for x,y,t in ((0,0,W1),(9,2,W2),(4,6,W1),(12,7,W2),(14,12,W2),(6,12,W2),(0,11,W2)): a.w(x,y,t)
a.p('b','4,4 9,10 12,5')
# ---------------------------------------------------------------- ship materials
H={**T,'h':'#CFCEC9','i':'#BDBDBB'}
a=new('ship_hull',H,'w')      # big smooth plates, seams that run on into the next block
a.r('h',0,12,15,14).l('h','2,3 6,3').l('h','4,8 9,8').l('h','12,5 14,5').l('h','1,10 5,10').l('h','12,10 14,10').l('w','6,12 10,12').l('w','13,13 15,13').l('i','0,14 15,14')
a.l('g','0,15 15,15').l('W','0,0 15,0').l('g','10,0 10,14').l('W','11,0 11,14').l('i','9,1 9,14')
a.l('h','11,8 14,8').l('h','5,5 8,5')
a.p('G','1,2 8,2 1,13 8,13 13,2 13,12').p('W','0,1 7,1 0,12 7,12 12,1 12,11')
a=new('ship_hull_panel',H,'w')
a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','0,15 15,15').l('g','15,1 15,15').r('g',2,2,13,13).r('h',3,3,13,13).l('W','3,13 13,13').l('W','13,3 13,13').l('w','3,3 12,3').l('w','3,3 3,12')
a.r('O',3,9,12,11).r('o',3,9,12,10).l('y','3,9 6,9').r('G',5,5,10,5).r('G',5,7,10,7).l('W','5,6 10,6').l('i','5,8 10,8')
for q in ('1,1','14,1','1,14','14,14'): a.p('G',q)
def bottom(id):
    a=new(id+'_bottom',H,'d'); a.l('G','0,0 15,0').l('G','0,0 0,15').l('D','15,1 15,15').l('D','1,15 15,15').r('D',3,3,12,12).r('K',4,4,11,11).r('D',5,5,11,11)
    for q in ('1,1','14,1','1,14','14,14'): a.p('g',q)
    return a
a=new('landing_pad',{**T,'1':'#2C303B','2':'#3A3F4B','3':'#4A505D','4':'#5F6674'},'2')
for x,y in ((3,3),(8,3),(11,6),(6,6),(3,9),(8,9),(11,12),(6,12)):
    a.p('4',f'{x},{y+1} {x+1},{y}').p('3',f'{x+2},{y}').p('1',f'{x+1},{y+1} {x+2},{y+1}' if 0 else f'{x+1},{y+1}')
a.l('3','0,0 15,0').l('3','0,0 0,15').l('1','15,0 15,15').l('1','0,15 15,15')
a.l('o','0,0 3,0').l('o','0,0 0,3').l('o','12,0 15,0').l('o','0,12 0,15').l('O','0,15 3,15').l('O','12,15 15,15').l('O','15,0 15,3').l('O','15,12 15,15').p('o','0,0 0,15 15,0').p('y','0,0 1,0 0,1')
a.l('1','1,1 3,1').l('1','1,1 1,3').l('1','12,1 14,1').l('1','1,12 1,14')
bottom('landing_pad')
a=new('landing_pad_side',{**T,'1':'#2C303B','2':'#3A3F4B','3':'#4A505D','4':'#5F6674'},'2')
a.r('o',0,0,15,2).l('y','0,0 15,0').l('O','0,2 15,2').l('1','0,3 15,3')
for x in (0,8): a.r('K',x,0,x+7,2); a.g(x,0,'  yyyo\n ooooo\nOOOO')
a.r('3',1,5,14,12).r('1',2,6,14,12).r('2',3,7,13,12).l('4','1,5 14,5').l('4','1,5 1,12').l('1','0,15 15,15').l('3','0,14 15,14')
for x in (4,7,10): a.r('1',x,8,x+1,11).l('4',f'{x},12 {x+1},12')
def frame(a,y0=0):
    a.r('w',0,y0,15,12).l('W',f'0,{y0} 15,{y0}').l('W',f'0,{y0} 0,12').l('g',f'15,{y0+1} 15,12').l('v','1,12 14,12').l('v',f'14,{y0+1} 14,12')
    a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15').l('D','3,14 4,14').l('D','11,14 12,14'); return a
a=new('machine_casing',H,'w'); a.r('d',0,0,15,15)
a.r('v',0,0,15,15).l('W','0,0 15,0').l('W','0,0 0,15').l('G','15,1 15,15').l('G','1,15 15,15').r('d',3,3,12,12).r('G',4,4,12,12).l('W','3,13 13,13').l('W','13,3 13,13').l('g','4,4 11,4').l('g','4,4 4,11')
a.r('d',6,6,10,6).r('d',6,8,10,8).r('d',6,10,10,10).l('g','6,7 10,7').l('g','6,9 10,9').l('g','6,11 10,11')
for q in ('1,1','14,1','1,14','14,14'): a.p('d',q)
a.p('o','7,1 8,1').p('O','9,1').p('g','2,2 13,2').p('G','2,13')
# ---------------------------------------------------------------- machines
def swap(im,m,box=None):
    im=im.copy()
    for y in range(16):
        for x in range(16):
            if box and not(box[0]<=x<=box[2] and box[1]<=y<=box[3]): continue
            c=im.getpixel((x,y))
            for k,v in m.items():
                if c==rgb(k): im.putpixel((x,y),rgb(v))
    return im
def side(id):
    a=frame(new(id+'_side',H,'w')); a.r('g',2,2,13,11).r('v',3,3,13,11).l('W','3,11 13,11').l('W','13,3 13,11'); return a
def top(id):
    a=new(id+'_top',H,'w'); a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','15,1 15,15').l('g','1,15 15,15').r('g',2,2,13,13).r('v',3,3,13,13).l('W','3,13 13,13').l('W','13,3 13,13'); 
    for q in ('1,1','14,1','1,14','14,14'): a.p('G',q)
    return a
REC={}   # recessed pixels of each front: (set, depth)
def rows(x0,y0,t): return {(x0+i,y0+j) for j,l in enumerate(t.strip('\n').split('\n')) for i,c in enumerate(l) if c!=' '}
# oxygen generator: a big round fan; the porthole glows cyan
id='oxygen_generator'; side(id); top(id); bottom(id)
FAN='''
  kkkkkk
 kGGkkkkk
kkgGGkkGkk
kkkGGkGGgk
kkkkWvGGGk
kGGGvdkkkk
kgGGkGGkkk
kkGkkGGgkk
 kkkkkGGk
  kkkkkk'''
FANL='''
  CCcccC
 CDDcccCC
CcdDDccDCC
cccDDcDDdc
cLccWvDDDc
cDDDvdccLc
cdDDcDDccc
CcDccDDdcC
 CCcccDDC
  CCccCC'''
def oxy(n,f):
    a=frame(new(n,H,'w')); a.f('G','5,0 10,0 13,3 13,8 10,11 5,11 2,8 2,3') if 0 else None
    a.l('G','5,1 10,1').p('G','3,3 4,2 11,2 12,3').l('G','2,4 2,9').l('g','13,4 13,9').p('g','3,10 12,10 4,11 11,11').l('W','5,12 10,12')
    a.g(3,2,f).p('o','1,1 1,2').p('O','1,3'); a.p('c' if f is FANL else 'B','14,11 14,10'); return a
oxy(id+'_front',FAN); oxy(id+'_front_on',FANL); REC[id]=(rows(3,2,FAN),1)
a=B[id+'_side']; a.r('d',5,3,10,10).r('B',6,3,9,10).l('C','6,3 6,10').l('c','7,4 7,8').p('L','7,4').l('g','5,5 10,5').l('G','5,8 10,8').l('W','10,3 10,10').p('o','3,4 3,5 3,6')
a=B[id+'_top']; a.r('d',4,4,11,11).r('G',5,5,11,11)
for y in (5,7,9): a.l('k',f'5,{y} 10,{y}')
# electric furnace: glowing serpentine heating element behind a wide mouth
id='electric_furnace'; side(id); top(id); bottom(id)
COIL='''
kkkkkkkkkk
kgGgkkgGgk
kGkGkkGkGk
kGkGkkGkGk
gGkgGGgkGg
kkkkkkkkkk'''
COILL='''
nmmmmmmmmn
myoymmyoym
momoNNomom
momoNNomom
yomyooymoy
nNNNNNNNNn'''
def fur(n,f):
    a=frame(new(n,{**H,'n':'#4A1614','m':'#7A2418','N':'#A83A1C'},'w')); a.r('G',2,2,13,2).l('G','2,3 2,8').l('W','2,9 13,9').l('W','13,3 13,9').g(3,3,f)
    on=f is COILL; a.r('d',3,11,7,11).p('g','4,11 6,11').p('c' if on else 'B','10,11').p('o' if on else 'O','12,11').l('o','2,1 5,1').p('O','6,1'); return a
fur(id+'_front',COIL); fur(id+'_front_on',COILL); REC[id]=(rows(3,3,COIL),2)
a=B[id+'_side']
for y in (4,6,8): a.l('d',f'5,{y} 11,{y}').l('W',f'5,{y+1} 11,{y+1}')
a.l('o','3,10 8,10').p('O','9,10')
a=B[id+'_top']; a.r('d',4,4,11,11).r('K',5,5,11,11)
for x in (5,7,9,11): a.l('G',f'{x},5 {x},11').p('g',f'{x},5')
# metal press: an open C-frame; the ram comes down on the anvil
id='metal_press'; side(id); top(id); bottom(id)
def press(n,on):
    a=new(n,H,'w'); a.r('w',0,0,15,4).l('W','0,0 15,0').l('W','0,0 0,15').l('v','1,4 14,4').l('g','15,1 15,12')
    a.r('w',1,5,2,12).r('w',13,5,14,12).l('W','13,5 13,12').l('g','2,5 2,12').l('W','0,4 0,12')
    a.r('k',3,5,12,9)
    a.r('K',3,2,12,4)
    for x in (3,8): a.g(x,2,'  yyo\n yoo\nyOO').p('.' if 0 else 'K',f'{x},2')
    a.l('G','3,1 12,1')
    a.r('v',3,10,12,10).l('W','2,10 12,10').r('g',3,11,12,12).l('G','3,12 12,12')
    a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15').l('D','3,14 4,14').l('D','11,14 12,14')
    a.p('c' if on else 'B','14,1 13,1').p('G','1,2 14,3 1,12 14,12'); a.p('g','1,1')
    return a
press(id+'_front',0); press(id+'_front_on',1)
a=B[id+'_side']; a.r('d',4,3,8,10).r('G',5,3,8,10).l('g','5,3 5,10').l('w','7,3 7,10').l('W','6,3 6,10').p('o','11,4 11,5 11,6').p('O','11,7').l('d','4,7 8,7')
a=B[id+'_top']; a.r('d',5,5,10,10).r('G',5,5,9,9).r('g',6,6,9,9).r('w',6,6,8,8).p('W','6,6 7,6 6,7').p('o','3,3 4,3 3,4 12,12 11,12 12,11')
a=new(id+'_parts',{**H,'n':'#A83A1C','m':'#FFF0B8'},'d')      # 0-7,0-7 ram; 8-15 hot sheet; 0-15,8-15 dark inner frame
a.r('G',0,0,7,7).l('g','0,0 0,7').l('w','1,0 1,7').l('d','6,0 6,7').l('D','7,0 7,7').l('d','0,5 7,5').r('d',0,6,7,7).l('g','0,6 7,6').l('D','0,7 7,7')
a.r('o',8,0,15,7).r('y',9,1,14,5).r('m',10,2,13,3).l('n','8,7 15,7').l('O','8,6 15,6')
a.r('D',0,8,15,15).l('d','0,8 15,8').l('K','0,15 15,15').l('K','5,8 5,15').l('d','6,8 6,15').l('K','11,8 11,15').l('d','12,8 12,15')
# ship assembler: work table with a blueprint and a robot arm
id='ship_assembler'; side(id); top(id); bottom(id)
SHIP='''
bbBbbbbBbbbb
bbbbbXbbbbXb
bBbbXYXbbbbb
bbbXYXYXbBbb
bXXXYYYXXXbb
bbbbZbZbbbbb'''
def asm(n,on):
    a=new(n,H,'w'); a.r('w',0,5,15,12).l('W','0,5 15,5').l('W','0,5 0,12').l('g','15,6 15,12').l('v','1,12 14,12').r('G',1,6,14,11).l('W','2,12 14,12').l('W','14,7 14,12')
    a.g(2,6,'\n'.join(l+'' for l in SHIP.strip('\n').split('\n')).replace('X','c' if on else 'C').replace('Y','L' if on else 'B').replace('Z','o' if on else 'O'))
    if on: a.p('C','2,6 3,7 13,10 12,11 3,11')
    a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15').l('D','3,14 4,14').l('D','11,14 12,14')
    for x in range(16): a.p('ooKK'[x%4],f'{x},5')
    return a
asm(id+'_front',0); asm(id+'_front_on',1)
a=B[id+'_side']; a.r('w',0,0,15,5).r('w',1,5,14,11).l('W','0,5 0,12')
for x in range(16): a.p('ooKK'[x%4],f'{x},5')
a.r('G',2,7,13,11).r('d',3,8,12,11).r('v',3,8,7,10).r('v',9,8,12,10).l('W','3,8 7,8').l('W','9,8 12,8').l('G','4,9 6,9').l('G','10,9 11,9').l('W','2,11 13,11')
a=B[id+'_top']; a.r('d',2,2,13,13).r('D',3,3,13,13).r('b',4,4,11,11)
for i in (4,7,10): a.l('B',f'4,{i} 11,{i}').l('B',f'{i},4 {i},11')
a.l('G','2,2 13,2').l('G','2,2 2,13').p('o','4,4 5,4 4,5 11,11 10,11 11,10 4,11 11,4')
a=new(id+'_parts',H,'v')       # arm strips
a.r('v',0,0,15,3).l('W','0,0 15,0').l('g','0,2 15,2').l('G','0,3 15,3').r('o',0,4,15,7).l('y','0,4 15,4').l('O','0,6 15,6').l('O','0,7 15,7').r('d',0,8,15,11).l('G','0,8 15,8').l('D','0,11 15,11').r('g',0,12,15,15).l('w','0,12 15,12').l('d','0,15 15,15')
h=B[id+'_holo']=P(H)           # hologram ship
h.g(4,8,'''
   LL
   cc
  cLLc
  cCCc
 ccLLcc
cCc  cCc
c  oo  c''')
# solar generator
id='solar_generator'; side(id); top(id); bottom(id)
def sol(n,on):
    a=new(n,H,'w'); a.r('w',0,8,15,12).l('W','0,8 15,8').l('W','0,8 0,12').l('g','15,9 15,12').l('v','1,12 14,12')
    a.r('K',2,9,8,12).l('W','2,12 8,12').l('G','2,9 8,9')
    for i,x in enumerate((3,5,7)): a.r('c' if on else 'B',x,10,x,11).p('L' if on else 'C',f'{x},10')
    a.g(10,9,'''
 o
oyo
 o'''.replace('o','o' if on else 'O').replace('y','y' if on else 'O'))
    a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15').l('D','3,14 4,14').l('D','11,14 12,14'); return a
sol(id+'_front',0); sol(id+'_front_on',1)
a=B[id+'_side']; a.r('w',0,0,15,12).l('W','0,8 15,8').l('W','0,8 0,12').l('g','15,9 15,12').l('v','1,12 14,12')
for x in (4,6,8,10): a.l('d',f'{x},10 {x},11').p('G',f'{x},10')
a=new(id+'_panel',{**H,'1':'#12224C','2':'#1D3A7C','3':'#2C56A8','4':'#5E90DC','5':'#B9DCFA'},'1')
a.l('W','0,0 15,0').l('W','0,0 0,15').l('g','15,0 15,15').l('g','0,15 15,15')
for x in (1,6,11):
    for y in (1,6,11):
        a.r('2',x,y,x+3,y+3).l('3',f'{x},{y} {x+3},{y}').l('3',f'{x},{y} {x},{y+3}').l('g' if 0 else '1',f'{x+4},{y} {x+4},{y+4}')
a.r('1',5,1,5,14).r('1',10,1,10,14).r('1',1,5,14,5).r('1',1,10,14,10)
a.p('4','1,3 2,2 3,1 1,4 2,3 3,2 4,1 6,8 7,7 8,6 11,13 12,12 13,11 14,11 13,12 12,13').p('5','2,2 7,7 13,11').p('W','5,5 10,5 5,10 10,10')
a=new(id+'_parts',H,'G'); a.l('w','0,0 15,0').r('g',0,1,15,1).l('d','0,3 15,3').r('d',0,4,15,15).r('v',0,8,15,8).r('G',0,9,15,11).l('D','0,15 15,15').l('W','2,4 2,15').l('v','3,4 3,15').l('G','4,4 4,15').l('d','5,4 5,15')
# navigation computer
id='navigation_computer'; side(id); top(id); bottom(id)
ORB='''
bbbbbbbbCCCb
bXbbbzyobbbC
bbbbzyyoobCC
bbCbyyoOCCbb
bCbbyoCCObXb
CbbCCCOObbbb
CCCCbbbbbXbb
bbbbbbbbbbbb'''
OFF='''
kkkkkkkkkkkk
kDDkkkkkkkkk
kDkkkkkkkkkk
kkkkkkKKkkkk
kkkkkKKKKkkk
kkkkkKKKKkkk
kkkkkkKKkkkk
kkkkkkkkkkkk'''
def nav(n,on):
    a=new(n,H,'w'); a.r('w',0,0,15,10).l('W','0,0 15,0').l('W','0,0 0,9').l('g','15,1 15,9').r('G',1,1,14,1).l('G','1,1 1,8')
    a.g(2,1,(ORB.replace('X','L').replace('C','c').replace('z','L') if on else OFF)).l('W','2,9 14,9').l('W','14,1 14,9')
    a.r('w',0,10,15,12).l('W','0,10 15,10').l('g','15,11 15,12').l('v','1,12 14,12').r('d',2,11,6,11).p('c' if on else 'B','9,11').p('o' if on else 'O','11,11').p('c' if on else 'B','13,11')
    a.r('d',0,13,15,15).l('G','0,13 15,13').l('D','0,15 15,15').l('D','3,14 4,14').l('D','11,14 12,14'); return a
nav(id+'_front',0); nav(id+'_front_on',1)
a=B[id+'_side']; a.r('w',0,0,15,12).l('W','0,0 15,0').l('W','0,0 0,12').l('g','15,1 15,12').l('W','0,10 15,10').l('v','1,12 14,12').r('v',1,1,14,9).l('G','8,2 8,8').l('G','10,2 10,8').l('G','12,2 12,8').p('o','2,11 3,11 4,11')
a=B[id+'_top']; a.r('w',0,0,15,15).l('W','0,0 0,15').l('W','0,0 15,0').l('g','15,1 15,15')      # rows 0-6: keyboard (front edge up)
a.r('G',1,1,10,5).r('d',2,2,10,5)
for y,xs in ((2,(2,4,6,8)),(4,(3,5,7,9))):
    for x in xs: a.p('w',f'{x},{y}').p('g',f'{x+1},{y}')
a.r('d',12,1,14,3).p('o','12,1 13,1 12,2').p('O','13,2 14,2 13,3 12,3').p('y','12,1').p('c','12,5').p('C','14,5')
TEX={k:v.im for k,v in B.items()}
