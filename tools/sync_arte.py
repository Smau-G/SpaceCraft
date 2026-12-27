"""Traz a arte do estudio para o mod: so arquivos de bloco e item novos ou com desenho mudado. Uso: python3 tools/sync_arte.py"""
import filecmp, json, os, shutil
from PIL import Image
A, B = "entregas/texturas/estudio/art/resources/assets/spacecraft", "src/main/resources/assets/spacecraft"
PASTAS = ("blockstates", "models/block", "models/item", "textures/block", "textures/item", "textures/mob_effect")
# maquinas e naves tem dono proprio, que mexe nesses arquivos direto
FORA = ("zz_", "electric_furnace", "navigation_computer", "oxygen_generator", "ship_", "airlock_door", "machine_", "gas_pipe", "power_cable")
def igual(p, q):
    if filecmp.cmp(p, q, False): return True
    try:
        if not p.endswith(".png"): return json.load(open(p)) == json.load(open(q))
        a, b = Image.open(p).convert("RGBA"), Image.open(q).convert("RGBA")
        return a.size == b.size and a.tobytes() == b.tobytes()
    except Exception: return False
n = 0
for k in PASTAS:
    if not os.path.isdir(f"{A}/{k}"): continue
    os.makedirs(f"{B}/{k}", exist_ok=True)
    for f in os.listdir(f"{A}/{k}"):
        p, q = f"{A}/{k}/{f}", f"{B}/{k}/{f}"
        if f.startswith(FORA) or not os.path.isfile(p) or os.path.exists(q) and igual(p, q): continue
        shutil.copyfile(p, q); n += 1
print(n, "arquivos")
