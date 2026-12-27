package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Encelado: neve fofa e fundissima ao norte, quatro listras de tigre ao sul com bocas de jato no fundo. */
final class EnceladusTerrain extends Relief {
    private static final int SNOW = 0, STRIPES = 1, OLD = 2;
    private final int powder, ice, stripe, rim;
    private final double mid;
    private final Noise land, zone, soft, depth, side;
    private final Craters old, vents;

    EnceladusTerrain(Body b) {
        super(b);
        powder = block("enceladus_powder"); ice = block("enceladus_ice"); stripe = block("enceladus_stripe_ice"); rim = block("enceladus_vent_rim");
        mid = halfZ * 0.55;
        land = noise(1, 210, 3); zone = noise(2, 420, 3); soft = noise(3, 95, 2); depth = noise(4, 120, 2); side = noise(5, 300, 2);
        old = scatter(20, 120, 0.75, 16, 60, 1.4, (x, z) -> z < mid - 200); vents = scatter(21, 46, 0.8, 4, 6, 1, (x, z) -> true);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), south = step(mid - 270, mid - 190, z);
        double v = even(zone.at(x, z)), bare = step(0.66, 0.74, v) * (1 - south);
        double base = 100 + land.at(x, z) * 9 + dents(old, lap(x + a * 5), z + b * 5, 0.5 + 0.4 * bare);
        double snow = (6 + 11 * step(-0.6, 0.6, soft.at(x, z))) * (1 - bare) * (1 - south * 0.75);
        double h = base + snow + r * 0.3 * bare;
        c.biome = bare > 0.5 ? OLD : SNOW;
        if (south > 0) {
            double u = z - mid + side.at(x, z) * 34 + b * 6, lane = Math.round(Math.max(-1.5, Math.min(1.5, u / 130 + 0)) - 0.5) + 0.5, d = Math.abs(u - lane * 130) + a * 1.2;
            // risquinhos paralelos no gelo entre as listras
            h += south * (crest(phase(x, u, 0, 17, 0), 2) * 2.6 - 1);
            double lip = Math.exp(-Math.pow((d - 17) / 7, 2)) * 9, cut = step(11.5, 6, d);
            h += south * lip;
            double floor = 58 + depth.at(x, z) * 6;
            h = lerp(h, floor, cut * south);
            if (d < 30) c.biome = STRIPES;
            c.sa = d;
            if (cut > 0.95) {
                double[] t = {9};
                vents.near(x, z, (k, e, dx, dz) -> t[0] = Math.min(t[0], e));
                if (t[0] < 0.55) { h = -34; c.ka = 1; } else if (t[0] < 1) { h = floor + 2; c.ka = 2; }
            }
        } else c.sa = 99;
        c.sb = snow;
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.ka == 2 && d < 6) return rim;
        if (c.ka == 1 || c.sa < 13) return stripe;
        if (c.sa < 24) return d < 3 && c.slope < 1.4 ? powder : stripe;
        if (c.biome == OLD) return c.slope < 0.4 && dice(c) < 0.25 && d == 0 ? powder : ice;
        return d < c.sb && c.slope < 2 ? powder : ice;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 15, 0.4, 3, c -> c.sa > 18 && c.sa < 60 || c.biome == OLD ? ice : -1, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "listra", 3, c -> c.sa > 15 && c.sa < 18); marks(m, "jato", 3, c -> c.ka == 1); marks(m, "neve", 2, c -> c.biome == SNOW && c.sa > 90); marks(m, "velho", 2, c -> c.biome == OLD);
        return m;
    }
}
