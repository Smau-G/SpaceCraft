# PARADO em 27/12/2026, 18h15 UTC, a pedido de Uelder. Só retomar quando Uelder pedir.

## Onde parou (vale mais que o resto deste arquivo)
- Pronto: ícones dos 106 materiais dos bichos (estudio/art/tools/icones.py, foto 45). Vistos só em prancha, falta ver no inventário.
- Pronto e aberto em jogo: as 19 telas de máquina em latão e ponteiros. Fundos em src/main/resources/assets/spacecraft/textures/gui/maquina (gerados por estudio/art/tools/telas.py); código em MachineScreen, MachineKind, MachineMenu e RouteMap, neste ramo. Cena de conferência: `tools/bancada/cena.sh <pasta> telas` (ScreenScenes.java). Precisa de run/options.txt com onboardAccessibility:false. Foto 46.
- Só 4 das 19 telas foram olhadas (eletrolisador, hangar, mesa de trajetória, distribuidor). Falta olhar as outras 15, o hangar com um projeto de verdade e as telas em português.
- Ajustes vistos: na mesa, "4200 of 8000" corre por não caber; a rota Terra-Marte de ida e volta fica curta demais no mapa.

## Próximos passos, em ordem
1. Refazer iapetus_eye_tile (nota 6: variantes de olho fechado ou olhando para outro lado, ou ladrilho liso no meio).
2. Chão misto de Marte: aproximar o tom da poeira clara e o da rocha escura. Ver antes se a mistura vem do terreno; se vier, avisar a construção.
3. ganymede_lodestone (8): quebrar o anel que se repete na parede.
4. Painel do traje e painel da nave em latão e ponteiros (amostras b_suit e b_ship em tela.py).
5. Tela da oficina de naves (WorkshopScreen) no mesmo estilo.
6. 175 arquivos ainda sem desenho, lista em entregas/sobrevivencia/ferramentas/pendencias.json da pasta do projeto: ligas e placas, trajes explorer e deep, 40 mission_log, metais raw_, sondas, satélites, relíquias.
7. Plantas: glow_kelp, vent_tube, tar_reed, cryo_orchid_plant, kite_seed, coral_shelf, anchor_vine, wine_lily, dust_wheat, dawn_reed, goodbye_bell. Ícone mob_effect/fogged_visor 18x18.
8. Ver em jogo: 67 texturas dos mundos gerados, líquidos, topo da porta da eclusa.
9. Troncos dos mundos primos: o jogo avisa "Unknown blockstate property: axis" (k186_black_log, k442_copper_log, k452_barrel_log): o bloco precisa ser registrado como pilar pela construção.

---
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
- Blocos dos 16 mundos dos sistemas famosos (`mundo4.py`), vistos em jogo (foto 44).

## Falta, em ordem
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
