import json,sys
for n in sys.argv[1:]:
    w=json.load(open(n+'.json'));t=w.get('terrain',{})
    print('=====',w['id'],'g',w['gravity'],'R',w.get('orbit',{}).get('body_radius_u'),'base',t.get('base_y'),'amp',t.get('amplitude'),'sky',w.get('sky',{}).get('horizon'));print(t.get('recipe'),'| CAV',t.get('caves'))
    for b in w['biomes']:print(' B',b['id'],b['share'],b['surface'],'/',b['under'],b.get('water_y'),b['features'],b.get('note',''))
    for b in w['blocks']:print(' K',b['id'],b['kind'],b['colors'],(b.get('where') or b.get('look') or b.get('texture') or '')[:90])
    print(' O',[(o.get('block'),o.get('y'),o.get('host')) for o in w['ores']])
