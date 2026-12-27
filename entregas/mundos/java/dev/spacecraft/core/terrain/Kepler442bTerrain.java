package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Kepler-442 b: mata de cobre em tres andares, brejo espelhado e torres de calcario cobertas de verde. */
final class Kepler442bTerrain extends Relief {
    private static final int FOREST = 0, GLOW = 1, MARSH = 2, KARST = 3, LEVEL = 62;
    private final int litter, soil, moss, mud, lime, log, leaves, water;
    private final Noise zone, dusk, land, root, pool, streak, cave;
    private final Craters towers, sinks, glades;

    Kepler442bTerrain(Body b) {
        super(b);
        litter = block("k442_leaf_litter"); soil = block("k442_root_soil"); moss = block("k442_glow_moss"); mud = block("k442_marsh_mud"); lime = block("k442_limestone");
        log = block("k442_copper_log"); leaves = block("k442_copper_leaves"); water = block("minecraft:water", 0x5A7048);
        zone = noise(1, 1500, 4); dusk = noise(2, 420, 4); land = noise(3, 340, 4); root = noise(4, 95, 3); pool = noise(5, 75, 3); streak = noise(6, 26, 2); cave = noise(7, 80, 2);
        towers = scatter(20, 82, 0.9, 13, 34, 1.3, (x, z) -> zone(x, z) > 0.80); sinks = scatter(21, 300, 0.4, 14, 30, 1, (x, z) -> zone(x, z) < 0.7 && zone(x, z) > 0.25); glades = scatter(22, 170, 0.45, 16, 34, 1, (x, z) -> true);
        treeGap = 11;
    }

    private double zone(double x, double z) { return even(zone.at(x, z) + root.at(x, z) * 0.02); }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), v = zone(x, z), marsh = step(0.225, 0.17, v), karst = step(0.77, 0.83, v);
        double h = 71 + land.at(x, z) * 8 + r * 0.5;
        // terracos de raiz: patamares de 12 presos por raizes grossas
        double t = root.at(x, z) + land.at(x + 400, z) * 0.5;
        h += (step(0.22, 0.27, t) * 6 + step(0.48, 0.52, t) * 6) * (1 - marsh) * (1 - karst);
        c.sd = t;
        double p = pool.at(x, z);
        h = lerp(h, 62.6 + p * 2.6, marsh);
        c.biome = marsh > 0.5 ? MARSH : karst > 0.5 ? KARST : even(dusk.at(x, z)) > 0.70 ? GLOW : FOREST;
        double[] q = {h, 0};
        if (karst > 0) towers.near(lap(x + a * 5), z + b * 5, (k, e, dx, dz) -> {
            // torre: parede quase reta, topo redondo
            double y = Math.pow(Math.max(0, 1 - Math.pow(e, 5)), 0.5) * (34 + 30 * k.age) * (0.9 + 0.12 * streak.at(x, z));
            if (e < 1 && y > q[1]) q[1] = y;
        });
        h += q[1]; c.sa = q[1];
        double s = closest(sinks, lap(x + a * 4), z + b * 4);
        if (s < 1 && marsh < 0.2) { h = Math.min(h, 32 + 5 * r + 42 * step(0.86, 1, s)); c.ka = 1; }
        c.sb = closest(glades, x, z);
        double n = cave.at(x, z);
        if (n > 0 && c.ka == 0) c.span(28 - 8 * n, 30 + 13 * n);
        c.se = h; c.sc = streak.at(x, z);
        c.kb = h < LEVEL && (marsh > 0.3) || c.ka == 1 && h < 34 ? 1 : 0;
        c.h = c.kb == 1 ? c.ka == 1 ? 34.5 : LEVEL + 0.5 : h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.se) : c.top, d = floor - y;
        if (y > floor) return water;
        if (c.spans > 0 && c.open(y)) return y < 26 ? water : AIR;
        if (c.ka == 1) return d < 1 && c.kb == 0 ? moss : lime;
        if (d > 9) return lime;
        double r = dice(c);
        return switch (c.biome) {
            case MARSH -> d < 4 ? c.kb == 0 && d == 0 && c.sc > 0.1 ? moss : mud : lime;
            case KARST -> c.sa > 3 ? c.slope < 1.3 && d < 2 ? d == 0 ? litter : soil : c.sc > 0.45 + r * 0.3 && d == 0 ? moss : lime : d == 0 ? litter : d < 4 ? soil : lime;
            case GLOW -> d == 0 ? c.sc + r * 0.4 > -0.2 ? moss : litter : d < 6 ? soil : lime;
            default -> c.slope > 1.5 ? c.sc > 0 ? soil : lime : d == 0 ? litter : d < 6 ? soil : lime;
        };
    }

    @Override Tree tree(Column c, double p) {
        if (c.kb == 1 || c.ka == 1 || c.sb < 1) return null;
        double want = c.biome == FOREST ? 0.52 : c.biome == GLOW ? 0.34 : c.biome == KARST ? c.sa > 12 ? 0.5 : 0.2 : 0.05;
        if (p > want) return null;
        double q = p / want;
        if (c.biome == KARST && c.sa > 12 || c.biome == MARSH) return new Tree(Shape.ROUND, 5 + (int) (q * 3), 1, log, leaves);
        return q < 0.55 ? new Tree(Shape.GIANT, 24 + (int) (q * 14), 3, log, leaves) : new Tree(Shape.ROUND, 9 + (int) (q * 6), 1, log, leaves);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "mata", 3, c -> c.biome == FOREST && c.sb < 0.3); marks(m, "brejo", 3, c -> c.biome == MARSH && c.kb == 0); marks(m, "torre", 3, c -> c.biome == KARST && c.sa < 1); marks(m, "aceso", 2, c -> c.biome == GLOW); marks(m, "dolina", 2, c -> c.ka == 1);
        return m;
    }
}
