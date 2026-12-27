package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Nuvem Dura: tres andares de nuvem solida em almofadas, ligados por cascatas congeladas; o buraco do ultimo andar so tem nuvem fina. */
final class HardcloudTerrain extends Relief {
    private static final int SHELF = 0, FALLS = 1, HOLLOWS = 2;
    private static final int[] DECK = {40, 150, 258};
    private final int cloud, ice, thin, frost;
    private final Noise zone, warm;
    private final Noise[] cover = new Noise[3];
    private final Craters[] puffs = new Craters[3];
    private final Craters falls;

    HardcloudTerrain(Body b) {
        super(b);
        cloud = block("packed_cloud"); ice = block("cloud_ice"); thin = block("thin_cloud"); frost = block("ammonia_frost");
        zone = noise(1, 800, 3); warm = noise(2, 60, 3);
        for (int i = 0; i < 3; i++) { cover[i] = noise(10 + i, i == 0 ? 520 : 430, 4); puffs[i] = scatter(20 + i, 23, 0.95, 11, 21, 1, (x, z) -> true); }
        falls = scatter(30, 170, 0.75, 9, 20, 1, (x, z) -> cover[1].at(x, z) > 0.05 && cover[2].at(x, z) > -0.05);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), f = closest(falls, x, z), w = even(zone.at(x, z));
        c.biome = f < 1.6 ? FALLS : w > 0.76 ? HOLLOWS : SHELF;
        double[] lo = new double[3], hi = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = cover[i].at(x, z) + (i == 0 ? 0.45 : i == 1 ? -0.02 : -0.14), t = step(-0.04, 0.24, v);
            double[] p = {0};
            // almofadas: soma de bolas, a beira do andar fica redonda
            puffs[i].near(x, z, (k, u, dx, dz) -> { if (u < 1) p[0] = Math.max(p[0], Math.sqrt(1 - u * u) * k.r * 0.55); });
            double puff = p[0] * (0.35 + 0.65 * t);
            hi[i] = DECK[i] + (t > 0 ? 4 + 9 * t + puff : -300); lo[i] = DECK[i] - (3 + 9 * t + puff * 0.9);
            if (i == 0 && t < 0.12) { hi[0] = DECK[0] + 1; lo[0] = DECK[0] - 1; }
        }
        boolean mid = hi[1] > 60, high = hi[2] > 60;
        double tube = f < 1 ? 1 : 0;
        c.sa = lo[0]; c.sb = f; c.sc = warm.at(x, z); c.sd = cover[0].at(x, z) + 0.45 < 0.02 ? 1 : 0;
        c.h = high ? hi[2] : mid ? hi[1] : hi[0];
        c.ka = high ? 2 : mid ? 1 : 0;
        if (tube == 0) { // fora da cascata, ar entre os andares
            double pinch = f < 1.6 ? 12 * (1.6 - f) / 0.6 : 0;
            if (mid) c.span(hi[0] + 1 + pinch, lo[1] - pinch);
            if (high) c.span((mid ? hi[1] : hi[0]) + 1 + pinch, lo[2] - pinch);
        }
        if (c.biome == HOLLOWS) { double n = Math.abs(warm.at(x + 77, z)); if (n < 0.13) { int k = c.ka; double m = (lo[k] + hi[k]) / 2; if (hi[k] - lo[k] > 13) c.span(m - 3, m + 3); } }
        c.se = r;
    }

    @Override public int block(Column c, int y) {
        if (y < c.sa || c.spans > 0 && c.open(y)) return AIR; // embaixo de tudo so ha gas
        int d = c.top - y;
        if (c.sd == 1 && c.ka == 0) return thin;
        if (c.biome == FALLS) return c.sb < 1.15 ? ice : d < 3 ? cloud : ice;
        if (c.biome == HOLLOWS && c.sc > 0.05) return d < 2 || c.open(y - 1) ? frost : ice;
        return d < 6 || c.open(y - 1) || c.open(y - 3) ? cloud : ice;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "andar", 3, c -> c.ka == 2 && c.biome == SHELF);
        marks(m, "cascata", 3, c -> c.sb < 0.5);
        marks(m, "fina", 2, c -> c.sd == 1 && c.ka == 0);
        marks(m, "meio", 2, c -> c.ka == 1 && c.spans > 0);
        return m;
    }
}
