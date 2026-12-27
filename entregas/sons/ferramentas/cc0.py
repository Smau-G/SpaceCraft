import re,csv,glob,os,numpy as np,soundfile as sf
cat=None;out={}
for l in open('/home/user/src2/esc/LICENSE',encoding='utf8'):
    m=re.match(r'^(\d{3}) - (.*):',l)
    if m: cat=m[2]
    m=re.match(r'^- \[(\S+)\.ogg\]: clip derived from (.*?) \((http\S*)\) by (.*) \[CC0\]',l)
    if m: out[m[1]]=(cat,m[2],m[3],m[4])
import collections
g=collections.defaultdict(list)
for k,v in sorted(out.items()):
    f=glob.glob(f'/home/user/src2/esc/audio/{k}-*.wav')
    if not f: continue
    x,sr=sf.read(f[0]); nz=np.flatnonzero(np.abs(x)>1e-4); d=(nz[-1]-nz[0])/sr if len(nz) else 0
    X=np.abs(np.fft.rfft(x))**2; fr=np.fft.rfftfreq(len(x),1/sr); c=np.cumsum(X); 
    g[v[0]].append(f"{k}:{v[1][:38]}|{d:.1f}s rms{20*np.log10(np.std(x)+1e-9):.0f} f50={fr[np.searchsorted(c,c[-1]*.5)]:.0f} f95={fr[np.searchsorted(c,c[-1]*.95)]:.0f}")
if __name__=='__main__':
  for c in ['Wind','Thunderstorm','Crackling fire','Breathing','Airplane','Helicopter','Engine','Vacuum cleaner','Washing machine','Door - wood creaks','Fireworks','Footsteps','Water drops','Pouring water','Train','Sea waves','Glass breaking','Snoring','Can opening','Frog','Pig','Cow','Crow','Cat','Insects','Siren','Hand saw','Sheep','Clock tick','Keyboard typing','Mouse click','Toilet flush','Church bells']:
    print('##',c); [print('  ',i) for i in g[c]]
