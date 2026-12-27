from lib import *
import sys
for n in sys.argv[1:]:
    x=np.fromfile(f'comp/out_{n}.f32','<f4').reshape(-1,2); print(n,'lufs %.1f pico %.2f'%(lufs(x),np.abs(x).max()),'mono-corr %.2f'%np.corrcoef(x.T)[0,1])
    k=len(x)//8
    for i in range(8):
        s=x[i*k:(i+1)*k].mean(1); X=np.abs(np.fft.rfft(s))**2; f=np.fft.rfftfreq(len(s),1/SR); X/=X.sum(); print('  %5.0f %.1f'%(i*k/SR,20*np.log10(rms(s))),' '.join('%5.1f'%(10*np.log10(X[(f>=a)&(f<c)].sum()+1e-9)) for a,c in [(20,60),(60,150),(150,500),(500,2000),(2000,6000),(6000,20000)]))
    spec(x,f'png/c_{n}.png',n)
