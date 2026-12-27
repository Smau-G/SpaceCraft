# "Mar da Tranquilidade": piano isolado, notas longas, muito espaco. Re maior lidio / si menor, sem metronomo.
from lib import *
from inst import I
rng=np.random.default_rng(21); D=150
dry=Mix(D); far=Mix(D)
P=I('piano'); 
def p(t,n,v=.5,du=9,g=0): 
    m=midi(n); far.add(P.note(m,du,v*(1+rng.uniform(-.08,.08)),2.5),t+rng.uniform(-.018,.018),g,np.clip((m-62)/50,-.45,.45))
# melodia (tempo em segundos): frase A, resposta, frase B
A=[(0,'F#4',.42),(2.6,'A4',.46),(5.0,'E5',.5),(8.4,'C#5',.38),(10.6,'D5',.40),
   (16,'F#4',.42),(18.4,'B4',.45),(20.6,'G#4',.44),(24.6,'A4',.34)]
L=[(0,['D2','A2'],.42),(8.2,['B1','F#2'],.36),(16,['G2','D3'],.38),(24.2,['A1','E2'],.34)]
B=[(33,'A4',.45),(35,'D5',.47),(36.8,'F#5',.52),(39.8,'E5',.44),(42,'C#5',.38),(45.6,'B4',.40),(48.2,'A4',.42),(50.2,'F#4',.36),(54,'E4',.36),(56.4,'F#4',.38)]
LB=[(33,['B1','F#2','D3'],.4),(41.8,['G1','D2','B2'],.4),(50,['D2','A2'],.38),(56.3,['E2','B2','G#3'],.32)]
t0=2.
for t,n,v in A+B: p(t0+t,n,v)
for t,c,v in L+LB:
    for i,n in enumerate(c): p(t0+t+i*.09,n,v,12,-1.5)
# volta de A uma oitava acima no fim, mais rala
t1=84.
for t,n,v in [(0,'F#5',.34),(2.6,'A5',.36),(5.2,'E6',.33),(9.2,'C#6',.27),(11.8,'D6',.27),(19,'F#4',.38),(21.4,'B4',.4),(23.8,'G#4',.4),(28.4,'A4',.32),(38,'D5',.27),(41.5,'A4',.24),(46,'F#4',.2)]: p(t1+t,n,v,11)
for t,c,v in [(0,['D2','A2'],.36),(9,['B1','F#2'],.32),(19,['G1','D2','B2'],.36),(28,['A1','E2'],.32),(37.8,['D2','A2'],.3)]:
    for i,n in enumerate(c): p(t1+t+i*.11,n,v,14,-1.5)
# cordas de orquestra bem baixas, entram como luz atras da cratera
def pad(ins,n,t,du,v,pn=0,a=3.5,r=4.): far.add(I(ins).note(n,du,v,r,a),t,-15,pn)
S1=[(33,9.5,['B2','F#3','D4']),(42,8.5,['G2','D3','B3']),(50.5,6.5,['D3','A3','F#4']),(57,9,['E3','B3','G#4']),(66,10,['D3','A3','F#4','C#5']),(76,8,['A2','E3','C#4','E4'])]
for t,du,ch in S1:
    for i,n in enumerate(ch): pad('cello' if midi(n)<55 else 'viola' if midi(n)<67 else 'violin',n,t0+t,du,[.8,.62,.6,.4][i],[-.35,.3,-.15,.45][i])
pad('bass','D2',t0+66,9,.6);pad('bass','A1',t0+76,8,.5)
# trompa: um chamado so, no meio
for t,n,du in [(67,'A3',3.4),(70.4,'D4',2.),(72.6,'F#4',4.5)]: far.add(I('horn').note(n,du,.42,1.6,.5),t0+t,-17,-.25)
for t,du,ch in [(0,9,['D3','F#4']),(9,10,['B2','D4']),(19,9,['G2','B3','F#4']),(28,10,['A2','E4']),(38,14,['D3','A3','F#4'])]:
    for i,n in enumerate(ch): pad('cello' if midi(n)<55 else 'viola',n,t1+t,du,.42,[-.3,.3,0][i],4,5)
# brilhos: vibrafone com arco, sinos de mao
for t,n,v in [(26,'A5',.16),(60,'E6',.12),(98,'F#6' if 0 else 'E6',.12),(118,'A5',.13)]: far.add(I('vibow').note(n,7,v,4,1.5),t,-10,.4)
for t,n in [(30.5,'D6'),(64.5,'A5'),(106,'E6'),(131,'D6')]: far.add(I('chime').note(n,5,.12,3),t,-10,-.45)
b=far.b; b=hpf(b,32); b=peq(b,260,-2.0,.8); b=peq(b,3200,1.0,.7)
y=rev(b,6.,.62,size=2.2,bright=5200,lowcut=140,pre=.045)[:int(D*SR)]
y=tolufs(fade(y,.01,7),-19,-2); print('lufs',lufs(y),np.abs(y).max())
sf.write('out/music_moon.wav',y,SR); spec(y,'png/moon.png','lua')
