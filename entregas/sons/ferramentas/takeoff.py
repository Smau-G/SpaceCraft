from lib import *
from inst import I
D=46; n=int(D*SR); T0=5.0; CUT=31.0
R=lambda x,d:setrms(x,d)
def L(x,pts): return x*edb(pts,len(x))[:,None]
# camadas do motor (gravacoes reais)
body=tex(np.concatenate([esc('5-156999-'+c) for c in 'BCD']),D,1,2.2,.9)           # trovao proximo
fire=tex(esc('5-186924-A'),D,2,1.8,.8); fire2=tex(esc('4-164661-A'),D,3,1.5,.7)
jet=tex(np.concatenate([esc('5-235956-A'),esc('5-215449-A')]),D,4,1.6,.9)
crk=tex(esc('4-181563-A',200),D,5,1.0,.3); vac=tex(np.concatenate([esc('5-263902-A',500),esc('4-181999-A',500)]),D,6,.35,.9)
wind=tex(np.concatenate([esc('3-117504-A',60),esc('5-179496-A',60)]),D,7,2.2,.8)
fw=tex(speed(np.concatenate([esc('2-117615-C'),esc('2-117615-D')]),.6),D,8,.5,.4)
cr=setrms(hpf(crk,300),-20); # estalo do escapamento: fogos + fogo em saturacao
ce=np.clip(bpf(np.random.default_rng(5).standard_normal(n).astype('f4'),12,70),0,None); ce=(ce/ce.std())**2.2; ce=np.minimum(ce,40)[:,None]; steam=tex(np.concatenate([esc('5-215449-A',300),esc('2-117616-A',300)]),D,16,.5,.9); pop=R(bpf(steam,350,7000),-20)*ce
crack=sat(setrms(fw,-14)*(1+3*np.abs(lpf(cr,40))*4),2.5)

eng=R(lpf(body,220),-14)+R(bpf(fire2,60,900),-20)+R(lpf(fire,140),-19)+R(bpf(jet,150,3500),-19)+R(hpf(crack,350),-21)+R(pop,-17.5)+R(bpf(vac,1800,9000),-27)
eng=sat(eng,1.2)
g=[(0,-90),(T0-.02,-90),(T0+.12,-3),(T0+1.4,-8),(T0+4,-3.5),(T0+7,0),(17,0),(24,-5),(CUT-.05,-9),(CUT+.5,-34),(CUT+1.4,-90)]
eng=L(eng,g)
# agudos somem com a altitude (ar rarefeito): cruza versao aberta e abafada
dark=lpf(lpf(eng,260),900); a=env([(0,0),(15,0),(28,1)],n)[:,None]; eng=eng*np.sqrt(1-a)+dark*np.sqrt(a)*1.25
m=Mix(D); m.add(eng)
# turbina acordando: aspirador real em varispeed
v=esc('5-231551-A',80); v=tex(v,20,11,1.3,.8,False); t=np.arange(int(T0*SR+3*SR))/SR; r=.22+1.15*(np.clip(t/(T0+1),0,1))**1.6
sp=speed(np.concatenate([v,v]),r.astype('f4')); sp=sp[:int((T0+3)*SR)]; sp=bpf(sp,120,6000)*edb([(0,-50),(1,-20),(T0,-6),(T0+1.5,-14),(T0+3,-60)],len(sp)); m.add(rev(setrms(sp,-27),.8,.35,size=.4))
# chaves e travas da cabine
def cy(p): return load(CY+p)
for tt,p,gg,pn in [(.35,'litefix/litefix0.wav',-14,-.3),(.8,'litefix/litefix2.wav',-14,.2),(1.5,'ovenknob/0ovenknob.wav',-12,.35),(2.5,'litefix/litefix4.wav',-15,-.2)]:
    x=cy(p); x=hpf(x,90); x=x/np.abs(x).max(); m.add(rev(fade(x[:SR]),.35,.3,size=.3),tt,gg,pn)
# ignicao: explosao real + trovao + pancada de bumbo
x=esc('2-117616-A'); k=np.argmax(np.abs(x)); x=speed(x[max(0,k-300):],.55); m.add(rev(x/np.abs(x).max(),2.2,.45),T0,-2)
b=load(VS+'Percussion/BDrumNewhit_v7_rr1_Sum.wav'); m.add(b/np.abs(b).max(),T0,0)
x=esc('5-156999-A'); x=x/np.abs(x).max(); m.add(fade(x,.02,1.),T0+.05,-4)
# vento de pressao maxima
gust=1+.45*S.sosfilt(S.butter(2,.6,'low',fs=SR,output='sos'),np.random.default_rng(3).standard_normal(n)*200)
w=R(bpf(wind,180,2600),-19)*np.clip(gust,.3,2)[:,None].astype('f4'); m.add(L(w,[(0,-90),(8,-60),(13,-12),(18,0),(22,-6),(28,-50),(29,-90)]))
# casco gemendo
for tt,k,rr,gg,pn in [(14.2,'3-103401-B',.33,-20,-.4),(17.6,'4-107117-A',.24,-22,.5),(20.4,'3-94355-A',.3,-23,-.1),(29.0,'3-103401-D',.3,-23,.3),(34.6,'4-107122-A',.27,-27,-.5)]:
    x=speed(esc(k,60),rr); x=lpf(x,1800); x=x[:int(2.6*SR)]; m.add(rev(fade(x/np.abs(x).max(),.1,1.),1.2,.5,size=.5),tt,gg,pn)
# vibracao da cabine
rat=tex(esc('4-165791-A',60),D,9,1.4,.6); m.add(L(R(lpf(rat,1500),-25),[(0,-90),(T0,-90),(T0+1,0),(17,3),(CUT,-5),(CUT+.4,-80),(D,-90)]))
# corte do motor: tum, e o silencio
b=load(VS+'Percussion/BDrumNewhit_v4_rr1_Sum.wav'); m.add(lpf(b/np.abs(b).max(),300),CUT,-9)
# cabine no espaco: ventilacao + respiracao no capacete
fan=tex(np.concatenate([esc('3-135469-A'),esc('3-182710-A')]),D,12,2.,.9); fan=lpf(fan,240); m.add(L(R(fan,-36),[(0,0),(D,0)]))
br=esc('1-30709-A',150); br=lpf(peq(br,900,4,1),2600); m.add(rev(setrms(br,-34),.18,.5,size=.2),CUT+2.2,0)
# cordas entram
mus=Mix(D)
for note,ins,st0,du,vv,pn in [('D3','cello',CUT+1.5,11,.5,-.2),('A3','cello',CUT+2.6,10.5,.4,.25),('E4','viola',CUT+4.2,9,.35,.35),('F#4','viola',CUT+6,7.5,.33,-.35),('C#5','violin',CUT+7.6,6,.22,-.5),('A5','violin',CUT+9,4.8,.13,.4)]:
    mus.add(I(ins).note(note,du,vv,3.0,2.2),st0,-9,pn)
for note,t in [('D5',CUT+5.3),('A4',CUT+7.),('B4',CUT+8.6),('F#5',CUT+10.2)]: mus.add(I('piano').note(note,6,.5,2),t,-11,.1)
m.add(rev(mus.b,5.,.75,size=1.6,bright=5000)[:n]*.75)
y=m.b; y=tolufs(fade(y,.05,2.5),-15.5,-1.2); print('lufs',lufs(y),'pico',np.abs(y).max())
sf.write('out/demo_decolagem.wav',y,SR); spec(y,'png/decolagem.png','decolagem')
