# confere: notas do canto afinadas, e quanto da energia tonal de cada compasso cai nas notas do acorde
import sys; from symlib import *
for i,n in enumerate(['D3','A3','E4','C4','G3','F4','D5','A#4']):
    v=voice(midi(n),2,1.,'u','a',False,1,.35,i); f=f0near(v.mean(1),[midi(n)-1,midi(n),midi(n)+1]); print(n,f[0]-midi(n),f[1],end=' | ')
print()
import importlib
for w in sys.argv[1:]:
    M=importlib.import_module(w+'music'); y,_=sf.read(f'out/music_{w}.wav'); y=y.mean(1)
    r=[]
    for b,k in enumerate(M.prog):
        a=int(M.tm(b,0)*SR); s=y[a:a+int(M.BAR*SR)]
        if len(s)<SR: break
        X_=np.abs(np.fft.rfft(s*np.hanning(len(s)),2**18))**2; f=np.fft.rfftfreq(2**18,1/SR); q=(f>110)&(f<1100); m=12*np.log2(f[q]/440)+69; c=np.bincount(np.round(m).astype(int)%12,X_[q],12); c/=c.sum()
        ok=c[M.pcs(k)].sum(); r.append(ok)
        if ok<.7: print(w,b,k,round(ok,2),[( ['C','C#','D','D#','E','F','F#','G','G#','A','A#','B'][j],round(c[j],2)) for j in np.argsort(-c)[:5]])
    print(w,'media nas notas do acorde',round(np.mean(r),2))
