package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Proxima b: mata preta de arvores-leque no crepusculo, planalto de brasa no dia, geleira de fendas verdes na noite. */
final class ProximaBTerrain extends Relief {
    private static final int CANOPY = 0, EMBER = 1, NIGHT = 2;
    private final int turf, soil, red, wood, resin, snow, ice, wine;
    private final Noise land, zone, valley, lake, crack, glade;
    private final Craters pillars;

    ProximaBTerrain(Body b) {
        super(b);
        turf = block("proxima_velvet_turf"); soil = block("proxima_soil"); red = block("proxima_red_stone"); wood = block("fan_wood"); resin = block("resin_clot", 0xB0482A);
        snow = block("minecraft:snow_block", 0xD8C8D4); ice = block("minecraft:packed_ice", 0x7FA8A0); wine = block("minecraft:water", 0x6A1E38);
        land = noise(1, 560, 4); zone = noise(2, 900, 4); valley = noise(3, 480, 3); lake = noise(4, 210, 3); crack = noise(5, 90, 2); glade = noise(6, 120, 3);
        pillars = scatter(20, 60, 0.35, 2.5, 5.5, 1, (x, z) -> sun(x, z) > 0.5); treeGap = 11;
    }

    private double sun(double x, double z) { return Math.cos(x / circ * 6.2832) + zone.at(x, z) * 0.16; }

    @Override protected void sample(double x, double z, Column c) {
        double s = sun(x, z), r = grain.at(x, z), a = bentX.at(x, z), hot = step(0.44, 0.54, s), cold = step(-0.36, -0.46, s);
        double v = step(0, 0.20, Math.abs(valley.at(x, z))), h = 76 + land.at(x, z) * 17 + 9 * v;
        h = terrace(h + a * 1.2, 2.6, 0.3) + r * 0.3;
        c.biome = hot > 0.5 ? EMBER : cold > 0.5 ? NIGHT : CANOPY;
        if (hot > 0) {
            double t = terrace(92 + land.at(x, z) * 12 + a * 1.5, 5, 0.35), l = step(0.28, 0.40, lake.at(x, z) + a * 0.03);
            h = lerp(h, t, hot);
            if (l > 0 && hot > 0.95) { h = Math.min(h, t - 4 * l); c.ka = 1; c.sb = t - 1.2; }
            double[] q = {0};
            pillars.near(x, z, (k, t2, dx, dz) -> { if (t2 < 1) q[0] = Math.max(q[0], (1 - t2 * t2 * 0.35) * (5 + 11 * k.age)); });
            if (q[0] > 0 && hot > 0.9) { h += q[0]; c.kb = 1; }
        }
        if (cold > 0) {
            double thick = 30 * step(0.05, 0.9, cold), f = crest(phase(x, z, 0, 46, crack.at(x, z) * 0.9 + land.at(x, z)), 1), gap = f < 0.09 && crack.at(x + 60, z) > -0.25 ? Math.min(24, thick) : 0;
            h += thick - gap; c.sc = thick; c.sd = gap;
        }
        c.sa = glade.at(x, z); c.se = h;
        if (c.ka == 1 && c.kb == 0 && h < c.sb) c.h = Noise.floor(c.sb) + 0.5; else { c.ka = 0; c.h = h; }
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.ka == 1 ? Noise.floor(c.se) : c.top, d = floor - y;
        if (y > floor) return wine;
        if (c.biome == NIGHT) return d < c.sc - c.sd ? d < 2 && c.sd == 0 && c.slope < 2.5 ? snow : ice : red;
        if (c.biome == EMBER) return c.kb == 1 && d < 14 ? resin : red;
        return d == 0 ? c.sa < -0.55 ? soil : turf : d < 5 ? soil : red;
    }

    @Override Tree tree(Column c, double p) {
        double want = c.biome == CANOPY && c.sa > -0.35 ? 0.55 : 0;
        return p > want ? null : new Tree(Shape.FAN, 8 + (int) (p / want * 9), 1, wood, wood);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "mata", 3, c -> c.biome == CANOPY && c.sa > 0);
        marks(m, "brasa", 2, c -> c.biome == EMBER && c.ka == 1);
        marks(m, "geleira", 3, c -> c.biome == NIGHT && c.sd > 5);
        return m;
    }
}
