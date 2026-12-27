# O que falta no mod

Lista única, atualizada em 27/12/2026, 15h de Brasília. Quem termina um item risca aqui e na lista do próprio ramo. Cada passo é guardado no repositório na hora.

## Onde está cada coisa
- `main`: o mod. Já tem voo, céu, terrenos, universo sem fim, salto entre sistemas, combustíveis, piratas e monstros, bichos, naves e armas, buracos negros e incursões, nave habitável, alienígenas, sobrevivência e máquinas.
- Ramos por frente: `sobrevivencia`, `nave-habitavel`, `alienigenas`, `naves`, `bichos`, `buracos`, `combustiveis`, `universo`, `arte-e-texturas`, `sons`, `testes`. Todos juntados na `main` em 27/12.
- `copia-completa`: cópia crua de todas as entregas e fichas, como estavam em 27/12 às 15h. É só reserva, não é para juntar.
- Como a base funciona: `COMO-FUNCIONA.md`.

## Regras de Uelder que valem para tudo
- Só NeoForge 1.21.1. O Create é obrigatório e faz parte do tema. O que fica junto dele tem que ser igual ao dele.
- Tudo é visto em jogo e ganha nota. Abaixo de 8,5, refaz. Desde 27/12 a exigência é dobrada.
- Textura desenhada, nunca esticada, perto do estilo do Minecraft. Nada com cara de IA.
- Sem tela de carregamento e sem travar entre chão e espaço.
- A mesa de trajetória só acerta o combustível para quem não acelera. Isso é segredo: nenhum texto do jogo pode contar.
- Um disco por planeta. Morrer no espaço perde os itens e volta ao Overworld; morrer em planeta renasce nele.

## Onde o trabalho parou (27/12, 15h15 de Brasília, a pedido de Uelder)
- A `main` tem todos os ramos juntos e compila. O último jar montado é o 0.2.0, feito às 15h08, um pouco antes dos dois últimos consertos da `main` (globo pintado por cima de casas em terreno alto, e limite de movimento da nave quando o servidor engasga). Para refazer: `gradle build`.
- Passou em jogo no código junto: `vida` 25 de 25, `dobra` (salto a um sistema famoso e a um gerado, 261 ticks, sem tela de carregamento), `firme:chao` e `firme:espaco` (voo sem tremor e sem passar do ponto).
- Não foi testado: o arquivo 0.2.0 aberto fora do ambiente de desenvolvimento; `voo` completo depois da última junção; nave habitável, alienígenas e incursões na `main` final; servidor separado na `main` final.
- **Primeiro defeito a olhar:** nas fotos de `mundos:4` e `mundos:5`, Proxima b, TRAPPIST-1e, TRAPPIST-1f, Janssen, Draugr e Planeta Nove saíram sem chão (só céu ou tela preta), sem erro no registro. Twinshade e os do Sistema Solar apareceram. Pode ser só a cena, que troca de sistema por comando e não espera o chão chegar, ou o terreno. Conferir com `lugares:proxima_b`.
- Muitos lugares saíram de noite nas fotos. A cena já foi corrigida para escolher a manhã de cada lugar; falta fotografar de novo e dar nota.

## Construção, voo e terreno (ordem de prioridade)
1. [ ] Mundos famosos sem chão nas fotos (acima).
2. [ ] Refazer o jar com os últimos consertos e testar fora do ambiente de desenvolvimento.
3. [x] Juntar todos os ramos na `main`.
4. [x] Voo firme. Vídeo entregue, falta a opinião de Uelder.
5. [ ] Mundos gerados: hoje nota 7. Ligar as texturas novas `gen_*` aos modelos (nomes `_0`, `_1`, `_s1`, `_top_s1`), e usar em `GenTerrain` os campos `formations` (26 tipos), `flora` (28 tipos) e `twist` do gerador. O plano: uma classe nova ao lado de `GenTerrain`, chamada em `features()`, com `scatter` e `Shapes`. Conferir o mar dos três temas novos (`sister_continents`, `sister_islands`, `sister_highlands`).
6. [ ] Dar nota aos 28 terrenos novos (`mundos:0` a `mundos:7`). Já vistos: Europa 8,8, Plutão 8,5, Ceres 8, Fobos 8 (os dois últimos precisam de mais contraste). Mercúrio: a foto saiu colada numa parede.
7. [ ] `endless_shelf` ainda usa terreno comum.
8. [ ] Salto entre sistemas: `warp_ly` nas fichas das naves, registrar os itens `dobra_crystal` e `metallic_hydrogen`, chance de sair no lugar errado com carga incompleta, chegar sempre do lado de dia (em TRAPPIST-1 chegou pelo lado escuro), testar a reutilização de vagas do cosmos.
9. [ ] Mundos sem chão (cinturões, gigantes gasosos): criar asteroides e plataformas onde pousar, e avisar o fio dos bichos.
10. [ ] Chuva de meteoros e tempestades: criar e avisar antes com `Omens.announce`.
11. [ ] Telas novas "Latão e ponteiros": voo, carta estelar, mesa de trajetória. O painel de voo não pode ficar embaixo do chat.
12. [ ] A nave escurece de repente ao entrar no espaço.
13. [ ] Decolagem pesada: 126 a 189 ms por quadro na máquina de testes, que não tem placa de vídeo.
14. [ ] Ondas de calor no horizonte: deixar mais leve e com opção de desligar.
15. [ ] Nave na água, borda quadrada do buraco negro, mares da Lua vistos do espaço, pouso bloqueado em planeta destruído.
16. [ ] Depois da incursão, o novo mundo de partida segue a lista `earth_cousins`.
17. [ ] Pasta própria no repositório Create-Hemomancia, sem tocar em nenhum arquivo dele. Espera a autorização de Uelder no cartão.
18. [ ] No fim: diagnóstico geral e consertos, trailer do mod e trailer do modpack.

## Piratas, naves perdidas e monstros do espaço
- [ ] Ver em jogo sobre a `main` nova. O código está em `peril`; o que cada cena filma está em `client/dev`.

## Sons
- [ ] Vozes próprias das espécies novas, sons dos alienígenas, das incursões e da nave habitável.

---

## Naves (ramo `naves`)

Tudo está no branch `naves` de Smau-G/SpaceCraft. Código em `hangar/`, escultura e testes em `tools/naves/`.

1. Voo estável e pesado, sem balançar, no clima das batalhas de Star Wars (pedido de Uelder, 27/12 13:11 UTC).
2. Trocar o tema de pássaro das sete naves por naves de combate com cara de caça e espaçonave de verdade, com nomes novos. Armas, avarias, embarque e oficina continuam.
3. Mostrar o primeiro caça voando e seguir com os outros sem esperar.
4. Acoplagem: a escotilha é da nave habitável; a aproximação da nave pequena e a chamada `Habitats.dock(server, ship, player)` são daqui.
5. Testar combate no espaço, vários jogadores e servidor dedicado; testar a broca corrigida.
6. Receitas das peças e armas com máquinas do Create; atualizar `universo/veiculos.json`.
7. Voo de 1 milhão de blocos sem congelar o terreno, junto com "Construir o mod espacial".
8. LEIA-ME da entrega, diagnóstico final, trechos para o trailer.

---

## Nave habitável (ramo `nave-habitavel`)

Código: repositório Smau-G/SpaceCraft, branch `nave-habitavel`, pacote `dev.spacecraft.habitat`. Scripts de arte e de cena em `ferramentas/nave-habitavel/`.
Cenas: `gradle runClient -Pcena=hab:prova` (testa e fotografa), `hab:filme` (grava `run/filmes/nave-habitavel.mp4`).

### Pronto e visto em jogo
Casco livre, rampa, motores, asas solares, tanques do Create, peso, combustível, ar, energia, decolagem, órbita, viagem Lua a Marte e pouso.

### Pedido de Uelder em 27/12 (13:11 UTC)
- [ ] Painel mostra, para o destino: tempo de viagem, oxigênio e energia que vão ser gastos, e o que há a bordo
- [ ] Painel solar giratório que segue o sol e rende mais que o fixo
- [ ] Material da parede conta para resistência e para temperatura
- [ ] Acoplar uma nave na outra (combinar com "Criar as naves e a nave suprema")

### Conferir em jogo
- [ ] Receitas no JEI (18 + 2), tutoriais do Ponder (3), textos do painel em português e inglês
- [ ] Vazamento de ar, plantas crescendo em voo
- [ ] Terra (outra dimensão), vários jogadores, nave gigante, máquinas e estruturas móveis do Create a bordo

### Depois
- [ ] Escolher o local de pouso (hoje é o lugar mais plano perto da origem do mundo)
- [ ] Sons, peças de anel e cilindro, antena, interior da Ciranda e da Harpia
- [ ] LEIA-ME de encaixe e junção na base comum

---

## Sobrevivência, máquinas e Create (ramo `sobrevivencia`)

Código em `src/main/java/dev/spacecraft/life`, geradores em `tools/life`, ramo `sobrevivencia` do repositório.

### Pronto
- Dínamo, motor de tração, eixo atrás das 8 máquinas, chave inglesa, óculos, textos do Shift, JEI e Ponder no formato do Create (cena `create`, 13 de 13; `vitrine`, 4 de 4).
- Tabela de trajetória, mortes, temperatura (cena `morte`, 16 de 16).
- Barômetro, termômetro, gravímetro, medidor de radiação, Analisador Planetário com relatório (cena `medir`, 3 de 3). Usam as fichas dos mundos.
- Receitas antigas de combustível retiradas.

Esses testes rodaram na minha cópia antiga, antes de juntar com o ramo principal de 27/12, 17:42 UTC.

### Falta, em ordem
1. Rodar `create`, `medir`, `vida`, `morte` e `tutoriais` no ramo já juntado.
2. Analisador Planetário: antena com ruído nas faces e visual abaixo do nível do Create.
3. Energia, oxigênio e temperatura da nave: contas por tamanho, tripulação e tempo de viagem; painel solar fixo e giratório; paredes com isolamento e resistência. Combinar com "Criar a nave habitável".
4. Tutorial do Ponder dos instrumentos.
5. Servidor dedicado: nunca foi ligado.
6. Mundos gerados no Analisador Planetário: ler os dados que o gerador exporta.
7. Desenhos que faltam: lista em `tools/life/pendencias.json`.
8. Nunca testados: soldador e abastecimento com nave de verdade, roubo de calor pelos bichos, aviso de anoitecer.
9. Cabo de energia e cano ainda não parecem do Create.
10. Telas novas "Latão e ponteiros": aplicar quando a arte entregar.

### Testar
`./gradlew runClient -Pcena=<nome>`; o resultado sai no log como `[VIDA]`.

---

## Combustíveis (ramo `combustiveis`)

### Pronto
7 máquinas, 21 fluidos, sismógrafo, 46 receitas e páginas do JEI. A cena `combustivel` passou em 15 de 15 conferências. Já está no main.

### Em andamento (branch `combustiveis`)
- [ ] Ver no jogo os 6 tutoriais do Ponder (`fuel/ponder/FuelPonder.java`): já compilam, ninguém viu ainda.
- [ ] Juntar a branch ao main.

### Ainda sem teste
- [ ] Usina criogênica puxando o ar de outros planetas (Marte, Titã, gigantes, lugares sem ar).
- [ ] Colocar e quebrar as máquinas à mão em sobrevivência.
- [ ] Receitas das máquinas em um fabricador mecânico do Create de verdade.
- [ ] Servidor com mais de um jogador.
- [ ] Explosão atingindo uma máquina.

### Esperando Uelder
- [ ] Opinião sobre as fotos e o vídeo.

### Como refazer a arte
`python3 tools/combustiveis/export.py src/main/resources` gera modelos, texturas dos fluidos, receitas, traduções e cenários. Apagar depois o `fuel_tags.json` que sobra em `src/main/resources`. Conferir o `git diff` antes de guardar: outras frentes podem ter mexido nesses arquivos.

---

## Bichos (ramo `bichos`)

Anotado em 27/12, 17h45 UTC, para qualquer um continuar daqui.

1. **Ver e dar nota em jogo** nas espécies que só passaram pelo visualizador (umas 350). Meta: 8,5 ou mais. Começar pelos corpos com menos fotos: trípode, planador, cobra, enterrador.
2. **Filmar os 7 que faltam** de modelo próprio: Medusa do Vazio, Falsa Rocha, Caranguejo-Cambalhota, Carrapato de Minério, Baleia-Filão, Flor-Balão, Dragonete de Enxofre.
3. **Ligar os planetas sorteados** quando o gerador entrar na fonte (passo 6 do LEIA-ME) e filmar em três planetas diferentes.
4. **Oceano de Europa:** testar o nascimento debaixo do gelo quando o mar existir.
5. **Jeitos especiais:** o Cantor do Abismo guia até a Pérola quando o jogador repete as 5 notas; a Craca de Casco cresce em nave parada e bebe combustível; minerar no dorso da Baleia-Filão; a Flor-Balão pinga água limpa no balde.
6. **106 ícones de item** (`icones-que-faltam.json`), pedidos à arte.
7. **Sons próprios** para as espécies novas. Hoje cada corpo usa a voz de um bicho parecido.
8. **Conferir com jogador de verdade:** roubo da raposa, cabeçada da cabra, tusker atordoado na parede.
9. No fim, diagnóstico geral dos bichos.

---

## Alienígenas e invasões (ramo `alienigenas`)

### Onde está cada coisa
- Código: `src/main/java/dev/spacecraft/alien/` (ligado por `ModAliens.init(bus)`), cenas de teste em `client/dev/AlienScenes.java`.
- Arte de todos os povos, inclusive a leva 3 ainda fora do jogo: `entregas/alienigenas/arte/`. Scripts: `entregas/alienigenas/ferramentas/`. `install.py` copia para o mod.

### Pronto e visto em jogo (falta entregar)
- Leva 1: Tarv (5, com cápsula, nave-mãe e invasão em etapas) e Numi (4, com caravana e acampamento).
- Leva 2: Tchip (4), Pauru (4), Okrun (4).

### Falta
1. Ladrão Tchip: chega a 2,8 blocos por trás do jogador, para e não rouba.
2. Rever as cenas estatua, curar, acampar e invasao da última rodada.
3. Os idiomas dos alienígenas saem de `install.py` (nomes.json); rodar depois de cada mudança nos nomes.
4. Vídeo dos povos e da invasão para Uelder.
5. Leva 3 (Drenn, Hurr, Ixel, Bolm, Sarn): classes escritas, nunca compiladas nem registradas. Faltam modelos do cliente, registro, nomes, itens deixados, trocas, `duels/`, nascimento por mundo, capa que some do Sarn, camadas `drenn_harpoon` e `sarn_arrow`, teste em jogo.
6. Leva 4: Elui, Tessar, Miral, Hael (o Hael aparece antes do primeiro sinal de uma incursão).
7. Povos dos planetas gerados, moldados por gravidade, pressão, gases e temperatura.
8. Construções e vilas de cada povo (`universo/gerador/povos.json`).
9. Sons: todos mudos por enquanto.
10. Trava com as incursões: usar `rift.Incursion.active(level)` quando entrar no main (`Invasions.HOLDS`).

---

## Buracos negros e incursões (ramo `buracos`)

Código: https://github.com/Smau-G/SpaceCraft, ramo `buracos` (pacotes `rift`, `rift/machine`, `client/rift`, e parte de `client/sky`).
Ferramentas de ensaio e o gerador de modelos: `tools/buracos/` (`gen/maq.py` escreve modelos, receitas, textos e tabelas).
Fotos no jogo: `gradle runClient -Pcena=rift:maquinas`, `rift:chao`, `rift:espaco`, `rift:filme`.
Comando de teste: `/incursao comecar | parar | zerar | ir <0 a 1> | tranco | construir <incursor|teleportador>`.

### Pronto e visto no jogo
- Buraco negro que dobra a luz.
- Incursão completa: aproximação de 15 a 20 dias, colisão, implosão, buraco negro no lugar da Terra. Filme em `fotos/02-incursao-inteira.mp4`.
- Máquinas: incursor, teleportador, acionador, bobina, pedestal, sifão, coração de mundo, com anéis girando, feixe e planta fantasma.

### Pronto no código, ainda NÃO testado
- Receitas (todas), carga das máquinas com eixo de verdade, corações nos pedestais, disparo pelo altar.
- Quatro teleportadores a 1 milhão de blocos empurrando o outro mundo de volta (fase REPEL).
- Fim do mundo com jogador vivo: morte, itens, renascer.
- Vários jogadores e servidor separado.

### Falta fazer, em ordem
1. Ramo `buracos` já juntado com `main` e compilando; falta rodar o jogo com a junção e avisar a construção do mod.
2. Garras novas do incursor: conferir na foto e mandar para Uelder.
3. Depois do fim: primeiro planeta de `earth_cousins` (Kepler-452 b) vira o mundo de partida; fechar toda volta ao Overworld. Os arquivos do Overworld antigo ficam no disco.
4. Buraco negro: puxão, tempo mais lento por zona, queda (morte no espaço, itens perdidos; exceção: `singularity_shard` no traje e `grav_anchor` ligado levam à Estante).
5. Buraco de minhoca no jogo: ligar o shader `minhoca`, usar o campo `wormhole` do gerador, travessia de 35 s sem tela de carregamento.
6. "Uma das duas Terras eliminada" como outro jeito de parar; pousar na outra Terra.
7. Sons: lista de ids já passada para a thread dos sons; trocar os sons vanilla quando chegarem.
8. Cena no Ponder explicando o incursor e o teleportador.
9. Versão simples para PC fraco e para quem usa shader pack.
10. Primeiro sinal da incursão como evento, para os Hael; não começar durante invasão (`Invasions.active`).

---

## Mundos, sistemas e gerador (ramo `universo`)

Atualizado em 27/12/2026, 14:50 de Brasília. Ramo do repositório: `universo`.

### Pronto
- 49 fichas de mundo, 17 sistemas, 420 bichos, 337 itens, 21 receitas (`mundos/`, `itens.json`, `receitas.json`). `ferramentas/validar.py` passa.
- Terrenos em Java de 23 mundos: Vênus, Europa, Mercúrio, Io, Titã, Plutão, Ceres, Fobos, Ganimedes, Calisto, Encélado, Jápeto, Miranda, Tritão, Caronte, Deimos, Planeta Nove e as seis primas da Terra. Entregues em `spacecraft/entregas/mundos/`. Vistos só na prévia fora do jogo.
- Gerador versão 3 (`gerador/`): primas da Terra geradas, raras, cerca de 1 a cada 364 sistemas, com todas as medidas perto das da Terra.

### Em andamento
1. Teste completo da versão 3 do gerador, 20 mil sistemas. O curto, de 4 mil, passou em tudo menos na parte de cada tema, que falha por azar em amostra pequena.

### Falta fazer
2. Terrenos dos sistemas famosos: proxima_b, trappist_1e, trappist_1f, farewell, twinshade, janssen, draugr, poltergeist, sirius_mirror, shallows, hardcloud, daybreak, tarval, endless_shelf. A receita de cada um está no campo `terrain` da ficha.
3. Terreno dos mundos gerados: uma classe que lê tema, formações e plantas do gerador e usa as peças de `Relief.java`.
4. Explicação `03-CONDICOES-E-VIDA.md`: como gravidade, pressão, gases e temperatura decidem bicho e planta.
5. Acertar textos antigos: `00-REGRAS.md`, `01-NAVEGACAO-E-PERDIDO.md` parte 7 (49 discos), `gerador/LEIA.md`.
6. `validar.py`: conferir também que cada prima da Terra tem ar, madeira, comida e todos os minérios comuns.
7. Quando o Create Hemomancia tiver arquivos, escolher o que cada vaga de `magia-vagas.json` solta.

### Depende da construção do mod
- Ligar os terrenos em `Surfaces.java` e registrar os fluidos `liquid_methane` e `ceres_brine`.
- Ligar o gerador: hoje `Universe.system()` só devolve o Sol. Usar a seed do mapa, e dar uma vaga no cosmos a cada sistema na primeira visita.

---

## Arte e texturas (ramo `arte-e-texturas`)

Branch `arte-e-texturas`. Atualizado em 2026-12-27.

### Onde está cada coisa
- `estudio/art/resources/assets/spacecraft/`: todos os PNG, modelos e blockstates (ids `zz_` são só teste).
- `estudio/art/tools/`: scripts que desenham tudo. `estudio/harness/`: mod de teste que abre o Minecraft 1.21.1 com o Create e tira fotos.
- `java/`: modelos dos bichos em LayerDefinition. `fotos/`: provas vistas em jogo.
- Para usar: copiar `estudio/art` e `estudio/harness` para `/home/user`, rodar `tools/restart.sh` e depois os scripts `*_foto.py`.

### Pronto
- 33 bichos, um disco por mundo, itens que esses bichos soltam, 14 peças `incomplete_`.
- 17 máquinas no estilo do Create, mais `machine_casing`, `navigation_computer`, `airlock_door`, `gas_pipe`, `power_cable`.
- Blocos dos 26 mundos do Sistema Solar, vistos em jogo.
- Blocos e 20 plantas das 6 primas da Terra, vistos em jogo.
- 67 texturas dos planetas gerados e os líquidos `liquid_methane` e `ceres_brine`, vistos só em prancha.
- Blocos dos 16 mundos dos sistemas famosos (`mundo4.py`), vistos em jogo (foto 44).

### Falta, em ordem
2. Ícones dos 106 materiais que os bichos soltam (`entregas/bichos/icones-que-faltam.json`). Primeiro os 13 que saem em todo planeta: woven_fur, elastic_hide, chitin_plate, living_gravel, bio_metal_scale, hard_wax, hum_crystal, never_ice_chip, flex_glass, clear_membrane, alien_meat, gland_glow, core_mote.
3. Uma tela de máquina completa no estilo "Latão e ponteiros" (`tela.py`, funções `b_`), depois todas: 17 máquinas, traje, estação do traje, hangar, mesa de trajetória, voo.
4. `textures/mob_effect/fogged_visor` 18x18.
5. Itens e blocos de `entregas/sobrevivencia/ferramentas/pendencias.json` (uns 281). Urgentes: advanced_circuit, thermal_fabric, heat_shield_tile, landing_gear, radar_dish.
6. Plantas: glow_kelp, vent_tube, tar_reed, cryo_orchid_plant, kite_seed, coral_shelf, anchor_vine, wine_lily, dust_wheat, dawn_reed, goodbye_bell.
7. Brilho animado de `venus_cracked_rock` (4 quadros), opcional.
8. Conferir em jogo a metade de cima da porta de ar, os planetas gerados pintados e os tijolos e polidos da Lua e de Marte.
9. Diagnóstico final de toda a arte e consertos.

### Regras de Uelder
- Nada pode parecer feito por IA. Nunca esticar textura. Perto do estilo do Minecraft.
- O que fica junto do Create tem que ser tão fiel que não se saiba qual é o original.
- Nota mínima 8,5 vista em jogo, com exigência dobrada.
- Nenhum texto de tela avisa que acelerar gasta mais do que a mesa de trajetória diz.

---

## Testes (ramo `testes`)

Atualizado em 27/12/2026, 17h50 UTC. Testado sobre a fonte de 27/12 03h02 UTC, a não ser onde diz outra coisa.
A máquina de testes não tem placa de vídeo nem som: tempo de quadro não vale como o de um PC real, e som só foi medido.

### Passou
- Voo Terra-Lua, volta da Lua, descida em Vênus e em Europa, sem tela de carregamento.
- Gravidade medida pelo pulo: Lua, Marte, Vênus, Europa. Nave largada no ar desce sozinha.
- Sobrevivência: cena `vida` 26 de 26, com o Create junto. Cena `morte` 16 de 16 (antes de entrar o Create).
- Servidor dedicado com dois jogadores: se veem voando, e quem cai no meio do voo volta sentado na nave.
- Reabrir mundo salvo (o aviso sumiu). Travada grande da subida (pior quadro foi de cerca de 500 para 293 ms).
- Sons repetidos de areia, rocha e passos do andarilho: consertados.
- 17 máquinas ao lado das do Create: nota 8,7. As 8 peças refeitas passaram na segunda olhada.

### Falhou e ainda não vi consertado
- A nave escurece de repente ao entrar no espaço.
- Decolagem pesada (126 a 189 ms por quadro aqui, contra 31 no espaço).
- O chat cobre o painel de voo.
- Cartela roxa (item sem textura) no holograma do vehicle_assembler.
- "NO SUIT" aparece no criativo.
- Cenas `bichos:*`: o jogador morre sem ar durante a primeira tomada, e as seguintes ficam sem ação. Falta dar traje ou ar ao jogador da cena.
- Blocos abaixo de 8,5 vistos em jogo: polished_venus_rock e polished_venus_tessera_rock (6, estilo antigo), venus_cracked_rock (7,5, o mesmo raio em todo bloco), mars_buried_ice (7,5, a mesma onda em todo bloco).

### Não testado
- Blocos de Europa, cinturão e dos outros mundos, em jogo.
- Bichos: raposa roubando item, marrada da cabra, elefante do Olimpo tonto, Rastejador perto do Espreitador, nascimento nos outros biomas, bichos montados dos mundos gerados.
- Piratas, naves perdidas e monstros do espaço (`perigos:*`).
- Combustíveis, buracos negros e incursões, nave habitável, alienígenas, armas das naves.
- Máquinas no comportamento do Create: eixo, força, óculos, chave.
- Casos à mão da sobrevivência: cano e cabo quebrados no meio, sala com mais de 4096 blocos, duas salas com escotilha, sair e voltar com máquina trabalhando, frio e calor até o fim, radiação, módulos.
- Naves: aparência suspensa, estão sendo refeitas.
- Diagnóstico geral do mod, no fim de tudo.

### Como rodar
`bancada/` tem o que uso: `rodar.sh <roteiro ou cena>`, `servidor.sh`, `dupla.sh` (dois jogadores), os roteiros e os programas de análise em `an/`. Os scripts esperam a pasta `~/teste`.
