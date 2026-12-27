#!/usr/bin/env python3
"""Blocos dos mundos sorteados (gen_*): texturas cinza que o jogo pinta com a paleta de cada planeta, modelos com tintindex,
blockstates, loot, tags, biomas por tema e nomes. Textura e modelo que ja existem nao sao tocados (a frente de texturas manda neles)."""
import json, os, random
from PIL import Image
import gen_textures as T
from gen_textures import Tela, Tons, espalha, mancha, semente, RAIZ, TEX
N = "spacecraft:"; A = f"{RAIZ}/assets/spacecraft"; D = f"{RAIZ}/data/spacecraft"; G = f"{RAIZ}/spacecraft/generator"
base = json.load(open(f"{G}/texturas-base.json"))["textures"]; temas = json.load(open(f"{G}/temas.json")); raros = json.load(open(f"{G}/raros.json"))
def g(v): v = max(0, min(255, round(v))); return "#%02X%02X%02X" % (v, v, v)
def tons(m, c=1.0):
    m *= 255; return Tons([g(m), g(m - 17 * c), g(m + 15 * c), g(m - 34 * c), g(min(255, m + 28 * c))])
def grava(p, o, so_falta=False):
    if so_falta and os.path.exists(p): return
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), ensure_ascii=False, separators=(",", ":"))
VAZIO = (0, 0, 0, 0)
def vazia(): t = Tela("#000000"); t.p = [[VAZIO] * 16 for _ in range(16)]; return t
def salva(quadros, nome, tempo=4):
    f = f"{TEX}/block/{nome}.png"
    if os.path.exists(f): return
    im = Image.new("RGBA", (16, 16 * len(quadros)))
    im.putdata([c for t in quadros for l in t.p for c in l]); im.save(f)
    if len(quadros) > 1: json.dump({"animation": {"frametime": tempo}}, open(f + ".mcmeta", "w"))

FN = {"gen_sand": T.ondas, "gen_glass_sand": T.ondas, "gen_snow": T.flocos, "gen_salt_crust": T.flocos, "gen_gravel": T.granulada, "gen_metal_scree": T.granulada, "gen_mud": T.pedra, "gen_smooth_rock": T.pedra,
      "gen_porous_rock": T.bolhas, "gen_deep_rock": T.lascas, "gen_basalt": T.lascas, "gen_ice": T.gelo, "gen_deep_ice": T.gelo, "gen_metal_plate": T.metal, "gen_rust_metal": T.pedra, "gen_crystal_rock": T.pedra, "gen_glow_rock": T.pedra,
      "gen_coral_ground": T.bolhas, "gen_coral_block": T.bolhas, "gen_glass_rock": T.gelo, "gen_amber": T.gelo, "gen_gel": T.gelo, "gen_bone_top": T.pedra, "gen_column_top": T.pedra}
def aneis(k, r):
    t = Tela(k.m)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)); t.set(x, y, [k.l, k.m, k.d, k.m, k.l, k.d, k.m, k.dd][int(d) % 8] if r.random() > .06 else k.m)
    return t
def tronco(k, r):
    t = Tela(k.m)
    for x in range(16):
        c = r.choice((k.m, k.m, k.d, k.l)); y = r.randrange(16)
        for i in range(16):
            if i % 9 == 0: c = r.choice((k.m, k.d, k.l, k.m))
            t.set(x, y + i, c)
    for x, y in espalha(r, 5, 5): [t.set(x, y + i, k.dd) for i in range(r.randint(2, 4))]
    return t
def rachado(k, r):
    t = T.pedra(k, r, 8)
    for a, b in (((4, 0), (7, 6)), ((0, 11), (7, 6)), ((7, 6), (12, 9)), ((12, 9), (15, 11)), ((12, 9), (4, 15))):
        n = max(abs(b[0] - a[0]), abs(b[1] - a[1]))
        for i in range(n + 1):
            x, y = round(a[0] + (b[0] - a[0]) * i / n), round(a[1] + (b[1] - a[1]) * i / n); t.set(x, y, k.dd); t.set(x, y + 1, k.l)
    return t
def painel(k, r):
    t = Tela(k.m)
    for i in range(16): t.set(i, 0, k.ll); t.set(0, i, k.l); t.set(i, 15, k.dd); t.set(15, i, k.d); t.set(i, 8, k.d); t.set(i, 9, k.l)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13), (2, 6), (13, 6)): t.set(x, y, k.dd); t.set(x, y - 1, k.ll)
    for x, y in espalha(r, 4, 5): mancha(t, r, x, y, 3, k.d)
    return t
def favo(k, r):
    t = Tela(k.m)
    for y in range(16):
        for x in range(16):
            q = (x + (4 if (y // 4) % 2 else 0)) % 8
            if q == 0 or y % 4 == 0 and q in (1, 2, 3, 4, 5, 6, 7) and (y // 4 + x // 4) % 2: t.set(x, y, k.dd)
            elif q == 1: t.set(x, y, k.l)
    return t
def tijolo(k, r):
    t = T.pedra(k, r, 7)
    for y in range(16):
        for x in range(16):
            if y % 5 == 4: t.set(x, y, k.dd)
            elif (x + (4 if (y // 5) % 2 else 0)) % 8 == 7: t.set(x, y, k.d)
            elif y % 5 == 0: t.set(x, y, k.l)
    return t
def folha(k, r):
    t = Tela(k.d)
    for x, y in espalha(r, 22, 2.6):
        t.set(x, y, k.l); t.set(x + 1, y, k.m); t.set(x, y + 1, k.m); t.set(x + 1, y + 1, k.dd)
    for x, y in espalha(r, 15, 3): t.set(x, y, VAZIO); t.set(x + 1, y, VAZIO) if r.random() < .5 else None
    return t
def camadas(k, r): return T.faixas(k, r, [2, 2, 1, 2, 3, 2, 1, 1, 2, 2, 0, 1, 2, 3, 2, 1])
def chapeu(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 6, 5): mancha(t, r, x, y, 5, k.l, .5)
    for x, y in espalha(r, 6, 5): t.set(x, y, k.d)
    return t
def laminas(k, r):
    t = Tela(k.m)
    for x in range(16):
        for y in range(16): t.set(x, y, [k.l, k.m, k.dd][x % 3])
    return t
def liso(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 5, 5): t.linha([(x + i, y) for i in range(r.randint(2, 5))], k.l)
    for x, y in espalha(r, 5, 5): t.linha([(x + i, y) for i in range(r.randint(2, 4))], k.d)
    return t
def pele(k, r):
    t = Tela(k.m)
    for y in range(16):
        for x in (0, 5, 10): t.set(x, y, k.d); t.set(x + 1, y, k.l)
    return t
FN.update({"gen_bone_side": tronco, "gen_column_side": tronco, "gen_trunk_side": tronco, "gen_cap_stem": tronco, "gen_crystal_trunk": tronco, "gen_fulgurite": tronco, "gen_trunk_top": aneis, "gen_cracked_soil": rachado, "gen_hull_panel": painel,
    "gen_gear_side": painel, "gen_hex_comb": favo, "gen_wax": liso, "gen_ruin_brick": tijolo, "gen_ruin_glyph": tijolo, "gen_leaves": folha, "gen_vine": folha, "gen_glow_bulb": folha, "gen_layered_rock": camadas, "gen_glacier_layer": camadas,
    "gen_broad_cap": chapeu, "gen_cap_gills": laminas, "gen_balloon_skin": pele})

def planta(id, k, r):
    t = vazia()
    if id in ("gen_grass_tuft", "gen_tall_frond", "gen_kelp"):
        for i in range(9 if id == "gen_grass_tuft" else 7):
            x, h, d = r.randint(2, 13), r.randint(5, 11) if id == "gen_grass_tuft" else 16, r.choice((-1, 0, 1)); px = x
            for y in range(h):
                if y and y % 4 == 0: px += d
                if 0 <= px < 16: t.set(px, 15 - y, k.l if y > h * .7 else k.m if y > h * .35 else k.d)
                if id == "gen_tall_frond" and y % 3 == 1 and 0 < px < 15: t.set(px + r.choice((-1, 1)), 15 - y, k.d)
    elif id in ("gen_flower", "gen_ember_flower"):
        h = r.randint(7, 11)
        for y in range(h): t.set(7, 15 - y, k.d if y < 3 else k.m)
        t.set(6, 12, k.m); t.set(5, 11, k.l); t.set(8, 11, k.m); t.set(9, 10, k.l)
    elif id == "gen_coral_fan":
        for y in range(3, 16):
            w = min(7, (16 - y))
            for x in range(8 - w, 8 + w):
                if (x + y) % 3: t.set(x, y, k.l if y < 6 else k.m if (x - y) % 4 else k.d)
    else:
        for i in range(4):
            x, h = 3 + i * 3, r.randint(5, 12)
            for y in range(h):
                t.set(x, 15 - y, k.l); t.set(x + 1, 15 - y, k.m if y < h - 1 else k.ll)
                if y < h - 3: t.set(x + 2, 15 - y, k.dd)
    return t
def segundo(b, k, r):
    """Camada pintada com outra cor por cima da primeira."""
    id, t = b["id"], vazia()
    if id in ("gen_flower", "gen_ember_flower"):
        y0 = r.randint(3, 6)
        for a, c in (((0, 0), k.ll), ((-1, 0), k.m), ((1, 0), k.m), ((0, -1), k.l), ((0, 1), k.d), ((-2, 0), k.d), ((2, 0), k.d), ((-1, -1), k.l), ((1, -1), k.l), ((0, -2), k.m)): t.set(7 + a[0], y0 + a[1], c)
    elif id == "gen_moss_ground" or id == "gen_spore_carpet": return T.po(k, r)
    elif id == "gen_hull_panel":
        for x in range(1, 15): t.set(x, 11, k.m); t.set(x, 12, k.d)
    elif id == "gen_ruin_glyph":
        x, y = 5, 4
        for _ in range(12): t.set(x, y, k.l); x, y = min(11, max(4, x + r.choice((-1, 0, 1)))), min(12, max(3, y + r.choice((-1, 0, 1, 1))))
    elif b["shape"] == "cross_tall" or b["shape"] == "cross":
        for x, y in espalha(r, 4, 5): t.set(x, y, k.l)
    elif id == "gen_trunk_side":
        for x, y in espalha(r, 6, 4): mancha(t, r, x, y, r.randint(3, 6), k.m, .3)
    elif id in ("gen_glow_rock", "gen_crystal_rock"):
        for x, y in espalha(r, 4, 5):
            for i in range(r.randint(3, 6)): t.set(x, y, k.l if i % 2 else k.m); x += r.choice((0, 1)); y += r.choice((-1, 0, 1))
    else:
        for x, y in espalha(r, 5, 5): t.set(x, y, k.l); t.set(x + 1, y, k.m)
    return t
def lado(k, r, k2):
    t = vazia()
    for x in range(16):
        for y in range(r.randint(3, 5)): t.set(x, y, k2.m if y < 2 else k2.d)
    return t

def cubo(id, v, cam, forma, topo=None):
    """cam: quantas camadas tintadas. Cada camada e um cubo do mesmo tamanho com o seu tintindex."""
    f = ("down", "up", "north", "south", "west", "east"); tx = {"particle": f"{N}block/{v}"}; el = []
    for i in range(cam):
        s = "" if i == 0 else f"_s{i}"; faces = {}
        for q in f:
            nome = f"{v}{s}"
            if forma == "top_side" and i == 1: nome = f"{v}_s1" if q == "up" else None if q == "down" else f"{id}_side"
            if topo and q in ("up", "down"): nome = topo if i == 0 else None
            if nome is None: continue
            c = "t" + str(len(tx)); 
            for a, b in tx.items():
                if b == f"{N}block/{nome}" and a != "particle": c = a
            tx[c] = f"{N}block/{nome}"; faces[q] = {"texture": "#" + c, "tintindex": i, "cullface": q}
        el.append({"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces})
    m = {"parent": "block/block", "textures": tx, "elements": el}
    if forma == "translucent": m["render_type"] = "minecraft:translucent"
    elif cam > 1 or forma == "cutout": m["render_type"] = "minecraft:cutout"
    return m
def cruz(v, cam):
    el, tx = [], {"particle": f"{N}block/{v}"}
    for i in range(cam):
        tx[f"t{i}"] = f"{N}block/{v}" + ("" if i == 0 else f"_s{i}")
        q = {"uv": [0, 0, 16, 16], "texture": f"#t{i}", "tintindex": i}; giro = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
        el += [{"from": [.8, 0, 8], "to": [15.2, 16, 8], "rotation": giro, "shade": False, "faces": {"north": q, "south": q}}, {"from": [8, 0, .8], "to": [8, 16, 15.2], "rotation": giro, "shade": False, "faces": {"west": q, "east": q}}]
    return {"ambientocclusion": False, "textures": tx, "elements": el, "render_type": "minecraft:cutout"}

def nome_en(id): return id[4:].replace("_", " ").title()
PT = dict(dust="Pó", regolith="Regolito", sand="Areia", glass_sand="Areia de Vidro", gravel="Cascalho", metal_scree="Lascas de Metal", ash="Cinza", snow="Neve", salt_crust="Crosta de Sal", cracked_soil="Solo Rachado", mud="Lama", moss_ground="Solo com Musgo",
    spore_carpet="Tapete de Esporos", coral_ground="Chão de Coral", smooth_rock="Rocha Lisa", layered_rock="Rocha em Camadas", porous_rock="Rocha Porosa", deep_rock="Rocha Profunda", basalt="Basalto", column_side="Coluna de Rocha", column_top="Topo de Coluna", crystal_rock="Rocha com Cristal",
    glow_rock="Rocha em Brasa", glass_rock="Vidro Natural", fulgurite="Fulgurito", bone_side="Osso Gigante", bone_top="Osso Cortado", ice="Gelo", deep_ice="Gelo Profundo", glacier_layer="Gelo de Geleira", wax="Cera", hex_comb="Favo", gel="Gelatina", amber="Âmbar", metal_plate="Placa de Metal",
    rust_metal="Metal Enferrujado", gear_side="Engrenagem", hull_panel="Casco Antigo", ruin_brick="Tijolo de Ruína", ruin_glyph="Pedra com Inscrição", trunk_side="Tronco", trunk_top="Tronco Cortado", leaves="Folhagem", broad_cap="Chapéu de Cogumelo", cap_gills="Lamelas", cap_stem="Talo de Cogumelo",
    vine="Cipó", grass_tuft="Tufo", tall_frond="Fronde", flower="Flor", ember_flower="Flor de Brasa", coral_block="Coral", coral_fan="Leque de Coral", kelp="Alga", crystal_cluster="Cristais", crystal_trunk="Tronco de Cristal", balloon_skin="Pele de Balão", glow_bulb="Bulbo de Luz")
PT_MINERIO = dict(iron="Ferro", copper="Cobre", zinc="Zinco", gold="Ouro", coal="Carvão", lapis="Lápis-Lazúli", redstone="Redstone", diamond="Diamante", ilmenite="Ilmenita", bauxite="Bauxita", cobalt="Cobalto", nickel="Níquel", chromium="Cromo", tungsten="Tungstênio", platinum="Platina",
    iridium="Irídio", sulfur="Enxofre", salt="Sal", silica="Sílica", helium3="Hélio-3", deuterium="Deutério", nitrogen="Nitrogênio", antimatter="Antimatéria")
PT_FLUIDO = dict(water="Água", brine="Salmoura", glow_water="Água Luminosa", ink="Tinta", resin="Resina", honey="Mel", tar="Piche", quicksilver="Mercúrio Líquido", liquid_sand="Areia Líquida", molten_rock="Rocha Derretida")
pt, en, pa, pick, shovel, axe, hoe = {}, {}, {}, [], [], [], []
def loot(id, item=None):
    f = f"{D}/loot_table/blocks/{id}.json"
    grava(f, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item or N + id}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

for b in base:
    id, forma, s = b["id"], b["shape"], b["slots"]
    if forma in ("fluid", "overlay"): continue
    cam = len(s); vs = [id if v == 0 else f"{id}_{v}" for v in range(b["variants"])]
    for v, nome in enumerate(vs):
        r = semente(id, v); k = tons(s[0]["mean"], .75 if b["kind"] == "soft" else 1)
        if forma in ("cross", "cross_tall"): t = planta(id, k, r)
        else: t = FN.get(id, T.po)(k, r)
        if forma == "translucent":
            t = t.copia(); t.p = [[c[:3] + (205,) for c in l] for l in t.p]
        salva([t], nome)
        if cam > 1:
            k2 = tons(s[1]["mean"], .6)
            quadros = [segundo(b, tons(s[1]["mean"] - .05 * abs(i - b["frames"] / 2), .6), semente(id, v, "s")) for i in range(b["frames"])]
            salva(quadros, nome + "_s1", 5)
            if forma == "top_side" and v == 0: salva([lado(k, semente(id, "lado"), k2)], id + "_side")
        topo = {"gen_bone_side": "gen_bone_top", "gen_trunk_side": "gen_trunk_top", "gen_column_side": "gen_column_top"}.get(id)
        grava(f"{A}/models/block/{nome}.json", cruz(nome, cam) if forma in ("cross", "cross_tall") else cubo(id, nome, cam, forma, topo), True)
    giro = forma in ("cube", "top_side", "cutout", "cube_overlay") and b["kind"] in ("soft", "stone", "plant") and id not in ("gen_layered_rock", "gen_ruin_brick", "gen_ruin_glyph", "gen_hex_comb", "gen_cap_gills")
    grava(f"{A}/blockstates/{id}.json", {"variants": {"": [{"model": f"{N}block/{n}", **({"y": y} if y else {})} for n in vs for y in ((0, 90, 180, 270) if giro else (0,))]}}, True)
    grava(f"{A}/models/item/{id}.json", {"parent": "item/generated", "textures": {f"layer{i}": f"{N}block/{id}" + ("" if i == 0 else f"_s{i}") for i in range(cam)}} if forma in ("cross", "cross_tall") else {"parent": f"{N}block/{id}"}, True)
    loot(id); n = id[4:]
    pt[f"block.spacecraft.{id}"] = PT[n] + " Alienígena" if n in ("sand", "gravel", "snow", "ice", "mud", "basalt", "dust") else PT[n]; en[f"block.spacecraft.{id}"] = "Alien " + nome_en(id)
    (shovel if b["kind"] == "soft" else hoe if id == "gen_leaves" else axe if b["kind"] in ("wood", "plant") else pick).append(N + id)

# minerios: a rocha do planeta por baixo e o desenho do minerio na cor do material
for o in raros["common_ores"]:
    id = o["id"]; c = Tons([o["color"], T.mix(o["color"], "#000000", .22), T.mix(o["color"], "#FFFFFF", .35), T.mix(o["color"], "#000000", .42), T.mix(o["color"], "#FFFFFF", .65)])
    r = semente(id); t = vazia()
    if o["overlay"] == "gen_ore_vein":
        for x, y in espalha(r, 3, 7):
            for i in range(6): t.set(x, y, c.l if i % 3 == 0 else c.m); t.set(x, y + 1, c.dd); x += 1; y += r.choice((-1, 0, 0, 1))
    else:
        for x, y in espalha(r, 5, 5):
            for a, q, w in ((0, 0, c.ll), (1, 0, c.m), (0, 1, c.m), (1, 1, c.d), (2, 1, c.dd), (1, 2, c.dd)):
                if r.random() < .9: t.set(x + a, y + q, w)
    salva([t], id)
    f = ("down", "up", "north", "south", "west", "east")
    grava(f"{A}/models/block/{id}.json", {"parent": "block/block", "render_type": "minecraft:cutout", "textures": {"particle": N + "block/gen_layered_rock", "a": N + "block/gen_layered_rock", "b": N + "block/" + id},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {q: {"texture": "#a", "tintindex": 0, "cullface": q} for q in f}}, {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {q: {"texture": "#b", "cullface": q} for q in f}}]}, True)
    grava(f"{A}/blockstates/{id}.json", {"variants": {"": {"model": f"{N}block/{id}"}}}, True); grava(f"{A}/models/item/{id}.json", {"parent": f"{N}block/{id}"}, True)
    d = o["drops"] if ":" in o["drops"] else N + o["drops"]; loot(id, d); pick.append(N + id)
    q = id[4:-4]; pt[f"block.spacecraft.{id}"] = "Minério de " + PT_MINERIO.get(q, q.title()); en[f"block.spacecraft.{id}"] = q.title() + " Ore"
    if ":" not in o["drops"]:
        pt.setdefault("item.spacecraft." + o["drops"], PT_MINERIO.get(q, q.title()) + " Bruto"); en.setdefault("item.spacecraft." + o["drops"], o["drops"].replace("_", " ").title())
        grava(f"{A}/models/item/{o['drops']}.json", {"parent": "item/generated", "textures": {"layer0": f"{N}item/{o['drops']}"}}, True)
        if not os.path.exists(f"{TEX}/item/{o['drops']}.png"):
            t = Tela("#000000")
            for y in range(16):
                for x in range(16): z = T.BRUTO[y][x]; t.set(x, y, VAZIO if z == "." else {"a": c.ll, "b": c.m, "c": c.d, "d": c.dd}[z])
            t.salva(o["drops"], "item")

# mares: tira animada, cinza; a cor vem do mundo
for n, h, grosso in (("gen_fluid_still", 32, 0), ("gen_fluid_flow", 32, 0), ("gen_fluid_thick", 24, 1), ("gen_fluid_molten", 20, 1)):
    import math
    m = next(b for b in base if b["id"] == n)["slots"][0]["mean"] * 255; lado_ = 32 if n.endswith("flow") else 16; im = Image.new("RGBA", (lado_, lado_ * h)); px = im.load()
    for q in range(h):
        a = 2 * math.pi * q / h
        for y in range(lado_):
            for x in range(lado_):
                u, v = x * math.pi / 8, y * math.pi / 8
                w = math.sin(u + 1.7 * math.sin(v + a)) + math.sin(2 * v - a + math.sin(u)) * .8 + math.sin(u - 2 * v + a * 2) * (.25 if grosso else .5)
                if n.endswith("flow"): w = math.sin(v * 2 - a * 2 + math.sin(u * 2)) + math.sin(u * 3) * .5
                c = round(max(90, min(255, m + (round(w * 1.6) / 1.6) * (13 if grosso else 10) + (26 if w > 1.75 else 0)))); px[x, q * lado_ + y] = (c, c, c, 255 if grosso else 190)
    f = f"{TEX}/block/{n}.png"
    if not os.path.exists(f): im.save(f); json.dump({"animation": {"frametime": 5 if grosso else 2, "interpolate": bool(grosso)}}, open(f + ".mcmeta", "w"))
for x in temas["fluids"]:
    id = "gen_sea_" + x["id"]; tex = x["texture"]
    grava(f"{A}/models/block/{id}.json", {"textures": {"particle": f"{N}block/{tex}"}}); grava(f"{A}/blockstates/{id}.json", {"variants": {"": {"model": f"{N}block/{id}"}}})
    pt[f"block.spacecraft.{id}"] = pt[f"fluid_type.spacecraft.{id}"] = PT_FLUIDO[x["id"]]; en[f"block.spacecraft.{id}"] = en[f"fluid_type.spacecraft.{id}"] = nome_en("gen_" + x["id"])

for t in temas["themes"]:
    grava(f"{D}/worldgen/biome/gen_{t['id']}.json", {"has_precipitation": False, "temperature": .5, "downfall": 0, "effects": {"sky_color": 0, "fog_color": 0, "water_color": 4159204, "water_fog_color": 329011},
        "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
    pt["biome.spacecraft.gen_" + t["id"]] = t["name"]["pt"]; en["biome.spacecraft.gen_" + t["id"]] = t["name"]["en"]
json.dump(["gen_" + t["id"] for t in temas["themes"]], open(f"{RAIZ}/spacecraft/generated_biomes.json", "w"))
for k, v in (("mineable/pickaxe", pick), ("mineable/shovel", shovel), ("mineable/axe", axe), ("mineable/hoe", hoe)):
    f = f"{RAIZ}/data/minecraft/tags/block/{k}.json"; o = json.load(open(f)) if os.path.exists(f) else {"values": []}
    grava(f, {"values": sorted(set(o["values"]) | set(v))})
for n, d in (("pt_br", pt), ("en_us", en)):
    p = f"{A}/lang/{n}.json"; o = json.load(open(p)); [o.setdefault(a, b) if a.startswith("item.") else o.__setitem__(a, b) for a, b in d.items()]; grava(p, o)
print(len(pt), "nomes")
