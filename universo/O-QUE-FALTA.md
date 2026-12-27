# O que falta nesta parte (mundos, sistemas, gerador)
Atualizado em 27/12/2026, 15:15 de Brasília. Ramo do repositório: `universo`.

## Pronto
- 49 fichas de mundo, 17 sistemas, 420 bichos, 337 itens, 21 receitas. `ferramentas/validar.py` passa.
- Terrenos em Java de 36 mundos: 17 do Sistema Solar, as seis primas da Terra e 13 dos sistemas famosos. Entregues em `spacecraft/entregas/mundos/`. Vistos só na prévia fora do jogo.
- Gerador versão 3: primas da Terra geradas, 1 a cada 377 sistemas; espaço sem fim, igual para a mesma seed. Teste de 20 mil sistemas passou inteiro.
- `03-CONDICOES-E-VIDA.md`.

## Falta fazer aqui
1. Farewell é o terreno mais fraco (nota 7): falta bosque dourado em anel e torre sem porta. A ficha não tem bloco de madeira; criar um com a frente de texturas.
2. Madeira e copa próprias para Trappist-1 e, se a frente de texturas desenhar.
3. Quando o Create Hemomancia tiver arquivos, escolher o que cada vaga de `magia-vagas.json` solta.
4. Ver cada terreno dentro do jogo e corrigir o que ficar abaixo de 8,5.
5. A Estante (`endless_shelf`) não tem terreno aqui: não é planeta, é da frente de buracos negros.

## Depende da construção do mod
- Ligar os terrenos novos em `Surfaces.java`, trocar o `Relief.java` e registrar os fluidos `liquid_methane` e `ceres_brine`.
- Trocar a cópia do gerador pela versão 3.
