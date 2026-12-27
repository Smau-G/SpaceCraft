package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Kepler-62 f: um mar frio com icebergs de topo chato, arcos de ilhas-vulcao de areia preta e ilhas baixas de musgo. */
final class Kepler62fTerrain extends Relief {
    private static final int BERGS = 0, KELP = 1, ARC = 2, ISLES = 3, LEVEL = 66;
    private final int sand, mud, basalt, moss, berg, water;
    private final Noise deep, coast, kelp, isle, gully, floe;
    private final Craters volcanoes, vents, floes;
    private final Paths arcs;

    Kepler62fTerrain(Body b) {
        super(b);
        sand = block("k62_black_sand"); mud = block("k62_sea_floor"); basalt = block("k62_pillow_basalt"); moss = block("k62_sea_moss"); berg = block("k62_berg_ice"); water = block("minecraft:water", 0x24506A);
        deep = noise(1, 900, 4); coast = noise(2, 170, 4); kelp = noise(3, 1000, 3); isle = noise(4, 520, 4); gully = noise(5, 40, 3); floe = noise(6, 1500, 3);
        arcs = walks(20, 16, 60, 40, 210, 260, 0.05, 1.2, (x, z) -> true);
        volcanoes = scatter(21, 300, 0.95, 105, 190, 1, (x, z) -> { var h = new Paths.Hit(); return arcs.nearest(x, z, h) && h.t < 0.8; });
        vents = scatter(22, 60, 0.4, 4, 9, 1, (x, z) -> true);
        floes = scatter(23, 170, 0.75, 22, 74, 1.6, (x, z) -> { var h = new Paths.Hit(); return (!arcs.nearest(x, z, h) || h.t > 1.1) && isle.at(x, z) < 0.12 && floe.at(x, z) > -0.05; });
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z);
        double h0 = 26 + deep.at(x, z) * 17 + coast.at(x, z) * 4;
        double i = isle.at(x, z) + coast.at(x, z) * 0.10, up = step(0.20, 0.42, i);
        final double h = lerp(h0, 66 + 16 * step(0.32, 0.75, i) + r * 0.6, up);
        c.biome = even(kelp.at(x, z)) > 0.76 ? KELP : BERGS;
        double[] q = {h, 0, 0, 0};
        vents.near(x, z, (k, t, dx, dz) -> { if (t < 1 && up < 0.05) q[0] = Math.max(q[0], h + cone(t, 0.7) * (6 + 16 * k.age)); });
        volcanoes.near(lap(x + a * 9), z + b * 9, (k, t, dx, dz) -> {
            if (t > 1) return;
            double top = 80 + 70 * k.age, y = 24 + cone(t, 1.45) * (top + 34) + Math.sin(Math.atan2(dz, dx) * 13 + a * 2 + k.x) * 2.5 * step(0.05, 0.3, t);
            if (t < 0.16) { y = 24 + Math.pow(0.84, 1.45) * (top + 34) - 16 * step(0.16, 0.10, t); if (k.age > 0.5) q[2] = 1; }
            if (y > q[0]) { q[0] = y; q[1] = 1; q[3] = t; }
        });
        double f = q[0];
        if (f > LEVEL - 3) c.biome = q[1] > 0 ? ARC : ISLES;
        c.ka = (int) q[1]; c.sb = gully.at(x, z); c.sc = q[3];
        c.sa = f;
        double[] g = {0, 0};
        if (f < 52) floes.near(lap(x + a * 7), z + b * 7, (k, t, dx, dz) -> {
            // iceberg tabular: topo chato, parede a prumo, nove decimos debaixo d'agua
            double y = step(1.0, 0.95, t + coast.at(x, z) * 0.06) * (7 + 13 * k.age + (dx * Math.cos(k.z) + dz * Math.sin(k.z)) / k.r * 4);
            if (y > g[0]) { g[0] = y; g[1] = Math.min(LEVEL - f - 4, 10 + 16 * k.age); }
        });
        c.sd = g[1]; c.kb = g[0] > 1.5 ? 1 : 0;
        c.h = c.kb == 1 ? LEVEL + g[0] : Math.max(f, LEVEL + 0.5);
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = Noise.floor(c.sa), d = floor - y;
        if (c.kb == 1 && y > LEVEL - c.sd) return berg;
        if (y > floor) return water;
        if (d > 5) return basalt;
        if (c.biome == ARC) return y < LEVEL + 5 + c.sb * 2 ? d < 4 ? sand : basalt : c.slope < 1.1 && c.h < 118 && c.sb > 0.05 && d < 2 ? moss : c.sb < -0.25 && c.slope < 1.4 ? sand : basalt;
        if (c.biome == ISLES) return y < LEVEL + 2 ? sand : c.slope > 1.6 ? basalt : d < 3 ? moss : basalt;
        return d < 3 ? mud : basalt;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 19, 0.35, 3.4, c -> c.kb == 1 || c.sa < LEVEL ? -1 : basalt, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        int i = 0;
        for (var k : volcanoes.all) if (i < 4 && Math.abs(k.z) < halfZ * 0.7) m.put("vulcao" + i++, new double[] {k.x, k.z, k.r});
        marks(m, "iceberg", 3, c -> c.kb == 1); marks(m, "ilha", 3, c -> c.biome == ISLES && c.h > 70); marks(m, "praia", 2, c -> c.biome == ARC && c.h > 67 && c.h < 69);
        return m;
    }
}
