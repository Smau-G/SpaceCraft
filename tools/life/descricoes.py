# Descricoes que aparecem com Shift, no formato do Create: resumo e "quando X / acontece Y". _assim_ fica destacado. Lido de dentro do gen.py.
def tip(i, pt, en, *when):
    k = ('block' if i in MACH or i in BLOCKS else 'item') + f'.spacecraft.{i}.tooltip'
    name(k, NAME(i, PT), NAME(i, EN)); name(k + '.summary', pt, en)
    for n, (cp, ce, bp, be) in enumerate(when, 1): name(f'{k}.condition{n}', cp, ce); name(f'{k}.behaviour{n}', bp, be)
def NAME(i, d): return next(d[f'{t}.spacecraft.{i}'] for t in ('block', 'item') if f'{t}.spacecraft.{i}' in d).upper()
SPIN = ('Quando recebe rotação', 'When Rotated', 'Trabalha _sem cabo_. A partir de _128 RPM_ faz tudo em _dobro_.', 'Works _without cables_. From _128 RPM_ on it works _twice_ as fast.')
SPIN1 = ('Quando recebe rotação', 'When Rotated', 'A rotação vira a energia de que ela precisa, _sem cabo_.', 'Rotation becomes the power it needs, _without cables_.')
CABLE = ('Quando recebe energia', 'When Powered', 'Trabalha também com energia vinda de _cabos_.', 'Also runs on power brought by _cables_.')
tip('dynamo', 'Transforma _Força Rotacional_ em _energia_ para cabos, baterias e máquinas.', 'Turns _Rotational Force_ into _power_ for cables, batteries and machines.',
    ('Quando gira', 'When Rotated', 'Gera energia conforme a _velocidade_ e entrega aos _cabos_ e máquinas encostados.', 'Generates power based on its _speed_ and hands it to adjacent _cables_ and machines.'))
tip('traction_motor', 'Fonte de _Força Rotacional_ movida a _energia_, para onde não há vento nem água.', 'A source of _Rotational Force_ that runs on _power_, for places with no wind or water.',
    ('Quando recebe energia', 'When Powered', 'Gira na velocidade escolhida nos _painéis laterais_. Gasta mais energia do que um _Dínamo_ devolve.', 'Spins at the speed set on its _side panels_. Uses more power than a _Dynamo_ gives back.'))
tip('combustion_generator', 'Queima _combustível sólido_ para gerar energia.', 'Burns _solid fuel_ to generate power.',
    ('Quando não há ar', 'When there is no Air', 'O fogo precisa de _oxigênio_: ligue um cano ou deixe o gerador em uma _sala vedada_.', 'Fire needs _oxygen_: connect a pipe or keep it in a _sealed room_.'))
tip('solar_panel', 'Gera energia com a _luz da estrela_ do sistema. Rende mais perto dela.', 'Generates power from the _light of the local star_. Yields more when closer to it.',
    ('Quando está à sombra', 'When Shaded', 'Para de gerar à _noite_ ou com algo por cima.', 'Stops at _night_ or when something is above it.'))
tip('fusion_generator', 'Funde _hélio-3_, _deutério_ ou _hidrogênio metálico_ e gera muita energia.', 'Fuses _helium-3_, _deuterium_ or _metallic hydrogen_ into a great deal of power.')
tip('battery_bank', 'Guarda energia e devolve aos _cabos_ quando falta.', 'Stores power and returns it to the _cables_ when needed.',
    ('Quando recebe um item recarregável', 'When given a Rechargeable Item', '_Recarrega_ o item, como o peito de um traje.', '_Charges_ the item, such as a suit chestplate.'),
    ('Quando há um comparador ao lado', 'When measured by a Comparator', 'Mostra _quanta energia_ está guardada.', 'Shows _how much power_ is stored.'))
tip('fluid_tank', 'Guarda _um líquido ou gás_ e distribui pelos canos.', 'Stores _one liquid or gas_ and feeds it to pipes.',
    ('Quando há uma nave por perto', 'When a Ship is Nearby', '_Abastece_ a nave pousada com o combustível que ela aceita.', '_Refuels_ the landed ship with any fuel it accepts.'))
tip('arc_furnace', 'Funde _ligas_ e metais que nenhum fogo comum derrete. Só funciona com _energia_.', 'Smelts _alloys_ and metals no common fire can melt. Runs on _power_ only.')
tip('circuit_fabricator', 'Monta _circuitos_ e peças pequenas demais para as mãos.', 'Assembles _circuits_ and parts too small for hands.', SPIN, CABLE)
tip('refinery', 'Transforma líquidos em _polímero_ e _pasta nutritiva_.', 'Turns fluids into _polymer_ and _nutrient paste_.', SPIN, CABLE)
tip('ice_melter', 'Derrete _gelo_ de qualquer mundo em _água_.', 'Melts _ice_ from any world into _water_.', SPIN, CABLE)
tip('electrolyzer', 'Separa a _água_ em _oxigênio_ e _hidrogênio_. Só funciona com _energia_.', 'Splits _water_ into _oxygen_ and _hydrogen_. Runs on _power_ only.')
tip('atmosphere_collector', 'Puxa os _gases do planeta_ onde está. Cada mundo dá um gás diferente.', 'Draws in the _gases of the planet_ it stands on. Every world gives something different.', SPIN,
    ('Quando não há céu aberto', 'When Covered', 'Não consegue puxar nada: precisa de _céu aberto_ e de _atmosfera_.', 'Draws nothing: it needs _open sky_ and an _atmosphere_.'))
tip('hydroponic_bay', 'Cultiva plantas _sem terra_, em qualquer lugar, com água e luz própria.', 'Grows plants _without soil_, anywhere, with water and its own light.', SPIN, CABLE)
tip('oxygen_distributor', 'Enche de _ar_ a sala fechada onde está.', 'Fills the closed room it stands in with _air_.', SPIN1,
    ('Quando a sala tem um furo', 'When the Room has a Hole', 'O ar _escapa_. Um _Detector de Vazamento_ mostra por onde.', 'The air _escapes_. A _Leak Detector_ shows where.'))
tip('thermal_regulator', 'Mantém uma sala com ar em _temperatura boa_ para viver.', 'Keeps a room with air at a _livable temperature_.', SPIN1,
    ('Quando lá fora está extremo', 'When it is Extreme Outside', 'Gasta _mais energia_ para segurar a temperatura.', 'Uses _more power_ to hold the temperature.'))
tip('suit_station', '_Recarrega_ o ar e a energia do traje e instala _módulos_.', '_Refills_ the air and power of a suit and installs _modules_.')
tip('vehicle_assembler', 'Monta _naves_, _sondas_ e _satélites_, uma etapa por vez.', 'Builds _ships_, _probes_ and _satellites_, one stage at a time.',
    SPIN1, CABLE)
tip('trajectory_table', 'Calcula a _rota_ até outro mundo e o _combustível_ recomendado.', 'Plots the _route_ to another world and the recommended _fuel_.')
tip('power_cable', 'Leva _energia_ entre geradores, baterias e máquinas.', 'Carries _power_ between generators, batteries and machines.')
tip('gas_pipe', 'Leva _líquidos e gases_ entre tanques e máquinas.', 'Carries _liquids and gases_ between tanks and machines.')
tip('airlock_door', 'Porta que _segura o ar_ quando está fechada.', 'A door that _holds air in_ while closed.')
tip('hull_plating', 'Parede que _segura o ar_ de uma sala.', 'A wall that _holds air_ in a room.')
tip('hull_window', 'Janela que _segura o ar_ de uma sala.', 'A window that _holds air_ in a room.')
tip('oxygen_canister', 'Cinco minutos de _ar_ para o traje.', 'Five minutes of _air_ for a suit.', ('Quando usado', 'When Used', 'Passa o ar para o _traje_ que você está vestindo.', 'Moves its air into the _suit_ you are wearing.'))
tip('oxygen_candle', 'Queima e solta _oxigênio_, sem máquina nem energia.', 'Burns and releases _oxygen_, no machine or power needed.', ('Quando usado em uma sala vedada', 'When Used in a Sealed Room', 'Enche a sala de _ar_.', 'Fills the room with _air_.'))
tip('seal_patch', 'Conserto rápido para uma sala que _perde ar_.', 'A quick fix for a room that is _losing air_.', ('Quando usado', 'When Used', 'Tapa o _furo mais perto_, a até 6 blocos, sem precisar mirar.', 'Plugs the _nearest hole_ within 6 blocks, no aiming needed.'))
tip('leak_detector', 'Acha por onde o _ar_ está saindo.', 'Finds where the _air_ is getting out.', ('Quando usado', 'When Used', 'Marca o _furo_ com uma coluna de faíscas e diz a distância.', 'Marks the _hole_ with a column of sparks and tells the distance.'))
tip('ship_welder', 'Conserta o _casco_ das naves.', 'Repairs the _hull_ of ships.', ('Quando usado em uma nave', 'When Used on a Ship', 'Gasta uma _Placa de Reparo_ e devolve parte do casco.', 'Uses up a _Repair Plate_ and restores part of the hull.'))
tip('repair_plate', 'Placa que o _Soldador de Casco_ usa nas naves.', 'A plate the _Hull Welder_ uses on ships.')
tip('anti_radiation_pills', 'Tiram do corpo parte da _radiação_ acumulada.', 'Remove part of the _radiation_ built up in your body.')
MOD_ = ('Quando instalado', 'When Installed')
for i, p, e, bp, be in (
    ('exo_legs', 'Pernas de apoio para o _traje_.', 'Supporting legs for a _suit_.', 'Você anda e pula melhor, enquanto houver _energia_.', 'You walk and jump better while there is _power_.'),
    ('thermal_module', 'Isolamento extra para o _traje_.', 'Extra insulation for a _suit_.', 'O traje aguenta muito mais _frio_ e _calor_.', 'The suit withstands far more _cold_ and _heat_.'),
    ('radiation_module', 'Forro contra _radiação_ para o _traje_.', 'A _radiation_ lining for a _suit_.', 'O traje bloqueia mais _radiação_.', 'The suit blocks more _radiation_.'),
    ('jet_module', 'Propulsores para o _traje_.', 'Thrusters for a _suit_.', 'Segure _pular_ no ar para subir e _agachar_ para descer. Gasta _energia_.', 'Hold _jump_ in the air to rise and _sneak_ to sink. Uses _power_.'),
    ('solar_module', 'Células solares para o _traje_.', 'Solar cells for a _suit_.', '_Recarrega_ o traje sob a luz da estrela.', '_Charges_ the suit under starlight.'),
    ('recycler_module', 'Reaproveita o ar que você respira.', 'Reuses the air you breathe.', 'O _oxigênio_ dura o _dobro_.', 'Your _oxygen_ lasts _twice_ as long.'),
    ('magnetic_module', 'Botas que grudam no chão.', 'Boots that cling to the floor.', 'Segura você no _chão_ onde a gravidade é fraca.', 'Keeps you on the _floor_ where gravity is weak.')): tip(i, p, e, (*MOD_, bp, be))
for k, p, e in (('machine', 'Estatísticas da máquina:', 'Machine Stats:'), ('generator', 'Estatísticas do dínamo:', 'Dynamo Stats:'), ('motor', 'Estatísticas do motor:', 'Motor Stats:'), ('energy', 'Energia guardada:', 'Stored Power:'),
    ('fe', ' FE', 'fe'), ('fet', ' FE/t', 'fe/t'), ('producing', 'Produção:', 'Generating:'), ('using', 'Consumo:', 'Using:'), ('now', 'agora', 'right now'), ('at_speed', 'na velocidade atual', 'at current speed')): name('spacecraft.gui.goggles.' + k, p, e if e not in ('fe', 'fe/t') else ' ' + e.upper().replace('/T', '/t'))

# O que cada bloco vale como parede de nave (Walls.java). Bloco fora daqui ganha valor pelo material.
name('spacecraft.tooltip.wall', 'Parede de nave: isolamento %s, resistência %s', 'Ship wall: insulation %s, strength %s')
w(f'{RES}/data/spacecraft/data_maps/block/hull.json', {'values': {k: {'insulation': a, 'strength': b} if ':ship_' not in k else {'neoforge:conditions': [{'type': 'neoforge:item_exists', 'item': k}], 'value': {'insulation': a, 'strength': b}} for k, (a, b) in {
    'spacecraft:hull_plating': (1.2, 3), 'spacecraft:hull_window': (0.6, 1.5), 'spacecraft:airlock_door': (0.8, 2),
    'spacecraft:ship_armor': (0.8, 4), 'spacecraft:ship_armor_white': (0.8, 4), 'spacecraft:ship_armor_slab': (0.6, 2.5), 'spacecraft:ship_armor_white_slab': (0.6, 2.5),
    'spacecraft:ship_armor_slope': (0.7, 3), 'spacecraft:ship_armor_white_slope': (0.7, 3), 'spacecraft:ship_hazard': (0.8, 4), 'spacecraft:ship_ribs': (0.6, 5),
    'spacecraft:ship_panel': (3, 1), 'spacecraft:ship_floor': (2, 1.5), 'spacecraft:ship_ramp': (0.8, 3), 'create:andesite_casing': (1, 1.5), 'create:brass_casing': (0.8, 2),
    'create:copper_casing': (0.6, 1.5), 'create:railway_casing': (1, 3), 'create:industrial_iron_block': (0.2, 3)}.items()}})
