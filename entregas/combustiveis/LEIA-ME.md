# Combustíveis: como ligar no mod

Conferido em jogo sobre a `fonte/` de 27/12, 03:02 UTC, em mundo limpo: `./gradlew runClient -Pcena=combustivel` (15 de 15, sai no log como `[FUEL]`). `-Pcena=combustivel-filme` grava o vídeo.

## Ligar
`python3 ferramentas/juntar.py <pasta do projeto>`. Ele copia código e recursos, junta a etiqueta da picareta e faz as ligações em `SpaceCraft.java`, `LifeClient.java` (textura própria para os 5 fluidos antigos) e `Film.java` (dois métodos públicos). Pode rodar de novo.

## O que entra
- **7 máquinas** movidas pela rotação do Create, sem energia elétrica e sem tela: `pumpjack`, `distillation_tower`, `chemical_reactor`, `cryogenic_plant`, `cryogenic_sphere`, `fuel_tower`, `combustion_engine`. Um item monta a máquina inteira; quebrar qualquer parte leva tudo. Os óculos do Create mostram o conteúdo.
- **21 fluidos** com balde. Oito combustíveis de nave, registrados em `Fuel.YIELD` (subida/viagem, querosene = 1): etanol 0,65/0,6; hipergólico 0,9/0,9; RP-1 1/1; metalox 1,15/1,25; hidrolox 1,1/1,7; deutério 1/1; hélio-3 1,2/1,6; antimatéria 1/1.
- **Itens:** `seismograph` (acha petróleo), `solid_propellant`, `solid_booster` e `nuclear_engine` (os dois últimos ainda não fazem nada sozinhos: são para a nave suprema).
- **Receitas:** tipo `spacecraft:fuel_process` em `recipe/fuel/`, mais `create:mixing` e `create:mechanical_crafting`. Páginas do JEI prontas.
- **Petróleo:** sai da semente do mundo, nada é salvo. Uns 1 em cada 3 quadrados de 192 blocos tem campo. Mundos respiráveis dão petróleo, mundos gelados de ar grosso dão metano líquido, o resto não dá nada.
- **Ar por mundo** na usina: respirável dá oxigênio e nitrogênio, gigante gasoso dá hidrogênio, mundo gelado de ar grosso dá metano e nitrogênio, o resto dá gás carbônico.
- **Naves:** a torre abastece qualquer entidade que implemente `Vessel`, parada e sem piloto, até 12 blocos.

## Apagar depois de ligar (contrato com a sobrevivência)
`recipe/refinery/`: `rocket_fuel`, `rocket_fuel_from_algae`, `rocket_fuel_from_methane`, `rocket_fuel_from_perchlorate`, `deuterium_fuel`, `deuterium_fuel_from_canister`, `deuterium_fuel_from_helium3`, `antimatter_fuel`. `recipe/atmosphere_collector/titan`. Ficam `polymer` e `nutrient_paste*`.

## Cuidados
- O id `methane_bucket` agora é registrado aqui, como balde de gás metano; `LifeContent` já pula ids registrados antes.
- Blocos sem entidade não recebem cano do Create; por isso as partes com boca têm `PortEntity`.
- Todos os modelos apontam para texturas do próprio Create (`create:block/...`). Nada dele foi copiado.
- Nenhum texto do jogo diz que acelerar gasta mais.

## Falta
Testar com vários jogadores e com planetas de ar diferente; tutoriais do Ponder.
Para refazer modelos e recursos: `python3 export.py <pasta>` (os caminhos no começo de `kit.py` apontam para o Create extraído).
