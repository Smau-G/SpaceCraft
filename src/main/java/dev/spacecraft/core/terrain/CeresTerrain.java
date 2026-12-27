package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Ceres: barro escuro com crateras gastas, domos de sal rachados cercados de salmoura, e um cone solitario por regiao. */
final class CeresTerrain extends Relief {
    private static final int CLAY = 0, SALT = 1, MOUNTAIN = 2, HARBOR = 3;
    private final int clay, mud, salt, cryo, brine;
    private final Noise land, wx, wz, rough, streak, zone, cave;
    private final Craters bright, craters, small, cones;
    private final Cells gores;

    CeresTerrain(Body b) {
        super(b);
        clay = block("ceres_clay"); mud = block("ceres_mudrock"); salt = block("ceres_salt_crust"); cryo = block("ceres_cryolava"); brine = block("ceres_brine", 0x3FB8B0);
        land = noise(1, 380, 4); wx = noise(2, 60, 3); wz = noise(3, 60, 3); rough = noise(4, 16, 2); streak = noise(5, 30, 3); zone = noise(6, 560, 3); cave = noise(7, 60, 2);
        cones = scatter(20, 640, 0.75, 74, 96, 1, (x, z) -> Math.abs(z) < halfZ * 0.8);
        bright = scatter(21, 330, 0.8, 88, 160, 1, (x, z) -> toCone(x, z) > 1.7);
        craters = scatter(22, 120, 0.66, 18, 58, 1.8, (x, z) -> true);
        small = scatter(23, 38, 0.5, 4, 14, 2, (x, z) -> true);
        gores = new Cells(24, 11);
    }

    private double toCone(double x, double z) {
        double[] t = {9};
        cones.near(x, z, (k, u, dx, dz) -> t[0] = Math.min(t[0], u));
        return t[0];
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), px = lap(x + a * 8), pz = z + b * 8, r = rough.at(x, z);
        double[] h = {90 + land.at(x, z) * 17 + r * 0.7}, q = {9, 0, 0};
        bright.near(px, pz, (k, t, dx, dz) -> { h[0] += Craters.profile(k, t, 0.6) * 0.8; if (t < q[0]) { q[0] = t; q[1] = k.r; q[2] = k.age; } });
        double calm = step(0.34, 0.5, q[0]);
        h[0] += (dents(craters, px, pz, 0.75) + dents(small, x, z, 0.8)) * calm;
        c.biome = even(zone.at(x, z)) > 0.72 ? HARBOR : CLAY;
        if (q[0] < 0.62) {
            // domo no centro, 15 de altura, partido em gomos; lagoas de salmoura em volta
            double floor = 84 - q[1] * 0.10, dome = q[0] / 0.27, ring = q[0] + streak.at(x, z) * 0.025;
            h[0] = lerp(floor + r * 0.7, h[0], step(0.44, 0.62, q[0]));
            c.sd = ring;
            if (dome < 1) {
                double s = Math.abs(Math.sin(angle(px, pz) * 3.5 + a * 1.1));
                h[0] = floor + 17 * Math.sqrt(1 - dome * dome) - (s * dome * q[1] * 0.27 < 1.5 && dome > 0.1 ? 4.5 : 0) + r * 0.5;
                c.ka = 1;
            } else if (ring > 0.285 && ring < 0.42 && streak.at(x * 1, z) + cave.at(x, z) > -0.25) { c.ka = 2; c.sb = floor - 4 + r; h[0] = floor - 1; }
            if (q[0] < 0.5 + a * 0.04) c.biome = SALT;
        }
        cones.near(lap(x + a * 3), z + b * 3, (k, t, dx, dz) -> {
            if (t > 1.02) return;
            double w = Math.sin(Math.atan2(dz, dx) * 17 + a * 2 + k.x) * 2.2 * step(0, 0.3, t) * step(1, 0.8, t);
            double y = (108 + 12 * k.age) * Math.pow(1 - Math.min(1, t), 0.86) + w;
            if (t < 0.13) y = Math.min(y, (108 + 12 * k.age) * Math.pow(0.87, 0.86) - 7 * (1 - t / 0.13));
            h[0] = lerp(h[0], 90, step(1, 0.8, t)) + Math.max(0, y);
            c.biome = MOUNTAIN;
            c.sa = t;
        });
        c.h = h[0];
        // camaras de salmoura debaixo dos domos
        if (c.ka == 1) { double n = cave.at(x, z), mid = c.h - 30; if (n > -0.1) c.span(mid - 5 * (n + 0.1) - 2, mid + 7 * (n + 0.1)); }
    }

    /** Angulo em volta do centro da cratera clara mais proxima. */
    private double angle(double x, double z) {
        double[] v = {9, 0};
        bright.near(x, z, (k, t, dx, dz) -> { if (t < v[0]) { v[0] = t; v[1] = Math.atan2(dz, dx); } });
        return v[1];
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.spans > 0 && c.open(y)) return y < c.lo[0] + 3 ? brine : AIR;
        if (c.ka == 2 && y > c.sb) return brine;
        if (d > 14) return mud;
        double r = Noise.rand((int) c.x, (int) c.z, 43), s = streak.at(c.x, c.z);
        if (c.biome == MOUNTAIN && c.sa < 0.97 + s * 0.03) return d < 14 ? c.slope > 1 && s > 0.35 + r * 0.2 && d < 2 ? salt : cryo : mud;
        if (c.ka == 1) return d < 12 ? salt : mud;
        if (c.biome == SALT) return d < 3 ? c.sd < 0.44 + s * 0.05 ? salt : clay : mud;
        // sal escorrido nas encostas
        if (c.slope > 0.95 && d < 2 && s > 0.48 + r * 0.2) return salt;
        if (c.slope > 1.7) return mud;
        return d < 4 ? c.biome == HARBOR && s < -0.45 ? mud : clay : mud;
    }

    @Override protected int tint(Column c, int rgb) { return c.biome == CLAY || c.biome == HARBOR ? scale(rgb, 1 + 0.18 * land.at(c.x, c.z)) : rgb; }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 17, 0.4, 3.6, c -> c.ka > 0 || c.biome == SALT || c.biome == MOUNTAIN ? -1 : mud, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        int i = 0;
        for (var k : cones.all) m.put("cone" + i++, new double[] {k.x, k.z, k.r});
        i = 0;
        for (var k : bright.all) if (i < 5) m.put("sal" + i++, new double[] {k.x, k.z, k.r});
        return m;
    }
}
