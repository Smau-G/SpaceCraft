# Buracos negros, buracos de minhoca e incursões: o que falta

Código: https://github.com/Smau-G/SpaceCraft, ramo `buracos` (pacotes `rift`, `rift/machine`, `client/rift`, e parte de `client/sky`).
Ferramentas de ensaio e o gerador de modelos: `tools/buracos/` (`gen/maq.py` escreve modelos, receitas, textos e tabelas).
Fotos no jogo: `gradle runClient -Pcena=rift:maquinas`, `rift:chao`, `rift:espaco`, `rift:filme`.
Comando de teste: `/incursao comecar | parar | zerar | ir <0 a 1> | tranco | construir <incursor|teleportador>`.

## Pronto e visto no jogo
- Buraco negro que dobra a luz.
- Incursão completa: aproximação de 15 a 20 dias, colisão, implosão, buraco negro no lugar da Terra. Filme em `fotos/02-incursao-inteira.mp4`.
- Máquinas: incursor, teleportador, acionador, bobina, pedestal, sifão, coração de mundo, com anéis girando, feixe e planta fantasma.

## Pronto no código, ainda NÃO testado
- Receitas (todas), carga das máquinas com eixo de verdade, corações nos pedestais, disparo pelo altar.
- Quatro teleportadores a 1 milhão de blocos empurrando o outro mundo de volta (fase REPEL).
- Fim do mundo com jogador vivo: morte, itens, renascer.
- Vários jogadores e servidor separado.

## Falta fazer, em ordem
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
