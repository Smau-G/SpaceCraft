package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** TRAPPIST-1 f: oceano com ilhas-esteira presas ao fundo por raizes e troncos-ilha de 60 blocos, ocos por dentro. */
final class Trappist1fTerrain extends Relief {
    private static final int MATS = 0, DEEP = 1, TRUNK = 2, LEVEL = 63;
    private final int moss, root, silt, stone, wood, water;
    private final Noise bed, zone, edge, tuft;
    private final Craters mats, trunks;

    Trappist1fTerrain(Body b) {
        super(b);
        moss = block("mat_moss"); root = block("mat_root"); silt = block("tide_silt"); stone = block("tide_stone"); wood = block("trunk_wood"); water = block("minecraft:water", 0x2E7A70);
        bed = noise(1, 420, 4); zone = noise(2, 800, 3); edge = noise(3, 26, 3); tuft = noise(4, 20, 2);
        trunks = scatter(21, 320, 0.9, 13, 21, 1, (x, z) -> true);
        mats = scatter(20, 92, 0.85, 9, 44, 1.5, (x, z) -> zone.at(x, z) > -0.12 && closest(trunks, x, z) > 1.6);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), e = edge.at(x, z), floor = 24 + bed.at(x, z) * 19 + r;
        c.se = floor; c.biome = zone.at(x, z) > -0.12 ? MATS : DEEP; c.sd = tuft.at(x, z);
        double[] q = {0, 0, 0, 0};
        mats.near(x, z, (k, t, dx, dz) -> {
            double u = t + e * 0.22;
            if (u < 1 && u > (k.age > 0.6 ? 0.34 : -1)) { double y = 1 + 2.4 * (1 - u) + (k.age > 0.6 ? 0 : 1.5 * (1 - u * u)); if (y > q[0]) q[0] = y; }
            int n = 3 + (int) (k.age * 5);
            for (int i = 0; i < n; i++) { double a = i * 6.2832 / n + k.age * 9, rr = k.r * 0.55; if (Math.hypot(dx - Math.cos(a) * rr, dz - Math.sin(a) * rr) < 1.6 + k.r * 0.02) q[1] = 1; }
        });
        trunks.near(x, z, (k, t, dx, dz) -> {
            double a = Math.atan2(dz, dx), u = t * (1 + 0.10 * Math.sin(a * 5 + k.x) + 0.05 * Math.sin(a * 9));
            if (u < 1.9) q[1] = Math.max(q[1], Math.sin(a * 5 + k.x) < -0.55 && u > 1 ? 2 : 0);
            if (u < 1) { q[2] = LEVEL + 50 + 16 * k.age - 7 * step(0.7, 1, u); q[3] = u; q[0] = 1; }
            else if (u < 1.5 && Math.sin(a * 5 + k.x) < -0.4) { double y = 14 * (1.5 - u) * 2; if (y > q[0]) { q[0] = y; q[1] = 2; } }
        });
        c.ka = (int) q[1];
        if (q[2] > 0) {
            c.biome = TRUNK; c.kb = 2; c.h = q[2];
            // salas empilhadas dentro do tronco
            if (q[3] < 0.62) for (int i = 0; i < 3; i++) c.span(LEVEL + 4 + i * 15, LEVEL + 13 + i * 15 - 3 * q[3]);
        } else if (q[0] > 0) { c.kb = 1; c.h = LEVEL + q[0]; if (c.ka == 2) c.biome = TRUNK; } else c.h = Math.max(LEVEL + 0.5, floor);
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y, floor = Noise.floor(c.se);
        if (c.kb == 2) { if (c.open(y)) return AIR; return d < 1 ? moss : y > floor - 6 ? wood : stone; }
        if (c.kb == 1) {
            if (c.ka == 2) return y > floor - 4 ? wood : stone;
            if (d < 5) return d == 0 ? c.sd < -0.6 ? root : moss : root;
        }
        if (y > floor) return c.ka == 1 && c.kb == 1 ? root : c.ka == 2 && y < floor + 8 ? wood : water;
        return floor - y < 4 ? silt : stone;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "esteira", 3, c -> c.kb == 1 && c.ka == 1);
        marks(m, "tronco", 3, c -> c.kb == 2 && c.spans > 0);
        marks(m, "fundo", 2, c -> c.biome == DEEP && c.kb == 0);
        return m;
    }
}
