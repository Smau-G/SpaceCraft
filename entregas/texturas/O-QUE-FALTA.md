# Arte e texturas: o que falta

Branch `arte-e-texturas`. Atualizado em 2026-12-27.

## Onde está cada coisa
- `estudio/art/resources/assets/spacecraft/`: todos os PNG, modelos e blockstates (ids `zz_` são só teste).
- `estudio/art/tools/`: scripts que desenham tudo. `estudio/harness/`: mod de teste que abre o Minecraft 1.21.1 com o Create e tira fotos.
- `java/`: modelos dos bichos em LayerDefinition. `fotos/`: provas vistas em jogo.
- Para usar: copiar `estudio/art` e `estudio/harness` para `/home/user`, rodar `tools/restart.sh` e depois os scripts `*_foto.py`.

## Pronto
- 33 bichos, um disco por mundo, itens que esses bichos soltam, 14 peças `incomplete_`.
- 17 máquinas no estilo do Create, mais `machine_casing`, `navigation_computer`, `airlock_door`, `gas_pipe`, `power_cable`.
- Blocos dos 26 mundos do Sistema Solar, vistos em jogo.
- Blocos e 20 plantas das 6 primas da Terra, vistos em jogo.
- 67 texturas dos planetas gerados e os líquidos `liquid_methane` e `ceres_brine`, vistos só em prancha.
- Blocos dos 16 mundos dos sistemas famosos (`mundo4.py`), desenhados e ainda sem conferir.

## Falta, em ordem
1. Ver em jogo e corrigir os 16 mundos famosos (`mundo4.py`).
2. Ícones dos 106 materiais que os bichos soltam (`entregas/bichos/icones-que-faltam.json`). Primeiro os 13 que saem em todo planeta: woven_fur, elastic_hide, chitin_plate, living_gravel, bio_metal_scale, hard_wax, hum_crystal, never_ice_chip, flex_glass, clear_membrane, alien_meat, gland_glow, core_mote.
3. Uma tela de máquina completa no estilo "Latão e ponteiros" (`tela.py`, funções `b_`), depois todas: 17 máquinas, traje, estação do traje, hangar, mesa de trajetória, voo.
4. `textures/mob_effect/fogged_visor` 18x18.
5. Itens e blocos de `entregas/sobrevivencia/ferramentas/pendencias.json` (uns 281). Urgentes: advanced_circuit, thermal_fabric, heat_shield_tile, landing_gear, radar_dish.
6. Plantas: glow_kelp, vent_tube, tar_reed, cryo_orchid_plant, kite_seed, coral_shelf, anchor_vine, wine_lily, dust_wheat, dawn_reed, goodbye_bell.
7. Brilho animado de `venus_cracked_rock` (4 quadros), opcional.
8. Conferir em jogo a metade de cima da porta de ar, os planetas gerados pintados e os tijolos e polidos da Lua e de Marte.
9. Diagnóstico final de toda a arte e consertos.

## Regras de Uelder
- Nada pode parecer feito por IA. Nunca esticar textura. Perto do estilo do Minecraft.
- O que fica junto do Create tem que ser tão fiel que não se saiba qual é o original.
- Nota mínima 8,5 vista em jogo, com exigência dobrada.
- Nenhum texto de tela avisa que acelerar gasta mais do que a mesa de trajetória diz.
