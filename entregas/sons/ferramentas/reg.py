from lib import *
import shutil
OUT='/home/user/work/pack/assets/spacecraft/'; REG={}; PT={}; EN={}; INFO=[]
def loudmax(x,w=.08):
    m=(st(x)**2).mean(1); n=int(w*SR); return 10*np.log10(max(np.max(S.fftconvolve(m,np.ones(n)/n,'same')),1e-12))
def put(id,xs,pt=None,en=None,db_=-14,vol=1.,cat=None,loop=False,stereo=False,stream=False,dist=None,why='',q=5,lf=None,pitch=None):
    if not isinstance(xs,list): xs=[xs]
    ent={'sounds':[]}
    for i,x in enumerate(xs):
        x=np.nan_to_num(x.astype('f4'))
        if not stereo and x.ndim==2: x=x.mean(1)
        if stereo: x=st(x)
        if loop:
            x=x*db((lf or -20)-lufs(np.concatenate([x,x[:SR]])))
            c=np.abs(x).max()
            if c>.85: x=np.tanh(x/c*1.0)*.85*min(1,c)/np.tanh(1.) if c<2 else x/c*.85
        elif lf: x=tolufs(x,lf)
        else: x=limit(x*db(db_-loudmax(x)),-1.5)
        if not loop:
            q_=np.flatnonzero(np.abs(x if x.ndim==1 else x.max(1))>np.abs(x).max()*.0016); x=fade(x[:min(len(x),q_[-1]+int(.02*SR))],0,.02)
        p='/'.join(id.split('.'))+(str(i+1) if len(xs)>1 else ''); f=OUT+'sounds/'+p+'.ogg'; os.makedirs(os.path.dirname(f),exist_ok=True)
        sf.write('/tmp/_%d.wav'%os.getpid(),x,SR,subtype='PCM_24')
        os.system(f'ffmpeg -v error -y -i /tmp/_{os.getpid()}.wav -map_metadata -1 -c:a libvorbis -q:a {q} "{f}"')
        e={'name':'spacecraft:'+p}
        if vol!=1: e['volume']=vol
        if pitch: e['pitch']=pitch
        if stream: e['stream']=True
        if dist: e['attenuation_distance']=dist
        ent['sounds'].append(e if len(e)>1 else e['name'])
        INFO.append(dict(id=id,file=p,dur=round(len(x)/SR,2),loop=loop,stereo=stereo,why=why))
    if pt: ent['subtitle']='subtitles.spacecraft.'+id; PT[ent['subtitle']]=pt; EN[ent['subtitle']]=en
    REG[id]=ent
def dump(tag):
    json.dump(dict(reg=REG,pt=PT,en=EN,info=INFO,used=sorted(USED)),open(f'/home/user/work/part_{tag}.json','w'),ensure_ascii=False)
def ev(k,i=0,L=.6,pre=.012,hp=60,gap=.3,cy=False,n=None):
    """recorta o i-esimo acontecimento mais forte de uma gravacao"""
    x=k if not isinstance(k,str) else esc(k,hp); e=np.sqrt(S.fftconvolve(x**2,np.hanning(441)/220,'same').clip(0)); e2=e.copy(); pk=[]
    for _ in range(i+1):
        p=int(np.argmax(e2)); pk.append(p); e2[max(0,p-int(gap*SR)):p+int(gap*SR)]=0
    p=pk[i]; on=p
    while on>0 and e[on]>e[p]*.12 and p-on<int(.25*SR): on-=1
    a=max(0,on-int(pre*SR)); y=x[a:a+int(L*SR)]; return fade(y/np.abs(y).max(),.004,min(.12,L*.4))
def one(p,hp=30): 
    x=load(p); x=hpf(x,hp); x=x/np.abs(x).max(); on=np.flatnonzero(np.abs(x)>.02)[0]; return x[max(0,on-150):]
def lay(D,*l):
    m=Mix(D)
    for a in l:
        x=a[0]; m.add(fade(x,.0008,min(.05,len(x)/SR*.25)),*a[1:])
    return m.b
def rm(x,rt=.5,w=.3,size=.4,**k): return rev(x,rt,w,size=size,**k)
def n1(x): return x/np.abs(x).max()
def cat(*ks,hp=30): return np.concatenate([n1(esc(k,hp))*.5 for k in ks])

def hit(k,L=5,hp=25):
    """recorta a partir do estouro, sem a espera"""
    x=esc(k,hp); e=np.sqrt(S.fftconvolve(x**2,np.ones(882)/882,'same').clip(0)); on=np.flatnonzero(e>e.max()*.5)[0]; return n1(x[max(0,on-200):][:int(L*SR)])
