package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Teegarden b: brejo morno de pocas acesas, mangue de raizes em arco, vulcoes de lama e gelo fino sobre agua preta. */
final class TeegardenBTerrain extends Relief {
    private static final int MARSH = 0, MANGROVE = 1, MUD = 2, NIGHT = 3, LEVEL = 63;
    private final int peat, roots, tuff, ice, log, leaves, water;
    private final Noise zone, land, pool, channel, speck, cave;
    private final Craters cones;

    TeegardenBTerrain(Body b) {
        super(b);
        peat = block("tee_black_peat"); roots = block("tee_root_mat"); tuff = block("tee_dark_tuff"); ice = block("tee_thin_ice"); log = block("tee_arch_log"); leaves = block("tee_lantern_leaves"); water = block("minecraft:water", 0x3A6A6A);
        zone = noise(1, 1100, 4); land = noise(2, 420, 4); pool = noise(3, 110, 4); channel = noise(4, 260, 3); speck = noise(5, 30, 3); cave = noise(6, 90, 2);
        cones = scatter(20, 150, 0.85, 34, 72, 1.2, (x, z) -> zone(x, z) > 0.78 && night(x, z) < 0.3);
        treeGap = 13;
    }

    private double zone(double x, double z) { return even(zone.at(x, z)); }
    private double night(double x, double z) { return step(-0.66, -0.76, Math.cos(x / circ * 6.2832) + zone.at(x, z) * 0.15); }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), v = zone(x, z), n = night(x, z), l = land.at(x, z), p = pool.at(x, z);
        // patamares baixos: 3 niveis de turfa, com pocas ligadas por canais
        double plate = terrace(l * 7 + p * 1.6 + 7, 3.4, 0.22), h = 59.5 + plate + r * 0.35;
        double ch = Math.abs(channel.at(x, z));
        h = Math.min(h, 59.5 + step(0.03, 0.075, ch) * 14);
        c.biome = n > 0.5 ? NIGHT : v > 0.78 ? MUD : v < 0.33 ? MANGROVE : MARSH;
        if (c.biome == MANGROVE) h = Math.min(h, 62.2 + p * 2.2);
        double[] q = {h, 0};
        cones.near(lap(x + a * 4), z + b * 4, (k, t, dx, dz) -> {
            double top = 12 + 14 * k.age, y = 63 + cone(Math.min(1, t), 1.5) * top + Math.sin(Math.atan2(dz, dx) * 9 + a * 2) * 0.7;
            if (t < 0.17) { y = 63 + Math.pow(0.83, 1.5) * top - 2.5; q[1] = 1; }
            if (t < 1 && y > q[0]) q[0] = y; else if (t >= 0.17) return;
            c.kb = 2;
        });
        h = q[0]; if (q[1] == 1) c.ka = 1;
        c.sa = h; c.sb = speck.at(x, z); c.sc = p;
        boolean wet = h < LEVEL;
        if (wet) c.kb = 1;
        if (cave.at(x, z) > 0.15) c.span(30, 35 + 6 * cave.at(x, z));
        c.h = wet ? LEVEL + 0.5 : h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.sa) : c.top, d = floor - y;
        if (y > floor) return c.biome == NIGHT && y == LEVEL ? ice : water;
        if (c.spans > 0 && c.open(y)) return y < 33 ? water : AIR;
        if (c.ka == 1 && d < 2) return water;
        if (d > 7 || c.kb == 2) return tuff;
        return switch (c.biome) {
            case MANGROVE -> d < 3 ? c.sb > -0.2 ? roots : peat : d < 6 ? peat : tuff;
            case MUD -> c.sb > 0.2 && d < 2 ? peat : tuff;
            case NIGHT -> d == 0 && c.kb == 0 && c.sb > -0.1 ? ice : d < 5 ? peat : tuff;
            default -> c.slope > 1.9 ? tuff : d < 5 ? peat : tuff;
        };
    }

    @Override Tree tree(Column c, double p) {
        double want = c.sa < 60.5 || c.kb == 2 ? 0 : c.biome == MANGROVE ? 0.62 : c.biome == MARSH ? 0.09 : c.biome == NIGHT && c.kb == 0 ? 0.03 : 0;
        return p > want ? null : new Tree(Shape.ARCH, 11 + (int) (p / want * 5), 1, log, leaves);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "brejo", 3, c -> c.biome == MARSH && c.kb == 0); marks(m, "mangue", 3, c -> c.biome == MANGROVE); marks(m, "vulcao", 3, c -> c.ka == 1); marks(m, "gelo", 2, c -> c.biome == NIGHT);
        return m;
    }
}
