# Sons e música: o que falta

Atualizado em 27/12/2026. Quem continuar pode começar por aqui, sem ler a conversa.

## Pronto

- 175 eventos de som, 337 arquivos, mais o banco de amostras do compositor automático.
- Sinfonias da Lua, de Marte, de Vênus e de Europa, com disco. Músicas dos mundos gerados, compostas na hora.
- Testado em um jogador: todos os arquivos abrem e os discos tocam.

## Falta fazer, nesta ordem

1. **Bichos de Vênus e da Lua**, depois Marte, Cinturão e Europa. As receitas estão em `em-andamento/g_fauna.py` e ainda não rodaram até o fim. Avisar "Programar os bichos dos planetas".
2. **Piratas e monstros do espaço.** Ids `entity.<bicho>.<nome>`. Vídeo e fotos em `entregas/perigos/`.
   - hull_ripper: ambient, leap, land, grind, hurt, death (couro e metal, serra de dentes roendo casco)
   - star_eater: ambient, roar, bite, hurt, death (enorme, grave, quase uma baleia, distante)
   - wreck_stowaway: tap, scream, bite, hurt, death (batidinhas no duto, grito seco)
   - raider e raider_captain: alert, cut, shoot, swing, hurt, death (voz abafada de rádio, maçarico, pistola de rebite)
   - raider_skiff: engine, radio, shoot, hurt, death (motor velho remendado, um cilindro falhando)
   - castaway: ambient, hurt, death (respiração cansada no capacete)
3. **Incursão e buraco negro.** Começar por pulse, approach, collision, flash e implosion.
   - rift.pulse (tranco grave no céu, 4 a 6 s, 3 variações), rift.crack (céu rachando, 2 a 3 s, 3 variações), rift.approach (laço de 30 s, ronco de dois mundos), rift.debris (laço de 10 s, terra subindo), rift.contact (8 a 10 s), rift.collision (laço de 20 s, rocha derretendo), rift.flash (5 s, corta para silêncio), rift.implosion (sugado para trás, 4 s), rift.repel (alívio, 8 s), rift.wormhole_cross (laço de 35 s)
   - machine.incursor_heartbeat (2 s), machine.incursor_loop (laço de 8 s, anéis girando), machine.incursor_fire (7 s), machine.displacer_loop (laço de 8 s, calmo e vidrado), machine.displacer_arm (4 s), machine.siphon_loop (laço de 6 s), machine.heart_place (1 s)
   - Música rift.last_days: 2 a 3 min em laço, pavor contido, só nos 3 últimos dias. Silêncio nos primeiros dias e no clarão.
   - Sonorizar o vídeo `entregas/buracos/fotos/02-incursao-inteira.mp4` (61,9 s): 0 a 17 chão e trancos; 17 corte para o espaço e toque; 17 a 35 derretem; 39 clarão; 44 onda; 48 encolhe; 52 segundo clarão; 55 buraco negro.
4. **Alienígenas.** Fotos em `entregas/alienigenas/fotos/`.
   - Tarv, povo cego que caça pelo som (madeira oca, sopro e cobre, nada de rugido). tarv_scout, tarv_soldier, tarv_shieldbearer, tarv_breaker, tarv_commander: ambient, hurt, death, listen, strike. Soldier e commander: charge, tone. Scout e commander: horn. Shieldbearer: block, stun. Breaker: slam. Mais entity.tarv.static, tarv.hum, tarv.fleet_horn, tarv.answer e entity.tarv_pod: land, open, lift.
   - Numi, mercadores amigáveis (murmúrio nasal, guizos, tecido). numi_trader, numi_porter, numi_guide, numi_cook: ambient, hurt, death, greet, refuse. numi_porter: strike.
5. **Armas das naves, naves novas, nave habitável, combustíveis e mesa de trajetória.** Os ids ainda não chegaram.
6. **Sinfonias de 45 mundos** (49 discos no total). Primeiro Mercúrio, Fobos e Deimos. Dos seis primos da Terra, `kepler_452b` vem primeiro, porque vira o novo Overworld; depois kepler_442b, kepler_186f, toi_700d, teegarden_b e kepler_62f. O clima de cada uma está em `universo/mundos/<id>.json`, nos campos `music` e `disc`. Os desenhos dos discos existem para os 43 mundos anteriores; conferir os seis novos.
7. Música do espaço aberto, do menu e de quando a pessoa está perdida.
8. Sons de ambiente dos mundos que ainda não têm (26 têm).

## Ajustes e testes pendentes

- `machine.crusher`: o laço termina uns 5 dB mais baixo do que começa e pode pulsar.
- `entity.rust_strider.sail_snap`: as três variações ainda são parecidas (0,67).
- Nunca testado: servidor dedicado, dois jogadores, `ClientMusic.calling` e `ClientMusic.background`.
- Uelder ainda não disse o que achou das músicas de Marte, Vênus, Europa e dos mundos gerados.

## Como continuar

- `ferramentas/` tem todos os scripts. As gravações de base não estão aqui: clonar os repositórios citados em `FONTES.md` nos caminhos do começo de `lib.py`. Só usar gravações CC0.
- Rodar o script do grupo, depois `assemble.py` (confere licença, volume e emendas), `dup.py` (procura sons repetidos), testar no jogo com `-Pcena=sons` e `deliver.py`.
- Cada sinfonia nova entra em `g_music.py` e em `Music.WORLDS`.
- `em-andamento/alsoft.conf` grava o áudio do jogo em arquivo, sem placa de som.
