"""Banco de amostras do compositor: poucas notas de cada instrumento real, afinadas, mono, com laco sem emenda."""
from reg import *
from inst import I
O=OUT+'sounds/composer/'; shutil.rmtree(O,ignore_errors=True); RAW='/home/user/work/comp/raw/'; shutil.rmtree(RAW,ignore_errors=True); os.makedirs(RAW)
man={}
def pick(k,lo,hi,step):
    z=sorted({a for a,_ in I(k).z if lo<=a<=hi}); o=[]
    for a in z:
        if not o or a-o[-1]>=step: o.append(a)
    return o
def write(name,m,x,loop):
    p=f'{O}{name}/{m}.ogg'; os.makedirs(os.path.dirname(p),exist_ok=True); x=np.clip(x,-.95,.95); sf.write('/tmp/b.wav',x,SR,subtype='PCM_24'); os.system(f'ffmpeg -v error -y -i /tmp/b.wav -map_metadata -1 -c:a libvorbis -q:a 4 "{p}"')
    y,_=sf.read(p,dtype='int16'); (y if y.ndim==1 else y[:,0]).tofile(f'{RAW}{name}_{m}.pcm'); man.setdefault(name,{'notes':[]})['notes'].append([m,loop[0],loop[1]]) 
def sus(name,k,lo,hi,step,L=5.5,g=-20):
    for m in pick(k,lo,hi,step):
        x=I(k).note(m,L+2.2,1,.01).mean(1); x=peq(x,260,-1.5,1); a=int(1.6*SR); b=int((L+1.)*SR); cf=int(.9*SR)
        b=min(b,len(x)-10); y=x[:b].copy(); w=np.linspace(0,np.pi/2,cf); y[b-cf:b]=x[b-cf:b]*np.cos(w)+x[a-cf:a]*np.sin(w) # fim casa com o ponto a
        y=y*db(g)/rms(y[a:b]); y=y/max(1,np.abs(y).max()/.93); write(name,m,y,(a,b))
def plk(name,k,lo,hi,step,L=6.,pk=.8):
    for m in pick(k,lo,hi,step):
        x=I(k).note(m,L,1,.05).mean(1); x=x[:int(L*SR)]; x=fade(x,.001,min(1.6,len(x)/SR*.4)); q=np.flatnonzero(np.abs(x)>np.abs(x).max()*.003)[-1]; x=x[:q+1]; write(name,m,x/np.abs(x).max()*pk,(-1,-1))
sus('cello','cello',36,72,5);sus('viola','viola',52,81,5);sus('violin','violin',57,86,5);sus('bass','bass',30,50,5);sus('horn','horn',40,60,5);sus('flute','flute',60,90,5);sus('clarinet','clar',50,82,5);sus('organ','organ',40,88,7);sus('bowed_vibes','vibow',57,88,5);sus('psaltery','psalt',70,90,5)
I('kalimba').z=[q for q in I('kalimba').z if q[0] not in (73,83,85)]
plk('piano','piano',28,96,5,8.);plk('harp','harp',35,92,6,5.);plk('strum','strum',50,78,5,5.);plk('chime','chime',60,92,6,5.);plk('kalimba','kalimba',30,100,4,3.);plk('pizz','bpizz',28,55,5,2.5)
write('drum',36,n1(lpf(one(VS+'Percussion/BDrumNewhit_v3_rr1_Sum.wav'),700))[:int(1.6*SR)]*.85,(-1,-1))
D=11
def bed(name,m,x,g): x=setrms(x,g); write(name,m,np.concatenate([x,x[:int(.0*SR)]]),(0,len(x)))
bed('bed_wind',60,cfilt(tex(cat('3-117504-A','3-117504-B','5-179496-A',hp=60),D,5,2.4,.85,False),240,3000),-22)
bed('bed_deep',60,cfilt(tex(speed(one(VC+'Idiophones/Struck Idiophones/Gong 1/gong_scrape_mf.wav'),.35),D,1,2.4,.9,False),30,420),-20)
bed('bed_ice',60,cfilt(tex(cat('5-263491-A','2-73260-A',hp=300),D,2,.3,.2,False),700,7000),-26)
bed('bed_fire',60,cfilt(tex(cat('4-181563-A','5-189212-A',hp=100),D,3,.8,.3,False),80,5000),-23)
bed('bed_sea',60,cfilt(tex(cat('5-208810-A','4-182613-A',hp=80),D,4,2.,.6,False),90,2600),-22)
json.dump({k:v['notes'] for k,v in sorted(man.items())},open(O+'bank.json','w')); shutil.copyfile(O+'bank.json','comp/bank.json')
json.dump(dict(reg={},pt={},en={},info=[],used=sorted(USED)),open('part_zbank.json','w')); print({k:[n[0] for n in v['notes']] for k,v in man.items()})
