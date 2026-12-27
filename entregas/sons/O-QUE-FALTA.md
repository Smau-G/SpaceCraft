# Sons e música: o que falta

Atualizado em 27/12/2026, quando o Uelder pediu para parar tudo. Só retomar quando o Uelder pedir. Quem continuar pode começar por aqui, sem ler a conversa.

## Pronto

- 348 eventos de som, 676 arquivos, mais o banco de amostras do compositor automático.
- Sinfonias da Lua, de Marte, de Vênus e de Europa, com disco. Músicas dos mundos gerados, compostas na hora.
- Testado em um jogador: todos os arquivos abrem e os discos tocam.

## Falta fazer, nesta ordem

1. ~~Bichos de Vênus, Lua, Marte, Cinturão e Europa~~: prontos (24 bichos, 117 eventos, `ferramentas/g_fauna.py`). Falta ouvir no jogo.
2. ~~Piratas e monstros do espaço~~: prontos (39 eventos, 85 arquivos, `ferramentas/g_perigos.py`). O nome da legenda ficou "Líder dos Saqueadores"; o mod chama de "Capitão": igualar.
3. **Incursão e buraco negro**: os 17 sons pedidos estão prontos (`ferramentas/g_rift.py`). Falta:
   - Música `rift.last_days`: 2 a 3 min em laço, pavor contido, só nos 3 últimos dias. Ideia: dois grupos de cordas, um de cada lado, em alturas vizinhas que se aproximam aos poucos até quase se encontrar, com um pedaço de piano da Terra no meio.
   - Sonorizar o vídeo `entregas/buracos/fotos/02-incursao-inteira.mp4` (61,9 s): 0 a 17 chão e trancos; 17 corte para o espaço e toque; 17 a 35 derretem; 39 clarão; 44 onda; 48 encolhe; 52 segundo clarão; 55 buraco negro.
4. **Alienígenas.** Fotos em `entregas/alienigenas/fotos/`.
   - Tarv, povo cego que caça pelo som (madeira oca, sopro e cobre, nada de rugido). tarv_scout, tarv_soldier, tarv_shieldbearer, tarv_breaker, tarv_commander: ambient, hurt, death, listen, strike. Soldier e commander: charge, tone. Scout e commander: horn. Shieldbearer: block, stun. Breaker: slam. Mais entity.tarv.static, tarv.hum, tarv.fleet_horn, tarv.answer e entity.tarv_pod: land, open, lift.
   - Numi, mercadores amigáveis (murmúrio nasal, guizos, tecido). numi_trader, numi_porter, numi_guide, numi_cook: ambient, hurt, death, greet, refuse. numi_porter: strike.
5. **Armas das naves, naves novas, nave habitável, combustíveis e mesa de trajetória.** Os ids ainda não chegaram.
6. **Sinfonias de 45 mundos** (49 discos no total). Primeiro Mercúrio, Fobos e Deimos. Dos seis primos da Terra, `kepler_452b` vem primeiro, porque vira o novo Overworld; depois kepler_442b, kepler_186f, toi_700d, teegarden_b e kepler_62f. O clima de cada uma está em `universo/mundos/<id>.json`, nos campos `music` e `disc`. Os desenhos dos discos existem para os 43 mundos anteriores; conferir os seis novos.
7. Música do espaço aberto, do menu e de quando a pessoa está perdida.
8. Sons de ambiente dos mundos que ainda não têm (26 têm).

## Ajustes e testes pendentes

- **Os sons novos (bichos, piratas, incursão) ainda não foram abertos dentro do jogo.** Só foram medidos fora dele: licença, volume, emenda dos laços e repetição. Rodar `-Pcena=sons`.
- Avisar as threads dos bichos, dos piratas e da incursão que os sons chegaram.
- `machine.crusher`: o laço termina uns 5 dB mais baixo do que começa e pode pulsar.
- `entity.rust_strider.sail_snap`: as três variações ainda são parecidas (0,67).
- Nunca testado: servidor dedicado, dois jogadores, `ClientMusic.calling` e `ClientMusic.background`.
- Uelder ainda não disse o que achou das músicas de Marte, Vênus, Europa e dos mundos gerados.

## Como continuar

- `ferramentas/` tem todos os scripts. As gravações de base não estão aqui: clonar os repositórios citados em `FONTES.md` nos caminhos do começo de `lib.py`. Só usar gravações CC0.
- Rodar o script do grupo, depois `assemble.py` (confere licença, volume e emendas), `dup.py` (procura sons repetidos), testar no jogo com `-Pcena=sons` e `deliver.py`.
- Cada sinfonia nova entra em `g_music.py` e em `Music.WORLDS`.
- `em-andamento/alsoft.conf` grava o áudio do jogo em arquivo, sem placa de som.
