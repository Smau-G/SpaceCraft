import json,re,hashlib
from pathlib import Path
U=Path('/mnt/project-files/universo');W=U/'mundos';G=U/'gerador'
def dump(p,o):p.write_text(json.dumps(o,ensure_ascii=False,indent=1)+'\n')
ws={p.stem:json.loads(p.read_text()) for p in W.glob('*.json')}
cr=json.loads((G/'criaturas.json').read_text())
# ---- corpos novos
N=[
dict(id="quadruped",name={"pt":"Quadrúpede","en":"Quadruped"},look="Quatro patas, tronco de barril, pescoço forte: do porco ao boi, do lobo ao urso, conforme a cabeça.",width=[0.7,2.4],height=[0.8,2.6],gravity=[0.3,1.6],media=["ground"],niches=["grazer","predator","guardian","giant"],head_mount="neck",back_mounts=["top","tail","side"],tags=["legs","tail","herd","mammal"],skins=["fur","skin","shell"],anim="Passo em X; na corrida o tronco dobra no meio e as orelhas atrasam 2 ticks.",hp=18,damage=5,speed=0.28,texture="64x64"),
dict(id="bird",name={"pt":"Passarinho","en":"Bird"},look="Corpo de ovo, duas asas dobráveis, duas pernas finas, cauda em leque.",width=[0.3,0.9],height=[0.35,1.0],gravity=[0.2,1.3],media=["air"],niches=["grazer","swarm","scavenger"],head_mount="neck",back_mounts=["tail"],tags=["wings","small","air_body"],skins=["fur","skin"],anim="Três batidas e um planeio; no chão salta com os dois pés e inclina a cabeça.",hp=5,damage=1,speed=0.3,texture="32x32"),
dict(id="squat",name={"pt":"Sapudo","en":"Squatter"},look="Corpo achatado, boca de orelha a orelha, pernas de trás dobradas, papo que infla.",width=[0.4,1.8],height=[0.3,1.2],gravity=[0.03,1.7],media=["ground","water"],niches=["grazer","ambusher","scavenger"],head_mount="flush",back_mounts=["top","side"],tags=["legs","low","mouth","tendrils"],skins=["skin","wax","translucent"],anim="Papo enche e esvazia; pulo sem aviso, com as pernas esticadas para trás.",hp=9,damage=3,speed=0.2,texture="32x32"),
dict(id="crab",name={"pt":"Lateral","en":"Sidler"},look="Casco oval, oito pernas, duas pinças de tamanhos diferentes, olhos em haste.",width=[0.5,2.4],height=[0.35,1.3],gravity=[0.03,2.0],media=["ground","water"],niches=["scavenger","guardian","predator"],head_mount="flush",back_mounts=["top"],tags=["legs","arms","armor","low"],skins=["shell","stone","metal","crystal"],anim="Só anda de lado; a pinça grande acena, a pequena leva comida à boca.",hp=16,damage=5,speed=0.24,texture="64x64"),
dict(id="snail",name={"pt":"Casa-Costas","en":"Shellback"},look="Pé largo de lesma sob uma concha em espiral, dois tentáculos moles.",width=[0.4,2.8],height=[0.5,2.6],gravity=[0.03,2.0],media=["ground"],niches=["grazer","giant","scavenger"],head_mount="flush",back_mounts=["top","side"],tags=["armor","slow","soft"],skins=["shell","crystal","glass","stone","ice"],anim="O pé ondula de trás para a frente; recolhe em 10 ticks e tampa a entrada.",hp=14,damage=1,speed=0.1,texture="64x64"),
dict(id="long_fish",name={"pt":"Peixe Comprido","en":"Longfin"},look="Corpo de torpedo, nadadeira dorsal inteira, cauda em meia-lua.",width=[0.5,2.2],height=[0.4,1.6],gravity=[0.03,2.0],media=["water"],niches=["grazer","predator"],head_mount="flush",back_mounts=["side","tail","top"],tags=["tail","mouth_ok"],skins=["skin","shell","translucent"],anim="A onda vai da cabeça à cauda; na arrancada o corpo fica reto.",hp=14,damage=5,speed=0.34,texture="64x64")]
have={b['id'] for b in cr['bodies']};cr['bodies']+=[b for b in N if b['id'] not in have]
st=cr['stats']
st.update(width_g=-0.12,height_g=0.45,hp_g=0.5,damage_g=0.35,speed_g=0.1,oxygen_insect=1.3,thick_air_flyer=1.25)
st['formula']=["size = sorteio(0,1); largura = lerp(width, size) * niche.scale * g^width_g (gravidade alta encolhe também a largura, menos que a altura)",
"altura = lerp(height, size) * niche.scale * g^(-height_g); acima de 1,3 g, no máximo max_height_high_g",
"vida = body.hp * niche.hp * (0.75 + 0.5*size) * (1 + hp_per_danger*(danger-1)) * g^hp_g",
"dano = body.damage * niche.damage * attack.damage_mul * (1 + damage_per_danger*(danger-1)) * g^damage_g, no máximo max_damage: pequeno e forte",
"velocidade = body.speed * g^(-speed_g), no máximo max_speed",
"oxigênio acima de 25%: swarm_mite, stalker e crab crescem oxygen_insect; pressão acima de 2: floater, glider, leviathan e bird crescem thick_air_flyer","g fica entre g_clamp nas contas"]
cr['rules']=[r for r in cr['rules'] if not r.startswith('Largura cresce') and not r.startswith('Num mesmo mundo')]+["Gravidade alta faz bicho menor, com mais vida e mais dano; gravidade baixa faz bicho alto, fino e frágil.","Num mesmo mundo o mesmo corpo aparece no máximo duas vezes, sempre com cabeça, dorso e pele diferentes.","As condições do mundo (condicoes.json) puxam o sorteio: cada regra diz quais corpos ficam mais comuns."]
for b in cr['bodies']:
    if b['id'] in('golem','roller','tripod'):b['gravity'][0]=.03
    if b['id']=='wisp':b['gravity'][1]=2.0
dump(G/'criaturas.json',cr)
BO={b['id']:b for b in cr['bodies']};NI=cr['niches'];H={h['id']:h for h in cr['heads']}
def h(*a):return int(hashlib.md5('|'.join(map(str,a)).encode()).hexdigest()[:12],16)
def pick(l,*a):return sorted(l,key=lambda x:h(x['id'],*a))[0]
def mean(w):
    t=w['temperature'];return (t['day']+t['night'])/2
OV={}
for l in '''k452_brick_ox 1.1 0.7 horn_crown plain
k452_anvil_pig 1.0 0.7 shield_brow plain
k452_ground_fowl 0.6 0.5 - plain
k452_barrel_pecker 0.9 0.5 long_beak plain
k452_short_wolf 1.0 0.7 split_jaw plain
k452_roll_armadillo 0.8 0.6 shield_brow plain
k452_broad_pike 1.3 0.6 split_jaw plain
k452_press_crab 1.0 0.6 shield_brow plain
k452_mound_mite 0.3 0.2 bare plain
k442_copper_tapir 1.5 1.5 trunk_face plain
k442_cart_beetle 3.0 2.0 horn_crown plain
k442_honey_climber 1.0 0.7 split_jaw plain
k442_wine_macaw 0.7 0.8 long_beak plain
k442_sheet_moth 5.0 0.8 - long_antennae
k442_bucket_frog 0.7 0.6 lure_lamp plain
k442_mud_eel 1.0 0.7 split_jaw plain
k442_shovel_ant 0.7 0.4 - long_antennae
k442_moss_shell 3.8 3.2 - back_garden
k442_tower_guard 1.8 1.1 shield_brow spine_row
k186_coal_reindeer 1.3 1.8 horn_crown plain
k186_spring_bear 1.8 1.9 shield_brow plain
k186_rose_wolf 1.0 1.0 split_jaw plain
k186_dish_owl 0.6 0.8 soft_muzzle plain
k186_trunk_marten 1.0 0.6 split_jaw plain
k186_shade_hare 0.8 1.4 - plain
k186_ice_salmon 0.8 0.5 - plain
k186_erratic 2.4 2.2 shield_brow plain
t700_prow_bison 1.8 1.5 shield_brow plain
t700_kite_hawk 2.4 0.5 - plain
t700_arrow_swift 0.5 0.4 long_beak plain
t700_lee_lizard 1.0 0.6 split_jaw plain
t700_whistle_marmot 0.6 0.7 - plain
t700_blown_seal 1.4 0.8 soft_muzzle plain
t700_thread_mite 0.3 0.2 bare plain
tee_peat_buffalo 1.8 1.6 horn_crown plain
tee_lamp_heron 0.8 1.4 long_beak plain
tee_bell_frog 0.7 0.5 lure_lamp light_sacs
tee_log_gator 1.4 0.7 split_jaw plain
tee_oar_dragonfly 2.0 0.5 - long_antennae
tee_under_eye 2.0 1.2 lure_lamp plain
k62_ridge_whale 9.0 6.0 filter_comb back_garden
k62_whisker_seal 1.3 0.9 soft_muzzle plain
k62_ice_puffin 0.5 0.6 long_beak plain
k62_keel_shark 2.0 1.2 split_jaw spine_row
k62_moss_frog 0.4 0.3 - plain
k62_tube_serpent 1.4 0.9 split_jaw plain
bugle_sparrow 0.4 0.4 long_beak plain
last_swallow 0.5 0.4 long_beak plain
red_piper 0.4 0.4 long_beak plain
seven_swallow 0.5 0.4 long_beak plain
gold_stag 1.3 1.9 horn_crown plain
shade_deer 1.2 1.6 horn_crown plain
glacier_wolf 1.0 1.1 split_jaw plain
wind_ox 1.8 1.4 horn_crown plain'''.split('\n'):
    a=l.split();OV[a[0]]=a[1:]
def build(w,line,errs):
    nome,i,body,niche,skin,beh,where=[x.strip() for x in line.split('|')]
    b=BO[body];n=NI[niche];g=w['gravity'];p=w['atmosphere']['pressure'];gc=min(2,max(.15,g))
    fly=body in('floater','glider','leviathan','bird')
    if not b['gravity'][0]<=g<=b['gravity'][1]:errs.append((w['id'],i,body,'gravidade',g))
    if niche not in b['niches']:errs.append((w['id'],i,body,'nicho',niche))
    if skin not in b['skins']:errs.append((w['id'],i,body,'pele',skin,b['skins']))
    med='air' if fly else b['media'][0]
    if '~' in where:med='water';where=where.replace('~','')
    if '^' in where:med='ceiling';where=where.replace('^','')
    if '_' in where and body=='burrower':med='sand'
    if med not in b['media']:errs.append((w['id'],i,'meio',med))
    if med=='air' and p<.05:errs.append((w['id'],i,'voa sem ar'))
    where=where.replace('_','')
    hd=[x for x in cr['heads'] if b['head_mount'] in x['mounts'] and niche in x['niches']]
    if not hd:errs.append((w['id'],i,'sem cabeça'));return None
    ov=OV.get(i)
    head=H[ov[2]] if ov and ov[2]!='-' else pick(hd,i)
    if head not in hd:errs.append((w['id'],i,'cabeça não encaixa',head['id'],[x['id'] for x in hd]))
    bk=[x for x in cr['backs'] if set(x['mounts'])&set(b['back_mounts']) and p>=x.get('min_pressure',0) and g<=x.get('max_gravity',9)]
    back=next((x for x in bk if x['id']==ov[3]),None) if ov else pick(bk,i,2)
    if back is None:errs.append((w['id'],i,'dorso não encaixa',ov[3]));return None
    pat=pick([x for x in cr['patterns'] if skin in x['skins']],i,3)
    tags=set(b['tags'])|set(head['tags'])|set(back['tags'])
    at=[x for x in cr['attacks'] if med in x['media'] and set(x['needs_any'])&tags and x['id']!='flash']
    bv=pick([x for x in cr['behaviors'] if niche in x['niches'] and (not x['needs_any'] or set(x['needs_any'])&tags)],i,5)
    if n['temper']!='pacífico' and not at:errs.append((w['id'],i,'bravo sem ataque',body,niche,head['id'],back['id']))
    a=pick(at,i,4) if at else None
    t=(h(i,'t')%1000)/1000
    wd=(b['width'][0]+(b['width'][1]-b['width'][0])*t)*n['scale']*gc**st['width_g'];hh=(b['height'][0]+(b['height'][1]-b['height'][0])*t)*n['scale']*gc**-st['height_g']
    if g>1.3:hh=min(hh,2)
    if p>=2 and fly:wd*=1.25;hh*=1.25
    dg=max(0,w['tier']-2)
    hp=max(2,round(b['hp']*n['hp']*(.75+.5*t)*(1+.18*dg)*gc**st['hp_g']));dmg=round(min(20,b['damage']*n['damage']*(a or {}).get('damage_mul',0)*(1+.15*dg)*gc**st['damage_g']))
    if ov:wd,hh=float(ov[0]),float(ov[1])
    drops=[]
    for d in cr['drops']['by_skin']:
        if d['skin']==skin:drops.append(dict(item=d['id'],count=d['count'],chance=d['chance']))
    for d in cr['drops']['by_tag']:
        if set(d['from_tags'])&tags:drops.append(dict(item=d['id'],count=d['count'],chance=d['chance']))
    sk={'fur':'pelo','skin':'couro','shell':'casca','stone':'pedra','metal':'metal','wax':'cera','crystal':'cristal','ice':'gelo','glass':'vidro','translucent':'pele transparente'}[skin]
    gr=n['group']
    return dict(id=i,name=nome,look=f"{b['look']} Pele de {sk}, {pat['name'].lower()}; {head['name'].lower()}"+('' if back['id']=='plain' else f", {back['name'].lower()}")+'.',size=[round(wd,1),round(hh,1)],hp=hp,damage=0 if n['temper']=='pacífico' else dmg,temper=n['temper'],behavior=beh,spawn=f"{where}, {gr[0]} a {gr[1]}" if gr[0]!=gr[1] else f"{where}, 1",drops=drops,anim=b['anim'],
        build=dict(body=body,niche=niche,medium=med,head=head['id'],back=back['id'],skin=skin,pattern=pat['id'],behavior=bv['id'],attack=(a or {}).get('id'),main_tint={'predator':'accent','guardian':'accent','ambusher':'ground'}.get(niche,'plant')))
