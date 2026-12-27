package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Kepler-186 f: montanhas agudas, geleiras em lingua, taiga preta nos vales e terracos de fonte quente. */
final class Kepler186fTerrain extends Relief {
    private static final int TAIGA = 0, SNOW = 1, GLACIER = 2, SPRINGS = 3, LAKE = 70;
    private final int needle, snow, ice, crust, shale, log, leaves, water;
    private final Noise zone, peaks, valley, crack, warm, dust;
    private final Craters springs;

    Kepler186fTerrain(Body b) {
        super(b);
        needle = block("k186_needle_floor"); snow = block("k186_rose_snow_block"); ice = block("k186_glacier_ice"); crust = block("k186_mineral_crust"); shale = block("k186_dark_shale");
        log = block("k186_black_log"); leaves = block("k186_black_needles"); water = block("minecraft:water", 0x2A3A50);
        zone = noise(1, 1500, 4); peaks = new Noise(seed + 2, circ, 640, 5, 0.46); valley = noise(3, 820, 3); crack = noise(4, 60, 2); warm = noise(5, 380, 3); dust = noise(6, 48, 3);
        springs = scatter(20, 210, 0.8, 34, 80, 1.2, (x, z) -> warm.at(x, z) > 0.12 && zone(x, z) < 0.55);
        treeGap = 7;
    }

    private double zone(double x, double z) { return even(zone.at(x, z)); }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), v = zone(x, z), high = step(0.42, 0.78, v);
        double m = peaks.massif(lap(x + a * 8), z + b * 8), plain = 74 + peaks.at(x, z) * 5 + r * 0.6;
        // vale em U: fundo chato, parede que sobe de repente
        double u = Math.abs(valley.at(x, z)), wide = step(0.05, 0.24, u);
        double h = plain + high * Math.pow(m, 1.5) * 190 * (0.12 + 0.88 * wide) + high * a * 4 * m;
        c.biome = high > 0.35 ? SNOW : v > 0.30 ? TAIGA : SNOW;
        // lingua de gelo desce pelo meio do vale e termina num lago escuro
        double tongue = step(0.62, 0.72, v) * step(0.17, 0.10, u + b * 0.01);
        if (tongue > 0) {
            double top = plain + 14 + 34 * step(0.62, 0.95, v), f = crest(phase(x, z, 23, 31, crack.at(x, z) * 0.7), 1);
            double gap = f < 0.12 && crack.at(x + 90, z) > -0.1 ? 14 + 10 * crack.at(x + 90, z) : 0;
            h = lerp(h, Math.max(h * 0.2 + top * 0.8, top) - gap, tongue);
            if (tongue > 0.5) { c.biome = GLACIER; c.sa = gap; }
        }
        double tarn = step(0.55, 0.585, v) * step(0.645, 0.61, v) * step(0.12, 0.075, u);
        if (tarn > 0) h = lerp(h, 58, tarn);
        double[] q = {9, 0};
        if (tongue == 0) springs.near(lap(x + a * 5), z + b * 5, (k, t, dx, dz) -> { if (t < q[0]) { q[0] = t; q[1] = k.age; } });
        if (q[0] < 1) {
            // terracos minerais: bacias em degrau, cada uma com agua
            double e = q[0] + dust.at(x, z) * 0.07, lift = (1 - Math.min(1, Math.max(0, e))) * (12 + 14 * q[1]), k = Math.floor(lift / 3), f = lift / 3 - k;
            double y = Math.max(plain, 74) - 1 + k * 3 + (f < 0.16 ? 1.2 : 0);
            h = lerp(y, h, step(0.88, 1, q[0])); if (q[0] < 0.95) { c.biome = SPRINGS; if (f >= 0.16 && k > 0 && q[0] < 0.88) c.ka = 1; }
        }
        c.sb = h; c.sc = dust.at(x, z); c.sd = high * m;
        c.kb = h < LAKE && tarn > 0.1 ? 1 : 0;
        c.h = c.kb == 1 ? LAKE + 0.5 : h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.sb) : c.top, d = floor - y;
        if (y > floor || c.ka == 1 && d == 0) return water;
        if (d > 45) return shale;
        double r = dice(c);
        return switch (c.biome) {
            case GLACIER -> d < 45 ? d == 0 && c.sa == 0 && c.sc > 0.1 ? snow : ice : shale;
            case SPRINGS -> d < 6 ? crust : shale;
            case TAIGA -> c.slope > 1.7 ? shale : d < 1 ? c.sc > 0.55 ? snow : needle : d < 3 ? needle : shale;
            default -> c.kb == 1 || c.slope > 1.55 + c.sc * 0.5 + r * 0.3 ? shale : d < 3 ? snow : shale;
        };
    }

    @Override Tree tree(Column c, double p) {
        double want = c.kb == 1 ? 0 : c.biome == TAIGA ? 0.55 : c.biome == SNOW && c.h < 98 ? 0.05 : 0;
        return p > want ? null : new Tree(Shape.NEEDLE, 9 + (int) (p / want * 9), 1, log, leaves);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 23, 0.35, 4.4, c -> c.kb == 1 || c.biome == SPRINGS || c.biome == TAIGA ? -1 : shale, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "taiga", 3, c -> c.biome == TAIGA); marks(m, "geleira", 3, c -> c.biome == GLACIER); marks(m, "fonte", 3, c -> c.biome == SPRINGS); marks(m, "pico", 3, c -> c.h > 170); marks(m, "lago", 2, c -> c.kb == 1);
        return m;
    }
}
