from reg import *
R=setrms; C='entity.'
def voz(k,i,r,L=1.2,lo=60,hi=4000,D=None,bend=None):
    """voz de bicho: grito real em outra velocidade, com curva de tom"""
    x=ev(k,i,L,.02,hp=max(40,lo*.8)); n=int(len(x)/r); c=np.full(n,r,'f4') if bend is None else r*np.interp(np.linspace(0,1,n),np.linspace(0,1,len(bend)),bend); y=speed(x,c.astype('f4')); return fade(bpf(n1(y),lo,hi),.01,min(.15,len(y)/SR*.4))
# corpo dos impactos: cada batida e uma gravacao diferente (nunca a mesma pele duas vezes seguidas)
_pg=lambda p:[one(f) for f in sorted(glob.glob(p))]
MP=glob.glob(VC+'Membranophones/Struck*')[0]+'/'
PELE={'bumbo':_pg(VS+'Percussion/BDrumNewhit_v[2-7]_rr*_Sum.wav'),'conga':_pg(VS+'Percussion/Conga-*_Sum.wav')+_pg(VS+'Percussion/Quinto-*_Sum.wav'),'tronco':_pg(VS+'Percussion/LogDrum*_Sum.wav'),'frame':_pg(MP+'Frame Drum/*.wav')}
_ct={}
def corpo(k,r,L=.25,lp=300):
    i=_ct.get(k,0); _ct[k]=i+1; q=PELE[k]; x=q[(i*5+i//len(q))%len(q)]; return fade(n1(lpf(speed(x,r*(1+.05*np.sin(i*2.4))),lp)[:int(L*SR)]),.0008,L*.5)
osso=lambda x,f=520:rm(peq(lpf(x,f,2),130,5,.9),.35,.2,size=.3)  # som que chega pelo chao da Lua
bd=one(VS+'Percussion/BDrumNewhit_v3_rr1_Sum.wav'); BD=one(VS+'Percussion/BDrumNewhit_v7_rr1_Sum.wav'); terra=esc('5-263501-A',40); casc=esc('3-94344-A',150); casc2=esc('4-117627-A',150)
areia=cat('5-208810-A','4-182613-A',hp=200)
def grain(L,s,lo=150,hi=2500,k=casc2): return fade(bpf(tex(k,L+.2,s,.12,.4,False)[:int(L*SR)],lo,hi),.01,L*.5)
h=C+'dust_hopper.'
put(h+'ambient',[osso(voz(k,i,r,.55,80,900,bend=b),800) for k,i,r,b in [('4-120160-A',0,.42,[1,1.25,1]),('2-110011-A',0,.38,[1.1,1,1.3]),('5-256452-A',0,.45,[1,1.2,.9]),('5-234145-A',0,.9,None)]],'Saltapó murmura','Dust Hopper murmurs',db_=-19)
put(h+'hurt',[osso(voz(k,0,r,.45,100,1200,bend=[1.4,1]),900) for k,r in [('2-110010-A',.6),('5-256452-A',.7),('4-120160-A',.65)]],'Saltapó se machuca','Dust Hopper hurts',db_=-16)
put(h+'death',osso(lay(1.8,(voz('2-110011-A',0,.45,1.2,80,1100,bend=[1.3,.6]),0),(grain(.8,3),.6,-9)),800),'Saltapó morre','Dust Hopper dies',db_=-16)
put(h+'jump',[osso(lay(.6,(corpo('frame',.8,.33,500),0,-3),(grain(.3,i,200,1500),.0,-7)),420+60*i) for i in range(3)],'Saltapó pula','Dust Hopper jumps',db_=-19)
put(h+'land',[osso(lay(.9,(corpo('bumbo',.8,.5,400),0),(grain(.6,i+7,120,1300),.02,-5)),420+50*i) for i in range(3)],'Saltapó pousa','Dust Hopper lands',db_=-18)
put(h+'burrow',osso(lay(1.6,*[(grain(.35,20+i,120,1600),i*.17,-2-i*.8) for i in range(7)]),700),'Saltapó cava','Dust Hopper burrows',db_=-18)
vid=[one(VC+f'Idiophones/Friction Idiophones/Wine Glasses/Sustains/Slow/{n}',100) for n in ('glass1_D#4_Slow_1_Main.wav','glass2_F#4_Slow_1_Main.wav')]
gl=lambda k,i=0,r=.5,L=.5:speed(ev(k,i,L,hp=200),r)
s=C+'tube_stalker.'
put(s+'ambient',[osso(lay(2,(fade(speed(vid[i%2],.3+.06*i)[SR:int(2.6*SR)],.4,.7),0,-7),*[(lpf(gl('2-173607-A',(i+j)%4,.55,.12),2200),.15+j*(.09+.02*i),-6-j) for j in range(6)]),1300) for i in range(3)],'Espreitador tilinta','Tube Stalker clinks',db_=-20)
put(s+'hurt',[osso(lay(.9,(gl(k,0,.5),0),(voz('3-146972-A',i,.5,.5,100,1500),0,-9)),1500) for i,k in enumerate(['3-203371-A','2-141563-A','5-233605-A'])],'Espreitador trinca','Tube Stalker cracks',db_=-15)
put(s+'death',osso(lay(2.6,(gl('2-173559-A',0,.45,1.2),0),(gl('4-212698-A',0,.4,1.),.35,-3),(fade(speed(vid[0],.35)[SR:3*SR]*np.linspace(1,.1,2*SR),.05,.5),0,-9)),1500),'Espreitador se despedaça','Tube Stalker shatters',db_=-15)
put(s+'step',[osso(lpf(gl('2-173607-A',i,.6,.12),1800),1100) for i in range(5)],'Patas de vidro','Glass legs tap',db_=-24,vol=.6)
g=np.arange(int(.9*SR))/SR
put(s+'charge',osso(lay(1.1,(speed(np.tile(vid[1][SR:4*SR],2),(.5*2**(1.6*(g/.75).clip(0,1)))) *edb([(0,-22),(.72,0),(.78,-2),(.9,-60)],len(g)),0),(speed(vid[0][SR:],(.25*2**(1.6*(g/.75).clip(0,1))))[:len(g)]*edb([(0,-26),(.72,-3),(.9,-60)],len(g)),0)),2000),'Espreitador se acende','Tube Stalker lights up',db_=-16,why='Pico aos 0,75 s: a queda é aí.')
put(s+'drop',osso(lay(1.2,(n1(BD),0),(gl('2-141563-A',0,.55),.0,-4),(grain(.5,5),.03,-10)),1100),'Espreitador cai','Tube Stalker drops',db_=-13)
cym=[one(VC+f'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_bow_{i}.wav',80) for i in (7,13,17,20)]
w=C+'shade_wisp.'
put(w+'ambient',[osso(fade(lay(3.2,(fade(speed(c,.42)[:int(3*SR)],.6,1),0,0),(fade(speed(esc('2-54962-A',100),.45)[:int(2.5*SR)],.5,.8),.3,-8)),.4,1),950) for c in cym[:3]],'Vulto suspira','Shade Wisp sighs',db_=-21)
put(w+'hurt',[osso(lay(1,(fade(speed(cym[i],1.1)[SR//2:int(1.3*SR)],.005,.4),0),(gl('5-233607-A',0,.6),0,-6)),1500) for i in (0,2)],'Vulto estala','Shade Wisp cracks',db_=-16)
put(w+'death',osso(lay(3,(speed(cym[1],np.linspace(1.1,.25,int(2.6*SR)).astype('f4'))*np.linspace(1,0,int(2.6*SR))[:len(speed(cym[1],np.linspace(1.1,.25,int(2.6*SR)).astype('f4')))],0),(gl('3-203375-A',0,.4,1),.1,-7)),1200),'Vulto se desfaz','Shade Wisp fades',db_=-16)
br=esc('2-54961-A',100); put(w+'drain',osso(lay(2,(fade(speed(br[::-1].copy(),.6)[:int(1.8*SR)],.6,.1),0),(fade(speed(cym[3],.55)[:int(1.8*SR)],.9,.1),0,-4)),1300),'Vulto rouba calor','Shade Wisp drains heat',db_=-17)
# Marte: ar fino, agudos somem
ar=lambda x,f=3200:rm(lpf(x,f),1.1,.22,size=.9,bright=2500)
met=lambda k,r,L=1.4,a=.3:fade(bpf(speed(esc(k,60),r),90,2600)[int(a*SR):int((a+L)*SR)],.05,.4)
r_=C+'rust_strider.'
put(r_+'ambient',[ar(lay(3,(voz(k,i,r,2.2,60,1800,bend=b),0),(n1(met('3-103401-B',.4+.05*i)),.3,-15))) for k,i,r,b in [('1-202111-A',0,.62,[1,1.15,.9]),('3-163727-A',0,.5,[.9,1.1,1]),('4-213915-A',0,.55,[1,.95,1.2]),('5-202795-A',0,.55,[1.1,1,.8])]],'Andarilho chama','Rust Strider calls',db_=-17)
put(r_+'hurt',[ar(lay(1.2,(voz(k,0,.75,.7,80,2500,bend=[1.3,.9]),0),(n1(met('4-107122-A',.5+.1*i,.4)),0,-8))) for i,k in enumerate(['3-163727-A','4-213915-B','5-194899-A'])],'Andarilho se machuca','Rust Strider hurts',db_=-14)
put(r_+'death',ar(lay(3.4,(voz('1-202111-A',0,.6,2,55,1800,bend=[1.2,.55]),0),(n1(met('3-94355-A',.3,1.5)),.8,-6),(n1(BD),2.1,-3),(grain(.7,4),2.12,-8))),'Andarilho tomba','Rust Strider falls',db_=-14)
put(r_+'step',[ar(lay(.6,(corpo('bumbo' if i%2 else 'frame',.62+.05*i,.33,260),.0,-4),(ev('3-94344-A',i,.28,hp=120),.004+.006*i,-3),(grain(.3,30+i,180,2600,casc),.02,-5),(n1(met('4-107117-A',.6+.05*i,.2,.2+.3*i)),.03,-20))) for i in range(5)],'Passos do Andarilho','Rust Strider steps',db_=-21,vol=.8)
lona=lambda s,L,r=.6:fade(bpf(tex(esc('2-117625-A',80),L+.2,s,.2,.2,False)[:int(L*SR)],100,2600),.02,.25)
slap=one(sorted(glob.glob(VC+'Idiophones/Struck Idiophones/Slapstick/*.wav'))[1],60)
put(r_+'sail_open',ar(lay(1.8,*[(lpf(speed(slap,.45+.04*i),1500)[:int(.2*SR)],.1*i,-10+i*1.4) for i in range(6)],(lona(2,1.2),0,-3))),'Vela se abre','Sail unfurls',db_=-17)
put(r_+'sail_snap',[ar(lay(1,(lpf(speed(slap,.5+.08*i),2600)[:SR//2],0),(n1(bd[:SR//4]),0,-7),(lona(5+i,.5),.03,-8))) for i in range(3)],'Vela estala no vento','Sail snaps in the wind',db_=-14)
a=C+'canyon_ray.'
ps=lambda n:one(glob.glob(VC+f'Chordophones/Zithers/Psaltery, Bowed and Plucked/LongBow/BowedPsaltery_{n}_Main_LongBow_rr*.wav')[0],80)
def canto(n,b,L,k): x=ps(n); m=int(L*SR); y=speed(np.concatenate([x,x]),(.33*np.interp(np.linspace(0,1,m),np.linspace(0,1,len(b)),b)).astype('f4')); y=fade(y,.35,.6); z=voz(k,0,.32,1.0,120,1500); return rev(lay(L+.2,(lpf(n1(y),2400),0,-3),(n1(z),.1,-9)),2.8,.55,size=1.5,bright=3000)
put(a+'ambient',[canto(*q) for q in [('D4',[1,1.12,1,.84],2.6,'4-188287-A'),('F#4',[.9,1,1.19],2.2,'1-75162-A'),('A#3',[1,.9,1.12,1],3,'3-129264-A')]],'Arraia canta','Canyon Ray sings',db_=-19,dist=48)
put(a+'hurt',[ar(lay(1,(voz('4-188287-A',i,.6,.6,150,2600,bend=[1.4,.8]),0),(n1(speed(ps('D4'),.8)[:SR//2]),0,-8))) for i in (0,1)],'Arraia se machuca','Canyon Ray hurts',db_=-15)
put(a+'death',rev(lay(2.6,(voz('1-75162-A',0,.4,1,120,2000,bend=[1.2,.5]),0),(fade(speed(ps('D4'),np.linspace(.5,.18,int(2.2*SR)).astype('f4')),.05,.8),0,-5)),2,.4),'Arraia cai','Canyon Ray dies',db_=-16)
sop=cat('1-30709-A','1-30709-B',hp=60)
put(a+'flap',[ar(fade(lpf(speed(tex(sop,1.2,i,.4,.6,False),.5),900)[:int(.9*SR)]*np.sin(np.linspace(0,np.pi,int(.9*SR)))**2,.05,.1)) for i in range(3)],'Asas da Arraia','Canyon Ray flaps',db_=-24,vol=.7)
u=C+'dune_maw.'
did=lambda f,r:n1(speed(one(VC+f'Aerophones/Lip Aerophones/Didgeridoo/Didgeridoo1_{f}.wav',35),r))
pig=lambda k,i,r,L=1.2,b=None:n1(sat(voz(k,i,r,L,45,2600,bend=b),2))
put(u+'ambient',[ar(lay(3,(fade(did('Sus2_Main',.5+.05*i)[SR//2:int(2.8*SR)],.4,.7),0,-3),(pig(k,0,.38,.9),.5,-5)),1800) for i,k in enumerate(['2-158746-A','2-158746-B','3-257858-A'])],'Boca da Duna ronca','Dune Maw rumbles',db_=-17)
put(u+'hurt',[ar(lay(1.3,(pig(k,0,.5,.7,[1.2,.8]),0),(did('Bark1_Main_rr3',.7),0,-3))) for k in ['2-158746-A','1-260640-A','2-158746-C']],'Boca da Duna se machuca','Dune Maw hurts',db_=-13)
put(u+'death',ar(lay(4,(pig('1-260640-A',0,.33,1.3,[1.1,.45]),0),(did('BarkDown2_Main',.55),.2,-1),(n1(BD),2.6,0),(grain(1.2,8,80,2600,casc),2.6,-4))),'Boca da Duna morre','Dune Maw dies',db_=-12)
cav=cfilt(tex(casc,6,3,.22,.3,False),70,1700)+1.6*cfilt(tex(areia,6,4,.5,.6,False),60,900); th=tex(cat('5-156999-C','5-156999-D'),6,5,1.4,.9,False)
put(u+'dig',R(cav,-18)+R(cfilt(th,30,160),-16),'Algo cava sob a areia','Something digs beneath the sand',loop=True,lf=-20,dist=32,why='Laço. Volume pela velocidade; some quando ela para.')
put(u+'emerge',ar(lay(3,(n1(BD),0,0),(n1(BD),.12,-4),(grain(1.6,9,60,3500,casc),0,-1),(n1(bpf(areia[:int(1.8*SR)],80,2600)*np.linspace(1,0,int(1.8*SR))),0,-3),(did('Bark1_Main_rr3',.5),.15,0),(pig('2-158746-C',0,.42,1.2),.2,-2)),3600),'Boca da Duna irrompe!','Dune Maw erupts!',db_=-9,dist=40)
put(u+'bite',[ar(lay(.9,(ev('3-94344-A',i,.25),0,-3),(n1(speed(slap,.5+.1*i))[:SR//3],.03,-1),(pig('2-158746-B',i,.55,.4),0,-4),(n1(bd[:SR//4]),.03,-2))) for i in range(3)],'Boca da Duna morde','Dune Maw bites',db_=-12)
put(u+'slump',ar(lay(2.6,(n1(speed(BD,.75)),.25,0),(grain(1.5,14,60,2400,casc),.2,-3),(did('Phrase1_Main',.45)[:2*SR],0,-6))),'Boca da Duna tomba','Dune Maw slumps',db_=-13)
# traje
T='suit.'
hel=lambda x,f=2600:rm(peq(bpf(x,130,f),620,4,1.2),.12,.4,size=.15,bright=2500)
b1=esc('1-30709-A',100)
put(T+'breath',hel(tex(b1,8,1,4.2,0,False) if False else np.concatenate([fade(b1,.25,.4),np.zeros(int(.3*SR),'f4')])),'Sua respiração','You breathe',db_=-26,why='Vácuo e cabine quieta. Tocar a cada 6 a 9 s.')
put(T+'breath_heavy',[hel(fade(esc(k,120),.1,.3),3200) for k in ('4-205526-B','1-30709-C')],'Respiração ofegante','Heavy breathing',db_=-21,why='Menos de 20% de ar, ou correndo.')
hb=lambda g=0:lay(1.0,(lpf(n1(speed(bd,.8)),110)[:SR//3],0,g),(lpf(n1(speed(bd,.95)),130)[:SR//4],.26,g-4))
put(T+'heartbeat',hb(),'Seu coração','Your heart beats',db_=-18,why='Uma batida. Intervalo de 1,1 s (calmo) a 0,45 s (morrendo).')
gas=bpf(cat('5-213802-A','2-117616-A',hp=300),900,8000); clk=ev('2-130245-A',1,.15,hp=300)
def cl(r): return n1(lpf(speed(ev('2-118624-A',0,.4),r),2500))
put(T+'helmet_on',rm(lay(1.6,(cl(1.1),0,-4),(cl(.9),.22,0),(n1(clk),.24,-10),(fade(n1(gas[:int(.9*SR)]),.01,.7),.32,-13)),.25,.25,size=.25),'Capacete trava','Helmet seals',db_=-18)
put(T+'helmet_off',rm(lay(1.2,(fade(n1(gas[60000:60000+int(.5*SR)]),.004,.4),0,-8),(cl(1.),.3,-2)),.25,.25,size=.25),'Capacete solta','Helmet unseals',db_=-18)
put(T+'refill',rm(lay(2.2,(cl(1.3),0,-4),(fade(n1(gas[:int(1.6*SR)])*np.linspace(.4,1,int(1.6*SR)),.1,.1),.1,-10),(cl(1.1),1.75,-2)),.25,.2,size=.25),'Oxigênio enche','Oxygen refills',db_=-18)
put(T+'leak',fade(tex(gas,6,2,.3,.9,False),0,0),'Traje vaza','Suit leaks',loop=True,lf=-26)
put(T+'radio_click',[hel(n1(ev('3-117793-A',i,.2,hp=300)),4000) for i in (0,1)],'Rádio estala','Radio clicks',db_=-22)
put(T+'jet',fade(cfilt(tex(gas,5,7,.35,.9,False),300,5000),0,0),'Propulsor do traje','Suit thruster',loop=True,lf=-21)
# chao
def passo(srcs,lo,hi,peso=-6,r=1.,L=.32,pele='bumbo',pr=.8,lp=200): return [fade(lay(L+.05,(bpf(n1(speed(ev(k,i,L*r,hp=60),r*(1+.03*np.sin(j*1.9)))),lo,hi),0),(corpo(pele,pr,.2,lp),0,peso)),.002,.08) for j,(k,i) in enumerate(srcs)]
P=[('5-263501-A',i) for i in range(6)]; G=[('4-117627-A',i) for i in range(6)]; Q=[('3-94344-A',i) for i in range(6)]; J=[('5-263491-A',i) for i in range(6)]
def areiao(L,s,lo,hi,r=1.): return n1(fade(bpf(speed(tex(casc2,L*r+.25,s,.05,.3,False),r)[:int(L*SR)],lo,hi),.012,L*.75))   # punhado de graos que assenta
def bloco(n,pt,en,srcs,lo,hi,brk,pele,pr,lp,peso,sv,moon=False,graos=0,cor=None):
    """cada material tem o seu corpo (pele), o seu grao e a sua velocidade; cada acao usa pedacos diferentes da gravacao"""
    f=(lambda x:osso(x,900)) if moon else (lambda x:(peq(lpf(x,5200),*cor) if cor else lpf(x,5200))); B='block.'+n+'.'; k=dict(pele=pele,pr=pr,lp=lp); sd=[len(n)*100]
    def g(xs,L,db_):
        if not graos: return xs
        o=[]
        for x in xs: sd[0]+=1; o.append(lay(L+.1,(x,0,-graos),(areiao(L,sd[0],lo,hi,sv),.004,db_)))
        return o
    put(B+'step',[f(x) for x in g(passo(srcs,lo,hi,peso,sv,**k),.28,-1)],'Passos em '+pt,'Footsteps on '+en,db_=-24,vol=.5)
    put(B+'break',[f(lay(.6,(x,0),(y,.05,-3),(grain(.35,i+sd[0],lo,hi),.03,-6))) for i,(x,y) in enumerate(zip(g(passo(brk[:4],lo,hi,peso+2,.85*sv,**k),.4,0),passo(srcs[2:]+srcs[:2],lo,hi,peso-4,sv,**k)))][:4],pt.capitalize()+' quebra',en.capitalize()+' breaks',db_=-17)
    put(B+'place',[f(x) for x in g(passo(brk[2:]+brk[:1],lo,hi,peso+3,.95*sv,**k)[:4],.3,-1)],pt.capitalize()+' colocado',en.capitalize()+' placed',db_=-18)
    put(B+'hit',[f(x) for x in g(passo((srcs[3:]+srcs[:3])[:4],lo,hi*.8,peso-3,1.1*sv,.2,**k),.18,-2)],None,None,db_=-25,vol=.5)
    put(B+'fall',[f(x) for x in g(passo((brk[1::2]+brk[::2])[:3],lo,hi,peso+3,.78*sv,.4,**k),.5,0)],None,None,db_=-19)
bloco('regolith','regolito','regolith',P,80,2500,P,'bumbo',.8,170,-8,.85,True)
bloco('mars_sand','areia de Marte','Martian sand',P[::-1],220,4600,P,'frame',.6,200,-13,1.25,graos=5,cor=(1500,3,.8))
bloco('space_rock','rocha','rock',G,140,4200,Q,'tronco',.5,420,-6,.9)
bloco('dry_ice','gelo','ice',J,300,6500,J[::-1],'conga',.9,900,-9,1.05,cor=(2600,4,.9))
met_=[one(VS+f'Miscellania Raw/Misc 1/metal_hit{i}.wav',80) for i in (1,2,3,4,5,6)]
for nm,gg,rr in [('step',-24,.8),('break',-16,.6),('place',-17,.7),('hit',-25,1.),('fall',-18,.7)]:
    o_={'step':0,'break':3,'place':1,'hit':4,'fall':2}[nm]
    put('block.hull.'+nm,[fade(rm(lay(.7,(lpf(n1(speed(m,rr*(1+.04*j))),2600)[:int(.45*SR)],0,-2),(corpo('bumbo',.95+.03*j,.25,240),0,-8 if nm in('step','hit') else -5)),.4,.2,size=.4),.002,.3) for j,m in enumerate((met_[o_:]+met_[:o_])[:5])],*{'step':('Passos em metal','Footsteps on metal'),'break':('Chapa quebra','Plating breaks'),'place':('Chapa colocada','Plating placed')}.get(nm,(None,None)),db_=gg,vol=.5 if nm in('step','hit') else 1.)
# meteoros
big=lambda s:rev(lay(5,(n1(BD),0),(n1(speed(BD,.6)),.04,-1),(fade(hit(s),.003,2.),.0,-2),(grain(2.,int(s[2:6]),80,3000,casc),.15,-7)),2.2,.35)
put('meteor.impact',[big(s) for s in ('5-156999-A','5-156999-E','4-161519-A')],'Meteoro cai','Meteor strikes',db_=-8,dist=128)
put('meteor.impact_moon',[osso(big(s),260) for s in ('5-156999-B','5-156999-C')],'O chão treme','The ground shakes',db_=-10,dist=96)
fl=tex(esc('5-215449-A',50),6,3,.8,.9,False); q=np.linspace(0,1,int(4.2*SR)); put('meteor.fall',fade(speed(fl,(1.35-.75*q**2).astype('f4'))[:len(q)],.0,.05)*edb([(0,-45),(3.4,-2),(4,0),(4.2,-20)],int(4.2*SR))[:len(speed(fl,(1.35-.75*q**2).astype('f4'))[:len(q)])],'Meteoro rasga o céu','Meteor tears the sky',db_=-13,dist=128,why='Começar 4 s antes do impacto.')
put('meteor.micro',[osso(lay(.6,(speed(n1(slap),.8+.13*i)[:SR//4],0,-4),(corpo('conga',.55,.25,600),0),(ev('3-94344-A',i,.3),.01,-3)),1400) for i in range(4)],'Micrometeoro','Micrometeor',db_=-17)
dump('life')
