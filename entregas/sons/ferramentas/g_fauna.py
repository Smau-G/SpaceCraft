# segunda leva de bichos: Venus, Lua, Marte, Cinturao e Europa. Mesmas receitas de g_life: gravacoes reais em outra velocidade, em camadas, pelo ar (ou pelo chao) de cada mundo.
from g_life import *
from symlib import voice
from inst import I
import symlib
REG.clear(); PT.clear(); EN.clear(); INFO.clear()
sala = rev
# --- como cada mundo deixa o som passar
venus = lambda x, f=1500: sala(lpf(x, f, 2), 1.8, .3, size=1.6, bright=900, lowcut=60)          # ar 90 vezes mais grosso: grave, abafado, comprido
vazio = lambda x, f=1100: osso(x, f)                                                            # so o que chega pelo casco e pelo traje
agua = lambda x, f=1900: sala(peq(lpf(x, f, 2), 420, 3, .8), 2.6, .42, size=1.7, bright=1500, lowcut=70)

def seg(x, L, a=.02, b=.3):
    return fade(n1(x[:int(L*SR)]), a, min(b, L*.6))
def vidro(k, i=0, r=.6, L=.5):
    return n1(speed(ev(k, i, L, hp=250), r))
def pedra(i, r=.7, L=.4):
    return n1(speed(ev('3-94344-A', i, L, hp=70), r))
def gelo(i, r=.8, L=.3):
    return n1(speed(ev('5-263491-A', i, L, hp=150), r))
def fila(xs, passo_, g0=0, dg=-.6, jit=.15, seed=0):
    """repeticao com tempos e forcas desiguais, como patas de verdade"""
    r = np.random.default_rng(seed); return [(x, max(0, i*passo_*(1+r.uniform(-jit, jit))), g0+dg*i+r.uniform(-1.5, 1.5)) for i, x in enumerate(xs)]
def grave(x, k=1.6):
    return n1(sat(n1(x), k))
FOGO = cat('1-17808-A', '3-145774-A', '4-164661-A', hp=80); VAPOR = cat('5-215449-A', hp=300)
def chama(L, s, lo=200, hi=3500): return fade(n1(bpf(tex(FOGO, L+.2, s, .3, .3, False)[:int(L*SR)], lo, hi)), .02, L*.4)
def chiado(L, s, lo=500, hi=5000): return fade(n1(bpf(tex(VAPOR, L+.2, s, .25, .8, False)[:int(L*SR)], lo, hi)), .02, L*.7)

def bicho(id, pt, en, env, amb, hurt, death, db_=(-18, -14, -14), falas=('chama', 'calls'), **extra):
    """extra: som=(arquivos, legenda pt, legenda en, nivel, opcoes)"""
    B = 'entity.'+id+'.'; o = extra.pop('op', {})
    put(B+'ambient', [env(x) for x in amb], pt+' '+falas[0], en+' '+falas[1], db_=db_[0], **o)
    put(B+'hurt', [env(x) for x in hurt], pt+' se machuca', en+' hurts', db_=db_[1])
    put(B+'death', env(death), pt+' morre', en+' dies', db_=db_[2])
    for k, v in extra.items():
        xs, p, e, g = v[:4]; op = dict(v[4]) if len(v) > 4 else {}; cru = op.pop('cru', False)
        xs = xs if isinstance(xs, list) else [xs]
        put(B+k, [x if cru else env(x) for x in xs], p and pt+' '+p, e and en+' '+e, db_=g, **op)

# ===== VENUS
bicho('ember_crab', 'Caranguejo-Brasa', 'Ember Crab', lambda x: venus(x, 2400),
      [lay(1.4, *fila([pedra(i+j, .8+.1*j, .16) for j in range(5)], .11+.02*i, -3, seed=i), (chama(1.2, 10+i), 0, -7), (voz('2-158746-B', i, .55, .5, 90, 1400), .15, -9)) for i in range(3)],
      [lay(.9, (pedra(i, 1., .25), 0, 0), (voz('1-208757-B', i, .7, .4, 120, 2000, bend=[1.3, .8]), .02, -4), (chiado(.6, i), .03, -10)) for i in (0, 2)],
      lay(2.4, (pedra(1, .55, .6), 0, 0), (voz('1-208757-C', 0, .5, .9, 90, 1500, bend=[1.1, .5]), .05, -3), (chiado(1.9, 5, 300, 3000), .35, -6), (chama(1.4, 6), .2, -9)),
      falas=('estala', 'crackles'),
      pinch=([lay(.5, (n1(speed(slap, .75+.12*i))[:SR//5], 0, 0), (pedra(3+i, 1.2, .15), .01, -3)) for i in range(3)], 'belisca', 'pinches', -15),
      sizzle=([lay(1.8, (chiado(1.6, 20+i, 350, 4200), 0, 0), (chama(1.6, 30+i), 0, -4)) for i in range(2)], 'esquenta o chão', 'sears the ground', -17),
      shell=(lay(.9, *fila([pedra(i, .7+.05*i, .2) for i in range(4)], .07, -4, 1.4, seed=4), (corpo('tronco', .45, .3, 500), .3, 0)), 'fecha a casca', 'seals its shell', -15))
range_ = lambda i, r, L: grave(voz(['3-94355-A', '4-107122-A', '3-103401-B'][i % 3], 0, r, L, 40, 900), 2.2)
bicho('pressure_golem', 'Prensado', 'Pressure Golem', lambda x: venus(x, 1100),
      [lay(2.8, (range_(i, .32+.04*i, 1.5), 0, 0), (grave(voz(['1-202111-A', '4-174860-A', '3-160993-A'][i], 0, .3, 1.1, 35, 600)), .3, -4), (grain(1.6, 40+i, 60, 900, casc), .2, -8)) for i in range(3)],
      [lay(1.2, (pedra(i, .5, .5), 0, 0), (range_(i, .5, .6), 0, -3)) for i in (0, 1)],
      lay(3.6, (range_(0, .28, 1.6), 0, -2), (pedra(2, .4, .8), .9, 0), (pedra(4, .45, .8), 1.25, -2), (n1(speed(BD, .7)), 1.3, 0), (grain(1.8, 44, 60, 1300, casc), 1.2, -4)),
      (-17, -13, -12), ('range', 'grinds'),
      slam=([lay(2., (grave(corpo('bumbo', .6+.07*i, .9, 420), 2.6), 0, -2), (pedra(i, .5, .5), 0, 0), (fade(n1(lpf(speed(slap, .3+.05*i), 900)), .002, .3), .02, -2)) for i in range(2)], 'esmaga o ar', 'crushes the air', -10, {'dist': 32}),
      charge=(lay(1.6, (seg(speed(did('Sus2_Main', .6), np.linspace(.7, 1.5, int(1.3*SR)).astype('f4')), 1.3, .5, .08), 0, 0), (range_(1, .4, .6), 0, -8)), 'junta pressão', 'builds pressure', -15),
      crack=([lay(.8, (vidro('5-233607-A', i, .4, .3), 0, -3), (pedra(5-i, .8, .35), 0, 0)) for i in range(2)], 'racha', 'cracks', -13))
# a baleia: notas longas de trompa e violoncelo que escorregam, com a propria voz da baleia feita de cordas graves
def baleia(ns, L, seed, a=.3):
    r = np.random.default_rng(seed); o = Mix(L+1); t = 0; d = L/len(ns)
    for j, n in enumerate(ns):
        v = voice(midi(n), d*1.05, 1., 'u', 'o', True, .8, .5 if a > .1 else .06, seed*9+j).mean(1); q = np.interp(np.linspace(0, 1, len(v)), [0, .25, .7, 1], [.94, 1.02, 1., r.uniform(.84, 1.1)]).astype('f4')
        o.add(fade(n1(speed(v, q)), a, .5), t, -1); h = I('horn').note(midi(n), d, .5, .8, .6).mean(1); o.add(fade(n1(h), .4, .5), t+.05, -9); t += d*.93
    return o.b.mean(1)
nuvem = lambda x: sala(lpf(x, 1700), 5.5, .75, size=2.6, bright=1300, lowcut=60)
bicho('cloud_whale', 'Baleia das Nuvens', 'Cloud Whale', nuvem,
      [baleia(*q) for q in [(['G#2', 'D#3', 'C3'], 6.5, 1), (['C3', 'A#2', 'D#2'], 6.5, 2), (['D#2', 'A#2'], 5.5, 3), (['F2', 'G2', 'D#3'], 7, 4)]],
      [baleia(['D3', 'A#2'], 1.8, 5, .03), baleia(['D#3', 'G2'], 1.8, 6, .03)], baleia(['D#3', 'C3', 'G#2', 'C2'], 7.5, 7),
      (-16, -14, -14), ('canta', 'sings'), op={'dist': 128, 'why': 'Canto em Lá bemol lídio, como a parte de cima da sinfonia de Vênus. Alcance de 128 blocos.'})

# ===== LUA
cot = '2-122616-A'
bicho('glass_lark', 'Cotovia de Vidro', 'Glass Lark', lambda x: osso(x, 2600),
      [lay(1., *fila([vidro(k, j, .95+.13*((j*3+i) % 4), .12) for j in range(4)], .09+.015*i, -2, seed=i), (voz(cot, i, .8, .5, 500, 4000), 0, -10)) for i, k in enumerate(['2-173607-A', '3-203374-A', '4-204777-A'])],
      [lay(.6, (vidro('2-141563-A', i, .95, .3), 0, 0), (voz(cot, i+2, 1.1, .2, 500, 4000), 0, -7)) for i in (0, 1)],
      lay(1.5, (vidro('3-203377-A', 0, .8, .9), 0, 0), *fila([vidro('4-204777-B', j, 1.1, .12) for j in range(4)], .13, -8, -2, seed=9)),
      (-21, -17, -17), ('tilinta', 'tinkles'),
      dart=([osso(fade(n1(speed(vid[i][SR:2*SR], np.linspace(.6, 1.5, int(.45*SR)).astype('f4'))), .02, .3), 2600) for i in (0, 1)], 'dispara', 'darts', -20, {'cru': True}),
      land=([lay(.3, (vidro('2-173607-A', i+1, .8, .1), 0, 0), (pedra(i, 1.3, .1), 0, -6)) for i in range(3)], 'pousa', 'lands', -24))
bicho('crater_grazer', 'Lambe-Cratera', 'Crater Grazer', lambda x: osso(x, 700),
      [lay(2.4, (grave(voz(k, 0, .42, .9, 60, 900, bend=b)), 0, 0), (grain(1.8, 50+i, 100, 1400), .3, -6)) for i, (k, b) in enumerate([('4-174860-B', [1, 1.1, .9]), ('4-181955-A', [.9, 1]), ('5-234145-A', None)])],
      [lay(.9, (grave(voz('4-181955-B', i, .55, .5, 70, 1100, bend=[1.2, .9])), 0, 0), (pedra(i, .7, .3), 0, -5)) for i in (0, 1)],
      lay(2.6, (grave(voz('4-181955-C', 0, .38, 1., 50, 800, bend=[1.1, .5])), 0, 0), (corpo('bumbo', .7, .6, 400), 1.7, -3), (grain(.9, 53), 1.7, -4)),
      falas=('aspira o pó', 'vacuums dust'),
      shell=(lay(.9, (pedra(2, .55, .5), 0, -2), (corpo('tronco', .4, .35, 400), .22, 0)), 'fecha o casco', 'shuts its shell', -16))
faro = lambda i, r: n1(voz(['3-108160-A', '3-112557-A', '3-166125-A'][i % 3], i, r, .22, 200, 2200))
bicho('regolith_mole', 'Toupeira de Regolito', 'Regolith Mole', lambda x: osso(x, 1100),
      [lay(1.2, *fila([faro(i+j, 1.5+.1*j) for j in range(4)], .16+.03*i, -1, seed=60+i)) for i in range(3)],
      [voz('2-158746-D', i, .95, .35, 200, 2400, bend=[1.4, 1]) for i in (0, 1)],
      lay(1.4, (voz('2-166644-A', 0, .8, .7, 150, 2000, bend=[1.2, .5]), 0, 0), (grain(.7, 63), .5, -6)),
      (-21, -17, -17), ('fareja', 'sniffs'),
      bite=([lay(.4, (voz('2-166644-B', i, 1.1, .2, 200, 2600), 0, -2), (pedra(i, 1.4, .1), .05, 0)) for i in range(2)], 'morde', 'bites', -17),
      dig=([lay(1., *fila([grain(.22, 64+6*i+j, 120, 1900) for j in range(5)], .15, -1, .2, seed=i)) for i in range(2)], 'cava', 'digs', -20))
metal = lambda k, r, L=.9, a=.3: n1(met(k, r, L, a)); mh = [one(VS+f'Miscellania Raw/Misc 1/metal_hit{i}.wav', 60) for i in (1, 2, 3, 4, 5, 6)]
MH = lambda i, r, L=.5: seg(speed(mh[i % 6], r), L, .001, L*.6)
bicho('tide_mimic', 'Falso Módulo', 'Tide Mimic', lambda x: osso(x, 900),
      [lay(2.6, (metal(k, r, 1.6), 0, 0), (MH(i, .6), 1.2+.2*i, -8)) for i, (k, r) in enumerate([('3-103401-A', .35), ('4-107117-A', .4), ('3-94355-A', .33)])],
      [lay(1.1, (MH(i, .55, .8), 0, 0), (metal('4-107122-A', .6+.1*i, .5), 0, -4)) for i in (0, 3)],
      lay(3.4, (metal('3-94355-A', .28, 2.), 0, -1), *fila([MH(j, .5+.06*j, .7) for j in range(5)], .33, -2, .5, seed=70), (n1(BD), 1.7, 0)),
      falas=('range', 'creaks'),
      lock=([lay(.7, (MH(i+1, .9, .25), 0, 0), (corpo('conga', .5, .2, 500), .0, -3)) for i in range(2)], 'trava as pernas', 'locks its legs', -17),
      jump=(lay(1.1, (seg(speed(mh[2], np.linspace(.5, 1.4, int(.5*SR)).astype('f4')), .5, .05, .2), 0, 0), (corpo('bumbo', .7, .5, 260), .3, 0), (grain(.5, 72), .32, -7)), 'salta', 'leaps', -15),
      stomp=([lay(1.4, (grave(corpo('bumbo', .6, .8, 400), 2.4), 0, -2), (MH(i, .45, .9), 0, 0), (grain(.8, 73+i), .03, -6)) for i in range(3)], 'pisa', 'stomps', -11),
      wake=(lay(2.8, *fila([MH(j+1, .6+.07*j, .3) for j in range(6)], .2, -9, 1.3, seed=74), (metal('3-103401-A', .42, 1.8), .6, -2)), 'se desdobra!', 'unfolds!', -13, {'dist': 32}))
bicho('vault_crawler', 'Rasteja-Teto', 'Vault Crawler', lambda x: osso(x, 1700),
      [lay(1.8, *fila([gelo(j+i, 1.1+.06*(j % 4), .07) for j in range(14)], .085+.01*i, -2, -.1, .3, seed=80+i)) for i in range(3)],
      [lay(.8, (voz('4-191246-A', i, .5, .4, 200, 2600), 0, 0), *fila([gelo(j, 1.3, .06) for j in range(4)], .06, -5, seed=i)) for i in (0, 1)],
      lay(2.2, (voz('4-191246-B', 0, .35, .9, 150, 2000, bend=[1.2, .5]), 0, 0), *fila([gelo(j, 1.-.05*j, .08) for j in range(10)], .1, -3, -1, seed=83)),
      (-23, -18, -18), ('caminha', 'skitters'),
      dim=(osso(fade(n1(speed(vid[0][SR:4*SR], np.linspace(.8, .2, int(1.8*SR)).astype('f4')))*np.linspace(1, .05, int(1.8*SR)).astype('f4')[:len(speed(vid[0][SR:4*SR], np.linspace(.8, .2, int(1.8*SR)).astype('f4')))], .02, .5), 1500), 'apaga as luzes', 'goes dark', -19, {'cru': True, 'why': 'Aviso de que o Espreitador está perto.'}))
zum = lambda k, r, L, i=0: n1(bpf(speed(esc(k, 80), r)[int((.3+.5*i)*SR):int((.3+.5*i+L)*SR)], 90, 2200))
bicho('ice_scarab', 'Escaravelho de Gelo', 'Ice Scarab', lambda x: osso(x, 1500),
      [lay(1.5, (fade(zum(k, .5, 1.1, i), .25, .5), 0, 0), (gelo(i, .9, .2), .2, -6)) for i, k in enumerate(['1-46938-A', '3-104761-A', '1-46938-B'])],
      [lay(.6, (gelo(i, 1.2, .25), 0, 0), (fade(zum('3-104761-B', .8, .35, i), .01, .2), 0, -3)) for i in (0, 1)],
      lay(1.6, (fade(speed(zum('1-46938-A', .6, 1.2), np.linspace(1.1, .4, SR).astype('f4')), .01, .5), 0, 0), (gelo(3, .6, .5), .5, 0)),
      (-22, -18, -18), ('zumbe', 'buzzes'),
      push=([lay(1., (fade(n1(bpf(tex(esc('5-263491-A', 100), 1.2, 90+i, .15, .4, False)[:int(.9*SR)], 120, 1800)), .1, .4), 0, 0), (gelo(i, .7, .2), .4, -6)) for i in range(3)], 'empurra gelo', 'pushes ice', -22),
      warn=([lay(1., *fila([fade(zum('3-104761-A', 1.05, .14, j), .01, .06) for j in range(4)], .16, 0, .5, .05, seed=93+i)) for i in range(2)], 'avisa', 'warns', -17))
papel = lambda L, s, f=9.: (lambda x: x*(.5-.5*np.cos(2*np.pi*f*np.arange(len(x))/SR))**2)(n1(bpf(tex(cat('1-30709-B', '1-30709-C', hp=150), L+.2, s, .2, .7, False)[:int(L*SR)], 200, 2600))).astype('f4')
bicho('earthshine_moth', 'Mariposa do Clarão', 'Earthshine Moth', lambda x: osso(x, 1900),
      [lay(1.6, (fade(papel(1.2, 100+i, 8+i), .2, .5), 0, 0), (fade(n1(speed(vid[i % 2][SR:3*SR], .5)[:int(1.2*SR)]), .4, .6), .1, -9)) for i in range(3)],
      [lay(.5, (fade(papel(.4, 104+i, 16), .01, .2), 0, 0), (vidro('4-204777-C', i, .9, .15), 0, -8)) for i in range(2)],
      lay(1.5, (fade(papel(1.2, 107, 7)*np.linspace(1, .1, int(1.2*SR)).astype('f4'), .01, .5), 0, 0), (fade(n1(speed(vid[1][SR:3*SR], np.linspace(.6, .3, SR).astype('f4'))), .1, .6), 0, -6)),
      (-25, -20, -20), ('bate as asas', 'flutters'),
      flutter=([fade(papel(.7, 110+i, 11+i), .05, .25) for i in range(3)], None, None, -26))

# ===== MARTE
bicho('sail_crab', 'Caranguejo-Vela', 'Sail Crab', lambda x: ar(x, 3400),
      [lay(1.2, *fila([pedra(j+i, 1.5, .07) for j in range(6)], .1, -4, seed=120+i), (lona(120+i, .8, .8), .1, -4)) for i in range(3)],
      [lay(.5, (pedra(i, 1.4, .18), 0, 0), (voz('3-187549-A', i, .8, .2, 250, 3000), 0, -6)) for i in (0, 1)],
      lay(1.3, (pedra(3, 1., .3), 0, 0), (lona(124, .9, .5), .05, -3), (grain(.6, 125), .4, -7)),
      (-23, -18, -18), ('estala as patas', 'clicks'),
      roll=([lay(1.3, (fade(lona(126+i, 1.1, .7), .1, .4), 0, 0), (grain(1., 128+i, 300, 3400), 0, -4)) for i in range(2)], 'rola no vento', 'tumbles in the wind', -21),
      bury=(lay(1.2, *fila([grain(.25, 130+j, 200, 3000) for j in range(5)], .17, -1, -1., seed=131)), 'se enterra', 'buries itself', -21, {'why': 'Dois minutos antes da tempestade.'}))
cao = lambda k, i, r, L=.35, b=None: n1(voz(k, i, r, L, 250, 3400, bend=b))
bicho('dust_fox', 'Raposa do Redemoinho', 'Dust Fox', lambda x: ar(x, 3400),
      [lay(1.3, (cao('2-110010-A', 0, .8, .5, [1, 1.25, .9]), 0, 0)), lay(1.3, (cao('4-133047-A', 0, .85, .5, [1.1, .9, 1.2]), 0, 0), (cao('4-133047-B', 0, 1., .2), .6, -8)), lay(1.2, (cao('2-54961-A', 1, 1.5, .25), 0, -2), (cao('2-54962-A', 1, 1.6, .25), .35, -4))],
      [cao('1-100032-A', i, 1.25, .25, [1.4, 1]) for i in (0, 1)],
      lay(1.4, (cao('4-133047-C', 0, .75, .8, [1.2, .55]), 0, 0), (grain(.5, 135), .7, -8)),
      (-20, -16, -16), ('resmunga', 'chitters'),
      pounce=([lay(.7, (grain(.25, 136+i, 250, 3000), 0, -3), (cao('1-30226-A', i, 1.3, .15), .08, -3), (corpo('frame', .9, .2, 350), .32, 0)) for i in range(2)], 'dá o bote', 'pounces', -17),
      yip=([lay(.6, (cao(k, 0, 1.45, .16, [1, 1.3]), 0, 0), (cao(k, 1, 1.55, .13, [1.1, 1.3]), .22, -3)) for k in ('1-100032-A', '1-59513-A', '3-136288-A')], 'late fino', 'yips', -17, {'dist': 32}))
bode = lambda k, i, r, L=.8, b=None: n1(voz(k, i, r, L, 120, 3000, bend=b))
bicho('cliff_goat', 'Cabrito do Paredão', 'Cliff Goat', lambda x: sala(ar(x, 3000), 2.2, .25, size=2, bright=2200),
      [bode('3-140199-A', 0, .68, .9), bode('5-200329-A', 0, .72, .8, [1, 1.1, .9]), lay(1.2, (bode('3-197408-A', 0, .7, .7), 0, 0), (pedra(1, 1.2, .12), .8, -5))],
      [bode('3-140199-B', 0, .85, .4, [1.3, .9]), bode('5-200329-B', 0, .9, .4, [1.2, .9])],
      lay(2.2, (bode('3-140199-C', 0, .6, 1., [1.1, .5]), 0, 0), (corpo('bumbo', .7, .5, 300), 1.5, -1), (pedra(4, .8, .4), 1.55, -5)),
      charge=([lay(1.1, *fila([pedra(j+i, 1.1, .12) for j in range(6)], .13, -6, 1.2, seed=140+i)) for i in range(2)], 'dispara', 'charges', -17),
      ram=([lay(.8, (corpo('tronco', .5, .35, 700), 0, 0), (pedra(i, .7, .35), 0, -2), (corpo('bumbo', .7, .3, 250), 0, -2)) for i in range(3)], 'dá uma cabeçada', 'rams', -12))
bicho('frost_shrimp', 'Camarão-Geada', 'Frost Shrimp', lambda x: ar(x, 5000),
      [lay(.8, *fila([gelo(j+i, 1.7+.1*j, .05) for j in range(6)], .07, -2, seed=150+i), (chiado(.5, 150+i, 1500, 6000), .05, -14)) for i in range(3)],
      [lay(.3, (gelo(i, 1.6, .15), 0, 0)) for i in (0, 2)], lay(1., (gelo(1, 1.2, .25), 0, 0), (chiado(.8, 154, 900, 6000), .03, -6)),
      (-25, -20, -20), ('estalinha', 'crackles'),
      pop=([lay(.9, (gelo(3+i, 1.9, .06), 0, 0), (chiado(.7, 155+i, 1200, 6500), .01, -4)) for i in range(2)], 'evapora', 'evaporates', -20))
mam = lambda k, r, L, b=None: grave(voz(k, 0, r, L, 40, 1300, bend=b), 1.8)
bicho('olympus_tusker', 'Presudo do Olimpo', 'Olympus Tusker', lambda x: ar(x, 2200),
      [lay(3.2, (mam('4-213915-A', .36, 1.2, [1, 1.12, .85]), 0, 0), (did('Sus2_Main', .42)[SR:3*SR]*np.hanning(2*SR)[:len(did('Sus2_Main', .42)[SR:3*SR])].astype('f4'), .1, -7)), lay(3., (mam('4-174860-A', .34, 1.1, [.9, 1.05, 1]), 0, 0)), lay(3., (mam('2-104877-A', .38, 1.1, [1, .9]), 0, 0), (pedra(2, .5, .6), 1.6, -9))],
      [lay(1.5, (mam(k, .52, .7, [1.25, .85]), 0, 0), (pedra(i, .7, .3), 0, -5)) for i, k in enumerate(['4-213915-B', '3-160993-A'])],
      lay(4.6, (mam('1-202111-A', .3, 1.7, [1.1, .5]), 0, 0), (grave(speed(BD, .6), 2.2), 2.6, -4), (grain(1.6, 165, 60, 2000, casc), 2.6, -2), (pedra(0, .45, .8), 2.65, -5)),
      (-15, -12, -11), ('brame', 'bellows'), op={'dist': 48},
      charge=(lay(2.2, (mam('4-213915-B', .42, 1., [.8, 1.25, 1.1]), 0, 0), *fila([corpo('bumbo', .55, .4, 220) for j in range(5)], .34, -7, 1.2, .06, seed=166)), 'desce em carga!', 'charges!', -10, {'dist': 48}),
      crash=(lay(3., (n1(speed(BD, .6)), 0, 0), (pedra(3, .4, .9), 0, -2), (pedra(5, .5, .8), .12, -3), (grain(2., 168, 60, 3000, casc), .05, -3)), 'bate na rocha', 'crashes', -9, {'dist': 48}),
      stomp=([lay(1.1, (grave(corpo('bumbo', .55+.05*i, .7, 480), 2.6), 0, -1), (grain(.6, 169+i, 80, 1600, casc), .02, -3), (pedra(i, .5, .4), .01, -1)) for i in range(4)], 'pisa', 'stomps', -14))
sopro = lambda i, r, L=1.4: fade(n1(bpf(speed(esc(['1-30709-A', '2-95567-A', '4-205526-A'][i], 60), r)[int(.2*SR):int((.2+L)*SR)], 120, 1800)), .3, L*.5)
gota = lambda i, r=.6: n1(speed(ev(['4-188293-A', '3-156907-A', '2-139748-A'][i % 3], i % 2, .3, hp=120), r))
lago = lambda x: sala(lpf(x, 2400), 4.5, .8, size=2.2, bright=2000, lowcut=140)
bicho('lake_ghost', 'Peixe de Lembrança', 'Lake Ghost', lago,
      [lay(2.4, (sopro(i, .6), 0, -3), (gota(i), .3, -2), (gota(i+1, .75), .95+.2*i, -7), (fade(n1(ps('A#3')[:2*SR]), .8, .9), 0, -14)) for i in range(3)],
      [lay(.9, (sopro(i, 1., .6), 0, 0), (gota(i, .9), 0, -2)) for i in (0, 1)], lay(2.6, (sopro(1, .45, 2.), 0, 0), *fila([gota(j, .9-.1*j) for j in range(5)], .3, -4, -2, seed=172)),
      (-22, -19, -19), ('respira água antiga', 'breathes old water'),
      vanish=(lay(1.8, (sopro(2, .7, 1.4)[::-1].copy(), 0, 0), (gota(0, .5), 1.35, 0)), 'some', 'vanishes', -20))
choc = lambda L, s: n1(np.concatenate([fade(ev('3-203373-A', (j*(1+s)+3*s) % 7, .05, hp=700), .002, .02)*(.5+.5*np.sin(np.pi*j/(L/.045))) for j in range(int(L/.045))])).astype('f4')
bicho('opal_viper', 'Víbora-Opala', 'Opal Viper', lambda x: ar(x, 4600),
      [lay(1.5, (chiado(1.1, 180+i, 900, 5200)*np.hanning(int(1.1*SR)).astype('f4'), 0, 0), (vidro('2-173607-A', i, 1.1, .15), .4, -10)) for i in range(3)],
      [lay(.6, (chiado(.4, 184+i, 700, 5500), 0, 0), (vidro('3-203371-A', i, 1., .2), 0, -4)) for i in (0, 1)],
      lay(1.8, (chiado(1.4, 187, 400, 4000), 0, 0), (vidro('4-212698-A', 0, .7, .6), .2, -2)),
      (-22, -18, -17), ('sibila', 'hisses'),
      warn=([fade(lpf(speed(choc(1.4, i), 1+.12*i), 5500), .15, .3) for i in range(2)], 'chocalha', 'rattles', -17, {'why': 'Aviso antes do bote.'}),
      spit=([lay(.6, (cao('2-119102-A' if i else '1-59324-A', 0, 1.3, .2), 0, 0), (chiado(.35, 190+i, 900, 6000), .03, -4)) for i in range(2)], 'cospe veneno', 'spits venom', -16))
chispa = lambda i, L=.4: fade(n1(bpf(speed(ev(['1-95563-A', '4-195305-A', '2-146877-A'][i % 3], 0, .05, hp=900), .5), 400, 7000)), .0005, .03)
corvo = lambda k, i, r, L=.6, b=None: n1(sat(voz(k, i, r, L, 180, 3600, bend=b), 1.8))
bicho('storm_crow', 'Corvo da Tempestade', 'Storm Crow', lambda x: ar(x, 4200),
      [lay(1.2, (corvo(k, 0, r, .6), 0, 0), *fila([chispa(j) for j in range(4)], .05, -10, .2, .5, seed=195+i)) for i, (k, r) in enumerate([('1-56233-A', .7), ('3-117293-A', .62), ('4-138344-A', .72)])],
      [corvo('4-173865-A', i, .95, .3, [1.3, .9]) for i in (0, 1)], lay(1.8, (corvo('5-214869-A', 0, .55, .9, [1.1, .5]), 0, 0), (grain(.5, 198), 1., -7)),
      (-17, -15, -15), ('grasna', 'caws'), op={'dist': 32},
      zap=([lay(.7, *fila([chispa(j+i) for j in range(9)], .028, 0, -.7, .7, seed=200+i), (corpo('conga', .8, .15, 900), 0, -6)) for i in range(3)], 'solta faíscas', 'sparks', -15))

# ===== CINTURAO
roer = lambda i, L: n1(np.concatenate([fade(MH(j+i, 1.5+.2*((j*2+i) % 3), .09), .001, .04) for j in range(int(L/.09))]))
bicho('ore_tick', 'Carrapato de Minério', 'Ore Tick', lambda x: osso(x, 1700),
      [lay(1., *fila([MH(j+i, 1.7, .05) for j in range(5)], .08, -3, seed=210+i), (voz('4-191246-A', i, .6, .3, 200, 2500), .1, -8)) for i in range(3)],
      [lay(.5, (MH(i, 1.2, .3), 0, 0), (voz('4-143118-A', i, .8, .2, 250, 3000), 0, -4)) for i in (0, 2)], lay(1.4, (MH(4, .8, .6), 0, 0), (grain(.6, 214, 200, 3000), .2, -8), (MH(1, 1.1, .3), .35, -5)),
      (-22, -18, -17), ('estala', 'clicks'), gnaw=([roer(i, .9) for i in range(3)], 'rói metal', 'gnaws metal', -20))
def pulso(i, L=2.): return n1(fade(speed(vid[i % 2][SR:5*SR], .22+.04*i)[:int(L*SR)], .5, .9)*(.55+.45*np.sin(2*np.pi*1.4*np.arange(int(L*SR))/SR))[:len(speed(vid[i % 2][SR:5*SR], .22+.04*i)[:int(L*SR)])].astype('f4'))
bicho('void_jelly', 'Medusa do Vazio', 'Void Jelly', lambda x: osso(x, 1200),
      [lay(2.4, (pulso(i), 0, 0), (chispa(i), .7, -12)) for i in range(3)], [lay(.8, (pulso(i, .6), 0, -2), *fila([chispa(j) for j in range(4)], .04, 0, seed=i)) for i in (0, 1)],
      lay(3., (fade(speed(vid[0][SR:5*SR], np.linspace(.4, .1, int(2.6*SR)).astype('f4')), .02, 1.2), 0, 0), *fila([chispa(j) for j in range(8)], .12, -5, -1, .5, seed=220)),
      (-21, -17, -17), ('pulsa', 'pulses'),
      shock=([lay(.8, (corpo('conga', .6+.1*i, .2, 700), 0, -7), *fila([chispa(j+i) for j in range(12)], .022, 2, -.8, .8, seed=222+i)) for i in range(3)], 'dá um choque', 'shocks', -14))
bicho('rock_mimic', 'Falsa Rocha', 'Rock Mimic', lambda x: osso(x, 800),
      [lay(2., (range_(i, .4, .9), 0, 0), (grain(1., 230+i, 80, 1400, casc), .2, -6)) for i in range(3)], [lay(1., (pedra(i, .6, .5), 0, 0), (pig('2-158746-A', i, .45, .5), 0, -5)) for i in (0, 1)],
      lay(3.2, (pig('2-158746-C', 0, .35, 1.2, [1.1, .5]), 0, -2), *fila([pedra(j, .5+.05*j, .6) for j in range(5)], .28, -1, seed=233), (n1(speed(BD, .7)), .9, -2)),
      (-18, -13, -12), ('range', 'grinds'),
      open=(lay(2.2, (range_(2, .35, 1.3), 0, -1), (pedra(1, .5, .7), .5, 0), (vidro('5-233605-A', 0, .5, .5), .7, -8), (pig('1-260640-A', 0, .4, 1.), .7, -3)), 'abre a bocarra!', 'opens its maw!', -12, {'dist': 32}),
      charge=(lay(1.6, (seg(speed(did('Sus2_Main', .5), np.linspace(.7, 1.4, int(1.3*SR)).astype('f4')), 1.3, .4, .1), 0, 0), (grain(1.2, 236, 80, 1800, casc), 0, -4)), 'investe', 'charges', -14),
      bite=([lay(1., (pedra(i, .55, .4), 0, 0), (grave(corpo('bumbo', .7, .4, 400), 2.2), .02, -5), (vidro('2-173607-A', i, .5, .2), .03, -5)) for i in range(3)], 'morde', 'bites', -11))

# ===== EUROPA
bolha = lambda i, r: fade(n1(speed(ev(['4-188293-A', '3-156907-A', '2-124564-A'][i % 3], (i//3) % 2, .16, hp=150), r)), .003, .06)
bicho('lantern_shoal', 'Cardume-Lanterna', 'Lantern Shoal', lambda x: agua(x, 3200),
      [lay(1.5, *fila([bolha(j+i, 1.1+.18*((j*2+i) % 5)) for j in range(9)], .1, -4, -.3, .5, seed=240+i), (fade(n1(speed(vid[i % 2][SR:3*SR], 1.)[:SR]), .4, .5), .1, -15)) for i in range(3)],
      [lay(.4, (bolha(i, 1.7), 0, 0), (bolha(i+1, 2.), .06, -3)) for i in (0, 1)], lay(.9, *fila([bolha(j, 1.6-.2*j) for j in range(5)], .08, 0, -1.5, seed=244)),
      (-24, -21, -21), ('cintila', 'shimmers'))
def cantor(n, L, seed, v1='a'):
    x = voice(midi(n)-12, L, 1., 'u', v1, False, .9, .22, seed); q = np.interp(np.arange(len(x)), [0, .18*SR, .4*SR], [.965, 1.004, 1.]).astype('f4'); return fade(speed(x.mean(1), q), .05, .7)
mar = lambda x: sala(lpf(x, 2600), 5.5, .7, size=2.5, bright=1700, lowcut=70)
CANTO = ['D4', 'A4', 'E5', 'C5', 'G4']
def frase(ns, passo_, seed):
    o = Mix(len(ns)*passo_+2.4)
    for j, n in enumerate(ns): o.add(n1(cantor(n, passo_*(1.05 if j < len(ns)-1 else 1.7), seed+j)), j*passo_, -2)
    return o.b.mean(1)
bicho('choir_ray', 'Cantor do Abismo', 'Choir Ray', mar,
      [frase(CANTO, 1.35, 300), frase(['D4', 'A4', 'G4'], 1.6, 310), frase(['G4', 'C5', 'D4'], 1.6, 320)],
      [frase(['E5', 'C5'], .5, 330), frase(['C5', 'G4'], .5, 340)], frase(['E5', 'C5', 'A4', 'D4'], 1.2, 350),
      (-16, -15, -15), ('canta', 'sings'), op={'dist': 96, 'why': 'O primeiro arquivo é o canto inteiro.'},
      **{f'note_{j+1}': (mar(cantor(n, 1.5, 360+j)), 'canta', 'sings', -14, {'cru': True, 'dist': 64, 'why': f'Nota {j+1} do canto: {n}, {midi(n)-54} cliques no bloco musical. Voz uma oitava abaixo.'}) for j, n in enumerate(CANTO)})
bicho('under_ice_hunter', 'Caçador do Gelo', 'Under-Ice Hunter', lambda x: agua(x, 1700),
      [lay(2.4, (grave(voz(k, 0, .38, 1., 60, 1100, bend=b)), 0, 0), *fila([gelo(j+i, .8, .1) for j in range(4)], .19, -7, seed=250+i)) for i, (k, b) in enumerate([('5-236288-A', None), ('2-52001-A', [1, .8]), ('3-151557-A', [.9, 1.1])])],
      [lay(1.1, (voz('2-81270-A', i, .45, .5, 90, 1800, bend=[1.2, .8]), 0, 0), (gelo(i, .6, .3), 0, -3)) for i in (0, 1)],
      lay(3., (voz('1-44831-A', 0, .33, 1.4, 60, 1300, bend=[1.1, .5]), 0, 0), (gelo(2, .45, .8), .4, -4)),
      (-18, -14, -14), ('ronda sob o gelo', 'prowls beneath the ice'),
      tap=([lay(.7, (gelo(i, .75, .12), 0, 0), (gelo(i+1, .8, .1), .17+.05*i, -4), (corpo('conga', .5, .15, 500), 0, -6)) for i in range(4)], 'bate no gelo', 'taps the ice', -18, {'why': 'Escuta: bate uma vez, para e ouve.'}),
      lunge=([lay(1.5, (voz('2-81270-A', 0, .5+.06*i, .7, 80, 2000, bend=[.8, 1.3]), 0, 0), (n1(speed(ev('3-164593-A', 0, .9, hp=60), .5)), .05, -2), (corpo('bumbo', .7, .4, 240), .3, -2)) for i in range(2)], 'dá o bote!', 'lunges!', -11, {'dist': 32}))
dump('fauna')
print(len(REG), 'eventos', len(INFO), 'arquivos')
