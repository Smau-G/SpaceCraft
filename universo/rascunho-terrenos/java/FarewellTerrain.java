package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Farewell: vales suaves de folha dourada, rios secos largos e avenidas antigas em curva que seguem o relevo. */
final class FarewellTerrain extends Relief {
    private static final int GROVES = 0, RIVERS = 1, AVENUES = 2;
    private final int litter, clay, silt, tile;
    private final Noise land, knoll, patch;
    private final Paths rivers, roads;
    private final Craters groves;

    FarewellTerrain(Body b) {
        super(b);
        litter = block("leaf_litter_turf"); clay = block("farewell_clay"); silt = block("amber_silt"); tile = block("avenue_tile");
        land = noise(1, 700, 4); knoll = noise(2, 210, 3); patch = noise(3, 110, 4);
        rivers = walks(20, 34, 150, 26, 30, 62, 0.09, 1.9, (x, z) -> true); roads = walks(21, 60, 120, 24, 4.6, 4.8, 0.035, 4, (x, z) -> true);
        groves = scatter(22, 150, 0.5, 18, 40, 1, (x, z) -> true);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), k = Math.max(0, knoll.at(x, z));
        double base = 82 + land.at(x, z) * 26, h = base + 40 * k * k + r * 0.4;
        Paths.Hit p = new Paths.Hit(), q = new Paths.Hit();
        c.biome = GROVES;
        if (rivers.nearest(lap(x + a * 10), z + b * 10, p) && p.t < 1.9) {
            // leito largo em dois degraus, com fios de areia no fundo
            double w = step(1.75, 0.85, p.t), bed = Math.min(h, base - 11 + Math.sin(p.t * 9 + a * 3) * 0.8);
            h = lerp(h, bed, w); if (p.t < 1.05) c.biome = RIVERS;
        }
        if (roads.nearest(x, z, q) && q.t < 4) {
            double flat = base + (c.biome == RIVERS ? -3 : 1.5), w = step(3.4, 1.15, q.t);
            h = lerp(h, c.biome == RIVERS ? h : flat, w);
            if (q.t < 1) { c.ka = c.biome == RIVERS ? 0 : 1; if (c.ka == 1) c.biome = AVENUES; }
            else if (q.t < 1.25 && c.biome != RIVERS) { h += 1; c.ka = 2; c.biome = AVENUES; }
        }
        double g = closest(groves, x, z);
        c.sb = g; c.sa = patch.at(x, z); c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.ka > 0) return d < 2 ? c.ka == 1 && c.sa > 0.6 ? litter : tile : clay;
        if (c.biome == RIVERS) return d < 4 ? c.sa < -0.55 ? clay : silt : clay;
        // canteiros antigos: anel de barro em volta de cada bosque
        boolean ring = c.sb > 0.90 && c.sb < 1;
        return d == 0 && c.slope < 2 && !ring && c.sa > -0.28 ? litter : clay;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 40, 0.18, 3, c -> c.biome == RIVERS ? clay : -1, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "bosque", 3, c -> c.sb < 0.3 && c.ka == 0);
        marks(m, "rio", 3, c -> c.biome == RIVERS);
        marks(m, "avenida", 3, c -> c.ka == 1);
        return m;
    }
}
