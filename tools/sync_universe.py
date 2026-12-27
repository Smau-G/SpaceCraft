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
