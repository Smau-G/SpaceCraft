"""telas.py: the real machine screens in brass and dials. One background per machine (slots, dial faces, glass tubes, plates) + pecas.png with the
moving parts. Positions are the ones in MachineKind.java. No words are baked, the game writes them. python3 telas.py -> textures/gui/maquina, /tmp/telas.png"""
import tela
from tela import *
tela.W,tela.H=512,256
OUT=ROOT+'textures/gui/maquina/'; os.makedirs(OUT,exist_ok=True)
K=B['k']; GL='#22272A'
def well(s,x,y,w,h,f='#1E2022'):
    """sunk plate: dark rim, lit lower lip"""
    s.r(x,y,w,h,B['l']); s.r(x,y,w-1,h-1,K); s.r(x+1,y+1,w-2,h-2,f); s.r(x+1,y+1,w-2,1,'#121315'); s.r(x+1,y+1,1,h-2,'#121315')
def title(s,w,tw=116):
    x=(w-tw)//2; s.r(x,5,tw,12,K); s.r(x+1,6,tw-2,10,'#1E2022'); s.r(x+1,6,tw-2,1,'#34383A')
    for a in (x+3,x+tw-5): s.r(a,10,2,2,BR['l']); s.p(a+1,11,BR['d'])
def bolt(s,x,y,c='#8A6A2A'): s.st(x,y,'...##\n..##.\n.####\n..##.\n.##..\n.#...',{'#':c})
def face(s,cx,cy,r,red=(0,.15),icon='bolt'):
    """dial without its hand"""
    dial(s,cx,cy,r,0,5,red,ndiv=10,needle='#00000000') if 0 else _face(s,cx,cy,r,red)
    if icon=='bolt': bolt(s,cx-2,cy+r//2-3)
    elif icon=='air': s.st(cx-4,cy+r//2-3,'.##....\n#..#...\n#..#.#.\n#..#..#\n.##..#.\n....###',{'#':'#4A7C98'})
def _face(s,cx,cy,r,red):
    def f(dx,dy,d):
        if d>r-.4: return K
        if d>r-1.6: return BR['h'] if dx+dy<-r*.5 else BR['l'] if dx+dy<0 else BR['m'] if dx+dy<r*.7 else BR['d']
        if d>r-2.6: return BR['d']
        if d>r-3.6 and dx+dy<0: return CRE[1]
        return CRE[2]
    s.disc(cx,cy,r,f); A=lambda v:math.radians(-225+270*v)
    if red:
        for i in range(200):
            v=red[0]+(red[1]-red[0])*i/199
            for q in (r-4,r-5): s.p(round(cx+q*math.cos(A(v))),round(cy+q*math.sin(A(v))),'#C8482E')
    for i in range(11):
        a=A(i/10)
        for q in range(4,7 if i%2==0 else 5): s.p(round(cx+(r-q)*math.cos(a)),round(cy+(r-q)*math.sin(a)),'#26221C')
    for i in range(3): s.p(cx-r//2-i+1,cy-r//2+i-1,'#FFFFFF')
def tube(s,x,y=19,w=20):
    """empty glass with brass caps; liquid goes in x+3,y+4,w-6,50"""
    s.r(x,y,w,58,K); s.r(x+1,y+1,w-2,56,GL); s.r(x+3,y+4,w-6,50,'#10181C')
    for b in (y+1,y+53): s.r(x+1,b,w-2,4,'#B08A3C'); s.r(x+1,b,w-2,1,'#E8CC7C'); s.r(x+1,b+3,w-2,1,'#6E5220'); s.p(x+3,b+1,'#6E5220'); s.p(x+w-4,b+1,'#6E5220')
    for k in range(1,5): s.r(x+w-2,y+4+k*10,2,1,'#E8E2CC')
def pipe(s,a,b,y=48):
    s.r(a,y-4,b-a,8,K); s.r(a,y-3,b-a,1,'#F0A880'); s.r(a,y-2,b-a,3,'#C8744A'); s.r(a,y+1,b-a,2,'#8A4426')
    for f in (a,b-4): s.r(f,y-6,4,12,K); s.r(f+1,y-5,2,10,'#D88A5C'); s.r(f+1,y-5,2,1,'#FFC8A0'); s.r(f+1,y+4,2,1,'#8A4426')
ARR=['.'*13+'#'+'.'*10]+['.'*13+'#'*k+'.'*(11-k) for k in (2,3)]
def arrow_mask():
    """24x15 arrow"""
    m=[]
    for j in range(15):
        k=abs(j-7); row=''.join('#' if (i<14 and 4<=j<=10) or (14<=i<14+8-k) else '.' for i in range(24)); m.append(row)
    return m
AM=arrow_mask()
def arrow(s,x,y,on=False):
    for j,r in enumerate(AM):
        for i,c in enumerate(r):
            if c!='#': continue
            edge=any(not(0<=a<24 and 0<=b<15 and AM[b][a]=='#') for a,b in((i-1,j),(i,j-1))); low=any(not(0<=a<24 and 0<=b<15 and AM[b][a]=='#') for a,b in((i+1,j),(i,j+1)))
            if on: s.p(x+i,y+j,'#FFE49A' if edge else '#B4521A' if low else '#F0A040' if j<8 else '#E07E2C')
            else: s.p(x+i,y+j,K if edge else B['l'] if low else '#2C2620')
FL='''......#.......
......##......
...#..###.....
...##.####....
..#####.##.#..
..####..#####.
.####....####.
.###......###.
.###......###.
..##......##..
...##....##...'''.split('\n')
def flame(s,x,y,on=False):
    for j,r in enumerate(FL):
        for i,c in enumerate(r):
            if c=='#': s.p(x+i,y+j,('#FFE49A' if j<4 else '#F0A040' if j<7 else '#D8602A') if on else '#2C2620'); 
            if c=='#' and not on and (j==10 or FL[j+1][i]!='#'): s.p(x+i,y+j+1,B['l'])
def wheels(s,x,y,n):
    """mechanical counter: n empty digit wheels of 9x15"""
    s.r(x,y,n*9+3,17,B['l']); s.r(x,y,n*9+2,16,K)
    for i in range(n):
        X=x+1+i*9; s.r(X,y+1,8,14,'#1C1A18'); s.r(X,y+1,8,2,'#0E0D0C'); s.r(X,y+3,8,1,'#34302A'); s.r(X,y+13,8,2,'#0E0D0C')
def status(s,x,y,w,h=20):
    well(s,x,y,w,h); 
def slots(s,l): 
    for x,y in l: slotB(s,x-1,y-1)
def big(s,x,y):
    """output slot in a brass collar"""
    s.r(x-5,y-5,26,26,K); s.r(x-4,y-4,24,24,BR['b']); s.r(x-4,y-4,24,1,BR['h']); s.r(x-4,y-4,1,24,BR['l']); s.r(x-4,y+19,24,1,BR['d']); s.r(x+19,y-4,1,24,BR['d']); s.r(x-2,y-2,20,20,BR['d']); slotB(s,x-1,y-1)
def player(s,x,y): slots(s,[(x+i%9*18,y+i//9*18+(4 if i>=27 else 0)) for i in range(36)])
KIND={}   # id:(in,out,tanksIn,tanksOut,energy)
for l in '''combustion_generator 1 0 1 0 1|solar_panel 0 0 0 0 1|fusion_generator 1 0 0 0 1|battery_bank 1 0 0 0 1|fluid_tank 0 0 1 0 0|crusher 1 2 0 0 1|arc_furnace 4 1 0 0 1|metal_press 2 1 0 0 1|circuit_fabricator 4 1 0 0 1|refinery 2 1 1 1 1|ice_melter 1 0 0 1 1|electrolyzer 0 0 1 2 1|atmosphere_collector 0 1 0 1 1|hydroponic_bay 2 2 1 1 1|oxygen_distributor 1 0 1 0 1|thermal_regulator 0 0 0 0 1|suit_station 2 1 1 0 1'''.split('|'): a=l.split(); KIND[a[0]]=[int(v) for v in a[1:]]
def slotpos(k):
    i,o,ti,to,e=KIND[k]; wide=i>2 or(i==2 and ti==0)
    if k=='suit_station': return [(100,24),(82,51),(118,51)],0
    ax=122 if wide else 104
    if i==1: L=[(82,29 if k in('combustion_generator','fusion_generator') else 40)]
    elif i==2: L=[(82,40),(100,40)] if wide else [(82,31),(82,49)]
    else: L=[(82+n%2*18,31+n//2*18) for n in range(i)]
    L+=[(ax+31,40)] if o==1 else [(ax+31,31+n*18) for n in range(o)]
    return L,ax
def tankx(k,n): i,o,ti,to,e=KIND[k]; return 56 if n<ti else 168-(ti+to-1-n)*22
def screen(k):
    i,o,ti,to,e=KIND[k]; s=S(); plateB(s,0,0,196,193,sum(map(ord,k))); title(s,196)
    if e: face(s,31,48,20)
    if k=='fluid_tank': tube(s,58,w=80)
    else:
        L,ax=slotpos(k); proc=k in list(KIND)[5:14]
        if proc:
            ex=ax+24
            if ti and not i: pipe(s,76,ax-2); 
            if not i and not ti: # intake grille: what the collector breathes through
                s.disc(84.5,47.5,15.2,lambda dx,dy,d:K)
                def f(dx,dy,d):
                    a=(math.degrees(math.atan2(dy,dx))+d*5)%60; return BR['l'] if d>12.4 and dx+dy<0 else BR['d'] if d>12.4 else '#15171A' if d<2 else '#8A9294' if a<14 else '#5C6466' if a<30 else '#15171A'
                s.disc(84.5,47.5,14,f); s.st(83,46,'.kk.\nkhlk\nklmk\n.kk.',BR)
            if not o: pipe(s,ex+3,tankx(k,0+ti)); 
            if to==2: pipe(s,tankx(k,ti)+20,tankx(k,ti+1)) if tankx(k,ti+1)-tankx(k,ti)>28 else None
            arrow(s,ax,41)
        for n in range(ti+to): tube(s,tankx(k,n))
        for n,(x,y) in enumerate(L):
            if n>=i and o==1 and k!='suit_station': big(s,x,y)
            else: slotB(s,x-1,y-1)
        if k in('combustion_generator','fusion_generator'): flame(s,83,53)
        if k in('combustion_generator','fusion_generator','solar_panel','battery_bank'):
            wheels(s,130,39,6); bolt(s,120,45,'#E4BE62')
        if k=='solar_panel': # sun engraved in the plate
            def f(dx,dy,d):
                a=math.degrees(math.atan2(dy,dx))%45
                return '#2C2620' if 5.6<=d<=6.6 or 9<=d<=13 and min(a,45-a)*d<62 else '#3C3226' if d<5.6 else None
            s.disc(88,47,13,f)
        if k=='oxygen_distributor':
            face(s,124,48,18,(0,.25),'air')
            for n,ic in enumerate(('#####\n#...#\n#...#\n#...#\n#####','.##..\n.##..\n.##..\n####.\n####.','#####\n.###.\n.###.\n..#..\n..#..')): well(s,146,20+n*19,44,17); s.st(149,26+n*19,ic,{'#':'#E4BE62'})
        if k=='thermal_regulator':
            well(s,64,19,24,58,CRE[2]); s.r(74,24,4,46,K); s.r(75,25,2,44,'#FFFFFF')
            for n in range(9): s.r(80,25+n*5,5 if n%4==0 else 3,1,'#26221C')
            s.st(72,67,'..kkkk..\n.kDDDDk.\nkDwDDDDk\nkDDDDDDk\nkDDDDDDk\n.kDDDDk.\n..kkkk..',{'k':K,'D':'#D03A24','w':'#FFC0A8'}); wheels(s,108,39,5); s.st(158,41,'.##..\n#..#.\n.##..',{'#':'#E4BE62'})
        if k=='suit_station':
            well(s,145,19,42,58)
            for n in range(6): s.r(148+n%2*19,21+n//2*18,17,17,'#2A2E30'); s.r(148+n%2*19,21+n//2*18,17,1,'#3A4044')
    status(s,10,82,176); player(s,18,109); return s,196,193
def assembler():
    s=S(); plateB(s,0,0,196,226,5); title(s,196); face(s,168,40,19); status(s,25,20,102,14)
    for n in range(7): s.r(11+n*18,55,17,17,'#3A2F24'); s.r(11+n*18,55,17,1,K); s.r(11+n*18,71,17,1,B['l'])
    slots(s,[(18+i%6*18,84+i//6*18) for i in range(12)]); arrow(s,128,95); big(s,162,94); status(s,10,123,116,15); player(s,18,142); return s,196,226
def table():
    s=S(); plateB(s,0,0,310,224,12); x,y,w,h=12,12,180,116; s.r(x-2,y-2,w+4,h+4,K); s.r(x-1,y-1,w+2,h+2,B['d']); s.r(x,y,w,h,'#1F4468'); q=random.Random(6)
    for _ in range(260):
        a,b,l=q.randrange(w-5),q.randrange(h),q.randint(2,5)
        for i in range(l): s.p(x+a+i,y+b,q.choice(('#214870','#1D4062')))
    for i in range(12,w,14): s.r(x+i,y,1,h,'#2A547C')
    for j in range(9,h,14): s.r(x,y+j,w,1,'#2A547C')
    for a,b in ((x+4,y-3),(x+w-16,y-3),(x+4,y+h-4),(x+w-16,y+h-4)): s.r(a,b,12,7,K); s.r(a+1,b+1,10,5,'#B08A3C'); s.r(a+1,b+1,10,1,'#E8CC7C'); s.r(a+1,b+5,10,1,'#6E5220')
    well(s,214,11,72,14); well(s,200,30,100,16); s.r(236,35,26,8,K); big(s,206,56); well(s,230,51,70,26); face(s,221,102,18); 
    s.disc(273,100,17,lambda dx,dy,d:K if d>16 else BR['h'] if d>14.4 and dx+dy<-6 else BR['l'] if d>14.4 and dx+dy<2 else BR['d'] if d>14.4 else K)
    wheels(s,206,137,6); well(s,190,158,110,56); s.r(188,133,1,82,K); s.r(189,133,1,82,B['l']); player(s,18,140); return s,310,224
def parts():
    """pecas.png 256x64: moving parts"""
    s=S(); arrow(s,0,0,True); flame(s,24,0,True)
    for n,(on,c) in enumerate(((1,'g'),(1,'a'),(1,'r'),(0,'g'))): lamp(s,40+n*8,0,on,c)
    # glass gleam over the liquid 14x50 at 0,16
    s.r(1,17,1,47,'#FFFFFF90'); s.r(12,17,1,47,'#FFFFFF30'); s.r(2,17,1,5,'#FFFFFF50')
    # enamel buttons 27x27 at 16,20 (up) 44,20 (lit)
    for n,(a,b,c) in enumerate((('#FF9A5A','#E0632A','#B0441A'),('#FFC890','#F08444','#C8581E'))): s.disc(29+n*28,33,13,lambda dx,dy,d,a=a,b=b,c=c:K if d>12.6 else a if dx+dy<-9 else b if dx+dy<6 else c)
    for n in range(2): s.st(26+n*28,29,'..##.....\n..####...\n..######.\n..#######\n..######.\n..####...\n..##.....',{'#':'#FFF0DC'})
    # plate buttons, stretched by the code only in their flat middle: 64x14 at 80,0 / 80,14
    for n,(h,m,d) in enumerate((('#E8CC7C','#8A6A34','#4E3814'),('#FFF0B8','#B08A3C','#6E5220'))):
        y=n*14; s.r(80,y,64,14,K); s.r(81,y+1,62,12,m); s.r(81,y+1,62,1,h); s.r(81,y+1,1,12,BR['l']); s.r(81,y+12,62,1,d); s.r(142,y+1,1,12,d)
        for i,t in enumerate(('...#\n..##\n.###\n####\n.###\n..##\n...#','#...\n##..\n###.\n####\n###.\n##..\n#...')):
            X=80+i*14; Y=28+n*14; s.r(X,Y,12,14,K); s.r(X+1,Y+1,10,12,m); s.r(X+1,Y+1,10,1,h); s.r(X+1,Y+1,1,12,BR['l']); s.r(X+1,Y+12,10,1,d); s.r(X+10,Y+1,1,12,d); s.st(X+4,Y+3,t,{'#':'#F2EDDA'})
    s.st(110,30,'.kkkkkkk.\nkwwwwwwlk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nkwllllldk\nklddddddk\n.kkkkkkk.',{'k':K,'w':'#F4F4EE','l':'#C8CCC8','d':'#848C8C'})
    return s
def save(s,n,w=256,h=256): s.im.crop((0,0,w,h)).save(OUT+n+'.png')
if __name__=='__main__':
    sh=Image.new('RGBA',(196*5+310,195*4+40),(60,60,70,255))
    for n,k in enumerate(KIND): s,w,h=screen(k); save(s,k); sh.alpha_composite(s.im.crop((0,0,w,h)),(n%5*198,n//5*195))
    s,w,h=assembler(); save(s,'vehicle_assembler'); sh.alpha_composite(s.im.crop((0,0,w,h)),(990,0)); s,w,h=table(); save(s,'trajectory_table',512,256); sh.alpha_composite(s.im.crop((0,0,w,h)),(980,230)); p=parts(); save(p,'pecas',256,64); sh.alpha_composite(p.im.crop((0,0,160,64)),(990,470)); sh.resize((sh.width*3//2,sh.height*3//2),0).save('/tmp/telas.png')
