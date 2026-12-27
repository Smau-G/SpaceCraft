import subprocess,numpy as np,itertools
A='/mnt/project-files/spacecraft/entregas/sons/assets/spacecraft/sounds/'
def L(n):
    b=subprocess.run(['ffmpeg','-v','error','-i',A+n+'.ogg','-ac','1','-f','f32le','-'],capture_output=True).stdout
    return np.frombuffer(b,'f4')
def cc(a,b):
    n=len(a)+len(b); c=np.fft.irfft(np.fft.rfft(a,n)*np.conj(np.fft.rfft(b,n)),n); return np.abs(c).max()/np.sqrt((a**2).sum()*(b**2).sum())
def env(a):
    w=441; m=len(a)//w; return np.sqrt((a[:m*w].reshape(m,w)**2).mean(1))
def cent(a):
    f=np.abs(np.fft.rfft(a))**2; k=np.fft.rfftfreq(len(a),1/44100); return (f*k).sum()/f.sum()
for k in ('step1','break1','place1','fall1'):
    s={m:L(f'block/{m}/{k}') for m in('mars_sand','space_rock','dry_ice','regolith','hull')}
    print(k,{m:round(cent(v)) for m,v in s.items()})
    for a,b in itertools.combinations(s,2):
        e1,e2=env(s[a]),env(s[b]); m=min(len(e1),len(e2))
        print('  ',a,b,'onda',round(cc(s[a],s[b]),2),'envelope',round(np.corrcoef(e1[:m],e2[:m])[0,1],2))
s=[L(f'entity/rust_strider/step{i}') for i in range(1,6)]; print('strider passos',[round(cc(s[0],x),2) for x in s[1:]])
s=[L(f'entity/rust_strider/sail_snap{i}') for i in range(1,4)]; print('snap',[round(cc(s[0],x),2) for x in s[1:]])
# emenda dos lacos
import json
S=json.load(open(A+'../sounds.json'))
import glob
for f in ['ship/cabin','ambient/mars','ambient/moon','ambient/space','machine/hum','machine/crusher','entity/dune_maw/dig']+[x[len(A):-4] for x in glob.glob(A+'ship/**/*engine*.ogg',recursive=True)]:
    a=L(f); d=np.abs(np.diff(a)); print('laco',f,'salto na emenda',round(abs(a[0]-a[-1])/np.percentile(d,99),2),'nivel ini/fim',round(20*np.log10(np.sqrt((a[:4410]**2).mean())/np.sqrt((a[-4410:]**2).mean())),1))
