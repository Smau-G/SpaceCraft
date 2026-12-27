# Instrumentos: mostradores de ponteiro, analisador e relatorio. Lido de dentro do gen.py.
# ---- fichas dos mundos, so com o que o relatorio usa
COND = json.load(open(UNI + '/gerador/condicoes.json'))
for f in sorted(glob.glob(UNI + '/mundos/*.json')):
    o = json.load(open(f))
    w(f'{RES}/spacecraft/conditions/{o["id"]}.json', {k: o[k] for k in ('id', 'name', 'gravity', 'atmosphere', 'temperature', 'radiation', 'conditions') if k in o})
# ---- nomes
GAS_EN = dict(N2='nitrogen', O2='oxygen', CO2='carbon dioxide', Ar='argon', CH4='methane', NH3='ammonia', SO2='sulfur dioxide', H2='hydrogen', He='helium', Na='sodium vapor', O='atomic oxygen', SiO='rock vapor', Fe='iron vapor', H2O='water vapor', CO='carbon monoxide')
FORM_EN = dict(arches='Arches', spires='Spires', mesas='Mesas', hoodoos='Hoodoos', karst_towers='Karst Towers', sinkholes='Sinkholes', lava_tubes='Lava Tubes', basalt_columns='Basalt Columns', caldera='Caldera', shield_volcano='Shield Volcano', cryovolcano='Ice Volcano', ice_spikes='Ice Spikes', glacier_tongues='Glacier Tongues', dune_field='Dune Field', yardangs='Yardangs', salt_polygons='Salt Polygons', travertine_terraces='Mineral Terraces', rift_valley='Rift Valley', fold_ridges='Crossed Ridges', crater_chain='Crater Chain', boulder_field='Boulder Field', geodes='Geodes', canyons='Canyons', natural_bridge='Natural Bridges', floating_rocks='Floating Rocks', reef_wall='Reef Wall')
LIFE_EN = dict(
    heavy='High gravity: creatures are low, wide and very strong. Little can fly, and plants grow sideways.', light='Low gravity: long legs, huge leaps, tall and fragile bodies. Plants climb without thick trunks.',
    vacuum='No air: nothing flies and nothing sings. Skins of shell, stone or crystal, and all talk is tremors in the ground.', thin='Thin air: very wide wings or none, and big pouches to store air.', thick='Heavy air: flying is almost swimming. Large creatures float with ease.',
    crushing='Crushing air: only flat bodies with no hollow space inside can take it.', oxygen_rich='Plenty of oxygen: insects and crabs grow very large, and fire spreads fast.', scorched='Melting heat: mineral life that moves slowly and drinks heat.',
    frozen='Endless cold: round bodies, ice on the skin, moving only when it is worth it.', cold='Cold: thick fur, small ears, tight herds.', mild='Gentle climate: there is room for everything, and creatures compete with each other, not with the weather.',
    swing='Extreme day and night: almost everything burrows, closes up or walks along with the shade.', radiation='Strong radiation: thick dark shells, and wounds that close quickly.', windy='Strong wind: everything is low, rooted, or lets the wind carry it on purpose.',
    dim_star='Dim red light: dark leaves to drink every ray, large eyes, plenty of glowing.', blue_star='Strong blue light: pale leaves that reflect it, creatures that avoid noon.', sea='There is a sea: half of all life is beneath it.', still='Still air: webs, threads and spores stay where they fall; sound travels far.')
for g, p in COND['gas_names'].items(): name('conditions.spacecraft.gas.' + g, p.capitalize(), GAS_EN.get(g, p).capitalize())
for x in COND['formations']: name('conditions.spacecraft.formation.' + x['id'], x['name'], FORM_EN.get(x['id'], x['id'].replace('_', ' ').title()))
for x in COND['life_rules']: name('conditions.spacecraft.life.' + x['id'], x['life'], LIFE_EN.get(x['id'], x['life']))
semtrad = [x['id'] for x in COND['formations'] if x['id'] not in FORM_EN] + [x['id'] for x in COND['life_rules'] if x['id'] not in LIFE_EN]
if semtrad: print('condicoes sem ingles:', semtrad)
DIALS = {'barometer': ('Barômetro', 'Barometer'), 'thermometer': ('Termômetro', 'Thermometer'), 'gravimeter': ('Gravímetro', 'Gravimeter'), 'radiometer': ('Radiômetro', 'Radiometer')}
name('item.spacecraft.planet_report', 'Relatório de Mundo', 'World Report'); name('item.spacecraft.planet_report.of', 'Relatório: %s', 'Report: %s'); name('item.spacecraft.condition_scanner', 'Leitor de Condições', 'Condition Scanner')
for k, p, e in (
    ('lang', 'pt', 'en'), ('unit.barometer', ' atm', ' atm'), ('unit.thermometer', ' °C', ' °C'), ('unit.gravimeter', ' g', ' g'),
    ('radiation.0', 'Nenhuma', 'None'), ('radiation.1', 'Fraca', 'Weak'), ('radiation.2', 'Forte', 'Strong'), ('radiation.3', 'Mortal', 'Deadly'),
    ('scan.nothing', 'Nada para ler aqui: pouse em um mundo', 'Nothing to read here: land on a world'), ('scan.none', 'Nada encontrado', 'Nothing found'), ('scan.paper', 'Leitura pronta: coloque papel', 'Reading done: add paper'), ('scan.ready', 'Relatório pronto para retirar', 'Report ready to collect'),
    ('report.pressure', 'Pressão: %s', 'Pressure: %s'), ('report.gravity', 'Gravidade: %s', 'Gravity: %s'), ('report.day', 'De dia: %s', 'By day: %s'), ('report.night', 'À noite: %s', 'At night: %s'), ('report.radiation', 'Radiação: %s', 'Radiation: %s'),
    ('report.wind', 'Vento: %s', 'Wind: %s'), ('report.wind.0', 'nenhum', 'none'), ('report.wind.1', 'fraco', 'light'), ('report.wind.2', 'forte', 'strong'), ('report.wind.3', 'violento', 'violent'),
    ('report.magnetic', 'Ímã do mundo: %s', 'Magnetic field: %s'), ('report.magnetic.none', 'nenhum', 'none'), ('report.magnetic.some', 'protege do Sol', 'shields from the Sun'), ('report.magnetic.strong', 'muito forte', 'very strong'),
    ('report.breathable', 'Dá para respirar sem traje.', 'You can breathe without a suit.'), ('report.deadly', 'Não dá para respirar. Use o traje.', 'You cannot breathe here. Wear a suit.'),
    ('report.gases', 'Gases do ar', 'Gases in the air'), ('report.minerals', 'Minerais', 'Minerals'), ('report.formations', 'Formações', 'Landforms'), ('report.life', 'Como é a vida aqui', 'What life is like'),
    ('report.more', 'E o resto?', 'And the rest?'), ('report.more_hint', 'Gases, minerais e vida pedem o Analisador Planetário.', 'Gases, minerals and life take a Planetary Analyzer.')): name('gui.spacecraft.' + k, p, e)
for k, p, e in (('barometer', 'Pressão do ar:', 'Air Pressure:'), ('thermometer', 'Temperatura:', 'Temperature:'), ('gravimeter', 'Gravidade:', 'Gravity:'), ('radiometer', 'Radiação:', 'Radiation:'),
    ('scanner', 'Leitura do mundo:', 'World Reading:'), ('gases', 'Gases:', 'Gases:'), ('minerals', 'Minerais:', 'Minerals:')): name('spacecraft.gui.goggles.' + k, p, e)
name('spacecraft.display_source.dial', 'Leitura do mostrador', 'Gauge Reading')
WALL = ('Quando está em uma sala vedada', 'When in a Sealed Room', 'Mostra o valor _da sala_, não o de fora.', 'Shows the value _of the room_, not the one outside.')
CMP = ('Quando há um comparador ao lado', 'When measured by a Comparator', 'Dá sinal conforme o _ponteiro_. Um _Elo de Exibição_ leva o número para um painel.', 'Gives a signal based on the _needle_. A _Display Link_ sends the number to a board.')
tip('barometer', 'Mede a _pressão do ar_: no meio é a da Terra, no fim é a que esmaga.', 'Measures _air pressure_: the middle is Earth, the far end crushes.', WALL, CMP)
tip('thermometer', 'Mede a _temperatura_ do lugar agora.', 'Measures the current _temperature_.', WALL, CMP)
tip('gravimeter', 'Mede a _gravidade_: no meio é a da Terra.', 'Measures _gravity_: the middle is Earth.', CMP)
tip('radiometer', 'Mede a _radiação_ que chega aqui. Teto e parede diminuem.', 'Measures the _radiation_ reaching this spot. Roofs and walls reduce it.', CMP)
tip('planetary_analyzer', 'Lê os _gases_, os _minerais_ e a _vida_ de um mundo.', 'Reads the _gases_, _minerals_ and _life_ of a world.',
    ('Quando recebe rotação', 'When Rotated', 'Faz a leitura aos poucos. Quanto mais _rápido_ gira, menos demora.', 'Takes its reading bit by bit. The _faster_ it spins, the sooner it is done.'),
    ('Quando recebe papel', 'When given Paper', 'Escreve um _relatório_ do mundo ao terminar.', 'Writes a _report_ of the world when done.'))
tip('condition_scanner', 'Diz como é o lugar: _pressão_, _gravidade_, _temperatura_ e _radiação_.', 'Tells what a place is like: _pressure_, _gravity_, _temperature_ and _radiation_.')
# ---- desenho dos mostradores: medidas do velocimetro do Create, imagem nossa so no disco de cores
RAMP = {'barometer': (0x4B3A8C, 0x4A6FD0, 0x62C0E8, 0xE4F0E8, 0xF0C04C, 0xE07838, 0xB42C34), 'thermometer': (0x8CD8F8, 0x4C9CE8, 0x58C88C, 0x84D854, 0xF0D848, 0xF08C38, 0xD83A3A),
    'gravimeter': (0xD8E8F0, 0x9CC8E0, 0x64B8B0, 0x58B070, 0x9C9440, 0xA86848, 0x883C64), 'radiometer': (0x58B858, 0x8CD04C, 0xD8DC48, 0xF0B838, 0xE87838, 0xD04048, 0x7C2C74)}
def disc(ramp):
    """8x8: moldura escura, leque de cores do alto (0) ate a direita (1), em volta do pino do ponteiro."""
    import math
    px = {}
    for y in range(8):
        for x in range(8):
            c = 0x343234 if min(x, y, 7 - x, 7 - y) == 0 and (x + y) % 7 not in (3, 4) else 0x3F3E3F
            # o ponteiro nasce em 1,75 px do canto de baixo e varre do alto para a direita
            dx, dy = x + .5 - 1.75, 8 - (y + .5) - 1.75
            if 0 < x < 7 and 0 < y < 7:
                r, a = math.hypot(dx, dy), math.atan2(dx, dy) / (math.pi / 2)
                if r > 1.6 and -0.45 < a < 1.45: c = ramp[min(6, max(0, int(max(0, min(.999, a)) * 7)))]
                elif r > .9: c = 0x4F4E4F
            px[x, y] = c
    return lambda x, y: tuple((px[x, y] if x < 8 and y < 8 else 0) >> s & 255 for s in (16, 8, 0)) + ((255,) if x < 8 and y < 8 else (0,))
def gauge_model(n, item=False):
    g = lambda *u, t='#g': {'uv': list(u), 'texture': t}
    side = {d: g(9, 10, 16, 16) for d in ('north', 'south', 'east', 'west', 'up', 'down')}
    knob = {d: g(0, 9.5, .5, 10) for d in side}
    back = {d: g(*u) for d, u in (('north', (13, 5, 14, 10)), ('east', (9, 5, 14, 10)), ('south', (13, 5, 14, 10)), ('west', (9, 5, 14, 10)), ('up', (9, 5, 10, 10)), ('down', (9, 5, 10, 10)))}
    el = [{'from': [1.95, 2, .95], 'to': [14.05, 14, 15.05], 'faces': side},
        {'from': [1, 0, 0], 'to': [15, 2, 16], 'faces': {**{d: g(.5, 9, 7.5, 10) for d in ('north', 'south')}, **{d: g(0, 9, 8, 10) for d in ('east', 'west')}, **{d: g(0, 0, 8, 7) | {'rotation': 90} for d in ('up', 'down')}}},
        {'from': [16.075, 4, 4], 'to': [16.075, 12, 12], 'faces': {'east': g(0, 0, 8, 8, t='#d')}}, {'from': [15.5, 5.2, 5.2], 'to': [16.5, 6.3, 6.3], 'faces': knob}, {'from': [14, 3, 3], 'to': [16, 13, 13], 'faces': back}]
    if item: el.append({'from': [15.75, 5.75, 5.25], 'to': [16.45, 10.75, 6.25], 'faces': {**{d: g(13.5, 4, 16, 4.5) for d in ('north', 'east', 'south', 'west')}, 'up': g(15.5, 4, 16, 4.5), 'down': g(13.5, 4, 14, 4.5)}})
    return {'parent': BLK, 'textures': {'g': 'create:block/gauge', 'd': NS + f'block/dial_{n}', 'particle': 'create:block/gauge'}, 'elements': el}
for n in DIALS:
    png(f'{A}/textures/block/dial_{n}.png', 16, 16, disc(RAMP[n]))
    w(f'{A}/models/block/{n}.json', gauge_model(n)); m = gauge_model(n, True); m['spacecraft_over'] = True
    w(f'{A}/models/item/{n}.json', m)
    state(n, {'variants': {f'facing={f}': {'model': NS + 'block/' + n, 'y': r} for f, r in (('east', 0), ('south', 90), ('west', 180), ('north', 270))}})
# ---- analisador: mesa de latao com dois mostradores, caixa do eixo atras e antena de cobre que gira em cima
def half(y0, y1, v0):
    c = cubo((0, y0, 0), (16, y1, 15), '#brass')
    for d in ('north', 'south', 'east', 'west'): u = c['faces'][d]['uv']; c['faces'][d]['uv'] = [u[0], v0, u[2], v0 + y1 - y0]
    return c
gf = lambda *u: {'uv': list(u), 'texture': '#g'}
def disc_at(x, t): return {'from': [x, 1, -.05], 'to': [x + 6, 7, -.05], 'faces': {'north': {'uv': [1, 1, 7, 7], 'texture': t}}}
box_ = {'from': [2, 2, 9], 'to': [14, 14, 15.05], 'faces': {'south': gf(0, 10, 6, 16), 'north': gf(9, 10, 16, 16), 'up': gf(9, 10, 16, 13), 'down': gf(9, 10, 16, 13), 'east': gf(9, 10, 12, 16), 'west': gf(9, 10, 12, 16)}}
AT = {'particle': 'create:block/brass_casing', 'brass': 'create:block/brass_casing', 'block': 'create:block/brass_block', 'copper': NS + 'block/coil_end', 'coil': NS + 'block/coil_winding_top', 'iron': 'create:block/industrial_iron_block', 'g': 'create:block/gauge', 'axis': 'create:block/axis', 'axis_top': 'create:block/axis_top',
    'd1': NS + 'block/dial_barometer', 'd2': NS + 'block/dial_thermometer'}
KN = {'uv': [0, 9.5, .5, 10], 'texture': '#g'}
def knob(x, y, z0, z1, r=1): return {'from': [x, y, z0], 'to': [x + r, y + r, z1], 'faces': {d: KN for d in ('north', 'east', 'west', 'up', 'down')}}
# um mostrador so, no meio de uma placa escura afundada, com ponteiro e dois botoes, como o velocimetro do Create
face = [{'from': [2, 1, -.04], 'to': [14, 7, -.04], 'faces': {'north': {'uv': [9.5, 10.5, 15.5, 13.5], 'texture': '#g'}}},
    {'from': [4.75, .75, -.5], 'to': [11.25, 7.25, 0], 'faces': {d: gf(9, 5, 14, 10) if d == 'north' else gf(9, 5, 14, 5.5) for d in ('north', 'east', 'west', 'up', 'down')}},
    {'from': [5, 1, -.55], 'to': [11, 7, -.55], 'faces': {'north': {'uv': [0, 0, 8, 8], 'texture': '#d1'}}}, knob(9.2, 1.8, -.9, -.5),
    {'from': [9.4, 2.2, -.8], 'to': [10, 5.6, -.6], 'rotation': {'origin': [9.7, 2.3, -.7], 'axis': 'z', 'angle': 22.5}, 'faces': {d: gf(13.5, 4, 16, 4.5) for d in ('north', 'east', 'west', 'up')}},
    knob(2.6, 2, -.7, 0, 1.4), knob(2.6, 4.6, -.7, 0, 1.4), knob(12, 2, -.7, 0, 1.4), knob(12, 4.6, -.7, 0, 1.4)]
desk = [half(0, 4, 12), half(4, 8, 0), box_, cubo((3, 8, 1), (13, 9, 6), '#iron', ('down',)), cubo((5, 14, 5), (11, 16, 11), '#block', ('down',)), cubo((5, 8, 6), (11, 14, 9), '#copper', ('up', 'down', 'south'))] + face
def rodx(x0, x1, y, z): return {'from': [x0, y, z], 'to': [x1, y + 1, z + 1], 'faces': {d: {'uv': [7, 0, 8, x1 - x0], 'rotation': 90, 'texture': '#axis'} for d in ('north', 'south', 'up', 'down')} | {d: {'uv': [7, 7, 8, 8], 'texture': '#axis_top'} for d in ('east', 'west')}}
def low(e):
    """Pecas acima de y 16: a imagem se repete em vez de pegar a do vizinho no atlas."""
    (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
    for d, f in e['faces'].items():
        wd, ht = (x1 - x0 if d in ('north', 'south') else z1 - z0, y1 - y0) if d not in ('up', 'down') else (x1 - x0, z1 - z0)
        f['uv'] = [8 - wd / 2, 8 - ht / 2, 8 + wd / 2, 8 + ht / 2]
    return e
# prato de radar: fundo, quatro abas e a ponta que recebe o sinal; do outro lado, o contrapeso
antenna = [low(cubo((7, 16, 7), (9, 21, 9), '#coil', ('down',))), rodx(3, 14, 18.5, 7.5), low(cubo((2, 16, 5), (3, 22, 11), '#copper')),
    low(cubo((0.5, 22, 5), (2.5, 23, 11), '#block')), low(cubo((0.5, 15, 5), (2.5, 16, 11), '#block')), low(cubo((0.5, 16, 4), (2.5, 22, 5), '#block')), low(cubo((0.5, 16, 11), (2.5, 22, 12), '#block')),
    rodx(-1, 2, 18.5, 7.5), low(cubo((-2, 18, 7), (-1, 20, 9), '#iron')), low(cubo((13, 17.5, 6.5), (15, 20.5, 9.5), '#block')), low(cubo((7.5, 21, 7.5), (8.5, 22, 8.5), '#block', ('down',)))]
w(f'{A}/models/block/planetary_analyzer.json', {'parent': BLK, 'textures': AT, 'elements': desk})
w(f'{A}/models/block/planetary_analyzer_spin.json', {'parent': BLK, 'textures': AT, 'elements': antenna})
item_with('planetary_analyzer', {'parent': BLK, 'textures': AT, 'elements': desk}, antenna + [shaft_part(15, 16)])
state('planetary_analyzer', {'variants': {f'facing={f}': {'model': NS + 'block/planetary_analyzer', 'y': r} for f, r in ROT.items()}})
itemmodel('planet_report', I + 'item/paper'); itemmodel('condition_scanner', NS + 'item/planet_report')
