import sys
from lib import *
y,_=sf.read(sys.argv[1]); h=float(sys.argv[2]); y=st(y)
for t in np.arange(0,len(y)/SR-h/2,h):
    s=y[int(t*SR):int((t+h)*SR)]; X=np.abs(np.fft.rfft(s.mean(1)))**2; f=np.fft.rfftfreq(len(s),1/SR); X/=X.sum()+1e-20
    print('%5.1f'%t,'%.1f'%(20*np.log10(rms(s))),'crest %.1f'%(20*np.log10(np.abs(s).max()/rms(s))),' '.join('%5.1f'%(10*np.log10(X[(f>=a)&(f<c)].sum()+1e-9)) for a,c in [(20,60),(60,150),(150,500),(500,2000),(2000,6000),(6000,20000)]))
