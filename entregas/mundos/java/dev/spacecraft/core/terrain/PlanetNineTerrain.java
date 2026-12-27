package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Planeta Nove: relevo esmagado, mesas baixas com rampa, veios de brasa em rede e fendas mornas. */
final class PlanetNineTerrain extends Relief {
    private static final int PLAIN = 0, GLASS = 1, RIFT = 2, FIELD = 3;
    private final int ground, stone, ember, trunk;
    private final Noise zone, land, table, glow, hall;
    private final Cells net;
    private final Paths rifts;
    private final Craters stumps;

    PlanetNineTerrain(Body b) {
        super(b);
        ground = block("nine_dark_ground"); stone = block("nine_heavy_stone"); ember = block("nine_ember_rock", 0x7A2A16); trunk = block("nine_glass_trunk");
        zone = noise(1, 1500, 4); land = noise(2, 1300, 3); table = noise(3, 340, 4); glow = noise(4, 420, 3); hall = noise(5, 90, 2);
        net = new Cells(20, 34); rifts = walks(21, 13, 70, 30, 62, 96, 0.06, 1.6, (x, z) -> true); stumps = scatter(22, 15, 0.55, 1.1, 2.4, 1, (x, z) -> { double v = even(zone.at(x, z)); return v > 0.55 && v < 0.82; });
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), px = lap(x + a * 10), pz = z + b * 10, r = grain.at(x, z), v = even(zone.at(x, z));
        double t = table.at(px, pz), g = glow.at(x, z);
        // mesa: subida longa de laje de um lado, corte curto do outro
        double h = 78 + land.at(x, z) * 14 + step(-0.05, 0.02, t) * 8 + step(0.20, 0.26, t) * 7 + step(0.42, 0.47, t) * 6 - step(0.05, 0.20, t) * 2 + r * 0.4;
        c.biome = v > 0.90 ? FIELD : v > 0.60 ? GLASS : PLAIN;
        Cell o = new Cell();
        net.at(px, pz, o);
        c.sa = o.edge; c.sb = g;
        if (o.edge < 1.5 && g > -0.15) h -= 1;
        Paths.Hit p = new Paths.Hit();
        if (rifts.nearest(lap(x + a * 16), z + b * 16, p) && p.t < 1.35) {
            double u = p.t, y = h - 100 * step(1.0, 0.42, u);
            if (u < 1 && u > 0.40) y = terrace(y + r, 11, 0.5);
            h = Math.min(h, y); if (u < 1.1) c.biome = RIFT; c.sc = 1 - u;
        } else if (c.biome == GLASS) {
            double s = closest(stumps, x, z);
            if (s < 1) { h += 4; c.ka = 1; }
        }
        double n = hall.at(x, z);
        if (n > 0.1 && c.biome != RIFT) c.span(38, 38 + 5 * step(0.1, 0.3, n));
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        int d = c.top - y;
        if (c.ka == 1 && d < 4) return trunk;
        if (d > 24) return stone;
        if (c.biome == RIFT) return c.sc > 0.55 || c.slope > 1 && dice(c) < 0.55 || d > 0 && c.sc > 0.1 ? ember : stone;
        if (c.sa < 0.75 + step(0, 0.6, c.sb) * 0.7 && c.sb > -0.15 && d < 3) return ember;
        return c.biome == FIELD || c.slope > 1.3 ? stone : d < 3 ? ground : stone;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 24, 0.3, 2.2, c -> c.ka == 1 || c.biome == RIFT ? -1 : stone, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "planicie", 2, c -> c.biome == PLAIN && c.sb > 0.2); marks(m, "vidro", 2, c -> c.biome == GLASS && c.ka == 0); marks(m, "fenda", 3, c -> c.biome == RIFT && c.sc < 0.05);
        return m;
    }
}
