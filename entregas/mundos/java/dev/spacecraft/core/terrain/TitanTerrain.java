package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** Titan: dunas negras paralelas no equador, planaltos de gelo cortados por rios, e mares de metano perto dos polos. */
final class TitanTerrain extends Relief {
    private static final int DUNES = 0, RIVERS = 1, SEA = 2, HIGH = 3;
    private static final int LEVEL = 62;
    private final int sand, ice, cobble, mud, methane;
    private final Noise zone, zoneFine, land, wx, wz, rough, bend, gap, isles, plateau, wet;
    private final Craters lakes, volcanoes;
    private final Paths rivers;

    TitanTerrain(Body b) {
        super(b);
        sand = block("titan_tholin_sand"); ice = block("titan_ice_bedrock"); cobble = block("titan_cobble_ice"); mud = block("titan_shore_mud");
        methane = block("liquid_methane", 0x3A2A1C);
        zone = noise(1, 1500, 3); zoneFine = noise(2, 230, 4); land = noise(3, 600, 4); wx = noise(4, 80, 3); wz = noise(5, 80, 3); rough = noise(6, 18, 2);
        bend = noise(7, 700, 2); gap = noise(8, 210, 3); isles = noise(9, 150, 4); plateau = noise(10, 620, 4); wet = noise(11, 70, 2);
        lakes = scatter(20, 210, 0.6, 26, 82, 1.5, (x, z) -> north(x, z) > 0.45 && zone(x, z) < 0.64);
        volcanoes = scatter(21, 620, 0.7, 90, 150, 1, (x, z) -> { double v = zone(x, z); return north(x, z) < 0.80 && north(x, z) > 0.40 && v > 0.2; });
        rivers = drain();
    }

    /** 0 no equador, 1 nos polos, com borda ondulada. */
    private double north(double x, double z) { return Math.abs(z) / halfZ + zoneFine.at(x, z) * 0.05 + zone.at(x + 2000, z) * 0.16; }
    private double zone(double x, double z) { return even(zone.at(x, z) + zoneFine.at(x, z) * 0.12); }

    /** Rios em arvore: troncos que descem para os polos e galhos que entram neles. */
    private Paths drain() {
        Paths p = new Paths(circ, halfZ + 200);
        Random r = new Random(seed ^ 0x71A);
        for (int i = 0; i < 22; i++) {
            double side = i % 2 == 0 ? 1 : -1, x = (i + r.nextDouble()) * circ / 22, z = side * halfZ * (0.30 + 0.12 * r.nextDouble());
            branch(p, r, x, z, side * Math.PI / 2, 64, 13 + r.nextDouble() * 9, side, 0);
        }
        p.build(3.2, 14);
        return p;
    }

    private void branch(Paths p, Random r, double x, double z, double a, int len, double w, double side, int depth) {
        List<Paths.Node> n = new ArrayList<>();
        double turn = 0, home = a;
        for (int k = 0; k < len && Math.abs(z) < halfZ; k++) {
            double q = k / (double) len;
            n.add(new Paths.Node(x, z, w * (0.3 + 0.7 * q), 0, q));
            turn = turn * 0.7 + r.nextGaussian() * 0.16 - (a - home) * 0.12;
            a += turn;
            x += Math.cos(a) * 24; z += Math.sin(a) * 24;
            if (depth < 2 && k > 4 && r.nextDouble() < 0.11) {
                // o galho nasce longe e chega no tronco: anda para tras a partir daqui
                List<Paths.Node> g = new ArrayList<>();
                double bx = x, bz = z, ba = a + Math.PI + (r.nextBoolean() ? 1 : -1) * (0.5 + 0.5 * r.nextDouble()), bt = 0;
                int m = 7 + r.nextInt(12);
                for (int i = 0; i < m; i++) {
                    g.add(new Paths.Node(bx, bz, w * (0.3 + 0.5 * q) * (1 - 0.7 * i / m) + 1.5, 0, q * (1 - i / (double) m)));
                    bt = bt * 0.7 + r.nextGaussian() * 0.18;
                    ba += bt;
                    bx += Math.cos(ba) * 18; bz += Math.sin(ba) * 18;
                }
                p.add(g);
            }
        }
        if (n.size() > 5) p.add(n);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), px = lap(x + a * 9), pz = z + b * 9, r = rough.at(x, z);
        double nth = north(x, z), v = zone(x, z), l = land.at(x, z);
        double dunes = step(0.40, 0.34, nth), sea = step(0.62, 0.72, nth) * step(0.30, 0.46, v);
        // planalto em degraus, mais alto longe das dunas
        double hill = plateau.at(px, pz) + 0.30, high = step(0.66, 0.74, v) * (1 - dunes);
        double h = 70 + l * 7 + (step(0.02, 0.11, hill) * 15 + step(0.24, 0.32, hill) * 13) * (1 - dunes) * (1 - sea) + r;
        h += high * (22 + 26 * step(-0.05, 0.05, plateau.at(px + 400, pz)) + 22 * step(0.18, 0.26, plateau.at(px + 400, pz)));
        c.biome = dunes > 0.5 ? DUNES : high > 0.5 ? HIGH : RIVERS;

        Paths.Hit t = new Paths.Hit();
        if (dunes < 1 && high < 0.6 && rivers.nearest(lap(x + a * 5), z + b * 5, t) && t.t < 3.2) {
            double bed = 58.5 + r * 0.6 - 1.5 * t.tag, wall = t.t < 1 ? 0 : Math.pow((t.t - 1) / 2.2, 0.75);
            double cut = lerp(bed, h, terrace(wall * 4, 1, 0.5) / 4);
            if (cut < h) { h = lerp(cut, h, dunes); if (t.t < 1.25) c.ka = 1; }
            if (t.t < 0.45 + 0.25 * t.tag && dunes < 0.3) h = Math.min(h, LEVEL - 1 - (1 - t.t) * 3);
        }
        if (dunes > 0) {
            // dunas correm de leste a oeste; as linhas se juntam em forquilhas onde a fase dobra
            double f = phase(x, z, 0, 58, bend.at(x, z) * 1.6 + a * 0.05), size = 0.72 + 0.4 * gap.at(x, z);
            double floor = 66 + l * 3, top = dune(f) * (15 + 9 * step(0, 0.5, l + 0.3)) * Math.max(0.12, Math.min(1, size + 0.35));
            h = lerp(h, floor + top + Math.max(0, Math.sin(z * 0.9 + a * 5 + x * 0.05)) * 0.6, dunes);
            c.sa = dune(f);
        }
        if (sea > 0) {
            double deep = 34 + isles.at(px, pz) * 13 + r, isle = step(0.42, 0.60, isles.at(px, pz)) * 34;
            h = lerp(h, deep + isle, sea);
        }
        double[] q = {h};
        if (sea < 0.4 && dunes < 0.2) lakes.near(px, pz, (k, u, dx, dz) -> {
            // lago com borda erguida, como panela
            double inside = step(1.0, 0.86, u), rim = Math.exp(-Math.pow((u - 1.06) / 0.09, 2)) * (6 + 6 * k.age);
            q[0] = lerp(q[0], LEVEL - 4 - 9 * (1 - u), inside) + rim * (1 - sea * 2);
        });
        h = q[0];
        volcanoes.near(px, pz, (k, u, dx, dz) -> {
            double y = cone(Math.min(1, u), 1.3) * (70 + 30 * k.age) + a * 3 * step(1, 0.5, u);
            if (u < 0.13) y = Math.min(y, cone(0.13, 1.3) * (70 + 30 * k.age) - 10);
            if (y > 2) { q[1 - 1] = Math.max(q[0], q[0] + y); c.kb = 1; }
        });
        h = q[0];
        if (c.kb == 1) c.biome = HIGH;
        else if (h < LEVEL + 3 && (sea > 0.2 || h < LEVEL)) c.biome = c.ka == 1 ? RIVERS : SEA;
        c.sb = h;
        c.h = h < LEVEL ? LEVEL + 0.5 : h;
        c.sd = l;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = Noise.floor(c.sb), d = Math.min(c.top, floor) - y;
        if (y > floor) return methane;
        if (d > 8) return ice;
        double r = Noise.rand((int) c.x, (int) c.z, 43);
        boolean under = c.sb < LEVEL;
        return switch (c.biome) {
            case DUNES -> d < 5 || c.sa > 0.2 ? sand : ice;
            case SEA -> d < 3 ? under || c.sb < LEVEL + 2.2 + r ? mud : cobble : ice;
            case RIVERS -> c.ka == 1 && c.slope < 1.6 ? d < 3 ? cobble : ice : c.slope > 1.3 ? ice : d < 2 ? wet.at(c.x, c.z) + r * 0.12 > 0.72 ? mud : c.sd + wet.at(c.x, c.z) * 0.3 + r * 0.08 > 0.55 ? sand : cobble : ice;
            default -> c.slope < 0.9 && d == 0 && wet.at(c.x, c.z) > 0.25 + r * 0.2 ? sand : ice;
        };
    }

    @Override protected int tint(Column c, int rgb) { return c.biome == DUNES ? scale(rgb, 0.8 + 0.4 * c.sa) : rgb; }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 11, 0.5, 2.6, c -> c.sb < LEVEL - 1 ? -1 : c.ka == 1 ? cobble : c.biome == RIVERS && Noise.rand((int) c.x, 5, 6) < 0.2 ? cobble : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "duna", 3, c -> c.biome == DUNES && c.sa > 0.9); marks(m, "rio", 4, c -> c.ka == 1 && c.sb < LEVEL);
        marks(m, "margem", 3, c -> c.biome == SEA && c.sb > LEVEL && c.sb < LEVEL + 2); marks(m, "vulcao", 2, c -> c.kb == 1 && c.h > 120); marks(m, "alto", 2, c -> c.biome == HIGH && c.kb == 0);
        return m;
    }
}
