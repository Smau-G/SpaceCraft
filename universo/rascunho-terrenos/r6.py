exec(open('/tmp/b/r5.py').read())
import math
B=lambda i,n,k,c,l,hd,**x:dict(id=i,name=n,kind=k,colors=c.split(),look=l,hardness=hd,**x)
FAM=["bricks","polished","chiseled","stairs","slab","wall"];WOOD=["planks","stairs","slab","fence","door","trapdoor","sign"]
VAN=[('gen_coal_ore','minecraft:coal',[0,140],14,14,'wood'),('gen_iron_ore','minecraft:raw_iron',[-64,100],9,14,'stone'),('gen_copper_ore','minecraft:raw_copper',[0,110],10,10,'stone'),('gen_zinc_ore','create:raw_zinc',[-40,80],10,8,'stone'),('gen_gold_ore','minecraft:raw_gold',[-64,30],8,4,'iron'),('gen_redstone_ore','minecraft:redstone',[-64,15],7,6,'iron'),('gen_lapis_ore','minecraft:lapis_lazuli',[-64,60],6,3,'stone'),('gen_diamond_ore','minecraft:diamond',[-64,14],6,3,'iron'),('gen_bauxite_ore','raw_bauxite',[-20,120],8,8,'stone')]
def van(host,rich=(),poor=()):
    o=[]
    for b,d,y,v,n,t in VAN:
        q=n*2 if b[4:-4] in rich else max(1,n//3) if b[4:-4] in poor else n
        o.append(dict(block=b,drops=d,host=host,y=y,vein=v,per_chunk=q,tool=t,look='Desenho comum de minério, pintado sobre a pedra deste mundo.'+(' Aqui é farto.' if b[4:-4] in rich else ' Aqui é raro.' if b[4:-4] in poor else '')))
    return o
def world(id,pt,en,sysid,star,tier,theme,wow,orbit,g,day,atm,temp,rad,sky,desc,pal,terr,biomes,blocks,plants,ores,fauna,haz,structs,rare,facts,music,disc,**x):
    bl=blocks
    w=dict(id=id,name=dict(pt=pt,en=en),system=sysid,kind='planet',parent=star,tier=tier,theme=theme,wow=wow,
      orbit=dict(radius_u=orbit[0],period_days=orbit[1],body_radius_u=orbit[2],tilt_deg=orbit[3],parking_u=round(max(orbit[2]*1.3,orbit[2]+60))),
      gravity=g,day_ticks=day,atmosphere=atm,temperature=dict(day=temp[0],night=temp[1],swing_s=240),radiation=rad,sky=sky,descent=desc,palette=pal.split(),
      terrain=terr,biomes=biomes,blocks=bl,plants=plants,ores=ores,creatures=[],hazards=haz,structures=structs,rare=rare,facts=facts,music=music,disc=disc,**x)
    errs=[]
    for l in fauna.strip().split('\n'):
        c=build(w,l,errs)
        if c:w['creatures'].append(c)
    assert not errs,errs
    ws[id]=w;dump(W/f'{id}.json',w)
bio=lambda i,n,s,su,un,f,m,**x:dict(id=i,name=n,share=s,surface=su,under=un,features=f.split(', '),mood=m,**x)
pl=lambda i,n,l,u:dict(id=i,name=n,look=l,use=u)
hz=lambda i,n,t,e,wa,c:dict(id=i,name=n,trigger=t,effect=e,warning=wa,counter=c)
stt=lambda i,n,l,r,lo,b:dict(id=i,name=n,look=l,rarity=r,loot=lo,biome=b)
def sky(t,h,f,far,s,sc,note):return dict(top=t,horizon=h,fog=f,fog_end_chunks=far,sunset=s.split(),stars_by_day=False,sun_scale=sc,bodies=[],note=note)
A=lambda br,p,wi,so,gas:dict(breathable=br,pressure=p,wind=wi,sound=so,gases=gas)

world('kepler_452b','Kepler-452 b','Kepler-452 b','kepler_452','kepler_452_star',6,
'A Terra mais velha: a mesma luz amarela, árvores baixas e grossas, bichos pequenos e muito fortes.',
'O sol é da cor certa. A grama é quase verde. Você corre para a primeira árvore, e ela tem a altura do seu peito e a largura de uma casa.',
(8100,385,320,19),1.25,28000,A(True,1.5,0.25,'Vento grosso e baixo; o canto dos pássaros chega de muito longe.',{'N2':74,'O2':22,'CO2':3,'Ar':1}),(29,11),0,
sky('#4E86C8','#D8E4E0','#C8D8D4',26,'#F0A050 #C06868',1.1,'O sol parece 10% maior e um pouco mais amarelo que o de casa.'),
'Oceano azul, continentes verde-oliva e nuvens baixas e chatas, achatadas pelo peso.','#2E3A24 #5C6B34 #8A9650 #A88A5C #C8B88A #5C92C0',
dict(y=[-64,320],base_y=68,amplitude=46,recipe='Continentes velhos e gastos: morros largos e redondos, nenhum pico agudo, serras de no máximo 60 blocos porque o peso as achatou. Rios largos em curva. Mar raso no y 63 em um terço do mundo. Vales com terraços de rio.',caves='Cavernas baixas e largas, com teto de no máximo 6 blocos e pilares grossos.'),
[bio('k452_olive_meadow','Prado Oliva',.3,'k452_olive_turf','k452_loam','capim grosso, flores rasteiras, rebanhos','quase em casa'),
 bio('k452_broadwood','Mata Larga',.25,'k452_olive_turf','k452_loam','troncos de 5 blocos de largura, copas em mesa, raízes de escora','acolhedor e pesado'),
 bio('k452_worn_range','Serra Gasta',.15,'k452_old_granite','k452_old_granite','matacões redondos, musgo laranja, mirantes baixos','antigo'),
 bio('k452_warm_sea','Mar Raso Morno',.18,'k452_shell_sand','k452_old_granite','recifes baixos, areia de concha, piscinas','férias',water_y=63),
 bio('k452_red_steppe','Estepe Ferrugem',.12,'k452_iron_loam','k452_old_granite','terra vermelha, cupinzeiros largos, arbustos em almofada','seco e aberto')],
[B('k452_olive_turf','Relva Oliva','grass','#8A9650 #7A8644 #9CA862 #6A7438','Topo de capim curto e deitado; lado de terra escura com raízes grossas.',.6),
 B('k452_loam','Terra Gorda','soft','#5A4630 #4E3C28 #66523A #423220','Terra escura com grumos e pedrinhas claras.',.5),
 B('k452_iron_loam','Terra Ferrugem','soft','#9A5634 #8A4A2C #AC6640 #743C24','Terra vermelha seca com riscos.',.5),
 B('k452_old_granite','Granito Velho','stone','#A89A8C #9A8C7E #B8AA9C #847668','Granito claro de grão grande e cantos gastos.',2.0,family=FAM),
 B('k452_shell_sand','Areia de Concha','falling','#E4D8BC #D8CAAC #F0E6CE #C8B898','Areia creme com cacos de concha rosa.',.5),
 B('k452_barrel_log','Tronco-Barril','wood','#6E5236 #604630 #7E6042 #503A26','Casca em anéis grossos, como barril; topo com anéis muito juntos.',2.5,family=WOOD),
 B('k452_table_leaves','Folha de Mesa','leaves','#6C7C34 #5E6E2C #7E8E42 #505E24','Folha pequena e dura, em camadas horizontais.',.3)],
[pl('k452_barrel_tree','Árvore-Barril','Tronco de 2 a 5 blocos de largura e 4 a 7 de altura, copa chata em mesa.','Madeira; uma árvore rende três da Terra.'),
 pl('k452_cushion_bush','Arbusto-Almofada','Meia-esfera de folhinha dura, flores amarelas.','Frutinha comestível; amortece queda.'),
 pl('k452_heavy_wheat','Trigo Pesado','Espiga curta e gorda, quase encostada no chão.','Pão que enche mais; demora mais a crescer.'),
 pl('k452_creeper_lily','Lírio Rasteiro','Flor azul de cinco pétalas colada no chão.','Tinta azul; fecha antes da chuva.'),
 pl('k452_prop_fern','Samambaia-Escora','Folha dobrada apoiada na própria ponta.','Fibra e corda.')],
van('k452_old_granite',rich=('iron','coal'),poor=('gold',)),
'''Boi-Tijolo|k452_brick_ox|quadruped|grazer|fur|Da altura do seu joelho e pesa como um touro. Dá leite, couro e carne.|Prado Oliva
Porco-Bigorna|k452_anvil_pig|plated_crawler|grazer|shell|Fuça e desenterra raiz; empurra pedra que você não consegue.|Mata Larga
Galo de Chão|k452_ground_fowl|squat|grazer|skin|Põe ovo, não voa, corre em zigue-zague.|Prado Oliva
Pica-Barril|k452_barrel_pecker|bird|grazer|fur|O único pássaro comum: asas enormes para o corpo.|Mata Larga
Lobo Curto|k452_short_wolf|quadruped|predator|fur|Baixo, largo, em dupla. Dá para domar com osso.|Estepe Ferrugem
Tatu de Rolo|k452_roll_armadillo|roller|scavenger|shell|Desce o morro rolando e derruba o que estiver no caminho.|Serra Gasta
Guarda da Serra|k452_range_warden|golem|guardian|stone|Matacão que se levanta se você minerar perto demais do ninho.|Serra Gasta
Peixe-Prato|k452_plate_fish|shoal_fish|swarm|skin|Cardume chato e prateado.|Mar Raso Morno~
Barracuda Larga|k452_broad_pike|long_fish|predator|skin|Caça na beira do recife.|Mar Raso Morno~
Caranguejo-Prensa|k452_press_crab|crab|scavenger|shell|Quebra concha, noz e balde com a mesma pinça.|Mar Raso Morno
Cupim de Torre|k452_mound_mite|swarm_mite|swarm|shell|Faz cupinzeiro largo como casa; dentro é fresco.|Estepe Ferrugem
Caracol de Rio|k452_river_snail|snail|grazer|shell|A concha serve de tigela e de vaso.|Prado Oliva''',
[hz('k452_heavy_rain','Chuva Pesada','A cada 3 a 6 dias, por 5 minutos','Gotas grandes e rápidas: 1 de dano a cada 4 s sem teto e plantação deitada.','Flores fecham e as nuvens descem até o y 140, 60 s antes.','Qualquer teto, capacete ou copa de árvore-barril.'),
 hz('k452_long_fall','Queda Curta','Sempre','O dano de queda começa em 2 blocos e meio.','Pedrinhas chutadas batem no chão com som seco.','Descer por degrau; arbusto-almofada anula a queda.')],
[stt('k452_second_house','A Segunda Casa','Casa de tronco-barril igual a uma casa de vila, com porta baixa e cama feita. Ninguém mora.','1 garantida perto do ponto de renascer, depois 1 a cada 200 chunks',['minecraft:bread','minecraft:iron_pickaxe','star_chart_fragment'],'k452_olive_meadow'),
 stt('k452_old_ring','Anel dos Velhos','Círculo de nove pedras tão gastas que parecem ovos. Marcam 385 dias.','1 a cada 350 chunks',['minecraft:gold_ingot','star_chart_fragment'],'k452_worn_range')],
dict(item='elder_acorn',where='Na maior árvore-barril de cada floresta, no galho do meio; 1 a cada 200 chunks.',use='Plantada em qualquer mundo com ar, cresce uma árvore-barril que nunca morre e marca o ponto de renascer daquele mundo.',look='Noz marrom larga com um anel dourado na ponta.'),
'Real: estrela G2 quase igual ao Sol, ano de 385 dias, 1,63 vez o raio da Terra, a uns 1800 anos-luz; o planeta ainda não é dado como confirmado. A gravidade de verdade seria perto de 1,9; aqui é 1,25 para dar para pular um bloco. Ar, mar e vida são inventados.',
'Uma canção de ninar conhecida tocada meio tom abaixo, em violoncelo e madeira.',dict(item='music_disc_kepler_452b',structure='k452_old_ring',where='Enterrado no centro do Anel dos Velhos.'),home=True)

world('kepler_442b','Kepler-442 b','Kepler-442 b','kepler_442','kepler_442_star',6,
'Um jardim que venceu: calor manso, luz de mel e vida em cima de vida até não sobrar chão.',
'Você procura onde pousar e não há onde: tudo é copa. A nave desce entre folhas cor de cobre, e o chão da floresta está aceso.',
(5200,112,315,8),1.2,34000,A(True,1.8,0.15,'Zumbido, pio, estalo, resposta: nunca há silêncio.',{'N2':66,'O2':30,'CO2':3,'Ar':1}),(24,14),0,
sky('#6C8CB4','#F4D8A0','#D8C090',16,'#F08838 #B05848',1.35,'Estrela laranja grande; meio-dia parece quatro da tarde.'),
'Copa sem fim, cor de cobre e vinho, com rios de névoa clara entre as árvores.','#2C1E1C #6A3428 #A85C34 #D89048 #7C8C3C #F0D090',
dict(y=[-64,320],base_y=66,amplitude=40,recipe='Terra baixa e úmida em três andares: chão da mata, terraços de raiz a 12 blocos e copa a 30. Clareiras redondas onde caiu uma gigante. Pântanos espelhados no y 62. Morros de calcário em torre, cobertos de verde.',caves='Grutas de calcário com rios, raízes que furam o teto e fungos acesos.'),
[bio('k442_copper_forest','Mata de Cobre',.4,'k442_leaf_litter','k442_root_soil','árvores de 30 blocos, terraços de raiz, cipós','cheio e quente'),
 bio('k442_glow_understory','Chão Aceso',.2,'k442_glow_moss','k442_root_soil','musgo que acende onde se pisa, cogumelos','mágico sem ser'),
 bio('k442_mirror_marsh','Brejo Espelho',.2,'k442_marsh_mud','k442_limestone','água parada, juncos, névoa ao amanhecer','quieto e cheio de olhos',water_y=62),
 bio('k442_karst_towers','Torres Verdes',.2,'k442_limestone','k442_limestone','torres de 60 blocos, cascatas, ninhos','vertical')],
[B('k442_leaf_litter','Folhiço de Cobre','grass','#A85C34 #96502C #BA6E42 #7C4024','Topo de folhas caídas sobrepostas; lado de terra preta.',.6),
 B('k442_root_soil','Terra de Raiz','soft','#3E2A20 #342218 #4A3428 #281A12','Terra preta costurada por raízes finas claras.',.6),
 B('k442_glow_moss','Musgo Aceso','soft','#7C8C3C #6C7C32 #90A04C #D8E070','Musgo com pontinhos que acendem quando alguém pisa.',.4),
 B('k442_marsh_mud','Lodo Espelho','soft','#4A3E34 #3E342A #564A3E #30281F','Lodo liso e brilhante.',.5),
 B('k442_limestone','Calcário de Torre','stone','#D8CCB4 #CABCA2 #E4DAC6 #B4A68A','Pedra clara com furinhos e riscos de água.',1.5,family=FAM),
 B('k442_copper_log','Tronco de Cobre','wood','#7C3E2A #6C3424 #8E4C34 #5A2A1C','Casca avermelhada em tiras compridas.',2.0,family=WOOD),
 B('k442_copper_leaves','Folha de Cobre','leaves','#B8643A #A45630 #CC7848 #8A4626','Folha larga, cobre em cima e vinho embaixo.',.2)],
[pl('k442_copper_giant','Gigante de Cobre','Tronco de 3 blocos de largura com raízes em terraço, copa em guarda-chuva.','Madeira vermelha; dá para morar na raiz.'),
 pl('k442_honey_vine','Cipó de Mel','Cipó grosso com gotas douradas.','Mel e corda para escalar.'),
 pl('k442_lamp_fungus','Fungo-Lampião','Cogumelo em sino com luz morna dentro.','Lâmpada que cresce.'),
 pl('k442_bucket_flower','Flor-Balde','Flor do tamanho de um balde, cheia de água.','Água limpa; sapinhos moram dentro.'),
 pl('k442_red_cane','Cana Vinho','Junco vinho de 4 blocos.','Açúcar e papel.'),
 pl('k442_strangler','Abraça-Tronco','Raiz em rede em volta de outra árvore, oca por dentro.','Escada natural até a copa.')],
van('k442_limestone',rich=('gold','lapis'),poor=('iron','coal')),
'''Anta de Cobre|k442_copper_tapir|quadruped|grazer|fur|Abre trilhas na mata; siga e chegue à água.|Mata de Cobre
Besouro-Carroça|k442_cart_beetle|plated_crawler|grazer|shell|Muito oxigênio, inseto enorme: dá para montar e pôr carga.|Mata de Cobre
Sauim de Mel|k442_honey_climber|stalker|predator|shell|Caça na copa e desce de cabeça para baixo.|Mata de Cobre^
Arara Vinho|k442_wine_macaw|bird|grazer|fur|Repete sons de máquina; entrega onde fica a base dos outros.|Torres Verdes
Mariposa-Lençol|k442_sheet_moth|glider|grazer|skin|Asas de 5 blocos; pousa na luz e apaga a lâmpada.|Chão Aceso
Sapo-Balde|k442_bucket_frog|squat|ambusher|skin|Mora na flor-balde e puxa quem bebe.|Mata de Cobre
Piranha-Moeda|k442_coin_fish|shoal_fish|swarm|skin|Cardume redondo e dourado, dentes de verdade.|Brejo Espelho~
Enguia de Lodo|k442_mud_eel|serpent|predator|skin|Só os olhos ficam fora da água.|Brejo Espelho~
Formiga-Pá|k442_shovel_ant|swarm_mite|swarm|shell|Corta folha e leva para um jardim embaixo da terra.|Mata de Cobre
Casa-Musgo|k442_moss_shell|snail|giant|shell|Do tamanho de uma cabana, com jardim aceso em cima.|Chão Aceso
Boca de Raiz|k442_root_maw|sessile|ambusher|skin|Parece uma flor-balde vazia.|Brejo Espelho
Guardiã da Torre|k442_tower_guard|crab|guardian|shell|Não deixa ninguém chegar aos ninhos por cima.|Torres Verdes''',
[hz('k442_oxygen_fire','Fogo Solto','Qualquer chama','Com 30% de oxigênio, fogo se espalha três vezes mais rápido.','Folhas em volta enrolam e estalam 3 s antes de pegar.','Lampião de fungo em vez de tocha; faixa de calcário em volta da base.'),
 hz('k442_giant_fall','Queda de Gigante','Tempestade, ou cortar uma raiz-terraço','Uma árvore de 30 blocos cai e abre uma clareira.','Estalo longo e pássaros saindo todos juntos, 8 s antes.','Correr de lado, nunca para longe em linha reta.')],
[stt('k442_canopy_road','Estrada da Copa','Pontes de cipó e tábua velha entre três gigantes, com uma cozinha no fim.','1 a cada 250 chunks',['minecraft:honey_bottle','star_chart_fragment'],'k442_copper_forest'),
 stt('k442_drowned_library','Biblioteca do Brejo','Torre de calcário meio afundada, estantes acima da linha d\'água.','1 a cada 350 chunks',['minecraft:book','minecraft:lapis_lazuli','star_chart_fragment'],'k442_mirror_marsh')],
dict(item='amber_honey',where='Colmeia no topo da torre de calcário mais alta da região; 1 a cada 250 chunks.',use='Cura tudo e dá 10 minutos sem fome; uma gota faz qualquer planta crescer inteira.',look='Gota de mel sólida com uma luz dentro.'),
'Real: estrela K, luz laranja, ano de 112 dias, 1,35 vez o raio da Terra, a uns 1200 anos-luz. Alguns estudos o põem entre os mais promissores para vida. Ar e mata são inventados.',
'Marimba, flauta baixa e muitos bichos entrando no compasso.',dict(item='music_disc_kepler_442b',structure='k442_drowned_library',where='Na estante mais alta da Biblioteca do Brejo.'),home=True)

world('kepler_186f','Kepler-186 f','Kepler-186 f','kepler_186','kepler_186_star',6,
'Quase do tamanho exato da Terra, debaixo de um sol fraco: florestas pretas e neve cor-de-rosa.',
'O meio-dia tem a luz de uma lareira. Uma manada preta atravessa a neve rosa em silêncio, e as árvores viram as folhas para seguir o sol.',
(9000,130,300,14),1.0,40000,A(True,0.75,0.35,'Vento em agulhas, neve que range, um uivo comprido.',{'N2':80,'O2':18,'CO2':1,'Ar':1}),(6,-24),1,
sky('#3C3450','#E09080','#B88088',28,'#E05838 #703048',1.2,'Anã vermelha: disco laranja-escuro que dá para olhar.'),
'Metade branca, metade negra; o branco fica rosa quando a luz bate.','#14101A #2C2234 #5A3C50 #C88C94 #E8C4C4 #E07848',
dict(y=[-64,320],base_y=74,amplitude=70,recipe='Montanhas jovens e agudas com geleiras descendo em língua até lagos escuros. Vales em U. Taiga preta nos fundos de vale. Planície gelada com blocos soltos deixados pelo gelo.',caves='Túneis azuis dentro das geleiras e fontes quentes sob a taiga.'),
[bio('k186_black_taiga','Taiga Negra',.38,'k186_needle_floor','k186_dark_shale','árvores de folha preta, tocas, fumaça de fonte quente','abrigo'),
 bio('k186_rose_snow','Neve Rosa',.27,'k186_rose_snow_block','k186_dark_shale','campos lisos, matacões soltos, manadas','enorme e calado'),
 bio('k186_glacier_tongue','Língua de Gelo',.2,'k186_glacier_ice','k186_glacier_ice','fendas azuis, morenas, túneis','lento e perigoso'),
 bio('k186_hot_springs','Fontes de Brasa',.15,'k186_mineral_crust','k186_dark_shale','piscinas quentes, terraços minerais, vapor','o único lugar para tirar o casaco',temperature={'day':24,'night':16})],
[B('k186_needle_floor','Chão de Agulha','grass','#2C2234 #241C2C #382C42 #C88C94','Agulhas pretas com pontas rosadas de geada.',.6),
 B('k186_rose_snow_block','Neve Rosa','soft','#E8C4C4 #DCB4B6 #F2D4D2 #CC9CA2','Neve com brilho rosado nos relevos.',.2),
 B('k186_glacier_ice','Gelo de Geleira','ice','#8CA8C4 #7C98B4 #A0BAD2 #6884A0','Gelo azul com bolhas em linhas.',.8),
 B('k186_mineral_crust','Crosta de Fonte','stone','#E07848 #D06A3C #EE8C5C #B45830','Camadas laranja em degraus finos.',1.0),
 B('k186_dark_shale','Xisto Escuro','stone','#4A4050 #3E3644 #584C5E #302A36','Pedra em folhas finas, roxo-escura.',1.8,family=FAM),
 B('k186_black_log','Tronco Negro','wood','#241C24 #1C161C #30262E #C88C94','Casca preta com rachaduras rosadas.',2.0,family=WOOD),
 B('k186_black_needles','Agulha Negra','leaves','#1E1828 #181220 #2A2234 #3C3048','Folha em agulha, preta com reflexo roxo.',.2)],
[pl('k186_sun_turner','Vira-Sol Negro','Pinheiro preto cujas placas de agulha giram seguindo o sol.','Madeira escura; indica as horas.'),
 pl('k186_ember_berry','Fruta-Brasa','Arbusto baixo com frutas laranja mornas.','Comida que esquenta por 2 minutos.'),
 pl('k186_snow_root','Raiz de Neve','Só uma folha preta fora da neve.','Batata do lugar; cresce no frio.'),
 pl('k186_spring_mat','Tapete de Fonte','Tapete vermelho em volta da água quente.','Tinta e adubo.')],
van('k186_dark_shale',rich=('copper','diamond'),poor=('redstone',)),
'''Rena de Carvão|k186_coal_reindeer|quadruped|grazer|fur|Pelo preto para beber luz fraca; a manada abre caminho na neve.|Neve Rosa
Urso de Fonte|k186_spring_bear|quadruped|guardian|fur|Dono da piscina quente; troca o lugar por peixe.|Fontes de Brasa
Lobo Rosado|k186_rose_wolf|quadruped|predator|fur|Da cor da neve; só os olhos aparecem.|Neve Rosa
Coruja-Prato|k186_dish_owl|bird|scavenger|fur|Olhos enormes para luz fraca; traz coisas brilhantes.|Taiga Negra
Marta de Tronco|k186_trunk_marten|stalker|ambusher|skin|Espera enrolada no tronco e cai em silêncio.|Taiga Negra^
Lebre-Sombra|k186_shade_hare|tripod|grazer|fur|Três pernas, três pegadas; some na taiga.|Taiga Negra
Toupeira de Morena|k186_moraine_mole|burrower|scavenger|skin|Desenterra o que a geleira trouxe de longe.|Língua de Gelo
Salmão de Gelo|k186_ice_salmon|long_fish|grazer|skin|Sobe por dentro da geleira.|Língua de Gelo~
Ácaro de Neve|k186_snow_mite|swarm_mite|swarm|shell|É ele que pinta a neve de rosa.|Neve Rosa
Casa de Crosta|k186_crust_snail|snail|grazer|stone|Faz a concha com o mineral da fonte.|Fontes de Brasa
Bloco Errante|k186_erratic|golem|guardian|stone|Matacão que a geleira largou e que não gostou do lugar.|Neve Rosa''',
[hz('k186_red_flare','Clarão da Anã','A cada 5 a 9 dias','30 s de luz branca: 1 de dano por segundo sem teto e bússola louca.','As árvores fecham as placas todas juntas, 15 s antes.','Qualquer teto, copa da taiga ou túnel de gelo.'),
 hz('k186_calving','Parto da Geleira','Perto da ponta da língua','Um pedaço de 20 blocos cai no lago e levanta onda.','Três estalos fundos, cada um mais perto.','Subir a morena.')],
[stt('k186_warm_lodge','Pouso Quente','Casa comprida de tronco negro em cima de uma fonte, com bancos para vinte.','1 a cada 250 chunks',['minecraft:cooked_salmon','minecraft:campfire','star_chart_fragment'],'k186_hot_springs'),
 stt('k186_ice_ship','Barco no Gelo','Barco de madeira inteiro dentro da geleira, andando 1 bloco por dia.','1 a cada 400 chunks',['minecraft:compass','minecraft:diamond','star_chart_fragment'],'k186_glacier_tongue')],
dict(item='hearth_pearl',where='No fundo da piscina quente mais funda, debaixo do urso; 1 a cada 250 chunks.',use='No bolso, mantém você em temperatura boa em qualquer mundo de -150 a 60 °C, sem gastar bateria.',look='Pérola laranja com brasa girando dentro.'),
'Real: primeiro planeta do tamanho da Terra achado na zona habitável de outra estrela, 1,17 vez o raio da Terra, ano de 130 dias, a uns 580 anos-luz. Recebe só um terço da luz que a Terra recebe. Folha preta é uma hipótese para plantas sob luz vermelha.',
'Coro grave sem palavras, sinos pequenos e passos na neve.',dict(item='music_disc_kepler_186f',structure='k186_ice_ship',where='Na cabine do Barco no Gelo.'),home=True)

world('toi_700d','TOI-700 d','TOI-700 d','toi_700','toi_700_star',6,
'O mundo do vento: um lado sempre dia, outro sempre noite, e o ar correndo entre os dois sem parar.',
'A pradaria inteira está deitada, apontando para o mesmo lado. Você abre a porta da nave e o vento segura você em pé.',
(6100,37,308,0),1.15,0,A(True,1.1,0.95,'Vento. Sempre, em tudo, com notas que mudam com o relevo.',{'N2':75,'O2':21,'CO2':3,'Ar':1}),(31,-18),1,
sky('#5870A0','#F0B890','#D8A890',30,'#F0B890 #C87860',1.7,'O sol não se move. Anda-se para o entardecer.'),
'Uma faixa verde entre um deserto claro e um gelo escuro; as nuvens correm como trilhos.','#3A3A44 #6A6A4C #A0A058 #D8C088 #E8D8B0 #7088B0',
dict(y=[-64,320],base_y=72,amplitude=44,recipe='Tudo alinhado com o vento: cristas compridas e baixas (yardangs) de 8 a 25 blocos, lombadas em gota atrás de cada pedra, dunas retas no lado quente e campos de sastrugi no lado frio. Cânions que servem de abrigo cortam a pradaria de lado.',caves='Cavernas de sotavento, sempre com a boca do lado sem vento.'),
[bio('t700_bent_prairie','Pradaria Deitada',.4,'t700_bent_grass','t700_silt','capim deitado, lombadas em gota, moinhos naturais','movimento sem fim'),
 bio('t700_yardang_fields','Quilhas de Pedra',.25,'t700_wind_stone','t700_wind_stone','cristas compridas, furos que cantam','esculpido'),
 bio('t700_noon_dunes','Dunas do Meio-Dia',.18,'t700_noon_sand','t700_wind_stone','dunas retas, miragem','quente e claro',temperature={'day':54,'night':54}),
 bio('t700_dusk_ice','Gelo do Fim de Tarde',.17,'t700_blown_ice','t700_silt','sastrugi, aurora, neve deitada','escuro com luz na borda',temperature={'day':-38,'night':-38})],
[B('t700_bent_grass','Capim Deitado','grass','#A0A058 #90904C #B2B268 #7C7C40','Capim todo para o mesmo lado, com pontas claras.',.6),
 B('t700_silt','Silte','soft','#8A7450 #7C6846 #9A8460 #6A583A','Terra fina e clara, em ondinhas.',.5),
 B('t700_wind_stone','Pedra de Vento','stone','#C8A878 #B89868 #D8BA8C #A08454','Listras compridas na direção do vento, furinhos.',1.6,family=FAM),
 B('t700_noon_sand','Areia do Meio-Dia','falling','#F0DCA8 #E4CE98 #F8E8BC #D4BC84','Areia muito clara, em linhas.',.5),
 B('t700_blown_ice','Gelo Soprado','ice','#A8B8C8 #98A8BA #BCCAD8 #8494A8','Gelo com cristas afiadas para um lado.',.6),
 B('t700_anchor_log','Tronco-Âncora','wood','#8C7050 #7C6244 #9C8060 #6A5238','Madeira torcida como corda.',2.5,family=WOOD),
 B('t700_flag_leaves','Folha-Bandeira','leaves','#8C9C48 #7C8C3C #A0B05C #687830','Folhas em tira, todas voando para o mesmo lado.',.2)],
[pl('t700_anchor_tree','Árvore-Âncora','Tronco torcido e curvado até quase o chão, copa só do lado sem vento.','Madeira flexível para asa e vela.'),
 pl('t700_spinner','Cata-Vento','Flor de quatro pétalas que gira de verdade.','Plantada perto de um eixo do Create, gira a 4 RPM.'),
 pl('t700_whistle_reed','Junco-Apito','Junco furado que apita conforme o vento.','Avisa rajada; vira flauta.'),
 pl('t700_drag_wheat','Trigo de Arrasto','Espiga que cresce deitada, presa por raiz funda.','Pão.')],
van('t700_wind_stone',rich=('zinc','redstone'),poor=('copper',)),
'''Bisão de Proa|t700_prow_bison|quadruped|grazer|fur|Cabeça em cunha; atrás dele não venta.|Pradaria Deitada
Pipa-Falcão|t700_kite_hawk|glider|predator|skin|Parada no ar sem bater asa; mergulha em quem corre.|Quilhas de Pedra
Rolador de Vento|t700_tumbler|roller|scavenger|shell|Fecha em bola e o vento leva; volta a pé.|Pradaria Deitada
Andorinha-Seta|t700_arrow_swift|bird|grazer|fur|Dorme voando.|Pradaria Deitada
Lagarto de Sotavento|t700_lee_lizard|serpent|predator|skin|Mora na única sombra do vento, onde você quer acampar.|Quilhas de Pedra
Lateral Fincado|t700_staked_crab|crab|guardian|shell|Finca as patas e segura até um carro.|Dunas do Meio-Dia
Verme de Duna Reta|t700_dune_borer|burrower|predator|shell|Só anda a favor do vento.|Dunas do Meio-Dia_
Marmota-Apito|t700_whistle_marmot|squat|grazer|skin|Apita antes da rajada, todas juntas.|Pradaria Deitada
Miúdo de Fio|t700_thread_mite|swarm_mite|swarm|shell|Voa preso num fio de seda, aos milhares.|Pradaria Deitada
Casa-Quilha|t700_keel_snail|snail|grazer|shell|Concha em forma de barco virado.|Quilhas de Pedra
Foca de Gelo Soprado|t700_blown_seal|quadruped|grazer|fur|Desliza de barriga, empurrada.|Gelo do Fim de Tarde''',
[hz('t700_great_gust','Rajada Grande','A cada 8 a 14 minutos, por 40 s','Empurra 4 blocos por segundo; arranca tocha e planta alta.','O junco-apito sobe de nota e as marmotas somem, 15 s antes.','Atrás de crista, agachado, ou com `tether_reel`.'),
 hz('t700_sand_wall','Lixa','Nas dunas, com a Rajada','1 de dano por segundo e armadura gastando.','A linha da duna some.','Cavar 2 blocos ou capacete fechado.')],
[stt('t700_mill_town','Vila dos Moinhos','Sete moinhos de pedra ainda girando, engrenagens de madeira e nenhuma pessoa.','1 a cada 250 chunks',['create:andesite_alloy','create:cogwheel','star_chart_fragment'],'t700_bent_prairie'),
 stt('t700_singing_wall','Muro que Canta','Muro de 60 blocos cheio de furos. Tapando os certos, ele toca uma melodia.','1 a cada 400 chunks',['minecraft:redstone','star_chart_fragment'],'t700_yardang_fields')],
dict(item='still_feather',where='No ninho da Pipa-Falcão, na ponta da crista mais alta; 1 a cada 200 chunks.',use='Na mão, corta o vento em volta e deixa planar 60 blocos sem élitro.',look='Pena cinza que não se mexe nunca, nem na mão.'),
'Real: 1,14 vez o raio da Terra, ano de 37 dias, a uns 101 anos-luz, provavelmente com uma face sempre virada para a estrela. Ar, vento e vida são inventados.',
'Uma nota longa de órgão de vento que nunca acaba, e a melodia por cima.',dict(item='music_disc_toi_700d',structure='t700_singing_wall',where='O Muro solta o disco quando a melodia toca certa.'),home=True)

world('teegarden_b','Teegarden b',"Teegarden's Star b",'teegarden','teegarden_star',5,
'O vizinho escondido: um mundo morno debaixo de uma estrela que quase não se vê.',
'Parece noite com um sol pendurado, grande e escuro como brasa coberta. Aí seus olhos se acostumam e o pântano inteiro está aceso.',
(4300,5,285,0),1.05,0,A(True,1.3,0.1,'Bolhas, insetos graves, água pingando em água.',{'N2':72,'O2':25,'CO2':2,'CH4':1}),(28,-6),1,
sky('#1C1420','#8C3828','#5C2C2C',14,'#8C3828 #4C1C28',2.4,'Anã vermelha muito fraca: disco enorme, escuro, vermelho.'),
'Quase preto visto de cima, com uma teia de luz verde-azulada seguindo os rios.','#0E0C12 #241C24 #3C2C30 #6C3C30 #48C0A0 #C8F0C0',
dict(y=[-64,320],base_y=64,amplitude=30,recipe='Pântano morno em patamares baixos, com poças ligadas por canais. Vulcões baixinhos de 25 blocos com lama quente. Bosques de árvores de raiz aérea em arco. No lado da noite, gelo fino sobre água preta.',caves='Tubos de lava baixos, meio cheios de água acesa.'),
[bio('tee_ember_marsh','Brejo de Brasa',.4,'tee_black_peat','tee_dark_tuff','poças acesas, canais, bolhas de gás','noite viva',water_y=63),
 bio('tee_arch_mangrove','Mangue em Arco',.27,'tee_root_mat','tee_black_peat','raízes em arco de 8 blocos, frutas de luz','catedral'),
 bio('tee_mud_volcanoes','Vulcõezinhos',.18,'tee_dark_tuff','tee_dark_tuff','cones de lama, enxofre, água quente','borbulhante'),
 bio('tee_night_ice','Gelo Fino',.15,'tee_thin_ice','tee_black_peat','gelo transparente, luz passando por baixo','não corra',temperature={'day':-22,'night':-22})],
[B('tee_black_peat','Turfa Negra','grass','#241C24 #1C161C #30262E #48C0A0','Turfa preta com fiapos verde-água acesos.',.6),
 B('tee_root_mat','Tapete de Raiz','soft','#3C2C30 #302428 #4A383A #6C3C30','Raízes finas trançadas.',.6),
 B('tee_dark_tuff','Tufo Escuro','stone','#4A3C40 #3E3236 #584A4C #30282C','Pedra de cinza com furos e grãos vermelhos.',1.4,family=FAM),
 B('tee_thin_ice','Gelo Fino','ice','#4C6470 #405660 #5C7682 #34464E','Gelo escuro e transparente; racha sob quem corre.',.3),
 B('tee_arch_log','Tronco em Arco','wood','#5C3830 #4E2E28 #6C463C #3E2420','Madeira avermelhada, úmida, com liquens acesos.',2.0,family=WOOD),
 B('tee_lantern_leaves','Folha-Lanterna','leaves','#28343A #202A30 #34444A #48C0A0','Folhas quase pretas com pontas acesas.',.2)],
[pl('tee_arch_tree','Mangue-Arco','Raízes em arco que levantam o tronco a 8 blocos do chão.','Madeira que não apodrece na água.'),
 pl('tee_light_fruit','Fruta-Luz','Fruta redonda verde-água pendurada em fio.','Comida e lâmpada.'),
 pl('tee_peat_rice','Arroz de Turfa','Haste preta com grãos acesos.','Comida; cresce em água sem sol.'),
 pl('tee_ember_lily','Vitória-Brasa','Folha redonda de 3 blocos boiando.','Aguenta uma pessoa; ponte natural.')],
van('tee_dark_tuff',rich=('redstone','coal'),poor=('diamond',)),
'''Búfalo de Turfa|tee_peat_buffalo|quadruped|grazer|skin|Anda com lodo até o peito; dá leite aceso.|Brejo de Brasa
Garça-Lampião|tee_lamp_heron|bird|grazer|fur|Fica parada numa perna só com a luz do papo acesa.|Mangue em Arco
Sapo-Sino|tee_bell_frog|squat|ambusher|skin|O coro inteiro para quando algo grande chega.|Brejo de Brasa
Peixe-Vela|tee_candle_fish|shoal_fish|swarm|translucent|A luz das poças é ele.|Brejo de Brasa~
Jacaré-Tronco|tee_log_gator|serpent|predator|shell|Boia igual a um tronco em arco caído.|Brejo de Brasa~
Libélula-Remo|tee_oar_dragonfly|glider|predator|skin|Muito oxigênio: 2 blocos de asa. Caça vaga-lume.|Mangue em Arco
Caranguejo-Raiz|tee_root_crab|crab|scavenger|shell|Poda raiz e abre caminho.|Mangue em Arco
Mosquito-Fole|tee_bellows_mite|swarm_mite|swarm|shell|Só pica quem está quente.|Brejo de Brasa
Casa de Lama|tee_mud_snail|snail|grazer|shell|Mora na beira do vulcãozinho.|Vulcõezinhos
Olho de Baixo|tee_under_eye|long_fish|predator|translucent|Segue você por baixo do gelo.|Gelo Fino~
Torrão|tee_mud_golem|golem|guardian|stone|Lama seca em cima, mole por dentro.|Vulcõezinhos''',
[hz('tee_gas_pocket','Bolha de Metano','Fogo perto de bolhas','Explosão de 3 blocos.','Bolhas em fila e cheiro avisado no visor.','Usar fruta-luz em vez de tocha no brejo.'),
 hz('tee_thin_ice_crack','Gelo que Racha','Correr sobre gelo fino','Abre e você cai na água a 2 °C.','Linhas brancas saem do seu pé.','Andar agachado.')],
[stt('tee_stilt_village','Vila de Palafita','Casas redondas em cima dos arcos, redes de pesca com luzes ainda acesas.','1 a cada 250 chunks',['minecraft:cod','minecraft:lead','star_chart_fragment'],'tee_arch_mangrove'),
 stt('tee_dim_observatory','Observatório do Escuro','Cúpula virada para longe do sol. O mapa na parede mostra a Terra com um círculo.','1 a cada 400 chunks',['minecraft:spyglass','signal_recorder','star_chart_fragment'],'tee_mud_volcanoes')],
dict(item='night_eye',where='Dentro do Olho de Baixo mais velho, um por lago de gelo; 1 a cada 250 chunks.',use='No capacete, dá visão no escuro para sempre e mostra bichos quentes através de parede fina.',look='Esfera preta com íris verde-água.'),
"Real: a 12,5 anos-luz, ano de 4,9 dias, massa de pelo menos 1,05 a 1,16 da Terra. A estrela é tão fraca que só foi achada em 2003. Ar e vida são inventados.",
'Baixo elétrico macio, gotas de água e um coro de sapos afinado.',dict(item='music_disc_teegarden_b',structure='tee_dim_observatory',where='No pé do telescópio.'),home=True)

world('kepler_62f','Kepler-62 f','Kepler-62 f','kepler_62','kepler_62_star',6,
'Um oceano gelado com fumaça no horizonte: ilhas de vulcão, icebergs e baleias.',
'Tudo é mar e névoa. Então a névoa sobe, e o que parecia uma serra solta um jato de água e mergulha.',
(8800,267,312,17),1.1,30000,A(False,3.0,0.5,'Mar batendo em gelo, buzina funda de baleia, vapor.',{'N2':52,'CO2':41,'O2':6,'Ar':1}),(4,-16),0,
sky('#5C7C94','#D0D4CC','#B8C4C4',14,'#E0A070 #7C6C84',0.75,'Estrela pequena, pálida, alaranjada.'),
'Azul-chumbo com manchas brancas à deriva e três colunas de fumaça.','#1C2830 #2E4654 #54707C #A8BCC0 #E4ECEA #D86030',
dict(y=[-64,320],base_y=48,amplitude=60,recipe='Mar no y 66 cobrindo três quartos do mundo, fundo de 20 a 60. Ilhas de vulcão em cone, em arco, com praia de areia preta. Icebergs grandes de topo chato. Fundo com chaminés e floresta de algas gigantes.',caves='Tubos de lava alagados que ligam ilhas por baixo.'),
[bio('k62_iceberg_sea','Mar de Icebergs',.5,'k62_sea_floor','k62_pillow_basalt','mar frio, icebergs, baleias','imenso',water_y=66),
 bio('k62_kelp_forest','Mata de Alga',.2,'k62_sea_floor','k62_pillow_basalt','algas de 40 blocos, luz verde','submerso e calmo',water_y=66),
 bio('k62_volcano_arc','Arco de Fogo',.2,'k62_black_sand','k62_pillow_basalt','cones, fontes quentes, praia preta','quente no meio do frio',temperature={'day':18,'night':6}),
 bio('k62_moss_isles','Ilhas de Musgo',.1,'k62_sea_moss','k62_pillow_basalt','musgo alto, ninhos, neblina','verde inesperado')],
[B('k62_black_sand','Areia Preta','falling','#2C2C30 #242428 #38383C #4A4A4E','Areia de basalto com brilho.',.5),
 B('k62_sea_floor','Fundo de Mar','soft','#4C5C5C #405050 #5A6A68 #344242','Lodo cinza com conchinhas.',.5),
 B('k62_pillow_basalt','Basalto-Almofada','stone','#3C4448 #323A3E #4A5256 #282E32','Bolhas de lava esfriada, uma em cima da outra.',2.0,family=FAM),
 B('k62_sea_moss','Musgo de Mar','grass','#6C8450 #5E7644 #7E9660 #4E6238','Musgo fofo e molhado.',.5),
 B('k62_berg_ice','Gelo de Iceberg','ice','#CCE0E8 #BCD2DC #DCECF2 #A4BECA','Gelo branco-azulado com faixas.',.6)],
[pl('k62_giant_kelp','Alga-Torre','Alga de 40 blocos com bolsas de ar.','Comida, corda e oxigênio.'),
 pl('k62_island_moss','Musgo Alto','Musgo que chega à cintura.','Cama macia; adubo.'),
 pl('k62_vent_coral','Coral de Chaminé','Coral laranja em volta da água quente.','Tinta; indica calor.')],
van('k62_pillow_basalt',rich=('redstone','gold'),poor=('coal',)),
'''Baleia-Serra|k62_ridge_whale|leviathan|giant|skin|As costas parecem ilha; há musgo nelas.|Mar de Icebergs~
Foca-Bigode|k62_whisker_seal|quadruped|grazer|fur|Toma sol na praia preta e avisa da erupção.|Arco de Fogo
Papagaio de Gelo|k62_ice_puffin|bird|grazer|fur|Faz ninho no musgo e traz peixe.|Ilhas de Musgo
Arenque-Faísca|k62_spark_herring|shoal_fish|swarm|skin|Cardume que acende junto.|Mar de Icebergs~
Tubarão-Quilha|k62_keel_shark|long_fish|predator|skin|Corta o gelo por baixo com a nadadeira.|Mar de Icebergs~
Caranguejo de Chaminé Velha|k62_vent_crab|crab|guardian|shell|Defende a chaminé mais quente.|Mata de Alga
Polvo-Alga|k62_kelp_drifter|floater|grazer|translucent|Imita uma alga; a única que nada contra a corrente.|Mata de Alga~
Lesma-Vulcão|k62_volcano_snail|snail|grazer|stone|Concha de basalto; sobe o cone para dormir.|Arco de Fogo
Serpente de Tubo|k62_tube_serpent|serpent|predator|shell|Mora nos tubos alagados entre as ilhas.|Mata de Alga~
Rã de Musgo|k62_moss_frog|squat|grazer|skin|Do tamanho de uma unha; aos milhares, o musgo pula.|Ilhas de Musgo
Pulga de Praia|k62_beach_mite|swarm_mite|swarm|shell|Limpa o que o mar traz.|Arco de Fogo''',
[hz('k62_berg_roll','Iceberg que Vira','Construir ou minerar demais de um lado','O iceberg gira e joga tudo no mar.','Range e inclina 1 bloco por 20 s antes.','Minerar dos dois lados; ficar perto do centro.'),
 hz('k62_eruption','Erupção de Ilha','A cada 6 a 12 dias, uma ilha por vez','Cinza e pedra quente num raio de 60 blocos.','As focas entram todas na água 90 s antes.','Ir para a água ou para outra ilha.')],
[stt('k62_whaler_pier','Cais Virado','Cais de madeira de cabeça para baixo sob um iceberg que virou.','1 a cada 300 chunks',['minecraft:heart_of_the_sea','minecraft:lantern','star_chart_fragment'],'k62_iceberg_sea'),
 stt('k62_volcano_forge','Forja da Ilha','Bigorna, fole e canal de lava dentro de um cone apagado.','1 a cada 350 chunks',['minecraft:iron_ingot','minecraft:gold_ingot','star_chart_fragment'],'k62_volcano_arc')],
dict(item='whale_song_shell',where='Nas costas da Baleia-Serra mais velha, crescida no musgo; 1 a cada 300 chunks de mar.',use='Tocada debaixo d\'água, chama uma baleia que carrega você e a carga para onde olhar.',look='Concha comprida, cinza por fora e laranja por dentro.'),
'Real: 1,41 vez o raio da Terra, ano de 267 dias, a uns 980 anos-luz; precisaria de muito gás carbônico para não congelar. Pode ser um mundo de oceano. Vida inventada.',
'Baleias em duas vozes sobre harmônio e ondas.',dict(item='music_disc_kepler_62f',structure='k62_whaler_pier',where='Pregado na tábua mais funda do Cais Virado.'),home=False)

# ---- sistemas
def gal(ra,de,d):
    ra,de=math.radians(ra),math.radians(de);ag,dg,ln=math.radians(192.85948),math.radians(27.12825),math.radians(122.93192)
    b=math.asin(math.sin(de)*math.sin(dg)+math.cos(de)*math.cos(dg)*math.cos(ra-ag))
    l=ln-math.atan2(math.cos(de)*math.sin(ra-ag),math.sin(de)*math.cos(dg)-math.cos(de)*math.sin(dg)*math.cos(ra-ag))
    return [round(d*v,2) for v in(math.cos(b)*math.cos(l),math.sin(b),math.cos(b)*math.sin(l))]
S=json.loads((U/'sistemas.json').read_text())
Y=[('kepler_452','Kepler-452',1800,296.004,44.277,6,'G2V',5757,'#FFF0C8',1260,'O nosso Sol, um pouco mais velho e mais aceso.','Outra Terra, 1,5 bilhão de anos adiantada.','kepler_452b'),
('kepler_442','Kepler-442',1196,285.367,39.280,6,'K5V',4402,'#FFC078',900,'Laranja de fim de tarde.','Talvez melhor para a vida do que a nossa casa.','kepler_442b'),
('kepler_186','Kepler-186',579,298.653,43.955,6,'M1V',3755,'#FF8858',720,'Laranja-escuro, dá para olhar direto.','O primeiro do tamanho certo, com a luz errada.','kepler_186f'),
('toi_700','TOI-700',101.6,97.096,-65.579,6,'M2V',3480,'#FF9464',620,'Vermelho calmo, quase sem clarões.','Um planeta com o cabelo sempre para o mesmo lado.','toi_700d'),
('teegarden','Estrela de Teegarden',12.5,43.269,16.865,5,'M7V',3034,'#D8482C',420,'Brasa coberta. Some do céu a poucos anos-luz.','Tão perto, e ninguém tinha visto até 2003.','teegarden_b'),
('kepler_62','Kepler-62',981,283.213,45.350,6,'K2V',4925,'#FFD49C',960,'Pequena e pálida.','Mar até onde a vista alcança.','kepler_62f')]
new=[]
for i,n,d,ra,de,t,sp,k,c,r,lk,hook,wd in Y:
    new.append(dict(id=i,name=dict(pt=n,en=n if i!='teegarden' else "Teegarden's Star"),kind='single',distance_ly=d,map_xyz=gal(ra,de,d),tier=t,stars=[dict(id=i+'_star',name=n,spectral=sp,temperature_k=k,color=c,radius_u=r,look=lk)],worlds=[wd],scenery_bodies=[],hook=hook,nav_note='Aparece no mapa quando um `long_eye` ou telescópio aponta para ele, ou depois que ele vira o novo mundo de partida.',easter_eggs=[]))
ids={x['id'] for x in new};S['systems']=[x for x in S['systems'] if x['id'] not in ids]+new
S['earth_cousins']=dict(note='Planetas primos da Terra, do mais parecido ao menos. Quando o Overworld é destruído por uma incursão, o primeiro desta lista que ainda existir vira o novo mundo de partida: quem morre no espaço ou sem cama nasce nele. Se todos sumirem, vale o refúgio gerado mais perto do Sol.',
 order=[dict(world=a,arrival=b) for a,b in(('kepler_452b','Ao lado da Segunda Casa, no Prado Oliva, em chão plano de dia.'),('kepler_442b','Numa clareira da Mata de Cobre.'),('kepler_186f','Ao lado de um Pouso Quente, nas Fontes de Brasa.'),('toi_700d','Atrás de uma crista, na Pradaria Deitada, sem vento.'),('teegarden_b','Numa Vila de Palafita.'))],
 rules=['O mundo de partida precisa de ar respirável, madeira, comida e todos os minérios comuns do jogo, mais zinco e bauxita: dá para recomeçar do zero até a primeira nave.','Vale para o servidor inteiro, uma vez decidido; fica salvo.','Portal do Nether aceso no novo mundo de partida funciona como no Overworld e volta para lá.','No lugar da Terra fica um buraco negro pequeno, de 60 u de raio. A Lua continua no lugar e segue pousável.','A bússola comum e o `home_beacon` sem cama passam a apontar para o ponto de partida novo.'])
dump(U/'sistemas.json',S)
p=G/'estrelas.json';s=p.read_text();m=re.search(r'"reserved":\s*(\[\[.*?\]\])',s,re.S);r=json.loads(m[1])
for x in new:
    c=[math.floor(v/8) for v in x['map_xyz']]
    if c not in r:r.append(c)
s=s.replace(m[0],'"reserved":'+json.dumps(r));p.write_text(s)
# ---- itens
it=json.loads((U/'itens.json').read_text());hv={i['id'] for i in it['items']}
for a in('elder_acorn','amber_honey','hearth_pearl','still_feather','night_eye','whale_song_shell'):
    w=next(w for w in ws.values() if w.get('rare',{}).get('item')==a)
    nm={'elder_acorn':('Noz Anciã','Elder Acorn','#8A5C30'),'amber_honey':('Mel de Âmbar','Amber Honey','#F0A030'),'hearth_pearl':('Pérola-Lareira','Hearth Pearl','#E07040'),'still_feather':('Pena Parada','Still Feather','#A0A4A8'),'night_eye':('Olho da Noite','Night Eye','#48C0A0'),'whale_song_shell':('Concha de Baleia','Whale Song Shell','#7C8C94')}[a]
    if a not in hv:it['items'].append(dict(id=a,name=dict(pt=nm[0],en=nm[1]),color=nm[2],group='raro',stack=16,use=w['rare']['use'],**{'from':[w['id']]},rarity='epic',look=w['rare']['look']))
for x in new:
    w=ws[x['worlds'][0]];a=w['disc']['item']
    if a not in hv:it['items'].append(dict(id=a,name=dict(pt='Sinfonia: '+w['name']['pt'],en='Symphony: '+w['name']['en']),color=w['palette'][3],group='disco',stack=1,use='O único disco deste mundo. '+w['disc']['where'],**{'from':[w['id']]}))
dump(U/'itens.json',it)
r=json.loads((G/'raros.json').read_text())
if not any(o['id']=='gen_lapis_ore' for o in r['common_ores']):
    c=dict(next(o for o in r['common_ores'] if o['id']=='gen_gold_ore'));c.update(id='gen_lapis_ore',drops='minecraft:lapis_lazuli',color='#345EC3',weight=3);r['common_ores'].insert(4,c)
    c=dict(next(o for o in r['common_ores'] if o['id']=='gen_copper_ore'));c.update(id='gen_coal_ore',drops='minecraft:coal',color='#2E2E2E',weight=4,pressure=[0.3,100],temperature=[-60,120]);r['common_ores'].insert(4,c)
    dump(G/'raros.json',r)
print({x['id']:x['map_xyz'] for x in new},len(ws))
