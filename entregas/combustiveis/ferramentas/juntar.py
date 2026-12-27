"""python3 juntar.py <pasta do projeto>: copia codigo e recursos, junta a etiqueta da picareta e faz as duas ligacoes no codigo. Pode rodar mais de uma vez."""
import json, os, shutil, sys
aqui = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
p = os.path.abspath(sys.argv[1]); j = p + '/src/main/java/dev/spacecraft/'; r = p + '/src/main/resources/'
shutil.copytree(aqui + '/java/dev/spacecraft/fuel', j + 'fuel', dirs_exist_ok=True)
shutil.copytree(aqui + '/recursos', r, dirs_exist_ok=True)
t = r + 'data/minecraft/tags/block/mineable/pickaxe.json'
d = json.load(open(t)) if os.path.exists(t) else {'values': []}
for i in json.load(open(r + 'spacecraft/fuel_machines.json')):
    if 'spacecraft:' + i not in d['values']: d['values'].append('spacecraft:' + i)
os.makedirs(os.path.dirname(t), exist_ok=True); json.dump(d, open(t, 'w'), indent=1)
def troca(f, pares):
    s = open(j + f).read()
    for a, b in pares:
        if b in s: continue
        if a not in s: print('AVISO: nao achei em', f, ':', a.strip()); continue
        s = s.replace(a, b, 1)
    open(j + f, 'w').write(s)
L = 'dev.spacecraft.life.Life.init(bus);'
troca('SpaceCraft.java', [(L, L + '\n        dev.spacecraft.fuel.FuelContent.init(bus);')])
troca('life/client/LifeClient.java', [('ResourceLocation.withDefaultNamespace("block/water_still")', 'SpaceCraft.id("block/fluid/" + n + "_still")'),
    ('ResourceLocation.withDefaultNamespace("block/water_flow")', 'SpaceCraft.id("block/fluid/" + n + "_flow")'),
    ('return LifeContent.FLUID_COLORS.get(n);', 'return 0xFFFFFFFF;')])
troca('client/dev/Film.java', [('    static void start(String', '    public static void start(String'), ('    static void stop()', '    public static void stop()')])
print('pronto')
