from reg import *
R=setrms
def G(D,s,f0=.3,amt=.5,lo=.2,hi=2.4):
    n=int(D*SR); f=np.fft.rfftfreq(n,1/SR); z=np.fft.irfft(np.fft.rfft(np.random.default_rng(s).standard_normal(n))*((f<f0)&(f>0)),n); z/=z.std(); return np.clip(1+amt*z,lo,hi)[:,None].astype('f4')
D=24
W=cat('3-117504-A','3-117504-B','5-179496-A',hp=50); W2=cat('5-179496-B','5-117773-A',hp=40); TH=cat('5-156999-B','5-156999-C','5-156999-D'); FAN=cat('3-135469-A','3-182710-A'); ST=cat('5-215449-A','2-117616-A',hp=300); GR=esc('4-117627-A',150)
CYM=[one(VC+f'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_bow_{i}.wav',60) for i in (7,13,17,20)]
GS=one(VC+'Idiophones/Struck Idiophones/Gong 1/gong_scrape_mf.wav'); VIB=[one(f,60) for f in sorted(glob.glob(VC+'Idiophones/Struck Idiophones/Vibraphone/Bowed/*.wav'))]
gls=[one(f,100) for f in sorted(glob.glob(VC+'Idiophones/Friction Idiophones/Wine Glasses/Sustains/Slow/*.wav'))]
def T(x,s,g,lo=0,hi=0,gr=2.2,f=.85): return R(cfilt(tex(x,D,s,gr,f),lo,hi),g)
def dots(evs,s,n,g=-30,rt=2.5,wet=.6,spread=.8):
    """acontecimentos soltos, em posicoes sorteadas, com a cauda dando a volta no laco"""
    r=np.random.default_rng(s); N_=int(D*SR); b=np.zeros((N_,2),'f4')
    for i in range(n):
        x=evs[r.integers(len(evs))]; x=pan(n1(x)*r.uniform(.3,1),r.uniform(-spread,spread)); p=int((i+r.uniform(.1,.9))*N_/n); idx=(p+np.arange(len(x)))%N_; np.add.at(b,idx,x[:N_])
    b=rev(b,rt,wet,circ=True); return b*(db(g)/(np.abs(b).max()+1e-9))
def drone(x,r,s,g,lo=30,hi=600): return R(cfilt(tex(speed(x,r),D,s,2.6,.9),lo,hi),g)
stone=[ev('3-94344-A',i,.25) for i in range(4)]; crk=[lpf(speed(ev('3-103401-B',i,.8),.35),1200) for i in range(3)]; ice=[lpf(speed(ev('5-263491-A',i,.3),.4),2500) for i in range(4)]; glb=[speed(ev('2-173607-A',i,.25,hp=300),.7) for i in range(4)]
drop=[n1(x) for x in (ev('4-188293-A',0,.5),ev('2-139748-A',0,.5),ev('3-156907-A',0,.5))]; thu=[fade(n1(esc(k)),.3,2) for k in ('4-161519-A','5-156999-E','3-144891-A')]
A={}
def amb(id,x,pt,lf=-28,why=''): put('ambient.'+id,x,None,None,loop=True,stereo=True,lf=lf,why=pt+(' '+why if why else ''))
amb('space',drone(GS,.28,1,-34,28,240)+T(FAN,2,-44,40,200)+T(ST,3,-62,2000,8000),'Espaço aberto: quase nada, um fundo muito grave.',-38)
amb('moon',drone(GS,.35,5,-40,30,150)+dots(stone and [lpf(x,350) for x in stone],6,5,-38,1.5,.4),'Silêncio cinza; só um estalo do chão.',-40)
amb('moon_cave',drone(CYM[0],.22,7,-36,40,500)+dots([lpf(x,900) for x in glb+stone],8,8,-32,4,.9),'Tubo de lava.',-34)
amb('moon_shadow',drone(CYM[2],.3,9,-36,60,1400)+drone(gls[1],.25,10,-42,60,900)+dots(ice,11,5,-34,4,.8),'Cratera da Sombra Eterna.',-33)
mw=T(W,12,-22,260,3400)*G(D,1,.35,.6)
amb('mars',mw+T(W2,13,-30,70,400)*G(D,2,.2,.6)+T(GR,14,-44,1500,7000,.15,.2)*G(D,1,.35,1.1,0,4),'Vento fino e agudo, areia correndo.',-27)
amb('mars_canyon',T(W,15,-24,180,1600)*G(D,3,.2,.5)+drone(one(VS+'Miscellania Raw/Misc 2/tubaMP.wav'),.45,16,-40,50,400)*G(D,5,.2,.7)+dots(stone,17,6,-33,5,1.2),'Vento subindo pelo paredão, pedras longe.',-27)
amb('mars_storm',T(W2,18,-17,50,900)*G(D,4,.5,.4)+T(W,19,-20,250,4500)*G(D,6,.7,.5)+T(esc('3-94344-A',300),20,-31,1200,9000,.1,.2)+T(TH,21,-26,25,120),'Tempestade global.',-19)
amb('dust_devil',T(W,22,-20,300,3000,.7)*(1+.45*np.sin(2*np.pi*np.round(.55*D)/D*np.arange(int(D*SR))/SR))[:,None].astype('f4')+T(GR,23,-32,900,7000,.12,.3),'Redemoinho.',-22)
amb('venus',T(W2,24,-20,30,260)*G(D,7,.15,.4)+T(TH,25,-25,25,140)+dots([lpf(x,260) for x in thu],26,3,-18,5,.7),'Tudo grave e abafado, trovões longos.',-24)
amb('mercury',drone(GS,.3,27,-42,30,160)+dots(crk+[lpf(speed(x,.6),900) for x in stone],28,14,-32,1.2,.4),'Rocha estalando com o calor.',-36)
amb('sun',drone(one(VC+'Idiophones/Struck Idiophones/Gong 1/gong_fff.wav'),.3,29,-22,28,320)+drone(one(VS+'Brass/Tuba/sus/Tuba3_sus_F0_v1_rr1_Mid.wav'),.5,30,-28,25,240)*G(D,8,.15,.5)+T(esc('4-181563-A',200),31,-44,500,6000,.5,.3),'O casco canta.',-24)
amb('asteroid_belt',drone(GS,.25,32,-40,28,180)+dots([lpf(speed(one(VS+f'Miscellania Raw/Misc 1/metal_hit{i}.wav'),.5)[:SR],700) for i in (2,5,7)],33,4,-32,4,.8),'Batidas pelo casco.',-37)
amb('ceres',drone(CYM[1],.2,34,-40,40,300)+dots([lpf(speed(d,.35),600) for d in drop],35,9,-28,2,.5)+dots(ice,36,7,-36,1.5,.4),'Bolhas pesadas e sal rangendo.',-33)
amb('phobos',drone(one(VS+'Brass/Tuba/sus/Tuba3_sus_F0_v1_rr1_Mid.wav'),.6,37,-34,25,160),'Uma nota grave que chega pelos ossos.',-36)
amb('jupiter',T(W2,38,-16,28,420)*G(D,9,.12,.35)+T(TH,39,-18,25,130)+T(W,40,-28,200,1500)*G(D,10,.3,.5)+dots([lpf(x,500) for x in thu],41,4,-10,6,.6),'Rugido sem pausa, trovões no peito.',-20)
amb('io',T(TH,42,-18,25,150)*G(D,11,.4,.5)+dots([lpf(speed(x,.7),300) for x in thu],43,6,-13,3,.5)+T(ST,44,-46,600,4000),'Tremor constante, estouros vindos do chão.',-23)
amb('europa',drone(CYM[3],.18,45,-34,35,350)+dots(crk,46,6,-24,6,1.1)+dots(ice,47,8,-33,4,.8),'Gelo que estala e geme longe.',-29)
sea=cat('4-182839-A','2-139748-A',hp=60); cello=[speed(one(VS+f'Strings/Cello Section/susvib/susvib_{n}_v1_1.wav',50),r) for n,r in (('A2',.5),('C3',.5),('E3',.45))]
amb('europa_ocean',T(W2,48,-24,30,300)*G(D,12,.12,.3)+T(sea,49,-34,80,500)+dots([fade(lpf(speed(c,np.interp(np.linspace(0,1,int(5*SR)),[0,.4,1],[.9,1.15,.85]).astype('f4')),700),1.2,1.8) for c in cello],50,4,-22,8,1.4),'Oceano preto; cantos ao longe.',-26)
amb('ganymede',drone(gls[0],.25,51,-30,50,700)*G(D,13,.2,.5)+drone(VIB[0],.5,52,-34,60,900),'Zumbido de ímã.',-31)
amb('callisto',drone(GS,.2,53,-50,25,90),'Nada, de propósito: tocar suit.heartbeat por cima.',-48)
amb('saturn',T(W2,54,-26,40,500)*G(D,14,.15,.4)+T(W,55,-34,300,1400)*G(D,15,.2,.6)+dots([speed(g,1.2)[:SR] for g in glb]+[fade(n1(speed(gls[2],1.)[SR:2*SR]),.01,.8)],56,22,-28,3,.7),'Tilintar de gelo e assobio macio.',-28)
amb('titan',T(W2,57,-22,40,700)*G(D,16,.2,.35)+dots([lpf(speed(d,.4),900) for d in drop]+[lpf(one(VS+'Percussion/Conga-HitN_v1_rr1_Sum.wav'),700)[:SR//2]],58,46,-22,1.6,.35)+T(esc('2-125966-A',60),59,-30,80,1200)*G(D,17,.15,.5),'Som cheio; chuva em pingos grandes.',-25)
amb('enceladus',T(ST,60,-28,150,2500)*G(D,18,.12,.7)+T(TH,61,-26,25,140)*G(D,19,.12,.6)+T(esc('2-73260-A',400),62,-42,1500,8000,.3,.2),'Sopro dos jatos e neve no capacete.',-28)
amb('iapetus',drone(CYM[0],.2,63,-38,35,260)+dots([lpf(x,500) for x in stone],64,6,-32,3,.8),'Eco oco por dentro.',-36)
amb('uranus',T(W,65,-36,300,1500)*G(D,20,.12,.5)+drone(gls[3],.5,66,-40,150,2000)+dots([speed(ev('3-203374-A',0,.3,hp=600),r) for r in (.8,1,1.2)],67,16,-28,4,.8),'Tinidos de diamante.',-32)
amb('miranda',drone(GS,.22,68,-42,28,140)+dots(crk,69,4,-30,5,1),'Estalos fundos.',-37)
amb('neptune',T(W2,70,-16,35,600)*G(D,21,.25,.35)+T(W,71,-21,400,3000,1.2)*G(D,22,.35,.7)+drone(one(VS+'Miscellania Raw/Misc 2/tubaMP2.wav'),.4,72,-30,40,300),'Vento mais rápido que o som.',-20)
amb('triton',T(ST,73,-36,800,6000,.5)*G(D,23,.3,.6)+drone(CYM[1],.25,74,-40,50,400),'Chiado de gás pelo chão.',-33)
bd=one(VS+'Percussion/BDrumNewhit_v3_rr1_Sum.wav'); pl=drone(gls[1],.2,75,-42,50,500)+T(W,76,-46,300,1500); 
amb('pluto',pl,'Quase nada.',-38,'A batida (ambient.pluto_heart) vai por cima, a cada 40 s.')
put('ambient.pluto_heart',rev(lay(2,(lpf(speed(bd,.6),120),0),(lpf(speed(bd,.7),120),.42,-4)),3,.5),'O coração de Plutão bate','The heart of Pluto beats',db_=-15,stereo=True)
amb('charon',drone(CYM[2],.18,77,-40,35,240)+dots([lpf(speed(n1(esc('3-87936-A',100)),.35)[:4*SR],500)],78,1,-28,8,1.2),'Quarto fechado; um sino muito longe.',-37)
amb('kuiper_belt',drone(GS,.22,79,-42,25,120)+T(cat('3-159347-A','5-182012-A',hp=400),80,-56,700,3000,.3)*G(D,24,.2,1,0,3),'O rádio sumindo.',-41)
amb('planet_nine',T(W2,81,-30,30,220)*G(D,25,.1,.3)+drone(one(VC+'Aerophones/Lip Aerophones/Didgeridoo/Didgeridoo1_Sus2_Main.wav',30),.4,82,-34,28,240),'Ar pesado e parado.',-32)
# complementos soltos
put('ambient.add.wind_gust',[fade(rev(bpf(speed(n1(esc(k,60)),r),150,3000)*np.sin(np.linspace(0,np.pi,len(speed(n1(esc(k,60)),r))))**1.5,1.5,.3),.3,.5) for k,r in (('3-117504-A',.8),('3-117504-B',1),('5-179496-A',.7))],'Rajada de vento','Wind gusts',db_=-20,stereo=True)
put('ambient.add.quake',[fade(lpf(speed(n1(esc(k)),.6),200),.8,2) for k in ('5-156999-C','5-156999-D')],'O chão treme','The ground trembles',db_=-15,stereo=True)
put('ambient.add.ice_crack',[rev(speed(ev('5-263491-A',i,.4),.45),5,.9,size=1.5) for i in range(3)],'Gelo estala','Ice cracks',db_=-19,stereo=True)
put('ambient.add.geyser',fade(lay(6,(fade(bpf(tex(ST,6,5,.8,.9),120,5000),1.2,2.5),.6,-6),(lpf(n1(esc('5-156999-C')),160),0,-4)),.3,1.5),'Gêiser jorra','Geyser erupts',db_=-13,dist=64)
put('ambient.add.thunder',[rev(lpf(n1(esc(k)),900),4,.4) for k in ('5-156999-A','4-156993-A','4-161519-A')],'Trovão','Thunder',db_=-13,stereo=True)
# maquinas
def mq(id,x,pt,en,lf=-24,why=''): put('machine.'+id,x,pt,en,loop=True,lf=lf,dist=12,why=why)
def M(x,D,s,g,lo=0,hi=0,gr=1.6): return R(cfilt(tex(x,D,s,gr,.9,False),lo,hi),g)
D8=8; DIE=cat('4-186936-A','4-186940-A'); 
def puls(D,per,duty=.5,s=.03): t=np.arange(int(D*SR))/SR%per; return np.interp(t,[0,s,per*duty,per*duty+s*3,per],[0,1,.8,0,0]).astype('f4')
pump=esc('3-151273-A',50)
mq('generator',M(DIE,D8,1,-18,50,2200,.5),'Gerador trabalha','Generator hums',-22)
mq('hum',M(FAN,D8,2,-24,60,500)+M(esc('2-51173-A',80),D8,3,-36,400,1500),'Máquina zumbe','Machine hums',-28,'Padrão para qualquer máquina ligada.')
mq('oxygen',M(ST,D8,4,-30,400,3500)*(.35+.65*puls(D8,2,.55,.35))+M(pump,D8,5,-28,60,600),'Oxigênio circula','Oxygen flows',-27)
bub=esc('4-182839-A',80); mq('electrolyzer',M(bub,D8,6,-24,120,3000,.5)+M(FAN,D8,7,-30,90,400),'Eletrolisador borbulha','Electrolyzer bubbles',-27)
mq('arc_furnace',sat(M(esc('4-181563-A',200),D8,8,-20,400,8000,.4)*3+M(esc('5-215445-A',80),D8,9,-22,90,500),1.4)+M(esc('5-186924-A'),D8,10,-22,30,200),'Forno a arco crepita','Arc furnace crackles',-23)
sc=esc('3-94344-A',120); mq('crusher',M(sc,D8,11,-19,100,3500,.12)*(.4+.6*puls(D8,.5,.5))+M(DIE,D8,12,-24,40,500,.6),'Triturador mói','Crusher grinds',-21)
an=one(VS+'Percussion/Anvil_Hit1_v2_Sum.wav')
put('machine.press',rm(lay(2,(fade(speed(tex(esc('4-194680-A',100),4,2,.8,.9,False),np.linspace(.5,.35,int(.8*SR)).astype('f4')),.05,.05),0,-12),(lpf(speed(an,.5),1500)[:SR],.8,-6),(n1(bd),.8,0),(fade(n1(ST[:int(.6*SR)]),.01,.5),.95,-13)),.6,.3),'Prensa bate','Press slams',db_=-15,dist=16,why='Batida aos 0,8 s.')
mq('fabricator',M(esc('4-181708-A',300),D8,13,-26,500,6000,.25)+M(FAN,D8,14,-32,100,500),'Montador trabalha','Fabricator works',-28)
mq('refinery',M(bub,D8,15,-24,60,900,.8)+M(pump,D8,16,-24,50,700),'Refinaria ferve','Refinery boils',-26)
mq('fusion',R(cfilt(tex(speed(GS,.4),D8,17,2.,.9,False),40,500),-20)+R(cfilt(tex(gls[0],D8,18,2.,.9,False),200,2500),-34),'Fusão canta','Fusion core sings',-25)
def clunk(r): return lay(1,(n1(lpf(speed(one(VS+'Percussion/BrakeDrum1_Hammer_v1_Sum.wav'),r)[:int(.5*SR)],1500)),0,-6),(speed(ev('2-118625-A',0,.7),.8),0,-2),(n1(lpf(bd,220)[:SR//2]),0,-5))
sv=tex(esc('4-194680-A',100),4,5,.8,.9,False)
put('machine.airlock_open',rm(lay(2.4,(fade(n1(ST[:int(.8*SR)]),.005,.6),0,-6),(clunk(.8),.15,-3),(fade(speed(sv,.55)[:int(1.1*SR)],.08,.1),.35,-15),(clunk(.7),1.5,-3)),.6,.3),'Escotilha abre','Airlock opens',db_=-16,dist=20)
put('machine.airlock_close',rm(lay(2.4,(fade(speed(sv,.5)[:int(1.*SR)],.08,.1),0,-15),(clunk(.6),1.05,0),(fade(n1(ST[70000:70000+int(.7*SR)]),.005,.6),1.15,-9)),.6,.3),'Escotilha veda','Airlock seals',db_=-15,dist=20)
put('machine.power_on',rm(lay(1.6,(clunk(1.1),0,-2),(fade(speed(sv,np.linspace(.2,.7,int(1.2*SR)).astype('f4')),.1,.6),.05,-13)),.4,.2),'Energia liga','Power on',db_=-18)
put('machine.power_down',rm(lay(2.2,(clunk(.8),0,-3),(fade(speed(sv,np.linspace(.7,.12,int(2.*SR)).astype('f4')),.02,.9),0,-11)),.5,.25),'Energia cai','Power fails',db_=-17)
put('machine.weld',[fade(n1(bpf(esc(k,300)[a:a+int(1.2*SR)],500,9000)),.02,.2) for k,a in (('4-181563-A',0),('4-181563-A',70000),('4-182368-A',20000))],'Solda faísca','Welding sparks',db_=-19,dist=20,why='Hangar montando nave.')
dump('world')
