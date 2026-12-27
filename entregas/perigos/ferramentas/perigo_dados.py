"""Lang, loot and tags of dev.spacecraft.peril. usage: perigo_dados.py RESOURCES_DIR"""
import json,os,sys
R=sys.argv[1]; D=R+'/data/spacecraft/'; N='spacecraft:'
def J(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=1,ensure_ascii=False)
it=lambda n,w=1,a=None,**k:{'type':'minecraft:item','name':n if ':' in n else N+n,'weight':w,**({'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':a[0],'max':a[1]}}]} if a else {}),**k}
none=lambda w:{'type':'minecraft:empty','weight':w}
pool=lambda r,*e,**k:{'rolls':{'type':'minecraft:uniform','min':r[0],'max':r[1]} if isinstance(r,tuple) else r,'entries':list(e),**k}
gear=lambda w:{'type':'minecraft:tag','name':N+'wreck_salvage','expand':True,'weight':w}
B=['wreck_plating','scorched_wreck_plating','striped_wreck_plating','wreck_panel','wreck_deck','wreck_girder','wreck_vent','dead_console','failing_lamp','wreck_locker']
for b in B: J(D+f'loot_table/blocks/{b}.json',{'type':'minecraft:block','pools':[pool(1,it(b),conditions=[{'condition':'minecraft:survives_explosion'}])]})
J(D+'loot_table/chests/wreck_locker.json',{'type':'minecraft:chest','pools':[
 pool((2,5),it('minecraft:iron_ingot',8,(2,7)),it('minecraft:copper_ingot',8,(3,9)),it('minecraft:redstone',6,(3,10)),it('minecraft:bread',6,(1,4)),it('minecraft:dried_kelp',5,(3,9)),it('minecraft:glass_bottle',3,(1,3)),it('minecraft:string',4,(1,5)),it('minecraft:leather',4,(1,4)),it('minecraft:paper',4,(1,5)),it('ilmenite',5,(1,4)),it('sodium_salt',4,(1,4)),it('raw_cobalt',3,(1,3))),
 pool(1,none(6),gear(3),it('minecraft:clock',2),it('minecraft:spyglass',1),it('helium3_dust',2,(1,3)),it('raw_tungsten',2,(1,2)))]})
J(D+'loot_table/chests/wreck_captain.json',{'type':'minecraft:chest','pools':[
 pool((3,5),it('minecraft:gold_ingot',6,(2,6)),it('minecraft:diamond',4,(1,3)),it('helium3_dust',5,(2,5)),it('raw_platinum',4,(1,4)),it('raw_iridium',2,(1,2)),it('lunar_tear',2),it('mars_opal',2),it('minecraft:golden_carrot',4,(2,6))),
 pool(1,it('motion_tracker',3),it('minecraft:compass',2),it('minecraft:spyglass',2),it('pallasite_gem',1),none(3)),
 pool(1,none(9),it('music_disc_uncharted',1))]})
J(D+'loot_table/gameplay/castaway_gift.json',{'type':'minecraft:gift','pools':[pool(2,it('motion_tracker',3),it('raw_iridium',2,(1,3)),it('helium3_dust',4,(3,6)),it('minecraft:diamond',3,(2,4)),it('pallasite_gem',2),it('lunar_tear',3),it('raw_platinum',3,(2,5)))]})
loot={'function':'minecraft:enchanted_count_increase','enchantment':'minecraft:looting','count':{'type':'minecraft:uniform','min':0,'max':1}}
def ent(n,*p): J(D+f'loot_table/entities/{n}.json',{'type':'minecraft:entity','pools':list(p)})
def drop(n,a,w=1): e=it(n,w,a); e['functions'].append(loot); return e
ent('hull_ripper',pool(1,drop('ripper_hook',(1,3))),pool(1,drop('raw_tungsten',(0,3))))
ent('star_eater',pool(1,drop('starless_hide',(4,8))),pool(1,drop('raw_iridium',(2,5))),pool(1,drop('pallasite_gem',(1,3))))
ent('wreck_stowaway',pool(1,drop('minecraft:sculk',(1,4))),pool(1,none(4),it('motion_tracker')))
ent('raider',pool(1,drop('minecraft:copper_ingot',(0,3))),pool(1,none(3),drop('minecraft:gold_nugget',(2,7),2),drop('helium3_dust',(1,2))))
ent('raider_captain',pool(1,drop('minecraft:gold_ingot',(2,5))),pool(1,drop('raw_platinum',(1,3)),it('minecraft:diamond',1,(1,3))),pool(1,none(1),it('motion_tracker')))
ent('raider_skiff',pool(1,drop('minecraft:iron_ingot',(5,12))),pool(1,drop('minecraft:copper_ingot',(4,10))),pool(1,none(1),gear(1)))
ent('castaway')
opt=lambda *a:[{'id':N+x,'required':False} for x in a]
J(D+'tags/item/wreck_salvage.json',{'values':['minecraft:iron_ingot']+opt('oxygen_canister','fuel_canister','repair_plate','ship_welder','space_ration','oxygen_filter','oxygen_candle','battery_cell')})
J(D+'tags/item/castaway_air.json',{'values':opt('oxygen_canister','oxygen_candle','oxygen_tank')})
MOBS=['hull_ripper','star_eater','wreck_stowaway','raider','raider_captain','raider_skiff','castaway']
p=D+'tags/entity_type/vacuum_native.json'; o=json.load(open(p)) if os.path.exists(p) else {'values':[]}
o['values']+=[N+m for m in MOBS if N+m not in o['values']]; J(p,o)
J(D+'recipe/motion_tracker.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' A ','CGC','CRC'],'key':{'A':{'item':'minecraft:amethyst_shard'},'C':{'item':'minecraft:copper_ingot'},'G':{'item':'minecraft:glass_pane'},'R':{'item':'minecraft:redstone'}},'result':{'id':N+'motion_tracker','count':1}})
for t,v in (('mineable/pickaxe',B),('needs_iron_tool',[b for b in B if b not in('wreck_panel','failing_lamp')])):
    p=R+f'/data/minecraft/tags/block/{t}.json'; o=json.load(open(p)) if os.path.exists(p) else {'values':[]}
    o['values']+= [N+b for b in v if N+b not in o['values']]; J(p,o)
E_='entity.spacecraft.'; L={}
def l(k,pt,en): L[k]=(pt,en)
for i,p,e in (('hull_ripper','Rasga-Casco','Hull Ripper'),('star_eater','Apaga-Estrelas','Star Eater'),('wreck_stowaway','Clandestino','Stowaway'),('raider','Saqueador','Raider'),('raider_captain','Capitão Saqueador','Raider Captain'),('raider_skiff','Gralha','Magpie'),('castaway','Náufrago','Castaway')):
    l(E_+i,p,e); l(f'item.spacecraft.{i}_spawn_egg','Ovo gerador de '+p,e+' Spawn Egg')
l(E_+'raider_bolt','Rebite','Rivet')
for i,p,e in (('wreck_plating','Casco Gasto','Worn Hull Plating'),('scorched_wreck_plating','Casco Queimado','Scorched Hull Plating'),('striped_wreck_plating','Casco com Faixa','Striped Hull Plating'),('wreck_panel','Forro de Cabine','Cabin Padding'),('wreck_deck','Piso de Nave','Ship Deck'),('wreck_girder','Viga de Nave','Ship Girder'),('wreck_vent','Duto Arrombado','Broken Vent'),('dead_console','Painel Morto','Dead Console'),('failing_lamp','Lâmpada Falhando','Failing Lamp'),('wreck_locker','Armário de Bordo','Ship Locker')): l('block.spacecraft.'+i,p,e)
l('item.spacecraft.ripper_hook','Gancho de Rasga-Casco','Hull Ripper Hook'); l('item.spacecraft.starless_hide','Couro sem Estrelas','Starless Hide'); l('item.spacecraft.motion_tracker','Rastreador de Movimento','Motion Tracker')
l('spacecraft.tracker.none','Nada se move','Nothing is moving'); l('spacecraft.tracker.near','%s  algo se move a %s m','%s  something moves %s m away')
S='spacecraft.raider.'
l(S+'radio','[Rádio] %s','[Radio] %s')
l(S+'hail_1','Nave pequena, espaço grande. Abra o porão e ninguém se machuca.','Small ship, big space. Open the hold and nobody gets hurt.')
l(S+'hail_2','Aqui é a Gralha. A gente gosta de coisa que brilha. O que você tem aí?','This is the Magpie. We like shiny things. What have you got?')
l(S+'hail_3','Pedágio. Não procure a placa, o pedágio somos nós.','Toll road. Do not look for the sign, we are the toll.')
l(S+'hail_captain','Você sabe quem eu sou. Então já sabe como isso termina se disser não.','You know who I am. So you know how this ends if you say no.')
l(S+'pay','[Entregar as %s pilhas mais valiosas]','[Hand over your %s most valuable stacks]')
l(S+'hurry','Meu dedo está ficando cansado em cima deste botão.','My finger is getting tired on this button.')
l(S+'thanks','Um prazer negociar. Boa viagem, e cuidado com os bandidos.','A pleasure doing business. Safe travels, and watch out for bandits.')
l(S+'refused','Então vamos buscar nós mesmos.','Then we will come and get it ourselves.')
l(S+'flee','Não vale o conserto! Vamos embora!','Not worth the repairs! Pull out!')
l(S+'board','Motor morto. Preparem os ganchos, vamos entrar.','Engine is dead. Ready the hooks, we are going in.')
l(S+'cutting','Estão cortando o casco. Saia e enfrente, ou fique e pague.','They are cutting through the hull. Go out and fight, or stay and pay.')
l(S+'robbed','Já temos o que viemos buscar. Boa sorte com o motor.','We have what we came for. Good luck with that engine.')
l(S+'empty','Porão vazio? Tanto trabalho por nada.','Empty hold? All that work for nothing.')
l(S+'nobody','Ninguém está cobrando nada de você agora.','Nobody is asking you for anything right now.')
S='spacecraft.castaway.'
for i,p,e in ((1,'Ar... ou comida. Qualquer coisa. Por favor.','Air... or food. Anything. Please.'),(2,'Só mais um pouco. Eu racionei por tanto tempo.','Just a little more. I have rationed for so long.'),(3,'Contei quatrocentos dias. Depois parei de contar.','I counted four hundred days. Then I stopped counting.')): l(S+f'need_{i}',p,e)
l(S+'done','Consigo respirar. Tome, guardei isto para quem viesse.','I can breathe. Here, I kept this for whoever came.')
for i,p,e in ((1,'Você é a primeira voz que ouço em um ano.','Yours is the first voice I have heard in a year.'),(2,'Fico aqui. Agora dá para consertar o rádio.','I will stay. Now I can fix the radio.'),(3,'Se vir algo grande tapar as estrelas, desligue os motores.','If something big blocks out the stars, cut your engines.')): l(S+f'thanks_{i}',p,e)
for i,p,e in ((1,'Que bom que você veio. Eles também acham.','So good of you to come. They think so too.'),(2,'Desculpa. Eles prometeram me levar para casa.','Sorry. They promised to take me home.'),(3,'Não olhe para trás ainda.','Do not look behind you yet.')): l(S+f'bait_{i}',p,e)
S='spacecraft.wreck.'
l(S+'signal','[Rádio] %s','[Radio] %s'); l(S+'range','%s  sinal a %s m %s','%s  signal at %s m %s')
for i,p,e in ((1,'...alguém na escuta? Repito, alguém na escuta? Estamos sem...','...does anyone copy? I repeat, does anyone copy? We have no...'),(2,'Sinal automático de socorro. Mensagem gravada há onze anos.','Automatic distress signal. Message recorded eleven years ago.'),(3,'Só estática, e debaixo dela uma batida que se repete a cada três segundos.','Only static, and under it a knock that repeats every three seconds.'),(4,'...não abram a porta do porão. Quem ouvir isto, não abra a...','...do not open the hold door. Whoever hears this, do not open the...')): l(S+f'signal_{i}',p,e)
l('spacecraft.log.title','Diário de Bordo','Ship\'s Log')
logs={'impact':(('Dia 41\n\nTudo calmo. A horta deu três tomates. Votamos quem come. O Ivo ganhou e dividiu.','Dia 43\n\nUma pedra do tamanho de um punho. Entrou por um lado e saiu pelo outro. Não deu tempo de ouvir.','Dia 43, noite\n\nFechei a porta do corredor. O ar dá para um. Vou deixar a luz do mastro acesa, caso alguém'),
 ('Day 41\n\nAll quiet. The garden gave three tomatoes. We voted on who eats. Ivo won and shared.','Day 43\n\nA rock the size of a fist. In one side and out the other. No time to hear it.','Day 43, night\n\nI sealed the corridor door. There is air for one. I will leave the mast light on, in case someone')),
'raided':(('Dia 12\n\nUma nave remendada pediu para encostar. Disseram que estavam sem água.','Dia 12, tarde\n\nNão estavam sem água.','Dia 13\n\nEstão cortando a porta. Escondi o que pude no armário da ponte, atrás do'),
 ('Day 12\n\nA patched-up ship asked to come alongside. They said they were out of water.','Day 12, afternoon\n\nThey were not out of water.','Day 13\n\nThey are cutting through the door. I hid what I could in the bridge locker, behind the')),
'gnawed':(('Dia 88\n\nBarulho no casco. A Lena diz que é o metal esfriando.','Dia 90\n\nO metal esfria sempre no mesmo lugar, e mastiga.','Dia 91\n\nGirar a nave soltou um deles. São mais. Dá para ver a luz dos olhos pela'),
 ('Day 88\n\nNoise on the hull. Lena says it is the metal cooling.','Day 90\n\nThe metal always cools in the same spot, and it chews.','Day 91\n\nSpinning the ship threw one off. There are more. I can see the light of their eyes through the')),
'silent':(('Dia 200\n\nFalta uma pessoa na contagem. Contamos de novo. Falta mesmo.','Dia 203\n\nEle não gosta de luz. Colocamos lâmpadas em tudo. As lâmpadas estão acabando.','Dia 205\n\nFalta uma pessoa na contagem. Só tem eu contando. A lâmpada do porão acabou de'),
 ('Day 200\n\nWe are one short in the head count. Counted again. Still one short.','Day 203\n\nIt does not like light. We put lamps everywhere. We are running out of lamps.','Day 205\n\nOne short in the head count. I am the only one counting. The lamp in the hold just')),
'lure':(('Se você está lendo isto, veio pelo sinal.','Todo mundo vem pelo sinal.','Olhe pela janela.'),('If you are reading this, you came for the signal.','Everyone comes for the signal.','Look out the window.'))}
for f,(p,e) in logs.items():
    for i in range(3): l(f'spacecraft.log.{f}.{i+1}',p[i],e[i])
for f,i in (('pt_br',0),('en_us',1)):
    p=R+f'/assets/spacecraft/lang/{f}.json'; o=json.load(open(p)) if os.path.exists(p) else {}
    o.update({k:v[i] for k,v in L.items()}); J(p,o)
print(len(L),'textos')
