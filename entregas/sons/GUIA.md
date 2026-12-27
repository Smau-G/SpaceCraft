# Sons e música do SpaceCraft: guia de encaixe

Dono: thread "Criar os sons e a música". Tudo já nos caminhos finais: copie `assets/` e `data/` para `src/main/resources/`.

- `assets/spacecraft/sounds.json`: eventos. O id do SoundEvent é a primeira coluna abaixo, com `spacecraft:` na frente.
- `lang/pt_br.sons.json` e `lang/en_us.sons.json`: legendas e nomes de disco, para juntar nos seus `lang/`.
- `data/spacecraft/jukebox_song/`: músicas da jukebox. O item do disco leva `jukebox_playable` com `spacecraft:<mundo>`.
- **mono** tem posição no mundo e some com a distância. **estéreo** é para tocar no jogador (`Attenuation.NONE`, `relative = true`): o OpenAL não posiciona som estéreo.
- **laço** emenda sem clique: use `looping = true` e mexa só em volume e pitch, sem parar e recomeçar.

## Como a decolagem se monta
1. `ship.switch` nas chaves, `ship.sparrow.canopy_close`, `ship.cabin` entra.
2. `ship.sparrow.startup`; 5 s depois, `ship.sparrow.ignition` junto com `engine` (fora) ou `engine_cabin` (dentro), que sobem a volume cheio em 0,15 s.
3. Volume do motor = `mainThrust`; pitch de 0,85 a 1,15. `ship.rattle` acompanha o empuxo com ar.
4. `ship.wind` = velocidade x `air`: cresce, bate o pico no meio da subida e some. `ship.hull_creak` a cada 3 a 6 s nesse pico.
5. Com `air` indo de 1 a 0, cruze `engine_cabin` para `engine_vacuum`: volumes `sqrt(air)` e `sqrt(1 - air)`.
6. `ship.sparrow.cutoff` e o motor some em 0,3 s. Fica só `ship.cabin` e, 2 s depois, `suit.breath`. **Esse silêncio é a cena**: segure a música uns 4 s.

No vácuo, por fora, não toque som de motor nem de explosão: só o que chega pelo casco, pelo traje ou pelo chão (`meteor.impact_moon`, bichos da Lua, `block.regolith` já vêm abafados).

## Eventos
| id | arquivos | s | tipo | uso |
|---|---|---|---|---|
| `entity.ember_crab.ambient` | 3 | 2.67 | mono |  |
| `entity.ember_crab.hurt` | 2 | 2.14 | mono |  |
| `entity.ember_crab.death` | 1 | 3.15 | mono |  |
| `entity.ember_crab.pinch` | 3 | 1.62 | mono |  |
| `entity.ember_crab.sizzle` | 2 | 2.79 | mono |  |
| `entity.ember_crab.shell` | 1 | 2.0 | mono |  |
| `entity.pressure_golem.ambient` | 3 | 4.57 | mono |  |
| `entity.pressure_golem.hurt` | 2 | 2.74 | mono |  |
| `entity.pressure_golem.death` | 1 | 5.09 | mono |  |
| `entity.pressure_golem.slam` | 2 | 2.01 | mono |  |
| `entity.pressure_golem.charge` | 1 | 2.87 | mono |  |
| `entity.pressure_golem.crack` | 2 | 1.99 | mono |  |
| `entity.cloud_whale.ambient` | 4 | 12.15 | mono | Canto em Lá bemol lídio, como a parte de cima da sinfonia de Vênus. Alcance de 128 blocos. |
| `entity.cloud_whale.hurt` | 2 | 7.35 | mono |  |
| `entity.cloud_whale.death` | 1 | 12.82 | mono |  |
| `entity.glass_lark.ambient` | 3 | 0.68 | mono |  |
| `entity.glass_lark.hurt` | 2 | 0.54 | mono |  |
| `entity.glass_lark.death` | 1 | 1.03 | mono |  |
| `entity.glass_lark.dart` | 2 | 0.63 | mono |  |
| `entity.glass_lark.land` | 3 | 0.38 | mono |  |
| `entity.crater_grazer.ambient` | 3 | 2.3 | mono |  |
| `entity.crater_grazer.hurt` | 2 | 1.02 | mono |  |
| `entity.crater_grazer.death` | 1 | 2.52 | mono |  |
| `entity.crater_grazer.shell` | 1 | 0.98 | mono |  |
| `entity.regolith_mole.ambient` | 3 | 1.06 | mono |  |
| `entity.regolith_mole.hurt` | 2 | 0.46 | mono |  |
| `entity.regolith_mole.death` | 1 | 1.13 | mono |  |
| `entity.regolith_mole.bite` | 2 | 0.41 | mono |  |
| `entity.regolith_mole.dig` | 2 | 0.99 | mono |  |
| `entity.tide_mimic.ambient` | 3 | 2.21 | mono |  |
| `entity.tide_mimic.hurt` | 2 | 0.85 | mono |  |
| `entity.tide_mimic.death` | 1 | 3.45 | mono |  |
| `entity.tide_mimic.lock` | 2 | 0.47 | mono |  |
| `entity.tide_mimic.jump` | 1 | 0.84 | mono |  |
| `entity.tide_mimic.stomp` | 3 | 0.94 | mono |  |
| `entity.tide_mimic.wake` | 1 | 2.34 | mono |  |
| `entity.vault_crawler.ambient` | 3 | 1.91 | mono |  |
| `entity.vault_crawler.hurt` | 2 | 0.95 | mono |  |
| `entity.vault_crawler.death` | 1 | 2.36 | mono |  |
| `entity.vault_crawler.dim` | 1 | 1.83 | mono | Aviso de que o Espreitador está perto. |
| `entity.ice_scarab.ambient` | 3 | 1.22 | mono |  |
| `entity.ice_scarab.hurt` | 2 | 0.54 | mono |  |
| `entity.ice_scarab.death` | 1 | 1.38 | mono |  |
| `entity.ice_scarab.push` | 3 | 1.01 | mono |  |
| `entity.ice_scarab.warn` | 2 | 0.84 | mono |  |
| `entity.earthshine_moth.ambient` | 3 | 1.4 | mono |  |
| `entity.earthshine_moth.hurt` | 2 | 0.59 | mono |  |
| `entity.earthshine_moth.death` | 1 | 1.23 | mono |  |
| `entity.earthshine_moth.flutter` | 3 | 0.88 | mono |  |
| `entity.sail_crab.ambient` | 3 | 1.6 | mono |  |
| `entity.sail_crab.hurt` | 2 | 1.2 | mono |  |
| `entity.sail_crab.death` | 1 | 1.56 | mono |  |
| `entity.sail_crab.roll` | 2 | 1.77 | mono |  |
| `entity.sail_crab.bury` | 1 | 1.62 | mono | Dois minutos antes da tempestade. |
| `entity.dust_fox.ambient` | 3 | 1.43 | mono |  |
| `entity.dust_fox.hurt` | 2 | 0.9 | mono |  |
| `entity.dust_fox.death` | 1 | 1.47 | mono |  |
| `entity.dust_fox.pounce` | 2 | 1.42 | mono |  |
| `entity.dust_fox.yip` | 3 | 1.15 | mono |  |
| `entity.cliff_goat.ambient` | 3 | 3.1 | mono |  |
| `entity.cliff_goat.hurt` | 2 | 2.23 | mono |  |
| `entity.cliff_goat.death` | 1 | 3.66 | mono |  |
| `entity.cliff_goat.charge` | 2 | 2.55 | mono |  |
| `entity.cliff_goat.ram` | 3 | 1.97 | mono |  |
| `entity.frost_shrimp.ambient` | 3 | 1.17 | mono |  |
| `entity.frost_shrimp.hurt` | 2 | 0.91 | mono |  |
| `entity.frost_shrimp.death` | 1 | 1.35 | mono |  |
| `entity.frost_shrimp.pop` | 2 | 1.31 | mono |  |
| `entity.olympus_tusker.ambient` | 3 | 3.85 | mono |  |
| `entity.olympus_tusker.hurt` | 2 | 2.14 | mono |  |
| `entity.olympus_tusker.death` | 1 | 4.79 | mono |  |
| `entity.olympus_tusker.charge` | 1 | 2.12 | mono |  |
| `entity.olympus_tusker.crash` | 1 | 3.02 | mono |  |
| `entity.olympus_tusker.stomp` | 4 | 1.4 | mono |  |
| `entity.lake_ghost.ambient` | 3 | 5.57 | mono |  |
| `entity.lake_ghost.hurt` | 2 | 4.86 | mono |  |
| `entity.lake_ghost.death` | 1 | 5.22 | mono |  |
| `entity.lake_ghost.vanish` | 1 | 6.22 | mono |  |
| `entity.opal_viper.ambient` | 3 | 1.66 | mono |  |
| `entity.opal_viper.hurt` | 2 | 1.24 | mono |  |
| `entity.opal_viper.death` | 1 | 1.87 | mono |  |
| `entity.opal_viper.warn` | 2 | 2.11 | mono | Aviso antes do bote. |
| `entity.opal_viper.spit` | 2 | 1.11 | mono |  |
| `entity.storm_crow.ambient` | 3 | 1.64 | mono |  |
| `entity.storm_crow.hurt` | 2 | 1.13 | mono |  |
| `entity.storm_crow.death` | 1 | 2.46 | mono |  |
| `entity.storm_crow.zap` | 3 | 1.05 | mono |  |
| `entity.ore_tick.ambient` | 3 | 0.78 | mono |  |
| `entity.ore_tick.hurt` | 2 | 0.49 | mono |  |
| `entity.ore_tick.death` | 1 | 0.78 | mono |  |
| `entity.ore_tick.gnaw` | 3 | 1.19 | mono |  |
| `entity.void_jelly.ambient` | 3 | 2.04 | mono |  |
| `entity.void_jelly.hurt` | 2 | 0.72 | mono |  |
| `entity.void_jelly.death` | 1 | 2.55 | mono |  |
| `entity.void_jelly.shock` | 3 | 0.5 | mono |  |
| `entity.rock_mimic.ambient` | 3 | 2.33 | mono |  |
| `entity.rock_mimic.hurt` | 2 | 1.21 | mono |  |
| `entity.rock_mimic.death` | 1 | 3.39 | mono |  |
| `entity.rock_mimic.open` | 1 | 2.5 | mono |  |
| `entity.rock_mimic.charge` | 1 | 1.5 | mono |  |
| `entity.rock_mimic.bite` | 3 | 0.83 | mono |  |
| `entity.lantern_shoal.ambient` | 3 | 3.4 | mono |  |
| `entity.lantern_shoal.hurt` | 2 | 2.34 | mono |  |
| `entity.lantern_shoal.death` | 1 | 2.85 | mono |  |
| `entity.choir_ray.ambient` | 3 | 12.81 | mono | O primeiro arquivo é o canto inteiro. |
| `entity.choir_ray.hurt` | 2 | 7.19 | mono |  |
| `entity.choir_ray.death` | 1 | 10.54 | mono |  |
| `entity.choir_ray.note_1` | 1 | 6.8 | mono | Nota 1 do canto: D4, 8 cliques no bloco musical. Voz uma oitava abaixo. |
| `entity.choir_ray.note_2` | 1 | 6.36 | mono | Nota 2 do canto: A4, 15 cliques no bloco musical. Voz uma oitava abaixo. |
| `entity.choir_ray.note_3` | 1 | 7.17 | mono | Nota 3 do canto: E5, 22 cliques no bloco musical. Voz uma oitava abaixo. |
| `entity.choir_ray.note_4` | 1 | 6.81 | mono | Nota 4 do canto: C5, 18 cliques no bloco musical. Voz uma oitava abaixo. |
| `entity.choir_ray.note_5` | 1 | 6.94 | mono | Nota 5 do canto: G4, 13 cliques no bloco musical. Voz uma oitava abaixo. |
| `entity.under_ice_hunter.ambient` | 3 | 4.54 | mono |  |
| `entity.under_ice_hunter.hurt` | 2 | 3.4 | mono |  |
| `entity.under_ice_hunter.death` | 1 | 5.04 | mono |  |
| `entity.under_ice_hunter.tap` | 4 | 2.67 | mono | Escuta: bate uma vez, para e ouve. |
| `entity.under_ice_hunter.lunge` | 2 | 3.58 | mono |  |
| `entity.dust_hopper.ambient` | 4 | 1.54 | mono |  |
| `entity.dust_hopper.hurt` | 3 | 0.82 | mono |  |
| `entity.dust_hopper.death` | 1 | 2.02 | mono |  |
| `entity.dust_hopper.jump` | 3 | 0.49 | mono |  |
| `entity.dust_hopper.land` | 3 | 0.61 | mono |  |
| `entity.dust_hopper.burrow` | 1 | 1.46 | mono |  |
| `entity.tube_stalker.ambient` | 3 | 1.66 | mono |  |
| `entity.tube_stalker.hurt` | 3 | 1.16 | mono |  |
| `entity.tube_stalker.death` | 1 | 2.71 | mono |  |
| `entity.tube_stalker.step` | 5 | 0.46 | mono |  |
| `entity.tube_stalker.charge` | 1 | 1.05 | mono | Pico aos 0,75 s: a queda é aí. |
| `entity.tube_stalker.drop` | 1 | 1.28 | mono |  |
| `entity.shade_wisp.ambient` | 3 | 2.98 | mono |  |
| `entity.shade_wisp.hurt` | 2 | 0.95 | mono |  |
| `entity.shade_wisp.death` | 1 | 2.76 | mono |  |
| `entity.shade_wisp.drain` | 1 | 2.06 | mono |  |
| `entity.rust_strider.ambient` | 4 | 3.95 | mono |  |
| `entity.rust_strider.hurt` | 3 | 1.73 | mono |  |
| `entity.rust_strider.death` | 1 | 3.53 | mono |  |
| `entity.rust_strider.step` | 5 | 1.07 | mono |  |
| `entity.rust_strider.sail_open` | 1 | 1.85 | mono |  |
| `entity.rust_strider.sail_snap` | 3 | 1.02 | mono |  |
| `entity.canyon_ray.ambient` | 3 | 5.37 | mono |  |
| `entity.canyon_ray.hurt` | 2 | 1.31 | mono |  |
| `entity.canyon_ray.death` | 1 | 3.72 | mono |  |
| `entity.canyon_ray.flap` | 3 | 1.71 | mono |  |
| `entity.dune_maw.ambient` | 3 | 3.5 | mono |  |
| `entity.dune_maw.hurt` | 3 | 2.21 | mono |  |
| `entity.dune_maw.death` | 1 | 4.76 | mono |  |
| `entity.dune_maw.dig` | 1 | 6.0 | laço mono | Laço. Volume pela velocidade; some quando ela para. |
| `entity.dune_maw.emerge` | 1 | 3.67 | mono |  |
| `entity.dune_maw.bite` | 3 | 1.59 | mono |  |
| `entity.dune_maw.slump` | 1 | 2.62 | mono |  |
| `suit.breath` | 1 | 4.99 | mono | Vácuo e cabine quieta. Tocar a cada 6 a 9 s. |
| `suit.breath_heavy` | 2 | 5.06 | mono | Menos de 20% de ar, ou correndo. |
| `suit.heartbeat` | 1 | 0.52 | mono | Uma batida. Intervalo de 1,1 s (calmo) a 0,45 s (morrendo). |
| `suit.helmet_on` | 1 | 1.19 | mono |  |
| `suit.helmet_off` | 1 | 0.7 | mono |  |
| `suit.refill` | 1 | 2.1 | mono |  |
| `suit.leak` | 1 | 6.0 | laço mono |  |
| `suit.radio_click` | 2 | 0.29 | mono |  |
| `suit.jet` | 1 | 5.0 | laço mono |  |
| `block.regolith.step` | 6 | 0.54 | mono |  |
| `block.regolith.break` | 4 | 0.56 | mono |  |
| `block.regolith.place` | 4 | 0.53 | mono |  |
| `block.regolith.hit` | 4 | 0.46 | mono |  |
| `block.regolith.fall` | 3 | 0.59 | mono |  |
| `block.mars_sand.step` | 6 | 0.33 | mono |  |
| `block.mars_sand.break` | 4 | 0.4 | mono |  |
| `block.mars_sand.place` | 4 | 0.32 | mono |  |
| `block.mars_sand.hit` | 4 | 0.21 | mono |  |
| `block.mars_sand.fall` | 3 | 0.51 | mono |  |
| `block.space_rock.step` | 6 | 0.32 | mono |  |
| `block.space_rock.break` | 4 | 0.37 | mono |  |
| `block.space_rock.place` | 4 | 0.33 | mono |  |
| `block.space_rock.hit` | 4 | 0.21 | mono |  |
| `block.space_rock.fall` | 3 | 0.4 | mono |  |
| `block.dry_ice.step` | 6 | 0.32 | mono |  |
| `block.dry_ice.break` | 4 | 0.37 | mono |  |
| `block.dry_ice.place` | 4 | 0.32 | mono |  |
| `block.dry_ice.hit` | 4 | 0.21 | mono |  |
| `block.dry_ice.fall` | 3 | 0.4 | mono |  |
| `block.hull.step` | 5 | 0.71 | mono |  |
| `block.hull.break` | 5 | 0.74 | mono |  |
| `block.hull.place` | 5 | 0.71 | mono |  |
| `block.hull.hit` | 5 | 0.69 | mono |  |
| `block.hull.fall` | 5 | 0.72 | mono |  |
| `meteor.impact` | 3 | 5.98 | mono |  |
| `meteor.impact_moon` | 2 | 5.02 | mono |  |
| `meteor.fall` | 1 | 4.2 | mono | Começar 4 s antes do impacto. |
| `meteor.micro` | 4 | 0.48 | mono |  |
| `entity.hull_ripper.ambient` | 3 | 2.94 | mono |  |
| `entity.hull_ripper.hurt` | 2 | 1.39 | mono |  |
| `entity.hull_ripper.death` | 1 | 3.97 | mono |  |
| `entity.hull_ripper.leap` | 2 | 1.09 | mono |  |
| `entity.hull_ripper.land` | 3 | 1.06 | mono |  |
| `entity.hull_ripper.grind` | 3 | 2.33 | mono |  |
| `entity.star_eater.ambient` | 3 | 13.2 | mono |  |
| `entity.star_eater.hurt` | 2 | 8.31 | mono |  |
| `entity.star_eater.death` | 1 | 16.22 | mono |  |
| `entity.star_eater.roar` | 2 | 11.75 | mono |  |
| `entity.star_eater.bite` | 2 | 8.57 | mono |  |
| `entity.wreck_stowaway.ambient` | 3 | 2.25 | mono |  |
| `entity.wreck_stowaway.hurt` | 2 | 0.87 | mono |  |
| `entity.wreck_stowaway.death` | 1 | 1.31 | mono |  |
| `entity.wreck_stowaway.tap` | 4 | 1.62 | mono |  |
| `entity.wreck_stowaway.scream` | 2 | 1.38 | mono |  |
| `entity.wreck_stowaway.bite` | 2 | 0.96 | mono |  |
| `entity.raider.ambient` | 2 | 1.55 | mono |  |
| `entity.raider.hurt` | 2 | 0.69 | mono |  |
| `entity.raider.death` | 1 | 1.79 | mono |  |
| `entity.raider.alert` | 2 | 1.39 | mono |  |
| `entity.raider.cut` | 2 | 2.06 | mono |  |
| `entity.raider.shoot` | 3 | 0.79 | mono |  |
| `entity.raider.swing` | 3 | 0.3 | mono |  |
| `entity.raider_captain.ambient` | 2 | 1.55 | mono |  |
| `entity.raider_captain.hurt` | 2 | 0.75 | mono |  |
| `entity.raider_captain.death` | 1 | 1.79 | mono |  |
| `entity.raider_captain.alert` | 2 | 1.39 | mono |  |
| `entity.raider_captain.cut` | 2 | 2.09 | mono |  |
| `entity.raider_captain.shoot` | 3 | 0.81 | mono |  |
| `entity.raider_captain.swing` | 3 | 0.3 | mono |  |
| `entity.raider_skiff.engine` | 1 | 8.0 | laço mono | Laço. Pitch 0,85 a 1,25 pela velocidade. Um dos quatro cilindros falha. |
| `entity.raider_skiff.radio` | 3 | 2.2 | mono |  |
| `entity.raider_skiff.shoot` | 3 | 0.88 | mono |  |
| `entity.raider_skiff.hurt` | 3 | 1.05 | mono |  |
| `entity.raider_skiff.death` | 1 | 4.51 | mono |  |
| `entity.castaway.ambient` | 3 | 3.04 | mono |  |
| `entity.castaway.hurt` | 2 | 0.45 | mono |  |
| `entity.castaway.death` | 1 | 3.17 | mono |  |
| `rift.pulse` | 3 | 8.15 | estéreo | O tranco cai aos 0,25 s. |
| `rift.crack` | 3 | 5.64 | estéreo |  |
| `rift.approach` | 1 | 30.0 | laço estéreo | Laço de 30 s: ronco de dois mundos perto. O volume sobe a cada dia. |
| `rift.debris` | 1 | 10.0 | laço estéreo | Laço de 10 s: terra e pedras subindo. |
| `rift.contact` | 1 | 14.02 | estéreo | O toque cai aos 2,2 s. |
| `rift.collision` | 1 | 20.0 | laço estéreo | Laço de 20 s. |
| `rift.flash` | 1 | 4.36 | estéreo | Clarão aos 1,1 s; corta seco para silêncio aos 4,35 s. Deixe uns 4 s sem nenhum outro som. |
| `rift.implosion` | 1 | 3.92 | estéreo | Tudo ao contrário, corta seco aos 3,9 s: o buraco negro nasce no silêncio. |
| `rift.repel` | 1 | 12.95 | estéreo | Alívio: o acorde maior abre aos 2,6 s. |
| `rift.wormhole_cross` | 1 | 35.0 | laço estéreo | Laço de 35 s, a travessia inteira. |
| `machine.incursor_heartbeat` | 1 | 2.48 | mono | Duas batidas, em 0 e 0,34 s. Pitch sobe com a carga. |
| `machine.incursor_loop` | 1 | 8.0 | laço mono | Laço de 8 s: três anéis em velocidades diferentes. |
| `machine.incursor_fire` | 1 | 8.5 | mono | Carrega 2 s; o feixe sai aos 2,0 s e fica até perto dos 6 s. |
| `machine.displacer_loop` | 1 | 8.0 | laço mono | Laço de 8 s, calmo e vidrado. |
| `machine.displacer_arm` | 1 | 5.33 | mono | Quatro notas que se empilham; trava aos 2,4 s. |
| `machine.siphon_loop` | 1 | 6.0 | laço mono | Laço de 6 s. |
| `machine.heart_place` | 1 | 1.47 | mono |  |
| `ship.sparrow.engine` | 1 | 12.0 | laço mono | Motor visto de fora, ligado ao mainThrust. Volume = empuxo, pitch 0,8 a 1,15. |
| `ship.sparrow.engine_far` | 1 | 12.0 | laço mono | Mesmo motor ouvido de longe (mais de 60 blocos): só o grave. Cruzar com engine. |
| `ship.sparrow.engine_cabin` | 1 | 14.0 | laço estéreo | Motor ouvido de dentro, com ar. |
| `ship.sparrow.engine_vacuum` | 1 | 14.0 | laço estéreo | Motor ouvido de dentro no vácuo: só o que passa pela estrutura. Cruzar com engine_cabin usando ShipPose.air. |
| `ship.sparrow.vtol` | 1 | 10.0 | laço mono | Bocais de baixo, ligado ao verticalThrust. |
| `ship.sparrow.startup` | 1 | 6.3 | mono | 5,2 s antes da ignição. |
| `ship.sparrow.shutdown` | 1 | 5.31 | mono |  |
| `ship.sparrow.ignition` | 1 | 5.95 | mono | Junto com o início do engine (subir o laço em 0,15 s). |
| `ship.sparrow.cutoff` | 1 | 2.21 | mono | Corte no espaço: tum seco e silêncio. |
| `ship.sparrow.rcs` | 4 | 0.32 | mono |  |
| `ship.sparrow.gear_down` | 1 | 3.15 | mono | Trava aos 2,05 s. |
| `ship.sparrow.gear_up` | 1 | 2.95 | mono | Trava em 1,85 s. |
| `ship.sparrow.touchdown` | 3 | 2.22 | mono |  |
| `ship.sparrow.canopy_open` | 1 | 2.82 | mono |  |
| `ship.sparrow.canopy_close` | 1 | 2.41 | mono |  |
| `ship.switch` | 5 | 0.37 | mono |  |
| `ship.wind` | 1 | 14.0 | laço estéreo | Volume = velocidade x ar. Some no vácuo. |
| `ship.reentry` | 1 | 14.0 | laço estéreo | Volume = ShipPose.heat. |
| `ship.rattle` | 1 | 12.0 | laço estéreo | Tremor da cabine: decolagem, pressão máxima, reentrada. |
| `ship.cabin` | 1 | 16.0 | laço estéreo | Ventilação da cabine, sempre que há energia. É o silêncio do espaço. |
| `ship.hull_creak` | 6 | 3.25 | mono |  |
| `ship.sonic_boom` | 1 | 6.53 | mono |  |
| `ship.damage` | 3 | 2.07 | mono |  |
| `ship.dock` | 1 | 2.13 | mono |  |
| `alarm.master` | 1 | 1.0 | mono | Repetir a cada 1,6 s. |
| `alarm.low_oxygen` | 1 | 0.94 | mono | A cada 4 s com 25% de ar, a cada 2 s com 10%. |
| `alarm.no_oxygen` | 1 | 0.63 | mono |  |
| `alarm.low_fuel` | 1 | 1.02 | mono |  |
| `alarm.pressure` | 1 | 1.34 | mono |  |
| `alarm.meteor` | 1 | 1.15 | mono |  |
| `alarm.proximity` | 1 | 0.31 | mono | Intervalo encurta com a distância do chão. |
| `alarm.temperature` | 1 | 0.68 | mono |  |
| `alarm.geiger` | 5 | 0.04 | mono | Tocar em tempos aleatórios, média 1 a 20 por segundo conforme a radiação. |
| `alarm.clear` | 1 | 0.57 | mono |  |
| `nav.lock` | 1 | 0.53 | mono |  |
| `nav.beacon` | 1 | 2.55 | mono |  |
| `nav.static` | 1 | 12.0 | laço mono | Tempestade, distância da Terra, mapa falhando. |
| `nav.map_fail` | 1 | 2.7 | mono | O momento do "deu ruim". Depois dele, só ship.cabin e a respiração. |
| `nav.map_open` | 1 | 0.49 | mono |  |
| `ship.warp_charge` | 1 | 9.05 | estéreo |  |
| `ship.warp_jump` | 1 | 7.64 | estéreo |  |
| `ship.warp_tunnel` | 1 | 18.0 | laço estéreo |  |
| `ambient.space` | 1 | 24.0 | laço estéreo | Espaço aberto: quase nada, um fundo muito grave. |
| `ambient.moon` | 1 | 24.0 | laço estéreo | Silêncio cinza; só um estalo do chão. |
| `ambient.moon_cave` | 1 | 24.0 | laço estéreo | Tubo de lava. |
| `ambient.moon_shadow` | 1 | 24.0 | laço estéreo | Cratera da Sombra Eterna. |
| `ambient.mars` | 1 | 24.0 | laço estéreo | Vento fino e agudo, areia correndo. |
| `ambient.mars_canyon` | 1 | 24.0 | laço estéreo | Vento subindo pelo paredão, pedras longe. |
| `ambient.mars_storm` | 1 | 24.0 | laço estéreo | Tempestade global. |
| `ambient.dust_devil` | 1 | 24.0 | laço estéreo | Redemoinho. |
| `ambient.venus` | 1 | 24.0 | laço estéreo | Tudo grave e abafado, trovões longos. |
| `ambient.mercury` | 1 | 24.0 | laço estéreo | Rocha estalando com o calor. |
| `ambient.sun` | 1 | 24.0 | laço estéreo | O casco canta. |
| `ambient.asteroid_belt` | 1 | 24.0 | laço estéreo | Batidas pelo casco. |
| `ambient.ceres` | 1 | 24.0 | laço estéreo | Bolhas pesadas e sal rangendo. |
| `ambient.phobos` | 1 | 24.0 | laço estéreo | Uma nota grave que chega pelos ossos. |
| `ambient.jupiter` | 1 | 24.0 | laço estéreo | Rugido sem pausa, trovões no peito. |
| `ambient.io` | 1 | 24.0 | laço estéreo | Tremor constante, estouros vindos do chão. |
| `ambient.europa` | 1 | 24.0 | laço estéreo | Gelo que estala e geme longe. |
| `ambient.europa_ocean` | 1 | 24.0 | laço estéreo | Oceano preto; cantos ao longe. |
| `ambient.ganymede` | 1 | 24.0 | laço estéreo | Zumbido de ímã. |
| `ambient.callisto` | 1 | 24.0 | laço estéreo | Nada, de propósito: tocar suit.heartbeat por cima. |
| `ambient.saturn` | 1 | 24.0 | laço estéreo | Tilintar de gelo e assobio macio. |
| `ambient.titan` | 1 | 24.0 | laço estéreo | Som cheio; chuva em pingos grandes. |
| `ambient.enceladus` | 1 | 24.0 | laço estéreo | Sopro dos jatos e neve no capacete. |
| `ambient.iapetus` | 1 | 24.0 | laço estéreo | Eco oco por dentro. |
| `ambient.uranus` | 1 | 24.0 | laço estéreo | Tinidos de diamante. |
| `ambient.miranda` | 1 | 24.0 | laço estéreo | Estalos fundos. |
| `ambient.neptune` | 1 | 24.0 | laço estéreo | Vento mais rápido que o som. |
| `ambient.triton` | 1 | 24.0 | laço estéreo | Chiado de gás pelo chão. |
| `ambient.pluto` | 1 | 24.0 | laço estéreo | Quase nada. A batida (ambient.pluto_heart) vai por cima, a cada 40 s. |
| `ambient.pluto_heart` | 1 | 2.49 | estéreo |  |
| `ambient.charon` | 1 | 24.0 | laço estéreo | Quarto fechado; um sino muito longe. |
| `ambient.kuiper_belt` | 1 | 24.0 | laço estéreo | O rádio sumindo. |
| `ambient.planet_nine` | 1 | 24.0 | laço estéreo | Ar pesado e parado. |
| `ambient.add.wind_gust` | 3 | 7.79 | estéreo |  |
| `ambient.add.quake` | 2 | 8.28 | estéreo |  |
| `ambient.add.ice_crack` | 3 | 5.42 | estéreo |  |
| `ambient.add.geyser` | 1 | 5.77 | mono |  |
| `ambient.add.thunder` | 3 | 8.02 | estéreo |  |
| `machine.generator` | 1 | 8.0 | laço mono |  |
| `machine.hum` | 1 | 8.0 | laço mono | Padrão para qualquer máquina ligada. |
| `machine.oxygen` | 1 | 8.0 | laço mono |  |
| `machine.electrolyzer` | 1 | 8.0 | laço mono |  |
| `machine.arc_furnace` | 1 | 8.0 | laço mono |  |
| `machine.crusher` | 1 | 8.0 | laço mono |  |
| `machine.press` | 1 | 2.05 | mono | Batida aos 0,8 s. |
| `machine.fabricator` | 1 | 8.0 | laço mono |  |
| `machine.refinery` | 1 | 8.0 | laço mono |  |
| `machine.fusion` | 1 | 8.0 | laço mono |  |
| `machine.airlock_open` | 1 | 2.59 | mono |  |
| `machine.airlock_close` | 1 | 2.17 | mono |  |
| `machine.power_on` | 1 | 1.19 | mono |  |
| `machine.power_down` | 1 | 1.9 | mono |  |
| `machine.weld` | 3 | 1.2 | mono | Hangar montando nave. |
| `music.moon` | 1 | 150.0 | estéreo | Sinfonia de Lua (estéreo, tocada no mundo) |
| `music_disc.moon` | 1 | 150.0 | mono | Sinfonia de Lua (mono, para a jukebox ter distância) |
| `music.mars` | 1 | 182.0 | estéreo | Sinfonia de Marte (estéreo, tocada no mundo) |
| `music_disc.mars` | 1 | 182.0 | mono | Sinfonia de Marte (mono, para a jukebox ter distância) |
| `music.venus` | 1 | 209.0 | estéreo | Sinfonia de Vênus (estéreo, tocada no mundo) |
| `music_disc.venus` | 1 | 209.0 | mono | Sinfonia de Vênus (mono, para a jukebox ter distância) |
| `music.europa` | 1 | 202.0 | estéreo | Sinfonia de Europa (estéreo, tocada no mundo) |
| `music_disc.europa` | 1 | 202.0 | mono | Sinfonia de Europa (mono, para a jukebox ter distância) |

## Discos

Regra do Uelder: cada mundo tem um disco e só um, com a sinfonia dele.

**Mundos fixos:** item `music_disc_<mundo>` e `jukebox_song/<mundo>.json`. A lista do que já tem música está em `Music.WORLDS`; o item só é registrado quando a música existe.

**Mundos gerados:** item `music_disc_uncharted` com o componente `spacecraft:uncharted_song`. A música é composta e tocada no cliente a partir da ficha do mundo; não existe arquivo dela.

Para encaixar:
1. Copie `codigo/java` e `codigo/resources` para `src/main/`.
2. No construtor do mod: `dev.spacecraft.music.Music.init(bus);`
3. No `neoforge.mods.toml`: mais um `[[mixins]]` com `config="spacecraft.music.mixins.json"`.
4. Para criar o disco no baú: `Music.disc(new UnchartedSong(id, nome, cor do chão (`palette.get("ground")`), new Traits(musicSeed, pressão, vento, temperatura média, gravidade, perigo de 0 a 1, tem mar)))`.
5. Chamado a 64 blocos: `ClientMusic.calling(song, pos)`, tocado quando o jogador entra no raio; `stopCalling()` quando ele pega o disco ou sai.
6. Música de fundo no mundo gerado: `ClientMusic.background(song)`.

Desenhos dos discos: em `entregas/texturas` (Lua, Marte e o dos gerados). O rótulo do disco gerado é pintado com a cor do chão do mundo por `client/DiscColors`, que já se registra sozinho.

**Canto do Cantor do Abismo (Europa):** as cinco notas são Ré Lá Mi Dó Sol (D4 A4 E5 C5 G4), as mesmas da sinfonia. No bloco musical: 8, 15, 22, 18, 13 cliques.

## O que foi testado no jogo

NeoForge 21.1.268, com `-Pcena=sons`, gravando a saída de áudio: os primeiros 436 .ogg abrem no leitor do jogo; os discos da Lua, de Vênus, de Europa e um gerado tocam na jukebox, e o gerado para ao tirar; o rótulo do gerado sai na cor do chão; o som gravado do disco gerado bate com o calculado fora do jogo. Não testado: servidor dedicado, dois jogadores, `calling` e `background`, e os sons ligados à nave e aos bichos.
