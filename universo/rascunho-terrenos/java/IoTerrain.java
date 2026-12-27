package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Io: enxofre em aneis de cor em volta de cada caldeira, lagos de lava com crosta, e montanhas em bloco tombado. */
final class IoTerrain extends Relief {
    private static final int SULFUR = 0, RED = 1, PATERA = 2, FROST = 3;
    /** A celula guarda a zona de cor; a caldeira ocupa o meio dela. */
    private static final double HOLE = 0.30;
    private final int yellow, red, frost, crust, rock, lava;
    private final Noise land, wx, wz, rough, spread, white, massif, mount;
    private final Craters volcanoes, peaks, geysers;
    private final Cells rafts;

    IoTerrain(Body b) {
        super(b);
        yellow = block("io_yellow_sulfur"); red = block("io_red_sulfur"); frost = block("io_sulfur_frost"); crust = block("io_black_crust"); rock = block("io_rock");
        lava = block("minecraft:lava", 0xF0701A);
        land = noise(1, 480, 4); wx = noise(2, 70, 3); wz = noise(3, 70, 3); rough = noise(4, 17, 2); spread = noise(5, 190, 4); white = noise(6, 620, 4);
        massif = new Noise(seed + 7, circ, 90, 4, 0.5); mount = noise(8, 45, 3);
        volcanoes = scatter(20, 600, 0.9, 130, 315, 1.5, (x, z) -> Math.abs(z) < halfZ * 0.86);
        peaks = scatter(21, 900, 0.42, 120, 190, 1, (x, z) -> { double[] t = {9}; volcanoes.near(x, z, (k, u, dx, dz) -> t[0] = Math.min(t[0], u)); return t[0] > 1.1; });
        geysers = scatter(22, 90, 0.4, 5, 11, 1, (x, z) -> true);
        rafts = new Cells(30, 17);
        for (var c : volcanoes.all) c.ground = Math.floor(80 + land.at(c.x, c.z) * 9);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), r = rough.at(x, z), px = lap(x + a * 8), pz = z + b * 8;
        double[] h = {80 + land.at(x, z) * 13 + r * 0.8}, q = {9, 0, 0, 9};
        volcanoes.near(px, pz, (k, t, dx, dz) -> { if (t < q[0]) { q[0] = t; q[1] = k.ground; q[2] = k.r; q[3] = k.age; } });
        double t = q[0] / HOLE, u = t + spread.at(x, z) * (0.35 + 0.25 * t) * 0.8;
        if (q[0] < 9) {
            h[0] = lerp(h[0], q[1] + r * 0.6, step(2.2, 1.1, t));
            // campo de derrames em lobulos, um por cima do outro
            if (t > 1 && t < 3) h[0] += Math.floor(step(3, 1.05, t + spread.at(x, z) * 0.5) * 4) * 1.6;
            double ledge = q[3] < 0.5 ? step(0.80, 0.77, t) * 9 : 0, wall = step(1.0, 0.955, t + r * 0.012);
            if (wall > 0) h[0] -= wall * 11 + ledge + (q[3] < 0.5 ? 0 : wall * 9);
            if (t < (q[3] < 0.5 ? 0.76 : 0.94)) {
                Cell o = new Cell();
                rafts.at(lap(x + a * 4), z + b * 4, o);
                double lake = q[1] - 20;
                boolean open = o.edge < 0.9 + 1.4 * step(-0.2, 0.5, spread.at(x, z)) || rafts.rand(o, 1) < 0.16;
                h[0] = lake;
                c.ka = open ? 1 : 2;
                if (!open && rafts.rand(o, 2) > 0.9 && o.edge > 3) { h[0] = lake + 2 + (o.edge - 3) * 1.5; c.ka = 3; }
            }
        }
        peaks.near(lap(x + a * 14), z + b * 14, (k, e, dx, dz) -> {
            if (e > 1.15) return;
            // bloco de crosta inclinado: uma rampa longa de um lado, um paredao do outro
            double w = k.x * 3.1 + k.z, s = (dx * Math.cos(w) + dz * Math.sin(w)) / k.r, side = (dz * Math.cos(w) - dx * Math.sin(w)) / k.r;
            double foot = step(1.12, 0.80, e + Math.abs(side) * 0.15), ramp = Math.pow(Math.max(0, (s + 1) / 1.75), 1.35) * step(0.80, 0.60, s);
            double y = foot * ramp * (105 + 85 * k.age) * (0.72 + 0.42 * massif.massif(x, z)) * (1 - 0.35 * side * side);
            y += foot * ramp * mount.at(x, z) * 9;
            if (y > 1) { h[0] += y; c.sc = Math.max(c.sc, y); }
        });
        boolean cold = even(white.at(x, z) + Math.max(0, Math.abs(z) / halfZ - 0.6) * 0.7) > 0.80;
        // algumas caldeiras cospem uma pluma alta, que cai longe e desenha um anel vermelho largo
        double lobe = spread.at(x + 900, z) * 0.45, plume = q[3] > 0.55 && q[0] < 9 ? step(0.32, 0, Math.abs(t + lobe - 2.85)) : 0;
        c.sd = plume;
        c.biome = t < 1.3 + spread.at(x + 400, z) * 0.6 && q[0] < 9 ? PATERA : (u < 2.1 || plume > 0.45) && q[0] < 9 ? RED : cold ? FROST : SULFUR;
        if (c.biome == FROST && c.sc == 0) geysers.near(x, z, (k, e, dx, dz) -> { h[0] += e < 0.28 ? cone(0.28, 1.4) * 7 - 4 : cone(Math.min(1, e), 1.4) * 7; if (e < 0.28) c.kb = 1; });
        c.sa = u; c.sb = spread.at(x, z);
        c.h = h[0];
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        double r = Noise.rand((int) c.x, (int) c.z, 43);
        if (c.ka == 1) return d < 7 ? lava : crust;
        if (c.ka == 2) return d == 0 ? crust : d < 7 ? lava : crust;
        if (c.ka == 3) return crust;
        if (c.sc > 5) {
            if (c.slope < 1.1 && d < 2 && mount.at(c.x, c.z) + r * 0.3 > 0.05) return c.h > 170 ? frost : yellow;
            return rock;
        }
        if (c.slope > 1.7) return c.biome == PATERA && d < 9 ? crust : rock;
        if (d > 5) return rock;
        r = Math.max(0, Math.min(1, 0.5 + rough.at(c.x, c.z) * 0.42 + mount.at(c.x, c.z) * 0.30 + (r - 0.5) * 0.22)); // manchas, nao chuvisco
        double u = c.sa + (r - 0.5) * 0.45;
        return switch (c.biome) {
            case PATERA -> u < 1.75 ? crust : red;
            case RED -> d > 2 ? yellow : c.sd > 0.45 ? r < c.sd ? red : yellow : u < 1.2 ? crust : u < 2.15 ? red : r < 0.5 ? red : yellow;
            case FROST -> d < 2 ? frost : yellow;
            default -> d > 1 ? yellow : white.at(c.x, c.z) + c.sb * 0.4 < -0.42 + r * 0.25 ? red : c.sb > 0.42 + r * 0.2 ? frost : c.slope > 1.2 && r < 0.4 ? rock : yellow;
        };
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 18, 0.35, 3.8, c -> c.ka > 0 ? -1 : c.sc > 2 && c.sc < 40 ? rock : c.biome == PATERA ? crust : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        int i = 0;
        for (var k : volcanoes.all) if (i < 4 && Math.abs(k.z) < halfZ * 0.7) m.put("caldeira" + i++, new double[] {k.x, k.z, k.r * HOLE});
        i = 0;
        for (var k : peaks.all) if (i < 4) m.put("montanha" + i++, new double[] {k.x, k.z, k.r});
        marks(m, "geada", 2, c -> c.biome == FROST); marks(m, "vermelho", 2, c -> c.biome == RED);
        return m;
    }
}
