package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Europa: gelo riscado por cristas duplas, terreno do caos, e um mar inteiro embaixo da casca. */
final class EuropaTerrain extends Relief {
    private static final int LINEAE = 0, CHAOS = 1, OCEAN = 2;
    private static final int SEA = 80;
    private final int ice, deep, red, bed, water, packed;
    private final Noise zone, zoneFine, land, wx, wz, rough, roof, floor, floorRidge, stain;
    private final Paths major, minor, fissures;
    private final Cells plates;
    private final Craters chimneys;

    EuropaTerrain(Body b) {
        super(b);
        ice = block("europa_ice"); deep = block("europa_deep_ice"); red = block("europa_red_ice"); bed = block("europa_seabed");
        water = block("minecraft:water", 0x1E3C66); packed = block("minecraft:packed_ice", 0x8DB4FA);
        zone = noise(1, 1250, 3); zoneFine = noise(2, 190, 3); land = noise(3, 520, 3); wx = noise(4, 70, 2); wz = noise(5, 70, 2); rough = noise(6, 16, 2);
        roof = noise(7, 130, 3); floor = noise(8, 260, 4); floorRidge = noise(9, 180, 3); stain = noise(10, 45, 3);
        major = walks(20, 34, 130, 26, 11, 19, 0.012, 2.6, (x, z) -> true);
        minor = walks(21, 170, 55, 20, 4.5, 7.5, 0.02, 2.4, (x, z) -> true);
        fissures = walks(22, 26, 16, 14, 2.6, 4.6, 0.12, 2.2, (x, z) -> true);
        plates = new Cells(30, 40);
        chimneys = scatter(31, 46, 0.35, 3, 7, 1.4, (x, z) -> true);
    }

    private double ridge(Paths.Hit h, double top) {
        // vale no meio, uma crista de cada lado e a encosta de fora
        double t = h.t;
        return t < 0.18 ? -1.6 * top * 0.4 : t < 0.62 ? top * step(0.18, 0.55, t) - 0.64 * top * step(0.3, 0.18, t) : top * step(1.35, 0.62, t);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), v = even(zone.at(x, z) + zoneFine.at(x, z) * 0.12), px = lap(x + a * 5), pz = z + b * 5;
        double base = 130 + land.at(x, z) * 6 + rough.at(x, z) * 0.5, chaos = step(0.655, 0.685, v), h = base;
        c.biome = chaos > 0.5 ? CHAOS : LINEAE;
        Paths.Hit[] hits = {null, null, null, null};
        int n = minor.all(lap(x + a * 2), z + b * 2, hits);
        double best = 9;
        for (int i = 0; i < n; i++) if (hits[i].t < 1.35) { h += Math.max(-2, ridge(hits[i], 3.2 + 1.5 * hits[i].tag)) * 0.9; best = Math.min(best, hits[i].t); }
        double great = 9;
        n = major.all(lap(x + a * 3), z + b * 3, hits);
        for (int i = 0; i < n; i++) if (hits[i].t < 2.2) {
            double t = hits[i].t;
            if (t < 1.35) h = lerp(h, base, step(1.35, 1, t)) + ridge(hits[i], 6 + 3 * hits[i].tag);
            great = Math.min(great, t);
        }
        c.sa = best; c.sb = great;
        if (chaos > 0) {
            Cell o = new Cell();
            plates.at(px, pz, o);
            double tilt = plates.rand(o, 1), low = base - 9 + rough.at(x, z) * 1.6 + Math.max(0, stain.at(x, z)) * 4;
            double raft = h + (tilt - 0.35) * 13 + plates.tilted(o, 0.34), wall = step(1.2 + tilt * 3.4, 2.4 + tilt * 3.4, o.edge);
            // uma em cada cinco placas afundou de vez e virou papa de gelo
            double k = lerp(low, Math.max(low, raft), plates.rand(o, 2) < 0.13 ? 0 : wall);
            h = lerp(h, k, chaos);
            c.sc = chaos * (1 - (plates.rand(o, 2) < 0.13 ? 0 : wall));
        }
        // teto do mar e fundo
        double under = 86 + roof.at(x, z) * 9 - chaos * 2, sea = -38 + floor.at(x, z) * 15 + Math.pow(floorRidge.ridge(x, z), 2) * 12;
        double[] s = {sea, 0};
        chimneys.near(x, z, (k, t, dx, dz) -> {
            if (Noise.rand((int) k.x, (int) k.z, 9) > 0.35 + floorRidge.ridge(k.x, k.z)) return;
            if (t < 1) s[0] = Math.max(s[0], sea + (6 + 20 * k.age) * (1 - 0.45 * t)); else s[0] += 2.5 * (1.9 - t);
            if (t < 0.4) s[1] = 1;
        });
        c.sd = under; c.se = s[0]; c.kb = (int) s[1];
        Paths.Hit f = new Paths.Hit();
        if (fissures.nearest(px, pz, f) && f.t < 1) { h = f.t < 0.72 ? SEA : lerp(SEA, h, step(0.72, 1, f.t)); c.ka = f.t < 0.72 ? 1 : 2; }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (y <= c.se) return bed;
        if (y < c.sd || c.ka == 1) return y <= SEA ? water : AIR;
        int d = c.top - y;
        if (d > 40) return deep;
        double r = Noise.rand((int) c.x, (int) c.z, 43), s = stain.at(c.x, c.z);
        if (c.ka == 2 && d < 40) return s + r * 0.3 > 0.2 ? red : deep;
        if (c.sc > 0.55 && d < 5) return s + (r - 0.5) * 0.2 > 0.14 ? red : s > -0.35 ? deep : packed;
        double line = Math.min(c.sb < 9 ? c.sb : 9, c.sa * 1.4);
        if (d < 7 && c.sb < 1.9 && (c.sb < 0.42 || c.sb > 0.95 + s * 0.35 && c.sb < 1.55 + s * 0.4 && r < 0.75)) return red;
        if (d < 4 && line < 0.36 + s * 0.08) return red;
        if (c.slope > 1.6 && d < 12) return deep;
        return d < 3 + r * 2 ? ice : deep;
    }

    @Override protected int tint(Column c, int rgb) { return c.sc > 0.55 || c.ka > 0 ? scale(rgb, 0.9) : rgb; }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 14, 0.4, 3.2, c -> c.ka > 0 ? -1 : c.sc > 0.5 ? packed : c.sb > 1.1 && c.sb < 1.9 ? ice : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "linha", 3, c -> c.biome == LINEAE && c.sb < 0.1); marks(m, "caos", 3, c -> c.biome == CHAOS && c.sc > 0.9);
        marks(m, "fenda", 4, c -> c.ka == 1);
        return m;
    }
}
