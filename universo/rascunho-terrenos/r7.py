exec(open('/tmp/b/r5.py').read())
Z=[-300,2000]
R=lambda id,when,life,fauna=None,flora=None:dict(id=id,when=when,life=life,fauna=fauna or {},flora=flora or {})
rules=[
R('heavy',{'gravity':[1.15,9]},'Gravidade alta: os bichos são baixos, largos e muito fortes. Pouca coisa voa, e as plantas crescem para os lados.',{'plated_crawler':3,'roller':2.5,'crab':2.5,'quadruped':2,'snail':2,'burrower':1.5,'bird':.4,'strider':.2,'glider':.5},{'cushion':3,'barrel_tree':3,'mat':2,'tall_tree':.2,'balloon_plant':.4}),
R('light',{'gravity':[0,0.4]},'Gravidade baixa: pernas longas, saltos enormes, corpos altos e frágeis. As plantas sobem sem precisar de tronco grosso.',{'hopper':3,'strider':3,'tripod':2.5,'floater':1.5},{'tall_tree':3,'frond':2.5,'crystal_tree':2,'barrel_tree':.3}),
R('vacuum',{'pressure':[0,0.03]},'Sem ar: nada voa e nada canta. Pele de casca, pedra ou cristal, e tudo se fala por tremor no chão.',{'swarm_mite':2,'golem':2,'snail':2,'crab':1.5,'wisp':2},{'crystal_tree':3,'crust':3}),
R('thin',{'pressure':[0.03,0.5]},'Ar fino: asas muito largas ou nenhuma, e papos grandes para guardar ar.',{'glider':2,'hopper':1.5,'bird':.6},{'mat':2,'cushion':2}),
R('thick',{'pressure':[2,20]},'Ar pesado: voar é quase nadar. Bichos grandes flutuam sem esforço.',{'floater':3,'glider':2.5,'leviathan':3,'bird':1.5},{'balloon_plant':3,'fan':2}),
R('crushing',{'pressure':[20,999]},'Ar esmagador: só corpo chato, sem espaço vazio por dentro, aguenta.',{'plated_crawler':3,'snail':2,'burrower':2,'crab':2,'floater':.3},{'crust':3,'crystal_tree':1.5}),
R('oxygen_rich',{'o2':[24,100]},'Muito oxigênio: insetos e caranguejos crescem muito, e o fogo se espalha depressa.',{'swarm_mite':2.5,'stalker':2,'crab':2},{'tall_tree':1.5}),
R('scorched',{'day':[100,2000]},'Calor de derreter: vida mineral, que se mexe devagar e bebe calor.',{'golem':2,'snail':1.5,'burrower':2,'roller':1.5},{'crust':3,'crystal_tree':2}),
R('frozen',{'day':[-300,-60]},'Frio sem fim: corpos redondos, gelo na pele, movimento só quando vale a pena.',{'golem':2,'wisp':1.5,'crab':1.5},{'crystal_tree':2.5,'crust':2}),
R('cold',{'day':[-60,8]},'Frio: pelo grosso, orelhas pequenas, bandos apertados.',{'quadruped':2.5,'hopper':1.5},{'needle_tree':3,'cushion':2,'mat':1.5}),
R('mild',{'day':[8,45],'pressure':[0.5,3]},'Clima manso: há lugar para tudo, e a disputa é entre os bichos, não com o tempo.',{'quadruped':2,'bird':2,'squat':2,'long_fish':1.5},{'broad_tree':3,'grass':3,'vine':2,'flower':2}),
R('swing',{'swing':[150,999]},'Dia e noite extremos: quase tudo se enterra, se fecha ou anda junto com a sombra.',{'burrower':3,'roller':2,'snail':2,'stalker':1.5},{'crust':1.5,'closing_flower':3}),
R('radiation',{'radiation':[2,3]},'Radiação forte: cascas grossas e escuras, e feridas que fecham rápido.',{'plated_crawler':2,'crab':2,'roller':1.5},{'crust':2}),
R('windy',{'wind':[0.6,1]},'Vento forte: tudo é baixo, fincado, ou deixa o vento levar de propósito.',{'roller':2.5,'glider':2,'crab':2},{'cushion':2,'mat':2,'frond':1.5,'tall_tree':.4}),
R('dim_star',{'star':['red_dwarf','brown','pulsar','neutron','black_hole','red_giant']},'Luz fraca e vermelha: folhas escuras para beber cada raio, olhos grandes, muita luz própria.',{'stalker':1.5,'wisp':1.5},{'glow_fungus':3,'lantern':3}),
R('blue_star',{'star':['blue_star','white_star']},'Luz azul forte: folhas claras que refletem, bichos que evitam o meio-dia.',{'burrower':1.5},{'pale_tree':3}),
R('sea',{'sea':True},'Tem mar: metade da vida está embaixo dele.',{'shoal_fish':3,'long_fish':3,'leviathan':1.5,'squat':1.5},{'kelp':4,'coral':3}),
R('still',{'wind':[0,0.06],'pressure':[0.3,999]},'Ar parado: teias, fios e esporos ficam onde caem; som viaja longe.',{'floater':2,'stalker':2},{'glow_fungus':2,'fan':1.5})]
gases={"vacuum":{},"trace":{"Na":[30,60],"O":[10,30],"He":[10,30]},"thin_co2":{"CO2":[88,97],"N2":[2,8],"Ar":[1,3]},"nitrogen_thin":{"N2":[90,98],"CH4":[1,6],"Ar":[0,2]},"nitrogen_haze":{"N2":[82,94],"CH4":[3,10],"CO2":[1,6]},"breathable_mild":{"N2":[66,80],"O2":[18,31],"CO2":[0.1,2],"Ar":[0.5,2]},"spore_air":{"N2":[60,75],"O2":[16,28],"CO2":[2,8]},"ammonia_air":{"N2":[50,70],"NH3":[15,35],"CH4":[3,10]},"argon_calm":{"Ar":[70,90],"N2":[8,25]},"sulfur_air":{"CO2":[45,70],"SO2":[20,45],"N2":[3,10]},"dense_co2":{"CO2":[90,97],"N2":[2,8]},"metal_vapor":{"Na":[30,50],"SiO":[25,45],"Fe":[5,20]},"crushing":{"CO2":[80,96],"SO2":[1,8],"N2":[2,8]},"hydrogen_veil":{"H2":[75,90],"He":[8,22]}}
GN={"N2":"nitrogênio","O2":"oxigênio","CO2":"gás carbônico","Ar":"argônio","CH4":"metano","NH3":"amônia","SO2":"dióxido de enxofre","H2":"hidrogênio","He":"hélio","Na":"vapor de sódio","O":"oxigênio atômico","SiO":"vapor de rocha","Fe":"vapor de ferro","H2O":"vapor de água","CO":"monóxido de carbono"}
F=lambda i,n,l,h,**c:dict(id=i,name=n,look=l,height=h,weight=c.pop('weight',1),**c)
forms=[
F('arches','Arcos','Arcos de pedra finos, em fila.',[8,30],pressure=[.03,100]),F('spires','Agulhas','Torres finas e pontudas em grupo.',[12,45],gravity=[0,1.1]),
F('mesas','Mesas','Topos chatos de parede reta.',[10,40],pressure=[.03,100]),F('hoodoos','Chaminés de Fada','Colunas com chapéu de pedra dura.',[6,22],pressure=[.05,100]),
F('karst_towers','Torres de Calcário','Morros em pé, verdes no topo.',[25,60],sea=True),F('sinkholes','Dolinas','Poços redondos de parede reta.',[10,40]),
F('lava_tubes','Tubos de Lava','Túneis compridos com claraboias.',[5,12]),F('basalt_columns','Colunas de Basalto','Hexágonos em degraus.',[6,28]),
F('caldera','Caldeira','Bacia de borda reta com lago no fundo.',[15,40],temperature=[0,1000]),F('shield_volcano','Vulcão-Escudo','Montanha larga de encosta mansa.',[40,110]),
F('cryovolcano','Vulcão de Gelo','Cone claro com boca de água gelada.',[25,80],temperature=[-300,-30]),F('ice_spikes','Espinhos de Gelo','Lâminas de gelo viradas para o sol.',[4,30],temperature=[-300,-10]),
F('glacier_tongues','Línguas de Gelo','Gelo descendo vale abaixo, com fendas.',[10,30],temperature=[-150,0],pressure=[.05,100]),F('dune_field','Campo de Dunas','Ondas de areia alinhadas ao vento.',[5,24],pressure=[.01,100],wind=[.15,1]),
F('yardangs','Quilhas de Vento','Cristas compridas talhadas pelo vento.',[5,20],wind=[.4,1],pressure=[.03,100]),F('salt_polygons','Placas de Sal','Chão rachado em gomos.',[1,2]),
F('travertine_terraces','Terraços Minerais','Piscinas em degraus.',[4,18],temperature=[-20,140],pressure=[.3,100]),F('rift_valley','Vale de Falha','Rasgo comprido com paredes em degrau.',[30,80]),
F('fold_ridges','Cristas Cruzadas','Rugas em grade.',[8,30]),F('crater_chain','Rosário de Crateras','Crateras em linha reta.',[5,25],pressure=[0,.5]),
F('boulder_field','Campo de Matacões','Pedras do tamanho de casas.',[3,12]),F('geodes','Geodos','Bolhas de cristal no subsolo.',[10,26]),
F('canyons','Cânions','Rios secos ou cheios entre paredões.',[20,70]),F('natural_bridge','Pontes Naturais','Laje sobre o vazio, larga para andar.',[10,30]),
F('floating_rocks','Pedras no Ar','Blocos que não descem.',[6,18],gravity=[0,.5],weight=.35),F('reef_wall','Muralha de Recife','Parede viva no meio do mar.',[8,24],sea=True)]
P=lambda i,n,l,h,tx,use,**c:dict(id=i,name=n,look=l,height=h,textures=tx.split(),use=use,weight=c.pop('weight',1),**c)
flora=[
P('broad_tree','Árvore de Copa','Tronco e copa redonda.',[5,14],'gen_trunk_side gen_trunk_top gen_leaves','Madeira.',pressure=[.3,100],temperature=[-15,70]),
P('tall_tree','Árvore-Mastro','Tronco fino e altíssimo, copa só na ponta.',[14,34],'gen_trunk_side gen_trunk_top gen_leaves','Madeira comprida.',pressure=[.3,100],gravity=[0,1],temperature=[-30,80]),
P('barrel_tree','Árvore-Barril','Tronco largo e baixo, copa em mesa.',[4,8],'gen_trunk_side gen_trunk_top gen_leaves','Muita madeira por árvore.',pressure=[.3,100],gravity=[.9,2],temperature=[-20,80]),
P('needle_tree','Árvore-Agulha','Cone fechado de agulhas.',[6,18],'gen_trunk_side gen_trunk_top gen_leaves','Madeira e resina.',pressure=[.2,100],temperature=[-90,20]),
P('pale_tree','Árvore Clara','Folhas quase brancas que devolvem luz.',[6,16],'gen_trunk_side gen_trunk_top gen_leaves','Madeira clara.',pressure=[.3,100],temperature=[-10,90]),
P('crystal_tree','Árvore de Cristal','Galhos em ângulos retos, sem folha.',[4,20],'gen_crystal_trunk gen_crystal_cluster','Cristal que zumbe.'),
P('giant_cap','Cogumelo-Casa','Chapéu largo, haste oca.',[5,16],'gen_cap_stem gen_broad_cap gen_cap_gills','Comida e abrigo.',pressure=[.4,100],temperature=[-30,70]),
P('glow_fungus','Fungo-Lampião','Sino com luz dentro.',[1,4],'gen_cap_stem gen_glow_bulb','Lâmpada que cresce.',pressure=[.2,100],temperature=[-80,90]),
P('balloon_plant','Planta-Balão','Bolsa cheia de gás presa por um fio.',[4,16],'gen_balloon_skin gen_vine','Gás e membrana.',pressure=[.5,100],temperature=[-60,130]),
P('fan','Leque','Folha única em leque, de pé.',[2,7],'gen_coral_fan','Fibra.',pressure=[.4,100],temperature=[-60,120]),
P('frond','Fita','Fita alta que ondula.',[3,12],'gen_tall_frond','Fibra e corda.',pressure=[.05,100],gravity=[0,1.2],temperature=[-120,100]),
P('vine','Cipó','Cipó pendurado de tudo.',[2,14],'gen_vine','Escalar; fibra.',pressure=[.3,100],temperature=[-10,80]),
P('grass','Capim','Tufos, do tornozelo ao joelho.',[1,2],'gen_grass_tuft','Semente.',pressure=[.1,100],temperature=[-60,70]),
P('flower','Flor','Uma flor por mundo, nunca igual.',[1,1],'gen_flower','Tinta.',pressure=[.2,100],temperature=[-40,70]),
P('closing_flower','Flor que Fecha','Abre só na hora mansa do dia.',[1,2],'gen_flower gen_ember_flower','Diz se é seguro sair.',temperature=[-120,220]),
P('ember_flower','Flor-Brasa','Pétalas de cinza com centro aceso.',[1,2],'gen_ember_flower','Acende fogo sem isqueiro.',temperature=[70,1000]),
P('cushion','Almofada','Meia-bola dura colada no chão.',[1,2],'gen_moss_ground gen_flower','Amortece queda; semente.',pressure=[.02,100],temperature=[-110,80]),
P('mat','Tapete','Tapete vivo que cobre pedra.',[1,1],'gen_spore_carpet','Adubo e tinta.',pressure=[.01,100],temperature=[-130,110]),
P('crust','Crosta Viva','Mancha colorida que cresce 1 pixel por ano.',[1,1],'gen_coral_ground','Pó mineral.'),
P('lantern','Lanterna','Fio com um fruto aceso.',[2,6],'gen_vine gen_glow_bulb','Luz fria.',pressure=[.02,100],temperature=[-150,110]),
P('kelp','Alga-Torre','Alga do fundo até a superfície.',[6,28],'gen_kelp','Comida e oxigênio.',sea=True),
P('coral','Coral','Moita colorida no fundo.',[1,6],'gen_coral_block gen_coral_fan','Tinta.',sea=True)]
TW=lambda i,n,l,**k:dict(id=i,name=n,life=l,relief=k.get('relief',1),fauna_scale=k.get('fauna',1),flora_scale=k.get('flora',1),flora_density=k.get('dens',1),glow=k.get('glow',0))
twists=[TW('none','Comum','',),TW('giants','Terra de Gigantes','Tudo aqui cresceu demais.',fauna=1.45,flora=1.6,relief=1.1),TW('miniature','Miniatura','Tudo aqui é pequeno, e você se sente enorme.',fauna=.6,flora=.5,relief=.7),
TW('lit_nights','Noites Acesas','À noite quase tudo tem luz própria.',glow=1,dens=1.1),TW('bare','Quase Vazio','Pouca planta, muito horizonte.',dens=.25,relief=1.15),TW('overgrown','Tomado','As plantas engoliram o resto.',dens=2.2,flora=1.2),
TW('steep','Tudo em Pé','O relevo é quase todo vertical.',relief=1.6),TW('flat','Mesa Posta','Plano até onde a vista alcança.',relief=.35,dens=1.2),TW('twins','Em Pares','Quase tudo nasce em dupla: bicho, árvore e pedra.',),TW('silent','Sem Som','Os bichos daqui não fazem barulho nenhum.',fauna=1.1)]
leaf={"yellow_star":["#5C8C34","#7CA040"],"orange_star":["#8C7C30","#A8642C"],"red_dwarf":["#241828","#4A1C2C"],"red_giant":["#5C2418","#7C3018"],"white_star":["#8CC0A0","#A8D0B8"],"blue_star":["#B8D4E0","#D0E4EC"],"pale_star":["#9CA878","#B4BC90"],"white_dwarf":["#B0B8C8","#C8CCD8"],"neutron":["#30304C","#48307C"],"pulsar":["#304858","#285C7C"],"black_hole":["#3C2814","#5C3C18"]}
slots=[]
def sl(i,world,host,y,vein,pc,cond,theme,tier):slots.append(dict(id=i,world=world,host=host,y=y,vein=vein,per_chunk=pc,conditions=cond,theme=theme,tier=tier,drops=None))
sl('arcane_slot_01','moon','moon_rock',[-40,10],3,1,'Só na sombra eterna dos polos.','frio e silêncio',1)
sl('arcane_slot_02','mars','mars_rock',[-50,0],4,2,'No fundo de cânion.','ferro, sangue e memória',2)
sl('arcane_slot_03','venus','venus_rock',[-60,20],4,2,'Perto de lava, sob pressão 90.','calor e pressão',2)
sl('arcane_slot_04','europa','europa_seabed',[-64,-30],3,1,'No fundo do mar, sem luz nenhuma.','água funda',3)
sl('arcane_slot_05','ganymede','ganymede_rock',[-40,40],4,2,'Onde o campo magnético é forte.','aurora e magnetismo',3)
sl('arcane_slot_06','iapetus',None,[-30,60],3,1,'Dentro da muralha.','segredo antigo',3)
sl('arcane_slot_07','kepler_452b','k452_old_granite',[-64,20],5,3,'Pedra de 6 bilhões de anos.','terra e tempo',6)
sl('arcane_slot_08','kepler_442b','k442_limestone',[-40,60],5,3,'Onde raízes tocam a pedra.','vida',6)
sl('arcane_slot_09','kepler_186f','k186_dark_shale',[-50,40],4,2,'Sob geleira.','fogo guardado no frio',6)
sl('arcane_slot_10','toi_700d','t700_wind_stone',[20,110],4,2,'No alto das cristas, onde o vento nunca parou.','ar e movimento',6)
sl('arcane_slot_11','teegarden_b','tee_dark_tuff',[-50,30],4,2,'Debaixo de poça acesa.','sombra e luz própria',5)
sl('arcane_slot_12','kepler_62f','k62_pillow_basalt',[-64,0],4,2,'Em volta de chaminé quente no fundo do mar.','fogo dentro da água',6)
sl('arcane_slot_13','draugr',None,[-40,40],3,1,'Onde o feixe do pulsar bate.','morte e ritmo',6)
sl('arcane_slot_14','tarval','tarval_shell_stone',[-64,0],3,1,'No centro das conchas.','som e silêncio',6)
wild=[dict(id='arcane_wild_heat',weight=1,temperature=[90,1000],theme='calor'),dict(id='arcane_wild_cold',weight=1,temperature=[-300,-80],theme='frio'),dict(id='arcane_wild_life',weight=1.5,temperature=[-15,50],pressure=[.5,3],theme='vida'),dict(id='arcane_wild_weight',weight=1,gravity=[1.2,2],theme='peso'),dict(id='arcane_wild_void',weight=.7,pressure=[0,.03],theme='vazio'),dict(id='arcane_wild_storm',weight=.8,wind=[.6,1],pressure=[.3,100],theme='tempestade')]
for s in slots:
    bl=[b['id'] for b in ws[s['world']]['blocks']]
    if s['host'] not in bl:
        s['host']=next((b['id'] for b in ws[s['world']]['blocks'] if b['kind']=='stone'),bl[0]);print('host',s['world'],s['host'],bl)
dump(U/'magia-vagas.json',dict(note='Vagas de minério para o mod de magia do Uelder. O lugar, a altura e a raridade já estão escolhidos; falta dizer o que cada uma solta (`drops`). Enquanto `drops` for nulo, o jogo não coloca nada e não registra bloco. `wild` são vagas dos mundos gerados: 1 mundo em cada 3 recebe uma, conforme as condições.',how_to_fill='Troque null por um id de item, por exemplo "modmagia:raw_xyz", e rode ferramentas/validar.py.',fixed=slots,wild=wild))
dump(G/'condicoes.json',dict(note='Condições de um mundo e o que elas fazem com a vida. Quem mostra isso ao jogador é a máquina `condition_scanner`. `life_rules`: todas as que valem no mundo entram; `fauna` e `flora` multiplicam a chance de cada corpo ou forma. `twists`: uma mudança geral por mundo gerado.',
 gas_names=GN,gases=gases,life_rules=rules,formations=forms,formation_count=[3,6],flora=flora,flora_count=[5,9],twists=twists,twist_chance=.6,leaf_by_star=leaf,arcane_chance=.33,arcane_wild=wild,trace_richness=[.4,2.5]))
# ---- condições nas fichas fixas
E="N2 O2 CO2 Ar CH4 NH3 SO2 H2 He Na".split()
GF={'mercury':{'O':42,'Na':29,'H2':22,'He':6},'venus':{'CO2':96.5,'N2':3.5},'mars':{'CO2':95,'N2':2.8,'Ar':2},'jupiter':{'H2':90,'He':10},'saturn':{'H2':96,'He':3},'uranus':{'H2':83,'He':15,'CH4':2},'neptune':{'H2':80,'He':19,'CH4':1.5},'titan':{'N2':95,'CH4':5},'triton':{'N2':99.9},'pluto':{'N2':99,'CH4':0.5},'io':{'SO2':90},'planet_nine':{'H2':85,'He':14},'proxima_b':{'N2':78,'CO2':12,'O2':8},'trappist_1e':{'N2':80,'CO2':14,'O2':5},'trappist_1f':{'N2':74,'CO2':18,'O2':7},'twinshade':{'N2':88,'CO2':10},'janssen':{'CO2':60,'CO':38},'hd_189733_b':{'H2':84,'He':14,'H2O':1},'poltergeist':{'Ar':80,'N2':19},'farewell':{'N2':82,'CO2':9,'O2':8},'shallows':{'N2':80,'O2':12,'CO2':7},'hardcloud':{'N2':70,'NH3':22,'CH4':7},'daybreak':{'N2':64,'O2':34},'tarval':{'N2':77,'CO2':20,'Ar':3},'earth':{'N2':78,'O2':21,'Ar':0.9},'endless_shelf':{'N2':78,'O2':21}}
MAG={'earth':1,'mercury':.1,'jupiter':20,'saturn':.7,'uranus':.9,'neptune':.6,'ganymede':.3,'poltergeist':40,'draugr':0.5,'kepler_452b':1.3,'kepler_442b':1.1,'kepler_186f':.8,'toi_700d':.6,'teegarden_b':.4,'kepler_62f':1.5,'proxima_b':.5,'trappist_1e':.4,'trappist_1f':.4}
GEO={'moon':'crater_chain lava_tubes boulder_field','mars':'mesas canyons dune_field shield_volcano caldera','venus':'fold_ridges lava_tubes shield_volcano','mercury':'fold_ridges crater_chain boulder_field','io':'caldera shield_volcano spires','europa':'rift_valley ice_spikes','ganymede':'fold_ridges crater_chain','callisto':'crater_chain ice_spikes','titan':'dune_field canyons cryovolcano sinkholes','enceladus':'rift_valley cryovolcano','iapetus':'fold_ridges boulder_field','miranda':'rift_valley fold_ridges canyons','triton':'sinkholes cryovolcano','pluto':'salt_polygons ice_spikes glacier_tongues','charon':'rift_valley canyons','ceres':'cryovolcano crater_chain salt_polygons','phobos':'crater_chain boulder_field','deimos':'dune_field','proxima_b':'glacier_tongues canyons','trappist_1e':'arches yardangs mesas','trappist_1f':'reef_wall','twinshade':'salt_polygons dune_field spires','janssen':'ice_spikes spires','draugr':'boulder_field spires','poltergeist':'floating_rocks spires','farewell':'canyons mesas','sirius_mirror':'spires salt_polygons','shallows':'spires sinkholes','hardcloud':'glacier_tongues natural_bridge','daybreak':'mesas geodes','tarval':'sinkholes travertine_terraces','kepler_452b':'mesas boulder_field reef_wall','kepler_442b':'karst_towers sinkholes geodes','kepler_186f':'glacier_tongues travertine_terraces spires','toi_700d':'yardangs dune_field canyons','teegarden_b':'lava_tubes travertine_terraces shield_volcano','kepler_62f':'shield_volcano caldera lava_tubes','planet_nine':'rift_valley spires'}
star={'proxima_b':'red_dwarf','trappist_1e':'red_dwarf','trappist_1f':'red_dwarf','kepler_186f':'red_dwarf','toi_700d':'red_dwarf','teegarden_b':'red_dwarf','farewell':'red_giant','sirius_mirror':'white_star','draugr':'pulsar','poltergeist':'pulsar','gargantua_hole':'black_hole'}
def inside(v,r):return r[0]<=v<=r[1]
def notes(d):
    out=[]
    for r in rules:
        ok=all((d[k]==v if isinstance(v,bool) else d[k] in v if k=='star' else inside(d[k],v)) for k,v in r['when'].items())
        if ok:out.append(r)
    return out
for k,w in ws.items():
    t=w['temperature'];a=w['atmosphere'];g=a.get('gases') or GF.get(k,{});a['gases']=g
    d=dict(gravity=w['gravity'],pressure=a['pressure'],day=t['day'],night=t['night'],swing=t['day']-t['night'],o2=g.get('O2',0),radiation=w.get('radiation',0),wind=a.get('wind',0),star=star.get(k,'yellow_star'),sea=any(b.get('water_y') for b in w.get('biomes',[])) or k in('europa','titan','trappist_1f','shallows'))
    if k in('endless_shelf','sun'):n=[]
    else:n=notes(d)
    w['conditions']=dict(magnetic_field=MAG.get(k,0),sea=d['sea'],formations=GEO.get(k,'').split(),minerals=sorted({o['drops'] for o in w.get('ores',[])}),life=[r['id'] for r in n])
    w.pop('magic_slots',None);ss=[s['id'] for s in slots if s['world']==k]
    if ss:w['magic_slots']=ss
    dump(W/f'{k}.json',w)
gh=json.loads((W/'gargantua_hole.json').read_text());gh['falling_in']['steps']=[x if not x.startswith('Sem os dois') else 'Sem os dois: morte no espaço. Itens perdidos, renascer no Overworld (ou no mundo que o substituiu). A mensagem diz quantos dias se passaram em casa.' for x in gh['falling_in']['steps']];dump(W/'gargantua_hole.json',gh)
it=json.loads((U/'itens.json').read_text())
if not any(i['id']=='condition_scanner' for i in it['items']):
    it['items'].append(dict(id='condition_scanner',name=dict(pt='Leitor de Condições',en='Condition Scanner'),color='#4C8C78',group='equipamento',stack=1,use='Lê o mundo em volta: gases, pressão, gravidade, dia e noite, radiação, campo magnético, minerais e formações, e explica por que os bichos dali são como são.',**{'from':['earth']},look='Caixa de latão com ponteiros de verdade e uma vareta que sai de cima.'))
    dump(U/'itens.json',it)
rc=json.loads((U/'receitas.json').read_text())
if not any(r['result']=='condition_scanner' for r in rc['recipes']):
    rc['recipes'].insert(0,dict(result='condition_scanner',tier=1,station='bancada',items=[{'item':'create:brass_casing','count':1},{'item':'create:electron_tube','count':2},{'item':'spacecraft:basic_circuit','count':2},{'item':'minecraft:compass','count':1}]));dump(U/'receitas.json',rc)
print({k:w['conditions']['life'] for k,w in ws.items() if k in('mars','venus','kepler_442b','titan')})
