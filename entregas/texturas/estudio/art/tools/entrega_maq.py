"""entrega_maq.py: machine models + textures + blockstates (same properties the survival code uses) to the shared folder"""
import json,shutil,os
from px import ROOT
B='/mnt/project-files/spacecraft/entregas/sobrevivencia/recursos/assets/spacecraft/blockstates/'; D='/mnt/project-files/spacecraft/entregas/texturas/assets/spacecraft/'
ids='combustion_generator electrolyzer atmosphere_collector circuit_fabricator solar_panel fusion_generator battery_bank arc_furnace refinery ice_melter hydroponic_bay oxygen_distributor thermal_regulator suit_station vehicle_assembler fluid_tank trajectory_table'.split()
def cp(m):
    if not os.path.exists(ROOT+f'models/block/{m}.json'): return
    M=json.load(open(ROOT+f'models/block/{m}.json'))
    if m.endswith('_spin'): pass
    json.dump(M,open(D+f'models/block/{m}.json','w')); shutil.copy(ROOT+f'textures/block/{m}.png',D+f'textures/block/{m}.png')
for i in ids:
    ms=[i,i+'_on',i+'_spin']+[f'{i}_{n}' for n in range(5)]; [cp(m) for m in ms]
    item=i+'_4' if i=='battery_bank' else i; json.dump({'parent':'spacecraft:block/'+item},open(D+f'models/item/{i}.json','w')); json.dump({'parent':'spacecraft:block/'+item},open(ROOT+f'models/item/{i}.json','w'))
    t=open(B+i+'.json').read().replace('block/navigation_computer','block/trajectory_table')
    S=json.loads(t)   # the new models draw their own shaft hole: drop the old separate socket part
    if 'multipart' in S: S['multipart']=[q for q in S['multipart'] if 'shaft_socket' not in json.dumps(q['apply'])]
    for p in(D,ROOT): json.dump(S,open(p+f'blockstates/{i}.json','w'),indent=1)
    old=[f'{i}_{s}' for s in ('front','front_on','side','top','bottom','front_0','front_1','front_2','front_3','front_4')]
S2='/mnt/project-files/spacecraft/entregas/sobrevivencia/recursos/assets/spacecraft/blockstates/'
for m in 'machine_casing navigation_computer navigation_computer_on gas_pipe_arm gas_pipe_core power_cable_arm power_cable_core'.split(): cp(m)
for h in('bottom','top'):
    shutil.copy(ROOT+f'textures/block/airlock_door_{h}.png',D+f'textures/block/airlock_door_{h}.png')
for i in('gas_pipe','power_cable'):
    shutil.copy(ROOT+f'models/item/{i}.json',D+f'models/item/{i}.json'); shutil.copy(S2+i+'.json',D+f'blockstates/{i}.json')
for i in('machine_casing','navigation_computer'): json.dump({'parent':'spacecraft:block/'+i},open(D+f'models/item/{i}.json','w'))
print('ok',len(ids))
