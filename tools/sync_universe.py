"""Traz o gerador de sistemas da pasta do projeto: troca so o nome do pacote. Uso: python3 tools/sync_universe.py [pasta]"""
import glob, os, sys, json
G = sys.argv[1] if len(sys.argv) > 1 else "/mnt/project-files/universo/gerador"
R = os.path.join(os.path.dirname(__file__), "..", "src/main")
J, D = f"{R}/java/dev/spacecraft/universe", f"{R}/resources/spacecraft/generator"
os.makedirs(J, exist_ok=True); os.makedirs(D, exist_ok=True)
for f in glob.glob(f"{G}/java/spacecraft/universe/*.java"):
    if f.endswith("Test.java"): continue
    s = open(f, encoding="utf8").read().replace("package spacecraft.universe", "package dev.spacecraft.universe").replace("import spacecraft.universe", "import dev.spacecraft.universe")
    open(f"{J}/{os.path.basename(f)}", "w", encoding="utf8").write(s)
for f in glob.glob(f"{G}/*.json"):
    if os.path.basename(f) == "exemplos.json": continue
    json.dump(json.load(open(f, encoding="utf8")), open(f"{D}/{os.path.basename(f)}", "w", encoding="utf8"), ensure_ascii=False, separators=(",", ":"))

# fichas escritas a mao: as listas so crescem no fim, porque a ordem diz onde cada mundo fica nos mundos ja salvos
U = os.path.join(G, ".."); S = f"{R}/resources/spacecraft"
ler = lambda p: json.load(open(p, encoding="utf8"))
def grava(p, o): json.dump(o, open(p, "w", encoding="utf8"), ensure_ascii=False, indent=1)
ordem, velho, novo = ler(f"{S}/worlds.json"), ler(f"{S}/systems.json"), ler(f"{U}/sistemas.json")
por = {s["id"]: s for s in novo["systems"]}
sistemas = [por.pop(s["id"], s) for s in velho["systems"]]
for a, b in zip(velho["systems"], sistemas):   # dentro do sistema vale a mesma regra
    for k in ("worlds",): b[k] = [w for w in a[k] if w in b[k]] + [w for w in b[k] if w not in a[k]]
    b["scenery_bodies"] = [next((x for x in b["scenery_bodies"] if x["id"] == y["id"]), y) for y in a["scenery_bodies"]] + [x for x in b["scenery_bodies"] if x["id"] not in {y["id"] for y in a["scenery_bodies"]}]
grava(f"{S}/systems.json", {**novo, "systems": sistemas + list(por.values())})
fichas = {f[:-5] for f in os.listdir(f"{U}/mundos") if f.endswith(".json")} - {"earth"}
ordem += sorted(fichas - set(ordem)); grava(f"{S}/worlds.json", ordem)
for w in fichas: grava(f"{S}/worlds/{w}.json", ler(f"{U}/mundos/{w}.json"))
print(len(ordem), "mundos,", len(sistemas) + len(por), "sistemas")
