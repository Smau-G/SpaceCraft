# Alienígenas e invasões: o que falta (2026-12-27, parado a pedido de Uelder)

## Onde está cada coisa
- Branch `alienigenas`, em cima do main 3b1db96. Compila e roda.
- Código: `src/main/java/dev/spacecraft/alien/`, ligado por `ModAliens.init(bus)` em SpaceCraft.java. Cenas de teste: `client/dev/AlienScenes.java`.
- Arte: `entregas/alienigenas/arte/`. Scripts: `entregas/alienigenas/ferramentas/` (`install.py PASTA` copia arte, nomes, itens e trocas para o mod; os caminhos supõem /home/user/art).
- Gravações: `/mnt/project-files/spacecraft/entregas/alienigenas/videos/`.
- Conserto separado para o main: commit "Céu: o globo pintado não cobre mais casas e bichos em terreno alto".

## Pronto e visto em jogo: 9 povos, 37 tipos
Tarv (com cápsula, nave-mãe e invasão em etapas), Numi, Tchip, Pauru, Okrun, Drenn (com a montaria Hurr), Ixel, Bolm, Sarn.

## Falta, nesta ordem
1. Montar o vídeo dos povos com as gravações e mandar para Uelder.
2. Escrever a nota de entrega e avisar "Construir o mod espacial" e "Testar tudo no mod".
3. Regravar a cena `invasao` inteira depois do conserto do céu, com a câmera vendo a luta (as paredes tapam o jogador).
4. Ainda não testado em jogo: nascimento natural das levas 2 e 3, Bolm dentro da água e salvando quem se afoga, montar o Hurr domado, trocas da leva 3, duelo com aprendiz, rastreador e Anciã até o fim, sino do domador, servidor dedicado.
5. Vidreira Bolm: conferir o sopro do vidro de lado; de frente o cano tapa o corpo dela.
6. Leva 4: Elui, Tessar, Miral, Hael (o Hael aparece antes do primeiro sinal de uma incursão).
7. Povos dos planetas gerados, moldados por gravidade, pressão, gases e temperatura (`universo/gerador/povos.json`), e visitantes por clima.
8. Construções e vilas de cada povo.
9. Sons: todos mudos.
10. Trava com as incursões: usar `rift.Incursion.active(level)` em `Invasions.HOLDS` quando entrar no main.
