package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Daybreak: planicie dourada boa para construir, mesas baixas, uma serra de vez em quando e agua escondida sob a terra viva. */
final class DaybreakTerrain extends Relief {
    private static final int PLAIN = 0, SPRINGS = 1, MESAS = 2;
    private final int dust, soil, stone, water;
    private final Noise zone, land, mesa, patch, table;
    private final Paths range;

    DaybreakTerrain(Body b) {
        super(b);
        dust = block("hope_dust"); soil = block("living_soil"); stone = block("daybreak_stone"); water = block("minecraft:water", 0x5E9AA0);
        zone = noise(1, 1000, 4); land = noise(2, 800, 3); mesa = noise(3, 260, 4); patch = noise(4, 60, 3); table = noise(5, 85, 2);
        range = walks(20, 9, 60, 26, 46, 80, 0.05, 1.2, (x, z) -> true);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), w = even(zone.at(x, z)), h = 76 + land.at(x, z) * 7 + r * 0.35;
        double m = mesa.at(x, z), high = step(0.66, 0.72, w), dip = step(0.30, 0.22, w);
        c.biome = high > 0.5 ? MESAS : dip > 0.5 ? SPRINGS : PLAIN;
        if (high > 0) { double t = step(0.10, 0.16, m + a * 0.012) * 11 + step(0.34, 0.39, m + b * 0.012) * 9; h += t * high; c.sa = t * high; }
        h -= 6 * dip;
        Paths.Hit p = new Paths.Hit();
        if (range.nearest(lap(x + a * 12), z + b * 12, p) && p.t < 1.2) {
            double t = Math.max(0, 1 - p.t / 1.15), y = Math.pow(t, 1.25) * (54 + 16 * table.at(x, z)) + Math.abs(patch.at(x, z)) * 7 * t;
            h += y; if (y > 6) { c.ka = 1; c.biome = MESAS; }
        }
        c.sb = patch.at(x, z); c.sc = dip;
        if (dip > 0.95 && c.ka == 0) {
            double t = table.at(x, z);
            if (t > 0.38) { c.kb = 1; c.sd = h - 1 - 3 * step(0.38, 0.6, t); } else if (t > -0.1) c.kb = 2;
        }
        if (w > 0.4 && w < 0.6 && Math.abs(table.at(x + 300, z)) < 0.12) c.span(44, 49);
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return y < 46 ? water : AIR;
        int d = c.top - y;
        if (c.kb == 1 && y > c.sd) return water;
        if (c.biome == SPRINGS) return c.kb == 2 && d > 3 && d < 7 ? water : d < 4 ? c.sb > -0.45 ? soil : dust : stone;
        if (c.biome == MESAS) return c.ka == 0 && c.sa < 1 && c.slope < 1.4 && d < 3 ? dust : c.ka == 1 && c.slope < 0.8 && d < 1 ? dust : stone;
        return d < 5 ? dust : stone;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "planicie", 2, c -> c.biome == PLAIN);
        marks(m, "fonte", 3, c -> c.kb == 1);
        marks(m, "mesa", 3, c -> c.sa > 15);
        marks(m, "serra", 3, c -> c.ka == 1 && c.h > 112);
        return m;
    }
}
