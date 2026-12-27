# Testes: o que passou, o que falhou, o que falta

Atualizado em 27/12/2026, 17h50 UTC. Testado sobre a fonte de 27/12 03h02 UTC, a não ser onde diz outra coisa.
A máquina de testes não tem placa de vídeo nem som: tempo de quadro não vale como o de um PC real, e som só foi medido.

## Passou
- Voo Terra-Lua, volta da Lua, descida em Vênus e em Europa, sem tela de carregamento.
- Gravidade medida pelo pulo: Lua, Marte, Vênus, Europa. Nave largada no ar desce sozinha.
- Sobrevivência: cena `vida` 26 de 26, com o Create junto. Cena `morte` 16 de 16 (antes de entrar o Create).
- Servidor dedicado com dois jogadores: se veem voando, e quem cai no meio do voo volta sentado na nave.
- Reabrir mundo salvo (o aviso sumiu). Travada grande da subida (pior quadro foi de cerca de 500 para 293 ms).
- Sons repetidos de areia, rocha e passos do andarilho: consertados.
- 17 máquinas ao lado das do Create: nota 8,7. As 8 peças refeitas passaram na segunda olhada.

## Falhou e ainda não vi consertado
- A nave escurece de repente ao entrar no espaço.
- Decolagem pesada (126 a 189 ms por quadro aqui, contra 31 no espaço).
- O chat cobre o painel de voo.
- Cartela roxa (item sem textura) no holograma do vehicle_assembler.
- "NO SUIT" aparece no criativo.
- Cenas `bichos:*`: o jogador morre sem ar durante a primeira tomada, e as seguintes ficam sem ação. Falta dar traje ou ar ao jogador da cena.
- Blocos abaixo de 8,5 vistos em jogo: polished_venus_rock e polished_venus_tessera_rock (6, estilo antigo), venus_cracked_rock (7,5, o mesmo raio em todo bloco), mars_buried_ice (7,5, a mesma onda em todo bloco).

## Não testado
- Blocos de Europa, cinturão e dos outros mundos, em jogo.
- Bichos: raposa roubando item, marrada da cabra, elefante do Olimpo tonto, Rastejador perto do Espreitador, nascimento nos outros biomas, bichos montados dos mundos gerados.
- Piratas, naves perdidas e monstros do espaço (`perigos:*`).
- Combustíveis, buracos negros e incursões, nave habitável, alienígenas, armas das naves.
- Máquinas no comportamento do Create: eixo, força, óculos, chave.
- Casos à mão da sobrevivência: cano e cabo quebrados no meio, sala com mais de 4096 blocos, duas salas com escotilha, sair e voltar com máquina trabalhando, frio e calor até o fim, radiação, módulos.
- Naves: aparência suspensa, estão sendo refeitas.
- Diagnóstico geral do mod, no fim de tudo.

## Como rodar
`bancada/` tem o que uso: `rodar.sh <roteiro ou cena>`, `servidor.sh`, `dupla.sh` (dois jogadores), os roteiros e os programas de análise em `an/`. Os scripts esperam a pasta `~/teste`.
