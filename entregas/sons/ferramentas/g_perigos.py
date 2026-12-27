# piratas, naufragios e monstros do espaco. No vacuo so chega o que passa pelo casco e pelo traje: tudo grave e perto, com o radio por cima.
from g_fauna import *
REG.clear(); PT.clear(); EN.clear(); INFO.clear()
casco = lambda x, f=1500: rm(peq(peq(lpf(x, f, 2), 170, 4, .8), 620, 3, 1.6), .7, .3, size=.6)     # batida ouvida de dentro da nave
radio = lambda x, d=2.6: rm(peq(peq(bpf(sat(n1(x), d), 420, 3000), 1300, 6, 1.4), 2300, 3, 2.5), .12, .12, size=.2)
RUIDO = hpf(cat('3-159347-A', '5-182012-A', hp=400), 500)
def chia(L, s, g=0.): return fade(n1(bpf(tex(RUIDO, L+.2, s, .12, .3, False)[:int(L*SR)], 600, 3600)), .004, .02)*db(g)
def ptt(i): return n1(ev('3-117793-A', i % 3, .06, hp=400))
def fala(k, i, r, L, b=None): return voz(k, i, r, L, 150, 3400, bend=b)
def transm(x, s, g=-17):
    """fala de radio: clique, chiado baixo, voz, clique"""
    L = len(x)/SR; return radio(lay(L+.5, (ptt(s), 0, -5), (chia(L+.22, s), .05, g), (n1(x), .12, 0), (ptt(s+1), L+.24, -7)))
def serra(i, L, r=.6):
    """serra de dentes que morde e solta"""
    x = speed(esc(['1-9886-A', '3-96606-A', '2-59321-A'][i % 3], 90), r); a = int(.3*SR); return fade(n1(np.tile(x, 2)[a:a+int(L*SR)]), .03, .15)

# ===== rasga-casco: couro e metal, serra de dentes
couro = lambda s, L, r=.5: fade(n1(bpf(speed(tex(esc('4-107122-A', 80), L/r+.3, s, .25, .4, False), 1.)[:int(L*SR)], 100, 1500)), .1, L*.5)
bicho('hull_ripper', 'Rasga-Casco', 'Hull Ripper', lambda x: casco(x, 1700),
      [lay(2.6, (grave(voz(k, 0, r, 1., 60, 1300, bend=[1, .85, 1.1])), 0, 0), (couro(400+i, 1.4), .3, -7), *fila([MH(j+i, 1.1, .12) for j in range(4)], .21, -9, seed=400+i)) for i, (k, r) in enumerate([('2-52001-B', .42), ('5-236288-A', .4), ('4-183882-A', .45)])],
      [lay(1., (grave(voz('1-208757-A', i, .5, .5, 80, 1900, bend=[1.3, .8])), 0, 0), (MH(i*3, .8, .4), 0, -4)) for i in (0, 1)],
      lay(3.4, (grave(voz('1-260640-B', 0, .36, 1.4, 50, 1500, bend=[1.15, .45])), 0, 0), (serra(1, 1., .35)*np.linspace(1, .1, SR).astype('f4'), .5, -8), (MH(2, .45, 1.), 1.7, -1), (corpo('bumbo', .7, .6, 400), 1.72, -3)),
      (-18, -13, -12), ('rosna', 'growls'),
      leap=([lay(.9, (grave(voz('2-158746-B', i, .62, .35, 90, 2200, bend=[.8, 1.4])), 0, -2), (couro(410+i, .5), .05, -3), (MH(i+1, 1.2, .2), 0, -6)) for i in range(2)], 'salta', 'leaps', -15),
      land=([lay(1.2, (grave(corpo('bumbo', .75, .5, 450)), 0, -1), (MH(i, .55, .7), 0, 0), *fila([MH(j+i, 1.3, .1) for j in range(3)], .07, -7, -1, seed=413+i)) for i in range(3)], 'agarra o casco', 'latches onto the hull', -11, {'dist': 24}),
      grind=([lay(1.7, (serra(i, 1.4, .5+.06*i), 0, 0), (range_(i, .6, 1.2), 0, -5), *fila([chispa(j) for j in range(8)], .16, -10, 0, .5, seed=416+i)) for i in range(3)], 'rói o casco', 'gnaws the hull', -13, {'dist': 24}))

# ===== devora-estrelas: quase uma baleia, enorme e longe
def colosso(ns, L, seed, a=.8):
    r = np.random.default_rng(seed); o = Mix(L+3); d = L/len(ns); t = 0
    for j, n in enumerate(ns):
        x = voice(midi(n)+12, d*.62, 1., 'o', 'u', True, .6, .3, seed*7+j).mean(1); y = speed(x, .5*np.interp(np.linspace(0, 1, int(d*1.15*SR)), [0, .3, .75, 1], [.92, 1.03, 1., .8]).astype('f4'))
        o.add(fade(grave(y, 2.), a, d*.5), t, 0); w = did('Sus2_Main', .36+.03*j)[SR//2:]; w = np.tile(w, 2)[:int(d*SR)]; o.add(fade(n1(w), a, d*.5), t, -7); t += d*.9
    return o.b.mean(1)
longe = lambda x: sala(lpf(x, 1200), 6.5, .8, size=2.8, bright=900, lowcut=45)
bicho('star_eater', 'Devora-Estrelas', 'Star Eater', longe,
      [colosso(*q) for q in [(['D2', 'A#1'], 7, 1), (['C2', 'D#2', 'A1'], 8, 2), (['A1', 'D2'], 7.5, 3)]],
      [lay(3., (colosso(['D#2'], 2.2, 4+i, .03), 0, 0), (grave(voz('4-174860-A', i, .3, .8, 45, 900, bend=[1.2, .8])), 0, -2)) for i in (0, 1)],
      colosso(['D2', 'C#2', 'A1', 'F1'], 11, 6, .1), (-15, -12, -11), ('canta no escuro', 'sings in the dark'), op={'dist': 160},
      roar=([lay(5.5, (grave(voz(k, 0, .27, 1.6, 40, 1100, bend=[.8, 1.2, .7]), 2.6), .15, 0), (colosso(['A1'], 4., 8+i, .2), 0, -3), (grave(voz('2-81270-A', 0, .22, 1., 50, 1300), 2.), .3, -6)) for i, k in enumerate(['1-202111-A', '3-160993-A'])], 'ruge', 'roars', -8, {'dist': 192}),
      bite=([lay(2.4, (grave(corpo('bumbo', .55, .9, 420), 2.4), .02, -1), (pedra(i, .4, .8), 0, 0), (MH(i+2, .38, 1.4), .03, -1), (range_(i, .35, 1.), .25, -6)) for i in range(2)], 'morde', 'bites', -9, {'dist': 64}))

# ===== clandestino dos naufragios
duto = lambda x: rm(peq(peq(bpf(x, 130, 3200), 480, 6, 3), 1250, 4, 4), .9, .38, size=.4)            # som dentro de tubo de lata
toque_ = lambda i, r=1.: lay(.3, (seg(speed(mh[i % 6], 1.5*r), .14, .001, .1), 0, 0), (n1(ev('2-118624-A', i % 3, .12, hp=150)), 0, -4))
bicho('wreck_stowaway', 'Clandestino', 'Stowaway', duto,
      [lay(2.2, (fade(n1(bpf(speed(esc(k, 80), .75)[int(.2*SR):int(1.5*SR)], 150, 2600)), .25, .5), 0, 0), (toque_(i), 1.3+.1*i, -12)) for i, k in enumerate(['1-18631-A', '3-108160-A', '3-166125-B'])],
      [n1(fala('5-177614-A', i, 1.05, .3, [1.3, .9])) for i in (0, 1)],
      lay(2.2, (fala('4-149940-A', 0, .7, .9, [1.15, .5]), 0, 0), *fila([toque_(j, .8) for j in range(4)], .14, -5, -2, .4, seed=431)),
      (-22, -16, -15), ('respira no duto', 'breathes in the duct'),
      tap=([lay(1.6, *fila([toque_(j+i) for j in range(n)], .19, 0, -.5, .35, seed=433+i)) for i, n in enumerate((3, 2, 5, 4))], 'bate no duto', 'taps in the duct', -21, {'dist': 24}),
      scream=([lay(1.2, (grave(fala(k, 0, r, .7, [1., 1.35, 1.1]), 2.8), 0, 0), (grave(fala('2-110011-A', 0, r*1.12, .6), 2.), .01, -5)) for k, r in (('5-169983-A', .95), ('4-133047-A', .82))], 'grita', 'screams', -10, {'dist': 32}),
      bite=([lay(.5, (n1(voz('2-166644-B', i, .9, .22, 180, 3000)), 0, 0), (pedra(i, 1.2, .12), .06, -2), (corpo('conga', .6, .15, 600), .06, -4)) for i in range(2)], 'morde', 'bites', -14))

# ===== saqueadores: gente de traje, ouvida pelo radio
def macarico(L, s):
    x = chiado(L, s, 700, 6000); f = chama(L, s+1, 80, 1400); st0 = n1(ev('1-95563-A', 0, .05, hp=700)); return lay(L+.1, (st0, 0, -4), (st0, .09, -2), (fade(n1(x), .04, .08), .12, 0), (fade(f, .05, .08), .12, -5))
def rebite(i, r=1.):
    return lay(.7, (corpo('conga', .75*r, .14, 1200), 0, -6), (MH(i, 1.05*r, .28), .002, -1), (seg(speed(slap, .95*r), .07, .0005, .05), 0, -1), (chiado(.22, 440+i, 900, 6000), .03, -9))
RVOZ = [('3-118487-A', 1.), ('5-259514-A', .8), ('4-155650-A', .85), ('2-87795-A', .9)]
def gente(id, pt, en, r, s):
    bicho(id, pt, en, lambda x: x,
          [transm(fala('3-142604-A', 0, .85*r, .45), s), transm(lay(1.2, (fade(n1(bpf(speed(esc('4-205526-A', 80), .95*r)[int(.3*SR):int(1.4*SR)], 200, 2600)), .2, .3), 0, 0)), s+2, -20)],
          [transm(fala('5-202795-A' if i else '1-63679-A', 0, .9*r, .28, [1.2, .9]), s+4+i) for i in (0, 1)],
          transm(lay(1.4, (fala('4-154443-A', 0, .72*r, .8, [1.1, .6]), 0, 0), (chia(.6, s+6, -6), .75, 0)), s+6, -12), (-22, -16, -15), ('fala no rádio', 'talks over the radio'),
          alert=([transm(lay(1., (fala('4-181599-A', i, .78*r, .18, [1, 1.2]), 0, 0), (fala('4-181599-A', i+1, .84*r, .22, [1.2, .9]), .24, 0)), s+8+i, -15) for i in range(2)], 'dá o alarme', 'raises the alarm', -14, {'dist': 48}),
          cut=([casco(macarico(1.7, s+10+i), 3600) for i in range(2)], 'corta o casco', 'cuts the hull', -17, {'dist': 24}),
          shoot=([casco(rebite(i+s, r), 4200) for i in range(3)], 'dispara rebites', 'fires rivets', -11, {'dist': 48}),
          swing=([lay(.5, (fade(n1(bpf(speed(esc('1-29532-A', 100), 1.8+.2*i)[int((.4+i*.4)*SR):int((.4+i*.4)*SR)+int(.3*SR)], 200, 2200))*np.hanning(int(.3*SR)).astype('f4'), .02, .1), 0, 0), (MH(i, 1.4, .1), .12, -10)) for i in range(3)], None, None, -20))
gente('raider', 'Saqueador', 'Raider', 1., 450)
gente('raider_captain', 'Líder dos Saqueadores', 'Raider Captain', .84, 480)

# ===== esquife remendado: um cilindro falhando
def motor_velho(L=8., rpm=10.):
    n = int(L*SR); o = np.zeros(n, 'f4'); r = np.random.default_rng(5); ps_ = [n1(lpf(speed(BDZ, .8+.1*j), 420)[:int(.16*SR)]) for j, BDZ in enumerate(PELE['bumbo'][:4])]; es = [n1(bpf(speed(ev('4-186936-A', j, .16, hp=60), .7), 90, 2400)) for j in range(4)]; k = int(L*rpm)
    for i in range(k):
        c = i % 4; falha = c == 2; p = int((i/rpm+(.012 if falha else 0)+r.normal(0, .0025))*SR); g = .28 if falha and (i//4) % 3 else 1.; g *= r.uniform(.85, 1.1)
        for x, a in ((ps_[c], .8), (es[c], .75)): x = fade(x, .001, .04); np.add.at(o, (p+np.arange(len(x))) % n, x*g*a)
    ruido = R(cfilt(tex(esc('4-186938-A', 60), L, 7, .7, .6, False), 90, 2600), -25)+R(cfilt(tex(esc('4-107122-A', 100), L, 9, .4, .4, False), 200, 1800), -34)
    return sat(R(o, -17)+ruido, 1.4)
B = 'entity.raider_skiff.'
put(B+'engine', cfilt(motor_velho(), 40, 3000), 'Esquife dos saqueadores', 'Raider skiff', loop=True, lf=-17, dist=64, why='Laço. Pitch 0,85 a 1,25 pela velocidade. Um dos quatro cilindros falha.')
put(B+'radio', [transm(lay(1.8, *[(fala(k, 0, q, L), t, 0) for k, q, L, t in l]), 500+i, -13) for i, l in enumerate([[('4-181599-A', .8, .2, 0), ('3-142604-A', .8, .35, .3), ('4-155650-B', .85, .3, .75)], [('4-164243-A', .85, .9, 0)], [('5-263775-A', .8, .25, 0), ('5-259514-A', .8, .6, .35)]])], 'Rádio dos saqueadores', 'Raider radio chatter', db_=-18, dist=48)
put(B+'shoot', [casco(lay(.9, (rebite(i, .7), 0, 0), (rebite(i+2, .74), .085, -1), (grave(corpo('bumbo', .9, .3, 500)), 0, -3)), 3800) for i in range(3)], 'Esquife dispara', 'Raider skiff fires', db_=-10, dist=64)
put(B+'hurt', [casco(lay(1.3, (MH(i, .6, .7), 0, 0), (pedra(i, .9, .25), 0, -4), *fila([chispa(j) for j in range(6)], .05, -6, seed=510+i)), 2800) for i in range(3)], 'Esquife atingido', 'Raider skiff hit', db_=-13, dist=48)
put(B+'death', casco(lay(4.5, (grave(speed(BD, .75), 2.4), 0, 0), (hit('5-160614-A')[:int(1.6*SR)], 0, -1), *fila([MH(j, .4+.09*j, .8) for j in range(6)], .24, -3, -1, .4, seed=515), (fade(speed(n1(motor_velho(3.)), np.linspace(1., .25, int(2.4*SR)).astype('f4')), .01, .9), .1, -5), (chama(2.5, 516, 80, 2600), .3, -9)), 2600), 'Esquife se despedaça', 'Raider skiff breaks apart', db_=-8, dist=128)

# ===== naufrago: respiracao cansada dentro do capacete
capacete = lambda x: rm(peq(peq(bpf(x, 140, 3000), 700, 5, 1.6), 1900, 3, 2.5), .16, .3, size=.18)
def ar_(k, a, L, r=.9): x = speed(esc(k, 90), r); return fade(n1(bpf(x[int(a*SR):int((a+L)*SR)], 180, 2800)), L*.25, L*.45)
bicho('castaway', 'Náufrago', 'Castaway', capacete,
      [lay(3.6, (ar_(k, .2, 1.2), 0, -3), (ar_(q, .3, 1.5, .8), 1.5, 0)) for k, q in [('1-18631-A', '3-108160-A'), ('3-112557-A', '4-205526-B'), ('2-95567-A', '3-166125-A')]],
      [n1(fala('1-63679-A' if i else '5-202795-A', 0, 1., .35)) for i in (0, 1)],
      lay(3.4, (ar_('3-112557-B', .2, 1.), 0, -2), (ar_('4-205526-A', .3, 2., .6), 1.2, 0)), (-24, -17, -19), ('respira com dificuldade', 'breathes heavily'))
dump('perigos')
print(len(REG), 'eventos', len(INFO), 'arquivos')
