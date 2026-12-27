"""Textos (pt_br e en_us) e modelos de item das naves. Os textos sao pedacos: junte aos lang do mod."""
import json,os
O=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../out/assets/spacecraft/'); PT={}; EN={}
def t(k,p,e): PT[k]=p; EN[k]=e
S=dict(swallow=('Andorinha','Swallow'),hawk=('Gavião','Hawk'),macaw=('Arara','Macaw'),harpy=('Harpia','Harpy'),carcara=('Carcará','Carcará'),beija_flor=('Beija-Flor','Hummingbird'),uirapuru=('Uirapuru','Uirapuru'))
for k,(p,e) in S.items(): t('item.spacecraft.'+k,p,e); t('entity.spacecraft.'+k,p,e)
SL=dict(bow=('Bico','Bow'),wings=('Asas','Wings'),engines=('Motores','Engines'),tail=('Cauda','Tail'),spine=('Costas','Spine'),belly=('Barriga','Belly'))
for k,(p,e) in SL.items(): t('spacecraft.slot.'+k,p,e)
P=[('bow','lance','Bico de Lança','Lance Bow','Antena longa. Viaja um pouco mais rápido no espaço.','Long antenna. Slightly faster in space.'),
('bow','ram','Bico Aríete','Ram Bow','Bater de frente machuca quatro vezes menos a nave, e muito mais o alvo.','Head-on hits hurt the ship four times less, and the target a lot more.'),
('bow','drill','Bico Broca','Drill Bow','Abre túnel em pedra enquanto a nave avança.','Bores through rock as the ship moves.'),
('bow','cannon','Bico Canhão','Cannon Bow','Dois canhões. Atire com o botão de ataque.','Twin cannons. Fire with the attack button.'),
('wings','feather','Asas de Penas','Feather Wings','Curvas muito mais fechadas.','Much tighter turns.'),
('wings','delta','Asas Delta','Delta Wings','Muito mais rápida perto do chão, mais dura nas curvas.','Much faster near the ground, stiffer in turns.'),
('wings','cargo','Asas de Carga','Cargo Wings','O triplo do porão. Fica pesada.','Triple the hold. Heavy.'),
('wings','sail','Asas Vela','Sail Wings','Velas de sol: gasta bem menos, voa devagar no céu.','Solar sails: far less fuel, slow in the sky.'),
('engines','twin','Motor Duplo','Twin Engines','O par de fábrica. Equilibrado.','The stock pair. Balanced.'),
('engines','trio','Motor Triplo','Trio Engines','Arranca como nenhuma outra e bebe na mesma medida.','Unmatched kick, matching thirst.'),
('engines','nuclear','Motor Nuclear','Nuclear Engine','Bebe só hidrogênio líquido e vai muito mais longe com o tanque. Pesado e lento para responder.','Drinks only liquid hydrogen and goes much farther per tank. Heavy and slow to respond.'),
('engines','ring','Anel de Dobra','Warp Ring','O mais rápido de todos no espaço.','The fastest of all in space.'),
('tail','fan','Cauda em Leque','Fan Tail','Ajuda nas curvas.','Helps in turns.'),('tail','fork','Cauda Bifurcada','Forked Tail','Ajuda na velocidade no céu.','Helps speed in the sky.'),
('tail','streamer','Cauda de Fitas','Streamer Tail','Leve e econômica.','Light and thrifty.'),
('spine','crest','Crista','Crest','Protege o computador de bordo.','Protects the flight computer.'),('spine','garden','Jardim','Garden','Uma estufa nas costas: o ar dura três vezes mais.','A greenhouse on its back: air lasts three times longer.'),
('spine','shield','Gerador de Escudo','Shield Generator','Um escudo que segura tiros e volta sozinho.','A shield that stops shots and recharges itself.'),('spine','turret','Torre de Tiro','Gun Turret','Atira sozinha nos inimigos por perto.','Shoots nearby enemies on its own.'),
('belly','booster','Foguetes Auxiliares','Booster Rockets','Cada carga empurra uma subida até o espaço sem gastar o tanque. Recarregue com um foguete auxiliar na mão.','Each charge pushes one climb to space without using the tank. Reload with a solid booster in hand.')]
for s,o,p,e,dp,de in P: t(f'item.spacecraft.uirapuru_{s}_{o}',p,e); t(f'spacecraft.part.uirapuru.{s}.{o}.desc',dp,de)
t('item.spacecraft.uirapuru_belly_none','Vazia','Empty')
t('spacecraft.part.install','Instale na oficina: chave do Create na Uirapuru','Install at the workshop: Create wrench on the Uirapuru')
for k,p,e in [('workshop','Oficina de Naves','Ship Workshop'),('workshop.parts','Peças','Parts'),('workshop.paint','Pintura','Paint'),('workshop.soul','Nome','Name'),('workshop.hull','Casco','Hull'),('workshop.stripe','Faixa','Stripe'),('workshop.detail','Detalhe','Trim'),
('workshop.light','Luzes','Lights'),('workshop.pattern','Desenho','Pattern'),('workshop.name','Nome no casco','Name on the hull'),('workshop.voice','Gênio','Temper'),('workshop.done','Pronto','Done'),('workshop.need','Você não tem esta peça','You do not have this part'),
('workshop.missing','Faltou uma das peças escolhidas','One of the chosen parts is missing'),('workshop.drained','O tanque foi esvaziado: o motor novo usa outro combustível','The tank was drained: the new engine uses another fuel'),('booster.full','Os foguetes auxiliares já estão carregados','The boosters are already loaded'),('booster.loaded','Foguetes auxiliares carregados','Boosters loaded'),('booster.empty','Os foguetes auxiliares queimaram até o fim','The boosters burned out'),('workshop.busy','A nave precisa estar parada e vazia','The ship must be parked and empty'),
('ship.dead','A nave apagou. Conserte %s de casco para ela ligar de novo.','The ship went dark. Repair %s hull to restart it.'),('ship.too_broken','Estragada demais para guardar: conserte metade do casco primeiro','Too damaged to pack up: repair half the hull first'),
('hud.shield','Escudo %s%%','Shield %s%%'),('hud.hull','Casco %s%%','Hull %s%%'),('hud.dead','NAVE APAGADA','SHIP IS DEAD'),('hud.broken.engine','Motor falhando','Engine failing'),('hud.broken.engine.bad','Motor quase perdido','Engine nearly gone'),
('hud.broken.tank','Tanque vazando','Fuel leak'),('hud.broken.tank.bad','Tanque rachado','Tank ruptured'),('hud.broken.computer','Comandos lentos','Sluggish controls'),('hud.broken.computer.bad','Computador queimado','Computer burnt out'),('hud.broken.air','Cabine perdendo ar','Cabin losing air'),('hud.broken.air.bad','Cabine sem ar','No cabin air')]: t('spacecraft.'+k,p,e)
for k,p,e in [('cruise','Espaço','Space'),('low_speed','Céu','Sky'),('thrust','Arranque','Kick'),('turn','Curva','Turn'),('hull','Casco','Hull'),('shield','Escudo','Shield'),('fuel','Tanque','Tank'),('burn','Gasto','Burn'),('cargo','Porão','Hold')]: t('spacecraft.stat.'+k,p,e)
C='white Branco White|black Preto Black|gray Cinza Gray|navy Marinho Navy|blue Azul Blue|teal Turquesa Teal|green Verde Green|lime Limão Lime|yellow Amarelo Yellow|orange Laranja Orange|red Vermelho Red|wine Vinho Wine|pink Rosa Pink|purple Roxo Purple|brown Marrom Brown|gold Ouro Gold|copper Cobre Copper|sand Areia Sand'
for l in C.split('|'): a,b,c=l.split(); t('spacecraft.paint.'+a,b,c)
for l in 'cyan Ciano Cyan|amber Âmbar Amber|red Vermelha Red|green Verde Green|violet Violeta Violet|pink Rosa Pink|white Branca White'.split('|'): a,b,c=l.split(); t('spacecraft.light.'+a,'Luz '+b.lower(),c+' light')
for l in 'plain Liso Plain|racing Corrida Racing|feathers Penas Feathers|jaguar Onça Jaguar|chevron Flechas Chevron|dazzle Quebrado Dazzle|stars Estrelas Stars|marajoara Marajoara Marajoara|fade Degradê Fade'.split('|'): a,b,c=l.split(); t('spacecraft.pattern.'+a,b,c)
for l in 'proud Orgulhosa Proud|coward Medrosa Coward|poet Poeta Poet|joker Debochada Joker|mute Calada Silent'.split('|'): a,b,c=l.split(); t('spacecraft.voice.'+a,b,c)
t('key.spacecraft.missile','Arma pesada da nave','Ship heavy weapon'); t('key.spacecraft.flares','Soltar iscas','Drop flares'); t('key.spacecraft.combat','Postura de combate','Combat stance')
t('spacecraft.hud.missile','MÍSSIL A %s m','MISSILE AT %s m'); t('spacecraft.hud.flares','Iscas [%s]','Flares [%s]'); t('spacecraft.part.install_arm','Monte em qualquer nave: chave do Create na nave parada','Fits any ship: Create wrench on the parked ship')
t('spacecraft.slot.gun','Arma principal','Main weapon'); t('spacecraft.slot.pod','Arma pesada','Heavy weapon'); t('item.spacecraft.ship_gun_none','Vazia','Empty'); t('item.spacecraft.ship_pod_none','Vazia','Empty')
W=[('gun','cannon','Metralhadora','Autocannon','Tiro rápido e certeiro. Esquenta devagar.','Fast and accurate. Heats up slowly.'),('gun','laser','Laser','Laser','Feixe contínuo que põe fogo. Não erra, mas esquenta depressa.','A continuous burning beam. Never misses, heats up fast.'),
('gun','tesla','Canhão de Raios','Lightning Cannon','O raio salta entre até quatro inimigos, queima o computador e rouba o escudo. Alcance curto.','The bolt jumps between up to four enemies, fries computers and drains shields. Short range.'),
('gun','rail','Canhão Elétrico','Railgun','Carrega por um instante e atravessa três alvos. Um tiro certo arranca uma asa.','Charges for a moment, then pierces three targets. One good hit takes a wing off.'),
('pod','missile','Míssil Teleguiado','Guided Missile','Espere a mira travar. Ele persegue até acertar.','Wait for the lock. It chases until it hits.'),('pod','swarm','Enxame de Foguetes','Rocket Swarm','Oito foguetes de uma vez. Bom contra quem desvia.','Eight rockets at once. Good against dodgers.'),
('pod','torpedo','Torpedo','Torpedo','Lento e devastador. Feito para nave grande.','Slow and devastating. Made for big ships.')]
for s_,o_,p_,e_,dp_,de_ in W: t(f'item.spacecraft.ship_{s_}_{o_}',p_,e_); t(f'spacecraft.part.ship.{s_}.{o_}.desc',dp_,de_)
V='''hello
proud|Enfim. O céu estava com saudade de mim.|At last. The sky has missed me.
proud|Sente direito. Você está na melhor nave que já existiu.|Sit up straight. You are aboard the finest ship ever built.
coward|Ah, você veio. A gente não vai longe hoje, vai?|Oh, you came. We are not going far today, are we?
coward|Já conferi os parafusos três vezes. Quatro, contando agora.|I checked the bolts three times. Four, counting this one.
poet|O chão é só o lugar onde o voo descansa.|The ground is only where flight goes to rest.
poet|Você abriu a porta, e a noite inteira entrou junto.|You opened the door and the whole night came in with you.
joker|Olha quem lembrou que tem nave.|Look who remembered they own a ship.
joker|Cinto, por favor. Eu já vi você pilotar.|Seat belt, please. I have seen you fly.
hello_hurt
proud|Uns arranhões. Já estive pior e ganhei.|Scratches. I have been worse and won.
proud|Conserte-me. Não vou ser vista assim.|Fix me. I will not be seen like this.
coward|Eu estou furada. Você está vendo que eu estou furada?|I have holes. Can you see that I have holes?
coward|Por favor, um soldador. Qualquer soldador.|Please, a welder. Any welder.
poet|Cada rasgo no meu casco assobia uma nota.|Every tear in my hull whistles a note.
poet|Estou ferida, mas ainda sei onde fica o norte.|I am wounded, but I still know north.
joker|Bonito trabalho. Só falta quebrar a outra metade.|Nice work. Only the other half left to break.
joker|Eu tinha uma pintura aqui. Você lembra dela?|I had paint here once. Remember it?
ignition
proud|Que o mundo inteiro ouça.|Let the whole world hear it.
proud|Motores. Agora saiam da frente.|Engines. Now step aside.
coward|Isso é alto. Isso sempre foi tão alto assim?|That is loud. Was it always this loud?
coward|Ainda dá tempo de ir a pé.|There is still time to walk.
poet|Escuta. O fogo está aprendendo a cantar.|Listen. The fire is learning to sing.
poet|Digo adeus a cada pedra daqui.|I say goodbye to every stone here.
joker|Se explodir, a culpa é sua.|If it blows up, that is on you.
joker|Próxima parada: longe das suas dívidas.|Next stop: far from your debts.
landed
proud|Pouso perfeito. Meu, claro.|Perfect landing. Mine, of course.
proud|Este lugar acaba de ficar mais bonito.|This place just got prettier.
coward|Chão! Chão de verdade! Obrigada!|Ground! Real ground! Thank you!
coward|Sobrevivemos. Anota aí que sobrevivemos.|We survived. Write down that we survived.
poet|O pó sobe para me receber.|The dust rises to greet me.
poet|Outro chão, a mesma saudade do alto.|Another ground, the same longing for the heights.
joker|Isso foi um pouso ou um tombo?|Was that a landing or a fall?
joker|Dou nota seis. Estou sendo gentil.|I give it a six. I am being kind.
hit
proud|Alguém ousou.|Someone dared.
proud|Vai precisar de mais que isso.|It will take more than that.
coward|Ai! Ai! Isso era importante!|Ow! Ow! That was important!
coward|Vamos embora. Vamos embora agora.|Let us leave. Let us leave now.
poet|A dor também é um tipo de trovão.|Pain is a kind of thunder too.
poet|Senti o casco tremer como folha.|I felt the hull shiver like a leaf.
joker|Eu gostava daquele pedaço.|I liked that piece.
joker|Tudo bem, eu nem usava esse lado.|It is fine, I was not using that side.
critical
proud|Eu não caio. Mas seria bom você me ajudar a não cair.|I do not fall. But do help me not to.
proud|Casco no fim. Pouse-me com dignidade.|Hull nearly gone. Set me down with dignity.
coward|Eu não quero apagar. Não me deixa apagar.|I do not want to go dark. Do not let me go dark.
coward|Pousa, pousa, pousa, pousa!|Land, land, land, land!
poet|Restam poucas estrofes neste casco.|Few verses are left in this hull.
poet|Se eu apagar, conta às estrelas que eu tentei.|If I go dark, tell the stars I tried.
joker|Boa notícia: ainda tem um pedaço inteiro.|Good news: one piece is still whole.
joker|Eu avisei. Eu não avisei, mas devia.|I told you so. I did not, but I should have.
broken_engine
proud|Um motor feriu-se. Eu tenho orgulho de sobra para compensar.|An engine is hurt. I have pride to spare.
proud|Perdi força. Não perdi a pose.|I lost thrust. Not poise.
coward|O motor está tossindo. Motores não tossem!|The engine is coughing. Engines do not cough!
coward|Tem fumaça atrás. Não olha para trás.|There is smoke behind us. Do not look back.
poet|O fogo que me leva perdeu o fôlego.|The fire that carries me is out of breath.
poet|Voo agora como quem manca.|I fly now like one who limps.
joker|O motor pediu demissão.|The engine just quit its job.
joker|Quer descer e empurrar?|Want to get out and push?
broken_tank
proud|Estou perdendo combustível. Resolva.|I am losing fuel. See to it.
proud|Sangro, mas sangro caro.|I bleed, but I bleed expensive.
coward|Está vazando! Está tudo vazando!|It is leaking! It is all leaking!
coward|Isso no chão era para estar dentro de mim.|That on the floor should be inside me.
poet|Deixo atrás de mim um rio.|I leave a river behind me.
poet|Goteja o caminho de volta.|The way back is dripping away.
joker|Pelo menos agora eles sabem por onde a gente foi.|At least now they know which way we went.
joker|Estamos abastecendo o planeta. Que gentileza.|We are refuelling the planet. How kind.
broken_computer
proud|Minha mente falha, meu nome não.|My mind falters, my name does not.
proud|Comandos lentos. Pilote com respeito.|Controls are slow. Fly with respect.
coward|Eu esqueci onde fica a esquerda!|I forgot where left is!
coward|Está piscando tudo. Isso é bom? Não é bom.|Everything is blinking. Is that good? It is not good.
poet|Os pensamentos caem de mim como penas.|Thoughts fall from me like feathers.
poet|Sonho acordada com números quebrados.|I daydream in broken numbers.
joker|Erro 404: juízo do piloto não encontrado.|Error 404: pilot judgment not found.
joker|Desliga e liga de novo. Não, espera, não desliga.|Turn it off and on again. No, wait, do not.
broken_air
proud|Vista o capacete. Eu respiro aço, você não.|Helmet on. I breathe steel, you do not.
proud|A cabine perdeu o ar. Eu não perdi a calma.|The cabin lost its air. I have not lost my calm.
coward|O ar está indo embora! O ar está fugindo!|The air is leaving! The air is running away!
coward|Prende a respiração. Sério. Prende.|Hold your breath. Seriously. Hold it.
poet|O vento de dentro quer ser vento de fora.|The wind inside wants to be the wind outside.
poet|Escuto o vazio assobiar o seu nome.|I hear the void whistle your name.
joker|Abri uma janela. Sem querer.|I opened a window. By accident.
joker|Respirar é um costume, você se acostuma sem.|Breathing is a habit. You can quit.
shield_down
proud|O escudo caiu. Agora é pessoal.|Shield down. Now it is personal.
proud|Que venham no aço.|Let them try the steel.
coward|O escudo! Cadê o escudo?|The shield! Where is the shield?
coward|Agora só tem a gente. Só casca e a gente.|It is just us now. Just shell and us.
poet|Apagou-se a lua que me guardava.|The moon that guarded me has gone out.
poet|Fiquei sem véu diante da tempestade.|I stand unveiled before the storm.
joker|O escudo foi buscar cigarro.|The shield went out for milk.
joker|Escudo: zero. Coragem: duvidosa.|Shield: zero. Courage: doubtful.
drain
proud|Ladrões de fogo. Tire-os de mim.|Fire thieves. Get them off me.
proud|Ninguém bebe de mim sem pagar.|No one drinks from me for free.
coward|Tem alguma coisa me bebendo!|Something is drinking me!
coward|Tira, tira, tira!|Off, off, off!
poet|Uma boca escura bebe a minha chama.|A dark mouth drinks my flame.
poet|Sinto a luz indo embora aos goles.|I feel the light leaving in sips.
joker|Canudinho? Sério?|A straw? Really?
joker|Alguém está enchendo o tanque dele com o nosso.|Someone is filling their tank with ours.
turret
proud|Permita-me.|Allow me.
proud|Eu cuido deste.|I will handle this one.
coward|Atira! Ah, sou eu que atiro.|Shoot! Oh, that is me.
coward|Desculpa! Desculpa, mas sai!|Sorry! Sorry, but go away!
poet|Escrevo no escuro com faíscas.|I write on the dark with sparks.
poet|Toda sombra tem um fim.|Every shadow has an end.
joker|Achei um voluntário.|Found a volunteer.
joker|Bilhete só de ida para você.|One-way ticket for you.
dead
proud|Só vou... descansar os olhos.|I will just... rest my eyes.
proud|Não ouse... me deixar aqui.|Do not dare... leave me here.
coward|Está escuro. Você ainda está aí?|It is dark. Are you still there?
coward|Não me deixa sozinha neste lugar.|Do not leave me alone in this place.
poet|A canção para no meio do ver...|The song stops in the middle of the ver...
poet|Boa noite. Acorda-me quando houver céu.|Good night. Wake me when there is sky.
joker|Bom, foi divertido. Para um de nós.|Well, that was fun. For one of us.
joker|Vou ali e já volto. Talvez.|Back in a minute. Maybe.
revived
proud|Eu disse que só ia descansar os olhos.|I told you I was only resting my eyes.
proud|De pé. O céu não vai se conquistar sozinho.|Up. The sky will not conquer itself.
coward|Eu voltei! Você ficou! Você ficou mesmo!|I am back! You stayed! You really stayed!
coward|Sonhei que era uma torradeira. Era tranquilo.|I dreamed I was a toaster. It was peaceful.
poet|Entre uma nota e outra, você me esperou.|Between one note and the next, you waited.
poet|O silêncio me devolveu.|The silence gave me back.
joker|Cinco minutinhos e você já mexeu em tudo.|Five minutes and you touched everything.
joker|Quem foi que soldou isso? Ah. Você.|Who welded this? Oh. You.
repaired
proud|Impecável outra vez, como manda a natureza.|Flawless again, as nature intended.
proud|Agora sim. Admire-me um instante.|There. Admire me a moment.
coward|Sem furos! Eu contei! Nenhum furo!|No holes! I counted! No holes!
coward|Vamos ficar assim para sempre? Paradinhas?|Can we stay like this forever? Nice and still?
poet|Curada, brilho como água parada.|Healed, I shine like still water.
poet|Suas mãos escreveram aço novo em mim.|Your hands wrote new steel on me.
joker|Novinha. Aproveita, dura uns dez minutos.|Good as new. Enjoy it, that lasts ten minutes.
joker|Cheiro de nave nova. Não estraga.|New ship smell. Do not ruin it.'''
ev=None; n={}
for l in V.split('\n'):
    if '|' not in l: ev=l; n={}; continue
    m,p,e=l.split('|'); i=n.get(m,0); n[m]=i+1; assert i<2,(ev,m); t(f'voice.spacecraft.{m}.{ev}.{i}',p,e)
os.makedirs(O+'lang',exist_ok=True); os.makedirs(O+'models/item',exist_ok=True)
for l,new in (('pt_br',PT),('en_us',EN)):
    f=O+f'lang/{l}.json'; d=json.load(open(f)); d.update(new); json.dump(dict(sorted(d.items())),open(f,'w'),ensure_ascii=False,indent=1)
D={"parent":"builtin/entity","gui_light":"front","display":{"thirdperson_righthand":{"rotation":[60,0,0],"translation":[0,2,1],"scale":[.55]*3},"firstperson_righthand":{"rotation":[0,-30,10],"translation":[1,2,0],"scale":[.6]*3},"ground":{"translation":[0,3,0],"scale":[.6]*3},"fixed":{"rotation":[0,180,0],"scale":[1,1,1]},"head":{"translation":[0,14,0],"scale":[1.4]*3}}}
for i in list(S)+[f'uirapuru_{s}_{o}' for s,o,*_ in P]+[f'ship_{w[0]}_{w[1]}' for w in W]: json.dump(D,open(O+f'models/item/{i}.json','w'))
print(len(PT),'textos')
