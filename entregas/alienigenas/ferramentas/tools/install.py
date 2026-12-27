"""install.py MOD_DIR : copies shapes and textures of the aliens and writes eggs, names, tags, loot and trades"""
import json,os,shutil,sys
D=sys.argv[1]+'/src/main/resources/'; A=D+'assets/spacecraft/'; R='/home/user/art/resources/assets/spacecraft/'; S=D+'data/spacecraft/'
def w(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=1,ensure_ascii=False)
N=json.load(open(os.path.dirname(os.path.abspath(__file__))+'/nomes.json'))
os.makedirs(A+'alien_models',exist_ok=True); os.makedirs(A+'textures/entity',exist_ok=True)
ids=list(N['kinds'])
for i in ids+['tarv_pod','drenn_harpoon','sarn_arrow']:
    shutil.copy(R+f'art_models/{i}.json',A+'alien_models/')
    for g in ('','_glow'):
        if os.path.exists(R+f'textures/entity/{i}{g}.png'): shutil.copy(R+f'textures/entity/{i}{g}.png',A+'textures/entity/')
for i in ('tone_bolt','tarv_mothership','tarv_mothership_glow'): shutil.copy(R+f'textures/entity/{i}.png',A+'textures/entity/')
pt,en={},{}
for i in ids:
    w(A+f'models/item/{i}_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
    p,e=N['kinds'][i][:2]; k=f'entity.spacecraft.{i}'; pt[k]=p; en[k]=e; pt[f'item.spacecraft.{i}_spawn_egg']='Ovo de '+p; en[f'item.spacecraft.{i}_spawn_egg']=e+' Spawn Egg'
    drops=N['kinds'][i][2]; pools=[]
    for d in drops:
        it,a,b,c=d; e_={'type':'minecraft:item','name':it if ':' in it else 'spacecraft:'+it,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':a,'max':b}},{'function':'minecraft:enchanted_count_increase','enchantment':'minecraft:looting','count':{'type':'minecraft:uniform','min':0,'max':1}}]}
        pools.append({'rolls':1,'entries':[e_],'conditions':[{'condition':'minecraft:killed_by_player'}]+([{'condition':'minecraft:random_chance','chance':c}] if c<1 else [])})
    w(S+f'loot_table/entities/{i}.json',{'type':'minecraft:entity','pools':pools})
for i,drops in N.get('duels',{}).items():
    w(S+f'loot_table/duels/{i}.json',{'type':'minecraft:empty','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':a,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':b,'max':c}}]}],**({'conditions':[{'condition':'minecraft:random_chance','chance':d}]} if d<1 else {})} for a,b,c,d in drops]})
bolm=['spacecraft:'+i for i in ids if i.startswith('bolm')]
f=D+'data/minecraft/tags/entity_type/can_breathe_under_water.json'; j=json.load(open(f)) if os.path.exists(f) else {'values':[]}
j['values']+=[i for i in bolm if i not in j['values']]; w(f,j)
for k,(p,e) in N['text'].items(): pt[k]=p; en[k]=e
for l,o in (('pt_br',pt),('en_us',en)):
    f=A+f'lang/{l}.json'; j=json.load(open(f)); j.update(o); w(f,j)
json.dump(pt,open('/tmp/bp/pt.json','w'),ensure_ascii=False,indent=1); json.dump(en,open('/tmp/bp/en.json','w'),ensure_ascii=False,indent=1)
for k,t in N['trades'].items(): w(S+f'alien_trades/{k}.json',t)
for k,t in N['tags'].items(): w(S+f'tags/{k}.json',{'replace':False,'values':t})
for f,ns in ((S+'tags/entity_type/vacuum_native.json',ids),(D+'data/minecraft/tags/entity_type/freeze_immune_entity_types.json',ids)):
    j=json.load(open(f)) if os.path.exists(f) else {'values':[]}
    for i in ns:
        if 'spacecraft:'+i not in j['values']: j['values'].append('spacecraft:'+i)
    w(f,j)
print(len(ids),'tipos')
