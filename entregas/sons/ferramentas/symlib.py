# ferramentas comuns das sinfonias: voz de coro tirada de cordas, abafamento que muda no tempo, notas ao contrario
from reg import *
from inst import I
def tub():
    i=Inst(VC+'Idiophones/Struck Idiophones/Tubular Bells 1/*.wav',12,filt='_(ff|f)_'); i.oneshot=True; r=i.raw; i.raw=lambda f,m:(r(f,m)[0],0.); return i   # afinacao do sino conferida pelos parciais: ja esta certa
@functools.lru_cache(None)
def X(k):
    if k=='tub': return tub()
    if k=='fm': i=Inst(VC+'Electrophones/TX81Z/FM Piano/*.wav',0,filt='vl2'); i.oneshot=True; return i
    if k=='glass': return Inst(VC+'Idiophones/Friction Idiophones/Wine Glasses/Sustains/Slow/*.wav',12)
    if k=='brec': return Inst(VC+'Aerophones/Edge-blown Aerophones/Baroque Bass Recorder/SusVib/*.wav',None)
    return I(k)
VOW={'u':[(320,90,0),(780,110,-10),(2300,250,-30)],'o':[(430,90,0),(850,110,-6),(2500,250,-26)],'a':[(640,110,0),(1080,130,-4),(2650,260,-19)]}
def formant(x,v,sh=1.):
    f=np.fft.rfftfreq(len(x),1/SR); H=np.full(len(f),db(-34)); H+=db(-9)/(1+(f/220)**4)
    for c,bw,g in VOW[v]: H+=db(g)/(1+((f-c*sh)/(bw*1.1))**2)
    return lpcirc(x,H/np.sqrt(1+(f/5200)**6))
def voice(m,du,vel,v0='u',v1=None,sec=True,rel=1.2,att=.5,seed=0):
    """uma nota cantada: cordas com arco passadas por formantes de voz, com abertura de vogal e um fio de ar"""
    r=np.random.default_rng(seed+int(m*7)); m=midi(m) if isinstance(m,str) else m; ins=I('cello' if m<62 else 'viola'); n=int((du+rel)*SR); o=np.zeros((n,2),'f4')
    for k in range(3 if sec else 1):
        y=ins.note(m,du,1.,rel,att,det=r.uniform(-9,9) if sec else 0)[:n]; y=pan(y,[-.35,.35,0][k]) if sec else y
        d=int(r.uniform(0,.05)*SR) if sec else 0; o[d:len(y)+d]+=y[:n-d]
    nz=r.standard_normal((n,2)).astype('f4')*np.abs(S.sosfiltfilt(S.butter(1,6,fs=SR,output='sos'),np.abs(o).mean(1)))[:,None]*.10
    o=hpf(o+hpf(nz,900),70); sh=1. if m<62 else 1.12; a=formant(o,v0,sh)
    if v1: b=formant(o,v1,sh); w=np.clip(np.linspace(-.2,1.3,n),0,1)[:,None]**1.3; a=a*(1-w)+b*w*.8
    return (a/(np.abs(a).max()+1e-9)*vel*.6).astype('f4')
def muffle(x,pts):
    """abafamento que abre e fecha: pts = (tempo, corte em Hz)"""
    F=[350,700,1400,2800,5600,20000]; L=[lpf(x,f,2) if f<20000 else x for f in F]; c=np.interp(np.arange(len(x))/SR,[p[0] for p in pts],np.log2([p[1] for p in pts])); q=np.log2(F); o=np.zeros_like(x)
    for i in range(len(F)): o+=L[i]*np.interp(c,q,np.eye(len(F))[i])[:,None].astype('f4')
    return o
def reverse(ins,n,L,v=1.,rt=3.):
    x=ins.note(n,L,v,.1); x=rev(x,rt,1.2)[:int(L*SR)][::-1]; return fade(x*.5,.8,.03)
