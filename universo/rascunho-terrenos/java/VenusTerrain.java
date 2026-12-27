package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Venus: planicies de lava rachada, domos-panqueca, tesselas em grade e picos com neve de metal acima do y 150. */
final class VenusTerrain extends Relief {
    private static final int LAVA = 0, PANCAKE = 1, TESSERA = 2, PEAKS = 3;
    private final int rock, cracked, grid, frost;
    private final Noise zone, zoneFine, land, wx, wz, rough, fold, massif, snow, flow;
    private final Craters domes, coronae;
    private final Cells plates, shards;
    private final Paths channels;

    VenusTerrain(Body b) {
        super(b);
        rock = block("venus_rock"); cracked = block("venus_cracked_rock", 0x5E2A12); grid = block("venus_tessera_rock"); frost = block("galena_frost");
        zone = noise(1, 2300, 4); zoneFine = noise(2, 300, 3); land = noise(3, 900, 4);
        wx = noise(4, 90, 3); wz = noise(5, 90, 3); rough = noise(6, 18, 2);
        fold = noise(7, 420, 3); massif = new Noise(seed + 8, circ, 520, 5, 0.44); snow = noise(9, 60, 3); flow = noise(10, 240, 3);
        domes = scatter(20, 150, 0.95, 30, 70, 1.3, (x, z) -> { double v = zone(x, z); return v > 0.46 && v < 0.65 || v <= 0.46 && Noise.rand((int) x, (int) z, 3) < 0.10; });
        coronae = scatter(21, 900, 0.55, 150, 290, 1, (x, z) -> zone(x, z) < 0.42);
        plates = new Cells(30, 30); shards = new Cells(31, 9);
        channels = walks(40, 34, 90, 22, 7, 14, 0.09, 2.2, (x, z) -> zone(x, z) < 0.5);
    }

    private double zone(double x, double z) { return even(zone.at(x, z) + zoneFine.at(x, z) * 0.10); }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), v = zone(x, z), px = lap(x + a * 10), pz = z + b * 10, r = rough.at(x, z);
        double tess = step(0.635, 0.675, v), peak = step(0.80, 0.93, v);
        double[] h = {58 + land.at(x, z) * 11 + r * 0.7};
        c.biome = v < 0.45 ? LAVA : v < 0.655 ? PANCAKE : v < 0.85 ? TESSERA : PEAKS;

        // coroas: aneis de cristas em volta de um meio afundado
        if (tess < 1) coronae.near(px, pz, (k, t, dx, dz) -> {
            double ring = Math.exp(-Math.pow((t - 1) / 0.10, 2)) * 13 + Math.exp(-Math.pow((t - 1.22) / 0.07, 2)) * 7 + Math.exp(-Math.pow((t - 0.8) / 0.06, 2)) * 6;
            h[0] += (ring * (0.6 + 0.5 * flow.at(x, z)) - 8 * step(1, 0.6, t)) * (1 - tess);
        });

        // canal de lava: leito plano aberto em cima, com diques baixos dos lados
        Paths.Hit p = new Paths.Hit();
        if (tess < 0.5 && channels.nearest(px, pz, p)) {
            double cut = step(1.15, 0.72, p.t), levee = Math.exp(-Math.pow((p.t - 1.45) / 0.28, 2)) * 2.6;
            h[0] += levee - cut * 9;
            if (cut > 0.9) c.ka = 1;
        }

        double[] top = {0, 9};
        if (tess < 1) domes.near(lap(x + a * 3), z + b * 3, (k, t, dx, dz) -> {
            double y = pancake(t) * (9 + k.r * 0.09) + 2.0 * step(1.5, 1, t);
            // topo com rachaduras em estrela e um furo no centro
            if (t < 0.85) {
                double s = Math.abs(Math.sin(Math.atan2(dz, dx) * 3.5 + k.x + a * 0.8));
                if (s * t * k.r < 1.6 && t > 0.12) y -= 2.5;
                if (t < 0.075) y -= 5;
            }
            if (y > top[0]) { top[0] = y; top[1] = t; }
        });
        if (top[0] > 0) { h[0] += top[0] * (1 - tess); if (top[1] < 1) c.ka = c.ka == 1 && top[0] < 4 ? 1 : 2; }

        if (tess > 0) {
            double bend = fold.at(x, z) * 0.9;
            double f = crest(phase(px, pz, 95, 62, bend), 1.5), g = crest(phase(px, pz, -58, 88, bend * 0.8 + a * 0.10), 2.2);
            double grab = step(0.55, 0.9, fold.at(x + 700, z) + 0.6);
            double ridges = Math.max(f * 21, g * 15) + Math.min(f, g) * 9 - grab * 7 * (1 - f) + a * 2.5;
            // cristas de rocha quebrada: degraus tortos com parede, nao morro liso
            ridges = lerp(ridges, terrace(ridges + b * 3, 6, 0.38), 0.85) + r * 0.8;
            h[0] += tess * (20 + ridges);
            c.sa = tess * Math.max(f, g);
        }
        if (peak > 0) {
            double m = massif.massif(px, pz);
            h[0] += peak * (Math.pow(m, 1.25) * 185 + r * 2 * m + b * 6 * m);
            c.sb = peak;
        }
        Cell o = new Cell();
        if (c.biome == LAVA || c.ka == 1 || c.ka == 2) {
            plates.at(px, pz, o);
            c.sc = o.edge;
            // placas de crosta, cada uma num nivel, com fresta entre elas
            if (c.ka == 0) h[0] += (plates.rand(o, 1) - 0.5) * 2.4 * step(0.6, 3, o.edge) - step(1.7, 0.4, o.edge) * 1.6;
        }
        c.sd = flow.at(x, z);
        c.h = h[0];
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y, ix = (int) c.x, iz = (int) c.z;
        double r = Noise.rand(ix, iz, 43);
        if (c.top > 142 && c.sb > 0.2) {
            double line = 150 + snow.at(c.x, c.z) * 9 + r * 3;
            if (y > line && d < 3 && c.slope < 2.3) return frost;
        }
        if (c.biome >= TESSERA) return d < 6 + (int) (r * 3) || c.slope > 1.4 && d < 14 ? c.sb > 0.35 && c.slope > 1.8 ? rock : grid : rock;
        if (d == 0) {
            if (c.ka == 1) return c.sc < 2.6 + c.sd * 1.5 ? cracked : rock;
            // as frestas brilham por regioes: campos acesos, com caminho escuro entre eles
            if (c.ka == 0 && c.biome == LAVA && c.sc < 1.0 + step(-0.25, 0.4, c.sd) * 1.7 + (r - 0.5) * 0.7) return cracked;
            if (c.ka == 0 && c.biome == LAVA && c.sd > 0.42 && r < 0.6) return cracked;
        }
        return rock;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 17, 0.35, 3.4, c -> c.ka == 1 ? -1 : c.biome >= TESSERA ? c.sa < 0.35 ? grid : -1 : c.ka == 2 ? -1 : Noise.rand((int) c.x, 5, 6) < 0.4 ? rock : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "planicie", 3, c -> c.biome == LAVA && c.ka == 0 && c.sd > 0.1); marks(m, "canal", 3, c -> c.ka == 1);
        marks(m, "domo", 3, c -> c.biome == PANCAKE && c.ka == 2); marks(m, "tessela", 3, c -> c.biome == TESSERA && c.sa > 0.9);
        marks(m, "pico", 3, c -> c.h > 175);
        return m;
    }
}
