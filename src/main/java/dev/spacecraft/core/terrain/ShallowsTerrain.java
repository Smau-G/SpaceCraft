package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Shallows: mar pelo joelho ate o horizonte, pentes de rocha de 120 blocos contra a onda e pocos redondos. */
final class ShallowsTerrain extends Relief {
    private static final int SEA = 0, COMBS = 1, WELLS = 2, LEVEL = 63;
    private final int sand, stone, foam, water;
    private final Noise ripple, vein, notch;
    private final Craters combs, wells;

    ShallowsTerrain(Body b) {
        super(b);
        sand = block("ripple_sand"); stone = block("wave_stone"); foam = block("foam_crust"); water = block("minecraft:water", 0x8FB0AE);
        ripple = noise(1, 160, 3); vein = noise(2, 22, 2); notch = noise(3, 34, 3);
        combs = scatter(20, 288, 0.95, 95, 150, 1, (x, z) -> true); wells = scatter(21, 74, 0.55, 5, 15, 1.5, (x, z) -> closest(combs, x, z) > 1);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), b = ripple.at(x, z), h = 62.2 + step(0.55, 0.75, b) * 1.6;
        double[] q = {0, 0, 9};
        combs.near(x, z, (k, t, dx, dz) -> {
            // a onda vem de oeste: lado liso e curvo a oeste, dentes e grutas a leste
            double along = Math.abs(dz) / k.r, tooth = 0.5 + 0.5 * Math.cos(dz / (5.5 + 3 * k.age));
            double u = dx + along * along * 22 + notch.at(x, z) * 2;
            double west = step(-15, -2, u), east = step(17 + 15 * tooth, 7 + 8 * tooth, u), end = step(1, 0.82, along);
            double y = Math.min(west, east) * end * (112 + 24 * k.age - 30 * along * along) * (0.74 + 0.26 * Math.sqrt(tooth));
            if (y > q[0]) { q[0] = y; q[1] = u; q[2] = tooth; }
        });
        if (q[0] > 2) {
            c.biome = COMBS; h = 62 + q[0] + r * 0.6; c.ka = q[1] < 0 ? 1 : 2;
            if (q[1] > 3 && q[2] < 0.45 && q[0] > 45) { double n = notch.at(x, z + 300); for (int i = 0; i < 3; i++) if (n > -0.3 + i * 0.2) c.span(68 + i * 24 + 2 * r, 77 + i * 24 + 5 * n); }
        }
        double w = closest(wells, x, z);
        if (w < 1 && c.biome == SEA) { h = 62 - 10 * step(1, 0.75, w); c.biome = WELLS; }
        c.sa = vein.at(x, z); c.sb = h; c.kb = h < LEVEL ? 1 : 0; c.sc = q[0];
        c.h = c.kb == 1 ? LEVEL + 0.5 : h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.sb) : c.top, d = floor - y;
        if (y > floor) return water;
        if (c.spans > 0 && c.open(y)) return AIR;
        if (c.biome == COMBS) return c.ka == 1 && d < 2 && y < 118 && y > 84 && c.sa > 0.25 ? foam : stone;
        return c.kb == 0 ? d < 1 ? foam : sand : d < 6 ? sand : stone;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "mar", 2, c -> c.biome == SEA && c.kb == 1);
        marks(m, "pente", 4, c -> c.biome == COMBS && c.sc > 100);
        marks(m, "poco", 3, c -> c.biome == WELLS && c.sb < 54);
        return m;
    }
}
