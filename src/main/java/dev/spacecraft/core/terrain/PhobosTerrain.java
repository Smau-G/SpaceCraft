package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Fobos: uma cratera grande demais para a lua, e sulcos que saem dela e cobrem tudo. */
final class PhobosTerrain extends Relief {
    private static final int GROOVES = 0, CRATER = 1, MONOLITH = 2;
    private final int dust, blue, rock, slab;
    private final double cx, mx, mz;
    private final Noise land, wx, wz, rough, streak, open;
    private final Craters craters, small;

    PhobosTerrain(Body b) {
        super(b);
        dust = block("phobos_regolith"); blue = block("phobos_blue_regolith"); rock = block("phobos_rock"); slab = block("phobos_slab_stone");
        cx = circ * 0.25; mx = circ * 0.72; mz = -60;
        land = noise(1, 170, 4); wx = noise(2, 50, 2); wz = noise(3, 50, 2); rough = noise(4, 15, 2); streak = noise(5, 24, 3); open = noise(6, 90, 2);
        craters = scatter(20, 82, 0.8, 12, 40, 1.6, (x, z) -> far(x, z) > 60 && Math.hypot(wrapDx(x - cx), z) > 95);
        small = scatter(21, 26, 0.55, 3, 10, 1.8, (x, z) -> far(x, z) > 52);
    }

    private double far(double x, double z) { return Math.hypot(wrapDx(x - mx), z - mz); }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), r = rough.at(x, z), dx = wrapDx(x - cx) + a * 5, dz = z + b * 5, d = Math.hypot(dx, dz), t = d / 65;
        double flat = step(38, 62, far(x, z)), h = 190 + land.at(x, z) * 20 * (0.15 + 0.85 * flat) + r * 0.8 * flat;
        h += (dents(craters, lap(x + a * 4), z + b * 4, 0.9) + dents(small, x, z, 0.9)) * flat;
        // sulcos: feixes que saem da cratera e dao a volta, estreitos perto dela e largos longe
        double fade = step(1.25, 1.7, t) * flat, ang = Math.atan2(dz, dx) + a * 0.035;
        double across = d * Math.sin(Math.min(1.5, d / (circ * 0.5))) , side = z + Math.sin(ang * 3) * 14 + across * 0.22;
        double f = phase(0, side, 0, 27, land.at(x, z) * 0.22), g = crest(f, 3.2), depth = 5 + 4 * open.at(x, z);
        h -= g * depth * fade;
        c.sa = g * fade;
        if (t < 1.9) {
            double bowl = t < 1 ? -40 + 50 * t * t * (0.55 + 0.45 * t) : 10 * Math.pow((1.9 - t) / 0.9, 3);
            h = lerp(h, 190 + r * 0.6, step(1.3, 0.9, t)) + bowl;
            if (t < 1) { c.biome = CRATER; c.sb = t; h += streak.at(ang * 30 + 200, d * 0.12) * 1.4 * step(0.2, 0.5, t); }
        }
        if (t > 1 && t < 1.35 + 0.3 * a) c.biome = CRATER;
        if (far(x, z) < 58) c.biome = MONOLITH;
        // fissura no fundo dos sulcos mais fundos
        if (g > 0.93 && fade > 0.9 && open.at(x, z) > 0.12) { h -= 22 + 30 * open.at(x, z); c.ka = 1; }
        c.sd = far(x, z);
        if (Math.abs(wrapDx(x - mx)) < 3.5 && Math.abs(z - mz) < 1) { h = 190 + 14; c.ka = 2; } // 1 : 4 : 9 fica a cargo da estrutura; aqui e so a laje
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.ka == 2 && d < 16) return slab;
        if (c.ka == 1 || c.slope > 1.9) return rock;
        double r = Noise.rand((int) c.x, (int) c.z, 43);
        if (c.biome == CRATER) return d < 4 ? streak.at(c.x, c.z) + r * 0.2 > 0.5 ? dust : blue : rock;
        if (c.sa > 0.75 && d < 1 && r < 0.35) return rock;
        return d < 5 ? dust : rock;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 14, 0.4, 3.8, c -> c.biome == MONOLITH || c.ka > 0 || c.biome == CRATER && c.sb > 0.01 ? -1 : rock, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        m.put("cratera", new double[] {cx, 0, 65}); m.put("laje", new double[] {mx, mz}); marks(m, "sulco", 3, c -> c.biome == GROOVES && c.sa > 0.9);
        return m;
    }
}
