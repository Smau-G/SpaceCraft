# mede, dentro de cada evento e entre eventos do mesmo tipo de bloco, o quanto os arquivos sao a mesma gravacao
import json,itertools,numpy as np,soundfile as sf
from scipy import signal as S
P='/home/user/work/pack/assets/spacecraft/'; R=json.load(open(P+'sounds.json')); g={}
def L(n):
    x,_=sf.read(P+'sounds/'+n+'.ogg',always_2d=True); x=x.mean(1)[:44100*6]; return x/np.sqrt((x**2).sum()+1e-12)
for k,v in R.items():
    f=[(e if isinstance(e,str) else e['name']).split(':')[1] for e in v['sounds']]
    if any(q in k for q in('music','composer')): continue
    g[k]=f
def c(a,b): return np.abs(S.fftconvolve(a,b[::-1])).max()
W={n:L(n) for f in g.values() for n in f}; out=[]
for k,f in g.items():
    for a,b in itertools.combinations(f,2):
        r=c(W[a],W[b]); 
        if r>.8: out.append((round(float(r),2),a,b))
bl=[k for k in g if k.startswith('block.')]
for a,b in itertools.combinations(sorted({n for k in bl for n in g[k]}),2):
    r=c(W[a],W[b])
    if r>.8: out.append((round(float(r),2),a,b))
for o in sorted(set(out),reverse=True): print(*o)
