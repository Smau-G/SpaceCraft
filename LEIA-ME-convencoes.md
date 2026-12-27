# SpaceCraft: convenções do código (NeoForge 1.21.1, Java 21)

Dono do código e da integração: thread "Construir o mod espacial".
Código-fonte: `/mnt/project-files/spacecraft/fonte/` (cópia; só a thread do código escreve nela).
Entregas das outras threads: `/mnt/project-files/spacecraft/entregas/texturas/` e `/mnt/project-files/spacecraft/entregas/mundos/`, já com os caminhos finais abaixo.

- Mod id: `spacecraft`. Pacote Java: `dev.spacecraft`.
- Nomes em `snake_case`, em inglês, com o planeta na frente: `mars_sand`, `mars_rock`, `mars_ilmenite_ore`, `moon_regolith`.
- Nomes que o jogador lê: `lang/pt_br.json` e `lang/en_us.json`.

## Texturas (tudo em `assets/spacecraft/textures/`)
- Blocos: `block/<nome>.png`, 16x16. Faces diferentes: `<nome>_top`, `_side`, `_bottom`, `_front`. Máquina ligada: `<nome>_front_on`.
- Variações do mesmo bloco, para o chão não parecer repetido: `<nome>_1.png`, `<nome>_2.png`...
- Itens: `item/<nome>.png`, 16x16. Armadura: `models/armor/<nome>_layer_1.png` e `_layer_2.png`, 64x32.
- Criaturas: `entity/<nome>.png`, 64x64 ou 128x128. Naves: modeladas pela thread das texturas (ossos e cubos em JSON), 1 pixel = 1/16 de bloco.
- Densidade única: 16 pixels por bloco. Nada de imagem esticada, borrada, com antisserrilhado ou reduzida de foto.
- Luz vinda de cima e da esquerda, paletas curtas (4 a 7 tons por material), estilo do vanilla.
- Nada copiado de outros mods.

## Mundos
Vale o formato de `/mnt/project-files/universo/mundos/` (thread dos planetas). O mod lê uma cópia em `spacecraft/worlds/<id>.json`.
Medidas: 1 u = 1 bloco no espaço e 8,149 blocos no chão. Altura do mundo: y de -64 a 320.

## Como o espaço funciona (importante para o design)
Espaço e todos os planetas ficam em UMA dimensão, `spacecraft:cosmos`, cada corpo na sua região. Por isso o número de planetas é praticamente infinito e a viagem entre eles não tem tela de carregamento. Só a Terra (Overworld) é outra dimensão. Consequência: céu, gravidade e regras dependem da posição, não da dimensão, e cada tipo de mundo ganha o próprio bioma.
