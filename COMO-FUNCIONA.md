# Como a base funciona

NeoForge 21.1.268 para Minecraft 1.21.1, Java 21, Create 6.0.10 obrigatório, JEI opcional. Id do mod: `spacecraft`. Pacote: `dev.spacecraft`. Nomes e formatos: `CONVENCOES.md`. O que falta: `O-QUE-FALTA.md`.

## Compilar e testar
- `gradle compileJava`, `gradle build` (o jar sai em `build/libs`).
- `gradle runClient -Pcena=<nome>` abre o jogo, monta a cena, fotografa em `run/` e fecha. Cenas em `client/dev`. Exemplos: `dobra` (salto entre sistemas), `temas:N` e `tema:<id>` (mundos gerados), `chao:<mundo>` (terreno), `perigos:retratos`, `combustivel`, `bichos:v.<especie>`, `rift:chao`.
- `tools/bancada/fila.sh <pasta de teste> <cena...>` roda várias cenas em fila numa cópia de trabalho, com registro em `/tmp/c-<cena>.log`. `folha.py` junta fotos numa prancha.
- Para juntar ramos sem conflito nos idiomas: `tools/bancada/juntar_json.py` como merge driver (`git config merge.chaves.driver "python3 tools/bancada/juntar_json.py %O %A %B"`, e em `.git/info/attributes` os arquivos `lang/*.json`, `sounds.json` e tags com `merge=chaves`).

## Mundo sem tela de carregamento
- Uma dimensão só, `spacecraft:cosmos`, guarda tudo. Em z negativo fica o espaço (1 bloco vale 1 u, 8,149 blocos de chão por u). Em z positivo ficam as superfícies, cada mundo numa célula de 16384 blocos. O Overworld é a Terra.
- A nave sobe do chão para o espaço aos 1200 blocos e desce aos 1100, trocando de lugar no mesmo quadro. O servidor só troca quando o pedaço de chegada está pronto, senão o piloto perde a nave.
- Célula = índice do sistema * 32 + índice do corpo. **A ordem de sistemas, corpos e mundos nunca muda, só cresce no fim.** Mudar a ordem troca de lugar os planetas de quem já joga.
- x de 28,0 a 29,9 milhões com z positivo é reservado aos interiores das naves habitáveis.

## Universo sem fim
- Os sistemas escritos à mão estão em `resources/spacecraft/worlds.json` e nas fichas dos mundos. Os gerados saem da semente do mapa (`universe`, `core/Generated.java`), com ids `gen/x_y_z/planeta/lua`, e só são montados quando alguém chega perto.
- Cada sistema gerado ocupa uma vaga do cosmos a partir da 256. São 6298 vagas. Quando enchem, a mais antiga é reaproveitada, menos as que têm marca de jogador (pouso, bloco colocado, saída da nave) ou gente dentro.
- Salto entre sistemas: `ship/Warp.java` no servidor, `client/flight/WarpClient`, `WarpTunnel` e `StarChart` (tecla N) no cliente.

## Voo
- `client/flight/FlightClient.java`. Quem pilota calcula, o servidor confere e repassa. A mira anda com o mouse e a nave persegue a mira com amortecimento crítico: chega e para, sem balançar. Em cruzeiro o tremor é zero, por pedido de Uelder.
- Cada nave é uma ficha em `resources/spacecraft/ships/<id>.json` (`ShipSpec`). Modelo por `ShipModel.register`, avarias por `ShipHooks`, embarque por `Boarding.script`, empurrões de fora por `FlightForces.add`.

## Terreno e céu
- `world/Surfaces.java` escolhe o terreno de cada mundo. Os gerados usam `GenTerrain`, com cor e blocos de `GenBlocks` e `GenColors`.
- `client/sky` desenha planetas, estrelas e a passagem do chão para a esfera. `MapTexture` pinta o mapa de cada planeta numa fila própria.

## Frentes
`creature` bichos, `fuel` combustíveis, `peril` piratas e monstros, `life` sobrevivência e máquinas, `hangar` naves e armas, `rift` buracos negros e incursões, `alien` alienígenas (ramo `alienigenas`), `habitat` nave habitável (ramo `nave-habitavel`).
