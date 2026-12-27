package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Caronte: polo vermelho de areia, norte quebrado em blocos, o canion Serenidade e a planicie lisa com montes dentro de fossos. */
final class CharonTerrain extends Relief {
    private static final int RED = 0, NORTH = 1, SERENITY = 2, SOUTH = 3;
    private final int sand, ice, dock, glaze;
    private final Noise land, coast, step1, line, wave;
    private final Cells blocks;
    private final Craters craters, moats;
    private final Paths ruts;

    CharonTerrain(Body b) {
        super(b);
        sand = block("charon_red_sand"); ice = block("charon_grey_ice"); dock = block("charon_dock_stone"); glaze = block("charon_ammonia_glaze");
        land = noise(1, 360, 4); coast = noise(2, 260, 4); step1 = noise(3, 130, 2); line = noise(4, 640, 2); wave = noise(5, 90, 2);
        blocks = new Cells(20, 92); craters = scatter(21, 120, 0.7, 12, 52, 1.7, (x, z) -> z < 0); moats = scatter(22, 300, 0.55, 62, 105, 1, (x, z) -> z > 210);
        ruts = walks(23, 30, 40, 16, 3, 5, 0.03, 1.5, (x, z) -> z > 180);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), px = lap(x + a * 6), pz = z + b * 6, r = grain.at(x, z);
        double mid = line.at(x, 0) * 55, u = z - mid, w = 38 + 9 * step1.at(x, 3), d = Math.abs(u) + a * 5 + step1.at(x, z) * 6;
        double red = step(-0.62, -0.72, z / halfZ + coast.at(x, z) * 0.08), h;
        if (u < 0) {
            Cell o = new Cell();
            blocks.at(px, pz, o);
            h = 170 + land.at(x, z) * 14 + blocks.rand(o, 1) * 26 - step(4, 1, o.edge) * 12 + dents(craters, px, pz, 0.9) + r * 0.6;
            c.biome = NORTH;
            if (red > 0) {
                double f = phase(x, z, 0, 42, wave.at(x, z) * 0.9);
                h = lerp(h, 150 + dune(f) * 7 + land.at(x, z) * 4, red); if (red > 0.35) c.biome = RED;
            }
        } else {
            h = 158 + land.at(x, z) * 5 + r * 0.3;
            c.biome = SOUTH;
            Paths.Hit p = new Paths.Hit();
            if (ruts.nearest(px, pz, p) && p.t < 1) h -= 3.5 * (1 - p.t * p.t);
            double[] q = {h, 0};
            moats.near(px, pz, (k, t, dx, dz) -> {
                if (t > 1.05) return;
                double moat = step(1.05, 0.9, t) * 24, peak = step(0.68, 0.18, t + a * 0.07) * (62 + 34 * k.age);
                q[0] = h0(x, z) - moat + peak * (0.85 + 0.3 * step1.at(x + 200, z)); q[1] = peak;
            });
            h = q[0]; c.sa = q[1];
        }
        // Serenidade: 140 de fundo, com patamares e portos na parede
        double wall = step(w + 13, w - 4, d);
        if (wall > 0) {
            double y = lerp(h, 30 + r * 0.6, wall);
            if (wall < 0.98) y = terrace(y + b * 5, 27, 0.55);
            h = Math.min(h, y); c.biome = SERENITY; c.sb = wall;
        }
        // portos: gruta larga que entra na rocha a partir da beira
        double id = Math.floor(x / 160), cx = (id + 0.5) * 160, into = d - w + 2;
        if (into > -4 && into < 44 && Math.abs(x - cx) < 15 - into * 0.15 && Noise.rand((int) id, u < 0 ? 0 : 1, 71) < 0.6) c.span(31, 46 - into * 0.12);
        c.h = h;
    }

    private double h0(double x, double z) { return 158 + land.at(x, z) * 5; }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        if (c.spans > 0 && c.open(y + 1)) return glaze;
        int d = c.top - y;
        double r = dice(c);
        if (c.biome == SERENITY) return y > 118 + r * 4 && c.sb < 0.5 ? ice : dock;
        if (d > 12 || c.slope > 1.7) return y < 100 ? dock : ice;
        return switch (c.biome) {
            case RED -> d < 6 ? sand : ice;
            case SOUTH -> c.sa > 6 ? ice : d < 3 ? glaze : ice;
            default -> d == 0 && land.at(c.x + 500, c.z) * 0.7 + r * 0.25 - c.z / halfZ * 0.8 > 0.78 ? sand : ice;
        };
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 18, 0.3, 3.4, c -> c.biome == NORTH ? ice : c.biome == SERENITY && c.sb > 0.98 ? dock : -1, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "canion", 4, c -> c.biome == SERENITY && c.sb < 0.05); marks(m, "monte", 3, c -> c.sa > 60); marks(m, "vermelho", 2, c -> c.biome == RED); marks(m, "norte", 2, c -> c.biome == NORTH); marks(m, "porto", 3, c -> c.spans > 0);
        return m;
    }
}
