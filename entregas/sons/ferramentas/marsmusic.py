# "Vales Marineris" - Mi menor dorico, 6/8 lento. Nasce do vento, cresce ate a beira do canion, por do sol azul, some.
from reg import *
from inst import I
rng=np.random.default_rng(77); E8=.46; BAR=6*E8; D=182
tempo=lambda b,e: b*BAR+e*E8+.10*np.sin(b*.7)      # respiracao do andamento
gt=Mix(D); fx=Mix(D); orch=Mix(D); T0=9.
def N_(bus,ins,n,b,e,du,v,g=-12,p=0,rel=.6,att=0,off=0):
    m=midi(n)+off if isinstance(n,str) else n; bus.add(I(ins).note(m,du*E8,v*(1+rng.uniform(-.1,.1)),rel,att),T0+tempo(b,e)+rng.uniform(-.014,.016),g,p)
def guit(b,ch,v=.5,dens=6,pat=(0,2,3,1,4,3)):
    for e in range(dens):
        n=ch[pat[e%6]%len(ch)]; N_(gt,'strum',n,b,e,7 if e else 11,v*(1. if e==0 else .62+.1*(e==3)),-9 if midi(n)<50 else -11.5,-.12+.05*e,1.2)
Em=['E2','B2','F#3','G3','B3'];C=['C2','G2','E3','F#3','B3'];Am=['A2','E3','G3','C4','B3'];Bm=['B2','F#3','A3','D4','E4'];G_=['G2','D3','A3','B3','D4'];A_=['A2','E3','C#4','B3','E4'];D_=['D2','A2','E3','F#3','A3']
Cm=['C2','G2','E3','B3','G3'];Eb=['D#2','A#2','G3','D4','A#3'];Bs=['B2','F#3','E3','A3','F#3']
prog=[Em,Em,C,C,Em,Em,A_,Bm]+[Em,G_,C,D_,Em,G_,A_,Bs]+[C,D_,Em,Em,Am,Bm,C,Bs]+[Em,G_,C,D_,Em,G_,A_,C, C,D_,Em,A_,C,D_,Bs,Bs]+[Cm,Cm,Eb,Eb,Cm,Cm,Eb,Bs]+[Em,Em,C,C,Em,A_,Em]
# violao
for b,ch in enumerate(prog):
    if b<40: v=.42 if b<8 else .46 if b<24 else .5; guit(b,ch,v,6 if b>1 else 3)
    elif b<48: [N_(gt,'strum',ch[i],b,i*.12,12,.34,-11,.1*i-.1,2.) for i in (0,1,2)]
    else: guit(b,ch,.38*(1-.06*(b-48)),6 if b<52 else 4 if b<54 else 2)
# contrabaixo dedilhado + arco
for b,ch in enumerate(prog):
    r=midi(ch[0]); r=r if r<45 else r-12; r=r+12 if r<28 else r
    if 8<=b<40: N_(orch,'bpizz',r,b,0,6,.6,-10,0,.5); 
    if 14<=b<40 and b%2: N_(orch,'bpizz',r+7 if r+7<58 else r,b,4,3,.4,-13,0,.4)
    if 24<=b<48: N_(orch,'bass',r,b,0,6,.6,-13,.1,1.6,.7)
# melodia: violoncelo solo da linha, depois trompa e violinos
mel1=[(8,3,'B3',3),(9,0,'D4',4),(9,4,'E4',2),(10,0,'F#4',7),(11,2,'E4',2),(11,4,'D4',2),(12,0,'B3',8),(13,3,'A3',1.5),(13,4.5,'B3',1.5),(14,0,'C#4',5),(14,5,'E4',1),(15,0,'F#4',5.5),
      (16,0,'G4',5),(16,5,'F#4',1),(17,0,'E4',3),(17,3,'D4',3),(18,0,'E4',5),(18,5,'F#4',1),(19,0,'B3',6),(20,0,'C4',3),(20,3,'E4',3),(21,0,'D4',4),(21,4,'A3',2),(22,0,'B3',9),(23,3,'F#3',3)]
for b,e,n,du in mel1: N_(orch,'cello',n,b,e,du,.8,-10,-.2,.5,.12); N_(orch,'psalt',n,b,e,du,.10,-15,.4,1.2,.25,12)
mel2=[(24,0,'B4',4),(24,4,'D5',2),(25,0,'E5',5),(25,5,'F#5',1),(26,0,'G5',4),(26,4,'F#5',2),(27,0,'E5',3),(27,3,'D5',3),(28,0,'B4',9),(29,3,'A4',1.5),(29,4.5,'B4',1.5),(30,0,'C#5',5),(30,5,'E5',1),(31,0,'E5',3),(31,3,'F#5',3),
      (32,0,'G5',5),(32,5,'A5',1),(33,0,'A5',3),(33,3,'F#5',3),(34,0,'B5',8),(35,3,'A5',1.5),(35,4.5,'G5',1.5),(36,0,'G5',4),(36,4,'E5',2),(37,0,'F#5',6),(38,0,'E5',11)]
for b,e,n,du in mel2:
    s_=1 if b>=32 else .8
    N_(orch,'violinf',n,b,e,du,.62*s_,-12,-.35,.7,.12); N_(orch,'viola',n,b,e,du,.55*s_,-13,.15,.7,.14,-12); N_(orch,'hornf',n,b,e,du,.55*s_,-12.5,-.1,.6,.05,-12)
# acordes de cordas (vozes movendo pouco)
v4={'Em':['E3','B3','F#4','G4'],'C':['E3','B3','E4','G4'],'G':['D3','B3','D4','A4'],'D':['D3','A3','E4','F#4'],'Am':['E3','C4','E4','G4'],'Bm':['D3','B3','D4','A4'],'A':['E3','A3','C#4','B4'],'Bs':['E3','B3','E4','F#4'],'Cm':['E3','G3','B3','D4','F#4'],'Eb':['D#3','G3','A#3','D4','F4']}
nm=lambda ch:{id(Em):'Em',id(C):'C',id(G_):'G',id(D_):'D',id(Am):'Am',id(Bm):'Bm',id(A_):'A',id(Bs):'Bs',id(Cm):'Cm',id(Eb):'Eb'}[id(ch)]
for b,ch in enumerate(prog):
    if 12<=b<54:
        k=nm(ch); g=-19 if b<24 else -14.5 if b<32 else -13 if b<40 else -13.5 if b<48 else -20
        for i,n in enumerate(v4[k]):
            ins='cello' if midi(n)<57 else 'viola' if midi(n)<67 else 'violin'; N_(orch,ins,n,b,0,6.2,.6,g,[-.45,.4,-.1,.5,.2][i],1.8,.9)
# expansao: harpa correndo, bumbo e timpano longe, prato
for b in range(28,40):
    ch=prog[b]; q=[midi(x)+12 for x in ch[1:]]; q=q+[q[1]+12,q[2]+12]
    for e in range(12): N_(orch,'harp',q[[0,1,2,3,4,5,4,3,2,3,1,2][e]],b,e/2,4,.42,-16,.45-.07*e,1.)
bd=one(VS+'Percussion/BDrumNewhit_v3_rr1_Sum.wav'); tm=[one(VS+f'Percussion/Timpani/Timpani{i}_Hit_v1_rr1_Sum.wav') for i in (1,2)]
for b in range(24,40):
    orch.add(bd,T0+tempo(b,0),-13 if b<32 else -10); 
    if b%2: orch.add(bd,T0+tempo(b,4),-19)
sw=load(VC+'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_cresc_7.5s.wav',False); sw=sw/np.abs(sw).max(); pk=np.argmax(np.abs(sw[:,0]))/SR
for b in (24,32): orch.add(sw,T0+tempo(b,0)-pk,-22)
# piano tratado: notas ao contrario que puxam cada secao; piano limpo no por do sol azul
P=I('piano')
def rvs(n,t,L=4.5,g=-16,p=0):
    x=P.note(midi(n),L,1,.1); x=rev(x,3.,1.2)[:int(L*SR)][::-1]; fx.add(fade(x*.5,.8,.03),t-L,g,p)
for b,ns in [(8,['B3','F#4']),(16,['G3','E4']),(24,['E4','B4','F#5']),(32,['G4','B4']),(40,['E4','B4','G5']),(44,['G4','D5']),(48,['B3','F#4'])]:
    for i,n in enumerate(ns): rvs(n,T0+tempo(b,0),4.5,-15,(-.5,.5,0)[i])
sun=[(40,0,'B4',.4),(40,3,'D5',.42),(41,0,'F#5',.5),(41,4,'E5',.36),(42,0,'D5',.44),(42,3,'F5',.44),(43,0,'G5',.46),(43,4,'D5',.34),(44,0,'E5',.42),(44,3,'B4',.36),(45,0,'F#5',.46),(45,3,'G5',.4),(46,0,'A#5',.44),(46,4,'G5',.36),(47,0,'F#5',.4),(47,3,'E5',.36),(48,0,'B4',.3),(50,3,'F#4',.26),(52,0,'G4',.26),(54,0,'B4',.24)]
for b,e,n,v in sun: N_(fx,'piano',n,b,e,16,v,-5.5,.05,2.5)
for b,n in [(40,'F#5'),(42,'F5'),(44,'D5'),(46,'A#5'),(3,'B5'),(6,'E5'),(50,'B4')]: N_(fx,'vibow',n,b,1,14,.2,-11,(-.5 if b%4 else .5),4,1.5)
# o vento da propria paisagem
n=int(D*SR); W=cat('3-117504-A','3-117504-B','5-179496-A',hp=60); w=cfilt(tex(W,D,5,2.4),240,3000); q=np.fft.rfftfreq(n,1/SR); z=np.fft.irfft(np.fft.rfft(np.random.default_rng(6).standard_normal(n))*((q<.16)&(q>0)),n); z=np.clip(1+.6*z/z.std(),.15,2.6)[:,None].astype('f4')
e=edb([(0,-60),(3,-2),(9,0),(26,-8),(60,-16),(T0+24*BAR,-20),(T0+39*BAR,-22),(T0+41*BAR,-9),(T0+48*BAR,-6),(D-14,-3),(D,-60)],n)[:,None]
wind=setrms(w,-31)*z*e
def out(name='music.mars'):
    g=peq(peq(hpf(gt.b,55),180,-1.5,1),2600,1.5,1); mix=rev(g,2.6,.30,size=1.2,bright=4500)[:n]+rev(hpf(orch.b,30),4.2,.42,size=2,bright=5200,lowcut=150,pre=.035)[:n]+rev(fx.b,6.,.6,size=2.2,bright=5000,lowcut=160)[:n]
    mix=peq(mix,300,-1.8,.8); y=comp(mix,-20,1.6,rel=.4); y=y*db(-18-lufs(y))+wind*db(3); return fade(limit(tolufs(y,-17.5,-1.5),-1.5),.01,4)
if __name__=='__main__':
    y=out(); print('lufs',lufs(y),np.abs(y).max(),'fim',T0+len(prog)*BAR); sf.write('out/music_mars.wav',y,SR); spec(y,'png/mars.png','marte'); json.dump(sorted(USED),open('used_mars.json','w'))
