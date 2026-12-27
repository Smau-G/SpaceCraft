# "Acima das Nuvens" - Do frigio no chao, La bemol lidio acima das nuvens. A musica comeca esmagada no fundo, sobe 200 blocos de nuvem, respira la em cima e afunda de novo.
from symlib import *
rng=np.random.default_rng(464); Q=1.04; BAR=4*Q; T0=5.; NB=47; D=int(T0+NB*BAR+9)
tm=lambda b,q: T0+b*BAR+q*Q+.12*np.sin(b*.55)
low=Mix(D); st_=Mix(D); air=Mix(D); far=Mix(D)
def N_(bus,k,n,b,q,du,v,g=-12,p=0,rel=.8,att=0,off=0,det=0):
    m=(midi(n) if isinstance(n,str) else n)+off; bus.add(X(k).note(m,du*Q,v*(1+rng.uniform(-.1,.1)),rel,att,det),tm(b,q)+rng.uniform(-.015,.018),g,p)
prog=['Cm']*6+['Cm','Db','Cm','Bbm','Cm','Db','Fm','Cm','Db','Cm']+['Cm','Fm','Bbm','Db','Ab/C','Db','Bb/D','Ebs','Fm','Ab/C','Db','Eb']+['Ab','Bb/Ab','Fm9','Cm7','Ab','Bb/Ab','Gm7','Cm7','Fm9','Gm7','Ab','Bbs']+['Db','Ab/C','Bbm','Db','Cm','Db','Cm']
BASS={'Cm':'C2','Db':'C#2','Bbm':'A#1','Fm':'F1','Ab/C':'C2','Bb/D':'D2','Ebs':'D#2','Eb':'D#2','Ab':'G#1','Bb/Ab':'G#1','Fm9':'F1','Cm7':'C2','Gm7':'G1','Bbs':'A#1'}
VO={'Cm':['C3','G3','D#4'],'Db':['C#3','G#3','F4'],'Bbm':['C#3','A#3','F4'],'Fm':['C3','G#3','F4'],'Ab/C':['D#3','G#3','C4'],'Bb/D':['F3','A#3','D4'],'Ebs':['D#3','A#3','F4','G#4'],'Eb':['D#3','A#3','G4'],
 'Ab':['D#3','C4','G4','A#4'],'Bb/Ab':['F3','D4','A#4'],'Fm9':['G#3','C4','G4','D#4'],'Cm7':['G3','A#3','D#4','G4'],'Gm7':['F3','A#3','D4','G4'],'Bbs':['F3','A#3','D#4','F4']}
pcs=lambda k:sorted({midi(x)%12 for x in VO[k]}|{midi(BASS[k])%12})
# --- fundo: sintetizador FM grave que pulsa devagar, como a pressao no casco
for b,k in enumerate(prog):
    r=midi(BASS[k]); r=r if r>=31 else r+0
    v=.5 if b<28 else .34 if b<40 else .46
    if b>=1: N_(low,'fm',r,b,0,7,v,-7,0,2.5); N_(low,'fm',r+12,b,.02,5,v*.5,-13,.15,2,0,0,6)
    if 4<=b<28 and b%2==0: N_(low,'fm',r,b,2.5,3,v*.55,-11,-.1,1)
    if 6<=b<28: N_(low,'fm',r+(1 if k=='Cm' and b%4==2 else 0)+12,b,3.5,1.2,v*.3,-13,.2,.5)
    if 16<=b<46: N_(st_,'bass',r+12 if r<28 else r,b,0,4.4,.6,-13,.08,1.8,.9)
gs=one(VC+'Idiophones/Struck Idiophones/Gong 1/gong_scrape_mf.wav'); low.b+=setrms(cfilt(tex(speed(gs,.33),D,3,2.6,.9),30,420),-33)
# --- sinos distantes: quem os toca, la em cima?
for b,q,n,v in [(0,0,'C5',.5),(2,1,'C#5',.34),(4,0,'G4',.46),(5,2,'C#5',.3),(8,2,'C5',.32),(11,0,'C#5',.4),(15,2,'G4',.36),(19,0,'C#5',.4),(23,0,'D#5',.42),(28,0,'G#4',.6),(28,.06,'D#5',.5),(32,0,'C5',.4),(36,0,'G4',.4),(40,0,'C#5',.46),(42,2,'F4',.36),(44,0,'C5',.44),(45,2,'C#5',.3),(46,1,'C5',.36)]: N_(far,'tub',n,b,q,12,v,-9,(-.4 if b%3 else .4),4)
# --- melodia do chao: clarinete grave e violoncelo, intervalos espremidos, nunca passa de uma quinta
m1=[(6,0,'C4',3),(6,3,'C#4',1),(7,0,'C#4',2.5),(7,2.5,'D#4',.5),(7,3,'C#4',1),(8,0,'C4',5),(9,2,'A#3',1),(9,3,'C4',1),(10,0,'D#4',3),(10,3,'C#4',1),(11,0,'C#4',2),(11,2,'C4',1),(11,3,'A#3',1),(12,0,'C4',4),(13,0,'G3',3.6),
    (14,0,'G#3',2),(14,2,'C#4',2),(15,0,'C4',5)]
for b,q,n,du in m1: N_(st_,'clar',n,b,q,du,.6,-10,-.2,.5,.10); N_(st_,'cello',n,b,q,du,.34,-15,.25,.9,.2,-12 if midi(n)>58 else 0)
# --- subida: frase que tenta de novo cada vez mais alto
m2=[(16,0,'C4',1.5),(16,1.5,'D#4',.5),(16,2,'F4',2),(17,0,'G4',1),(17,1,'G#4',3),(18,0,'F4',1.5),(18,1.5,'G#4',.5),(18,2,'A#4',2),(19,0,'C5',1),(19,1,'C#5',3),(20,0,'D#5',3),(20,3,'C5',1),(21,0,'C#5',1.5),(21,1.5,'C5',.5),(21,2,'G#4',2),(22,0,'A#4',1),(22,1,'D5',3),(23,0,'D#5',2),(23,2,'F5',2),
    (24,0,'G#5',3),(24,3,'G5',1),(25,0,'D#5',2),(25,2,'C5',2),(26,0,'F5',2),(26,2,'G#5',2),(27,0,'G5',2),(27,2,'A#5',2)]
for b,q,n,du in m2:
    s_=.7+.3*(b-16)/12; N_(st_,'violinf' if b>21 else 'violin',n,b,q,du,.55*s_,-12.5,-.35,.7,.12); N_(st_,'viola',n,b,q,du,.5*s_,-14,.2,.8,.15,-12)
    if b>=20: N_(st_,'hornf',n,b,q,du,.5*s_,-14,-.1,.6,.06,-12)
for b in range(16,40):   # harpa em ondas; sobe com a nave e depois boia
    k=prog[b]; P_=[p for p in range(40,100) if p%12 in pcs(k)]; s0=min(range(len(P_)),key=lambda i:abs(P_[i]-(48+(b-16)*.9 if b<28 else 60)))
    for e in range(8):
        N_(air,'harp',P_[s0+([0,1,2,3,4,5,6,7] if b<28 else [0,2,4,6,7,5,3,1])[e]],b,e/2,4,(.30+.012*(b-16) if b<28 else .34)*(1 if e%4==0 else .72),-13,.5-.12*e,1.2)
# --- acima das nuvens: a baleia canta (trompa e violinos, frases de dois compassos, larga)
m3=[(28,0,'D#5',5),(29,1,'D5',2),(29,3,'A#4',1),(30,0,'C5',3),(30,3,'D#5',1),(31,0,'G5',5),(32,1,'F5',1),(32,2,'D#5',2),(33,0,'D5',3),(33,3,'F5',1),(34,0,'A#5',3),(34,3,'G5',1),(35,0,'G5',4),
    (36,0,'G#5',2),(36,2,'G5',1),(36,3,'D#5',1),(37,0,'F5',2),(37,2,'D5',2),(38,0,'D#5',6),(39,2,'C5',1),(39,3,'A#4',1)]
for b,q,n,du in m3:
    N_(st_,'violinf',n,b,q,du,.62,-12,-.35,.9,.16); N_(st_,'hornf',n,b,q,du,.6,-11.5,.1,.8,.07,-12); N_(st_,'cello',n,b,q,du,.5,-14,.3,.9,.2,-12)
for b,q,n,du in m3[::3]: air.add(reverse(X('vibow'),midi(n)+12,3.4,.25),tm(b,q)-3.4,-15,.5)
for b,n in [(29,'D6'),(31,'G6'),(33,'F6'),(35,'D#6'),(37,'D6')]: N_(air,'chime',n,b,2,6,.2,-10,.55,3)
for b,k in enumerate(prog):   # cama de cordas
    if 7<=b<46:
        g=-21 if b<16 else -19+.35*(b-16) if b<28 else -14.5 if b<40 else -17.5-(b-40)*.8
        for i,n in enumerate(VO[k]): N_(st_,'cello' if midi(n)<57 else 'viola' if midi(n)<66 else 'violin',n,b,0,4.3,.6,g,[-.45,.4,-.1,.5][i],1.7,.9)
# bumbo de longe, tam-tam na saida das nuvens, prato
bd=one(VS+'Percussion/BDrumNewhit_v4_rr1_Sum.wav')
for b in range(6,40):
    if b<28 or b%2==0: low.add(bd,tm(b,0),-15 if b<16 else -12)
    if 20<=b<28: low.add(bd,tm(b,2),-17+.4*(b-20))
sw=load(VC+'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_cresc_7.5s.wav',False); sw=sw/np.abs(sw).max(); pk=np.argmax(np.abs(sw[:,0]))/SR; st_.add(sw,tm(28,0)-pk,-17); st_.add(sw,tm(20,0)-pk,-25)
for n in ('G#4','D#5','C6'): far.add(reverse(X('piano'),midi(n),5,1.),tm(28,0)-5,-13)
# depois da queda: piano sozinho repete o canto da baleia, uma oitava abaixo, com a nota errada do chao
for b,q,n,v in [(40,0,'D#4',.42),(41,1,'C#4',.36),(41,3,'A#3',.32),(42,0,'C4',.36),(43,2,'C#4',.32),(44,0,'G3',.36),(46,0,'C4',.26)]: N_(far,'piano',n,b,q,10,v,-4.5,-.05,3)
# trovoes compridos e o ar grosso do planeta
n=int(D*SR); TH=cat('5-156999-B','5-156999-C','5-156999-D'); W2=cat('5-179496-B','5-117773-A',hp=40)
e=edb([(0,-60),(4,-1),(T0+16*BAR,-8),(T0+27*BAR,-14),(T0+28.5*BAR,-26),(T0+39*BAR,-26),(T0+41*BAR,-8),(D-9,0),(D,-60)],n)[:,None]; bed=(setrms(cfilt(tex(TH,D,4,2.6),25,150),-31)+setrms(cfilt(tex(W2,D,5,2.4),40,320),-33))*e
hi=setrms(cfilt(tex(cat('3-117504-A','3-117504-B',hp=80),D,8,2.4),300,3500),-41)*edb([(0,-60),(T0+26*BAR,-60),(T0+28.5*BAR,0),(T0+38*BAR,0),(T0+40.5*BAR,-60),(D,-60)],n)[:,None]
for t,k,g in [(tm(5,1),'5-156999-E',-25),(tm(15,2),'4-161519-A',-25),(tm(41,2),'3-144891-A',-23)]: x=fade(esc(k),.4,2.5); bed[int(t*SR):int(t*SR)+len(x)]+=st(lpf(x/np.abs(x).max(),260))[:n-int(t*SR)]*db(g+4)
def out():
    y=rev(hpf(low.b,28),3.2,.22,size=1.6,bright=2500,lowcut=60)[:n]+rev(hpf(st_.b,32),4.4,.42,size=2,bright=5200,lowcut=150,pre=.035)[:n]+rev(air.b,5,.5,size=2.2,bright=6500,lowcut=180)[:n]+rev(far.b,7.5,.95,size=2.6,bright=3800,lowcut=170,pre=.06)[:n]
    y=muffle(y,[(0,900),(T0+6*BAR,1100),(T0+16*BAR,1500),(T0+22*BAR,2600),(T0+26.5*BAR,4200),(T0+28*BAR,20000),(T0+39.3*BAR,20000),(T0+41*BAR,2200),(T0+44*BAR,1300),(D,1000)])
    y=peq(y,300,-2,.8); y=y*edb([(0,-3),(T0+6*BAR,-5),(T0+16*BAR,-4.5),(T0+27*BAR,-1),(T0+28*BAR,0),(T0+39*BAR,0),(T0+42*BAR,-3.5),(D,-5)],n)[:,None]; y=comp(y,-18,1.4,rel=.4); y=y*db(-18-lufs(y))+(bed+hi)*db(3); return fade(limit(tolufs(y,-17.5,-1.5),-1.5),.01,5)
if __name__=='__main__':
    y=out(); print('dur',D,'lufs',lufs(y),np.abs(y).max()); sf.write('out/music_venus.wav',y,SR); spec(y,'png/venus.png','venus'); json.dump(sorted(USED),open('used_venus.json','w'))
    for a in range(0,D-10,12): print(a,round(lufs(y[a*SR:(a+12)*SR]),1),end=' | ')
