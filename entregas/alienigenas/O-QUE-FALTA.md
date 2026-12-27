# Alienígenas e invasões: o que falta (2026-12-27)

## Onde está cada coisa
- Código: `src/main/java/dev/spacecraft/alien/` (ligado por `ModAliens.init(bus)`), cenas de teste em `client/dev/AlienScenes.java`.
- Arte de todos os povos, inclusive a leva 3 ainda fora do jogo: `entregas/alienigenas/arte/`. Scripts: `entregas/alienigenas/ferramentas/`. `install.py` copia para o mod.

## Pronto e visto em jogo (falta entregar)
- Leva 1: Tarv (5, com cápsula, nave-mãe e invasão em etapas) e Numi (4, com caravana e acampamento).
- Leva 2: Tchip (4), Pauru (4), Okrun (4).

## Falta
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
