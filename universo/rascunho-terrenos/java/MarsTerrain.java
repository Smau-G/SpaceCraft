package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Marte: mesas em degraus, Vales Marineris, dunas em meia-lua, lagos secos, calotas em espiral e o Monte Olimpo. */
final class MarsTerrain extends Terrain {
    private static final int DUNES = 0, CANYON = 1, POLAR = 2, VOLCANIC = 3, LAKE = 4;
    /** Vulcoes: x, z, raio, topo, raio da caldeira. O primeiro e o Olimpo; os outros, os tres montes de Tharsis. */
    private static final double[][] VOLCANOES = {
        {-3500, -950, 540, 310, 98}, {-2550, -620, 215, 208, 44}, {-2820, -180, 240, 222, 50}, {-3080, 260, 215, 204, 46}};
    private static final int BANDS = 40;

    private final int sand, sandstone, rock, basalt, clay, dry, packed, crust, opal;
    private final int[] layer = new int[4];
    /** Camadas da rocha, iguais no planeta todo: em cada y, onde comeca e termina a camada e qual bloco. */
    private final int[] bandLo = new int[512], bandHi = new int[512], bandBlock = new int[512];
    private final Noise land, mesa, mesaTall, warpA, warpB, fine, duneMask, duneWarp, polarEdge, spiral, cave, caveY, flow, crack, dust;
    private final Craters lakes, craters;
    private final Paths canyons;

    MarsTerrain(Body b) {
        super(b);
        sand = block("mars_sand"); sandstone = block("mars_sandstone"); rock = block("mars_rock"); basalt = block("mars_basalt");
        clay = block("mars_clay"); dry = block("mars_dry_ice"); packed = block("minecraft:packed_ice", 0x8DB4FA);
        crust = block("perchlorate_crust", 0xE8D8C8); opal = block("mars_opal_ore", 0xE8E0E0);
        int[] shade = {0x7A3420, 0xA84E2C, 0xD8986A, 0x4A2018};
        for (int i = 0; i < 4; i++) layer[i] = block("mars_layered_rock[layer=" + i + "]", shade[i]);
        land = new Noise(seed + 1, circ, 1700, 4, 0.5);
        mesa = new Noise(seed + 2, circ, 430, 4, 0.46);
        mesaTall = new Noise(seed + 3, circ, 900, 2, 0.5);
        warpA = new Noise(seed + 4, circ, 88, 3, 0.5);
        warpB = new Noise(seed + 5, circ, 88, 3, 0.5);
        fine = new Noise(seed + 6, circ, 26, 2, 0.5);
        duneMask = new Noise(seed + 7, circ, 760, 3, 0.5);
        duneWarp = new Noise(seed + 8, circ, 240, 2, 0.5);
        polarEdge = new Noise(seed + 9, circ, 420, 4, 0.5);
        spiral = new Noise(seed + 10, circ, 520, 3, 0.5);
        cave = new Noise(seed + 11, circ, 74, 2, 0.5);
        caveY = new Noise(seed + 12, circ, 160);
        flow = new Noise(seed + 13, circ, 60, 3, 0.5);
        crack = new Noise(seed + 14, circ, 190, 2, 0.45);
        dust = new Noise(seed + 15, circ, 150, 5, 0.5);
        strata();
        lakes = new Craters(seed + 20, circ, 8192, 640, (c, r) -> {
            if (r.getAsDouble() > 0.62 || Math.abs(c.z) > 2150) return false;
            c.r = 150 + 190 * r.getAsDouble();
            if (nearCanyon(c.x, c.z) > 0 || volcano(c.x, c.z) < 1.9) return false;
            return true;
        });
        craters = new Craters(seed + 21, circ, 8192, 250, (c, r) -> {
            if (r.getAsDouble() > 0.42) return false;
            c.r = 26 + 96 * Math.pow(r.getAsDouble(), 2.2);
            c.age = r.getAsDouble();
            c.complex = c.r > 55;
            c.depth = Math.min(34, c.r * 0.36 * (1 - 0.5 * c.age));
            c.rim = c.depth * 0.28;
            return volcano(c.x, c.z) > 1.4 && nearCanyon(c.x, c.z) < 0.6 && Math.abs(c.z) < 2300;
        });
        canyons = makeCanyons();
    }

    private void strata() {
        Random r = new Random(seed ^ 0x57A7A);
        int[] order = {0, 1, 2, 1, 5, 3, 1, 4, 0, 2, 5, 1, 0, 3, 4, 1};
        int y = -70, k = 0;
        while (y < 420) {
            int t = 4 + r.nextInt(4), o = order[k++ % order.length];
            for (int i = 0; i < t; i++) {
                int j = y + i + 80;
                if (j >= 512) break;
                bandLo[j] = y; bandHi[j] = y + t;
                // filete fino no topo de cada camada desenha a linha de sombra do paredao
                int b = o < 4 ? layer[o] : o == 4 ? sandstone : rock;
                if (i == t - 1 && o != 3) b = o == 2 ? layer[1] : layer[0];
                bandBlock[j] = b;
            }
            y += t;
        }
    }

    private int band(int y) { return bandBlock[Math.max(0, Math.min(499, y + 80))]; }

    /** Transforma uma encosta continua em degraus: patamar quase plano e depois parede. */
    private double terrace(double u, double wall) {
        int i = Math.max(0, Math.min(499, Noise.floor(u) + 80));
        double lo = bandLo[i], hi = bandHi[i], f = (u - lo) / (hi - lo);
        f = f < 1 - wall ? f / (1 - wall) * 0.12 : 0.12 + (f - 1 + wall) / wall * 0.88;
        return lo + f * (hi - lo);
    }

    /** Distancia normalizada ao vulcao mais proximo (1 = base). */
    private double volcano(double x, double z) {
        double best = 9;
        for (double[] v : VOLCANOES) best = Math.min(best, Math.hypot(wrapDx(x - v[0]), z - v[1]) / v[2]);
        return best;
    }

    private static double mainZ(double x) { return 330 + 150 * Math.sin(x / 620) + 60 * Math.sin(x / 233 + 1); }

    /** 1 junto do canion principal, caindo a 0: o planalto sobe perto dele. */
    private double nearCanyon(double x, double z) {
        x = wrapDx(x);
        return step(-2750, -2100, x) * step(2750, 2100, x) * step(900, 380, Math.abs(z - mainZ(x)));
    }

    private Paths makeCanyons() {
        Paths p = new Paths(circ, 2600);
        Random r = new Random(seed ^ 0xCA17);
        List<Paths.Node> main = new ArrayList<>();
        for (double x = -2350; x <= 2350; x += 40) {
            double taper = Math.min(1, Math.min(x + 2350, 2350 - x) / 500 + 0.25);
            double w = (118 + 38 * Math.sin(x / 310) + 22 * Math.sin(x / 127)) * taper;
            main.add(new Paths.Node(x, mainZ(x), w, 4 + 8 * Math.sin(x / 400) + (1 - taper) * 70, 1));
        }
        p.add(main);
        // vales irmaos ao norte e ao sul, como Ophir e Coprates
        for (int s = 0; s < 3; s++) {
            List<Paths.Node> l = new ArrayList<>();
            double x0 = new double[] {-900, 300, -1700}[s], x1 = x0 + new double[] {900, 1100, 700}[s], off = new double[] {-300, 290, 280}[s];
            for (double x = x0; x <= x1; x += 40) {
                double q = (x - x0) / (x1 - x0), taper = Math.pow(Math.sin(Math.PI * Math.min(1, Math.max(0, q * 0.96 + 0.02))), 0.5);
                l.add(new Paths.Node(x, mainZ(x) + off * (0.75 + 0.25 * taper) + 22 * Math.sin(x / 90), 20 + 58 * taper, 24 + 60 * (1 - taper), 0.8));
            }
            p.add(l);
        }
        // afluentes saindo da borda, afinando ate sumir no planalto
        for (int i = 0; i < 26; i++) {
            double x = -2200 + 4400 * (i + r.nextDouble()) / 26, side = i % 2 == 0 ? 1 : -1, z = mainZ(x) + side * 60;
            walk(p, r, x, z, side * (Math.PI / 2 + (r.nextDouble() - 0.5) * 0.9), 34 + r.nextDouble() * 26, 0.2, 8 + r.nextInt(15), 12);
        }
        // canions solitarios pelo resto do planeta
        for (int i = 0, n = 0; i < 300 && n < 30; i++) {
            double x = r.nextDouble() * circ, z = (r.nextDouble() - 0.5) * 4100;
            if (nearCanyon(x, z) > 0 || volcano(x, z) < 1.7) continue;
            walk(p, r, x, z, r.nextDouble() * 6.28, 26 + r.nextDouble() * 34, 0.35, 26 + r.nextInt(40), 26);
            n++;
        }
        p.build(1.35, 34);
        return p;
    }

    private void walk(Paths p, Random r, double x, double z, double a, double w, double end, int len, double y) {
        List<Paths.Node> l = new ArrayList<>();
        double turn = 0;
        for (int k = 0; k < len; k++) {
            double q = k / (double) (len - 1), f = lerp(1, end, q);
            if (y > 20) f *= Math.pow(Math.sin(Math.PI * (0.06 + 0.88 * q)), 0.6);
            l.add(new Paths.Node(x, z, Math.max(7, w * f * (0.72 + 0.56 * r.nextDouble())), y + 78 * q * q, 0));
            turn = turn * 0.6 + r.nextGaussian() * 0.17;
            a += turn;
            x += Math.cos(a) * 28; z += Math.sin(a) * 28;
            if (volcano(x, z) < 1.2) break;
        }
        if (l.size() > 5) p.add(l);
    }

    @Override protected void sample(double x, double z, Column c) {
        double az = Math.abs(z), wx = warpA.at(x, z), wz = warpB.at(x, z);
        c.sd = wx;
        double e = land.at(x, z), near = nearCanyon(x, z);
        double cap = step(2470, 2515, az + polarEdge.at(x, z) * 190 + wx * 22 + spiral.at(x, z) * 40);
        double vol = volcano(x + wx * 16, z + wz * 16);

        // planicie e mesas
        double dm = duneMask.at(x, z);
        double u = 97 + e * 20 + near * 30, plain = u;
        double m = mesa.at(x + wx * 14, z + wz * 14) + near * 0.10 - 0.05, tall = 26 + 20 * step(-0.3, 0.5, mesaTall.at(x, z));
        double quiet = Math.max(cap, step(1.6, 1.15, vol));
        double up = step(0.05, 0.125, m) * tall + step(0.27, 0.34, m) * 18 + step(-0.10, 0.05, m) * 7;
        up *= 1 - quiet;
        u += up + fine.at(x, z) * 1.5;
        c.biome = up > 5.5 || near > 0.55 ? CANYON : DUNES;
        c.sa = up;

        double flat = 1;
        double[] acc = {u, 0, 9};
        double xw = x + wx * 12; xw = xw < 0 ? xw + circ : xw >= circ ? xw - circ : xw;
        if (cap < 1) {
            craters.near(xw, z + wz * 12, (k, t, dx, dz) -> {
                double f = 1 - quiet;
                acc[0] += Craters.profile(k, t) * f;
                if (t < 1.1) acc[1] = Math.max(acc[1], step(1.1, 0.7, t) * f);
            });
            lakes.near(xw, z + wz * 12, (k, t, dx, dz) -> { if (t < acc[2]) acc[2] = t; });
            if (acc[2] < 9) acc[2] = Math.max(0.05, acc[2] + (polarEdge.at(x, z) * 0.62 + mesa.at(x, z) * 0.30 + 0.14) * step(0.1, 0.6, acc[2]));
        }
        u = acc[0];

        // lago seco: margens em praias antigas e fundo de argila
        double lake = acc[2];
        if (lake < 1.25 && quiet < 1) {
            double shore = step(0.80, 1.22, lake + fine.at(x, z) * 0.02), bed = 76 + e * 8;
            u = lerp(bed + fine.at(x, z) * 0.35, u, shore);
            flat = step(1.0, 1.25, lake);
            if (lake < 0.93) { c.biome = LAKE; c.sb = lake; }
        }

        // canions: paredes em patamares, com contrafortes e morros-testemunho no fundo
        Paths.Hit[] hits = new Paths.Hit[8];
        double t9 = 99, hw = 0, rim = u, nook = (wx * wz * 0.35 + (crack.ridge(x, z) - 0.35) * 0.38);
        int nh = canyons.all(x + wx * 20 + fine.at(x, z) * 2, z + wz * 20, hits);
        for (int i = 0; i < nh; i++) {
            Paths.Hit hit = hits[i];
            if (hit.t > 1.35) continue;
            double t, big = step(30, 90, hit.w);
            t = hit.t + nook * (0.35 + 0.65 * big) * step(0.1, 0.5, hit.t);
            if (t < 1.02) {
                double f;
                if (t < 0.30) f = 1; else if (t < 0.46) f = lerp(1, 0.66, (t - 0.30) / 0.16); else if (t < 0.58) f = lerp(0.66, 0.60, (t - 0.46) / 0.12);
                else if (t < 0.74) f = lerp(0.60, 0.24, (t - 0.58) / 0.16); else if (t < 0.88) f = lerp(0.24, 0.18, (t - 0.74) / 0.14);
                else f = lerp(0.18, 0, Math.min(1, (t - 0.88) / 0.12));
                double butte = big * step(0.30, 0.44, mesa.at(z * 2.2 + 777, x * 2.2)) * step(0.0, 0.1, t) * 0.55;
                double floor = Math.min(rim - 24, hit.y), v = lerp(rim, floor, f * (1 - butte * step(0.5, 0.2, t)));
                if (t < 0.34) v += Math.max(0, warpA.at(x + 400, z)) * 5;
                u = Math.min(u, v);
                c.biome = CANYON;
                c.sc = 1;
            }
            flat = Math.min(flat, step(1.05, 1.35, t));
            if (t < t9) { t9 = t; hw = hit.w; }
        }
        double t = t9;
        c.se = t;

        // degraus so onde ha encosta de rocha; a areia continua lisa
        double rocky = Math.max(step(3, 9, up), Math.max(t < 1.1 ? 1 : 0, acc[1]));
        double lakeSteps = lake < 1.25 && lake > 0.78 ? 0.8 : 0;
        double st = Math.max(rocky, lakeSteps) * (1 - quiet);
        if (st > 0) u = lerp(u, terrace(u, 0.30), st);

        // dunas em meia-lua, vento de oeste
        double dn = step(-0.16, 0.16, dm) * flat * (1 - quiet) * step(4, 0.5, up) * (1 - acc[1] * 0.4);
        if (t < 0.30 && hw > 60) dn = Math.max(dn, 0.55 * step(0.30, 0.18, t));
        if (dn > 0.02 && c.biome != LAKE) {
            double h = dunes(x, z, dn);
            u += h; c.ka = h > 0.4 ? 1 : 0;
        }

        if (vol < 1.6) u = volcanoes(x + wx * 9, z + wz * 9, u, c);
        if (cap > 0) u = polar(x, z, az, cap, u, c);

        if (c.biome == LAKE && lake < 0.86) {
            c.sb = 1;
            double cr = clayCrack(x + wx * 3, z + wz * 3);
            if (cr < 0.9) { u -= cr < 0.45 ? 2 : 1; c.ka = 3; }
            // fendas que descem ate a camada de opala
            double g = Math.abs(crack.at(x + 5000, z));
            if (g < 0.016 && lake < 0.72) { u = Math.max(9, u - 74 * step(0.016, 0.007, g)); c.ka = 4; }
        }
        c.h = u;

        // cavernas de sal: largas, baixas, com pilares
        double cv = cave.at(x, z);
        if (cv > 0.16 && c.ka != 4) {
            double y = 34 + caveY.at(x, z) * 16, open = Math.min(6.5, (cv - 0.16) * 24);
            if (y + open < u - 7) c.span(y - open * 0.45, y + open + fine.at(x, z));
        }
    }

    /** Barcanas: cada celula tem uma duna com lado de vento suave, face de queda ingreme e pontas para leste. */
    private double dunes(double x, double z, double amount) {
        double warp = duneWarp.at(x, z), n = Math.round(circ / 62), p = x * n / circ + z * 0.0024 + warp * 0.9, best = 0;
        int r0 = Noise.floor(p), wrapN = (int) n;
        for (int r = r0 - 1; r <= r0 + 1; r++) {
            int rr = Math.floorMod(r, wrapN);
            double q = z / 74 + Noise.rand(rr, 3, 61) + warp * 0.4;
            int c0 = Noise.floor(q);
            for (int c = c0 - 1; c <= c0 + 1; c++) {
                double v = q - c - 0.5 + (Noise.rand(rr, c, 62) - 0.5) * 0.3;
                if (v < -0.72 || v > 0.72) continue;
                double size = 0.55 + 0.45 * Noise.rand(rr, c, 63), s = v / (0.62 * (0.75 + 0.25 * size)), s2 = s * s;
                if (s2 >= 1) continue;
                double f = p - r - Noise.rand(rr, c, 64) * 0.3 - 0.42 * s2;
                if (f <= 0 || f >= 1) continue;
                double prof = f < 0.70 ? 0.35 * (f / 0.70) + 0.65 * step(0, 0.70, f) : Math.max(0, 1 - (f - 0.70) / 0.19);
                double h = 18 * size * prof * (1 - s2 * 0.85) * Math.sqrt(1 - s2);
                if (h > best) best = h;
            }
        }
        // com pouca areia sobram so as cristas: dunas isoladas no chao firme
        return Math.max(0, best - (1 - amount) * 6) * (0.6 + 0.4 * amount);
    }

    private double volcanoes(double x, double z, double u, Column c) {
        for (int i = 0; i < VOLCANOES.length; i++) {
            double[] v = VOLCANOES[i];
            double dx = wrapDx(x - v[0]), dz = z - v[1], d = Math.sqrt(dx * dx + dz * dz), t = d / v[2];
            if (t > 1.6) continue;
            double top = v[3], base = 96, a = Math.atan2(dz, dx);
            if (t > 1) {
                // campo de derrames em volta
                double lobes = 0.28 + 0.24 * Math.sin(a * 5 + i) * Math.sin(a * 3 + 1.7) + flow.at(x, z) * 0.2;
                double f = step(1 + lobes + 0.06, 1 + lobes, t);
                if (f > 0) { u = Math.max(u, lerp(u, 101 + flow.at(x, z) * 2, f)); if (f > 0.5) c.biome = VOLCANIC; }
                continue;
            }
            double cr = v[4] / v[2], s = Math.max(0, (t - cr) / (0.94 - cr));
            double scarp = i == 0 ? 34 : 9;
            double shape = Math.pow(1 - Math.min(1, s), 1.12), h = base + scarp * step(1.0, 0.94, t) + (top - base - scarp) * shape;
            // linguas de lava descendo: cristas radiais que se dividem perto da base
            double spread = 9 + (i == 0 ? 9 : 0), ribs = Math.sin(a * spread + flow.at(x, z) * 2.4 + d * 0.004) * 0.6 + Math.sin(a * spread * 2.3 + d * 0.011) * 0.4;
            h += ribs * 5 * step(0, 0.25, s) + flow.at(x, z) * 2.5 * step(0, 0.15, s);
            // frentes de derrame: degraus baixos e irregulares
            double q = (h + flow.at(x * 1, z) * 9) / 9, fr = q - Math.floor(q);
            if (s > 0.03) h += (fr < 0.75 ? -fr * 0.55 : -0.41 + (fr - 0.75) * 1.65) * 5;
            if (t < cr) {
                // caldeira plana, com dois pocos mais novos dentro
                double k = t / cr, floor = top - (i == 0 ? 40 : 18);
                h = lerp(floor, top, terraceWall((k - 0.80) / 0.20));
                double p1 = Math.hypot(dx - v[4] * 0.30, dz + v[4] * 0.22) / (v[4] * 0.36), p2 = Math.hypot(dx + v[4] * 0.36, dz - v[4] * 0.26) / (v[4] * 0.25);
                if (p1 < 1) h = Math.min(h, floor - 22 * step(1, 0.86, p1));
                if (p2 < 1) h = Math.min(h, floor - 12 * step(1, 0.84, p2));
                h += flow.at(x, z) * 0.8;
            }
            u = Math.max(u, h);
            c.biome = VOLCANIC; c.sb = s; c.ka = 0;
        }
        return u;
    }

    private static double terraceWall(double f) {
        if (f <= 0) return 0;
        if (f >= 1) return 1;
        double k = f * 3, i = Math.floor(k), r = k - i;
        return (i + (r < 0.4 ? r * 0.25 : 0.1 + (r - 0.4) * 1.5)) / 3;
    }

    private double polar(double x, double z, double az, double cap, double u, Column c) {
        double depth = Math.max(0, az - 2480), n = spiral.at(x, z);
        double p = 5 * x / circ + az / 215 + n * 0.55, f = p - Math.floor(p);
        // vales em espiral: um lado sobe suave, o outro e parede de camadas
        double trough = f < 0.72 ? 0 : f < 0.86 ? step(0.72, 0.86, f) : step(1, 0.86, f) ;
        trough = f < 0.62 ? 0 : f < 0.90 ? (f - 0.62) / 0.28 : 1 - (f - 0.90) / 0.10;
        double ice = 128 + 30 * step(0, 420, depth) + n * 6, deep = 30 * step(20, 160, depth);
        double h = ice - trough * deep;
        double st = trough > 0.01 ? 1 : cap < 1 ? 1 : 0;
        double res = lerp(Math.min(u, 118), h, cap);
        if (st > 0) res = terrace(res, 0.4);
        // sastrugi: ondinhas de neve talhadas pelo vento
        if (trough <= 0 && cap >= 1) res += Math.max(0, Math.sin(x * 0.21 + z * 0.13 + fine.at(x, z) * 3)) * 1.1;
        if (cap > 0.12) { c.biome = POLAR; c.ka = 0; c.sb = trough * step(40, 160, depth); c.sc = 0; }
        return res;
    }

    /** Distancia, em blocos, ate a rachadura da argila (Voronoi de placas). */
    private double clayCrack(double x, double z) {
        double s = circ / Math.round(circ / 13), u = x / s, v = z / s, a = 99, b = 99;
        int i = Noise.floor(u), j = Noise.floor(v), n = (int) Math.round(circ / 13);
        for (int q = j - 1; q <= j + 1; q++) for (int p = i - 1; p <= i + 1; p++) {
            int w = Math.floorMod(p, n);
            double dx = p + 0.1 + 0.8 * Noise.rand(w, q, 71) - u, dz = q + 0.1 + 0.8 * Noise.rand(w, q, 72) - v, d = Math.sqrt(dx * dx + dz * dz);
            if (d < a) { b = a; a = d; } else if (d < b) b = d;
        }
        return (b - a) * s;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y, ix = (int) c.x, iz = (int) c.z;
        if (c.spans > 0) {
            if (c.open(y)) return AIR;
            if (y < c.top && c.open(y + 1)) return Noise.rand(ix, iz, 81) < 0.06 ? crust : sandstone;
        }
        double r = Noise.rand(ix, iz, 82);
        switch (c.biome) {
            case POLAR -> {
                if (d == 0 && c.sb > 0.35 && c.slope < 0.9 && dust.at(c.x, c.z) > 0.05) return sand;
                if (c.slope < 1.3 && d < 3) return dry;
                if (y > 84) {
                    int k = Math.floorMod(y, 11);
                    return k == 0 ? sandstone : k == 1 || k == 6 ? layer[2] : k == 4 || k == 9 ? packed : dry;
                }
            }
            case VOLCANIC -> { if (y > 40 + r * 4) return c.slope < 0.7 && d == 0 && c.sb > 0.25 && dust.at(c.x, c.z) > 0.38 ? sand : basalt; }
            case LAKE -> {
                if (c.ka == 4) return y < 24 && y > 10 && r < 0.04 ? clay : band(y);
                if (c.ka == 3 && d == 0) return sandstone;
                if (d < 5) return clay;
                if (d < 20) return sandstone;
            }
            default -> {
                boolean steep = c.slope > 1.25;
                if (c.biome == DUNES && !steep) { if (d < 4 || c.ka == 1 && d < 7) return sand; if (d < 22) return sandstone; }
                if (c.ka == 1 && d < 4 && c.slope < 2) return sand;
                if (!steep && d == 0) {
                    // poeira acumulada nos patamares
                    double s = dust.at(c.x, c.z) + (r - 0.5) * 0.10;
                    return s > (c.se < 1 ? 0.02 : 0.08) ? sand : c.se < 1.02 ? band(y) : rock;
                }
                if (!steep && d < 3 && c.se > 1.02) return rock;
            }
        }
        if (y < 2) return band(y) == layer[2] && y > -20 ? layer[1] : rock;
        return band(y);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        final int s = 18;
        for (int j = Math.floorDiv(z0, s); j <= Math.floorDiv(z1, s); j++) for (int i = Math.floorDiv(x0, s); i <= Math.floorDiv(x1, s); i++) {
            int w = Math.floorMod(i * s, (int) circ) / s;
            if (Noise.rand(w, j, 90) > 0.30) continue;
            int x = i * s + (int) (Noise.rand(w, j, 91) * s), z = j * s + (int) (Noise.rand(w, j, 92) * s);
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            Column c = new Column();
            c.clear(((x % circ) + circ) % circ, z);
            sample(c.x, z, c);
            if (c.biome == POLAR || c.biome == LAKE || c.ka == 1) continue;
            boolean foot = c.biome == CANYON && (c.se < 0.32 || c.sa > 1 && c.sa < 9);
            if (!foot && Noise.rand(w, j, 93) > 0.22) continue;
            double r = 0.9 + 2.8 * Math.pow(Noise.rand(w, j, 94), foot ? 2.2 : 3.5);
            out.add(new Boulder(x, (int) Math.floor(c.h), z, r, c.biome == VOLCANIC ? basalt : foot ? layer[0] : rock, Noise.hash(w, j, 95)));
        }
    }

    /** O fundo dos canions fica na sombra: escurece com a profundidade, para a cicatriz aparecer do espaco. */
    @Override protected int tint(Column c, int rgb) {
        return c.sc > 0 ? scale(rgb, 1 - 0.42 * step(105, 25, c.h)) : rgb;
    }

    @Override public java.util.Map<String, double[]> landmarks() {
        var m = new java.util.TreeMap<String, double[]>();
        m.put("olimpo", VOLCANOES[0]); m.put("canion", new double[] {200, mainZ(200)});
        int i = 0;
        for (var k : lakes.all) if (i < 8 && biome(k.x, k.z) == LAKE) m.put("lago" + i++, new double[] {k.x, k.z, k.r});
        i = 0;
        for (double x = 0; x < circ && i < 8; x += 97) for (double z = -1800; z < 1800 && i < 8; z += 91)
            if (duneMask.at(x, z) > 0.3 && biome(x, z) == DUNES && mesa.at(x, z) < -0.2) { m.put("dunas" + i++, new double[] {x, z}); x += 1100; }
        return m;
    }

    /** Opala: no fundo das fendas dos lagos, abaixo do y 20. */
    @Override public void singles(int x0, int z0, int x1, int z1, List<int[]> out) {
        final int s = 24;
        for (int j = Math.floorDiv(z0, s); j <= Math.floorDiv(z1, s); j++) for (int i = Math.floorDiv(x0, s); i <= Math.floorDiv(x1, s); i++) {
            int w = Math.floorMod(i * s, (int) circ) / s;
            int x = i * s + (int) (Noise.rand(w, j, 96) * s), z = j * s + (int) (Noise.rand(w, j, 97) * s);
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            Column c = new Column();
            c.clear(((x % circ) + circ) % circ, z);
            sample(c.x, z, c);
            if (c.ka == 4 && c.h < 16) for (int k = 0; k < 3; k++) out.add(new int[] {x + k % 2, (int) Math.floor(c.h) - k / 2, z, opal});
        }
    }
}
