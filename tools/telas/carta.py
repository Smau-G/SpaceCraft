"""Desenha textures/gui/star_chart.png: a carta estelar em latao, com as pecas de tela.py. Textos e estrelas sao do jogo."""
import os, random, sys
import tela
from tela import S, B, BR, plateB, rgb
from PIL import Image
tela.W, tela.H = 320, 256
s = S(); s.im = Image.new('RGBA', (320, 256), (0, 0, 0, 0))
w, h = 320, 204
plateB(s, 0, 0, w, h, 12)
x0, y0, pw, ph = 10, 10, 216, 184
s.r(x0 - 2, y0 - 2, pw + 4, ph + 4, B['k']); s.r(x0 - 1, y0 - 1, pw + 2, ph + 2, B['d']); s.r(x0, y0, pw, ph, '#1F4468')
q = random.Random(6)
for _ in range(480):
    a, b, l = q.randrange(pw - 5), q.randrange(ph), q.randint(2, 5); c = q.choice(('#214870', '#1D4062'))
    for i in range(l): s.p(x0 + a + i, y0 + b, c)
for i in range(0, pw, 18): s.r(x0 + i, y0, 1, ph, '#264F76')
for j in range(4, ph, 18): s.r(x0, y0 + j, pw, 1, '#264F76')
for i in range(pw): s.p(x0 + i, y0, '#18334E'); s.p(x0 + i, y0 + 1, '#1B3B5A')      # sombra da moldura no papel
for j in range(ph): s.p(x0, y0 + j, '#18334E')
for a, b in ((x0 + 4, y0 - 3), (x0 + pw - 16, y0 - 3), (x0 + 4, y0 + ph - 4), (x0 + pw - 16, y0 + ph - 4)):
    s.r(a, b, 12, 7, B['k']); s.r(a + 1, b + 1, 10, 5, '#B08A3C'); s.r(a + 1, b + 1, 10, 1, '#E8CC7C'); s.r(a + 1, b + 5, 10, 1, '#6E5220')
rx = 236
def screen(y, hh):
    s.r(rx, y, 75, hh, B['k']); s.r(rx + 1, y + 1, 73, hh - 2, '#1E2022'); s.r(rx + 1, y + 1, 73, 1, '#141618'); s.r(rx + 1, y + hh - 2, 73, 1, '#2A2D30'); s.r(rx + 1, y + hh, 74, 1, B['l'])
screen(21, 64)
s.r(rx, 102, 75, 19, B['k']); s.r(rx + 1, 103, 73, 17, B['d']); s.r(rx + 1, 121, 74, 1, B['l'])
for i in range(6):
    X = rx + 2 + i * 12
    s.r(X, 103, 11, 17, '#1C1A18'); s.r(X, 103, 11, 3, '#0E0D0C'); s.r(X, 117, 11, 3, '#0E0D0C'); s.r(X, 106, 11, 1, '#34302A')
screen(175, 21)
def button(cx, cy, state):
    def f(dx, dy, d):
        if d > 15.0: return B['k']
        if d > 13.2: return BR['l'] if dx + dy < 0 else BR['d']
        if d > 11.6: return B['k']
        if state == 2: return '#7A6A5C' if dx + dy < -9 else '#665648' if dx + dy < 7 else '#50443A'
        if state == 1: return '#8E3414' if dx + dy < -7 else '#C2501E' if dx + dy < 9 else '#D8602A'
        return '#FF9A5A' if dx + dy < -9 else '#E0632A' if dx + dy < 7 else '#B0441A'
    s.disc(cx, cy, 16, f)
    if state == 0:
        for a, b in ((-6, -5), (-5, -6), (-6, -6), (-4, -7)): s.p(cx + a, cy + b, '#FFD0A8')
for i in range(3): button(i * 40 + 16, 224, i)
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/spacecraft/textures/gui/star_chart.png')
os.makedirs(os.path.dirname(out), exist_ok=True); s.im.save(out)
