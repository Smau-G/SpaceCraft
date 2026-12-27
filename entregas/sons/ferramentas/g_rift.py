# incursao: dois mundos no mesmo ceu. Tudo nasce de pedra, trovao, metal com arco e cordas graves; a maquina e feita de aneis (pratos com arco) e um coracao.
from g_perigos import *
REG.clear(); PT.clear(); EN.clear(); INFO.clear()
SRn = lambda s: int(s*SR)
TROV = cat('5-156999-B', '5-156999-C', '5-156999-D'); TERRA = cat('3-94344-A', '4-117627-A', hp=60)
CY = [one(VC+f'Idiophones/Struck Idiophones/Suspended Cymbal 1/susCymb1_bow_{i}.wav', 40) for i in (7, 13, 17, 20)]
GONG = one(VC+'Idiophones/Struck Idiophones/Gong 1/gong_scrape_mf.wav')
ceu = lambda x, rt=5.5, w=.6: rev(x, rt, w, size=2.8, bright=2600, lowcut=40, pre=.05)
def onda(D, s, f0=.3, amt=.5, lo=.2, hi=2.4):
    n = SRn(D); f = np.fft.rfftfreq(n, 1/SR); z = np.fft.irfft(np.fft.rfft(np.random.default_rng(s).standard_normal(n))*((f < f0) & (f > 0)), n); return np.clip(1+amt*z/z.std(), lo, hi)[:, None].astype('f4')
def leito(x, D, s, g, lo, hi, gr=2.4, f=.85): return setrms(cfilt(tex(x, D, s, gr, f), lo, hi), g)
def varre(x, L, pts, a=.02, b=.3):
    """toca uma gravacao com o tom correndo por uma curva (tempo, velocidade)"""
    n = SRn(L); r = np.interp(np.arange(n)/SR, [p[0] for p in pts], [p[1] for p in pts]).astype('f4'); k = int(np.ceil(r.sum()/len(x)))+1; return fade(n1(speed(np.tile(x, k), r)[:n]), a, b)
def solto(D, evs, n, s, g, rt=3., wet=.7):
    """acontecimentos espalhados dentro de um laco, com a cauda dando a volta"""
    r = np.random.default_rng(s); N = SRn(D); b = np.zeros((N, 2), 'f4')
    for i in range(n):
        x = pan(n1(evs[r.integers(len(evs))])*r.uniform(.35, 1), r.uniform(-.8, .8)); p = int((i+r.uniform(.1, .9))*N/n); np.add.at(b, (p+np.arange(len(x))) % N, x[:N])
    b = rev(b, rt, wet, circ=True, size=2.2, bright=2400); return b*(db(g)/np.abs(b).max())

# ===== o ceu
put('rift.pulse', [ceu(lay(5, (grave(speed(BDS_, .5+.05*i), 2.6), .25, 0), (varre(GONG, 1.6, [(0, .9), (.25, .35), (1.6, .2)], .2, 1.2), 0, -4), (fade(n1(lpf(speed(esc(k), .5), 500)[:SRn(3.2)]), .02, 2.4), .24, -3), (range_(i, .3, 1.6), .3, -9)), 4.5, .5) for i, (k, BDS_) in enumerate([('5-156999-B', BD), ('4-161519-A', PELE['bumbo'][9]), ('3-144891-A', PELE['bumbo'][10])])],
    'O céu dá um tranco', 'The sky lurches', db_=-11, stereo=True, why='O tranco cai aos 0,25 s.')
put('rift.crack', [ceu(lay(3, (n1(speed(ev(k, 0, 1.2, hp=80), .32)), 0, 0), *fila([gelo(j+i, .42, .3) for j in range(7)], .1, -4, -1, .6, seed=600+i), (fade(n1(lpf(speed(esc('5-156999-A'), .8), 1800)[:SRn(1.8)]), .002, 1.4), .02, -4), (corpo('bumbo', .6, .6, 420), 0, -4)), 4., .45) for i, k in enumerate(['2-173559-A', '4-212698-A', '3-203375-A'])],
    'O céu racha', 'The sky cracks', db_=-10, stereo=True)
D = 30
# dois mundos: dois roncos em alturas vizinhas, um de cada lado, que batem entre si
mundo = lambda src, r, s, lado: pan(setrms(cfilt(tex(speed(src, r), D, s, 3., .9, False), 28, 260), -24), lado)
put('rift.approach', leito(TROV, D, 1, -25, 24, 150)*onda(D, 2, .12, .35)+mundo(GONG, .30, 3, -.75)*onda(D, 4, .1, .4)+mundo(GONG, .318, 5, .75)*onda(D, 6, .1, .4)+leito(CY[1], D, 7, -40, 180, 900, 3.)*onda(D, 8, .15, .7)+solto(D, [range_(i, .26, 2.) for i in range(3)], 5, 9, -21),
    None, None, loop=True, stereo=True, lf=-24, why='Laço de 30 s: ronco de dois mundos perto. O volume sobe a cada dia.')
D = 10
put('rift.debris', leito(TERRA, D, 11, -24, 90, 2600, .25, .35)*onda(D, 12, .5, .5)+leito(TROV, D, 13, -30, 28, 160)+leito(cat('3-117504-A', '5-179496-A', hp=60), D, 14, -31, 150, 1600)*onda(D, 15, .3, .4)+solto(D, [pedra(i, .55, .5) for i in range(5)]+[gelo(i, .5, .3) for i in range(3)], 11, 16, -15, 1.6, .4),
    'O chão se solta', 'The ground tears loose', loop=True, stereo=True, lf=-21, why='Laço de 10 s: terra e pedras subindo.')
put('rift.contact', ceu(lay(9, (varre(GONG, 2.2, [(0, .15), (2.1, .9), (2.2, .9)], 1.6, .06), 0, -6), (grave(speed(BD, .5), 3.), 2.2, 0), (grave(speed(PELE['bumbo'][8], .42), 2.6), 2.32, -3), (fade(n1(speed(hit('5-156999-A', 5), .5)[:SRn(6)]), .003, 4.5), 2.2, -1), *[(range_(j, .24+.03*j, 2.6), 2.3+.7*j, -4-j) for j in range(4)], *fila([pedra(j % 6, .4+.04*(j % 5), .7) for j in range(12)], .42, -6, -.5, .7, seed=620), (varre(CY[3], 5, [(0, .5), (5, .16)], .01, 3.5), 2.25, -9)), 6., .5),
    'Os mundos se tocam', 'The worlds touch', db_=-7, stereo=True, why='O toque cai aos 2,2 s.')
D = 20
put('rift.collision', sat(leito(FOGO, D, 21, -21, 40, 700, 1.4, .6)*onda(D, 22, .4, .4)+leito(TROV, D, 23, -19, 25, 200)+leito(speed(TERRA, .4), D, 24, -24, 60, 1500, .6, .5)*onda(D, 25, .5, .5)+leito(VAPOR, D, 26, -36, 400, 4500, 1.), 1.3)+solto(D, [range_(i, .28+.03*i, 1.8) for i in range(3)]+[pedra(i, .38, .9) for i in range(4)], 14, 27, -12, 3.5, .6)+leito(CY[2], D, 28, -35, 120, 900, 3.)*onda(D, 29, .2, .6),
    'Rocha derretendo', 'Rock melting', loop=True, stereo=True, lf=-17, why='Laço de 20 s.')
# clarao: um clarao de prato que nasce antes do ataque, o estouro, e o corte seco para o nada
fl_ = lay(5, (varre(CY[0], 1.1, [(0, .5), (1.05, 1.5), (1.1, 1.5)], .9, .01), 0, -5), (varre(GONG, 1.1, [(0, .3), (1.1, 1.3)], .9, .01), 0, -5), (grave(speed(BD, .55), 3.), 1.1, 0), (fade(n1(speed(hit('5-160614-A', 3), .5)[:SRn(3)]), .002, 2.), 1.1, -1), (chiado(3., 630, 200, 7000), 1.1, -7), (varre(CY[1], 3.4, [(0, 1.1), (3.4, .7)], .002, .8), 1.1, -6))
fl_ = ceu(fl_, 4., .4)[:SRn(4.35)]; fl_ = np.concatenate([fade(fl_, 0, .045), np.zeros((SRn(.65), 2), 'f4')])
put('rift.flash', fl_, 'Clarão', 'Flash', db_=-6, stereo=True, why='Clarão aos 1,1 s; corta seco para silêncio aos 4,35 s. Deixe uns 4 s sem nenhum outro som.')
im = ceu(lay(4, (grave(speed(BD, .5), 2.6), 0, 0), (fade(n1(speed(hit('5-156999-E', 4), .6)[:SRn(3.2)]), .003, 2.), 0, -2), (varre(CY[3], 3, [(0, .9), (3, .5)], .01, 2.), 0, -5), (range_(0, .3, 2.), .2, -5)), 5., .7)[:SRn(3.9)][::-1].copy()
im = im*edb([(0, -30), (2.6, -7), (3.8, 0), (3.9, 0)], len(im))[:, None]
put('rift.implosion', np.concatenate([fade(im, .3, .012), np.zeros((SRn(.1), 2), 'f4')]), 'Tudo é sugado', 'Everything is pulled in', db_=-8, stereo=True, why='Tudo ao contrário, corta seco aos 3,9 s: o buraco negro nasce no silêncio.')
def acorde(ns, L, a=1.6, seed=0):
    o = Mix(L+3)
    for i, n in enumerate(ns): o.add(voice(midi(n), L, .8, 'u', 'a', True, 2.6, a, seed+i), .1*i, -6, [-.5, .4, -.15, .55, 0][i % 5]); o.add(I('cello' if midi(n) < 57 else 'viola' if midi(n) < 67 else 'violin').note(midi(n), L, .5, 2.6, a), .1*i, -9, [.4, -.5, .2, -.3, 0][i % 5])
    return o.b
put('rift.repel', ceu(lay(8.4, (range_(1, .3, 2.), 0, -4), (fade(n1(lpf(speed(esc('5-156999-C'), .6), 400)[:SRn(5)]), .3, 4), 0, -3), (n1(acorde(['D2', 'A2', 'D3'], 2.4, .5, 640)), .2, -5), (n1(acorde(['G2', 'D3', 'B3', 'F#4', 'A4'], 4.2, 1.2, 645)), 2.6, 0), (varre(CY[2], 5, [(0, .5), (5, .9)], 2., 2.6), 2., -13)), 6., .5),
    'O outro mundo vai embora', 'The other world drifts away', db_=-13, stereo=True, why='Alívio: o acorde maior abre aos 2,6 s.')
D = 35
wv = [one(f, 60) for f in sorted(glob.glob(VC+'Idiophones/Struck Idiophones/Vibraphone/Bowed/*.wav'))]
put('rift.wormhole_cross', leito(GONG, D, 31, -28, 30, 260, 3.)*onda(D, 32, .15, .4)+leito(speed(CY[0], .5), D, 33, -31, 150, 1800, 3.)*onda(D, 34, .25, .7)+leito(cat('5-235956-A', '3-117504-A', hp=60), D, 35, -30, 90, 1400, 2.)*onda(D, 36, .5, .6)+solto(D, [fade(n1(speed(x, r))[:SRn(5)], 1.6, 2.6) for x, r in zip(wv[::3], (.5, .75, .5, 1., .75))], 10, 37, -20, 6., 1.)+solto(D, [fade(n1(speed(x, .5))[:SRn(2.5)][::-1].copy(), .8, .05) for x in wv[1::4]], 6, 38, -23, 5., .9),
    None, None, loop=True, stereo=True, lf=-21, why='Laço de 35 s, a travessia inteira.')

# ===== a maquina e o que a para (mono, com posicao)
gira = lambda D, s, r, hz_, lo, hi, g: setrms(cfilt(tex(speed(CY[s % 4], r), D, 40+s, 2., .9, False), lo, hi), g)*(.55+.45*np.sin(2*np.pi*np.round(hz_*D)/D*np.arange(SRn(D))/SR+s)).astype('f4')
put('machine.incursor_heartbeat', rm(lay(2, (grave(speed(PELE['bumbo'][9], .62), 2.8), 0, 0), (MH(1, .35, .9), .0, -8), (grave(speed(PELE['bumbo'][8], .52), 2.6), .34, -2), (MH(4, .3, 1.), .34, -10), (seg(did('Sus2_Main', .5)[SR:], 1.3, .1, .8), .3, -13)), 1.8, .3, size=1.4)[:SRn(3)],
    'Batida do Incursor', 'Incursor heartbeat', db_=-10, dist=96, why='Duas batidas, em 0 e 0,34 s. Pitch sobe com a carga.')
put('machine.incursor_loop', gira(8, 0, .3, .5, 60, 900, -20)+gira(8, 1, .42, .75, 120, 1600, -23)+gira(8, 2, .6, 1.25, 250, 3000, -29)+setrms(cfilt(tex(speed(GONG, .3), 8, 47, 2., .9, False), 30, 200), -20), 'Anéis do Incursor giram', 'Incursor rings spin', loop=True, lf=-18, dist=96, why='Laço de 8 s: três anéis em velocidades diferentes.')
put('machine.incursor_fire', rev(lay(7, (varre(CY[1], 2., [(0, .3), (2, 1.8)], 1.4, .02), 0, -4), (varre(did('Sus2_Main', .6), 2., [(0, .5), (2, 1.6)], 1.4, .02), 0, -4), (grave(speed(BD, .6), 3.), 2., 0), (fade(n1(speed(hit('5-160614-B', 3), .55)[:SRn(2.6)]), .002, 1.8), 2., -2), (varre(CY[3], 4.4, [(0, .8), (4.4, .72)], .01, 1.4)*(.8+.2*np.sin(2*np.pi*31*np.arange(SRn(4.4))/SR)).astype('f4'), 2., -2), (seg(varre(did('Sus2_Main', 1.), 4.4, [(0, .8), (4.4, .7)]), 4.4, .01, 1.4), 2., -3), (chiado(4., 660, 200, 5000), 2., -11)), 4., .35, size=2),
    'O Incursor dispara', 'The Incursor fires', db_=-6, dist=256, why='Carrega 2 s; o feixe sai aos 2,0 s e fica até perto dos 6 s.')
vd = lambda i, r: speed(vid[i][SR:], r)
put('machine.displacer_loop', setrms(cfilt(tex(vd(0, .5), 8, 51, 3., .9, False), 120, 2600), -21)+setrms(cfilt(tex(vd(1, .4995*2**(4/12)/1.0), 8, 52, 3., .9, False), 150, 2600), -25)*(.7+.3*np.sin(2*np.pi*.25*np.arange(SRn(8))/SR)).astype('f4')+setrms(cfilt(tex(esc('3-182710-A'), 8, 53, 2., .9, False), 50, 300), -31),
    'Teleportador ressoa', 'Displacer resonates', loop=True, lf=-23, dist=64, why='Laço de 8 s, calmo e vidrado.')
put('machine.displacer_arm', rm(lay(4, *[(seg(vd(j % 2, .35*2**(q/12)), 3.6-.6*j, .25, 1.4), .6*j, -4+j) for j, q in enumerate((0, 7, 12, 16))], (MH(2, .55, .7), 0, -6), (MH(5, .8, .4), 2.4, -7), (grave(corpo('bumbo', .8, .4, 400)), 2.4, -6)), 2.5, .4, size=1.4),
    'Teleportador armado', 'Displacer armed', db_=-13, dist=64, why='Quatro notas que se empilham; trava aos 2,4 s.')
put('machine.siphon_loop', setrms(cfilt(tex(speed(VAPOR, .5), 6, 61, .8, .9, False), 180, 2600), -24)*(.75+.25*np.sin(2*np.pi*.5*np.arange(SRn(6))/SR)).astype('f4')+setrms(cfilt(tex(speed(GONG, .5), 6, 62, 2., .9, False), 50, 420), -21)+gira(6, 3, .5, 1., 200, 1800, -28), 'Sifão suga', 'Siphon draws', loop=True, lf=-21, dist=48, why='Laço de 6 s.')
put('machine.heart_place', rm(lay(1.2, (MH(0, .7, .5), 0, 0), (grave(corpo('bumbo', .75, .5, 420)), .03, -2), (seg(vd(0, .3), .9, .02, .6), .06, -7)), 1.2, .3, size=.8), 'Coração encaixado', 'Heart set in place', db_=-13, dist=32)
dump('rift')
print(len(REG), 'eventos', len(INFO), 'arquivos')
