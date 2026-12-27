# Condições de cada mundo e a vida que nasce delas

O `condition_scanner` mede o mundo onde o jogador está. Os números são os mesmos que decidem bichos e plantas: nada é enfeite.

## O que se mede
Gravidade, pressão, gases, temperatura de dia e de noite, vento, radiação, campo magnético, mar, formações e minérios. Nas fichas de `mundos/`: `gravity`, `atmosphere` (com `gases`), `temperature`, `radiation` e `conditions`. Nos mundos gerados: os campos de `Export.world`.

## Regras
Cada regra aumenta ou diminui a chance de cada corpo e de cada planta (`fauna` e `flora` em `gerador/condicoes.json`). Várias valem ao mesmo tempo.

| Regra | Quando | O que faz |
|---|---|---|
| `heavy` | gravidade 1.15 a 9 | Gravidade alta: os bichos são baixos, largos e muito fortes. Pouca coisa voa, e as plantas crescem para os lados. |
| `light` | gravidade 0 a 0.4 | Gravidade baixa: pernas longas, saltos enormes, corpos altos e frágeis. As plantas sobem sem precisar de tronco grosso. |
| `vacuum` | pressão (atm) 0 a 0.03 | Sem ar: nada voa e nada canta. Pele de casca, pedra ou cristal, e tudo se fala por tremor no chão. |
| `thin` | pressão (atm) 0.03 a 0.5 | Ar fino: asas muito largas ou nenhuma, e papos grandes para guardar ar. |
| `thick` | pressão (atm) 2 a 20 | Ar pesado: voar é quase nadar. Bichos grandes flutuam sem esforço. |
| `crushing` | pressão (atm) 20 a 999 | Ar esmagador: só corpo chato, sem espaço vazio por dentro, aguenta. |
| `oxygen_rich` | oxigênio (%) 24 a 100 | Muito oxigênio: insetos e caranguejos crescem muito, e o fogo se espalha depressa. |
| `scorched` | temperatura de dia 100 a 2000 | Calor de derreter: vida mineral, que se mexe devagar e bebe calor. |
| `frozen` | temperatura de dia -300 a -60 | Frio sem fim: corpos redondos, gelo na pele, movimento só quando vale a pena. |
| `cold` | temperatura de dia -60 a 8 | Frio: pelo grosso, orelhas pequenas, bandos apertados. |
| `mild` | temperatura de dia 8 a 45; pressão (atm) 0.5 a 3 | Clima manso: há lugar para tudo, e a disputa é entre os bichos, não com o tempo. |
| `swing` | diferença entre dia e noite (°C) 150 a 999 | Dia e noite extremos: quase tudo se enterra, se fecha ou anda junto com a sombra. |
| `radiation` | radiação 2 a 3 | Radiação forte: cascas grossas e escuras, e feridas que fecham rápido. |
| `windy` | vento 0.6 a 1 | Vento forte: tudo é baixo, fincado, ou deixa o vento levar de propósito. |
| `dim_star` | estrela red_dwarf, brown, pulsar, neutron, black_hole, red_giant | Luz fraca e vermelha: folhas escuras para beber cada raio, olhos grandes, muita luz própria. |
| `blue_star` | estrela blue_star, white_star | Luz azul forte: folhas claras que refletem, bichos que evitam o meio-dia. |
| `sea` | tem mar | Tem mar: metade da vida está embaixo dele. |
| `still` | vento 0 a 0.06; pressão (atm) 0.3 a 999 | Ar parado: teias, fios e esporos ficam onde caem; som viaja longe. |

Também valem sempre: ar que se respira vem com madeira; mar vem com algo crescendo nele; a cor das folhas vem da estrela; gravidade baixa deixa planta e pedra mais altas.

## Primas da Terra
Há seis fixas (`earth_cousins` em `sistemas.json`), que têm o próprio jeito e não precisam passar nas medidas abaixo.

As geradas são raras: **1 a cada 377 sistemas** no teste de 20 mil. Só é prima o planeta com **todas** as medidas dentro da folga, ar respirável, água de verdade e sem uma face presa na estrela.

| Medida | Terra | Folga |
|---|---|---|
| gravidade | 1 | 0.1 |
| pressão (atm) | 1 | 0.15 |
| temperatura média (°C) | 15 | 6 |
| diferença entre dia e noite (°C) | 26 | 16 |
| oxigênio (%) | 21 | 2.5 |
| radiação | 0 | 0.5 |
| campo magnético | 1 | 0.35 |
| duração do dia (ticks) | 24000 | 3000 |
| parte coberta de água | 0.65 | 0.2 |
| temperatura da estrela (K) | 5772 | 900 |

- `Model.Planet.cousin()` diz se é prima. `earth().percent()` é a semelhança, de 0 a 100, e `earth().off()` são as medidas que erraram. O aparelho mostra os dois.
- Ser muito parecida não basta: o teste achou um mundo com 96% que não é prima, porque uma medida passou da folga.
- Toda prima gerada tem madeira, semente, carne, ferro, cobre, zinco, ouro, carvão, lápis, redstone, diamante e bauxita.
- Três jeitos: Continentes Irmãos, Arquipélago Irmão e Serra Irmã. Bichos, plantas e formações mudam em cada uma.
- Raridade em um lugar só: `candidate_chance` em `condicoes.json`.

## Sem fim
O sistema de um endereço depende só da seed do mapa e do endereço. A mesma seed dá sempre o mesmo universo, e não há borda: o teste gerou sistemas a 1 bilhão de setores do Sol, sem erro e sem mundo repetido.
