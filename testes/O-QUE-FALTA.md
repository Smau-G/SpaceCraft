# Testes: o que passou, o que falhou, o que falta

Atualizado em 27/12/2026, 18h10 UTC. Testado sobre a fonte de 27/12 03h02 UTC, a não ser onde diz outra coisa.
A máquina de testes não tem placa de vídeo nem som: tempo de quadro não vale como o de um PC real, e som só foi medido.

**Parado em 27/12 às 18h14 UTC a pedido de Uelder. Só recomeçar quando Uelder pedir.**

## Passou
- Voo Terra-Lua, volta da Lua, descida em Vênus e em Europa, sem tela de carregamento.
- Gravidade medida pelo pulo: Lua, Marte, Vênus, Europa. Nave largada no ar desce sozinha.
- Sobrevivência: cena `vida` 26 de 26, com o Create junto. Cena `morte` 16 de 16 (antes de entrar o Create).
- Servidor dedicado com dois jogadores: se veem voando, e quem cai no meio do voo volta sentado na nave.
- Reabrir mundo salvo (o aviso sumiu). Travada grande da subida (pior quadro foi de cerca de 500 para 293 ms).
- Sons repetidos de areia, rocha e passos do andarilho: consertados.
- 17 máquinas ao lado das do Create: nota 8,7. As 8 peças refeitas passaram na segunda olhada.

- Versão do main de 27/12 17h43: `vida` 26 de 26, `combustivel` 15 de 15, 13 cenas `perigos:*` sem travar.
- Ramo `bichos`: elefante tonto na parede, cabra escalando, mímico lutando. Bichos nascem sozinhos em Titã, Europa, Io e num planeta sorteado.
- Blocos dos outros mundos vistos em jogo: nota geral 8,7.
- Main 6b46755e (27/12 18h07 UTC): `morte` 16 de 16 já com o Create, `create` 13 de 13 (dínamo, motor, montador, refinaria, receitas).
- Mesma versão: `hab:prova` foi da Lua a Marte e pousou sem cair. Fotos em `fotos/nave-habitavel-prova.jpg`, ainda sem nota.
- Servidor com dois jogadores na main das 18h03: funciona, com o defeito abaixo.

## Falhou e ainda não vi consertado
- Servidor engasgou 2,5 s em voo e recusou o movimento da nave ("89 blocos num tick"). A nave ficou uns 180 blocos longe entre o piloto e o servidor. Visto uma vez. Enviado a quem constrói o mod.
- `hab:prova`: vários avisos de travada no desenho da nave (ShipSmoke, HabitatMesh) e 9,4 s para os chunks do lugar novo. Falta medir; a máquina não tem placa de vídeo. Não enviado ainda.
- Blockstates com erro de variante: k452_heavy_wheat, t700_drag_wheat, tee_peat_rice, lean_log, pulse_maple_log. Vistos com a minha bancada, que registra blocos provisórios: conferir no mod puro. Não enviado ainda.
- A nave escurece de repente ao entrar no espaço.
- Decolagem pesada (126 a 189 ms por quadro aqui, contra 31 no espaço).
- O chat cobre o painel de voo.
- Cartela roxa (item sem textura) no holograma do vehicle_assembler.
- "NO SUIT" aparece no criativo.
- Marte aparece como disco laranja liso na aproximação (cena `perigos:chamado`). Dizem que foi consertado; a cena rodou de novo sem cair, mas não olhei as fotos.
- A linha "signal at N m" cobre o nome do item na mão.
- Uma Gralha atravessa a nave do jogador na cena `perigos:ripper`.
- O mímico anda com os pés 0,24 bloco acima do chão. A raposa não roubou nada e a cabra não deu marrada nas cenas.
- `iapetus_eye_tile` (6) lê como adesivo, o mesmo olho em todo bloco. Chão de Marte misturado com pó: ruído forte de longe.
- Blocos abaixo de 8,5 vistos em jogo: polished_venus_rock e polished_venus_tessera_rock (6, estilo antigo), venus_cracked_rock (7,5, o mesmo raio em todo bloco), mars_buried_ice (7,5, a mesma onda em todo bloco).

## Não testado
- Bichos: raposa roubando item, marrada da cabra, Rastejador perto do Espreitador, e o resto dos mundos.
- Dano e roubo dos piratas com o casco definitivo.
- Troncos e plantas dos mundos primos: o meu teste não registra o eixo, precisam entrar no mod antes.
- Buracos negros e incursões (`rift:maquinas`), alienígenas (`alien:...`), armas das naves. Eram os próximos da fila.
- Máquinas no comportamento do Create: eixo, força, óculos, chave.
- Casos à mão da sobrevivência: cano e cabo quebrados no meio, sala com mais de 4096 blocos, duas salas com escotilha, sair e voltar com máquina trabalhando, frio e calor até o fim, radiação, módulos.
- Naves: aparência suspensa, estão sendo refeitas.
- Diagnóstico geral do mod, no fim de tudo.

## Como rodar
`bancada/` tem o que uso: `rodar.sh <roteiro ou cena>`, `servidor.sh`, `dupla.sh` (dois jogadores), os roteiros e os programas de análise em `an/`. Os scripts esperam a pasta `~/teste`.
