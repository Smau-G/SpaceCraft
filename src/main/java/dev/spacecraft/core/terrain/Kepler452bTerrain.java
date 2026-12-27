package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Kepler-452 b, o novo Overworld: continentes velhos e gastos, rios largos em curva, mar raso, campina oliva e arvores-barril. */
final class Kepler452bTerrain extends Relief {
    private static final int MEADOW = 0, WOOD = 1, RANGE = 2, SEA = 3, STEPPE = 4, LEVEL = 63;
    private final int turf, loam, iron, granite, sand, log, leaves, water;
    private final Noise continent, coast, hills, range, wet, reef, moss;
    private final Paths rivers;

    Kepler452bTerrain(Body b) {
        super(b);
        turf = block("k452_olive_turf"); loam = block("k452_loam"); iron = block("k452_iron_loam"); granite = block("k452_old_granite"); sand = block("k452_shell_sand");
        log = block("k452_barrel_log"); leaves = block("k452_table_leaves"); water = block("minecraft:water", 0x3E7FA8);
        continent = noise(1, 3300, 4); coast = noise(2, 330, 4); hills = noise(3, 430, 3); range = noise(4, 760, 3); wet = noise(5, 1300, 4); reef = noise(6, 80, 3); moss = noise(7, 60, 3);
        rivers = walks(20, 60, 120, 26, 12, 21, 0.10, 4.2, (x, z) -> shore(x, z) > -0.02);
        treeGap = 13;
    }

    /** Positivo em terra firme. */
    private double shore(double x, double z) { return continent.at(x, z) + coast.at(x, z) * 0.13 + 0.07; }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), s = shore(x, z), land = step(0.0, 0.16, s);
        double old = step(0.10, 0.50, range.at(x, z)) * land, roll = hills.at(x, z);
        // tudo largo e redondo: serra de no maximo 60, sem pico
        double h = 63.5 + land * (5 + 9 * step(-0.6, 0.8, roll)) + roll * 2.5 * land + old * (24 + 34 * step(-0.2, 0.7, hills.at(x + 900, z) + a * 0.05)) + r * 0.5 * land;
        if (s < 0) h = 63.2 - 13 * step(0, -0.13, s) - 13 * step(-0.15, -0.5, s) + roll * 2 * step(0, -0.1, s) + step(0.35, 0.6, reef.at(x, z)) * 8 * step(-0.05, -0.12, s);
        double w = even(wet.at(x, z));
        c.biome = old > 0.45 ? RANGE : w > 0.70 ? STEPPE : w > 0.33 ? MEADOW : WOOD;
        Paths.Hit p = new Paths.Hit();
        if (s > -0.04 && rivers.nearest(lap(x + a * 14), z + b * 14, p) && p.t < 4.2) {
            // rio em curva com dois terracos de varzea
            double bed = 60.5 - 3.5 * (1 - Math.min(1, p.t)), t = p.t, bank = t < 1 ? 0 : (t - 1) / 3.2;
            double floor = t < 1 ? bed : 63.4 + (h - 63.4) * terrace(bank * 3, 1, 0.34) / 3;
            if (floor < h) h = floor;
            if (t < 1.25) c.ka = 1;
        }
        if (h < LEVEL + 2.6 && s < 0.05) c.biome = SEA;
        c.sa = moss.at(x, z); c.sb = h; c.sc = old;
        c.h = Math.max(h, LEVEL + 0.5);
        if (h < LEVEL) c.kb = 1;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.sb) : c.top, d = floor - y;
        if (y > floor) return water;
        if (d > 8) return granite;
        double r = dice(c);
        if (c.biome == SEA) return d < 4 ? sand : granite;
        if (c.ka == 1) return c.kb == 1 ? d < 2 ? r < 0.3 ? granite : sand : loam : d == 0 ? c.sa > 0 ? turf : sand : loam;
        return switch (c.biome) {
            case RANGE -> c.slope < 0.9 && d == 0 && c.sa + r * 0.3 > 0.12 ? turf : c.slope < 0.9 && d < 2 && c.sa > 0.15 ? loam : granite;
            case STEPPE -> d < 5 ? c.sa > 0.62 && d == 0 ? turf : iron : granite;
            default -> c.slope > 1.8 ? granite : d == 0 ? turf : d < 4 + r * 2 ? loam : granite;
        };
    }

    @Override Tree tree(Column c, double p) {
        if (c.kb == 1 || c.ka == 1 && p > 0.1) return null;
        double want = c.biome == WOOD ? 0.62 : c.biome == MEADOW ? 0.045 : c.biome == RANGE && c.sa > 0.2 ? 0.10 : c.biome == STEPPE ? 0.02 : 0;
        if (p > want) return null;
        double q = p / want;
        return new Tree(Shape.TABLE, 7 + (int) (q * 5), c.biome == WOOD ? q < 0.35 ? 5 : 3 : 2, log, leaves);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 21, 0.4, 4.6, c -> c.kb == 1 ? -1 : c.biome == RANGE || c.ka == 1 || c.biome == MEADOW && Noise.rand((int) c.x, 5, 6) < 0.12 ? granite : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "campina", 3, c -> c.biome == MEADOW && c.ka == 0); marks(m, "mata", 3, c -> c.biome == WOOD); marks(m, "rio", 3, c -> c.ka == 1 && c.kb == 0);
        marks(m, "serra", 2, c -> c.biome == RANGE && c.h > 105); marks(m, "praia", 3, c -> c.biome == SEA && c.kb == 0); marks(m, "estepe", 2, c -> c.biome == STEPPE);
        return m;
    }
}
