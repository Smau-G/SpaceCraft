#!/usr/bin/env python3
"""Gera os dados desta parte do mod: blockstates, models, receitas, tags, loot, nomes.
uso: gen.py <pasta resources> <pasta universo> <pasta texturas da arte> [--provisorio]
--provisorio pinta uma imagem simples para o que a arte ainda nao entregou (so para testar)."""
import json, glob, os, shutil, sys, zlib, struct, random
RES, UNI, ART = sys.argv[1:4]
PROV = '--provisorio' in sys.argv
A, D = RES + '/assets/spacecraft', RES + '/data/spacecraft'
NS = 'spacecraft:'

def w(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f: json.dump(o, f, ensure_ascii=False, indent=1)
def rid(i): return i if ':' in i else NS + i

# ------------------------------------------------------------ nomes
PT, EN = {}, {}
def name(key, pt, en): PT[key], EN[key] = pt, en
MACH = {
 'combustion_generator': ('Gerador a Combustão', 'Combustion Generator'), 'solar_panel': ('Painel Solar', 'Solar Panel'),
 'fusion_generator': ('Gerador de Fusão', 'Fusion Generator'), 'battery_bank': ('Banco de Baterias', 'Battery Bank'),
 'fluid_tank': ('Tanque Pressurizado', 'Pressurized Tank'), 'crusher': ('Triturador', 'Crusher'), 'arc_furnace': ('Forno a Arco', 'Arc Furnace'),
 'metal_press': ('Prensa Hidráulica', 'Hydraulic Press'), 'circuit_fabricator': ('Montador de Circuitos', 'Circuit Fabricator'),
 'refinery': ('Refinaria', 'Refinery'), 'ice_melter': ('Derretedor de Gelo', 'Ice Melter'), 'electrolyzer': ('Eletrolisador', 'Electrolyzer'),
 'atmosphere_collector': ('Coletor Atmosférico', 'Atmosphere Collector'), 'hydroponic_bay': ('Estufa Hidropônica', 'Hydroponic Bay'),
 'oxygen_distributor': ('Distribuidor de Oxigênio', 'Oxygen Distributor'), 'thermal_regulator': ('Regulador Térmico', 'Thermal Regulator'),
 'suit_station': ('Estação de Traje', 'Suit Station'), 'vehicle_assembler': ('Hangar de Montagem', 'Vehicle Assembler'), 'trajectory_table': ('Mesa de Trajetória', 'Trajectory Table')}
BLOCKS = {'barometer': ('Barômetro', 'Barometer'), 'thermometer': ('Termômetro', 'Thermometer'), 'gravimeter': ('Gravímetro', 'Gravimeter'), 'radiometer': ('Radiômetro', 'Radiometer'), 'planetary_analyzer': ('Analisador Planetário', 'Planetary Analyzer'),
 'power_cable': ('Cabo de Energia', 'Power Cable'), 'gas_pipe': ('Cano Pressurizado', 'Pressurized Pipe'), 'hull_plating': ('Chapa de Casco', 'Hull Plating'),
 'dynamo': ('Dínamo', 'Dynamo'), 'traction_motor': ('Motor de Tração', 'Traction Motor'),
 'hull_window': ('Janela Blindada', 'Hull Window'), 'led_lamp': ('Lâmpada LED', 'LED Lamp'), 'airlock_door': ('Porta de Escotilha', 'Airlock Door'),
 'bauxite_ore': ('Minério de Bauxita', 'Bauxite Ore'), 'deepslate_bauxite_ore': ('Minério de Bauxita em Ardósia', 'Deepslate Bauxite Ore')}
for d in (MACH, BLOCKS):
    for k, (p, e) in d.items(): name('block.spacecraft.' + k, p, e)
METAL = {'aluminum': ('Alumínio', 'Aluminum', 0xC8D0D8), 'steel': ('Aço', 'Steel', 0x6C747C), 'titanium': ('Titânio', 'Titanium', 0x9AA0B4), 'cobalt': ('Cobalto', 'Cobalt', 0x3A62C8),
 'tungsten': ('Tungstênio', 'Tungsten', 0x4A4E48), 'chromium': ('Cromo', 'Chromium', 0xB8D8DC), 'nickel': ('Níquel', 'Nickel', 0xC8BC90), 'platinum': ('Platina', 'Platinum', 0xD8E8F0), 'iridium': ('Irídio', 'Iridium', 0xE0D0F0),
 'iron': ('Ferro', 'Iron', 0xD8D8D8), 'copper': ('Cobre', 'Copper', 0xD87850), 'gold': ('Ouro', 'Gold', 0xF8D048),
 'aerospace_alloy': ('Liga Aeroespacial', 'Aerospace Alloy', 0xA8C0D0), 'superalloy': ('Superliga', 'Superalloy', 0xB09070), 'iridium_alloy': ('Liga de Irídio', 'Iridium Alloy', 0xD0C0F8)}
ITEMS = {}  # id -> cor provisoria
def item(i, pt, en, c=0x90A0A8): name('item.spacecraft.' + i, pt, en); ITEMS[i] = c
VAN = ('iron', 'copper', 'gold'); ALLOY = ('aerospace_alloy', 'superalloy', 'iridium_alloy')
for m, (p, e, c) in METAL.items():
    de = ' da ' if m in ALLOY else ' de '
    if m not in VAN: item(m + '_ingot', ('Lingote' + de + p) if m not in ALLOY else 'Lingote de ' + p, e + ' Ingot', c)
    item(m + '_plate', 'Placa de ' + p, e + ' Plate', c)
    if m not in ALLOY and m != 'steel': item(m + '_dust', 'Pó de ' + p, e + ' Dust', c)
for i, p, e in [
 ('copper_wire', 'Fio de Cobre', 'Copper Wire'), ('silicon', 'Silício', 'Silicon'), ('silicon_wafer', 'Pastilha de Silício', 'Silicon Wafer'), ('basic_circuit', 'Circuito Básico', 'Basic Circuit'),
 ('battery_cell', 'Célula de Bateria', 'Battery Cell'), ('electric_motor', 'Motor Elétrico', 'Electric Motor'), ('pressure_valve', 'Válvula de Pressão', 'Pressure Valve'), ('pump', 'Bomba', 'Pump'),
 ('solar_cell', 'Célula Solar', 'Solar Cell'), ('polymer', 'Polímero', 'Polymer'), ('pressure_fabric', 'Tecido Pressurizado', 'Pressure Fabric'), ('oxygen_filter', 'Filtro de Oxigênio', 'Oxygen Filter'),
 ('rocket_nozzle', 'Bocal de Foguete', 'Rocket Nozzle'), ('combustion_chamber', 'Câmara de Combustão', 'Combustion Chamber'), ('fuel_tank_part', 'Tanque de Combustível', 'Fuel Tank'), ('gyroscope', 'Giroscópio', 'Gyroscope'),
 ('flight_computer', 'Computador de Voo', 'Flight Computer'), ('parachute', 'Paraquedas', 'Parachute'), ('advanced_circuit', 'Circuito Avançado', 'Advanced Circuit'), ('thermal_fabric', 'Tecido Térmico', 'Thermal Fabric'),
 ('heat_shield_tile', 'Telha de Escudo Térmico', 'Heat Shield Tile'), ('landing_gear', 'Trem de Pouso', 'Landing Gear'), ('radar_dish', 'Antena de Radar', 'Radar Dish'), ('aerospace_frame', 'Estrutura Aeroespacial', 'Aerospace Frame'),
 ('carbon_fiber', 'Fibra de Carbono', 'Carbon Fiber'), ('ion_thruster', 'Propulsor Iônico', 'Ion Thruster'), ('radiation_shielding', 'Blindagem de Radiação', 'Radiation Shielding'), ('navigation_core', 'Núcleo de Navegação', 'Navigation Core'),
 ('quantum_circuit', 'Circuito Quântico', 'Quantum Circuit'), ('fusion_core', 'Núcleo de Fusão', 'Fusion Core'), ('life_support_core', 'Núcleo de Suporte de Vida', 'Life Support Core'), ('antimatter_cell', 'Célula de Antimatéria', 'Antimatter Cell'),
 ('warp_coil', 'Bobina de Dobra', 'Warp Coil'), ('singularity_core', 'Núcleo de Singularidade', 'Singularity Core'),
 ('exo_legs', 'Módulo: Pernas Mecânicas', 'Module: Exo Legs'), ('thermal_module', 'Módulo: Térmico', 'Module: Thermal'), ('radiation_module', 'Módulo: Radiação', 'Module: Radiation'), ('jet_module', 'Módulo: Propulsor', 'Module: Jet'),
 ('solar_module', 'Módulo: Solar', 'Module: Solar'), ('recycler_module', 'Módulo: Reciclador', 'Module: Recycler'), ('magnetic_module', 'Módulo: Bota Magnética', 'Module: Magnetic Boots'),
 ('oxygen_canister', 'Cilindro de Oxigênio', 'Oxygen Canister'), ('oxygen_candle', 'Vela de Oxigênio', 'Oxygen Candle'), ('seal_patch', 'Remendo de Vedação', 'Seal Patch'), ('leak_detector', 'Detector de Vazamento', 'Leak Detector'),
 ('ship_welder', 'Soldador de Casco', 'Hull Welder'), ('repair_plate', 'Placa de Reparo', 'Repair Plate'),
 ('anti_radiation_pills', 'Pílulas Antirradiação', 'Anti-Radiation Pills'), ('nutrient_paste', 'Pasta Nutritiva', 'Nutrient Paste'), ('space_ration', 'Ração Espacial', 'Space Ration'), ('algae', 'Algas', 'Algae')]:
    item(i, p, e, random.Random(i).randrange(0x404040, 0xE0E0E0))
SUITS = {'space_suit': ('Espacial', 'Space Suit', 0xE8E8E0), 'explorer_suit': ('Explorador', 'Explorer Suit', 0xE08838), 'deep_suit': ('Abissal', 'Deep Suit', 0x5048A0)}
PIECES = {'helmet': ('Capacete', 'Helmet'), 'chestplate': ('Peito', 'Chestplate'), 'leggings': ('Calça', 'Leggings'), 'boots': ('Botas', 'Boots')}
for s, (p, e, c) in SUITS.items():
    for q, (pp, ee) in PIECES.items(): item(f'{s}_{q}', f'{pp} do Traje {p}', f'{e} {ee}', c)

# ------------------------------------------------------------ itens dos mundos
world, blocks = {}, set()
def walk(o):
    if isinstance(o, dict):
        for a, b in o.items():
            if a in ('drops', 'item') and isinstance(b, str): world.setdefault(b, None)
            if a == 'loot' and isinstance(b, list): [world.setdefault(x, None) for x in b if isinstance(x, str)]
            walk(b)
    elif isinstance(o, list): [walk(x) for x in o]
for f in sorted(glob.glob(UNI + '/mundos/*.json')):
    d = json.load(open(f)); walk(d); blocks |= {b['id'] for b in d.get('blocks', [])}
WPT = {'raw_bauxite': 'Bauxita Bruta', 'ilmenite': 'Ilmenita', 'helium3_dust': 'Pó de Hélio-3', 'lunar_ice': 'Gelo Lunar', 'raw_cobalt': 'Cobalto Bruto', 'perchlorate': 'Perclorato', 'carbon_dust': 'Pó de Carbono',
 'raw_tungsten': 'Tungstênio Bruto', 'sulfur': 'Enxofre', 'raw_chromium': 'Cromo Bruto', 'raw_nickel': 'Níquel Bruto', 'raw_platinum': 'Platina Bruta', 'raw_iridium': 'Irídio Bruto', 'natural_magnet': 'Ímã Natural',
 'deuterium_ice': 'Gelo de Deutério', 'deuterium_canister': 'Cilindro de Deutério', 'ancient_ice': 'Gelo Ancestral', 'methane_bucket': 'Balde de Metano', 'tholin': 'Tolina', 'antimatter_trace': 'Traço de Antimatéria',
 'superionic_ice': 'Gelo Superiônico', 'pressed_diamond': 'Diamante Prensado', 'comet_ice': 'Gelo de Cometa', 'ring_ice': 'Gelo dos Anéis', 'singularity_shard': 'Caco de Singularidade', 'neutron_matter': 'Matéria de Nêutrons',
 'sodium_salt': 'Sal de Sódio', 'ionite': 'Ionita', 'metallic_hydrogen': 'Hidrogênio Metálico', 'biolume_gel': 'Gel Bioluminescente', 'nitrogen_ice': 'Gelo de Nitrogênio', 'dark_ice': 'Gelo Escuro'}
ij = UNI + '/itens.json'; official = {}
if os.path.exists(ij):
    d = json.load(open(ij)); L = d if isinstance(d, list) else d.get('items', d.get('itens', []))
    if isinstance(L, dict): L = [dict(v, id=k) for k, v in L.items()]
    official = {x['id'].replace(NS, ''): x for x in L}
vj = json.load(open(UNI + '/veiculos.json'))['vehicles']
eq = json.load(open(UNI + '/receitas.json'))['recipes']
for v in vj: official.setdefault(v['id'], dict(v, stack=1, rarity='rare' if v['kind'] == 'ship' else 'uncommon'))
want = [i for i in world if ':' not in i] + list(WPT) + list(official) + [x['result'] for x in eq]
mine = {k.split('.')[-1] for k in PT}
WORLD = sorted({i for i in want if i not in mine and i not in blocks})
semnome = []
for i in WORLD:
    n = official.get(i, {}).get('name', {})
    en = n.get('en') or i.replace('_', ' ').title()
    if i.startswith('mission_log'): pt = 'Diário de Missão'
    else: pt = n.get('pt') or WPT.get(i)
    if not pt: semnome.append(i); pt = en
    col = official.get(i, {}).get('color')
    item(i, pt, en, int(col[1:], 16) if col else random.Random(i).randrange(0x404040, 0xE0E0E0))
w(RES + '/spacecraft/world_items.json', [{'id': i, 'stack': official.get(i, {}).get('stack', 64), 'rarity': official.get(i, {}).get('rarity', 'common')} for i in WORLD])

# ------------------------------------------------------------ receitas
RECIPES, made = {}, {}
def res(i, n=1): return {'id': rid(i), 'count': n}
SHEET = {'iron_plate': '#c:plates/iron', 'copper_plate': '#c:plates/copper', 'gold_plate': '#c:plates/gold'}  # as chapas do Create
def ing(k):
    k = SHEET.get(k.removeprefix(NS), k)
    return {'tag': rid(k[1:])} if k.startswith('#') else {'item': rid(k)}
def put(path, o, outs, ins): RECIPES[path] = o; made.setdefault('x', []).append((path, outs, [SHEET.get(i.removeprefix(NS), i) for i in ins]))
def shaped(out, n, rows, **key):
    put('crafting/' + out.split(':')[-1], {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ing(v) for k, v in key.items()}, 'result': res(out, n)}, [rid(out)], [rid(v) if v[0] != '#' else '#' + rid(v[1:]) for v in key.values()])
def shapeless(out, n, *ins, alt=''):
    put('crafting/' + out.split(':')[-1] + alt, {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ing(i) for i in ins], 'result': res(out, n)}, [rid(out)], [rid(i) if i[0] != '#' else '#' + rid(i[1:]) for i in ins])
def machine(m, nm, ins, outs, ticks, energy, fin=None, fout=(), body=None):
    o = {'type': 'spacecraft:machine', 'machine': m, 'inputs': [dict(ing(i), count=n) for i, n in ins], 'outputs': [res(i, n) for i, n in outs], 'ticks': ticks, 'energy': energy}
    if fin: o['fluid_in'] = {'id': rid(fin[0]), 'amount': fin[1]}
    if fout: o['fluid_out'] = [{'id': rid(f), 'amount': n} for f, n in fout]
    if body: o['body'] = body
    if len(ins) == 0: del o['inputs']
    if len(outs) == 0: del o['outputs']
    put(m + '/' + nm, o, [rid(i) for i, _ in outs] + ['~' + rid(f) for f, _ in fout], [rid(i) if i[0] != '#' else '#' + rid(i[1:]) for i, _ in ins] + (['~' + rid(fin[0])] if fin else []) + ['@' + m] + (['&' + body] if body else []))
def assembly(nm, tier, out, *stages):
    put('assembly/' + nm, {'type': 'spacecraft:assembly', 'tier': tier, 'result': res(out), 'stages': [{'name': s, 'ticks': t, 'energy': e, 'items': [dict(ing(i), count=n) for i, n in its]} for s, t, e, its in stages]},
        [rid(out)], [rid(i) if i[0] != '#' else '#' + rid(i[1:]) for s in stages for i, _ in s[3]] + ['@vehicle_assembler'])

I = 'minecraft:'; C = '#carbon'
# metais
RAW = {'raw_bauxite': 'aluminum', 'ilmenite': 'titanium', 'raw_cobalt': 'cobalt', 'raw_tungsten': 'tungsten', 'raw_chromium': 'chromium', 'raw_nickel': 'nickel', 'raw_platinum': 'platinum', 'raw_iridium': 'iridium',
       I + 'raw_iron': 'iron', I + 'raw_copper': 'copper', I + 'raw_gold': 'gold'}
def ingot(m): return I + m + '_ingot' if m in VAN else m + '_ingot'
HARD = {'titanium': (400, 60, 1), 'tungsten': (700, 80, 2), 'chromium': (400, 60, 1), 'platinum': (500, 60, 0), 'iridium': (800, 100, 1), 'cobalt': (300, 50, 0), 'nickel': (300, 50, 0), 'aluminum': (120, 30, 0)}
for m, (t, e, c) in HARD.items(): machine('arc_furnace', m + '_ingot', [(m + '_dust', 1)] + ([(C, c)] if c else []), [(ingot(m), 1)], t, e)
machine('arc_furnace', 'silicon', [(I + 'quartz', 2), (C, 1)], [('silicon', 3)], 200, 40)
machine('arc_furnace', 'silicon_from_sand', [('#minecraft:sand', 4), (C, 1)], [('silicon', 1)], 300, 40)
for k in ('smelting', 'blasting'):
    put(k + '/aluminum_ingot', {'type': I + k, 'category': 'misc', 'ingredient': ing('raw_bauxite'), 'result': {'id': rid('aluminum_ingot')}, 'experience': 0.7, 'cookingtime': 400 if k == 'smelting' else 200}, [rid('aluminum_ingot')], [rid('raw_bauxite')])
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'create.py'), encoding='utf-8').read())
# eletronica
F = 'circuit_fabricator'
machine(F, 'silicon_wafer', [('silicon', 2)], [('silicon_wafer', 1)], 200, 25)
machine(F, 'basic_circuit', [('silicon_wafer', 1), ('copper_wire', 3), ('create:electron_tube', 1)], [('basic_circuit', 1)], 200, 25)
machine(F, 'advanced_circuit', [('basic_circuit', 2), ('silicon_wafer', 1), ('create:precision_mechanism', 1), ('titanium_plate', 1)], [('advanced_circuit', 1)], 400, 50)
machine(F, 'quantum_circuit', [('advanced_circuit', 2), ('natural_magnet', 1), ('platinum_plate', 1), ('superalloy_plate', 1)], [('quantum_circuit', 1)], 900, 120)
# quimica
R = 'refinery'
machine(R, 'polymer', [(C, 2)], [('polymer', 2)], 160, 30, (I + 'water', 250))
machine(R, 'nutrient_paste', [('algae', 2)], [('nutrient_paste', 1)], 120, 20, (I + 'water', 100))
machine(R, 'nutrient_paste_from_tholin', [('tholin', 1), ('algae', 1)], [('nutrient_paste', 2)], 120, 20, (I + 'water', 100))
for i, n in [(I + 'ice', 1000), (I + 'packed_ice', 2000), (I + 'blue_ice', 4000), (I + 'snow_block', 500), ('lunar_ice', 1000), ('ancient_ice', 2000), ('comet_ice', 1500), ('ring_ice', 1000), ('dark_ice', 1000), ('deuterium_ice', 500)]:
    machine('ice_melter', i.split(':')[-1], [(i, 1)], [], n // 10, 25, None, [(I + 'water', n)])
machine('electrolyzer', 'water', [], [], 100, 40, (I + 'water', 250), [('oxygen', 250), ('hydrogen', 500)])
K = 'atmosphere_collector'
for b, outs, fl in [('earth', [], [('oxygen', 100)]), ('mars', [('carbon_dust', 1)], [('oxygen', 60)]), ('venus', [('sulfur', 1)], [('oxygen', 80)]), 
                    ('jupiter', [], [('hydrogen', 400)]), ('saturn', [], [('hydrogen', 400)]), ('uranus', [], [('hydrogen', 300)]), ('neptune', [], [('hydrogen', 300)]), ('air', [], [('oxygen', 25)])]:
    machine(K, b, [], outs, 200, 30, None, fl, b)
H = 'hydroponic_bay'
for nm, i, outs, t in [('wheat', I + 'wheat_seeds', [(I + 'wheat', 2), (I + 'wheat_seeds', 1)], 1200), ('carrot', I + 'carrot', [(I + 'carrot', 3)], 1200), ('potato', I + 'potato', [(I + 'potato', 3)], 1200),
                       ('beetroot', I + 'beetroot_seeds', [(I + 'beetroot', 2), (I + 'beetroot_seeds', 1)], 1200), ('melon', I + 'melon_seeds', [(I + 'melon_slice', 5), (I + 'melon_seeds', 1)], 1600),
                       ('sweet_berries', I + 'sweet_berries', [(I + 'sweet_berries', 3)], 1000), ('algae_from_kelp', I + 'kelp', [('algae', 3)], 400), ('algae', 'algae', [('algae', 3)], 600),
                       ('oak', I + 'oak_sapling', [(I + 'oak_log', 5), (I + 'oak_sapling', 1)], 2400), ('flax', I + 'short_grass', [(I + 'string', 4), (I + 'short_grass', 1)], 1200)]:
    machine(H, nm, [(i, 1)], outs, t, 12, (I + 'water', 200), [('oxygen', t // 8)])
# maquinas
P = 'iron_plate'; S = 'steel_plate'; AL = 'aluminum_plate'; W = 'copper_wire'; BC = 'basic_circuit'
shaped('solar_panel', 1, ['CCC', 'WBW', 'AAA'], C='solar_cell', W=W, B=BC, A=AL)
shaped('repair_plate', 4, ['SAS', 'APA', 'SAS'], S=S, A=AL, P='polymer')
shaped('hull_window', 4, ['AGA', 'GGG', 'AGA'], A=AL, G=I + 'glass')
shaped('led_lamp', 4, ['AGA', 'WRW', 'AGA'], A=AL, G=I + 'glass', W=W, R='#living_light')
RECIPES['crafting/led_lamp']['key']['R'] = [ing('#living_light'), ing('silicon_wafer')]
# pecas
shaped('parachute', 1, ['FFF', 'S S', ' A '], F='pressure_fabric', S=I + 'string', A=AL)
shaped('thermal_fabric', 2, ['FGF', 'TST', 'FGF'], F='pressure_fabric', G=I + 'glass_pane', T='titanium_dust', S='silicon')
# traje
shaped('space_suit_leggings', 1, ['FAF', 'F F', 'F F'], F='pressure_fabric', A=AL)
shaped('explorer_suit_helmet', 1, ['CTC', 'THT', ' R '], C='carbon_fiber', T='thermal_fabric', H='space_suit_helmet', R='advanced_circuit')
shaped('explorer_suit_leggings', 1, ['CTC', 'THT', 'C C'], C='carbon_fiber', T='thermal_fabric', H='space_suit_leggings')
shaped('explorer_suit_boots', 1, ['C C', 'THT'], C='carbon_fiber', T='thermal_fabric', H='space_suit_boots')
assembly('explorer_suit_chestplate', 2, 'explorer_suit_chestplate', ('shell', 200, 60, [('space_suit_chestplate', 1), ('carbon_fiber', 6), ('thermal_fabric', 4)]), ('systems', 300, 80, [('advanced_circuit', 2), ('battery_cell', 4), ('pump', 2)]))
shaped('deep_suit_helmet', 1, ['LSL', 'SHS', ' Q '], L='iridium_alloy_plate', S='radiation_shielding', H='explorer_suit_helmet', Q='quantum_circuit')
shaped('deep_suit_leggings', 1, ['LSL', 'SHS', 'L L'], L='iridium_alloy_plate', S='radiation_shielding', H='explorer_suit_leggings')
shaped('deep_suit_boots', 1, ['L L', 'SHS'], L='iridium_alloy_plate', S='radiation_shielding', H='explorer_suit_boots')
assembly('deep_suit_chestplate', 4, 'deep_suit_chestplate', ('shell', 400, 120, [('explorer_suit_chestplate', 1), ('iridium_alloy_plate', 6), ('radiation_shielding', 4)]), ('systems', 600, 160, [('life_support_core', 1), ('quantum_circuit', 2), ('battery_cell', 8)]))
shaped('exo_legs', 1, ['MBM', 'T T', 'C C'], M='electric_motor', B=BC, T='titanium_plate', C='battery_cell')
shaped('thermal_module', 1, ['FHF', 'PCP', 'FHF'], F='thermal_fabric', H='heat_shield_tile', P='pump', C='advanced_circuit')
shaped('radiation_module', 1, [' S ', 'SCS', ' S '], S='radiation_shielding', C='advanced_circuit')
shaped('jet_module', 1, ['ABA', 'VCV', 'N N'], A=AL, B=BC, V='pressure_valve', C='battery_cell', N='rocket_nozzle')
shaped('solar_module', 1, ['SSS', ' B ', 'AWA'], S='solar_cell', B=BC, A=AL, W=W)
shaped('recycler_module', 1, ['AFA', 'PCP', 'AFA'], A=AL, F='oxygen_filter', P='pump', C='advanced_circuit')
shaped('magnetic_module', 1, ['WIW', 'ICI', 'WIW'], W=W, I=I + 'iron_ingot', C='advanced_circuit')
# uso
shaped('oxygen_canister', 2, [' V ', 'AIA', ' A '], V='pressure_valve', A=AL, I='oxygen_candle')
shaped('leak_detector', 1, [' W ', 'PBP', ' P '], W=W, P=P, B=BC)
shapeless('space_ration', 2, 'nutrient_paste', I + 'bread', I + 'carrot', 'polymer')

# veiculos e equipamento: desenho da frente dos planetas
STAGES = {}
for v in vj:
    if 'recipe' not in v: continue
    o = v['recipe']
    for x in o['stages']:
        for i in x['items']:
            if i.get('item', '')[len(NS):] in SHEET: i['tag'] = SHEET[i.pop('item')[len(NS):]][1:]
    for x in o['stages']: STAGES[x['name']] = 1
    put('assembly/' + v['id'], o, [rid(v['id'])] + [rid(g) for g in [v.get('gives')] if isinstance(g, str)], [i['item'] if 'item' in i else '#' + i['tag'] for x in o['stages'] for i in x['items']] + ['@vehicle_assembler'])
for x in eq:
    its = [((i['item'] if 'item' in i else '#' + i['tag']), i['count']) for i in x['items']]
    if x['station'] == 'bancada' and sum(n for _, n in its) <= 9: shapeless(x['result'], 1, *[i for i, n in its for _ in range(n)])
    else: assembly(x['result'], min(9, x['tier']), x['result'], ('final', 400, 40 * x['tier'], its))

# ------------------------------------------------------------ tags
def tag(kind, n, vals, ns='spacecraft'): w(f'{RES}/data/{ns}/tags/{kind}/{n}.json', {'values': [v if isinstance(v, dict) else (v if v[0] == '#' else rid(v)) for v in vals]})
opt = lambda i: {'id': i, 'required': False}
TAGI = {'carbon': ['#minecraft:coals', opt(NS + 'carbon_dust')], 'edible_in_helmet': ['nutrient_paste', 'space_ration', 'anti_radiation_pills'], 'keeps_data': ['space_suit_chestplate', 'explorer_suit_chestplate', '#spacecraft:vehicles'],
        'vehicles': [opt(NS + v['id']) for v in vj], 'space_shell': [I + 'brick', I + 'armadillo_scute', I + 'turtle_scute'] + [opt(NS + i) for i, x in official.items() if x.get('tag') == 'space_shell'], 'living_light': [I + 'glowstone_dust', I + 'glow_ink_sac'] + [opt(NS + i) for i, x in official.items() if x.get('tag') == 'living_light'], 'space_fiber': ['#minecraft:wool', I + 'string'] + [opt(NS + i) for i, x in official.items() if x.get('tag') == 'space_fiber'], 'oxidizers': [I + 'gunpowder', opt(NS + 'perchlorate')], 'medicine_salt': [I + 'glistering_melon_slice', opt(NS + 'sodium_salt')]}
for n, v in TAGI.items(): tag('item', n, v)
tag('item', 'iron_for_steel', [I + 'iron_ingot', 'iron_dust'], 'minecraft'); 
ALLB = list(MACH) + list(BLOCKS)
SPINNERS = ['circuit_fabricator', 'refinery', 'ice_melter', 'atmosphere_collector', 'hydroponic_bay', 'oxygen_distributor', 'thermal_regulator', 'vehicle_assembler', 'dynamo', 'traction_motor', 'barometer', 'thermometer', 'gravimeter', 'radiometer', 'planetary_analyzer']
tag('block', 'mineable/axe', SPINNERS, 'minecraft'); tag('block', 'wrench_pickup', ['power_cable', 'gas_pipe', 'led_lamp', 'hull_plating', 'hull_window'], 'create'); tag('block', 'mineable/pickaxe', ALLB, 'minecraft'); tag('block', 'needs_stone_tool', ['bauxite_ore', 'deepslate_bauxite_ore'], 'minecraft')
tag('block', 'airtight', ['airlock_door', '#c:glass_panes']); tag('block', 'leaky', ['#minecraft:leaves', '#minecraft:wool', I + 'sponge', I + 'wet_sponge', I + 'hay_block'])
tag('block', 'radiation_shield', ['hull_plating', 'hull_window']); tag('block', 'warm_lights', ['led_lamp'])
tag('block', 'needs_air', [I + x for x in ('torch', 'wall_torch', 'soul_torch', 'soul_wall_torch', 'fire', 'soul_fire', 'campfire', 'soul_campfire', 'candle', 'jack_o_lantern', 'lantern', 'soul_lantern')])
tag('block', 'doors', ['airlock_door'], 'minecraft')
for s in ('helmet', 'chestplate', 'leggings', 'boots'):
    tag('item', {'helmet': 'head', 'chestplate': 'chest', 'leggings': 'leg', 'boots': 'foot'}[s] + '_armor', [f'{t}_{s}' for t in SUITS], 'minecraft')
for m in METAL:
    if m not in VAN: tag('item', 'ingots/' + m, [m + '_ingot'], 'c')
    if m not in ALLOY and m != 'steel': tag('item', 'dusts/' + m, [m + '_dust'], 'c')
    if m not in VAN: tag('item', 'plates/' + m, [m + '_plate'], 'c')
for n in ('vacuum', 'space_cold', 'space_heat', 'radiation'):
    w(f'{D}/damage_type/{n}.json', {'message_id': 'spacecraft.' + n, 'scaling': 'never', 'exhaustion': 0.0, 'effects': 'freezing' if n == 'space_cold' else 'burning' if n == 'space_heat' else 'hurt'})
for t in ('bypasses_armor', 'bypasses_shield'): tag('damage_type', t, ['vacuum', 'space_cold', 'space_heat', 'radiation'], 'minecraft')
for t in ('no_knockback',): tag('damage_type', t, ['vacuum', 'space_cold', 'space_heat', 'radiation'], 'minecraft')

# ------------------------------------------------------------ conferir se tudo da para fabricar
TAGV = {'#' + NS + 'carbon': [I + 'coal'], '#' + NS + 'oxidizers': [I + 'gunpowder'], '#' + NS + 'medicine_salt': [I + 'glistering_melon_slice'], '#minecraft:iron_for_steel': [I + 'iron_ingot'], '#minecraft:wool': [I + 'x'], '#minecraft:sand': [I + 'x']}
TAGV['#' + NS + 'space_fiber'] = TAGV['#' + NS + 'carbon']; TAGV['#' + NS + 'space_shell'] = TAGV['#' + NS + 'living_light'] = 1
# uma nave de nivel N abre os mundos de nivel N; nada pode pedir o que so ela alcanca
WT = {}
for f in glob.glob(UNI + '/mundos/*.json'):
    d = json.load(open(f)); WT[d['id']] = d.get('tier', 9)
SHIP = {v['tier']: rid(v['id']) for v in vj if v['kind'] == 'ship'}
LAND = {rid(b): t for f in glob.glob(UNI + '/mundos/*.json') for d in [json.load(open(f))] for b in [x['id'] for x in d.get('blocks', [])] for t in [d.get('tier', 9)]}
def ok(i): return i in have or i in CREATE_OK or i.startswith(I) or i == '~minecraft:water' or i in TAGV or i[0] == '@' and rid(i[1:]) in have
have, tiers, livre = {'&earth', '&air'}, {}, []
for i, x in official.items():
    if rid(i) in {o for _, outs, _ in made['x'] for o in outs}: continue
    if not x.get('from') or 'sondas e satélites' in x['from']: have.add(rid(i)); livre.append(i)
    elif 'earth' in x['from']: have.add(rid(i))
for t in range(1, 8):
    go = True
    while go:
        go = False
        for p, outs, ins in made['x']:
            if all(ok(i) for i in ins):
                for o in outs:
                    if o not in have: have.add(o); tiers[o] = t; go = True
    if t in SHIP and SHIP[t] not in have:
        falta = {i for p, o, ins in made['x'] if p == 'assembly/' + SHIP[t][len(NS):] for i in ins if not ok(i)}
        raise SystemExit(f'a nave de nivel {t} nao da para fazer: {falta}')
    for i, x in official.items():
        if any({'gerados': 5, 'sondas e satélites': 1}.get(f, WT.get(f, 9)) == t for f in x.get('from') or []): have.add(rid(i))
    have |= {b for b, k in LAND.items() if k == t} | {'&' + k for k, v in WT.items() if v == t}
print('sem origem no itens.json:', livre)
bad = [(p, [i for i in ins if not ok(i)]) for p, o, ins in made['x']]
bad = [b for b in bad if b[1]]
known = {k.split('.')[-1] for k in PT} | {b[len(NS):] for b in LAND}
for p, outs, ins in made['x']:
    for i in outs + ins:
        if i.startswith(NS) and i[len(NS):] not in known: raise SystemExit(f'id desconhecido {i} em {p}')
if bad: raise SystemExit('impossivel fabricar: ' + str(bad[:10]))
notmade = [i for i in list(MACH) + list(BLOCKS) + list(ITEMS) if rid(i) not in have and i not in WORLD and 'bauxite_ore' not in i and i not in RETIRED and not i.startswith('incomplete_')]
if notmade: raise SystemExit('sem receita: ' + str(notmade))
for t in range(1, 7): print('nivel', t, ':', ', '.join(o[len(NS):] for o, k in tiers.items() if k == t and o.startswith(NS) and not o.endswith(('_dust', '_ingot', '_plate'))))
for p, o in RECIPES.items(): w(f'{D}/recipe/{p}.json', o)

# ------------------------------------------------------------ loot, minerio da Terra
for b in ALLB:
    e = {'type': I + 'item', 'name': rid(b)}
    c = [{'condition': I + 'survives_explosion'}]
    if b == 'airlock_door': e['conditions'] = [{'condition': I + 'block_state_property', 'block': rid(b), 'properties': {'half': 'lower'}}]
    if 'bauxite' in b:
        silk = {'condition': I + 'match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
        e = {'type': I + 'alternatives', 'children': [dict(e, conditions=[silk]), {'type': I + 'item', 'name': rid('raw_bauxite'), 'functions': [{'function': I + 'set_count', 'count': {'type': I + 'uniform', 'min': 1, 'max': 2}}, {'function': I + 'apply_bonus', 'enchantment': I + 'fortune', 'formula': I + 'ore_drops'}, {'function': I + 'explosion_decay'}]}]}
        c = []
    w(f'{D}/loot_table/blocks/{b}.json', {'type': I + 'block', 'pools': [{'rolls': 1, 'entries': [e], 'conditions': c}]})
w(f'{D}/worldgen/configured_feature/ore_bauxite.json', {'type': I + 'ore', 'config': {'size': 9, 'discard_chance_on_air_exposure': 0, 'targets': [
    {'target': {'predicate_type': I + 'tag_match', 'tag': I + t}, 'state': {'Name': rid(b)}} for t, b in (('stone_ore_replaceables', 'bauxite_ore'), ('deepslate_ore_replaceables', 'deepslate_bauxite_ore'))]}})
w(f'{D}/worldgen/placed_feature/ore_bauxite.json', {'feature': rid('ore_bauxite'), 'placement': [{'type': I + 'count', 'count': 12}, {'type': I + 'in_square'},
    {'type': I + 'height_range', 'height': {'type': I + 'trapezoid', 'min_inclusive': {'absolute': -16}, 'max_inclusive': {'absolute': 112}}}, {'type': I + 'biome'}]})
w(f'{D}/neoforge/biome_modifier/ore_bauxite.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld', 'features': rid('ore_bauxite'), 'step': 'underground_ores'})

# ------------------------------------------------------------ aparencia. O que a arte entregou vale mais.
def art(rel): return os.path.exists(f'{ART}/assets/spacecraft/{rel}')
def model(n, o):
    if not art(f'models/block/{n}.json'): w(f'{A}/models/block/{n}.json', o)
def face(n, *alts):
    for a in (n,) + alts:
        if art(f'textures/block/{a}.png'): return NS + 'block/' + a
    return NS + 'block/' + n
used = {}
def state(n, o):
    w(f'{A}/blockstates/{n}.json', o)
SHAFTED = ('circuit_fabricator', 'refinery', 'ice_melter', 'atmosphere_collector', 'hydroponic_bay', 'oxygen_distributor', 'thermal_regulator', 'vehicle_assembler')
GEAR = 'create:block/brass_gearbox'
def recess(tx='#gear', z=15.05):
    """Moldura das costas: o furo do eixo fica recuado, igual a caixa de engrenagens do Create."""
    o = []
    for (x0, y0), (x1, y1) in (((0, 14), (16, 16)), ((0, 0), (16, 2)), ((0, 2), (2, 14)), ((14, 2), (16, 14))):
        uv = [x0, 16 - y1, x1, 16 - y0]
        side = {'south': {'uv': uv, 'texture': tx}}
        if y0 == 14: side['down'] = {'uv': [2, 1, 14, 2], 'texture': tx}
        if y1 == 2: side['up'] = {'uv': [2, 14, 14, 15], 'texture': tx}
        if x1 == 2: side['east'] = {'uv': [1, 2, 2, 14], 'texture': tx}
        if x0 == 14: side['west'] = {'uv': [14, 2, 15, 14], 'texture': tx}
        # o lado de fora fica com a ultima fileira da propria maquina
        o.append(((x0, y0, z), (x1, y1, 16), side))
    return o
def with_shaft(m):
    """Mesmo modelo da arte, com o encaixe do eixo nas costas. Desenho que ja traz o encaixe (textura "gear") passa direto."""
    m = json.loads(json.dumps(m))
    if 'gear' in m['textures']: return m
    if not m.get('elements'):
        t = m['textures']; m['parent'] = 'minecraft:block/block'
        m['elements'] = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#' + d, 'cullface': d} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}]
    m['textures']['gear'] = GEAR
    back = [e for e in m['elements'] if e['to'][2] == 16 and 'south' in e['faces']]
    big = max(back, key=lambda e: (e['to'][0] - e['from'][0]) * (e['to'][1] - e['from'][1]))
    if big['to'][0] - big['from'][0] < 16 or big['to'][1] - big['from'][1] < 16: raise SystemExit('costas da maquina nao sao inteiras: precisa trazer o encaixe pronto')
    f = big['faces']; edge = {}
    for d in ('east', 'west', 'up', 'down'):
        if d not in f: continue
        u = list(f[d]['uv']); full = list(u)
        if d == 'east': u[0] += .95; full[2] = u[0]
        if d == 'west': u[2] -= .95; full[0] = u[2]
        if d == 'up': u[3] -= .95; full[1] = u[3]
        if d == 'down': u[1] += .95; full[3] = u[1]
        edge[d] = dict(f[d], uv=full); f[d]['uv'] = u
    big['to'][2] = 15.05
    f['south'] = {'uv': [0, 0, 16, 16], 'texture': '#gear'}
    for p, q, faces in recess():
        def part(d):
            u0, v0, u1, v1 = edge[d]['uv']
            if d in ('east', 'west'): return dict(edge[d], uv=[u0, 16 - q[1], u1, 16 - p[1]])
            return dict(edge[d], uv=[p[0], v0, q[0], v1])
        if q[0] == 16 and 'east' in edge: faces['east'] = part('east')
        if p[0] == 0 and 'west' in edge: faces['west'] = part('west')
        if q[1] == 16 and 'up' in edge: faces['up'] = part('up')
        if p[1] == 0 and 'down' in edge: faces['down'] = part('down')
        faces['south']['cullface'] = 'south'
        m['elements'].append({'from': list(p), 'to': list(q), 'faces': faces})
    return m
def carve(m, z=15.05, lo=5, hi=11):
    """Abre de verdade o furo que a arte pintou nas costas: o fundo recua 0,95 px e o eixo gira dentro dele."""
    m = json.loads(json.dumps(m))
    hits = [e for e in m['elements'] if e['to'][2] == 16 and 'south' in e['faces'] and e['from'][0] <= lo and e['to'][0] >= hi and e['from'][1] < hi and e['to'][1] > lo]
    main = next(e for e in hits if e['from'][1] <= lo and e['to'][1] >= 10)
    out = []
    for e in m['elements']:
        # peca que passa na frente do furo sem ser a moldura dele: recua um fio e abre junto
        if any(e is q for q in hits): out += carve1(e, z if e is main else 14.9, 16 if e is main else 15.9, lo, hi)
        else: out.append(e)
    m['elements'] = out
    return m
def carve1(e, z, end, lo, hi):
    (x0, y0, z0), (x1, y1, _) = e['from'], e['to']; f = json.loads(json.dumps(e['faces'])); hi_y = min(hi, y1); lo_y = max(lo, y0)
    def cut(d, a, b, c, g):
        """Pedaco da imagem do lado d: a..b na horizontal e c..g na vertical, em fracao da face."""
        u = f[d]['uv']; return dict(f[d], uv=[u[0] + (u[2] - u[0]) * a, u[1] + (u[3] - u[1]) * c, u[0] + (u[2] - u[0]) * b, u[1] + (u[3] - u[1]) * g])
    fx, fy, k = lambda x: (x - x0) / (x1 - x0), lambda y: (y1 - y) / (y1 - y0), (z - z0) / (16 - z0)
    dark = dict(cut('south', fx(7.8), fx(8.2), fy(8.2), fy(7.8))); dark.pop('cullface', None)
    body = {**{d: v for d, v in f.items()}}
    for d, r in (('east', (1 - k, 1, 0, 1)), ('west', (0, k, 0, 1)), ('up', (0, 1, 0, k)), ('down', (0, 1, 1 - k, 1))):
        if d in body: body[d] = cut(d, *r)
    body['south'] = {q: v for q, v in body['south'].items() if q != 'cullface'}
    new = [dict(e, to=[x1, y1, z], faces=body)]
    for a0, a1, b0, b1 in ((x0, x1, hi_y, y1), (x0, x1, y0, lo_y), (x0, lo, lo_y, hi_y), (hi, x1, lo_y, hi_y)):
        if a1 <= a0 or b1 <= b0: continue
        fc = {'south': cut('south', fx(a0), fx(a1), fy(b1), fy(b0))}
        fc['east'] = cut('east', 0, 1 - k, fy(b1), fy(b0)) if a1 == x1 and 'east' in f else dark
        fc['west'] = cut('west', k, 1, fy(b1), fy(b0)) if a0 == x0 and 'west' in f else dark
        fc['up'] = cut('up', fx(a0), fx(a1), k, 1) if b1 == y1 and 'up' in f else dark
        fc['down'] = cut('down', fx(a0), fx(a1), 0, 1 - k) if b0 == y0 and 'down' in f else dark
        new.append({'from': [a0, b0, z], 'to': [a1, b1, end], 'faces': fc})
    return new
def shaft_part(z0, z1, front=False):
    """Eixo do Create parado, para o desenho do item na mao."""
    v = [z0, z1] if front else [16 - z1, 16 - z0]
    s = {d: {'uv': [6, v[0], 10, v[1]], 'texture': '#axis', 'rotation': r} for d, r in (('east', 270), ('west', 90), ('up', 180), ('down', 0))}
    return {'from': [6, 6, z0], 'to': [10, 10, z1], 'faces': {**s, 'north' if front else 'south': {'uv': [6, 6, 10, 10], 'texture': '#axis_top'}}}
def loaded(n):
    p = f'{ART}/assets/spacecraft/models/block/{n}.json'
    return json.load(open(p if os.path.exists(p) else f'{A}/models/block/{n}.json'))
def item_with(n, m, extra):
    m = json.loads(json.dumps(m)); m['textures'].update(axis='create:block/axis', axis_top='create:block/axis_top')
    m['elements'] += extra; m['spacecraft_over'] = True
    w(f'{A}/models/item/{n}.json', m)
def cubo(a, b, tx, skip=()):
    """Caixa com a imagem no tamanho certo, sem esticar."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    c = lambda *u: [max(0, min(16, q)) for q in u]
    uv = {'north': c(16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': c(x0, 16 - y1, x1, 16 - y0), 'west': c(z0, 16 - y1, z1, 16 - y0), 'east': c(16 - z1, 16 - y1, 16 - z0, 16 - y0), 'up': c(x0, z0, x1, z1), 'down': c(x0, 16 - z1, x1, 16 - z0)}
    return {'from': list(a), 'to': list(b), 'faces': {d: {'uv': u, 'texture': tx if isinstance(tx, str) else tx.get(d, tx['*'])} for d, u in uv.items() if d not in skip}}
def itemmodel(n, parent):
    if not art(f'models/item/{n}.json'): w(f'{A}/models/item/{n}.json', {'parent': parent})
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
for n in MACH:
    tx = lambda f: NS + f'block/{n}_{f}'
    def cube(front, **k): return {'parent': 'minecraft:block/cube', 'textures': {'particle': tx('side'), 'north': front, 'south': tx('side'), 'east': tx('side'), 'west': tx('side'), 'up': tx('top'), 'down': tx('bottom')}}
    if n == 'solar_panel':
        m = {'parent': 'minecraft:block/block', 'textures': {'particle': tx('side'), 'side': tx('side'), 'top': tx('top'), 'bottom': tx('bottom')}, 'elements': [{'from': [0, 0, 0], 'to': [16, 6, 16], 'faces': dict(
            {d: {'uv': [0, 10, 16, 16], 'texture': '#side', 'cullface': d} for d in ROT}, up={'texture': '#top'}, down={'texture': '#bottom', 'cullface': 'down'})}]}
        model(n, m); vs = {'': {'model': NS + 'block/' + n}}
        state(n, {'variants': {f'facing={f}': {'model': NS + 'block/' + n, 'y': r} for f, r in ROT.items()}})
    elif n == 'battery_bank':
        for c in range(5): model(f'{n}_{c}', cube(tx(f'front_{c}')))
        state(n, {'variants': {f'charge={c},facing={f}': {'model': NS + f'block/{n}_{c}', 'y': r} for f, r in ROT.items() for c in range(5)}})
    else:
        if n == 'trajectory_table' and not art(f'models/block/{n}.json'): look = 'navigation_computer'
        else: look = n; model(n, cube(tx('front'))); model(n + '_on', cube(tx('front_on')))
        state(n, {'variants': {f'facing={f},lit={l}': {'model': NS + f'block/{look}' + ('_on' if l == 'true' else ''), 'y': r} for f, r in ROT.items() for l in ('true', 'false')}})
    # o item na mao mostra tambem as partes que giram, paradas
    if n in SHAFTED or art(f'models/block/{n}_spin.json'):
        if n in SHAFTED:
            for l in ('_on', ''):
                m = carve(loaded(n + l)); w(f'{A}/models/block/{n}{l}.json', m)
        else: m = loaded(n)
        extra = [shaft_part(15, 16)] if n in SHAFTED else []
        if art(f'models/block/{n}_spin.json'):
            sp = loaded(n + '_spin')
            m['textures'].update({'spin_' + k: v for k, v in sp['textures'].items()})
            for e in sp['elements']:
                for f in e['faces'].values(): f['texture'] = '#spin_' + f['texture'][1:]
                extra.append(e)
        item_with(n, m, extra)
    else: itemmodel(n, NS + f'block/{look if n == "trajectory_table" else n}' + ('_0' if n == 'battery_bank' else ''))
# dinamo e motor de tracao, com as medidas e as imagens do proprio Create. O eixo sai pelo norte.
BLK = 'minecraft:block/block'
def flip(e):
    """Vira de sul para norte (meia volta em pe)."""
    p, q = e['from'], e['to']; t = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'up', 'down': 'down'}
    fc = {}
    for d, v in e['faces'].items():
        v = dict(v)
        if d in ('up', 'down'): v['rotation'] = (v.get('rotation', 0) + 180) % 360
        if 'cullface' in v: v['cullface'] = t[v['cullface']]
        fc[t[d]] = v
    return {'from': [16 - q[0], p[1], 16 - q[2]], 'to': [16 - p[0], q[1], 16 - p[2]], 'faces': fc}
def rods(z0, z1, lo, hi):
    """Quatro barras de eixo nos cantos, como as do motor criativo."""
    o = []
    for x in (lo, hi):
        for y in (lo, hi):
            u = {d: {'uv': [7, 0, 9, z1 - z0], 'texture': '#axis', 'rotation': r} for d, r in (('east', 270), ('west', 90), ('up', 180), ('down', 0))}
            o.append({'from': [x, y, z0], 'to': [x + 2, y + 2, z1], 'faces': {**u, 'north': {'uv': [7, 7, 9, 9], 'texture': '#axis_top'}, 'south': {'uv': [7, 7, 9, 9], 'texture': '#axis_top'}}})
    return o
def coilbox(a, b):
    """Bobina: o fio da a volta no eixo, entao as voltas aparecem de lado e as pontas mostram o cobre."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {'from': list(a), 'to': list(b), 'faces': {**{d: {'uv': [z0, 0, z1, y1 - y0], 'texture': '#coil'} for d in ('east', 'west')},
        **{d: {'uv': [0, z0, x1 - x0, z1], 'texture': '#coil_top'} for d in ('up', 'down')},
        **{d: {'uv': [x0, y0, x1, y1], 'texture': '#coil_end'} for d in ('north', 'south')}}}
TX = {'particle': 'create:block/brass_casing', 'brass': 'create:block/brass_casing', 'gear': GEAR, 'iron': 'create:block/industrial_iron_block', 'axis': 'create:block/axis', 'axis_top': 'create:block/axis_top',
    'coil': NS + 'block/coil_winding', 'coil_top': NS + 'block/coil_winding_top', 'coil_end': NS + 'block/coil_end', 'face': NS + 'block/motor_face'}
plate_ = with_shaft({'textures': {}, 'elements': [cubo((0, 0, 13), (16, 16, 16), '#brass')]})['elements']
frame = [flip(e) for e in plate_] + [cubo((0, 0, 13), (16, 16, 16), '#brass')] + rods(3, 13, 1, 13) + [
    cubo((4, 13, 3), (12, 15, 13), '#iron', ('north', 'south')), cubo((4, 1, 3), (12, 3, 13), '#iron', ('north', 'south'))]
rotor = [coilbox((3.5, 6, 4.5), (12.5, 10, 11.5)), coilbox((6, 3.5, 4.5), (10, 12.5, 11.5)),
    cubo((5, 5, 4), (11, 11, 12), '#iron'), *[dict(shaft_part(3, 13), faces={d: v for d, v in shaft_part(3, 13)['faces'].items() if d != 'south'})]]
def edge4(z0, z1): return {d: {'uv': [3, 0, 13, z1 - z0], 'texture': '#brass', 'rotation': r} for d, r in (('east', 90), ('west', 270), ('up', 0), ('down', 180))}
def rim(z0, z1): return {'from': [3, 3, z0], 'to': [13, 13, z1], 'faces': {**{d: {'uv': [3, 3, 13, 13], 'texture': '#face'} for d in ('north', 'south')}, **edge4(z0, z1)}}
motor = [rim(.1, 2.1), rim(12, 14), cubo((4, 4, 2), (12, 12, 12), '#iron', ('north', 'south')), coilbox((3.5, 3.5, 2.1), (12.5, 12.5, 4.5)), coilbox((3.5, 3.5, 9.5), (12.5, 12.5, 12)),
    cubo((3, 5, 4.5), (13, 11, 9.5), '#iron'), cubo((5, 5, 4.5), (11, 13, 9.5), '#iron'), *rods(0, 15, 2, 12), cubo((1, 0, 3), (15, 3, 10), '#brass')]
w(f'{A}/models/block/dynamo_rotor.json', {'parent': BLK, 'textures': TX, 'elements': rotor})
for n, els, extra in (('dynamo', frame, rotor + [flip(shaft_part(8, 16))]), ('traction_motor', motor, [flip(shaft_part(8, 16))])):
    m = {'parent': BLK, 'textures': TX, 'elements': els}
    w(f'{A}/models/block/{n}.json', m); item_with(n, m, extra)
    state(n, {'variants': {**{f'facing={f}': {'model': NS + 'block/' + n, 'y': ROT[f]} for f in ROT}, 'facing=up': {'model': NS + 'block/' + n, 'x': 270}, 'facing=down': {'model': NS + 'block/' + n, 'x': 90}}})
for n, a, b in (('power_cable', 6, 10), ('gas_pipe', 5, 11)):
    t = {'t': NS + 'block/' + n, 'particle': NS + 'block/' + n}
    def box(f, to, uvs): return {'from': f, 'to': to, 'faces': uvs}
    allf = ['north', 'south', 'east', 'west', 'up', 'down']
    core = box([a] * 3, [b] * 3, {d: {'uv': [a, a, b, b], 'texture': '#t'} for d in allf})
    arm = box([a, a, 0], [b, b, a], {**{d: {'uv': [0, a, a, b], 'texture': '#t'} for d in ('east', 'west')}, **{d: {'uv': [a, 0, b, a], 'texture': '#t'} for d in ('up', 'down')}, 'north': {'uv': [a, a, b, b], 'texture': '#t', 'cullface': 'north'}})
    model(n + '_core', {'parent': 'minecraft:block/block', 'textures': t, 'elements': [core]}); model(n + '_arm', {'parent': 'minecraft:block/block', 'textures': t, 'elements': [arm]})
    rot = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
    state(n, {'multipart': [{'apply': {'model': NS + f'block/{n}_core'}}] + [{'when': {d: 'true'}, 'apply': dict({'model': NS + f'block/{n}_arm'}, **r)} for d, r in rot.items()]})
    side = box([a, a, 0], [b, b, 16], {**{d: {'uv': [0, a, 16, b], 'texture': '#t'} for d in ('east', 'west')}, **{d: {'uv': [a, 0, b, 16], 'texture': '#t'} for d in ('up', 'down')}, **{d: {'uv': [a, a, b, b], 'texture': '#t'} for d in ('north', 'south')}})
    if not art(f'models/item/{n}.json'): w(f'{A}/models/item/{n}.json', {'parent': 'minecraft:block/block', 'textures': t, 'elements': [side]})
for n in ('hull_plating', 'hull_window', 'led_lamp', 'bauxite_ore', 'deepslate_bauxite_ore'):
    m = {'parent': 'minecraft:block/cube_all', 'textures': {'all': NS + 'block/' + n}}
    if n == 'hull_window': m['render_type'] = 'minecraft:cutout'
    look = NS + 'block/' + (n + '_on' if art(f'models/block/{n}_on.json') else n)
    model(n, m); state(n, {'variants': {'': {'model': look}}}); itemmodel(n, look)
door = json.load(open(os.path.dirname(os.path.abspath(__file__)) + '/iron_door.json'))
state('airlock_door', json.loads(json.dumps(door).replace('minecraft:block/iron_door', NS + 'block/airlock_door')))
for h in ('bottom', 'top'):
    for s in ('left', 'right'):
        for o in ('', '_open'):
            model(f'airlock_door_{h}_{s}{o}', {'parent': f'minecraft:block/door_{h}_{s}{o}', 'render_type': 'minecraft:cutout', 'textures': {'bottom': NS + 'block/airlock_door_bottom', 'top': NS + 'block/airlock_door_top'}})
FLAT = list(ITEMS) + ['airlock_door']
for i in FLAT:
    if not art(f'models/item/{i}.json'): w(f'{A}/models/item/{i}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + 'item/' + (i[11:] if i.startswith('incomplete_') and not art(f'textures/item/{i}.png') else i)}})

# ------------------------------------------------------------ textos
for k, p, e in [
 ('itemGroup.spacecraft.survival', 'SpaceCraft: Sobrevivência', 'SpaceCraft: Survival'),
 ('tooltip.spacecraft.suit_piece', 'Só funciona com as quatro peças', 'Only works with all four pieces'), ('tooltip.spacecraft.suit_oxygen', 'Ar: %s de %s min', 'Air: %s of %s min'),
 ('tooltip.spacecraft.suit_energy', 'Energia: %s%%', 'Power: %s%%'), ('tooltip.spacecraft.suit_range', 'Aguenta de %s a %s °C', 'Handles %s to %s °C'), ('tooltip.spacecraft.suit_modules', 'Módulos: %s de %s', 'Modules: %s of %s'),
 ('message.spacecraft.oxygen_50', 'Metade do ar do traje', 'Half of your suit air left'), ('message.spacecraft.oxygen_25', 'Ar em 25%. Hora de voltar', 'Air at 25%. Time to head back'),
 ('message.spacecraft.oxygen_10', 'Ar em 10%!', 'Air at 10%!'), ('message.spacecraft.oxygen_0', 'Acabou o ar!', 'Out of air!'),
 ('message.spacecraft.no_flame', 'O fogo apaga sem ar', 'Flames die without air'), ('message.spacecraft.helmet_food', 'Não dá para comer isso de capacete. Entre em uma sala com ar', "You can't eat this in a helmet. Find a room with air"),
 ('message.spacecraft.candle_no_room', 'Precisa de uma sala vedada por um distribuidor', 'Needs a room sealed by a distributor'), ('message.spacecraft.patch_no_leak', 'Nenhum furo por perto', 'No hole nearby'),
 ('message.spacecraft.no_leak', 'Nenhum vazamento em 64 blocos', 'No leak within 64 blocks'), ('message.spacecraft.leak_at', 'Vazamento em %s %s %s, a %s blocos', 'Leak at %s %s %s, %s blocks away'),
 ('warning.spacecraft.no_suit', 'SEM TRAJE', 'NO SUIT'), ('warning.spacecraft.oxygen', 'SEM OXIGÊNIO', 'NO OXYGEN'), ('warning.spacecraft.cold', 'FRIO EXTREMO', 'EXTREME COLD'), ('warning.spacecraft.heat', 'CALOR EXTREMO', 'EXTREME HEAT'), ('warning.spacecraft.radiation', 'RADIAÇÃO ALTA', 'HIGH RADIATION'),
 ('gui.spacecraft.energy', '%s de %s FE', '%s of %s FE'), ('gui.spacecraft.tank', '%s de %s mB', '%s of %s mB'), ('gui.spacecraft.tank_empty', 'Vazio', 'Empty'),
 ('gui.spacecraft.air', 'Ar: %s%%', 'Air: %s%%'), ('gui.spacecraft.volume', '%s blocos', '%s blocks'), ('gui.spacecraft.temp', '%s °C', '%s °C'), ('gui.spacecraft.filter', 'Filtro: %s%%', 'Filter: %s%%'),
 ('gui.spacecraft.route_back', 'Ida e volta', 'Round trip'), ('gui.spacecraft.route_go', 'Só ida', 'One way'), ('gui.spacecraft.route_plot', 'Calcular', 'Plot'),
 ('gui.spacecraft.route_tank', 'Tanque: %2$s', 'Tank: %2$s'), ('gui.spacecraft.route_have', '%s de %s', '%s of %s'), ('gui.spacecraft.route_need', 'Recomendado: %s mB', 'Recommended: %s mB'), ('gui.spacecraft.route_too_far', 'Não cabe no tanque desta nave', "More than this ship's tank holds"),
 ('message.spacecraft.hull_ok', 'O casco está inteiro', 'The hull is intact'), ('message.spacecraft.no_plate', 'Precisa de Placa de Reparo', 'Needs a Repair Plate'), ('message.spacecraft.hull', 'Casco: %s de %s', 'Hull: %s of %s'),
 ('message.spacecraft.dusk', 'O sol está se pondo. A noite aqui chega a %s °C.', 'The sun is setting. Nights here reach %s °C.'), ('message.spacecraft.dawn', 'O sol nasceu. O dia aqui chega a %s °C.', 'The sun is up. Days here reach %s °C.'),
 ('message.spacecraft.pod', 'Uma cápsula de emergência salvou você. Suas coisas ficaram em %s %s %s.', 'An emergency pod saved you. Your things are at %s %s %s.'),
 ('gui.spacecraft.rate', '+%s FE/t', '+%s FE/t'), ('gui.spacecraft.leak', 'Furo em %s %s %s', 'Hole at %s %s %s'), ('gui.spacecraft.remove_module', 'Clique para tirar', 'Click to remove'),
 ('gui.spacecraft.stage', 'Etapa %s de %s: %s', 'Stage %s of %s: %s'), ('gui.spacecraft.part_ok', 'Já montado', 'Installed'), ('gui.spacecraft.part_left', 'Faltam %s', '%s to go'), ('gui.spacecraft.start', 'Montar', 'Build'), ('gui.spacecraft.cancel', 'Desistir', 'Cancel'),
 ('gui.spacecraft.dynamo', 'Gerando %s FE/t', 'Generating %s FE/t'), ('gui.spacecraft.motor', 'Gastando %s FE/t', 'Using %s FE/t'), ('gui.spacecraft.motor_off', 'Sem energia: precisa de %s FE/t', 'No power: needs %s FE/t'), ('gui.spacecraft.motor_speed', 'Velocidade do motor', 'Motor speed'),
 ('gui.spacecraft.jei_cost', '%s s   %s FE/t', '%s s   %s FE/t'), ('gui.spacecraft.jei_stage', '%s. %s   %s s   %s FE/t', '%s. %s   %s s   %s FE/t'), ('gui.spacecraft.jei_body.world', 'Só em %s', 'Only on %s'), ('gui.spacecraft.jei_body.air', 'Onde houver ar', 'Anywhere with air'),
 ('fluid_type.spacecraft.oxygen', 'Oxigênio', 'Oxygen'), ('fluid_type.spacecraft.hydrogen', 'Hidrogênio', 'Hydrogen'), ('fluid_type.spacecraft.rocket_fuel', 'Combustível de Foguete', 'Rocket Fuel'),
 ('fluid_type.spacecraft.deuterium_fuel', 'Combustível de Deutério', 'Deuterium Fuel'), ('fluid_type.spacecraft.antimatter_fuel', 'Combustível de Antimatéria', 'Antimatter Fuel'),
 ('death.attack.spacecraft.vacuum', '%1$s descobriu que o vácuo não perdoa', '%1$s found out that vacuum does not forgive'), ('death.attack.spacecraft.space_cold', '%1$s congelou longe de casa', '%1$s froze far from home'),
 ('death.attack.spacecraft.space_heat', '%1$s cozinhou dentro do traje', '%1$s cooked inside the suit'), ('death.attack.spacecraft.radiation', '%1$s brilhou no escuro', '%1$s glowed in the dark')]: name(k, p, e)
for v in ('vacuum', 'space_cold', 'space_heat', 'radiation'):
    k = 'death.attack.spacecraft.' + v; name(k + '.player', PT[k], EN[k])
for s, p, e, hp, he in [
 ('idle', 'Aguardando', 'Waiting', 'Coloque os ingredientes', 'Add the ingredients'), ('working', 'Trabalhando', 'Working', '', ''), ('no_power', 'Sem energia', 'No power', 'Ligue um gerador ou bateria', 'Connect a generator or battery'),
 ('no_fluid', 'Falta líquido ou gás', 'Missing fluid', 'Use balde ou cano', 'Use a bucket or a pipe'), ('full', 'Saída cheia', 'Output full', 'Esvazie a saída', 'Clear the output'), ('no_atmosphere', 'Sem atmosfera aqui', 'No atmosphere here', 'Precisa de céu aberto e ar', 'Needs open sky and air'),
 ('no_fuel', 'Sem combustível', 'No fuel', '', ''), ('no_oxygen', 'Sem oxigênio', 'No oxygen', 'Ligue um eletrolisador', 'Connect an electrolyzer'), ('no_sun', 'Sem luz', 'No light', 'Noite ou teto por cima', 'Night, or something above'),
 ('storing', 'Guardando energia', 'Storing power', 'Aceita item recarregável', 'Takes a rechargeable item'), ('scanning', 'Conferindo a sala', 'Checking the room', '', ''), ('leaking', 'O ar está vazando!', 'Air is leaking!', '', ''),
 ('filling', 'Enchendo a sala', 'Filling the room', '', ''), ('sealed', 'Sala vedada', 'Room sealed', 'Pode tirar o capacete', 'You can take the helmet off'), ('no_room', 'Nenhuma sala com ar', 'No room with air', 'Encoste em uma sala vedada', 'Place it in a sealed room'),
 ('stable', 'Temperatura boa', 'Temperature is good', '', ''), ('heating', 'Aquecendo', 'Heating', '', ''), ('cooling', 'Resfriando', 'Cooling', '', ''), ('charging', 'Recarregando o traje', 'Charging the suit', '', ''), ('ready', 'Traje pronto', 'Suit ready', '', ''),
 ('module_repeated', 'Esse módulo já está no traje', 'Module already installed', '', ''), ('module_full', 'O traje não tem mais espaço', 'No module slots left', '', ''),
 ('route_no_ship', 'Nenhuma nave', 'No ship', 'Ponha a nave aqui ou estacione perto', 'Put a ship here or park one nearby'), ('route_ready', 'Rota livre', 'Route clear', 'Escolha o destino e calcule', 'Pick a destination and plot'), ('route_plotting', 'Calculando a trajetória', 'Plotting the trajectory', '', ''),
 ('route_done', 'Rota pronta', 'Route ready', '', ''), ('route_unknown', 'Posição desconhecida', 'Unknown position', '', ''), ('no_project', 'Nenhum projeto', 'No project', '', ''), ('choose', 'Escolha e monte', 'Pick and build', '', ''), ('missing_parts', 'Faltam peças', 'Missing parts', '', '')]:
    name('status.spacecraft.' + s, p, e)
    if hp: name('hint.spacecraft.' + s, hp, he)
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'descricoes.py')).read())
EST = {'casco': 'Hull', 'motor': 'Engine', 'instrumentos': 'Instruments', 'corpo': 'Body', 'energia': 'Power', 'rádio': 'Radio', 'estrutura': 'Frame', 'cabine': 'Cabin', 'comando': 'Controls', 'volta': 'Return', 'chassi': 'Chassis', 'rodas': 'Wheels', 'casca': 'Shell', 'olhos': 'Eyes', 'lente': 'Lens', 'sensores': 'Sensors', 'asas': 'Wings', 'pouso': 'Landing', 'haste': 'Mast', 'luz': 'Light', 'broca': 'Drill', 'blindagem': 'Shielding', 'casa': 'Living quarters', 'memória': 'Memory', 'vida': 'Life support', 'espelhos': 'Mirrors', 'pétalas': 'Petals', 'feixe': 'Beam', 'reator': 'Reactor', 'radiadores': 'Radiators', 'salto': 'Jump', 'sementes': 'Seeds', 'motor de dobra': 'Warp drive', 'contenção': 'Containment', 'eixo': 'Axis', 'anel': 'Ring', 'peso': 'Gravity', 'doze casas': 'Twelve homes'}
for x in STAGES: name('assembly.spacecraft.stage.' + x, x[0].upper() + x[1:], EST.get(x, x))
for s, p, e in [('shell', 'Casco', 'Shell'), ('systems', 'Sistemas', 'Systems'), ('frame', 'Estrutura', 'Frame'), ('engine', 'Motores', 'Engines'), ('hull', 'Casco', 'Hull'), ('avionics', 'Eletrônica de bordo', 'Avionics'), ('cabin', 'Cabine', 'Cabin'), ('fuel', 'Tanques', 'Fuel tanks'), ('wings', 'Asas', 'Wings'), ('final', 'Acabamento', 'Finishing')]:
    name('assembly.spacecraft.stage.' + s, p, e)
# pasta de lingua propria: o jogo junta todas, e assim nao briga com o lang das outras partes do mod
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ponder.py'), encoding='utf-8').read())

# fichas para a mesa de trajetoria e o voo
w(f'{RES}/spacecraft/ships.json', {rid(v['id']): {'cruise': v['cruise_u'], 'tank': v['tank'] * 1000, 'fuel': v['fuel']} for v in json.load(open(UNI + '/veiculos.json'))['vehicles'] if v.get('cruise_u') and v.get('tank')})

# ------------------------------------------------------------ imagens provisorias
def png(path, wd, ht, px):
    raw = b''.join(b'\0' + bytes(v for x in range(wd) for v in px(x, y)) for y in range(ht))
    ch = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', wd, ht, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(raw)) + ch(b'IEND', b''))
CU = {'h': 0xE3826C, 'l': 0xD67B5B, 'm': 0xC26B4C, 'd': 0xA75A40, 's': 0x904931, 'g': 0x4A211C}
def grid(rows, pal): return lambda x, y: tuple(pal[rows[y][x]] >> k & 255 for k in (16, 8, 0)) + (255,) if rows[y][x] != '.' else (0, 0, 0, 0)
def coil():
    """Fio de cobre enrolado: voltas de 2 px (luz e sombra), com a emenda andando em diagonal de uma volta para a outra."""
    rows = []
    for y in range(16):
        r = ''
        for x in range(16):
            lit = x % 2 == 0
            r += ('h' if (x // 2 * 3 + y) % 11 == 0 else 'l' if (x // 2 + y) % 4 else 'm') if lit else ('s' if (x // 2 * 3 + y) % 11 > 1 else 'd')
        rows.append(r)
    return rows
COIL = coil()
COIL_END = [''.join('llmmmmdd'[(x + y) % 8] for x in range(16)) for y in range(16)]
FACE_PAL = {'E': 0xFFEB8C, 'F': 0xF7CB6C, 'G': 0xE4B763, 'C': 0xCEA05A, 'B': 0x9E6947, 'A': 0x724731, 'i': 0x3F3E42, 'j': 0x353438, 'k': 0x4F4F4F, 'x': 0x030303, 'y': 0x1A1919}
FACE = ['................'] * 3 + ['...' + r + '...' for r in (
    'CFEEEFEEFC', 'FkiiiiiikG', 'EijkkkkjiG', 'EikyxxykiG', 'EikxxxxkiG', 'FikxxxxkiC', 'EikyxxykiG', 'EijkkkkjiC', 'FkiiiiiikC', 'CGGCGGCCCB')] + ['................'] * 3
def rgb(c, k=1.0): return tuple(max(0, min(255, int((c >> s & 255) * k))) for s in (16, 8, 0)) + (255,)
missing = []
def tr(r): return [''.join(c) for c in zip(*r)]
for n, r, pal in (('coil_winding', COIL, CU), ('coil_winding_top', tr(COIL), CU), ('coil_end', COIL_END, CU), ('motor_face', FACE, FACE_PAL)): png(f'{A}/textures/block/{n}.png', 16, 16, grid(r, pal))
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'instrumentos.py')).read())
for l, t in (('pt_br', PT), ('en_us', EN)): w(f'{RES}/assets/spacecraft_life/lang/{l}.json', dict(sorted(t.items())))
def need(rel, wd, ht, px):
    if art('textures/' + rel): return
    missing.append(rel)
    if PROV: png(f'{A}/textures/{rel}', wd, ht, px)
def glyph(n): r = random.Random(n); g = [[r.random() < .5 for _ in range(4)] for _ in range(8)]; return lambda x, y: g[y][min(x, 7 - x)]
def plate(c, g=None, gc=0): 
    return lambda x, y: rgb(c, 1.25) if x == 0 or y == 0 else rgb(c, .55) if x == 15 or y == 15 else (rgb(gc) if g and 4 <= x < 12 and 4 <= y < 12 and g(x - 4, y - 4) else rgb(c, .92 + .08 * ((x * 7 + y * 13) % 3)))
for n in MACH:
    if n == 'trajectory_table': continue
    g = glyph(n)
    fr = [f'front_{c}' for c in range(5)] if n == 'battery_bank' else [] if n == 'solar_panel' else ['front', 'front_on']
    for f in fr: need(f'block/{n}_{f}.png', 16, 16, plate(0xA8A498, g, 0x50E0F0 if f.endswith('on') or f[-1] in '1234' else 0x30383C))
    for f in ('side', 'top', 'bottom'): need(f'block/{n}_{f}.png', 16, 16, plate(0x203878 if n == 'solar_panel' and f == 'top' else 0xA8A498 if f != 'bottom' else 0x505050))
for n, c in (('power_cable', 0x383838), ('gas_pipe', 0x8898A0), ('hull_plating', 0xC8C8C0), ('led_lamp', 0xF8F8E0), ('bauxite_ore', 0xA06848), ('deepslate_bauxite_ore', 0x604840), ('airlock_door_top', 0xB0B0A8), ('airlock_door_bottom', 0xB0B0A8)): need(f'block/{n}.png', 16, 16, plate(c))
need('block/hull_window.png', 16, 16, lambda x, y: rgb(0xC8C8C0) if x in (0, 15) or y in (0, 15) else (180, 220, 240, 255) if x + y == 9 else (0, 0, 0, 0))
for i in FLAT:
    if i.startswith('incomplete_'): continue
    c = ITEMS.get(i, 0xB0B0A8); g = glyph(i)
    need(f'item/{i}.png', 16, 16, lambda x, y, g=g, c=c: rgb(c, 1.1 - y / 24) if 4 <= x < 12 and 4 <= y < 12 and g(x - 4, y - 4) else (0, 0, 0, 0))
for s, (_, _, c) in SUITS.items():
    for l in (1, 2): need(f'models/armor/{s}_layer_{l}.png', 64, 32, lambda x, y, c=c: rgb(c, .85 + .15 * ((x + y) % 4 == 0)))
print(len(RECIPES), 'receitas;', len(PT), 'textos;', len(missing), 'imagens faltando;', len(semnome), 'itens sem nome em portugues')
json.dump({'faltam': missing, 'sem_nome_pt': semnome}, open(os.path.dirname(os.path.abspath(__file__)) + '/pendencias.json', 'w'), indent=1)
