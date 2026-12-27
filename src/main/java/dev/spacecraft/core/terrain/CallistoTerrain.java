package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Calisto: crateras sobre crateras, os aneis de Valhalla e campos de agulhas de gelo com po escuro nos pes. */
final class CallistoTerrain extends Relief {
    private static final int CRATERS = 0, VALHALLA = 1, SPIRES = 2;
    private final int dust, dirty, bright, annals;
    private final double vx, vz;
    private final Noise zone, land, arc, stain;
    private final Craters big, medium, small, tiny, needles, wells;

    CallistoTerrain(Body b) {
        super(b);
        dust = block("callisto_dust"); dirty = block("callisto_dirty_ice"); bright = block("callisto_bright_ice"); annals = block("callisto_annal_stone");
        vx = circ * 0.3; vz = -halfZ * 0.12;
        zone = noise(1, 900, 4); land = noise(2, 600, 4); arc = noise(3, 150, 3); stain = noise(4, 40, 3);
        big = scatter(20, 250, 0.9, 45, 125, 1.5, (x, z) -> far(x, z) > 900); medium = scatter(21, 95, 0.92, 16, 48, 1.4, (x, z) -> far(x, z) > 170);
        small = scatter(22, 36, 0.9, 6, 18, 1.5, (x, z) -> far(x, z) > 160); tiny = scatter(23, 17, 0.7, 2.5, 7, 1.5, (x, z) -> true);
        needles = scatter(24, 21, 0.85, 4, 9.5, 1.2, (x, z) -> spires(x, z) > 0.3); wells = scatter(25, 420, 0.5, 9, 15, 1, (x, z) -> far(x, z) > 300);
    }

    private double far(double x, double z) { return Math.hypot(wrapDx(x - vx), z - vz); }
    private double spires(double x, double z) { return step(0.70, 0.76, even(zone.at(x, z))) * step(820, 900, far(x, z)); }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), px = lap(x + a * 6), pz = z + b * 6, r = grain.at(x, z), f = far(px, pz) + arc.at(x, z) * 9;
        double out = step(700, 880, f), h = 88 + land.at(x, z) * 10 + r * 0.6;
        double rough = step(150, 210, f) * (0.35 + 0.65 * out);
        double pits = dents(big, px, pz, 0.85) + dents(medium, px, pz, 0.9) + dents(small, x, z, 0.9) + dents(tiny, x, z, 0.7);
        h += Math.max(-46, pits * rough);
        if (f < 880) {
            // aneis cada vez mais afastados; o lado de fora de cada crista cai mais ingreme
            double ring = 0, k = 185;
            for (int i = 0; i < 12; i++, k += 45 + i * 2.3) { double u = (f - k) / (f < k ? 15 : 7); ring = Math.max(ring, Math.exp(-u * u) * (17 - i * 0.7)); }
            h += ring * (0.75 + 0.35 * arc.at(x + 300, z));
            h = lerp(h, 95 + r * 0.5 + land.at(x * 1, z) * 2, step(185, 130, f));
            c.biome = VALHALLA; c.sa = ring;
        }
        double sp = spires(x, z);
        c.sb = 9;
        if (sp > 0.3) {
            c.biome = SPIRES;
            double[] n = {0, 9};
            needles.near(lap(x + a * 2), z + b * 2, (k, t, dx, dz) -> { double y = spike(t) * (15 + 25 * k.age) * sp; if (y > n[0]) n[0] = y; n[1] = Math.min(n[1], t); });
            h += n[0]; c.sb = n[1]; c.sc = n[0];
        }
        double w = closest(wells, px, pz);
        if (w < 1) { h = Math.min(h, -30 + 34 * Math.pow(w, 9) + 80 * step(0.93, 1, w)); c.ka = 1; }
        c.sd = pits;
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.ka == 1) return annals;
        int d = c.top - y;
        if (d > 18) return Noise.rand(Noise.floor(c.x / 5), Noise.floor(c.z / 5), y >> 2) < 0.04 && y < 30 ? annals : dirty;
        double r = dice(c), s = stain.at(c.x, c.z);
        if (c.biome == SPIRES && c.sc > 1.5) return c.sc > 5 + s * 4 + r * 2 ? bright : dust;
        if (c.biome == VALHALLA && d < 3) return c.sa > 8 + s * 4 || far(c.x, c.z) < 158 + s * 26 ? bright : r + s * 0.5 < 0.2 ? dirty : dust;
        // o gelo limpo aparece nas bordas altas e nas paredes viradas
        if (d < 3 && c.sd > 2.4 + s * 1.6 + r) return bright;
        if (c.slope > 1.5) return dirty;
        return d < 3 ? dust : dirty;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 16, 0.3, 2.8, c -> c.ka == 1 ? -1 : dirty, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        m.put("valhalla", new double[] {vx, vz}); marks(m, "agulhas", 3, c -> c.biome == SPIRES && c.sc < 1); marks(m, "poco", 2, c -> c.ka == 1); marks(m, "crateras", 2, c -> c.biome == CRATERS);
        return m;
    }
}
