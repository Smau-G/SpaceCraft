import json,glob,os,sys,re,subprocess
import numpy as np, soundfile as sf
sys.path.insert(0,'/home/user/work')
OUT='/home/user/work/pack/assets/spacecraft/'
R={};pt={};en={};info=[];used=set()
for f in sorted(glob.glob('/home/user/work/part_*.json')):
    d=json.load(open(f)); R.update(d['reg']);pt.update(d['pt']);en.update(d['en']);info+=d['info'];used|=set(d['used'])
# licencas
lic=open('/home/user/src2/esc/LICENSE',encoding='utf8').read(); src=[];bad=[]
for u in sorted(used):
    if '/esc/' in u:
        k=re.match(r'(\d-\d+-[A-Z])',os.path.basename(u))[1]; m=re.search(r'\['+k+r'\.ogg\]: clip derived from (.*?) \((http\S*)\) by (.*) \[(.*?)\]',lic)
        if not m or m[4]!='CC0': bad.append((k,m and m[4]))
        else: src.append((m[1],m[3],m[2]))
print('licenca fora de CC0:',bad)
json.dump(dict(fs=sorted(set(src)),vs=sum('vsco' in u for u in used),vc=sum('vcsl' in u for u in used),cy=sorted(os.path.basename(u) for u in used if 'cybernetic' in u)),open('/home/user/work/fontes.json','w'),ensure_ascii=False)
prob=[]; L=[]
for i in info:
    x,sr=sf.read(OUT+'sounds/'+i['file']+'.ogg',always_2d=True); pk=np.abs(x).max(); r=20*np.log10(np.sqrt((x**2).mean())+1e-12); dc=abs(x.mean())
    if sr!=44100: prob.append((i['file'],'sr',sr))
    if (x.shape[1]==2)!=i['stereo']: prob.append((i['file'],'canais'))
    if pk>.995: prob.append((i['file'],'pico',round(float(pk),3)))
    if pk<.004: prob.append((i['file'],'quase mudo',round(20*np.log10(pk+1e-9))))
    if dc>.004: prob.append((i['file'],'dc',round(float(dc),4)))
    if i['loop']:
        n=2205; m=x.mean(1); e=np.concatenate([m[-n:],m[:n]]); d=np.abs(np.diff(e)); j=d[n-1]; q=np.quantile(np.abs(np.diff(m)),.999)
        a=20*np.log10((np.std(m[-22050:])+1e-9)/(np.std(m[:22050])+1e-9))
        if j>q*2.5: prob.append((i['file'],'emenda',round(float(j/q),2)))
        if abs(a)>7: prob.append((i['file'],'emenda nivel',round(float(a),1)))
    L.append((r,i['file'],i['dur']))
names={i['file'] for i in info}; disk={os.path.relpath(p,OUT+'sounds')[:-4] for p in glob.glob(OUT+'sounds/**/*.ogg',recursive=True) if '/composer/' not in p and 'uncharted' not in p}
print('orfaos',disk-names,'faltam',names-disk); print('problemas',prob); print(len(R),'eventos',len(info),'arquivos')
json.dump(dict(sorted(R.items())),open(OUT+'sounds.json','w'),indent=1,ensure_ascii=False)
json.dump(info,open('/home/user/work/info.json','w'),ensure_ascii=False)
os.makedirs('/home/user/work/pack/lang',exist_ok=True)
for n,d in (('pt_br',pt),('en_us',en)): json.dump(dict(sorted(d.items())),open(f'/home/user/work/pack/lang/{n}.sons.json','w'),indent=1,ensure_ascii=False)
want='dust_hopper:ambient hurt death jump land burrow;tube_stalker:ambient hurt death step charge drop;shade_wisp:ambient hurt death drain;rust_strider:ambient hurt death step sail_open sail_snap;canyon_ray:ambient hurt death flap;dune_maw:ambient hurt death dig emerge bite slump'
print('bichos faltando',[f'entity.{a}.{b}' for q in want.split(';') for a,bs in [q.split(':')] for b in bs.split() if f'entity.{a}.{b}' not in R])
