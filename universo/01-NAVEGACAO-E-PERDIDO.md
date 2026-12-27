# Navegar, se perder e morar no espaço

A ideia: se perder tem que ser **possível e assustador**, e pode não ter volta. Decisão do Uelder em 26/12: ficar sem combustível no espaço pode ser o fim daquela viagem.

## 1. O mapa tem três peças, e cada uma pode falhar
| Peça | O que dá | Como falha |
|---|---|---|
| **Computador da nave** | Desenha o mapa e a rota | Sem energia, pancada forte, tempestade solar |
| **Ponte de sinal** (`relay_satellite`) | Diz onde você está. Alcance: um mundo e suas luas. Cada satélite enxerga o próximo até 60 mil u | Fora do alcance, atrás do planeta, satélite destruído |
| **Carta** | Os lugares que você já conhece | Só se perde em salto errado ou buraco de minhoca sem bússola |

Estados na tela, sempre com som próprio:
1. **Firme** (verde): posição, rota, tempo de chegada.
2. **Falhando** (âmbar): a posição dança até 5 mil u, letras trocam por 1 segundo, chiado baixo. Dura pelo menos 60 s antes de piorar.
3. **Cego** (vermelho): só os instrumentos analógicos: bússola de giro, velocidade, ar, combustível e a janela.
4. **Perdido**: cego **e** num sistema que não está na carta. O mapa apaga linha por linha, o painel escreve `SEM ORIGEM`, a música para por 10 segundos.

## 2. O que apaga o mapa
| Causa | Chance ou hora | Aviso | Como evitar |
|---|---|---|---|
| Tempestade solar | A cada 4 a 8 horas de jogo no sistema, dura 5 a 15 min | 3 min antes: luz da estrela pulsa, rádio chia | 3 `nav_beacon`, ou ficar na sombra de um mundo |
| Pancada forte (mais de 30% do casco) | Na hora | O próprio alarme de colisão | Escudo, `black_box_navigator` |
| Energia no zero | Na hora | 20%, 10%, 5% | Bateria, painel, `black_box_navigator` |
| Tempestade global (Marte e outros) | Ver o mundo | Parede no horizonte | `weather_satellite` |
| Salto de dobra com carga ruim | 4% se saltar com o motor abaixo de 100%; 0% com carga cheia | O painel mostra a chance antes de confirmar | Esperar carregar |
| Buraco de minhoca | 10% de sair em outro ponto do sistema de destino | Esfera treme antes | `wormhole_compass` zera |
| Pulsar e buraco negro | Sempre que perto | Ponteiros giram | `storm_sapphire` no painel (a Harpia já tem) |

Regras de justiça:
- Nunca duas causas ao mesmo tempo na primeira hora depois de chegar a um lugar novo.
- Salto errado cai em sistema com pelo menos um mundo onde dá para pousar. Voltar de lá é problema seu.
- A falha do mapa sozinha nunca apaga itens nem construções.

## 3. Como se achar de novo
Da mais fácil à mais trabalhosa:
1. **Voltar ao alcance**: a última posição boa fica como uma cruz riscada no vidro.
2. **`star_sextant`**: mirar 3 estrelas conhecidas, 20 s cada, com a nave parada. Acha a posição dentro do sistema.
3. **Faróis de pulsar**: cada pulsar pisca num ritmo só dele. Gravar 3 ritmos com `signal_recorder` devolve a posição na galáxia. É assim que sondas de verdade podem se achar.
4. **`home_beacon`, `deimos_pebble`, `closed_loop`**: apontam para a cama, sem dizer a distância.
5. **`mapmaker_heart`**: redesenha os 27 setores em volta.
6. **Pedir ajuda**: rádio ligado 20 minutos chama uma nave antiga à deriva, com um `star_chart_fragment`. 1 em 5 vezes é isca.

## 4. Combustível, a conta que engana
A mesa de trajetória diz quanto pôr no tanque. A conta dela está certa **para quem não acelera**. O jogo **não avisa** isso em lugar nenhum: nem na mesa, nem na dica do item, nem em conquista. Descobrir é parte do jogo. (Aviso para quem escreve textos: não estrague o segredo.)

- Acelerar deixa a nave 1,6 vez mais rápida e gasta 1,9 vez mais por distância. Subir acelerando gasta 1,6 vez.
- Tanque cheio pesa: até 15% a mais de gasto. A mesa já conta isso.
- A mesa pergunta "só ida" ou "ida e volta". Quem escolhe "só ida" recebe só a ida.
- O ponteiro do tanque é sempre verdadeiro. Quem presta atenção percebe a tempo.
- Números em `combustivel.json`, por nave. Com eles, encher para ida e volta e acelerar na ida deixa você no destino sem combustível para voltar, em toda viagem testada.

**Secou no espaço:** motor apaga, a nave segue na mesma direção para sempre. Sobram ar, bateria e o que houver a bordo. Pode salvar: outro jogador trazer combustível, nave perdida por perto, `solar_sail` instalada, cair perto de um mundo. Nada disso é garantido. **Não existe carregador de emergência.**

| Salto | Gasta | Alcance |
|---|---|---|
| Curto | 1 `metallic_hydrogen`, ou 3 dias parado com `solar_sail` | 12 anos-luz |
| Harpia | 1 `dobra_crystal` | 80 anos-luz |
| Ciranda | 1 `dobra_crystal` | 800 anos-luz |
| Ciranda com `deep_drive` | 1 `dobra_crystal` | 6000 anos-luz |

O primeiro salto da Harpia sai com `metallic_hydrogen` de Júpiter: alcança Próxima (4,25) e Sírius (8,6). Quem salta sem levar o da volta pode ter ido para sempre.

## 5. Morrer
Regras do Uelder, de 26/12:

| Onde morreu | Onde acorda | Itens |
|---|---|---|
| **No espaço** (fora de qualquer mundo, cinturões, perto do Sol ou de buraco negro) | Overworld | **Perdidos**, como no void |
| **Num planeta ou lua** | **No mesmo planeta ou lua** | Ficam onde você caiu, como no jogo normal |

- Conta como "no mundo" estar abaixo dos 1200 blocos em que o chão vira espaço. Nuvens de gigante contam como mundo.
- No planeta, a cama ou `hibernation_pod` daquele mesmo mundo vem primeiro. Sem cama, você acorda numa cápsula em lugar seguro, a 100 a 300 blocos de onde morreu, com traje simples emprestado, 10 min de ar, 2 `oxygen_canister` e 4 `space_ration`. O kit não entra em receita e some se você vestir outro, para ninguém fabricar trajes morrendo.
- Num gigante, a cápsula fica pendurada em balão.
- Morrer num planeta sem nave deixa você **preso lá**: é a parte "fudeu". Dá para construir tudo de novo, ou esperar resgate.
- A nave de quem morreu no espaço continua lá, à deriva, com o que está no porão. Pode virar nave perdida, e piratas podem achar antes de você.
- `ferryman_coin` é a única exceção no espaço: gasta-se sozinha e salva os itens, uma vez por moeda.

## 6. Morar lá para sempre
O que faz não precisar voltar: água de gelo, ar de água, comida da horta, metal dos asteroides, combustível de gigantes, energia de estrela ou fusão. Tudo que se fabrica na Terra se fabrica fora, menos madeira comum: leve mudas. Se esqueceu, `lean_tree` e `pulse_maple` dão madeira em outros sistemas.

Coisas que só acontecem com quem ficou muito tempo longe:
- 7 dias: o rádio da Terra fica mais fraco e mais espaçado.
- 30 dias: sonho ao dormir, com o som da chuva do Overworld.

## 7. Discos
Cada mundo tem **um disco e só um**. O lugar está no campo `disc` de cada ficha.
- Um único ponto por mundo, sempre o mesmo para todos: a primeira ocorrência da estrutura a partir do ponto zero do mundo leva o disco; as outras não.
- No multijogador, cada jogador pode pegar o seu nesse mesmo ponto, uma vez.
- Dica no jogo: a 64 blocos a melodia começa a soar baixinho, e aumenta até você achar.
- **Mundos gerados:** `UniverseGenerator.disc(id)` devolve o lugar (fração da volta e da largura do mundo) e a semente da música. No ponto fica o **Coreto Vazio** (`silent_bandstand`): plataforma redonda de 9 blocos com a pedra do lugar, 6 colunas, um toca-discos apagado no centro e um instrumento diferente por tema. O item é `music_disc_uncharted`, com o id do mundo guardado nele.
- A frase do campo `music` de cada tema em `gerador/temas.json` é o clima. Para fechar todos os discos, 49: a prateleira da Ciranda tem exatamente esse número de vagas para os fixos, e mais uma parede para os gerados.
- O disco da Terra não está na Terra. Está pregado na sonda que vai embora, no Cinturão de Kuiper.

## 8. Onde piratas, naves perdidas e monstros podem aparecer
Distâncias a partir do Sol, em u. "Por hora" é por jogador voando ali. Quem cria os encontros decide quais são; aqui está onde cabem.

| Zona | Onde | Piratas | Naves perdidas | Monstros |
|---|---|---|---|---|
| Quintal | até 3000 u da Terra | nunca | 1 satélite velho | nunca |
| Rotas internas | 2500 a 15000 | 0,3 por hora | 0,5 | nunca |
| **Cinturão de Asteroides** | 17000 a 23000 | **1,5: o ninho deles** | 1,5 | 0,2 |
| Júpiter e Saturno | até 9000 u de cada um | 0,7 | 1 | 0,2, nas sombras das luas |
| Portal de Saturno | 9000 u de Saturno | 0,5, esperando quem sai | **2: gente que voltou errado** | 0,3 |
| Vazio externo | 85000 a 160000 | 0,2 | 0,7 | 0,5 |
| **Kuiper** | 165000 a 185000 | 0,1 | 1 | **1: os velhos e grandes** |
| Outras estrelas | sistemas de nível 5 | 0,6 | 1 | perigo do sistema x 0,2 |
| Sistema gerado calmo (perigo 1 e 2) | todo | 0,4 | 0,5 | 0,2 |
| Sistema gerado bravo (perigo 4 e 5) | todo | 0,3 | 1,5 | 1 |
| Pulsar e buraco negro | todo | nunca | 2 | 1,5, só os adaptados |

- Nunca durante subida, descida ou túnel de dobra, nem nos primeiros 10 minutos num sistema novo.
- No máximo um encontro por vez. Depois de um, 15 minutos de sossego.
- Monstro de espaço não entra em mundo, e bicho de mundo não vai para o espaço. Os que já moram nos cinturões (`rock_mimic`, `lode_whale`, `hull_barnacle`, `heat_leech`) seguem como estão.
- Todo encontro forte avisa: radar, som no casco ou estrelas que somem atrás de algo.

## 9. Calor que entorta o horizonte
Campo `heat_haze` nas fichas: `strength` de 0 a 1 e `when` ("sempre" ou "de dia"). Têm: Mercúrio, Vênus, Lua (fraco, de dia), Sol, Gargântua (fraco), Janssen, a chuva de vidro e o Espelho de Sírius. Nos gerados, `Export.world` calcula igual: a partir de 50 °C, força = (temperatura - 50) / 400 + 0,2.
Além disso, em qualquer mundo: em volta de lava, brasa e motor ligado, num raio de 12 blocos; e deserto do Overworld ao meio-dia, bem de leve (0,15). Lua e Mercúrio não têm ar e na vida real não tremeriam: é licença, porque fica bonito.

## 10. Temperatura
Cada ficha traz `temperature.day` e `temperature.night` em °C. A região manda mais que o mundo: se `biomes[].temperature` existir, use a dela. Nos gerados, `Export.world` dá `temperature_day_night` (dia, noite).

Conta sugerida, para o valor num ponto:
1. **Alvo** = noite + (dia - noite) x sol. `sol` vai de 0 (noite, ou sombra em mundo sem ar) a 1 (sol a pino).
2. **O alvo não chega na hora.** `temperature.swing_s` é quantos segundos leva para andar metade do caminho: 20 sem ar, 90 com ar fino, 240 com ar normal, 600 com ar pesado. Na Lua, entrar na sombra de uma pedra já congela.
3. **Debaixo da terra**, a partir de 16 blocos, vale a média entre dia e noite, parada. Cavar um buraco salva da noite de Mercúrio.
4. **Lava, fogo, motor ligado** somam calor perto; sala fechada com `thermal_regulator` fica em 21 °C.

Os extremos: Mercúrio 430 de dia e -180 à noite; Lua 120 e -150, cratera de sombra -240; Io dentro da cratera 900; Janssen 1540. Nos gerados, mundo sem ar varia de 150 a 350 °C entre dia e noite; os refúgios variam no máximo 160.

## 11. Viagem longa, na nave habitável
As naves rápidas ficam como estão. A nave habitável é lenta de propósito: a graça é morar nela no caminho.

- **Cruzeiro: 80 u/s.** Tempo mínimo de qualquer viagem: 3 minutos.

| Da Terra até | Tempo, conforme a posição dos planetas |
|---|---|
| Lua, Marte, Vênus, Mercúrio | 3 a 4 min |
| Cinturão, Ceres | 3 a 6 min |
| Júpiter | 7 a 10 min |
| Saturno | 13 a 16 min |
| Urano | **21 a 25 min** |
| Netuno | **30 a 33 min** |
| Plutão | **33 a 36 min** |
| Kuiper, Nono Planeta | **35 a 41 min** |
| Outra estrela até 12 anos-luz | **20 min** de túnel |
| Até 80 anos-luz | **30 min** |
| Mais longe | **40 min** |

- **Peso** muda o combustível e se a nave consegue sair do chão. Não muda o tempo, senão uma nave gigante levaria horas. Regra: empuxo menor que peso x gravidade do mundo = não decola. Uma nave gigante sai fácil da Lua e pode nunca sair da Terra: construir em órbita ou na Lua vira estratégia.
- Por que escolher a lenta: carrega muito, planta, fabrica no caminho, e leva a base junto.
- O segredo do combustível vale nela também: o recomendado é para quem não acelera.

**Parada em órbita.** `orbit.parking_u` em cada ficha é a distância do centro onde ela espera, livre de luas e anéis. Nos gerados, `parking_u` em cada planeta. Uma volta a cada 20 minutos, com o mundo passando na janela e a luz mudando de dia para noite. Parada, gasta só energia. Desce-se de lá com nave pequena.

**Pouso.** Procura um lugar plano do tamanho da nave, com desnível de até 6 blocos. Sem lugar, avisa e fica em órbita. Gigantes gasosos, estrelas e buracos negros não têm pouso: só órbita. A rampa abre para o lado mais baixo.

## 12. Povos
Quem é cada povo está com a tarefa "Criar alienígenas e invasões". Onde vivem está em `gerador/povos.json` (`fixed`), e cada lugar é uma estrutura na ficha do mundo, com o bioma no campo `biome`.

| Povo | Onde vive |
|---|---|
| Tarv | **Tarval** (mundo natal), postos em Kuiper e TRAPPIST-1e |
| Okrun | Vênus (nunca param), Mercúrio (viram estátua à noite, o sol acorda), Janssen |
| Drenn | Geleira escura de Próxima b; saqueiam Duas-Sombras à noite |
| Bolm | Oceano de Europa; estudam a onda em Mar Raso |
| Elui | Nuvens de Júpiter e Saturno; 1 a cada 6 gigantes gerados |
| Pauru | TRAPPIST-1f, com colônia em 1e: o que você fez num, sabem no outro |
| Tessar | Jápeto, Adeus, Draugr, Estante |
| Tchip | Cinturão, Ceres, Kuiper, e perto de naves perdidas |
| Numi | Feira em Alvorada; tendas em Titã e Encélado |
| Hael | Gargântua e Estante |
| Sarn | Sem casa; marcas em Duas-Sombras e no Espelho de Sírius |
| Miral | Uma casa em Poltergeist; o resto nos gerados |
| Ixel | Só nos gerados |

**Mundos gerados** (`people` na ficha exportada, ou nulo): 1 em cada 8 tem povo só dele, com corpo, cabeça, membros, pele, roupa, tecnologia, humor, cumprimento, voz, o que quer e o que dá em troca. Perto de 1 em cada 6 tem um dos povos conhecidos, escolhido pelo clima. `x` e `z` são o lugar da vila principal. Sem ar, ninguém aparece sem traje ou crosta.

**Até onde a invasão Tarv chega:** qualquer mundo com base de jogador e sinal alto, inclusive gerados. A Terra só depois do primeiro pouso fora dela. Dentro da Mata Muda de Tarval nenhum sinal sai; `hush_silver` e a mariposa `muffle_moth` escondem máquinas em qualquer lugar. Em Tarval, `first_answer` manda a invasão embora sem luta, uma vez cada.
**Achar Tarval:** não aparece no mapa. 3 `signal_recorder` com chamados Tarv gravados, tirados dos postos, mostram a direção.

## 13. Create
O Create é obrigatório. As receitas são lideradas por "Criar máquinas, oxigênio e sobrevivência". `ferramentas/create-ids.json` lista as peças que existem no Create 6.0.11 e não deixa entrar receita com peça que não se fabrica (como aço sombrio e radiância refinada). Para quem mora longe da Terra, `create:raw_zinc` existe em Marte, no Cinturão e em muitos mundos gerados. Latão sem Blaze: o forno a arco faz, só com energia e mais devagar. As 20 receitas de equipamento já levam uma peça do Create cada.
