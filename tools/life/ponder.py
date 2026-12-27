# Cenarios e traducoes dos tutoriais (Ponder). Lido de dentro do gen.py.
import gzip, re
def nbt_name(s): b = s.encode(); return struct.pack('>H', len(b)) + b
def nbt(v):
    """(tipo, bytes) para int, str, dict e lista de um tipo so."""
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): return 8, nbt_name(v)
    if isinstance(v, dict): return 10, b''.join(bytes([t]) + nbt_name(k) + p for k, x in v.items() for t, p in [nbt(x)]) + b'\0'
    items = [nbt(x) for x in v]
    return 9, bytes([items[0][0] if items else 0]) + struct.pack('>i', len(items)) + b''.join(p for _, p in items)
def stage(n, blocks, size=5, high=2):
    """blocks: {(x, y, z): 'id[prop=valor,...]'}. O chao xadrez e o mesmo dos tutoriais do Create."""
    full = {(x, 0, z): 'minecraft:white_concrete' if (x + z) % 2 else 'minecraft:snow_block' for x in range(size) for z in range(size)}
    full.update(blocks); pal = sorted(set(full.values()))
    def entry(b):
        i, _, pr = b.partition('[')
        return {'Name': rid(i), **({'Properties': dict(q.split('=') for q in pr[:-1].split(','))} if pr else {})}
    o = {'size': [size, max(high, 1 + max(y for _, y, _ in full)), size], 'entities': [], 'blocks': [{'pos': list(p), 'state': pal.index(b)} for p, b in full.items()], 'palette': [entry(b) for b in pal], 'DataVersion': 3955}
    path = f'{A}/ponder/{n}.nbt'; os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, 'wb').write(gzip.compress(b'\x0a\0\0' + nbt(o)[1], mtime=0))
def cable(k, **d): return f'{k}[' + ','.join(f'{s}={"true" if s in d else "false"}' for s in ('down', 'east', 'north', 'south', 'up', 'west')) + ']'
def mc(k, lit='false', f='north'): return f'{k}[charge=0,facing={f},lit={lit}]'
CM, SH = 'create:creative_motor[facing=%s]', 'create:shaft[axis=%s,waterlogged=false]'
stage('dynamo', {(4, 1, 2): CM % 'west', (3, 1, 2): SH % 'x', (2, 1, 2): 'dynamo[facing=east]', (1, 1, 2): cable('power_cable', east=1, west=1), (0, 1, 2): mc('battery_bank')})
stage('traction_motor', {(0, 1, 2): 'battery_bank[charge=4,facing=north,lit=false]', (1, 1, 2): cable('power_cable', east=1, west=1), (2, 1, 2): 'traction_motor[facing=east]', (3, 1, 2): SH % 'x', (4, 1, 2): 'create:encased_fan[facing=east]'})
stage('shaft_socket', {(2, 1, 2): mc('refinery'), (2, 1, 3): SH % 'z', (2, 1, 4): CM % 'north', (1, 1, 2): cable('power_cable', east=1, west=1), (0, 1, 2): 'battery_bank[charge=4,facing=north,lit=false]'})
room = {(x, y, z): 'hull_window' if z == 0 and 0 < x < 4 else 'hull_plating' for x in range(5) for y in range(1, 4) for z in range(5) if x in (0, 4) or z in (0, 4)}
for y, h in ((1, 'lower'), (2, 'upper')): room[0, y, 2] = f'airlock_door[facing=east,half={h},hinge=left,open=false,powered=false]'
stage('sealed_room', {**room, (2, 1, 2): mc('oxygen_distributor')}, high=5)
stage('oxygen_from_ice', {(4, 1, 2): mc('ice_melter'), (3, 1, 2): cable('gas_pipe', east=1, west=1), (2, 1, 2): mc('electrolyzer'), (1, 1, 2): cable('gas_pipe', east=1, west=1), (0, 1, 2): mc('fluid_tank'),
    **{(x, 1, 3): cable('power_cable', **{k: 1 for k in ('east', 'west') if not (k == 'west' and x == 0)}, **({'north': 1} if x in (4, 2) else {})) for x in range(5)}})
stage('trajectory_table', {(2, 1, 2): mc('trajectory_table')})
stage('vehicle_assembler', {(2, 1, 2): mc('vehicle_assembler'), (1, 1, 2): cable('power_cable', east=1, west=1), (0, 1, 2): 'battery_bank[charge=4,facing=north,lit=false]', (2, 1, 3): SH % 'z', (2, 1, 4): CM % 'north'}, high=4)

stage('instruments', {(3, 1, 1): 'barometer[facing=north]', (1, 1, 1): 'thermometer[facing=north]', (3, 1, 3): 'gravimeter[facing=north]', (1, 1, 3): 'radiometer[facing=north]'})
stage('planetary_analyzer', {(2, 1, 2): 'planetary_analyzer[facing=north]', (2, 1, 3): SH % 'z', (2, 1, 4): CM % 'north'}, high=4)

PONDER = {
 'Reading the conditions of a world': 'Lendo as condições de um mundo',
 'The Barometer shows the pressure. With no air, the needle stays down': 'O Barômetro mostra a pressão. Sem ar, o ponteiro fica parado embaixo',
 'The Thermometer follows day and night': 'O Termômetro acompanha o dia e a noite',
 'The Gravimeter and the Radiometer tell what your body will have to bear': 'O Gravímetro e o Radiômetro dizem o que o seu corpo vai ter que aguentar',
 "Engineer's Goggles show the exact value, and a Comparator reads the needle": 'Os Óculos de Engenheiro mostram o valor exato, e um Comparador lê o ponteiro',
 'Studying a whole world': 'Estudando um mundo inteiro',
 'The Planetary Analyzer studies the world it stands on': 'O Analisador Planetário estuda o mundo em que está',
 'It runs on Rotational Force. The faster it spins, the sooner it is done': 'Ele funciona com Força Rotacional. Quanto mais rápido gira, mais cedo termina',
 'First it finds the gases, then the minerals, and at last what life there is like': 'Primeiro ele acha os gases, depois os minerais e, por fim, como é a vida ali',
 'Give it Paper to get a report you can read anywhere': 'Dê Papel a ele para receber um relatório que dá para ler em qualquer lugar',
 'Turning rotation into power': 'Transformando rotação em energia',
 'The Dynamo turns Rotational Force into electric power': 'O Dínamo transforma Força Rotacional em energia elétrica',
 'Cables carry it to batteries and machines': 'Os cabos levam a energia até baterias e máquinas',
 'The faster it spins, the more power it makes and the more stress it takes': 'Quanto mais rápido gira, mais energia gera e mais esforço pede',
 "Engineer's Goggles show how much it is making": 'Os Óculos de Engenheiro mostram quanto ele está gerando',
 'Running Create machines on power': 'Movendo máquinas do Create com energia',
 'There is no wind or running water in space. The Traction Motor spins on electric power instead': 'No espaço não há vento nem água corrente. O Motor de Tração gira com energia elétrica',
 'Set the speed on any of its sides': 'Escolha a velocidade em qualquer lado dele',
 'It uses more power than a Dynamo gives back for the same speed': 'Ele gasta mais energia do que um Dínamo devolve na mesma velocidade',
 'Machines driven by a shaft': 'Máquinas movidas por eixo',
 'Some machines have a shaft opening on the back': 'Algumas máquinas têm uma entrada de eixo atrás',
 'Connect a shaft and they run on Rotational Force, with no cables at all': 'Ligue um eixo e elas funcionam com Força Rotacional, sem nenhum cabo',
 'At 128 RPM or more, machines that follow recipes work twice as fast': 'A partir de 128 RPM, as máquinas que seguem receitas trabalham em dobro',
 'Electric power works too. Use whichever you have': 'Energia elétrica também serve. Use a que tiver',
 'Keeping air in a base': 'Como segurar o ar em uma base',
 'The Oxygen Distributor needs oxygen, power and a sealed room around it': 'O Distribuidor de Oxigênio precisa de oxigênio, energia e uma sala fechada em volta',
 'Close walls, floor and ceiling, and the air fills the whole room. The helmet can come off': 'Feche paredes, chão e teto, e o ar enche a sala toda. Já dá para tirar o capacete',
 'Airlock Doors keep the air in, even while open': 'A Porta de Escotilha segura o ar mesmo aberta',
 'A single hole lets all the air out. The stream of air shows where it is': 'Um único furo deixa todo o ar sair. O jato de ar mostra onde ele está',
 'A Seal Patch used nearby closes it': 'Um Remendo de Vedação usado por perto fecha o furo',
 'Making oxygen from ice': 'Oxigênio a partir do gelo',
 'The Ice Melter turns any ice into water, even the ice found on other worlds': 'O Derretedor transforma qualquer gelo em água, até o de outros mundos',
 'The Electrolyzer splits water into oxygen and hydrogen': 'O Eletrolisador separa a água em oxigênio e hidrogênio',
 'Pipes carry the oxygen to tanks, distributors and suit stations': 'Os canos levam o oxigênio até tanques, distribuidores e estações de traje',
 'Keep the hydrogen. It is where rocket fuel begins': 'Guarde o hidrogênio. É dele que nasce o combustível de foguete',
 'Planning a trip': 'Planejando uma viagem',
 'The Trajectory Table plots a route between worlds': 'A Mesa de Trajetória traça uma rota entre mundos',
 'It reads a ship parked nearby, or a ship placed in its slot': 'Ela lê a nave parada por perto, ou a que você puser no espaço dela',
 'Pick a destination, one way or round trip, and it recommends how much fuel to load': 'Escolha o destino, só ida ou ida e volta, e ela recomenda quanto combustível levar',
 'Far from home there may be nowhere to refuel': 'Longe de casa pode não haver onde abastecer',
 'Building ships in stages': 'Montando naves por etapas',
 'Ships, probes and satellites are built here, one stage at a time': 'Naves, sondas e satélites são montados aqui, uma etapa por vez',
 'Each stage asks for its own parts. The ship takes shape above as they go in': 'Cada etapa pede as próprias peças. A nave vai tomando forma em cima',
 'It needs a lot of power, from cables, from a shaft on the back, or both': 'Gasta muita energia, dos cabos, de um eixo atrás ou dos dois'}
_dir = os.path.dirname(os.path.abspath(__file__))
_java = _dir + '/../../src/main/java/dev/spacecraft/life/ponder/LifePonder.java'
_txt = open(_java, encoding='utf-8').read()
for sc in re.split(r'(?=s\.title\()', _txt)[1:]:
    i, head = re.match(r's\.title\("(\w+)", "([^"]+)"\)', sc).groups()
    name(f'spacecraft.ponder.{i}.header', PONDER[head], head)
    for k, t in enumerate(re.findall(r'say\(s, \d+, .*, "([^"]+)"\);', sc), 1): name(f'spacecraft.ponder.{i}.text_{k}', PONDER[t], t)
name('spacecraft.ponder.tag.space_life', 'Vida no Espaço', 'Living in Space'); name('spacecraft.ponder.tag.space_life.description', 'Ar, energia e naves longe de casa', 'Air, power and ships far from home')
