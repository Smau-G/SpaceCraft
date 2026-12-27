# "O Canto que Vem de Baixo" - Re dorico. Gelo calado, a queda no mar preto, o Cantor do Abismo e as suas cinco notas (Re La Mi Do Sol), as luzes acendem, apagam todas juntas, e o canto volta.
from symlib import *
rng=np.random.default_rng(5); Q=.95; BAR=6*Q; T0=4.; NB=33; D=int(T0+NB*BAR+10); SONG=['D4','A4','E5','C5','G4']
tm=lambda b,q: T0+b*BAR+q*Q+.14*np.sin(b*.8)
ice=Mix(D); sea=Mix(D); vox=Mix(D); st_=Mix(D); lum=Mix(D)
def N_(bus,k,n,b,q,du,v,g=-12,p=0,rel=.9,att=0,off=0):
    m=(midi(n) if isinstance(n,str) else n)+off; bus.add(X(k).note(m,du*Q,v*(1+rng.uniform(-.1,.1)),rel,att),tm(b,q)+rng.uniform(-.018,.02),g,p)
sd=[0]
def V_(n,b,q,du,v,g=-10,p=0,v0='u',v1=None,sec=True,att=.6,rel=1.4,off=0):
    sd[0]+=1; vox.add(voice((midi(n) if isinstance(n,str) else n)+off,du*Q,v,v0,v1,sec,rel,att,sd[0]),tm(b,q)+rng.uniform(-.02,.02),g,p)
PL=7   # compasso da queda na agua
# --- 1. superficie: tacas de vidro com arco, um piano muito alto que ainda nao sabe a melodia, Jupiter como um orgao no fundo
for b,q,n,v,du in [(0,0,'D5',.30,7),(1,2,'A5',.26,6),(2,3,'E6',.2,6),(3,3,'C6',.2,6),(4,2,'A5',.24,6),(5,1,'D5',.26,6),(5,3,'G5',.2,7)]: N_(ice,'glass',n,b,q,du,v,-9,(-.5 if b%2 else .5),3,1.6)
for b,q,n,v in [(1,0,'D5',.34),(1,3,'A5',.36),(2,4,'E6',.34),(4,0,'D5',.32),(4,2,'A5',.34),(4,4,'E6',.34),(5,2.5,'C6',.32)]: N_(ice,'piano',n,b,q,9,v,-6.5,.1,3)
for b,ch in [(1,['D2','A2']),(3,['C2','G2']),(5,['A#1','F2'])]:
    for i,n in enumerate(ch): N_(st_,'organ',n,b,0,12,.5,-19,[-.2,.2][i],3,2.5); 
for i,k in enumerate((0,1,2)): x=lpf(speed(ev('3-103401-B',i,.8),.35),1400); ice.add(x/np.abs(x).max(),tm(1+2*i,4.2),-22,(-.6,.5,0)[i])
# a broca chega ao ultimo bloco: puxada, estalo e queda
for n in ('D4','A4','E5'): ice.add(reverse(X('piano'),midi(n),5.2,1.),tm(PL,0)-5.2,-13)
x=lpf(speed(ev('3-103401-B',0,.9),.5),5000); ice.add(x/np.abs(x).max(),tm(PL,0)-.55,-8)
spl=speed(esc('3-164592-A'),.55); spl=fade(lpf(spl,2600)[:int(5*SR)],.002,2.5); sea.add(spl/np.abs(spl).max(),tm(PL,0)-.05,-9)
bd=one(VS+'Percussion/BDrumNewhit_v5_rr1_Sum.wav'); sea.add(bd,tm(PL,0),-7)
# --- acordes do mar
prog=['D']*PL+['Dm9','Dm9','Bb','C','Dm9','Gm9','Am7']+['Dm9','Bb','F/A','C','Gm9','Dm/F','Bb','Asus']+['Dm9','Bb','F/A','C','Gm9','C/E','Dlux']+['D5','D5','Bb','D5']
B_={'D':'D2','Dm9':'D2','Bb':'A#1','C':'C2','Gm9':'G1','Am7':'A1','F/A':'A1','Dm/F':'F2','Asus':'A1','C/E':'E2','Dlux':'D2','D5':'D2'}
VO={'D':['D3','A3'],'Dm9':['A2','F3','C4','E4'],'Bb':['A#2','F3','D4','A4'],'C':['G2','E3','C4','D4'],'Gm9':['A#2','F3','D4','A4'],'Am7':['A2','E3','C4','G4'],'F/A':['A2','F3','C4','G4'],'Dm/F':['A2','F3','D4','E4'],'Asus':['A2','E3','D4','E4'],'C/E':['G2','E3','C4','G4'],'Dlux':['A2','F#3','D4','A4'],'D5':['A2','D3','A3']}
pcs=lambda k:sorted({midi(x)%12 for x in VO[k]}|{midi(B_[k])%12})
S2=PL+7; S3=S2+8; S4=S3+7
for b,k in enumerate(prog):
    if b<PL: continue
    if b>=S4: break
    r=midi(B_[k]); g=-15 if b<S2 else -13 if b<S3 else -11
    if b<S4: N_(st_,'bass',r+12 if r<28 else r,b,0,6.4,.6,g,.08,2,1.); N_(st_,'fm',r,b,0,9,.5,g-1,0,3)
    # coro grave: comeca em "u" e vai abrindo a boca
    if b<S4:
        v0,v1=('u',None) if b<S2 else ('u','o') if b<S3 else ('o','a')
        for i,n in enumerate(VO[k]): V_(n,b,0,5.7,.8,(-15 if b<S2 else -12.5 if b<S3 else -10)-(1.5 if i==3 else 0),[-.4,.35,-.15,.45][i],v0,v1,True,1.3,1.9)
# --- 2. o Cantor: uma voz so, cinco notas; de longe, um bloco musical responde
def song(b,q,step,f,notes=SONG,last=2.2):
    for i,n in enumerate(notes): f(n,b,q+i*step,step*(last if i==len(notes)-1 else 1.08))
solo=lambda g,off=-12,p=-.15:(lambda n,b,q,du:V_(n,b,q,du,1.,g,p,'u','a',False,.35,1.,off))
song(PL+1,0,2,solo(-10.5)); 
song(PL+3,4,1,lambda n,b,q,du:N_(lum,'kalimba',n,b,q,3,.34,-9,.45,1.))
song(PL+5,0,2,solo(-10))
# --- 3. as luzes acendem, uma por uma
for b in range(S2,S4):
    k=prog[b]; P_=[p for p in range(57,96) if p%12 in pcs(k)]; full=min(12,3+int((b-S2)*1.3)); up=min(len(P_)-7,int((b-S2)*.45))
    for e in range(full):
        q=e*6/full if full<12 else e/2; N_(lum,'harp' if b>=S2+3 else 'kalimba',P_[(up+[0,2,4,1,3,5,6,4,5,2,3,1][e]) if b>=S2+3 else min(range(len(P_)),key=lambda i:abs(P_[i]-[62,69,74,72,67,64][e%6]))],b,q,4,.30+.012*(b-S2),-12.5,.6*np.sin(e*1.7+b),1.2)
    if b>=S3 and b%1==0: N_(lum,'vibow',P_[-4+(b%3)],b,1,6,.16,-12,(-.5 if b%2 else .5),3,1.2)
    if b>=S3-3: N_(lum,'glass',P_[-6+(b%2)],b,0,6,.2,-15,(.6 if b%2 else -.6),3,1.4)
# a melodia aberta: as cinco notas viram uma frase longa
mel=[(S2,0,'D4',2),(S2,2,'A4',4),(S2+1,0,'E5',1),(S2+1,1,'D5',5),(S2+2,0,'C5',3),(S2+2,3,'A4',3),(S2+3,0,'G4',6),
     (S2+4,0,'D4',2),(S2+4,2,'A#4',2),(S2+4,4,'D5',2),(S2+5,0,'E5',2),(S2+5,2,'F5',2),(S2+5,4,'D5',2),(S2+6,0,'C5',2),(S2+6,2,'D5',4),(S2+7,0,'E5',4),(S2+7,4,'D5',2),
     (S3,0,'D5',2),(S3,2,'A5',4),(S3+1,0,'E5',1),(S3+1,1,'F5',2),(S3+1,3,'D5',3),(S3+2,0,'C5',2),(S3+2,2,'F5',2),(S3+2,4,'A5',2),(S3+3,0,'G5',6),(S3+4,0,'A#5',3),(S3+4,3,'A5',3),(S3+5,0,'G5',3),(S3+5,3,'E5',3),(S3+6,0,'F#5',5.4)]
for b,q,n,du in mel:
    s_=.72 if b<S3 else 1.; N_(st_,'violinf' if b>=S3 else 'violin',n,b,q,du,.6*s_,-13,-.35,.8,.18); N_(st_,'viola',n,b,q,du,.55*s_,-13.5,.2,.9,.2,-12)
    V_(n,b,q,du,.9*s_,-12,.05,'o','a',True,.25,.9,-12)
    if b>=S3: N_(st_,'hornf',n,b,q,du,.6,-13,-.1,.7,.07,-12)
song(S3,0,1.2,lambda n,b,q,du:N_(lum,'chime',n,b,q,5,.22,-11,.4,3,0,12)); song(S3+3,0,1.2,lambda n,b,q,du:N_(lum,'chime',n,b,q,5,.22,-11,-.4,3,0,12))
for b in range(S2+2,S4): sea.add(bd,tm(b,0),-19 if b<S3 else -13)
sw=load(VC+'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_cresc_7.5s.wav',False); sw=sw/np.abs(sw).max(); pk=np.argmax(np.abs(sw[:,0]))/SR; st_.add(sw,tm(S3,0)-pk,-22); st_.add(sw,tm(S3+6,0)-pk,-24)
OFF=tm(S4,0)-.12       # o cardume apaga tudo de uma vez
# --- 4. escuro. o canto volta, sem a ultima nota... e ela chega atrasada
late=Mix(D)
for i,(n,q) in enumerate(zip(SONG,(3,5,7,9,17))): x=voice(midi(n)-12,(2.2 if i<4 else 5.)*Q,1.,'u','o' if i==4 else None,False,1.4,.4,90+i); late.add(x,tm(S4,q),-14,-.1)
for n,q in [('A1',3),('D2',21)]: late.add(X('fm').note(midi(n) if n!='A1' else midi('D2'),11,.5,3),tm(S4,q),-13)
for n,q in [('D5',19.5),('A5',21),('E6',22.5)]: late.add(X('glass').note(midi(n),6,.2,3,1.4),tm(S4,q),-11,.4)
n_=int(D*SR); w=np.zeros(n_); a=int(tm(PL,0)*SR); f_=int(OFF*SR)
uw=setrms(cfilt(tex(cat('5-179496-B','5-117773-A',hp=40),D,48,2.4),30,280),-33)+setrms(cfilt(tex(cat('5-208810-A','5-208810-B',hp=60),D,49,2.4),70,480),-37)
uw*=edb([(0,-60),(tm(PL,0)-.1,-60),(tm(PL,0)+.4,3),(tm(PL+2,0),0),(tm(S3,0),-3),(OFF,1),(D-10,0),(D,-60)],n_)[:,None]
wind=setrms(cfilt(tex(esc('5-263491-A',200),D,7,1.2,.6),900,5000),-55)*edb([(0,-60),(3,0),(tm(PL,0)-1,0),(tm(PL,0),-60),(D,-60)],n_)[:,None]
def out():
    n=n_; cut=np.ones(n,'f4'); k=int(.35*SR); cut[f_:f_+k]=np.cos(np.linspace(0,np.pi/2,k))**2; cut[f_+k:]=0; cut=cut[:,None]
    I_=rev(ice.b,7,.8,size=2.6,bright=6500,lowcut=200)[:n]
    sub=rev(vox.b,6.5,.62,size=2.4,bright=3600,lowcut=120,pre=.04)[:n]+rev(hpf(st_.b,30),5,.45,size=2.2,bright=4600,lowcut=140)[:n]+rev(lum.b,5.5,.6,size=2.3,bright=6500,lowcut=200)[:n]
    full=sub; sub=sub*cut
    tail=np.zeros((n,2),'f4'); h=rev(full[f_-int(.5*SR):f_+k],6,1.,bright=1100,lowcut=90); h[:int(.5*SR)+k]*=0; m=min(len(h),n-(f_-int(.5*SR))); tail[f_-int(.5*SR):][:m]=fade(h,0,.5)[:m]*.35
    L_=rev(late.b,8,.8,size=2.6,bright=2800,lowcut=110,pre=.05)[:n]
    y=sub+tail+L_; y=muffle(y,[(0,5600),(tm(PL,0)-.2,5600),(tm(PL,0)+.2,800),(tm(PL+3,0),1400),(tm(S2,0),2400),(tm(S3-1,0),6000),(tm(S3,0),20000),(OFF,20000),(OFF+.5,2800),(D,2400)])
    y=y+I_+sea.b; y=peq(y,280,-2,.8); y=y*edb([(0,-1),(tm(PL,0),-1),(tm(PL+1,0),-2),(tm(S2,0),-3),(tm(S3,0),-.5),(OFF,0),(OFF+1,0),(D,0)],n)[:,None]; y=comp(y,-17,1.4,rel=.4); y=y*db(-18-lufs(y))+(uw+wind)*db(2)
    return fade(limit(tolufs(y,-17.5,-1.5),-1.5),.01,5)
if __name__=='__main__':
    y=out(); print('dur',D,'queda',tm(PL,0),'apaga',OFF,'lufs',lufs(y),np.abs(y).max()); sf.write('out/music_europa.wav',y,SR); spec(y,'png/europa.png','europa'); json.dump(sorted(USED),open('used_europa.json','w'))
    for a in range(0,D-10,12): print(a,round(lufs(y[a*SR:(a+12)*SR]),1),end=' | ')
