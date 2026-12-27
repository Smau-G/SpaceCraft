# Universo SpaceCraft: regras gerais

Alvo: NeoForge 1.21.1. Este é o desenho; o código-fonte fica com a tarefa "Construir o mod espacial".
Ids em inglês minúsculo com `_`; nomes de tela em `name.pt` e `name.en`. Namespace provisório: `spacecraft:` (se o código escolher outro, vale o do código).

## Arquivos
| Arquivo | Para quê |
|---|---|
| `mundos/<id>.json` | Um mundo por arquivo: gravidade, céu, relevo, blocos, minérios, bichos, perigos, estruturas |
| `itens.json`, `receitas.json`, `veiculos.json` | Materiais, crafts, naves, sondas, satélites |
| `sistemas.json` | Estrelas e órbitas de todos os sistemas fixos |
| `gerador/` | Geração automática de sistemas, com código Java (comece por `gerador/LEIA.md`) |
| `01-NAVEGACAO-E-PERDIDO.md` | Mapa, falha do mapa, combustível, morte, zonas de encontro, calor no horizonte, temperatura, viagens longas e órbita, povos, Create |
| `combustivel.json` | Gasto por nave, parado e acelerando |
| `ferramentas/validar.py` | Confere tudo: nada citado sem existir, nada impossível de fabricar |

## Os cinco princípios
1. **Cada mundo tem uma frase, uma cor e um momento.** `theme`, `palette` e `wow`. Se dois mundos cabem na mesma frase, um deles sai.
2. **A gravidade muda o jeito de jogar**, não só a altura do pulo: relevo, bichos e perigos são desenhados para ela.
3. **O perigo avisa antes.** Todo perigo tem `warning` (som ou imagem, com segundos de antecedência) e `counter` (o que o jogador pode fazer).
4. **O raro é raro por causa do lugar**, não só da sorte: o recurso raro fica no ponto mais perigoso ou mais difícil de achar.
5. **Parece Minecraft.** Tudo em blocos 16x16 desenhados à mão, nada esticado, nada realista demais.

## Gravidade
`gravity` é múltiplo da Terra. Aplique num lugar só: multiplicar o retorno de `Entity.getGravity` pelo `gravity` da posição, o que vale para seres vivos, itens, flechas e areia. **Não** mexa também no atributo `minecraft:generic.gravity`, senão a gravidade conta duas vezes. (Sugestão da pasta `estudo-mods`, ainda sem teste em jogo.) Miranda pede arrasto de queda 0,995 em vez de 0,98.
Pulo medido com a física do jogo (v = (v - 0,08g) x 0,98, impulso 0,42):

| g | altura | tempo no ar |
|---|---|---|
| 0,06 | 9,1 blocos | 6,5 s |
| 0,17 | 4,9 | 2,8 s |
| 0,38 | 2,7 | 1,4 s |
| 0,7 | 1,7 | 0,8 s |
| 1,0 | 1,25 | 0,6 s |
| 1,3 | 1,03 (no limite) | 0,5 s |
| 1,6 | 0,9 | não sobe bloco |

Acima de 1,3 g o traje precisa do módulo `exo_legs` (sobe 1 bloco andando). Dano de queda: multiplique a distância segura por 1/g.
Limites: 0,03 a 2,0. Gigantes gasosos são jogados em plataformas e nuvens, sem chão.

## Ar, temperatura, radiação
- `pressure` 0 = vácuo (sem som externo, só o que vem pelo chão e pelo capacete), 1 = Terra, 90 = Vênus.
- Temperatura em °C. Traje básico aguenta de -150 a 130. Fora disso precisa do módulo certo.
- `radiation` 0 a 3: 0 nada; 1 lento; 2 precisa de blindagem; 3 mata em 2 minutos sem blindagem.

## Escala e viagem
Medidas do código: 1 u = 1 bloco no espaço e 8,149 blocos no chão. Raio de mundo com chão: 20 a 320 u. Altura: y -64 a 320 em todos. Um sistema cabe em 190 mil u. Onde o corpo é maior que 320 u (gigantes, estrelas, buraco negro), `orbit.region_radius_u` diz o tamanho do lugar jogável e `body_radius_u` o tamanho visto do espaço.
| Nave | Velocidade de cruzeiro | Viagem típica |
|---|---|---|
| Nível 1 | 20 u/s | Terra-Lua, 70 s |
| Nível 2 | 60 u/s | Terra-Marte, 75 a 340 s |
| Nível 3 | 160 u/s | Terra-Júpiter, 200 a 300 s |
| Nível 4 | 600 u/s | Terra-Plutão, 5 min |
| Nave habitável | 80 u/s | Terra-Netuno, 30 min (ver `01`, parte 11) |
| Nível 5+ | 800 u/s no sistema, dobra entre estrelas | 40 a 90 s de túnel |

Subida e descida: o mundo vira esfera aos poucos até 1200 blocos acima do chão. Não há corte: o chão perde detalhe e escurece para a cor `sky.top`, as estrelas entram, a curva aparece. Cada mundo traz `descent`, a cena da chegada.

## Níveis de acesso
| Nível | Nave | Abre |
|---|---|---|
| 1 | Pardal | Órbita da Terra e Lua |
| 2 | Andorinha | Marte, Fobos, Deimos, Vênus, Mercúrio |
| 3 | Gavião | Cinturão de Asteroides, Ceres, Júpiter, Saturno e luas |
| 4 | Arara | Urano, Netuno, Plutão, Cinturão de Kuiper, buraco de minhoca |
| 5 | Harpia | Outras estrelas, sistemas gerados |
| 6 | Ciranda | Pulsares, buracos negros |

## Material que cada mundo entrega
| Mundo | Material principal | Raro |
|---|---|---|
| Terra | `raw_bauxite` (alumínio) | |
| Lua | `ilmenite` (titânio), `helium3_dust`, `lunar_ice` | `lunar_tear` |
| Marte | `raw_cobalt`, `perchlorate` | `mars_opal` |
| Fobos / Deimos | `carbon_dust` | `monolith_shard` (só Fobos) |
| Vênus | `raw_tungsten`, `sulfur`, `acid_bucket` | `phosphine_pearl` |
| Mercúrio | `raw_chromium` | `sun_diamond` |
| Cinturão | `raw_nickel`, `raw_platinum`, `raw_iridium` | `pallasite_gem` |
| Ceres | `sodium_salt` | `brine_heart` |
| Júpiter | `deuterium_canister` | `metallic_hydrogen` |
| Io | `ionite`, `sulfur` | `living_obsidian` |
| Europa | `deuterium_ice`, `biolume_gel` | `abyssal_pearl` |
| Ganimedes | `natural_magnet` | `aurora_shard` |
| Calisto | `ancient_ice` | `primordial_amber` |
| Saturno (anéis) | `ring_ice` | `ring_pearl` |
| Titã | `methane_bucket`, `tholin` | `cryo_orchid` |
| Encélado | `silica_pearl` | `geyser_heart` |
| Jápeto | `dark_dust` | `ridge_relic` |
| Urano | `pressed_diamond` | `storm_sapphire` |
| Miranda | `fractured_quartz` | `verona_crystal` |
| Netuno | `superionic_ice` | `abyss_blue` |
| Tritão | `nitrogen_ice` | `retrograde_stone` |
| Plutão | `nitrogen_ice` | `pluto_heart` |
| Caronte | `red_tholin` | `ferryman_coin` |
| Kuiper | `comet_ice`, `antimatter_trace` | `origin_stone` |
