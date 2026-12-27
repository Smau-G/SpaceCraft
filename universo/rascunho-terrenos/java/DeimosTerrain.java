package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Deimos: um veludo de po cor de pessego, com crateras quase apagadas e faixas claras escorridas. */
final class DeimosTerrain extends Relief {
    private static final int DUNES = 0, RIDGE = 1;
    private final int dust, pale, rock;
    private final Noise land, swell, streak;
    private final Craters old;

    DeimosTerrain(Body b) {
        super(b);
        dust = block("deimos_dust"); pale = block("deimos_pale_dust"); rock = block("deimos_rock");
        land = noise(1, 260, 3); swell = noise(2, 70, 2); streak = noise(3, 40, 3); old = scatter(20, 90, 0.8, 14, 46, 1.3, (x, z) -> true);
    }

    @Override protected void sample(double x, double z, Column c) {
        double l = land.at(x, z), s = swell.at(x, z), ridge = Math.pow(1 - Math.min(1, Math.abs(l + 0.05) * 3.2), 2);
        double bed = 124 + l * 15 + dents(old, x, z, 0.38), cover = 3 + 6 * step(-0.5, 0.5, s) * (1 - ridge * 0.8);
        c.h = bed + cover + ridge * 11;
        c.sa = cover; c.sb = ridge;
        c.biome = ridge + streak.at(x, z * 0.35) * 0.18 > 0.34 ? RIDGE : DUNES;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        return d < c.sa ? c.biome == RIDGE ? pale : dust : rock;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 26, 0.35, 4.2, c -> rock, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "po", 2, c -> c.biome == DUNES); marks(m, "crista", 2, c -> c.sb > 0.9);
        return m;
    }
}
