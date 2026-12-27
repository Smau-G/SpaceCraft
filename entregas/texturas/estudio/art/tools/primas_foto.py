"""one small living scene per cousin: turf, cliff in the world's stone, a tree, plants, vanilla grass/oak/stone beside -> /tmp/pr.jpg"""
from plantas import *
import subprocess
p='/home/user/art/registry.json'; R=json.load(open(p)); have={b['id'] for b in R['blocks']}; n=0
ids=[]; 
for w in COUS: ids+=out3(w)
reg=out_p(); add=[]
for k in ids: add.append(dict(id=k,type='pillar') if k in LG else dict(id=k,type='block',solid=False,render='cutout') if k in LV else dict(id=k,type='block'))
for k,kind,o,ns in reg:
    for a in ([k,k+'_end'] if o.get('end') else [k]): add.append(dict(id=a,type='cross',light=o.get('light',0),render='cutout'))
    if o.get('stages'): json.dump({'variants':{'':{'model':'spacecraft:block/'+k}}},open(ROOT+f'blockstates/{k}.json','w'))
for a in add:
    if a['id'] not in have: R['blocks'].append(a); n+=1
json.dump(R,open(p,'w'),indent=1); print('novos',n)
if n: print(subprocess.run(['bash','restart.sh'],capture_output=True,text=True).stdout[-300:])
S=lambda b:'spacecraft:'+b
SC=dict(
 kepler_452b=('k452_olive_turf','k452_loam','k452_old_granite',['k452_iron_loam','k452_shell_sand'],'k452_barrel_log','k452_table_leaves',['k452_cushion_bush','k452_heavy_wheat','k452_creeper_lily','k452_prop_fern']),
 kepler_442b=('k442_leaf_litter','k442_root_soil','k442_limestone',['k442_glow_moss','k442_marsh_mud'],'k442_copper_log','k442_copper_leaves',['k442_lamp_fungus','k442_bucket_flower','k442_red_cane','k442_honey_vine']),
 kepler_186f=('k186_needle_floor','k186_dark_shale','k186_dark_shale',['k186_rose_snow_block','k186_glacier_ice','k186_mineral_crust'],'k186_black_log','k186_black_needles',['k186_ember_berry','k186_snow_root','k186_spring_mat']),
 toi_700d=('t700_bent_grass','t700_silt','t700_wind_stone',['t700_noon_sand','t700_blown_ice'],'t700_anchor_log','t700_flag_leaves',['t700_spinner','t700_whistle_reed','t700_drag_wheat']),
 teegarden_b=('tee_black_peat','tee_root_mat','tee_dark_tuff',['tee_thin_ice','tee_root_mat'],'tee_arch_log','tee_lantern_leaves',['tee_peat_rice','tee_ember_lily','tee_light_fruit']),
 kepler_62f=('k62_sea_moss','k62_pillow_basalt','k62_pillow_basalt',['k62_black_sand','k62_sea_floor','k62_berg_ice'],None,None,['k62_island_moss','k62_vent_coral','k62_giant_kelp']))
X=16000; Z=600; sh=[]
for wi,w in enumerate(sys.argv[1:] or COUS):
    tf,di,st,ex,lg,lv,pl=SC[w]; x0=X+wi*48; c=[f'fill {x0-14} -61 {Z-6} {x0+16} -46 {Z+18} air',f'fill {x0-14} -61 {Z-6} {x0+16} -61 {Z+18} {S(tf)}']
    c+=[f'fill {x0-14} -60 {Z+11} {x0+16} -57 {Z+18} {S(st)}',f'fill {x0-14} -56 {Z+12} {x0+16} -56 {Z+18} {S(di)}',f'fill {x0-14} -55 {Z+12} {x0+16} -55 {Z+18} {S(tf)}',f'fill {x0-6} -60 {Z+10} {x0-1} -59 {Z+10} {S(st)}']
    for i,e in enumerate(ex): c.append(f'fill {x0-9+i*4} -61 {Z-1+i} {x0-6+i*4} -61 {Z+2+i} {S(e)}'); c.append(f'fill {x0+8+i*2} -60 {Z+9} {x0+9+i*2} {-58} {Z+10} {S(e)}')
    if lg:
        tx,tz=x0+4,Z+6; c+=[f'fill {tx-3} -55 {tz-3} {tx+3} -54 {tz+3} {S(lv)}',f'fill {tx-2} -53 {tz-2} {tx+2} -53 {tz+2} {S(lv)}',f'fill {tx} -60 {tz} {tx+(w=="kepler_452b")} -54 {tz+(w=="kepler_452b")} {S(lg)}',f'setblock {tx-3} -60 {tz-1} {S(lg)}',f'setblock {tx-4} -60 {tz-1} {S(lg)}']
        for a,b in((-3,-3),(3,-3),(-3,3),(3,3)): c.append(f'fill {tx+a} -55 {tz+b} {tx+a} -54 {tz+b} air')
    for i,q in enumerate(pl):
        for dx,dz in((0,0),(1,1),(-1,2)):
            if q=='tee_ember_lily' and dx: continue
            a,b=x0-5+i*3+dx,Z+3+dz
            if q in('k442_honey_vine','tee_light_fruit'): a,b=x0+3+dx,Z+4+dx; c.append(f'setblock {a} -56 {b} {S(q+("_end" if "vine" in q else ""))}'); 
            elif q=='k62_giant_kelp': c+=[f'fill {a} -60 {b} {a} -58 {b} {S(q)}',f'setblock {a} -57 {b} {S(q+"_end")}']
            else: c.append(f'setblock {a} -60 {b} {S(q)}')
    c+=[f'fill {x0+11} -61 {Z+1} {x0+13} -61 {Z+4} grass_block',f'setblock {x0+12} -60 {Z+3} short_grass',f'setblock {x0+13} -60 {Z+3} oak_log',f'setblock {x0+13} -59 {Z+3} oak_leaves',f'setblock {x0+11} -60 {Z+4} stone']
    sh+=[dict(name='w0',commands=[f'tp @a {x0} -50 {Z}'],pos=[x0,-52,Z],look=[x0+4,-59,Z+4],fov=70,wait=50),dict(name='p_'+w,commands=c,pos=[x0+1,-57.2,Z-5],look=[x0+1.6,-57.9,Z+8],fov=84,wait=80)]
json.dump({'commands':['effect clear @a','gamerule randomTickSpeed 0','time set 4000'],'shots':sh},open('/tmp/pr.json','w'))
print(subprocess.run(['python3','shoot.py','/tmp/pr.json'],capture_output=True,text=True).stdout[:9])
subprocess.run('cd ../shots; montage '+' '.join(f'p_{w}.png' for w in (sys.argv[1:] or COUS))+' -tile 2x -geometry 960x540+3+3 -quality 90 /tmp/pr.jpg',shell=True); out_p()
