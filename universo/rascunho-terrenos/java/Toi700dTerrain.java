package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** TOI-700 d: tudo alinhado com o vento. Quilhas compridas, lombadas em gota, dunas retas no calor e neve talhada no frio. */
final class Toi700dTerrain extends Relief {
    private static final int PRAIRIE = 0, YARDANG = 1, DUNES = 2, ICE = 3;
    private final int grass, silt, stone, sand, ice, log, leaves;
    private final Noise zone, land, lane, cut, fine, long1;
    private final Craters drops;
    private final Paths canyons;

    Toi700dTerrain(Body b) {
        super(b);
        grass = block("t700_bent_grass"); silt = block("t700_silt"); stone = block("t700_wind_stone"); sand = block("t700_noon_sand"); ice = block("t700_blown_ice"); log = block("t700_anchor_log"); leaves = block("t700_flag_leaves");
        zone = noise(1, 1300, 4); land = noise(2, 620, 3); lane = noise(3, 280, 3); cut = noise(4, 70, 3); fine = noise(5, 22, 2); long1 = noise(6, 900, 2);
        drops = scatter(20, 150, 0.7, 26, 70, 1.2, (x, z) -> true); canyons = walks(21, 44, 60, 22, 11, 24, 0.07, 1.9, (x, z) -> Math.abs(Math.cos(x / circ * 6.2832)) < 0.8);
        treeGap = 15;
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), sun = Math.cos(x / circ * 6.2832) + zone.at(x, z) * 0.22;
        double hot = step(0.72, 0.80, sun), cold = step(-0.72, -0.80, sun), l = land.at(x, z), h = 74 + l * 9 + r * 0.4;
        // vento de oeste para leste: as linhas correm em x e so ondulam de leve
        double yard = step(0.60, 0.68, even(zone.at(x + 4000, z))) * (1 - hot) * (1 - cold);
        double[] q = {0};
        drops.near(x, z, (k, t, dx, dz) -> {
            // gota: cabeca redonda contra o vento, cauda longa atras
            double u = dx / k.r, w = Math.abs(dz) / (k.r * 0.26), e = u < -0.45 ? Math.hypot((u + 0.45) * 3.6, w) : Math.hypot(Math.max(0, u + 0.45) * 0.72, w / Math.max(0.25, 1 - (u + 0.45) * 0.55));
            if (e < 1) q[0] = Math.max(q[0], Math.sqrt(1 - e * e) * (4 + k.r * 0.07));
        });
        h += q[0] * (1 - hot);
        c.biome = hot > 0.5 ? DUNES : cold > 0.5 ? ICE : yard > 0.5 ? YARDANG : PRAIRIE;
        if (yard > 0) {
            double f = phase(x, z, 0, 33, lane.at(x * 0.5, z) * 0.7 + long1.at(x, z) * 0.8), g = crest(f, 0.9);
            double len = step(-0.35, 0.15, long1.at(x + 700, z * 1) + cut.at(x, z) * 0.35), top = (8 + 17 * step(-0.6, 0.6, lane.at(x + 300, z))) * len;
            double y = step(0.42, 0.72, g + a * 0.05) * top;
            h += yard * (terrace(y + r * 0.8, 4, 0.5) - 1);
            c.sa = y * yard;
        }
        if (hot > 0) { double f = phase(x, z, 0, 74, lane.at(x, z) * 0.55); h = lerp(h, 70 + l * 5 + dune(f) * 24 + Math.max(0, Math.sin(z * 0.8 + a * 4)) * 0.6, hot); c.sb = dune(f); }
        if (cold > 0) { double f = phase(x, z, 0, 9, fine.at(x * 0.4, z) * 0.9 + long1.at(x, z) * 2); h = lerp(h, h - q[0] * 0.4 + Math.max(0, dune(f) - 0.45) * 5 * step(-0.4, 0.3, cut.at(x, z)), cold); }
        Paths.Hit p = new Paths.Hit();
        if (canyons.nearest(lap(x + a * 12), z + b * 12, p) && p.t < 1.9) {
            double wall = step(0.75, 1.15, p.t), y = lerp(38 + r + p.t * 2, h, terrace(wall * 4 + a * 0.2, 1, 0.5) / 4);
            if (y < h) { h = y; if (p.t < 1.05) c.ka = 1; }
        }
        c.sc = cut.at(x, z);
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.ka == 1) return c.slope > 1.2 || d > 2 ? stone : c.sc > -0.1 ? d == 0 ? grass : silt : silt;
        if (d > 16) return stone;
        double r = dice(c);
        return switch (c.biome) {
            case DUNES -> d < 4 || c.sb > 0.2 ? sand : stone;
            case ICE -> d < 4 ? ice : d < 8 ? silt : stone;
            case YARDANG -> c.sa < 1.5 && c.slope < 1 && c.sc + r * 0.2 > 0.05 ? d < 1 ? grass : d < 3 ? silt : stone : c.sa < 1 && d < 1 && c.sc < -0.3 ? silt : stone;
            default -> c.slope > 1.6 ? stone : d == 0 ? c.sc < -0.62 ? silt : grass : d < 5 ? silt : stone;
        };
    }

    @Override Tree tree(Column c, double p) {
        double want = c.ka == 1 ? 0.35 : c.biome == PRAIRIE ? 0.16 : c.biome == YARDANG && c.sa < 1 ? 0.10 : 0;
        return p > want ? null : new Tree(Shape.FLAG, 5 + (int) (p / want * 4), 1, log, leaves);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 26, 0.3, 2.8, c -> c.biome == DUNES || c.sa > 2 ? -1 : stone, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "pradaria", 3, c -> c.biome == PRAIRIE && c.ka == 0); marks(m, "quilha", 3, c -> c.biome == YARDANG && c.sa > 8); marks(m, "duna", 2, c -> c.sb > 0.9); marks(m, "gelo", 2, c -> c.biome == ICE); marks(m, "canion", 2, c -> c.ka == 1);
        return m;
    }
}
