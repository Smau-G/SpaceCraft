# Naves: o que falta
Parado a pedido de Uelder em 27/12/2026, 18:14 UTC. Só recomeçar quando Uelder pedir.
Tudo está no branch `naves` de Smau-G/SpaceCraft. Código em `hangar/`, escultura, testes e filmagem em `tools/naves/`.

## Feito nesta fase
- Oficina, sete armas, avarias, partes que se soltam, motor nuclear a hidrogênio e foguetes auxiliares. 97 conferências de lógica passaram no jogo (`Checks.java`), antes da troca do modelo do caça.
- Primeiro caça sem tema de pássaro: id `carcara`, nome proposto **Florete**. Modelo em `tools/naves/jatos.py`. O nome na tela ainda não mudou.
- Luz que segue a curva do casco (`s.soft=True` em `vox.py`; `ShipMesh.java`).
- Piloto automático de filmagem com peso, `estudio/.../Cena.java`, cenas em `tools/naves/cenas/`.

## Falta
1. Uelder dizer se o Florete está no caminho certo.
2. Refazer no mesmo estilo, sem mudar ids: `swallow`, `hawk`, `macaw`, `harpy`, `beija_flor`, `uirapuru` (corpo e 20 peças) e o Pardal (`sparrow`, passou para cá). Nomes propostos: Adaga, Sabre, Bigorna, Aríete, Canivete, Soberana, Estilete.
3. Trocar nomes em `textos.py`; o desenho "penas" da pintura e a voz também lembram pássaro. Rodar `fichas.py`, `armas.py mounts` depois de cada malha.
4. Florete: conferir a cabeça do piloto dentro do vidro e a bolha de fumaça redonda da explosão do jogo ao bater no chão ou na água.
5. O voo firme em `FlightClient` é de "Construir o mod espacial". Conferir com o Florete quando estiver na `main`.
6. Pôr `warp_ly` nas fichas das naves que saltam entre sistemas (12 de base).
7. Acoplagem: mira com `HabitatClient.port`, prender com `Habitats.dock(server, entidade, piloto)` a até 6 blocos, saída por `Docking.leaving`, e desenhar a nave presa do lado de fora (`Habitat.guests`, `HabitatClient.SHIPS`). Está no branch `nave-habitavel`; ainda não foi testado com nave de verdade.
8. Testar: broca corrigida, combate no espaço, vários jogadores, servidor dedicado, oficina e ícones das armas.
9. Receitas das peças e das armas com máquinas do Create; atualizar `universo/veiculos.json` e rodar `validar.py`.
10. Voo de 1 milhão de blocos sem congelar o terreno, com "Construir o mod espacial".
11. LEIA-ME da entrega, sons finais das armas, diagnóstico final e trechos para o trailer.

## Como retomar
`tools/naves/start.sh` abre o jogo de teste (usa `/home/user/ship` como pasta de trabalho, com ligações para o repositório; o arquivo `NATURAL` nela escolhe o mundo de montanhas). `v1.py ID` fotografa, `pre.py` gera o terreno, `fc.py CENA` filma, `ck.py` roda as conferências.
