# Receitas que passam pelas maquinas do Create. Lido de dentro do gen.py.
CN = 'create:'
CREATE_IDS = {CN + k.split('.')[2] for k in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'create_nomes.json')))}
CREATE_OK = CREATE_IDS | {'#c:plates/' + m for m in ('iron', 'copper', 'gold', 'brass')}
RETIRED = ('crusher', 'metal_press', 'copper_dust', 'gold_dust', 'iron_plate', 'copper_plate', 'gold_plate')
def src(k): k = SHEET.get(k, k); return '#' + rid(k[1:]) if k[0] == '#' else rid(k)
def chk(ks):
    for k in ks:
        k = src(k)
        if CN in k and k not in CREATE_IDS: raise SystemExit('o Create nao tem ' + k)
def cre(kind, nm, ins, outs, fluid=None, heat=None, time=None, chance=()):
    """ins: lista de ids (repetir para pedir mais). chance: [(id, chance)] de sobra."""
    chk(ins)
    o = {'type': CN + kind, 'ingredients': [ing(i) for i in ins], 'results': [dict(res(i, n)) for i, n in outs] + [dict(id=rid(i), chance=c) for i, c in chance]}
    if fluid: o['ingredients'].append({'type': 'neoforge:single', 'fluid': rid(fluid[0]), 'amount': fluid[1]})
    if heat: o['heat_requirement'] = heat
    if time: o['processing_time'] = time
    put(kind + '/' + nm, o, [rid(i) for i, _ in outs], [src(i) for i in ins] + (['~' + rid(fluid[0])] if fluid else []))
SEQ = []
def seq(out, n, base, loops, *steps):
    """steps: 'id' = o braco mecanico aplica, 'press' = prensa, ('fluido', mB) = o bico enche."""
    t = 'incomplete_' + out; SEQ.append(out); ins = [base]; q = []
    for st in steps:
        r = [{'id': rid(t)}]
        if st == 'press': q.append({'type': CN + 'pressing', 'ingredients': [ing(t)], 'results': r})
        elif isinstance(st, tuple): q.append({'type': CN + 'filling', 'ingredients': [ing(t), {'type': 'neoforge:single', 'fluid': rid(st[0]), 'amount': st[1]}], 'results': r})
        else: ins.append(st); q.append({'type': CN + 'deploying', 'ingredients': [ing(t), ing(st)], 'results': r})
    chk(ins)
    put('sequenced_assembly/' + out, {'type': CN + 'sequenced_assembly', 'ingredient': ing(base), 'loops': loops, 'transitional_item': {'id': rid(t)}, 'sequence': q, 'results': [res(out, n)]}, [rid(out)], [src(i) for i in ins])
    item(t, PT['item.spacecraft.' + out] + ' (incompleto)', 'Incomplete ' + EN['item.spacecraft.' + out])
def mech(out, n, rows, **key):
    chk(key.values()); wide = max(map(len, rows))
    used_ = set(''.join(rows)) - {' '}
    if used_ != set(key): raise SystemExit(f'letras erradas em {out}: {used_ ^ set(key)}')
    put('mechanical_crafting/' + out, {'type': CN + 'mechanical_crafting', 'category': 'misc', 'accept_mirrored': True, 'show_notification': False, 'pattern': [r.ljust(wide) for r in rows], 'key': {k: ing(v) for k, v in key.items()}, 'result': res(out, n)},
        [rid(out)], [src(v) for v in key.values()])

IS, CS, GS, BS = '#c:plates/iron', '#c:plates/copper', '#c:plates/gold', '#c:plates/brass'
AL, S, W, BC = 'aluminum_plate', 'steel_plate', 'copper_wire', 'basic_circuit'
AC, CC, BR = CN + 'andesite_casing', CN + 'copper_casing', CN + 'brass_casing'
SHAFT, COG, PIPE, TANK, FAN, PM, TUBE = (CN + x for x in ('shaft', 'cogwheel', 'fluid_pipe', 'fluid_tank', 'encased_fan', 'precision_mechanism', 'electron_tube'))

# minerio, liga e chapa
for r, m in RAW.items():
    if m in VAN: continue
    cre('crushing', m + '_dust', [r], [(m + '_dust', 1)], time=400, chance=[(m + '_dust', 0.75)] + ([('iron_dust', 0.5)] if r == 'ilmenite' else []) + [(CN + 'experience_nugget', 0.75)])
cre('crushing', 'iron_dust', [I + 'iron_ingot'], [('iron_dust', 1)], time=250)
cre('mixing', 'steel_ingot', ['#minecraft:iron_for_steel', '#minecraft:iron_for_steel', C], [('steel_ingot', 2)], heat='heated')
cre('mixing', 'aerospace_alloy_ingot', ['titanium_ingot', 'titanium_ingot', 'aluminum_ingot', 'aluminum_ingot'], [('aerospace_alloy_ingot', 3)], heat='superheated')
cre('mixing', 'superalloy_ingot', ['nickel_ingot', 'nickel_ingot', 'chromium_ingot', 'cobalt_ingot'], [('superalloy_ingot', 3)], heat='superheated')
cre('mixing', 'iridium_alloy_ingot', ['iridium_ingot', 'platinum_ingot', 'tungsten_ingot'], [('iridium_alloy_ingot', 2)], heat='superheated')
# fora da Terra nao ha Blaze: o forno a arco faz as mesmas ligas, mais devagar e com muita energia
AF = 'arc_furnace'
machine(AF, 'brass_ingot', [(I + 'copper_ingot', 1), (CN + 'zinc_ingot', 1)], [(CN + 'brass_ingot', 2)], 400, 60)
machine(AF, 'steel_ingot', [('#minecraft:iron_for_steel', 1), (C, 1)], [('steel_ingot', 1)], 400, 50)
machine(AF, 'aerospace_alloy_ingot', [('titanium_ingot', 2), ('aluminum_ingot', 2)], [('aerospace_alloy_ingot', 3)], 900, 100)
machine(AF, 'superalloy_ingot', [('nickel_ingot', 2), ('chromium_ingot', 1), ('cobalt_ingot', 1)], [('superalloy_ingot', 3)], 1200, 140)
machine(AF, 'iridium_alloy_ingot', [('iridium_ingot', 1), ('platinum_ingot', 1), ('tungsten_ingot', 1)], [('iridium_alloy_ingot', 2)], 1600, 180)
for m in METAL:
    if m not in VAN: cre('pressing', m + '_plate', [m + '_ingot'], [(m + '_plate', 1)])
cre('cutting', 'copper_wire', [CS], [('copper_wire', 4)], time=60)
cre('compacting', 'carbon_fiber', ['carbon_dust'] * 4 + ['polymer'], [('carbon_fiber', 2)], heat='heated')
cre('compacting', 'oxygen_candle', ['iron_dust', '#oxidizers'], [('oxygen_candle', 2)])
cre('compacting', 'pressure_fabric', ['polymer', 'polymer', '#space_fiber', '#space_fiber', 'aluminum_dust'], [('pressure_fabric', 2)])
cre('mixing', 'seal_patch', ['polymer', 'polymer', AL, I + 'slime_ball'], [('seal_patch', 4)])
cre('mixing', 'seal_patch_from_fabric', ['polymer', 'pressure_fabric', AL], [('seal_patch', 2)])
cre('mixing', 'anti_radiation_pills', ['algae', 'algae', '#medicine_salt', 'polymer'], [('anti_radiation_pills', 2)], (I + 'water', 250))

# pecas: montagem em sequencia
seq('electric_motor', 1, IS, 3, W, SHAFT, 'press')
seq('pressure_valve', 2, CS, 1, SHAFT, I + 'redstone', IS, 'press')
seq('pump', 1, CN + 'mechanical_pump', 1, 'pressure_valve', 'electric_motor', CS, 'press')
seq('gyroscope', 1, PM, 1, 'electric_motor', GS, COG, GS, 'press')
seq('battery_cell', 1, AL, 2, CS, I + 'redstone', 'polymer', (I + 'water', 250), 'press')
seq('solar_cell', 1, 'silicon_wafer', 2, W, I + 'glass_pane', 'press')
seq('oxygen_filter', 1, AL, 2, C, 'polymer', 'press')
seq('flight_computer', 1, 'gyroscope', 2, BC, BC, TUBE, GS, 'press')
seq('combustion_chamber', 1, 'rocket_nozzle', 2, S, CS, 'pressure_valve', (I + 'lava', 250), 'press')
seq('heat_shield_tile', 2, 'titanium_plate', 2, '#space_shell', 'silicon', 'press')
seq('aerospace_frame', 1, 'aerospace_alloy_plate', 3, S, 'aerospace_alloy_plate', 'press')
seq('ion_thruster', 1, 'rocket_nozzle', 2, 'tungsten_plate', 'cobalt_plate', 'advanced_circuit', W, 'press')
seq('radiation_shielding', 1, 'tungsten_plate', 2, 'polymer', 'carbon_fiber', 'tungsten_plate', 'press')
seq('navigation_core', 1, 'flight_computer', 3, 'advanced_circuit', 'cobalt_plate', 'chromium_plate', 'press')

# maquinas
shaped('power_cable', 6, ['LLL', 'WWW', 'LLL'], L='#minecraft:wool', W=W)
shaped('dynamo', 1, [' A ', 'WBW', 'IMI'], A=SHAFT, W=W, B=BR, I=IS, M='electric_motor')
shaped('traction_motor', 1, [' A ', 'MBM', 'ICI'], A=SHAFT, M='electric_motor', B=BR, I=IS, C=BC)
shaped('combustion_generator', 1, ['III', 'IFI', 'CDC'], I=IS, F=I + 'blast_furnace', C=AC, D='dynamo')
shaped('fluid_tank', 1, ['SGS', 'GTG', 'SGS'], S=S, G=I + 'glass', T=TANK)
shaped('gas_pipe', 4, ['CGC', 'PPP', 'CGC'], C=CS, G=I + 'glass', P=PIPE)
shaped('ice_melter', 1, ['AAA', 'WBW', 'SCS'], A=AL, W=W, B=CN + 'basin', S=S, C=CC)
shaped('hull_plating', 8, ['SAS', 'ANA', 'SAS'], S=S, A=AL, N=CN + 'andesite_alloy')
shaped('airlock_door', 1, ['SS', 'GM', 'KS'], S=S, G='hull_window', M='electric_motor', K=COG)
mech('arc_furnace', 1, [' PPP ', 'PCBCP', 'PBFBP', 'PCBCP', ' RAR '], P=IS, C=I + 'copper_block', B=I + 'bricks', F=I + 'blast_furnace', R=I + 'redstone_block', A=AC)
mech('circuit_fabricator', 1, [' GGG ', 'GWPWG', 'SDTDS', 'SWBWS', ' SAS '], G=I + 'glass', W=W, P=PM, S=S, D=CN + 'deployer', T=TUBE, B=BR, A=SHAFT)
mech('refinery', 1, [' STS ', 'SPMPS', 'WTBTW', 'SPCPS', ' SAS '], S=S, T=TANK, P=PIPE, M=CN + 'mechanical_mixer', W=W, B=CN + 'basin', C=CC, A=SHAFT)
mech('electrolyzer', 1, ['AVVVA', 'TGBGT', 'TGWGT', 'SSCSS'], A=AL, V='pressure_valve', T=TANK, G=GS, B=BC, W=W, S=S, C=CC)
mech('atmosphere_collector', 1, [' AAA ', 'AFNFA', 'VPBPV', 'SSCSS', '  X  '], A=AL, F='oxygen_filter', N=FAN, V='pressure_valve', P=PIPE, B=BC, S=S, C=CC, X=SHAFT)
mech('hydroponic_bay', 1, ['GGGGG', 'GLLLG', 'DDDDD', 'APBPA', 'ACXCA'], G=I + 'glass', L='led_lamp', D=I + 'dirt', A=AL, P='pump', B=BC, C=CC, X=SHAFT)
mech('oxygen_distributor', 1, [' AAA ', 'AFNFA', 'PVBVP', 'ASCSA', '  X  '], A=AL, F='oxygen_filter', N=FAN, P='pump', V='pressure_valve', B=BC, S=S, C=CC, X=SHAFT)
mech('thermal_regulator', 1, ['AWWWA', 'KMBMK', 'KNCNK', 'SSXSS'], A=AL, W=W, K=I + 'copper_block', M='electric_motor', B=BC, N=FAN, C=CC, S=S, X=SHAFT)
mech('suit_station', 1, ['AGGGA', 'AG GA', 'PBCBP', 'SQRQS'], A=AL, G=I + 'glass', P='pump', B=BC, C=BR, S=S, Q='battery_cell', R=CN + 'mechanical_arm')
mech('battery_bank', 1, ['SCCCS', 'CWBWC', 'CWRWC', 'SCCCS'], S=S, C='battery_cell', W=W, B=BC, R=BR)
mech('fusion_generator', 1, ['UUAUU', 'UHMHU', 'AMCMA', 'UHBHU', 'UUAUU'], U='superalloy_plate', A='advanced_circuit', H='radiation_shielding', M='natural_magnet', C='fusion_core', B='battery_bank')
mech('vehicle_assembler', 1, ['NNNNNNN', 'NMRKRMN', 'HCBFBCH', 'NMR RMN', 'NNNXNNN'], N=CN + 'industrial_iron_block', M='electric_motor', R=BR, K=CN + 'mechanical_arm', H='hull_plating', C=BC, B='battery_bank', F='flight_computer', X=SHAFT)
mech('trajectory_table', 1, ['GGGGG', 'WCYCW', 'RPBPR', 'S   S'], G=I + 'glass_pane', W=W, C=BC, Y='gyroscope', R=BR, P=PM, B='battery_cell', S=S)
mech('ship_welder', 1, ['  WN', 'SBCW', 'SR  '], W=W, N=BS, S=S, B='battery_cell', C=BC, R=BR)

# partes grandes: montagem mecanica
mech('rocket_nozzle', 1, ['  S  ', ' SCS ', 'SCCCS', 'S   S'], S=S, C=CS)
mech('fuel_tank_part', 1, [' AVA ', 'ATTTA', 'ATTTA', ' APA '], A=AL, V='pressure_valve', T=TANK, P='pump')
mech('landing_gear', 1, ['FLLLF', ' PMP ', ' S S ', 'SS SS'], F='aerospace_frame', L='aerospace_alloy_plate', P=CN + 'mechanical_piston', M='electric_motor', S=S)
GAUGE_ = dict(G=I + 'glass_pane', T=TUBE, A=AC)
shaped('barometer', 1, ['CGC', 'TPT', ' A '], C=CS, P='pressure_valve', **GAUGE_)
shaped('thermometer', 1, ['CGC', 'TPT', ' A '], C=CS, P=I + 'lightning_rod', **GAUGE_)
shaped('gravimeter', 1, ['CGC', 'TPT', ' A '], C=GS, P=PM, **GAUGE_)
shaped('radiometer', 1, ['CGC', 'TPT', ' A '], C=GS, P=BC, **GAUGE_)
mech('planetary_analyzer', 1, [' C C ', ' WRW ', 'BBMTB', 'BDPQB', ' BXB '], C=CS, W=W, R=I + 'lightning_rod', B=BS, M='electric_motor', T=TUBE, D='barometer', P=PM, Q='gravimeter', X=SHAFT)
mech('radar_dish', 1, ['T   T', 'TTWTT', ' TWT ', '  C  ', '  M  '], T='titanium_plate', W=W, C='advanced_circuit', M='electric_motor')
mech('fusion_core', 1, [' UMU ', 'UHHHU', 'MHQHM', 'UHHHU', ' UMU '], U='superalloy_plate', M='natural_magnet', H='helium3_dust', Q='quantum_circuit')
mech('life_support_core', 1, [' UFU ', 'UPAPU', 'FAQAF', 'UPAPU', ' UFU '], U='superalloy_plate', F='oxygen_filter', P='pump', A='ancient_ice', Q='quantum_circuit')
mech('antimatter_cell', 1, [' LLL ', 'LTMTL', 'LMIML', 'LTMTL', ' LLL '], L='iridium_alloy_plate', T='antimatter_trace', M='natural_magnet', I='superionic_ice')
mech('warp_coil', 1, [' LQL ', 'LDDDL', 'QDCDQ', 'LDDDL', ' LQL '], L='iridium_alloy_plate', Q='quantum_circuit', D='pressed_diamond', C='antimatter_cell')
mech('singularity_core', 1, ['NNWNN', 'NGGGN', 'NGSGN', 'NGGGN', 'NNWNN'], N='raw_niobium', W='warp_coil', G='exotic_glass', S='star_carbon')
# o primeiro traje nasce do equipamento de mergulho
shaped('space_suit_helmet', 1, ['AFA', 'FHF', ' V '], A=AL, F='pressure_fabric', H=CN + 'copper_diving_helmet', V='pressure_valve')
shaped('space_suit_chestplate', 1, ['FBF', 'ATA', 'FCF'], F='pressure_fabric', B=BC, A=AL, T=CN + 'copper_backtank', C='battery_cell')
shaped('space_suit_boots', 1, ['F F', 'AHA'], F='pressure_fabric', A=AL, H=CN + 'copper_diving_boots')
