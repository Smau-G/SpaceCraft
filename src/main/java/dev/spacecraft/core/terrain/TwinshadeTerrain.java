package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Twinshade: salina de placas hexagonais, dunas brancas em estrela e barbatanas de rocha rosada. */
final class TwinshadeTerrain extends Relief {
    private static final int FLATS = 0, DUNES = 1, FINS = 2;
    private final int hex, salt, sand, sandstone, fin;
    private final Noise zone, land, bend, cut;
    private final Craters stars;

    TwinshadeTerrain(Body b) {
        super(b);
        hex = block("hex_salt"); salt = block("salt_rock"); sand = block("ivory_sand"); sandstone = block("ivory_sandstone"); fin = block("fin_rock");
        zone = noise(1, 950, 4); land = noise(2, 420, 3); bend = noise(3, 300, 3); cut = noise(4, 190, 3);
        stars = scatter(20, 125, 0.9, 52, 92, 1, (x, z) -> even(zone.at(x, z)) > 0.34);
    }

    @Override protected void sample(double x, double z, Column c) {
        double w = even(zone.at(x, z) + bentX.at(x, z) * 0.012), r = grain.at(x, z);
        double dunes = step(0.36, 0.43, w) * step(0.75, 0.68, w), fins = step(0.70, 0.77, w), h = 72.4;
        c.biome = fins > 0.5 ? FINS : dunes > 0.5 ? DUNES : FLATS;
        if (c.biome == FLATS) {
            Cell o = new Cell();
            hex(x, z, 8, o);
            c.sa = o.edge; h += o.edge < 0.55 ? 0.7 : 0;
        }
        if (dunes > 0 || fins > 0) h = lerp(h, 74 + land.at(x, z) * 5 + r * 0.3, Math.max(dunes, fins));
        double[] q = {0};
        if (dunes > 0) stars.near(x, z, (k, t, dx, dz) -> {
            // duna em estrela: 3 a 5 bracos de crista fina que descem do centro
            int n = 3 + (int) (k.age * 2.99);
            double a = Math.atan2(dz, dx) + t * 0.7 * (k.age - 0.5) + k.x, arm = Math.pow(Math.abs(Math.cos(a * n / 2)), 3), y = Math.max(0, 1 - t / (0.42 + 0.58 * arm));
            q[0] = Math.max(q[0], Math.pow(y, 0.95) * (20 + 17 * k.age));
        });
        h += q[0] * dunes;
        if (fins > 0) {
            double f = phase(x, z, 0, 58, bend.at(x, z) * 0.8), g = crest(f, 1), len = step(-0.15, 0.35, cut.at(x, z) + land.at(x + 500, z) * 0.8);
            double y = Math.pow(step(0.90, 0.995, g), 0.7) * (24 + 40 * step(-0.6, 0.7, land.at(x + 900, z))) * len;
            h += y * fins; c.sb = y * fins;
        }
        c.sc = cut.at(x, z); c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        return switch (c.biome) {
            case FLATS -> d < 2 ? hex : d < 40 ? salt : fin;
            case DUNES -> d < 8 || y > 76 ? sand : d < 30 ? sandstone : fin;
            default -> c.sb < 2 && d < 3 ? c.sc > -0.1 ? sand : sandstone : fin;
        };
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "salina", 3, c -> c.biome == FLATS && c.sa > 2);
        marks(m, "duna", 3, c -> c.biome == DUNES && c.h > 95);
        marks(m, "barbatana", 3, c -> c.biome == FINS && c.sb > 25);
        return m;
    }
}
