"""Junta recursos gerados aos do mod: juntar.py <pasta gerada> <src/main/resources do mod>
Etiquetas (tags) com o mesmo caminho sao unidas; o resto e copiado por cima. Rodar de novo nao duplica nada."""
import json, pathlib, shutil, sys

def main(src, dst):
    new = over = tags = 0
    for f in sorted(p for p in src.rglob('*') if p.is_file()):
        rel = f.relative_to(src); to = dst / rel
        to.parent.mkdir(parents=True, exist_ok=True)
        if to.exists() and 'tags' in rel.parts:
            a, b = json.loads(to.read_text()), json.loads(f.read_text())
            a['values'] += [v for v in b['values'] if v not in a['values']]
            to.write_text(json.dumps(a, indent=2)); tags += 1
        elif to.exists():
            if to.read_bytes() != f.read_bytes():
                if b'spacecraft_over' in f.read_bytes(): shutil.copyfile(f, to); over += 1; continue
                if rel.suffix == '.png' or 'item' in rel.parts and 'models' in rel.parts: continue  # o que o mod ja desenhou fica
                print('substitui', rel); shutil.copyfile(f, to); over += 1
        else: shutil.copyfile(f, to); new += 1
    print(f'{new} novos, {over} substituidos, {tags} etiquetas unidas')

main(pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]))
