import numpy as np, soundfile as sf, re, glob, os, functools, json
from scipy import signal as S
SR=44100
VS='/home/user/src/vsco-2-ce/'; VC='/home/user/src2/vcsl/'; ES='/home/user/src2/esc/audio/'; CY='/home/user/src/cybernetic-samples/sounds/'
USED=set()
db=lambda d:10**(d/20)
def load(p,mono=True):
    USED.add(p); x,sr=sf.read(p,dtype='float32',always_2d=True)
    if sr!=SR:
        g=np.gcd(sr,SR); x=S.resample_poly(x,SR//g,sr//g,axis=0).astype('f4')
    return x.mean(1) if mono else (x if x.shape[1]==2 else np.repeat(x[:,:1],2,1))
def esc(k,hp=20):
    x=load(glob.glob(ES+k+'-*.wav')[0]); nz=np.flatnonzero(np.abs(x)>1e-4); x=x[nz[0]:nz[-1]]
    return hpf(x,hp)
def _f(x,fc,t,o=2): return S.sosfilt(S.butter(o,fc,t,fs=SR,output='sos'),x,axis=0).astype('f4')
def hpf(x,f,o=2): return _f(x,f,'high',o)
def lpf(x,f,o=2): return _f(x,f,'low',o)
def bpf(x,a,b,o=2): return _f(x,[a,b],'band',o)
def peq(x,f,g,q=1.):
    A=10**(g/40);w=2*np.pi*f/SR;al=np.sin(w)/2/q;c=np.cos(w)
    b=np.array([1+al*A,-2*c,1-al*A]);a=np.array([1+al/A,-2*c,1-al/A]); return S.lfilter(b/a[0],a/a[0],x,axis=0).astype('f4')
def lpcirc(x,H):  # filtro circular (mantem emenda)
    return np.fft.irfft(np.fft.rfft(x,axis=0)*(H if x.ndim==1 else H[:,None]),len(x),axis=0).astype('f4')
def cfilt(x,hp=0,lp=0,o=2):
    f=np.fft.rfftfreq(len(x),1/SR); H=np.ones(len(f))
    if hp: H=H*np.sqrt(1-1/(1+(f/hp)**(2*o)))
    if lp: H=H/np.sqrt(1+(f/lp)**(2*o))
    return lpcirc(x,H)
def rms(x): return float(np.sqrt(np.mean(np.square(x,dtype='f8')))+1e-12)
def setrms(x,d): return x*(db(d)/rms(x))
def flat(x,win=.25,amt=.8):
    n=int(win*SR); e=np.sqrt(np.maximum(S.fftconvolve(x**2,np.hanning(n)/np.hanning(n).sum(),'same'),1e-10)); m=np.median(e)
    return (x*np.clip(m/e,.05,12)**amt).astype('f4')
def speed(x,r):  # varispeed; r escalar ou curva (taxa por amostra de saida)
    if np.isscalar(r): pos=np.arange(0,len(x)-2,r)
    else: pos=np.cumsum(r); pos=pos[pos<len(x)-2]
    if np.max(r)>1.05 : x=lpf(x,min(20000,SR/2/np.max(r)*.95),6)
    i=pos.astype(int); f=(pos-i).astype('f4'); x0=x[np.maximum(i-1,0)];x1=x[i];x2=x[i+1];x3=x[np.minimum(i+2,len(x)-1)]
    if x.ndim>1:f=f[:,None]
    return (x1+.5*f*(x2-x0+f*(2*x0-5*x1+4*x2-x3+f*(3*(x1-x2)+x3-x0)))).astype('f4')
def tex(x,dur,seed=0,grain=1.6,fl=.8,stereo=True,corr=.35):
    """Textura longa e em laco perfeito, feita de pedacos reais da gravacao, sem repetir."""
    rng=np.random.default_rng(seed); x=flat(x,.3,fl) if fl else x; n=int(dur*SR); g=min(int(grain*SR),int(len(x)*.8)); hop=max(1,n//max(1,round(n/(g/2))))
    k=round(n/hop); w=np.sin(np.pi*(np.arange(g)+.5)/g).astype('f4')
    def one(rng):
        o=np.zeros(n,'f4')
        for i in range(k):
            s=rng.integers(0,len(x)-g+1); seg=x[s:s+g]*w; o[(int(i*n/k)+np.arange(g))%n]+=seg
        return o
    if not stereo: return one(rng)
    a,b,c=one(rng),one(rng),one(rng); q=np.sqrt(corr);p=np.sqrt(1-corr); return np.stack([q*a+p*b,q*a+p*c],1)
def env(pts,n,exp=False):
    t=np.arange(n)/SR; return np.interp(t,[p[0] for p in pts],[p[1] for p in pts]).astype('f4')
def edb(pts,n): return 10**(env(pts,n)/20)
def fade(x,i=.005,o=.02):
    x=x.copy();a=min(int(i*SR),len(x));b=min(int(o*SR),len(x));sh=(lambda w:w if x.ndim==1 else w[:,None])
    if a:x[:a]*=sh(np.sin(np.linspace(0,np.pi/2,a))**2)
    if b:x[-b:]*=sh(np.cos(np.linspace(0,np.pi/2,b))**2)
    return x.astype('f4')
@functools.lru_cache(None)
def ir(rt=3.,pre=.02,bright=6000,lowcut=120,seed=7,size=1.):
    rng=np.random.default_rng(seed); n=int((rt*1.15+pre)*SR); out=np.zeros((n,2)); t=np.arange(n)/SR
    for lo,hi,m in [(lowcut,250,1.05),(250,700,1.1),(700,2000,1.),(2000,5000,.7),(5000,12000,.42)]:
        for c in range(2):
            z=bpf(rng.standard_normal(n).astype('f4'),lo,hi); g=1 if lo<bright else .3
            out[:,c]+=z*np.exp(-6.9*t/(rt*m))*g
    out*=(1-np.exp(-t/(.03*size)))[:,None]
    for i in range(14):
        p=int(rng.uniform(.008,.09)*size*SR); out[p,rng.integers(2)]+=rng.choice([-1,1])*rng.uniform(1,3)*np.exp(-i/8)
    out=lpf(out.astype('f4'),bright,1); out=np.concatenate([np.zeros((int(pre*SR),2)),out])[:n]
    return (out/np.sqrt((out**2).sum()/2)).astype('f4')
def st(x): return x if x.ndim==2 else np.stack([x,x],1)
def pan(x,p):
    a=(p+1)*np.pi/4; y=st(x); return np.stack([y[:,0]*np.cos(a),y[:,1]*np.sin(a)],1)*1.414
def rev(x,rt=3.,wet=.3,tail=True,circ=False,**k):
    x=st(x); h=ir(rt,**k)
    if circ:
        n=len(x); w=np.stack([np.fft.irfft(np.fft.rfft(x[:,c])*np.fft.rfft(_wrap(h[:,c],n)),n) for c in (0,1)],1); return (x+wet*w).astype('f4')
    w=np.stack([S.fftconvolve(x[:,c],h[:,c]) for c in (0,1)],1); y=wet*w; y[:len(x)]+=x
    return (y if tail else y[:len(x)]).astype('f4')
def _wrap(h,n):
    o=np.zeros(n); 
    for i in range(0,len(h),n): o[:len(h[i:i+n])]+=h[i:i+n]
    return o
class Mix:
    def __init__(s,dur): s.b=np.zeros((int(dur*SR),2),'f4')
    def add(s,x,t=0,g=0,p=0):
        x=(pan(x,p) if x.ndim==1 or p else x)*db(g); i=int(t*SR)
        if i<0: x=x[-i:]; i=0
        m=min(len(x),len(s.b)-i)
        if m>0: s.b[i:i+m]+=x[:m]
        return s
def limit(x,ceil=-1.5,look=.004,rel=.12):
    from scipy.ndimage import maximum_filter1d,uniform_filter1d
    c=db(ceil); p=np.abs(x) if x.ndim==1 else np.abs(x).max(1); g=np.minimum(1,c/np.maximum(p,1e-9)); k=int(look*SR)*2+1
    r=int(rel*SR); d=-maximum_filter1d(-g,k); d=uniform_filter1d(d,k); a=np.exp(-1/r); e=S.lfilter([1-a],[1,-a],(1-d)[::1]); d=np.minimum(d,1-e)
    y=x*(d if x.ndim==1 else d[:,None]); return np.clip(y,-c,c).astype('f4')
def comp(x,th=-20,ratio=2.5,att=.02,rel=.2):
    m=x if x.ndim==1 else x.mean(1); n=int(.03*SR); e=np.sqrt(S.fftconvolve(m**2,np.ones(n)/n,'same').clip(1e-12)); d=20*np.log10(e); g=np.where(d>th,(th-d)*(1-1/ratio),0); a=np.exp(-1/(rel*SR)); g=S.lfilter([1-a],[1,-a],g); g=10**(g/20)
    return (x*(g if x.ndim==1 else g[:,None])).astype('f4')
def sat(x,d=1.5): return (np.tanh(x*d)/np.tanh(d)).astype('f4')
# --- instrumentos ---
N={'C':0,'C#':1,'D':2,'D#':3,'E':4,'F':5,'F#':6,'G':7,'G#':8,'A':9,'A#':10,'B':11,'Db':1,'Eb':3,'Gb':6,'Ab':8,'Bb':10}
def midi(s): m=re.match(r'([A-G][#b]?)(-?\d)$',s); return 12*(int(m[2])+1)+N[m[1]]
hz=lambda m:440*2**((m-69)/12)
def f0near(x,cands):
    """quao forte e a serie harmonica em cada candidato; devolve (melhor midi, desvio em centesimos)"""
    a=int(.25*SR); seg=x[a:a+int(1.5*SR)]
    if len(seg)<SR//3: seg=x[:int(SR*1.5)]
    n=2**18; X=np.abs(np.fft.rfft(seg*np.hanning(len(seg)),n)); fr=SR/n; best=None
    for m in cands:
        f=hz(m); w=int(f*.03/fr)+2; i=int(f/fr); s=X[max(1,i-w):i+w+1]; k=np.argmax(s)+max(1,i-w); f1=k*fr
        cents=np.arange(-60,61,4); sc=[]
        for c in cents:
            ff=f*2**(c/1200); hs=[(X[min(len(X)-1,int(round(h*ff/fr)))]) for h in range(1,11) if h*ff<9000]; od=[(X[min(len(X)-1,int(round((h+.5)*ff/fr)))]) for h in range(0,10) if h*ff<9000]
            sc.append(np.sum(np.sqrt(hs))-1.0*np.sum(np.sqrt(od)))
        j=int(np.argmax(sc)); r=(sc[j],m,cents[j])
        if best is None or r[0]>best[0]: best=r
    return best[1],float(best[2])
class Inst:
    def __init__(s,pat,shift=None,seed=1,filt=None):
        s.rng=np.random.default_rng(seed); s.z=[]; s.cache={}
        for f in sorted(glob.glob(pat)):
            b=os.path.basename(f)
            if filt and not re.search(filt,b): continue
            m=re.search(r'(?:^|_)([A-G]#?-?\d)(?=[_.])',b)
            if m: s.z.append((midi(m[1]),f))
        assert s.z,pat
        if shift is None:
            v=[]
            for mm,f in s.z[::max(1,len(s.z)//7)]:
                x=load(f); r,_=f0near(x/np.abs(x).max(),[mm-12,mm,mm+12,mm+24]); v.append(r-mm)
            shift=max(set(v),key=v.count); s.votes=v
        s.shift=shift; s.z=[(a+shift,f) for a,f in s.z]; s.pat=pat
    def raw(s,f,m):
        if f not in s.cache:
            x=load(f,False); a=np.abs(x).max(1); on=np.flatnonzero(a>a.max()*.03)[0]; x=x[max(0,on-200):]
            _,c=f0near(x.mean(1)/a.max(),[m]); s.cache[f]=(x/a.max(),c)
        return s.cache[f]
    def pick(s,m):
        d=min(abs(z[0]-m) for z in s.z); c=[z for z in s.z if abs(z[0]-m)==d]; return c[s.rng.integers(len(c))]
    def note(s,m,dur,vel=.6,rel=.3,att=0,det=0):
        if isinstance(m,str): m=midi(m)
        zm,f=s.pick(m); x,c=s.raw(f,zm); x=speed(x,2**((m-zm-(c if abs(c)<56 else 0)/100+det/100)/12)); n=int((dur+rel)*SR)
        if len(x)<n: x=x if s.oneshot else s.extend(x,n)
        x=x[:n]; x=x*vel; x=fade(x,att or .002,min(rel,len(x)/SR*.6)); return x
    oneshot=False
    def extend(s,x,n):
        a=np.abs(x).max(1); e=S.fftconvolve(a,np.ones(4410)/4410,'same'); ok=np.flatnonzero(e>e.max()*.35); L=min(len(x),ok[-1]); a0=int(min(.9*SR,L*.35)); a1=L-int(min(.25*SR,L*.1)); seg=x[a0:a1]; cf=int(min(.7*SR,len(seg)*.4)); out=x[:a1].copy(); w=np.linspace(0,np.pi/2,cf)[:,None]
        while len(out)<n:
            s0=s.rng.integers(0,max(1,len(seg)//6)); sg=seg[s0:]; out=np.concatenate([out[:-cf],out[-cf:]*np.cos(w)+sg[:cf]*np.sin(w),sg[cf:]])
        return out.astype('f4')
def lufs(x):
    x=st(x); b1=[1.53512485958697,-2.69169618940638,1.19839281085285];a1=[1,-1.69065929318241,.73248077421585]; b2=[1,-2,1];a2=[1,-1.99004745483398,.99007225036621]
    y=S.lfilter(b2,a2,S.lfilter(b1,a1,x,axis=0),axis=0); n=int(.4*SR); 
    if len(y)<n: return -.691+10*np.log10((y**2).mean(0).sum()+1e-12)
    p=np.array([(y[i:i+n]**2).mean(0).sum() for i in range(0,len(y)-n+1,n//4)]); l=-.691+10*np.log10(p+1e-12); g=l>-70
    if not g.any(): return -99
    r=-.691+10*np.log10(p[g].mean())-10; return -.691+10*np.log10(p[l>max(r,-70)].mean())
def tolufs(x,t,ceil=-1.5): 
    y=x*db(t-lufs(x)); return limit(y,ceil)
def spec(x,path,title=''):
    import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
    x=st(x); fig,ax=plt.subplots(2,1,figsize=(13,6),height_ratios=[1,3]); t=np.arange(0,len(x),50)/SR; ax[0].plot(t,x[::50,0],lw=.4); ax[0].set_xlim(0,len(x)/SR); ax[0].set_title(title)
    f,tt,Z=S.spectrogram(x.mean(1),SR,nperseg=4096,noverlap=2048); ax[1].pcolormesh(tt,f[1:],10*np.log10(Z[1:]+1e-12),vmin=-110,vmax=-30,cmap='magma'); ax[1].set_yscale('log'); ax[1].set_ylim(25,18000); fig.savefig(path,dpi=70,bbox_inches='tight'); plt.close(fig)
