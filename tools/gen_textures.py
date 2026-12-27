#!/usr/bin/env python3
"""Desenha as texturas provisorias 16x16 dos blocos e itens a partir das cores de cada ficha de mundo.
Uso: tools/gen_textures.py [--so-faltantes]   (com a opcao, nao mexe em textura que ja existe)"""
import json, os, random, sys
from PIL import Image
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources")
TEX = os.path.join(RAIZ, "assets/spacecraft/textures")
SO_FALTANTES = "--so-faltantes" in sys.argv
MUNDOS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/spacecraft/worlds.json")))

def rgb(h):
    if not isinstance(h, str): return tuple(h)
    h = h.lstrip("#"); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def lum(c): return c[0] * .3 + c[1] * .59 + c[2] * .11
def mix(a, b, t): a, b = rgb(a), rgb(b); return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))

class Tela:
    """16x16 que da a volta nas bordas, para o desenho emendar sozinho."""
    def __init__(s, base): s.p = [[tuple(rgb(base)) + (255,) for _ in range(16)] for _ in range(16)]
    def set(s, x, y, c):
        c = rgb(c); s.p[y % 16][x % 16] = c if len(c) == 4 else c + (255,)
    def get(s, x, y): return s.p[y % 16][x % 16]
    def linha(s, pts, c):
        for x, y in pts: s.set(x, y, c)
    def copia(s): t = Tela("#000000"); t.p = [l[:] for l in s.p]; return t
    def salva(s, nome, pasta="block"):
        f = os.path.join(TEX, pasta, nome + ".png")
        if SO_FALTANTES and os.path.exists(f): return
        os.makedirs(os.path.dirname(f), exist_ok=True)
        im = Image.new("RGBA", (16, 16)); im.putdata([c for l in s.p for c in l]); im.save(f)

class Tons:
    """Do escuro ao claro, mais a cor principal."""
    def __init__(s, cores):
        s.m = rgb(cores[0]); o = sorted((rgb(c) for c in cores), key=lum); s.o = o
        s.esc, s.cla = o[0], o[-1]
        abaixo = [c for c in o if lum(c) < lum(s.m)]; acima = [c for c in o if lum(c) > lum(s.m)]
        s.d = abaixo[-1] if abaixo else mix(s.m, "#000000", .12)
        s.dd = abaixo[0] if len(abaixo) > 1 else mix(s.d, "#000000", .14)
        s.l = acima[0] if acima else mix(s.m, "#FFFFFF", .14)
        s.ll = acima[-1] if len(acima) > 1 else mix(s.l, "#FFFFFF", .12)

def mancha(t, r, x, y, n, c, achat=.5):
    """Mancha organica deitada, como as da pedra do jogo."""
    pts = {(x, y)}
    while len(pts) < n:
        a, b = r.choice(sorted(pts))
        pts.add((a + r.choice((-1, 1)), b) if r.random() > achat * .5 else (a, b + r.choice((-1, 1))))
    for a, b in pts: t.set(a, b, c)
    return pts

def espalha(r, n, dist):
    """Pontos com distancia minima, contando a volta."""
    pts = []; tent = 0
    while len(pts) < n and tent < 900:
        tent += 1; x, y = r.randrange(16), r.randrange(16)
        if all(min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2 >= dist * dist for a, b in pts): pts.append((x, y))
    return pts

# ---- terrenos soltos
def po(k, r, extra=None):
    t = Tela(k.m)
    for x, y in espalha(r, 9, 4): mancha(t, r, x, y, r.randint(2, 5), k.l if r.random() < .5 else k.d, .35)
    for x, y in espalha(r, 12, 3): t.set(x, y, k.d)
    for x, y in espalha(r, 4, 6):          # pedrinha: luz em cima, sombra embaixo
        t.set(x, y, k.ll); t.set(x + 1, y + 1, k.dd)
        if r.random() < .4: t.set(x + 1, y, k.l); t.set(x, y + 1, k.dd)
    if extra: extra(t, r)
    return t
def ondas(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 8, 5):
        n = r.randint(3, 6)
        for i in range(n):
            yy = y - (i + 1) // 3
            t.set(x + i, yy, k.l if 0 < i < n - 1 else k.m); t.set(x + i, yy + 1, k.d)
    for x, y in espalha(r, 7, 4): t.set(x, y, k.d)
    for x, y in espalha(r, 3, 6): t.set(x, y, k.dd)
    for x, y in espalha(r, 3, 6): t.set(x, y, k.ll)
    return t
def cristais(k, r):
    ord_ = k.o
    t = po(Tons(["#6F7075", "#64656A", "#7D7E83", "#5A5B60"]), r)
    for x, y in espalha(r, 5, 6):
        for a, b, c in ((0, 0, "#D8EAF2"), (1, 0, "#B9D3E0"), (-1, 1, "#B9D3E0"), (0, 1, "#8FA3B3"), (1, 1, "#7B8E9E"), (0, -1, "#8FA3B3")):
            if r.random() < .85: t.set(x + a, y + b, c)
    return t
def flocos(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 8, 5):
        t.set(x, y, k.cla); t.set(x + 1, y, k.l); t.set(x, y + 1, k.l); t.set(x + 1, y + 1, k.d)
    for x, y in espalha(r, 9, 4): t.set(x, y, k.d)
    return t
def argila(k, r, v):
    """Placas: as rachaduras cruzam a borda sempre nos pixels 4 e 11, entao ligam entre blocos em qualquer giro."""
    m, d, dd, e = "#E4C39B", "#D6B28A", "#C49A72", "#9C7655"
    t = Tela(m)
    for x, y in espalha(r, 9, 4): mancha(t, r, x, y, r.randint(2, 5), d if r.random() < .6 else "#F0CFA8", .5)
    liga = [[((4, 0), (6, 6)), ((0, 11), (6, 6)), ((6, 6), (11, 9)), ((11, 9), (15, 4)), ((11, 9), (11, 15))],
            [((11, 0), (9, 5)), ((9, 5), (0, 4)), ((9, 5), (15, 11)), ((4, 15), (5, 10)), ((5, 10), (9, 5))],
            [((4, 0), (4, 5)), ((4, 5), (0, 4)), ((4, 5), (10, 10)), ((10, 10), (15, 11)), ((10, 10), (11, 15))],
            [((11, 0), (10, 7)), ((10, 7), (15, 4)), ((10, 7), (4, 9)), ((4, 9), (0, 11)), ((4, 9), (4, 15))]][v]
    tr = set()
    for (x0, y0), (x1, y1) in liga:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            j = r.choice((0, 0, 0, 1, -1)) if 2 < i < n - 2 else 0
            tr.add((round(x0 + (x1 - x0) * i / n) + (j if abs(y1 - y0) > abs(x1 - x0) else 0), round(y0 + (y1 - y0) * i / n) + (j if abs(y1 - y0) <= abs(x1 - x0) else 0)))
    for x, y in tr:
        if (x, y + 1) not in tr and y < 15: t.set(x, y + 1, "#F4D9B6")
        if (x + 1, y) not in tr and x < 15 and r.random() < .5: t.set(x + 1, y, dd)
    for x, y in tr: t.set(x, y, e if r.random() < .75 else "#8A6648")
    return t

# ---- pedras
def pedra(k, r, n=11):
    t = Tela(k.m)
    for x, y in espalha(r, n, 4): mancha(t, r, x, y, r.randint(3, 8), r.choice((k.d, k.d, k.l)), .3)
    for x, y in espalha(r, 6, 5): t.linha([(x, y), (x + 1, y)], k.l)
    for x, y in espalha(r, 5, 5): t.linha([(x, y), (x + 1, y), (x + 2, y)][:r.randint(2, 3)], k.dd)
    return t
def impacto(k, r):
    t = pedra(k, r, 8)
    for x, y in espalha(r, 3, 7):
        g = r.random() < .5
        aro = [(1, 0), (2, 0), (0, 1), (0, 2)] if g else [(1, 0), (0, 1)]
        luz = [(3, 1), (3, 2), (1, 3), (2, 3)] if g else [(2, 1), (1, 2)]
        for a, b in ([(1, 1), (2, 1), (1, 2), (2, 2)] if g else [(1, 1)]): t.set(x + a, y + b, k.d)
        t.linha([(x + a, y + b) for a, b in aro], k.dd); t.linha([(x + a, y + b) for a, b in luz], k.ll)
    return t
def bolhas(k, r):
    t = Tela(k.m); furo = mix(k.esc, "#000000", .25)
    for x, y in espalha(r, 8, 4): mancha(t, r, x, y, r.randint(3, 7), r.choice((k.d, k.l)), .4)
    for x, y in espalha(r, 8, 4):
        t.set(x, y, furo); t.set(x, y + 1, k.cla)
        if r.random() < .35: t.set(x + 1, y, furo); t.set(x + 1, y + 1, k.l)
    return t
def rachada(k, r, po_="#B0603E"):
    t = pedra(k, r, 10)
    for x, y in espalha(r, 3, 7):
        px, py = x, y
        for i in range(r.randint(4, 6)):
            t.set(px, py, k.esc); t.set(px, py + 1, po_ if i % 2 == 0 else k.l)
            px += 1; py += r.choice((0, 0, 1, -1))
    return t
def faixas(k, r, linhas):
    """linhas: 16 indices de tom (0 escuro .. 3 claro), iguais em todas as variantes para as listras seguirem."""
    o = k.o; t = Tela(k.m)
    for y in range(16):
        for x in range(16): t.set(x, y, o[linhas[y]])
        for _ in range(2):
            x, n = r.randrange(16), r.randint(2, 5); viz = linhas[(y + r.choice((-1, 1))) % 16]
            for i in range(n): t.set(x + i, y, mix(o[linhas[y]], o[viz], .55))
    return t
def lascas(k, r):
    t = Tela(k.m)
    for y in range(0, 16, 3):
        x = r.randrange(5)
        while x < 16 + 4:
            n = r.randint(4, 7); c = r.choice((k.m, k.l, k.d))
            for i in range(n): t.set(x + i, y, k.l if c != k.d else k.m); t.set(x + i, y + 1, c); t.set(x + i, y + 2, k.dd if i else c)
            x += n
    return t
def losangos(k, r):
    t = pedra(k, r, 7)
    for i in range(16):
        t.set(i, i, k.dd); t.set(i, 15 - i, k.dd); t.set(i + 1, i, k.l); t.set(i + 1, 15 - i, k.l)
    return t
def granulada(k, r):
    t = pedra(k, r, 8)
    for x, y in espalha(r, 6, 5): t.set(x, y, k.ll); t.set(x + 1, y, k.l); t.set(x, y + 1, k.l); t.set(x + 1, y + 1, k.dd)
    return t
def metal(k, r):
    t = Tela(k.m)
    for s in range(0, 32, 5):
        c = r.choice((k.l, k.ll, k.d))
        for i in range(16):
            if (i + s) % 11 < 8: t.set(s + i, i, c)
    for s in range(2, 32, 7):
        for i in range(16):
            if (i * 3 + s) % 13 < 7: t.set(s - i, i, k.d)
    return t
def gelo(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 6, 5): mancha(t, r, x, y, r.randint(4, 9), k.d if r.random() < .5 else k.l, .3)
    for x, y in espalha(r, 3, 7):
        for i in range(r.randint(3, 6)): t.set(x + i, y - i, k.ll)
    for x, y in espalha(r, 3, 6): t.set(x, y, k.dd); t.set(x + 1, y, k.dd)
    return t
def neve_carbonica(k, r):
    t = Tela("#F1E9ED")
    for x, y in espalha(r, 8, 4): mancha(t, r, x, y, r.randint(4, 8), "#FFFFFF" if r.random() < .6 else "#E6D8DE", .3)
    for x, y in espalha(r, 5, 5): t.linha([(x + i, y) for i in range(r.randint(2, 4))], "#D8C2CC")
    for x, y in espalha(r, 4, 6): t.set(x, y, "#FFFFFF"); t.set(x + 1, y + 1, "#D8C2CC")
    return t
def brasa(k, r):
    t = pedra(Tons(["#3D1E10", "#2A1710", "#4A2614", "#22120C"]), r, 9)
    for x, y in espalha(r, 3, 6):
        px, py = x, y
        for i in range(r.randint(5, 8)):
            t.set(px, py, "#FFB03A" if i % 3 == 1 else "#E8701A")
            if r.random() < .5: t.set(px, py + 1, "#8A3A14")
            px += r.choice((1, 1, 0)); py += r.choice((0, 1, -1))
    return t
def vidro(k, r):
    t = Tela("#000000")
    for y in range(16):
        for x in range(16): t.set(x, y, (232, 150, 74, 96))
    for i in range(16):
        for x, y in ((i, 0), (0, i)): t.set(x, y, (242, 180, 105, 255))
        for x, y in ((i, 15), (15, i)): t.set(x, y, (196, 106, 42, 255))
    for x, y in ((4, 4), (10, 3), (7, 9), (12, 11), (3, 11)):
        for a, b, c in ((1, 0, "#F2B469"), (0, 1, "#F2B469"), (1, 1, "#E08A3C"), (2, 1, "#C46A2A"), (1, 2, "#C46A2A")): t.set(x - 1 + a, y - 1 + b, c)
        t.set(x - 1, y - 1, "#FFE2B4") if r.random() < .6 else None
    return t

# ---- familia
def tijolos(k, r):
    t = Tela(k.m)
    for y in range(16):
        f, dy = y // 4, y % 4
        for x in range(16):
            dx = (x + (4 if f % 2 else 0)) % 8
            c = k.dd if dy == 3 or dx == 7 else k.l if dy == 0 else k.d if dy == 2 and dx > 4 else k.m
            t.set(x, y, c)
    for x, y in espalha(r, 8, 4):
        if t.get(x, y)[:3] == k.m: t.set(x, y, k.d)
    return t
def polida(k, r):
    t = Tela(k.m)
    for x, y in espalha(r, 7, 4): mancha(t, r, x, y, r.randint(2, 5), k.d if r.random() < .5 else k.l, .3)
    for i in range(16): t.set(i, 0, k.ll); t.set(0, i, k.l); t.set(i, 15, k.dd); t.set(15, i, k.dd)
    t.set(0, 15, k.d); t.set(15, 0, k.d)
    return t
def cortada(k, r):
    t = Tela(k.m)
    for i in range(16): t.set(i, 0, k.l); t.set(i, 15, k.dd); t.set(i, 8, k.d)
    for x, y in espalha(r, 9, 4): t.set(x, y, k.d if r.random() < .6 else k.l)
    for i in range(1, 15): t.set(i, 1, k.l); t.set(i, 14, k.d)
    return t
def cinzelada(k, r):
    """Olho da tempestade: um planeta com anel gravado na pedra."""
    t = cortada(k, r)
    des = ["................", "................", "................", ".....dddd.......", "....dllmmd...d..", "...dllmmmmd.dl..", "...dlmmmmmddl...", "...dmmmmmddl....",
           "...dmmmddlmd....", "..ddmddllmmd....", ".dldddlmmmd.....", ".dlll..dddd.....", "..ddd...........", "................", "................", "................"]
    c = {"d": k.esc, "l": k.cla, "m": k.l}
    for y, l in enumerate(des):
        for x, q in enumerate(l):
            if q in c: t.set(x + 1, y, c[q])
    return t

# ---- minerios: pepitas com contorno escuro e brilho, sobre a pedra hospedeira
FORMAS = [["ab.", "bbc", ".cc"], ["ab", "bc"], [".ab", "bbc", "cc."], ["abb", "cc."], ["a", "b"], ["abbc"]]
def minerio(host, r, cores, formas=FORMAS, n=5, sombra=True):
    t = host.copia(); a, b, c = cores
    for x, y in espalha(r, n, 5.4):
        f = r.choice(formas)
        px = {(x + i, y + j): q for j, l in enumerate(f) for i, q in enumerate(l) if q != "."}
        if sombra:
            for (i, j) in px:
                for di, dj in ((1, 0), (0, 1), (1, 1)):
                    if (i + di, j + dj) not in px: t.set(i + di, j + dj, mix(t.get(i + di, j + dj)[:3], "#000000", .32))
        for (i, j), q in px.items(): t.set(i, j, {"a": a, "b": b, "c": c}[q])
    return t
def veios(host, r, cores):
    t = host.copia(); a, b, c = cores
    for x, y in espalha(r, 4, 6):
        for i in range(r.randint(4, 7)):
            t.set(x, y, a if i % 3 == 0 else b); t.set(x, y + 1, c)
            x += 1; y += r.choice((0, 0, 1, -1))
    return t
MINERIO = {
 "moon_ilmenite_ore": lambda h, r: minerio(h, r, ("#8A6FB8", "#1A1820", "#0E0D12"), [["bbbb", "cabc"], ["bab", "ccc"], ["bbb", "acb", ".cc"], ["abb", "bcc"]], 5),
 "helium3_regolith": lambda h, r: minerio(h, r, ("#FFFBD6", "#F4E9A0", "#C9B868"), [["ab", "bc"], ["a", "c"], [".a.", "abc", ".c."]], 6),
 "moon_ice_ore": lambda h, r: veios(h, r, ("#E4F6FF", "#8CC8EC", "#4E8CB8")),
 "moon_iron_ore": lambda h, r: minerio(h, r, ("#F0D8C4", "#D8AF93", "#A07C66")),
 "mars_iron_ore": lambda h, r: minerio(h, r, ("#F2B07A", "#E0702E", "#A8441A")),
 "mars_cobalt_ore": lambda h, r: minerio(h, r, ("#8CB4FF", "#2E62E8", "#173AA0")),
 "perchlorate_crust": lambda h, r: minerio(h, r, ("#FFFFFF", "#F2E9E0", "#D8C2AE"), [["abb.", ".bbc"], ["bab", "cbb", ".c."], [".ab", "bbb", "bc."], ["ab"]], 7, False),
 "mars_buried_ice": lambda h, r: minerio(h, r, ("#E6F2F6", "#B4CCD6", "#B08A78"), [[".abbb.", "bbabbc", ".cbbc."], ["abb", "bbc"]], 3),
 "venus_tungsten_ore": lambda h, r: minerio(h, r, ("#D8DEE6", "#8E98A6", "#4E5662"), [["a", "b", "b", "c"], ["ab", "bb", "bc"]], 6),
 "venus_sulfur_ore": lambda h, r: minerio(h, r, ("#FFF7A0", "#F0D23A", "#B08A18"), [["a..", "ba.", ".bc"], ["..a", ".b.", "c.."], ["a", "b", "c"]], 6),
 "europa_deuterium_ore": lambda h, r: minerio(h, r, ("#F0D8FF", "#B884F0", "#7A4EC0"), [["ab", "bc"], ["a"], [".b.", "bab", ".c."]], 6),
 "europa_salt_ore": lambda h, r: minerio(h, r, ("#FFEFF0", "#F0B8BC", "#C8888E"), [["ab", "bc"], ["aab", "bbc", "bcc"]], 5),
 "asteroid_nickel_ore": lambda h, r: minerio(h, r, ("#FFFBE0", "#D8D09A", "#9A9060")),
 "asteroid_platinum_ore": lambda h, r: minerio(h, r, ("#FFFFFF", "#DDEEF4", "#8FA8B4"), [["ab", "bc"], ["a", "b"]], 5),
 "asteroid_iridium_ore": lambda h, r: minerio(h, r, ("#E8C8F4", "#9AD8D0", "#7A78B0"), [["ab", "bc"], ["ab"]], 4),
 "asteroid_ice_ore": lambda h, r: minerio(h, r, ("#EAF6FA", "#A8C4CE", "#6E8892")),
 "lunar_tear_ore": None, "mars_opal_ore": lambda h, r: minerio(h, r, ("#F8F4F0", "#8AD8E8", "#F09A5C"), [["abc", "bab", ".ca"], ["acb", "ba."], ["ab", "ca"]], 5),
}
def lagrima(r):
    t = Tela("#8DB4FA")
    k = Tons(["#8DB4FA", "#7AA4F0", "#A6C6FF", "#6E96E4"])
    for x, y in espalha(r, 8, 4): mancha(t, r, x, y, r.randint(3, 7), r.choice((k.d, k.l)), .3)
    d = ["...a....", "...ab...", "..aab...", "..abbc..", ".aabbbc.", ".aawbbc.", ".abbbcc.", "..bbcc..", "...cc..."]
    for y, l in enumerate(d):
        for x, q in enumerate(l):
            if q != ".": t.set(x + 4, y + 3, {"a": "#F4FAFF", "b": "#D0E2F0", "c": "#9AB4CC", "w": "#FFFFFF"}[q])
    return t

GIRA, PEDRA = 4, 4
DESENHO = {  # id: (funcao(tons, rnd, variante), quantas variantes)
 "moon_regolith": (lambda k, r, v: po(k, r), 4),
 "moon_dark_regolith": (lambda k, r, v: po(k, r, (lambda t, r: t.set(r.randrange(16), r.randrange(16), "#A8B0BC")) if v == 3 else None), 4),
 "moon_frosted_regolith": (lambda k, r, v: cristais(k, r), 4),
 "moon_rock": (lambda k, r, v: impacto(k, r), 4), "moon_basalt": (lambda k, r, v: bolhas(k, r), 4), "lunar_glass": (lambda k, r, v: vidro(k, r), 1),
 "mars_sand": (lambda k, r, v: ondas(k, r), 4),
 "mars_sandstone": (lambda k, r, v: faixas(k, r, [3, 2, 2, 1, 2, 2, 3, 1, 1, 0, 1, 2, 2, 1, 1, 0]), 3),
 "mars_rock": (lambda k, r, v: rachada(k, r), 4),
 "mars_basalt": (lambda k, r, v: bolhas(k, r), 4), "mars_clay": (argila, 4), "mars_dry_ice": (lambda k, r, v: neve_carbonica(k, r), 4),
 "venus_rock": (lambda k, r, v: lascas(k, r), 3), "venus_cracked_rock": (lambda k, r, v: brasa(k, r), 3), "venus_tessera_rock": (lambda k, r, v: losangos(k, r), 1),
 "galena_frost": (lambda k, r, v: flocos(k, r), 4), "europa_ice": (lambda k, r, v: gelo(k, r), 4), "europa_deep_ice": (lambda k, r, v: gelo(k, r), 3),
 "europa_red_ice": (lambda k, r, v: gelo(k, r), 3), "europa_seabed": (lambda k, r, v: pedra(k, r), 3),
 "asteroid_rock": (lambda k, r, v: granulada(k, r), 3), "asteroid_carbon_rock": (lambda k, r, v: granulada(k, r), 3), "asteroid_metal": (lambda k, r, v: metal(k, r), 1),
}
# as quatro camadas do paredao, da ficha: ferrugem escura, laranja, creme e quase preta
CAMADAS = [(["#7A3420", "#6C2C1B", "#8B4029", "#5B2416"], [2, 2, 1, 2, 3, 2, 2, 1, 1, 2, 2, 3, 2, 1, 2, 0]),
           (["#A84E2C", "#964325", "#B95D38", "#843A20"], [3, 2, 2, 2, 1, 2, 3, 3, 2, 2, 1, 2, 2, 2, 1, 0]),
           (["#D8986A", "#C98A5C", "#E8AE80", "#B87848"], [3, 3, 2, 2, 2, 1, 2, 3, 2, 2, 2, 1, 2, 2, 1, 0]),
           (["#4A2018", "#3E1A14", "#5A2A1E", "#321410"], [2, 2, 2, 1, 2, 2, 3, 2, 2, 1, 1, 2, 2, 2, 1, 0])]

def nome(id, v): return id if v == 0 else f"{id}_{v}"
def semente(*a): return random.Random("/".join(map(str, a)))

# ---- itens: mapas de letras
ITENS = {
 "ilmenite": ({"a": "#B79BE0", "b": "#4A4458", "c": "#2A2632", "d": "#141218"}, ["................", "................", "................", ".......dd.......", "......dbad......", "....ddbbbad.....", "...dbabbbbcd....", "..dbbbabbccd....", "..dbbbbacccdd...", "..dcbbbbccbbad..", "...dcccccbbbbcd.", "....ddcccbabccd.", "......ddcccccd..", "........ddddd...", "................", "................"]),
 "helium3_dust": ({"a": "#FFFFF0", "b": "#F8EEB0", "c": "#D8C878", "d": "#8A7A40", "e": "#606167"}, ["................", "................", "................", "................", "........a.......", ".....a..........", "..........b.....", ".......bb.......", "......baab......", ".....bbabbc.....", "....ebbbabbcd...", "...ebabbbbccbd..", "..debbbcbabbccd.", "..ddecccbccccdd.", "....dddddddddd..", "................"]),
 "lunar_ice": ({"a": "#FFFFFF", "b": "#C8E8F8", "c": "#8CC8EC", "d": "#4E8CB8", "e": "#2E5A80"}, ["................", "................", "........ee......", ".......ebce.....", "......ebacde....", "..ee..ebbcde....", ".ebce.ebaccde...", ".ebbceebbccde...", "..ebacebbccdeee.", "..ebbcbbaccdebce", "...ebbabbccdbbde", "...ecbbbccddbcde", "....ecccccddcde.", ".....eedddddee..", ".......eeeee....", "................"]),
 "raw_cobalt": ({"a": "#A8C8FF", "b": "#4A7EF4", "c": "#2852D0", "d": "#142E80", "e": "#7A3420"}, ["................", "................", "................", ".....dddd.......", "....dbbacd......", "...dbabbbcdd....", "...dbbbbccbad...", "..ddcbbccbbbcd..", ".dbadcccbbabcd..", ".dbbbdeccbbccd..", ".dcbbbceecccd...", "..dcccccdddd....", "...dddcd........", "......d.........", "................", "................"]),
 "perchlorate": ({"a": "#FFFFFF", "b": "#F2E9E0", "c": "#D8C2AE", "d": "#A88870"}, ["................", "................", "................", "................", "......dd........", "....ddabd.......", "...dabbacd.dd...", "...dbabbccdabd..", "....dccbbdabbcd.", "..dd.dddcdbbacd.", ".dabd...ddcccd..", ".dbbcdd...ddd...", "..dccabd........", "...ddccd........", ".....dd.........", "................"]),
 "lunar_tear": ({"a": "#FFFFFF", "b": "#DCEAF4", "c": "#A8C0D4", "d": "#6E88A0", "e": "#46586C"}, ["................", ".......e........", ".......ee.......", "......ebe.......", "......ebce......", ".....eabce......", ".....eabbce.....", "....eabbbcde....", "...eabbabbcde...", "...eabaaabcde...", "...ebbbabbcde...", "...ecbbbbccde...", "....eccccdde....", ".....eedde......", ".......ee.......", "................"]),
 "mars_opal": ({"a": "#FFFFFF", "b": "#F4EEE8", "c": "#8AD8E8", "d": "#F09A5C", "e": "#8AE0A0", "f": "#B8A8A0", "g": "#6E5A54"}, ["................", "................", "................", ".....gggggg.....", "...ggbbacbbgg...", "..gbabcbbedbbg..", "..gbbcccbbdbbfg.", ".gbabbcbbbbebbfg", ".gbdbbbbabbeebfg", ".gbddbebbbcbbffg", "..gbbbeebccbffg.", "..gfbbbbbbbffg..", "...ggfffffffgg..", ".....gggggg.....", "................", "................"]),
 "raw_tungsten": ({"a": "#E8EEF4", "b": "#98A2B0", "c": "#5E6876", "d": "#343A46"}, None), "sulfur": ({"a": "#FFF9B8", "b": "#F0D23A", "c": "#C09A1C", "d": "#7A5C10"}, None),
 "deuterium_ice": ({"a": "#F4E4FF", "b": "#C094F4", "c": "#8458C8", "d": "#4E2E88"}, None), "sodium_salt": ({"a": "#FFF6F6", "b": "#F4C8CC", "c": "#CC9298", "d": "#8C5A60"}, None),
 "raw_nickel": ({"a": "#FFFCE4", "b": "#DCD4A0", "c": "#A49A68", "d": "#645C38"}, None), "raw_platinum": ({"a": "#FFFFFF", "b": "#DCECF2", "c": "#96AEBA", "d": "#566A76"}, None),
 "raw_iridium": ({"a": "#F4DCFC", "b": "#A4DCD6", "c": "#807EB8", "d": "#46427A"}, None),
 "phosphine_pearl": ({"a": "#FFFFFF", "b": "#C8F4B0", "c": "#8CD07C", "d": "#4E8848"}, "perola"), "abyssal_pearl": ({"a": "#E8F0FF", "b": "#3A5AB0", "c": "#1C2C6C", "d": "#0C1438"}, "perola"),
 "pallasite_gem": ({"a": "#F0FFC0", "b": "#A8D850", "c": "#8C8880", "d": "#4A4640"}, None),
}
BRUTO = ["................", "................", "................", ".....dddd.......", "....dbbacd......", "...dbabbbcdd....", "...dbbbbccbad...", "..ddcbbccbbbcd..", ".dbadcccbbabcd..", ".dbbbdcccbbccd..", ".dcbbbccccccd...", "..dcccccdddd....", "...dddcd........", "......d.........", "................", "................"]
PEROLA = ["................", "................", "................", "......dddd......", "....ddbbbcdd....", "....dbbbbbcd....", "...dbaabbbccd...", "...dbabbbbccd...", "...dbbbbbcccd...", "...dbbbbccccd...", "....dbbccccd....", "....ddccccdd....", "......dddd......", "................", "................", "................"]

# ---- mundos sem desenho proprio: o tipo do bloco escolhe o traco, o nome escolhe entre os que servem
def generico(b):
    por = {"soft": po, "falling_soft": po, "falling": ondas, "ice": gelo, "glass": vidro, "metal": metal, "grass": po, "leaves": po, "cloud": flocos, "crystal": cristais,
           "wood": lambda k, r: faixas(k, r, [2, 1, 2, 2, 1, 0, 2, 2, 1, 2, 3, 1, 0, 2, 1, 1])}
    fn = por.get(b["kind"]) or (brasa if b.get("light", 0) >= 3 else [pedra, lascas, impacto, bolhas, granulada][semente("gen", b["id"]).randrange(5)])
    return (lambda k, r, v: fn(k, r)), 1 if b["kind"] in ("glass", "metal") else 3
CORES_MINERIO = [("ice", ("#EAF6FA", "#A8C4CE", "#6E8892")), ("iron", ("#F0D8C4", "#D8A888", "#9A6A50")), ("gold", ("#FFF6A8", "#F8D038", "#B8861C")), ("copper", ("#FFC09A", "#E07A50", "#4FAB90")),
    ("sulfur", ("#FFF7A0", "#F0D23A", "#B08A18")), ("nickel", ("#FFFBE0", "#D8D09A", "#9A9060")), ("titan", ("#E8EEF4", "#AEB8C6", "#6C7686")), ("diamond", ("#E8FFFD", "#6CEAE0", "#2AA8A0")), ("zinc", ("#E6F4EC", "#A8C8B8", "#6E9484")),
    ("cobalt", ("#A8C8FF", "#4A7EF4", "#2852D0")), ("urani", ("#E8FFA0", "#8CE04A", "#4E9A28")), ("ionite", ("#F0D8FF", "#B884F0", "#7A4EC0")), ("carbon", ("#5A5E66", "#34373E", "#1C1E24")), ("salt", ("#FFEFF0", "#F0B8BC", "#C8888E"))]
def cores_minerio(nome, solta):
    c = next((c for n, c in CORES_MINERIO if n in nome), None)
    if c: return c
    import colorsys
    q = semente("cor", solta).random()
    return tuple("#%02X%02X%02X" % tuple(round(x * 255) for x in colorsys.hsv_to_rgb(q, s, v)) for s, v in ((.2, 1), (.6, .92), (.75, .6)))
def minerio_generico(o): return lambda h, r: minerio(h, r, cores_minerio(o["block"], o["drops"]))

def main():
    fichas = [json.load(open(os.path.join(RAIZ, "spacecraft/worlds", m + ".json"))) for m in MUNDOS]
    base, blocos = {}, {}
    for f in fichas:
        for b in f["blocks"]:
            id, k = b["id"], Tons(b["colors"]); blocos[id] = b
            if id == "mars_layered_rock":
                for i, (cores, linhas) in enumerate(CAMADAS):
                    for v in range(3): faixas(Tons(cores), semente(id, i, v), linhas).salva(f"{id}_{i}" + (f"_{v}" if v else ""))
                faixas(Tons(CAMADAS[1][0]), semente(id), CAMADAS[1][1]).salva(id)
                continue
            fn, n = DESENHO.get(id) or generico(b)
            for v in range(n):
                t = fn(k, semente(id, v), v); t.salva(nome(id, v))
                if v == 0: base[id] = t
            r = semente(id, "fam"); fam = b.get("family", [])
            if id == "mars_sandstone": pedra(k, r, 9).salva(id + "_top")
            if "bricks" in fam: tijolos(k, r).salva(id + "_bricks")
            if "polished" in fam: polida(k, r).salva("polished_" + id)
            if "cut" in fam: cortada(k, r).salva("cut_" + id)
            if "chiseled" in fam: cinzelada(k, r).salva("chiseled_" + id)
        for o in f["ores"]:
            for v in range(2): (MINERIO.get(o["block"]) or minerio_generico(o))(base.get(o["host"]) or list(base.values())[-1], semente(o["block"], v)).salva(nome(o["block"], v))
    lagrima(semente("lagrima")).salva("lunar_tear_ore")
    MINERIO["mars_opal_ore"](base["mars_sandstone"], semente("opala")).salva("mars_opal_ore")
    for id, (cor, des) in ITENS.items():
        t = Tela("#000000"); des = BRUTO if des is None else PEROLA if des == "perola" else des
        for y in range(16):
            for x in range(16):
                q = des[y][x] if x < len(des[y]) else "."
                t.set(x, y, (0, 0, 0, 0) if q == "." else rgb(cor[q]))
        t.salva(id, "item")
    # itens das fichas que ainda nao tem desenho
    for f in fichas:
        raro = f.get("rare", {}).get("item")
        for i in [o["drops"] for o in f["ores"]] + ([raro] if raro else []):
            if ":" in i or i in ITENS: continue
            c, t = cores_minerio(i, i), Tela("#000000")
            for y in range(16):
                for x in range(16):
                    q = (PEROLA if i == raro else BRUTO)[y][x]
                    t.set(x, y, (0, 0, 0, 0) if q == "." else mix(c[2], "#000000", .45) if q == "d" else rgb(c["abc".index(q)]))
            t.salva(i, "item")

if __name__ == "__main__": main()
