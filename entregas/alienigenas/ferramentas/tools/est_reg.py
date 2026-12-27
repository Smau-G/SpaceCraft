import json,shutil,os
A='/home/user/art/'; R=A+'resources/assets/spacecraft/'
r=json.load(open(A+'registry.json')); have={b['id'] for b in r['blocks']}
for s in 'abc':
    for k in ('regolith','rock','ilmenite','sand','mrock','cobalt'):
        id=f'zz_{s}_{k}'
        if id not in have: r['blocks'].append({'id':id})
        vs=[]
        for o in range(4):
            n=f'{id}_{o}'; shutil.copy(f'/tmp/est/{s}_{k}_{o}.png',R+f'textures/block/{n}.png')
            json.dump({'parent':'minecraft:block/cube_all','textures':{'all':'spacecraft:block/'+n}},open(R+f'models/block/{n}.json','w'))
            vs.append({'model':'spacecraft:block/'+n})
        json.dump({'variants':{'':vs}},open(R+f'blockstates/{id}.json','w'))
        json.dump({'parent':f'spacecraft:block/{id}_0'},open(R+f'models/item/{id}.json','w'))
json.dump(r,open(A+'registry.json','w'),indent=1)
