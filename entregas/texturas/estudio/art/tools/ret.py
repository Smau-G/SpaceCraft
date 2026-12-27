from mundo2 import *
import subprocess
out('mars'); out('venus'); p='/home/user/art/registry.json'; R=json.load(open(p)); have={b['id'] for b in R['blocks']}; new=[k for k in('polished_venus_rock','polished_venus_tessera_rock','mars_buried_ice') if k not in have]
if new: R['blocks']+=[dict(id=k,type='block') for k in new]; json.dump(R,open(p,'w'),indent=1); subprocess.run(['bash','restart.sh'],stdout=subprocess.DEVNULL)
c=['fill 23990 -61 595 24020 -46 612 air','fill 23990 -61 595 24020 -61 612 stone']
for i,k in enumerate(('polished_venus_rock','polished_venus_tessera_rock','venus_cracked_rock','mars_buried_ice')): c.append(f'fill {23994+i*5} -60 604 {23998+i*5} -55 604 spacecraft:{k}')
json.dump({'commands':[],'shots':[dict(name='w0',commands=['tp @a 24004 -50 600'],pos=[24004,-52,600],look=[24004,-58,604],fov=70,wait=50),dict(name='ret',commands=c,pos=[24004.5,-57,595],look=[24004.5,-57.2,604],fov=70,wait=70)]},open('/tmp/r.json','w')); print(subprocess.run(['python3','shoot.py','/tmp/r.json'],capture_output=True,text=True).stdout[:9])
