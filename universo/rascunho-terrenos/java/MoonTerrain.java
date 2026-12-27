package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Lua: mares de basalto cercados de montanhas, crateras em quatro tamanhos, tubos de lava e sombra eterna nos polos. */
final class MoonTerrain extends Terrain {
    private static final int HIGH = 0, MARE = 1, SHADOW = 2;
    /** Mares: x, z, raio. Longitude 0 (origem) e o lado que olha para a Terra. */
    private static final double[][] SEAS = {
        {-900, -380, 540}, {-1720, 60, 560}, {-330, -470, 340}, {150, -40, 380}, {760, -300, 215}, {620, 300, 260}, {260, 480, 190},
        {-780, 430, 300}, {-1290, 560, 200}, {2760, -430, 190}, {2280, 720, 330}, {-2720, 260, 240}, {1560, -120, 210}, {1880, 380, 130}};

    private final int regolith, dark, frost, rock, basalt, glass, packed, blue, tear;
    private final Noise hills, big, mount, rough, shore, wrinkle, wrinkleMask, warpX, warpZ, tiny;
    private final Craters large, medium, small, pocks;
    private final List<Craters.Crater> rayed = new ArrayList<>();
    private final Paths tubes;

    MoonTerrain(Body b) {
        super(b);
        regolith = block("moon_regolith"); dark = block("moon_dark_regolith"); frost = block("moon_frosted_regolith");
        rock = block("moon_rock"); basalt = block("moon_basalt"); glass = block("lunar_glass");
        packed = block("minecraft:packed_ice", 0x8DB4FA); blue = block("minecraft:blue_ice", 0x74A8FD); tear = block("lunar_tear_ore", 0xB9D3E0);
        hills = new Noise(seed + 1, circ, 210, 4, 0.5);
        big = new Noise(seed + 2, circ, 800, 2, 0.5);
        mount = new Noise(seed + 3, circ, 230, 5, 0.42);
        rough = new Noise(seed + 4, circ, 22, 2, 0.5);
        shore = new Noise(seed + 5, circ, 380, 6, 0.56);
        wrinkle = new Noise(seed + 6, circ, 260, 2, 0.5);
        wrinkleMask = new Noise(seed + 7, circ, 420);
        warpX = new Noise(seed + 8, circ, 46, 2, 0.5);
        warpZ = new Noise(seed + 9, circ, 46, 2, 0.5);
        tiny = new Noise(seed + 10, circ, 90, 2, 0.5);
        double hz = 8192;
        large = new Craters(seed + 20, circ, hz, 330, (c, r) -> {
            if (r.getAsDouble() > 0.72) return false;
            c.r = 88 + 78 * Math.pow(r.getAsDouble(), 1.4);
            c.age = r.getAsDouble();
            c.complex = true;
            c.shadow = Math.abs(c.z) > 980;
            c.depth = c.r * 0.30 * (1 - 0.55 * c.age) * (c.shadow ? 1.35 : 1);
            c.rim = c.r * 0.085 * (1 - 0.6 * c.age) + 2;
            c.flooded = !c.shadow && r.getAsDouble() < 0.28;
            if (c.flooded) c.depth *= 0.6;
            return true;
        });
        medium = new Craters(seed + 21, circ, hz, 100, (c, r) -> {
            double sea = seaness(c.x, c.z);
            if (r.getAsDouble() > (sea > 0 ? 0.26 : 0.72)) return false;
            c.r = 24 + 26 * Math.pow(r.getAsDouble(), 1.5);
            c.age = r.getAsDouble();
            c.shadow = Math.abs(c.z) > 1080;
            c.depth = c.r * 0.40 * (1 - 0.6 * c.age);
            c.rim = c.depth * (0.32 - 0.12 * c.age);
            return true;
        });
        small = new Craters(seed + 22, circ, hz, 34, (c, r) -> {
            if (r.getAsDouble() > (seaness(c.x, c.z) > 0 ? 0.34 : 0.62)) return false;
            c.r = 6 + 9 * Math.pow(r.getAsDouble(), 1.8);
            c.age = r.getAsDouble();
            c.depth = c.r * 0.46 * (1 - 0.55 * c.age);
            c.rim = c.depth * 0.32;
            return true;
        });
        pocks = new Craters(seed + 23, circ, hz, 17, (c, r) -> {
            if (r.getAsDouble() > 0.4) return false;
            c.r = 2.6 + 2.2 * r.getAsDouble();
            c.depth = 1.3 + r.getAsDouble();
            c.rim = 0.35;
            return true;
        });
        for (var c : large.all) c.ground = base(c.x, c.z, null);
        for (var c : large.all) if (c.age < 0.10 && Math.abs(c.z) < 1300) rayed.add(c);
        for (var c : medium.all) if (c.age < 0.012 && Math.abs(c.z) < 1300) rayed.add(c);
        tubes = makeTubes();
    }

    /** Positivo dentro do mar, em fracao do raio ate a margem. */
    private double seaness(double x, double z) {
        double best = -9;
        for (double[] s : SEAS) {
            double dx = wrapDx(x - s[0]), dz = z - s[1], r = s[2] * 1.12, m = r * 1.7;
            if (Math.abs(dx) > m || Math.abs(dz) > m) continue;
            best = Math.max(best, 1 - Math.sqrt(dx * dx + dz * dz) / r);
        }
        return best < -0.7 ? best : best + shore.at(x, z) * 0.34;
    }

    /** Terreno sem crateras. sa = quanto e mar (0..1), sb = seaness. */
    private double base(double x, double z, Column c) {
        double sea = seaness(x, z), m = step(-0.035, 0.035, sea);
        double n = hills.at(x, z);
        double hi = 0, lo = 0;
        if (m < 1) {
            hi = 86 + big.at(x, z) * 10 + n * 17;
            // cordilheira em arco na margem dos mares, como os Apeninos lunares
            double ring = step(-0.34, -0.09, sea) * step(0.05, -0.05, sea), range = Math.max(ring, step(0.15, 0.6, big.at(x + 900, z)) * 0.55);
            if (range > 0) hi += range * (Math.pow(mount.massif(x, z), 1.7) * 112 - 6 + rough.at(x, z) * 2.2 + warpX.at(x, z) * 5);
        }
        if (m > 0) {
            lo = 63 + n * 1.8 + big.at(x, z) * 2;
            double w = wrinkle.ridge(x, z);
            if (w > 0.62) lo += step(0.62, 0.95, w) * 7 * step(-0.1, 0.3, wrinkleMask.at(x, z));
        }
        if (c != null) { c.sa = m; c.sb = sea; }
        return lerp(hi, lo, m);
    }

    private double floor0(double x, double z, Column c) {
        double[] h = {base(x, z, c)};
        double wx = x + warpX.at(x, z) * 9, wz = z + warpZ.at(x, z) * 9;
        double w2 = wx < 0 ? wx + circ : wx >= circ ? wx - circ : wx;
        double[] add = {0};
        double terr = step(-0.15, 0.35, tiny.at(x, z) + hills.at(x + 500, z) * 0.6);
        large.near(w2, wz, (k, t, dx, dz) -> {
            double level = step(1.25, 0.75, t) * 0.85;
            h[0] = lerp(h[0], k.ground, level);
            add[0] += Craters.profile(k, t, terr);
            if (t < 1) { c.sc = 1; c.sd = t; c.ka = k.flooded && t < 0.56 ? 1 : 0; if (k.shadow && t < 0.98) { c.kb = 2; c.se = k.r; } }
            if (t < 0.24 && !k.flooded && !k.shadow) {
                double p = 1 - t / 0.24;
                add[0] += k.depth * 0.95 * p * p * (3 - 2 * p) * (0.35 + 1.0 * mount.massif(x * 1, z)) + Math.max(0, warpX.at(x, z)) * 5 * p;
                if (p > 0.15) c.sc = 2;
            }
            // manta de detritos em volta das novas
            if (t > 1 && k.age < 0.5) add[0] += Math.max(0, rough.at(x, z)) * 3.2 * step(1.9, 1.05, t);
        });
        medium.near(w2, wz, (k, t, dx, dz) -> {
            add[0] += Craters.profile(k, t);
            if (t < 0.95 && k.shadow && c.kb == 0) c.kb = 1;
            if (t < 1 && t > 0.3 && k.age < 0.4) c.sc = Math.max(c.sc, 1);
        });
        small.near(x, z, (k, t, dx, dz) -> add[0] += Craters.profile(k, t));
        pocks.near(x, z, (k, t, dx, dz) -> add[0] += Craters.profile(k, t));
        return h[0] + add[0] + tiny.at(x, z) * (1.4 - 0.9 * c.sa) + rough.at(x, z) * (0.75 - 0.35 * c.sa);
    }

    private Paths makeTubes() {
        Paths p = new Paths(circ, 1600);
        Random r = new Random(seed ^ 0x7AB3);
        int made = 0;
        List<double[]> starts = new ArrayList<>();
        for (int i = 0; i < 900 && made < 34; i++) {
            double x = r.nextDouble() * circ, z = (r.nextDouble() - 0.5) * 2200, a = r.nextDouble() * 6.28, turn = 0;
            if (seaness(x, z) < 0.10) continue;
            boolean crowded = false;
            for (double[] q : starts) crowded |= Math.hypot(wrapDx(x - q[0]), z - q[1]) < 190;
            if (crowded) continue;
            starts.add(new double[] {x, z});
            double a0 = a, w = 4.6 + r.nextDouble() * 3;
            int len = 40 + r.nextInt(60);
            // cada tubo alterna trechos fechados, buracos no teto e vale aberto
            double phase = r.nextDouble() * 10, deep = 4 + r.nextDouble() * 6;
            List<Paths.Node> nodes = new ArrayList<>();
            double y = 0;
            for (int k = 0; k < len; k++) {
                double ground = base(x, z, null), want = ground - w - deep;
                y = k == 0 ? want : y + Math.max(-2.2, Math.min(2.2, want - y));
                double open = Math.sin(phase + k * 0.13) + 0.35 * Math.sin(phase * 2 + k * 0.31);
                nodes.add(new Paths.Node(x, z, w * (0.9 + 0.2 * r.nextDouble()), y, open));
                turn = turn * 0.80 + r.nextGaussian() * 0.24 - (a - a0) * 0.10;
                a += turn;
                x += Math.cos(a) * 14; z += Math.sin(a) * 14;
                if (seaness(x, z) < 0.03) break;
            }
            if (nodes.size() < 14) continue;
            p.add(nodes);
            made++;
        }
        p.build(3.4, 10);
        return p;
    }

    @Override protected void sample(double x, double z, Column c) {
        double h = floor0(x, z, c);
        c.biome = c.kb > 0 ? SHADOW : c.sa > 0.5 ? MARE : HIGH;
        Paths.Hit t = new Paths.Hit();
        if (tubes.nearest(x + warpX.at(x, z) * 3, z + warpZ.at(x, z) * 3, t)) {
            double r = t.w, bottom = t.y - r * 0.72;
            // vale aberto: paredes ingremes em cima, rampa de entulho embaixo
            double open = step(0.35, 1.0, t.tag);
            if (open > 0 && t.t < 3.4) {
                double wide = r * (0.2 + 1.7 * open), over = t.d - wide * 0.45;
                double v = bottom + 1 + Math.max(0, over) * 1.05 + Math.max(0, over - wide * 0.6) * 2.2 + rough.at(x, z) * 1.3;
                if (v < h) { h = v; c.sc = Math.max(c.sc, 1); c.ka = 2; }
            }
            // claraboias: poco redondo no meio do trecho fechado
            double cell = 74, u = t.along - Math.floor(t.along / cell) * cell - cell / 2;
            int id = (int) Math.floor(t.along / cell);
            if (t.tag < 0.5 && Noise.rand(t.path, id, 77) < 0.55) {
                double pr = r * (0.75 + 0.35 * Noise.rand(t.path, id, 78)), d = Math.hypot(u, t.d);
                if (d < pr) { h = Math.min(h, bottom + 3.2 * (1 - d / pr) + Math.abs(rough.at(x, z))); c.sc = 1; c.ka = 2; }
            }
            if (t.t < 1) {
                double half = Math.sqrt(1 - t.t * t.t) * r, lo = Math.max(t.y - half, bottom + Math.max(0, rough.at(x, z)) * 1.2), hi = t.y + half;
                if (hi >= h - 2.2) { if (lo < h) { h = Math.min(h, lo); c.ka = 2; c.sc = 1; } }
                else if (hi > lo) { c.span(lo, hi); c.kb |= 4; }
            }
        }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0) {
            if (c.open(y)) return AIR;
            if (c.open(y + 1) && y < c.top) return Noise.rand((int) c.x, (int) c.z, 41) < 0.05 ? glass : dark;
            if (c.open(y - 1) && y < c.top && Noise.rand((int) c.x, (int) c.z, 42) < 0.02) return glass;
        }
        int d = c.top - y, ix = (int) c.x, iz = (int) c.z;
        double r = Noise.rand(ix, iz, 43);
        if ((c.kb & 3) > 0) {
            if (c.kb >= 2 && c.sd < 0.5 && c.sc < 2) {
                double pond = c.sd + tiny.at(c.x * 1, c.z) * 0.10;
                if (pond < 0.30 && d < 5) return pond < 0.17 ? blue : packed;
                if (pond < 0.36 && d == 0 && r < 0.5) return packed;
            }
            if (c.slope > 1.7 && r < 0.85) return rock;
            return d < 3 ? frost : y < -12 + r * 6 ? basalt : rock;
        }
        boolean mare = c.sa + (r - 0.5) * 0.5 > 0.5;
        if (c.ka == 2) return d < 1 && c.slope < 1.4 ? dark : d < 1 && r < 0.02 ? glass : basalt;
        if (mare) {
            if (c.slope > 1.9 && c.sc > 0) return basalt;
            if (d < 3) return rays(c.x, c.z) > 0.34 + r * 0.16 + rough.at(c.x, c.z) * 0.3 ? regolith : dark;
            return y > -40 + r * 5 ? basalt : rock;
        }
        if (c.ka == 1) return d < 3 ? c.slope > 1.6 ? basalt : r < 0.012 ? glass : dark : d < 14 ? basalt : rock;
        if (c.slope > 1.55 + r * 0.7) return rock;
        if (c.sc > 0 && c.slope < 0.6 && r < 0.006) return glass;
        return d < 4 ? regolith : y > -14 + r * 6 ? rock : basalt;
    }

    /** Raios claros das crateras novas, 0..1. */
    private double rays(double x, double z) {
        double v = 0;
        for (var k : rayed) {
            double m = k.r * 7.5, dx = wrapDx(x - k.x), dz = z - k.z;
            if (Math.abs(dx) > m || Math.abs(dz) > m) continue;
            double t = Math.sqrt(dx * dx + dz * dz) / k.r;
            if (t > 7.5 || t < 0.6) continue;
            double a = Math.atan2(dz, dx), id = k.x + k.z;
            double n = Math.sin(a * 7 + id) + Math.sin(a * 13 + id * 2.3) * 0.8 + Math.sin(a * 23 + id * 1.7) * 0.6;
            double f = step(0.3, 1.5, n + (1.6 - t) * 0.9) * (1 - t / 7.5);
            v = Math.max(v, f * (0.8 + 0.35 * shore.at(x * 1, z)));
        }
        return v;
    }

    @Override protected int tint(Column c, int rgb) {
        if ((c.kb & 3) > 0 || c.sa > 0.5) return rgb;
        return mix(rgb, 0xDEDDD8, rays(c.x, c.z) * 0.5);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        final int s = 20;
        for (int j = Math.floorDiv(z0, s); j <= Math.floorDiv(z1, s); j++) for (int i = Math.floorDiv(x0, s); i <= Math.floorDiv(x1, s); i++) {
            int w = Math.floorMod(i * s, (int) circ) / s;
            if (Noise.rand(w, j, 90) > 0.42) continue;
            int x = i * s + (int) (Noise.rand(w, j, 91) * s), z = j * s + (int) (Noise.rand(w, j, 92) * s);
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            Column c = new Column();
            c.clear(((x % circ) + circ) % circ, z);
            sample(c.x, z, c);
            boolean near = c.sc > 0 || c.biome == HIGH && Noise.rand(w, j, 93) < 0.35;
            if (!near || c.spans > 0 || (c.kb & 3) == 2 && c.sd < 0.4) continue;
            double r = 0.9 + 2.6 * Math.pow(Noise.rand(w, j, 94), 3.2);
            out.add(new Boulder(x, (int) Math.floor(c.h), z, r, c.sa > 0.5 ? basalt : rock, Noise.hash(w, j, 95)));
        }
    }

    @Override public java.util.Map<String, double[]> landmarks() {
        var m = new java.util.TreeMap<String, double[]>();
        int i = 0, j = 0, k = 0;
        for (var c : large.all) {
            if (Math.abs(c.z) > 1450) continue;
            if (c.shadow && c.r > 110) m.put("sombra" + i++, new double[] {c.x, c.z, c.r});
            if (!c.shadow && c.age < 0.2) m.put((seaness(c.x, c.z) > 0.1 ? "nova_mar" : "nova") + j++, new double[] {c.x, c.z, c.r});
        }
        for (double[] h : tubes.nodes()) if (h[4] > 1.2 && k < 12 && k * 40 < h[5]) m.put("vale" + k++, new double[] {h[0], h[1], h[3]});
        k = 0;
        for (double[] h : tubes.nodes()) if (h[4] < 0 && k < 12 && k * 40 < h[5]) m.put("tubo" + k++, new double[] {h[0], h[1], h[3]});
        return m;
    }

    @Override public void singles(int x0, int z0, int x1, int z1, List<int[]> out) {
        for (var k : large.all) {
            if (!k.shadow || k.r < 105) continue;
            int x = (int) Math.round(x0 + (wrapDx(k.x - x0) < 0 ? wrapDx(k.x - x0) + circ : wrapDx(k.x - x0))), z = (int) Math.round(k.z);
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            out.add(new int[] {x, height(x, z) - 1, z, tear});
        }
    }
}
