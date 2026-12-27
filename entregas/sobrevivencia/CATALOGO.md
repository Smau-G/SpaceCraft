# Catálogo de sobrevivência (ids fechados)

Dono: thread "Criar máquinas, oxigênio e sobrevivência". Namespace `spacecraft:`, pacote `dev.spacecraft.life`.
Quem precisar de outra peça, use uma destas antes de criar outra. Para trocar um id, avise esta thread.

## Blocos
Todas as máquinas são cubos 16x16 com `_front`, `_front_on`, `_side`, `_top`, `_bottom` (frente vira para o jogador).

| id | Nome | Faz |
|---|---|---|
| `combustion_generator` | Gerador a Combustão | Queima carvão. Fora da Terra gasta oxigênio |
| `solar_panel` | Painel Solar | Meia altura (6 px), só `_top`, `_side`, `_bottom`. Rende pela luz e pela distância da estrela |
| `fusion_generator` | Gerador de Fusão | Hélio-3 ou deutério. Energia para morar longe do Sol |
| `battery_bank` | Banco de Baterias | Guarda energia. Frente com 5 níveis: `_front_0` a `_front_4` |
| `power_cable` | Cabo de Energia | Fino, 4 px, conecta sozinho |
| `gas_pipe` | Cano Pressurizado | 6 px, leva água, oxigênio, hidrogênio, combustível |
| `fluid_tank` | Tanque Pressurizado | Guarda 16 baldes |
| `arc_furnace` | Forno a Arco | Pó vira lingote, ligas, silício |
| `circuit_fabricator` | Montador de Circuitos | Placas eletrônicas |
| `refinery` | Refinaria | Combustível, plástico, comida sintética |
| `ice_melter` | Derretedor de Gelo | Qualquer gelo vira água |
| `electrolyzer` | Eletrolisador | Água vira oxigênio e hidrogênio |
| `atmosphere_collector` | Coletor Atmosférico | Tira gás útil do ar do planeta |
| `hydroponic_bay` | Estufa Hidropônica | Cultiva sem sol, solta oxigênio |
| `oxygen_distributor` | Distribuidor de Oxigênio | Enche sala fechada de ar, acha vazamento |
| `thermal_regulator` | Regulador Térmico | Mantém 21 °C na sala |
| `suit_station` | Estação de Traje | Recarrega ar e energia, instala módulos |
| `vehicle_assembler` | Hangar de Montagem | Monta naves, sondas e satélites por etapas |
| `dynamo` | Dínamo | Rotação do Create vira energia: 0,5 FE/t e 8 SU por giro |
| `traction_motor` | Motor de Tração | Energia vira rotação: 0,75 FE/t por giro, 8 SU por giro |
| `trajectory_table` | Mesa de Trajetória | Mapa, rota e combustível recomendado |
| `airlock_door` | Porta de Escotilha | Porta de 2 blocos, sempre veda, fecha sozinha. `_top`, `_bottom` + item |
| `hull_plating` | Chapa de Casco | Bloco de base; vale por 3 contra radiação |
| `hull_window` | Janela Blindada | Vidro de base |
| `led_lamp` | Lâmpada LED | Luz que funciona sem ar |
| `bauxite_ore`, `deepslate_bauxite_ore` | Minério de Bauxita | Alumínio, na Terra |

## Metais
Lingote `<m>_ingot`, placa `<m>_plate`, pó `<m>_dust`.
`aluminum` (de `raw_bauxite`), `steel`, `titanium` (de `ilmenite`), `cobalt`, `tungsten`, `chromium`, `nickel`, `platinum`, `iridium`.
O aço não tem pó: sai direto do forno a arco (ferro + carvão).
Só pó: `iron_dust`. Ferro, cobre, ouro e latão usam as chapas do Create: `#c:plates/iron`, `#c:plates/copper`, `#c:plates/gold`, `#c:plates/brass`.
Ligas (só lingote e placa): `aerospace_alloy` (titânio + alumínio), `superalloy` (níquel + cromo + cobalto), `iridium_alloy` (irídio + platina).

## Peças, por nível em que ficam possíveis
1. Terra: `copper_wire`, `silicon`, `silicon_wafer`, `basic_circuit`, `battery_cell`, `electric_motor`, `pressure_valve`, `pump`, `solar_cell`, `polymer`, `pressure_fabric`, `oxygen_filter`, `rocket_nozzle`, `combustion_chamber`, `fuel_tank_part`, `gyroscope`, `flight_computer`, `parachute`
2. Lua: `advanced_circuit`, `thermal_fabric`, `heat_shield_tile`, `landing_gear`, `radar_dish`, `aerospace_frame`
3. Marte, Vênus, Mercúrio: `carbon_fiber`, `ion_thruster`, `radiation_shielding`, `navigation_core`
4. Cinturão e Júpiter: `quantum_circuit`, `fusion_core`, `life_support_core`
5. Netuno, Plutão, Kuiper: `antimatter_cell`, `warp_coil`
6. Outras estrelas: `singularity_core`

## Traje
Peças `<t>_helmet`, `<t>_chestplate`, `<t>_leggings`, `<t>_boots`; armadura em `models/armor/<t>_layer_1.png` e `_2.png`.
`t`: `space_suit` (nível 1, 10 min de ar), `explorer_suit` (nível 3, 25 min), `deep_suit` (nível 5, 60 min).
Módulos: `exo_legs`, `thermal_module`, `radiation_module`, `jet_module`, `solar_module`, `recycler_module`, `magnetic_module`, `pressure_module`, `refractory_module`, `light_visor`.

## Uso e comida
`oxygen_canister`, `oxygen_candle` (ar de emergência), `seal_patch`, `leak_detector`, `ship_welder` (solda o casco), `repair_plate` (10 de casco), `anti_radiation_pills`, `nutrient_paste`, `space_ration` (come de capacete), `algae`.

## Etiquetas (tags) para outras frentes usarem
Itens: `carbon`, `space_fiber`, `space_shell`, `living_light` (materiais de bichos aceitos nas receitas), `oxidizers`, `medicine_salt`, `keeps_data` (guarda componentes ao evoluir), `vehicles`, `edible_in_helmet`.
Blocos: `airtight` (sempre veda), `leaky` (nunca veda), `radiation_shield`, `needs_air` (chama que apaga sem ar), `warm_lights`.
Criaturas: `vacuum_native` (não sufoca).

## Fluidos
`oxygen`, `hydrogen`, `rocket_fuel` (naves 1 e 2), `deuterium_fuel` (naves 3 e 4), `antimatter_fuel` (naves 5 e 6).

## Formato das receitas
Máquina: `data/spacecraft/recipe/<maquina>/<nome>.json`
```json
{"type":"spacecraft:machine","machine":"arc_furnace",
 "inputs":[{"item":"spacecraft:titanium_dust","count":2},{"tag":"minecraft:coals","count":1}],
 "fluid_in":{"id":"minecraft:water","amount":250},
 "outputs":[{"id":"spacecraft:titanium_ingot","count":2}],
 "fluid_out":[{"id":"spacecraft:oxygen","amount":100}],
 "ticks":200,"energy":40}
```
`energy` é por tick. Até 4 entradas, 2 saídas, 1 fluido de entrada, 2 de saída.

Veículo: `data/spacecraft/recipe/assembly/<veiculo>.json`. Montagem por etapas, cada uma com peças, tempo e energia. A nave anterior entra como peça e mantém nome e carga.
```json
{"type":"spacecraft:assembly","tier":2,"result":{"id":"spacecraft:swallow","count":1},
 "stages":[{"name":"frame","ticks":600,"energy":60,"items":[{"item":"spacecraft:aerospace_frame","count":4}]}]}
```

## Create
- Minério: moedor (`create:crushing`). Chapas: prensa (`create:pressing`). Aço, liga aeroespacial, superliga e liga de irídio: misturador aquecido, ou forno a arco, mais lento, para quem está longe do Nether. O latão também sai do forno a arco.
- Montagem em sequência: `electric_motor`, `pressure_valve`, `pump`, `gyroscope`, `battery_cell`, `solar_cell`, `oxygen_filter`, `flight_computer`, `combustion_chamber`, `heat_shield_tile`, `aerospace_frame`, `ion_thruster`, `radiation_shielding`, `navigation_core`. Cada uma tem a versão `incomplete_`.
- Montagem mecânica: as máquinas grandes, `rocket_nozzle`, `fuel_tank_part`, `landing_gear`, `radar_dish`, os núcleos e as bobinas.
- Encaixe de eixo atrás (8 SU por giro, vale 0,5 FE/t por giro, em dobro a partir de 128 giros): `circuit_fabricator`, `refinery`, `ice_melter`, `atmosphere_collector`, `hydroponic_bay`, `oxygen_distributor`, `thermal_regulator`, `vehicle_assembler`.
- Saíram dos crafts e do menu criativo, mas continuam registradas para mundos antigos: máquinas `crusher` e `metal_press`; placas de ferro, cobre e ouro; pó de cobre e de ouro.
