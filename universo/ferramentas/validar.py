"""Confere o universo inteiro. Uso: python3 validar.py   (sai com erro se algo estiver quebrado)"""
import json,re,sys
from pathlib import Path
U=Path(__file__).resolve().parent.parent
CAT=U.parent/'spacecraft/entregas/sobrevivencia/CATALOGO.md'
J=lambda p:json.loads((U/p).read_text())
err=[]
def bad(*a):err.append(' '.join(map(str,a)))
W={p.stem:json.loads(p.read_text()) for p in sorted((U/'mundos').glob('*.json'))}
items={i['id']:i for i in J('itens.json')['items']}
if len(items)!=len(J('itens.json')['items']):bad('id de item repetido')
veh=J('veiculos.json')['vehicles'];rec=J('receitas.json')['recipes'];S=J('sistemas.json')['systems'];rar=J('gerador/raros.json');cri=J('gerador/criaturas.json')
tags={i['tag'] for i in items.values() if 'tag' in i}
# --- peças do catálogo, com o nível em que ficam possíveis
c=CAT.read_text();part={}
ms=re.search(r'## Metais(.*?)## Peças',c,re.S)[1]
base={'aluminum':0,'steel':0,'titanium':2,'cobalt':3,'tungsten':3,'chromium':3,'nickel':3,'platinum':4,'iridium':4}
for m,t in base.items():
    if m not in ms:bad('metal sumiu do catálogo',m)
    for s in('ingot','plate','dust'):part[f'{m}_{s}']=t
for a in('iron_plate','copper_plate','gold_plate'):part[a]=0
for a,t in{'aerospace_alloy':2,'superalloy':3,'iridium_alloy':4}.items():
    for s in('ingot','plate'):part[f'{a}_{s}']=t
for n,l in re.findall(r'^(\d)\. [^:\n]+: (.*)$',c,re.M):
    for a in re.findall(r'`(\w+)`',l):part[a]=0 if n=='1' else int(n)
for a in re.findall(r'^\| `(\w+)`',c,re.M):part.setdefault(a,0)
for a in re.findall(r'`(\w+)`',re.search(r'## Traje(.*?)## Fluidos',c,re.S)[1]):part.setdefault(a,1)
known=set(part)|set(items)
# --- Create é obrigatório: aceita qualquer peça dele que se consiga fabricar
CR=set(J('ferramentas/create-ids.json')['ids'])
made_by_create=lambda i:i.startswith('create:') and i[7:] in CR
ok=lambda i:i.startswith('minecraft:') or made_by_create(i) or i.replace('spacecraft:','') in known
# --- mundos
seen={}
REQ={'blocks':{'id','name','kind','colors','look','hardness'},'ores':{'block','drops','host','y','vein','per_chunk','tool'}}
for n,w in W.items():
    if w['id']!=n:bad(n,'id diferente do arquivo')
    if not .03<=w['gravity']<=2:bad(n,'gravidade',w['gravity'])
    b={x['id'] for x in w.get('blocks',[])}
    for k,r in REQ.items():
        for x in w.get(k,[]):
            if r-x.keys():bad(n,k,x.get('id',x.get('block')),'falta',r-x.keys())
    for x in w.get('blocks',[])+w.get('creatures',[])+w.get('plants',[])+w['structures']:
        if x['id'] in seen:bad('id repetido',x['id'],n,seen[x['id']])
        seen[x['id']]=n
        for h in x.get('colors',[]):
            if not re.fullmatch('#[0-9A-Fa-f]{6}',h):bad(n,x['id'],'cor',h)
    for o in w['ores']:
        if not ok(o['drops']):bad(n,'minério solta',o['drops'])
        if o['host'] not in b and 'method' not in o and ':' not in o['host']:bad(n,'host',o['host'])
        if isinstance(o['y'],list) and not -64<=o['y'][0]<o['y'][1]<=320:bad(n,o['block'],'altura',o['y'])
    if w.get('biomes') and abs(sum(x['share'] for x in w['biomes'])-1)>1e-6:bad(n,'biomas não somam 1')
    for x in w.get('creatures',[]):
        for d in x['drops']:
            if not ok(d['item']):bad(n,x['id'],'solta',d['item'])
    for x in w['structures']:
        for l in x['loot']:
            if not ok(l):bad(n,x['id'],'guarda',l)
    for h in w.get('hazards',[]):
        if not h.get('warning') or not h.get('counter'):bad(n,h['id'],'sem aviso ou saída')
    if 'terrain' in w and not(-64<=w['terrain']['y'][0]<w['terrain']['y'][1]<=320):bad(n,'altura do mundo')
    r=w['orbit']['body_radius_u']
    if w['kind'] in('planet','moon','dwarf','dwarf_planet') and r and not 20<=r<=320:bad(n,'raio',r)
    if w['orbit']['radius_u']+r>190000:bad(n,'órbita longe demais')
    d=w['disc'];home=W[d.get('world',n)]
    if d['item'] not in items:bad(n,'disco sem item')
    if d['structure'] not in [x['id'] for x in home['structures']]:bad(n,'disco sem lugar')
    p=W.get(w['parent'])
    if p and w['kind']=='moon' and w['orbit']['radius_u']<=p['orbit']['body_radius_u']+r:bad(n,'lua dentro do planeta')
# --- povos: todo lugar citado existe, no bioma certo, e todo lugar de povo tem dono
PV=J('gerador/povos.json');place={x['id']:(n,x) for n,w in W.items() for x in w['structures']}
for q in PV['fixed']:
    if q['home'] and q['home'] not in W:bad('povo',q['id'],'mundo natal',q['home'])
    for i in q['places']:
        if i not in place:bad('povo',q['id'],'sem lugar',i)
owned={i for q in PV['fixed'] for i in q['places']}
for i,(n,x) in place.items():
    if x.get('biome') and x['biome'] not in [b['id'] for b in W[n]['biomes']]:bad(n,i,'bioma',x['biome'])
    if i.split('_')[0] in {q['id'] for q in PV['fixed']} and i not in owned:bad('lugar sem povo',i)
for v in PV['generated']['visitors']:
    if v['id'] not in {q['id'] for q in PV['fixed']}:bad('visitante desconhecido',v['id'])
for i in PV['generated']['wants']:
    if not ok(i):bad('povo gerado quer',i)
# --- órbita de espera livre de luas
for n,w in W.items():
    a=w['orbit'].get('parking_u')
    for m in W.values():
        if a and m['parent']==n and m['kind']=='moon' and abs(m['orbit']['radius_u']-a)<m['orbit']['body_radius_u']+20:bad(n,'órbita de espera bate em',m['id'])
if len({w['disc']['item'] for w in W.values()})!=len(W):bad('disco repetido')
for s in S:
    for w in s['worlds']:
        if w not in W:bad(s['id'],'mundo sem ficha',w)
listed={w for s in S for w in s['worlds']}|{'sun'}
for w in W:
    if w not in listed:bad('mundo fora dos sistemas',w)
# --- primas da Terra: dá para recomeçar a vida nelas
need={'minecraft:coal','minecraft:raw_iron','minecraft:raw_copper','minecraft:raw_gold','minecraft:redstone','minecraft:lapis_lazuli','minecraft:diamond','create:raw_zinc','raw_bauxite'}
for x in J('sistemas.json')['earth_cousins']['order']:
    n=x['world'];w=W.get(n)
    if not w:bad('prima sem ficha',n);continue
    miss=need-{o['drops'] for o in w['ores']}
    if miss:bad(n,'prima sem minério',sorted(miss))
    if not w['atmosphere']['breathable']:bad(n,'prima sem ar')
    if not any(b['id'].endswith('_log') for b in w['blocks']):bad(n,'prima sem madeira')
    if not any('meat' in d['item'] or 'food' in str(items.get(d['item'],{}).get('use','')) or d['item'].startswith('minecraft:') for m in w['creatures'] for d in m['drops']):bad(n,'prima sem comida')
rules=J('gerador/condicoes.json')
gone=set(rules['earth_match']['guaranteed_ores'])-{o['id'] for o in rar['common_ores']}
if gone:bad('prima gerada: minério sem cadastro',gone)
# --- dá para fabricar? sobe nível a nível, só com o que já se alcança
got=set();made=set();log=[]
yields=lambda w:{o['drops'] for o in w['ores']}|{d['item'] for x in w.get('creatures',[]) for d in x['drops']}|{l for x in w['structures'] for l in x['loot']}|({w['rare']['item']} if 'rare' in w else set())|{f['bucket'] for f in w.get('fluids',[]) if f.get('bucket')}
genr={o['drops'] for o in rar['common_ores']}|{x['id'] for x in rar['rares'] if x['id']!='strange_matter'}|{x['id'] for k in('by_skin','by_tag') for x in cri['drops'][k]}
def has(x,t):
    if 'tag' in x:return any(items[i].get('tag')==x['tag'].split(':')[1] for i in got if i in items)
    i=x['item'].replace('spacecraft:','')
    return i.startswith('minecraft:') or made_by_create(i) or i in got or i in made or (i in part and part[i]<=t)
for t in range(0,8):
    got|={i for w in W.values() if w['tier']<t or w['tier']==0 for i in yields(w)}
    if t==6:got|=genr
    if t==7:got|={'strange_matter'}
    todo=[(r['result'],r['items'],None,1) for r in rec if r['tier']==t]+[(v['id'],[x for s in v['recipe']['stages'] for x in s['items']],v.get('gives'),0) for v in veh if v['tier']==t]
    while todo:
        done=[q for q in todo if all(has(x,t) for x in q[1])]
        if not done:break
        for q in done:made.add(q[0]);made.update([q[2]] if q[2] else []);todo.remove(q)
        log.append(f'nível {t}: '+', '.join(q[0] for q in done))
    for n,it,_,_ in todo:bad(f'nível {t}: não dá para fabricar',n,'falta',[x.get('item',x.get('tag')) for x in it if not has(x,t)])
for v in veh:
    for s in v['recipe']['stages']:
        for x in s['items']:
            if 'item' in x and not ok(x['item']) and x['item'][11:] not in {q['id'] for q in veh}:bad(v['id'],'peça desconhecida',x['item'])
            if 'tag' in x and x['tag'].split(':')[1] not in tags:bad(v['id'],'tag',x['tag'])
parts=lambda q:[x.get('item','') for s in q['recipe']['stages'] for x in s['items']] if 'recipe' in q else [x.get('item','') for x in q['items']]
with_create=[q for q in veh+rec if any(i.startswith('create:') for i in parts(q))]
print('\n'.join(log));print(f'{len(with_create)} de {len(veh+rec)} receitas daqui usam peça do Create');print(f'{len(W)} mundos, {len(S)} sistemas, {len(items)} itens, {len(veh)} veículos, {len(rec)} receitas')
print('\n'.join('ERRO '+e for e in err) or 'TUDO CERTO');sys.exit(bool(err))
