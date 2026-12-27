#!/usr/bin/env python3
"""Gera o que falta de blockstates, modelos, loot, tags, biomas e nomes a partir das fichas dos mundos.
Nunca sobrescreve blockstates e modelos que ja existem (sao da frente de texturas); o resto e refeito."""
import json, os, re
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources")
A, D = os.path.join(R, "assets/spacecraft"), os.path.join(R, "data/spacecraft")
MUNDOS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/spacecraft/worlds.json")))
N = "spacecraft:"

def grava(p, o, so_falta=False):
    if so_falta and os.path.exists(p): return
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, "w"), ensure_ascii=False, indent=1)
def tex(n): return os.path.exists(f"{A}/textures/block/{n}.png")
def bs(id, o): grava(f"{A}/blockstates/{id}.json", o, True)
def mb(id, o): grava(f"{A}/models/block/{id}.json", o, True)
def mi(id, parent): grava(f"{A}/models/item/{id}.json", {"parent": parent}, True)

def face(id):
    if tex(id): return id
    for s in ("_side", "_top"):
        if tex(id + s): return id + s
    raise SystemExit("sem textura: " + id)

def cubo(id):
    vs = [id] + [f"{id}_{i}" for i in range(1, 6) if tex(f"{id}_{i}")]
    for v in vs:
        if tex(v): mb(v, {"parent": "block/cube_all", "textures": {"all": N + "block/" + v}})
        else: mb(v, {"parent": "block/cube_bottom_top", "textures": {k: N + "block/" + (f"{id}_{k}" if tex(f"{id}_{k}") else f"{id}_top") for k in ("top", "side", "bottom")}})
    bs(id, {"variants": {"": [{"model": N + "block/" + v} for v in vs] if len(vs) > 1 else {"model": N + "block/" + id}}})
    mi(id, N + "block/" + id)

def forma(id, base, tipo):
    t = N + "block/" + face(base)
    top = N + "block/" + (base + "_top" if tex(base + "_top") else face(base))
    tx = {"bottom": top, "top": top, "side": t}
    m = N + "block/" + id
    if tipo == "stairs":
        for s, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")): mb(id + s, {"parent": "block/" + p, "textures": tx})
        v = {}
        for f, r in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
            for h in ("bottom", "top"):
                for sh in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    y = r
                    if h == "bottom" and sh.endswith("left"): y = (r + 270) % 360
                    if h == "top" and sh.endswith("right"): y = (r + 90) % 360
                    e = {"model": m + ("" if sh == "straight" else "_" + sh.split("_")[0])}
                    if h == "top": e["x"] = 180
                    if y: e["y"] = y
                    if len(e) > 1: e["uvlock"] = True
                    v[f"facing={f},half={h},shape={sh}"] = e
        bs(id, {"variants": v}); mi(id, m)
    elif tipo == "slab":
        mb(id, {"parent": "block/slab", "textures": tx}); mb(id + "_top", {"parent": "block/slab_top", "textures": tx})
        bs(id, {"variants": {"type=bottom": {"model": m}, "type=top": {"model": m + "_top"}, "type=double": {"model": N + "block/" + base}}}); mi(id, m)
    else:
        for s, p in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
            mb(id + s, {"parent": "block/" + p, "textures": {"wall": t}})
        mp = [{"when": {"up": "true"}, "apply": {"model": m + "_post"}}]
        for h, s in (("low", "_side"), ("tall", "_side_tall")):
            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                mp.append({"when": {f: h}, "apply": {"model": m + s, "uvlock": True, **({"y": y} if y else {})}})
        bs(id, {"multipart": mp}); mi(id, m + "_inventory")

VIVO = {"condition": "minecraft:survives_explosion"}
SEDA = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
def loot(id, drop=None, slab=False):
    e = {"type": "minecraft:item", "name": N + id}
    if slab: e["functions"] = [{"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": N + id, "properties": {"type": "double"}}]}]
    if drop:
        d = {"type": "minecraft:item", "name": drop if ":" in drop else N + drop, "functions": [
            {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}
        e = {"type": "minecraft:alternatives", "children": [{**e, "conditions": [SEDA]}, d]}
    grava(f"{D}/loot_table/blocks/{id}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], **({} if drop else {"conditions": [VIVO]})}]})

NOMES_EN = {"stairs": "{} Stairs", "slab": "{} Slab", "wall": "{} Wall", "bricks": "{} Bricks", "polished": "Polished {}", "cut": "Cut {}", "chiseled": "Chiseled {}"}
NOMES_PT = {"stairs": "Escada de {}", "slab": "Laje de {}", "wall": "Muro de {}", "bricks": "Tijolos de {}", "polished": "{} (Polido)", "cut": "{} (Cortado)", "chiseled": "{} (Entalhado)"}
MINERIOS_PT = {"moon_ilmenite_ore": "Minério de Ilmenita Lunar", "helium3_regolith": "Regolito com Hélio-3", "moon_ice_ore": "Gelo na Rocha Lunar", "moon_iron_ore": "Minério de Ferro Lunar",
    "mars_iron_ore": "Minério de Ferro de Marte", "mars_cobalt_ore": "Minério de Cobalto de Marte", "perchlorate_crust": "Crosta de Perclorato", "mars_buried_ice": "Gelo Enterrado de Marte",
    "lunar_tear_ore": "Lágrima Lunar Presa no Gelo", "mars_opal_ore": "Minério de Opala de Marte"}
ITENS_PT = {"ilmenite": "Ilmenita", "helium3_dust": "Pó de Hélio-3", "lunar_ice": "Gelo Lunar", "lunar_tear": "Lágrima Lunar", "raw_cobalt": "Cobalto Bruto", "perchlorate": "Perclorato", "mars_opal": "Opala de Marte"}
def en(id): return id.replace("_", " ").title()

pt, eng = {}, {}
tags = {k: [] for k in ("mineable/pickaxe", "mineable/shovel", "needs_stone_tool", "needs_iron_tool", "needs_diamond_tool", "walls", "stairs", "slabs")}
for w in MUNDOS:
    f = json.load(open(f"{R}/spacecraft/worlds/{w}.json"))
    tipos = {b["id"]: b["kind"] for b in f["blocks"]}
    for b in f["blocks"]:
        id = b["id"]; ferramenta = "mineable/shovel" if b["kind"].startswith(("falling", "soft")) else "mineable/pickaxe"
        ids = [(id, None)] + [({"stairs": id + "_stairs", "slab": id + "_slab", "wall": id + "_wall", "bricks": id + "_bricks"}.get(x, f"{x}_{id}"), x) for x in b.get("family", []) if x in NOMES_EN]
        for i, x in ids:
            tags[ferramenta].append(N + i)
            loot(i, slab=x == "slab")
            pt["block." + N[:-1] + "." + i] = NOMES_PT[x].format(b["name"]) if x else b["name"]
            eng["block." + N[:-1] + "." + i] = NOMES_EN[x].format(en(id)) if x else en(id)
            if x in ("stairs", "slab", "wall"):
                tags[{"stairs": "stairs", "slab": "slabs", "wall": "walls"}[x]].append(N + i); forma(i, id, x)
            elif id == "mars_layered_rock":
                for n in range(4):
                    m = id + (f"_{n}" if n else ""); mb(m, {"parent": "block/cube_all", "textures": {"all": N + "block/" + m}})
                json.dump({"variants": {f"layer={n}": {"model": N + "block/" + id + (f"_{n}" if n else "")} for n in range(4)}}, open(f"{A}/blockstates/{id}.json", "w"), indent=1); mi(id, N + "block/" + id)
            else: cubo(i)
    ores = [o for o in f["ores"] if o["host"] in tipos]
    if w == "moon": ores.append({"block": "lunar_tear_ore", "drops": "lunar_tear", "host": "moon_rock", "tool": "diamond"})
    if w == "mars": ores.append({"block": "mars_opal_ore", "drops": "mars_opal", "host": "mars_sandstone", "tool": "iron"})
    for o in ores:
        id = o["block"]; cubo(id); loot(id, o["drops"])
        tags["mineable/shovel" if tipos.get(o["host"], "stone").startswith(("falling", "soft")) else "mineable/pickaxe"].append(N + id)
        t = o.get("tool", "stone")
        if f"needs_{t}_tool" in tags: tags[f"needs_{t}_tool"].append(N + id)
        pt["block.spacecraft." + id] = o.get("name") or MINERIOS_PT.get(id) or en(id); eng["block.spacecraft." + id] = en(id)
    for i in [o["drops"] for o in ores] + ([f["rare"]["item"]] if "rare" in f else []):
        if ":" in i: continue
        pt["item.spacecraft." + i] = ITENS_PT.get(i, en(i)); eng["item.spacecraft." + i] = en(i)
        grava(f"{A}/models/item/{i}.json", {"parent": "item/generated", "textures": {"layer0": f"{N}item/{i}"}}, True)
        if not os.path.exists(f"{A}/textures/item/{i}.png"): print("item sem textura:", i)
    cor = lambda h: int(h.lstrip("#"), 16)
    s = f.get("sky", {})
    for b in f["biomes"]:
        grava(f"{D}/worldgen/biome/{b['id']}.json", {"has_precipitation": False, "temperature": 0.5, "downfall": 0.0,
            "effects": {"sky_color": cor(s.get("top", "#000000")), "fog_color": cor(s.get("fog", "#000000")), "water_color": 4159204, "water_fog_color": 329011},
            "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
        pt["biome.spacecraft." + b["id"]] = b["name"]; eng["biome.spacecraft." + b["id"]] = en(b["id"])
for k, v in tags.items():
    if v: grava(f"{R}/data/minecraft/tags/block/{k}.json", {"values": sorted(set(v))})
pt["itemGroup.spacecraft.worlds"] = "SpaceCraft: Mundos"; eng["itemGroup.spacecraft.worlds"] = "SpaceCraft: Worlds"
for n, d in (("pt_br", pt), ("en_us", eng)):
    p = f"{A}/lang/{n}.json"; o = json.load(open(p)); o.update(d); grava(p, o)
