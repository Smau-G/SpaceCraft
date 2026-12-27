package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Espelho de Sirius: metal liso em degraus retos, agulhas inclinadas em grupo e canions de angulo reto cheios de oxido azul. */
final class SiriusMirrorTerrain extends Relief {
    private static final int PLAINS = 0, NEEDLES = 1, SEAMS = 2;
    private final int mirror, brushed, core, oxide;
    private final Noise zone, land, patch;
    private final Craters needles;
    private final int across;

    SiriusMirrorTerrain(Body b) {
        super(b);
        mirror = block("mirror_metal"); brushed = block("brushed_alloy"); core = block("core_alloy"); oxide = block("blue_oxide");
        zone = noise(1, 700, 3); land = noise(2, 360, 3); patch = noise(3, 30, 2); across = (int) Math.round(circ / 192);
        needles = scatter(20, 27, 0.8, 5, 10, 1.4, (x, z) -> even(zone.at(x, z)) > 0.48);
    }

    @Override protected void sample(double x, double z, Column c) {
        double w = even(zone.at(x, z)), cell = circ / across;
        // degraus retos: a altura muda por ladrilho de 16, nunca em curva
        double tx = Math.floor(x / 16) * 16 + 8, tz = Math.floor(z / 16) * 16 + 8, n = land.at(tx, tz);
        double h = 86 + Math.round(n * 7) * 2.6 + (Noise.rand((int) tx, (int) tz, 5) > 0.82 ? 1 : 0);
        c.biome = w > 0.48 ? NEEDLES : PLAINS;
        // canion: trechos em x e em z que so se encontram em angulo reto
        int j = Noise.floor(z / 150), i = Noise.floor(x / cell);
        double vx = (i + 0.2 + 0.6 * Noise.rand(i, j, 7)) * cell, half = 5 + 6 * Noise.rand(i, j, 8), dv = Math.abs(x - vx) - half, dh = 99;
        if (Noise.rand(i, j, 10) < 0.7) {
            double x0 = vx, x1 = (Math.floorMod(i + 1, across) + 0.2 + 0.6 * Noise.rand(Math.floorMod(i + 1, across), j, 7)) * cell + (i + 1 >= across ? circ : 0);
            double y0 = (j + 0.5) * 150;
            if (x >= x0 && x <= x1) dh = Math.abs(z - y0) - 5;
        }
        int back = Math.floorMod(i - 1, across);
        if (Noise.rand(back, j, 10) < 0.7) { double x1 = vx; if (x <= x1) dh = Math.min(dh, Math.abs(z - (j + 0.5) * 150) - 5); }
        boolean open = Noise.rand(i, j, 9) < 0.65;
        double e = Math.min(open ? dv : 99, dh);
        double[] s = {0};
        if (e < 0) { h -= e < -2.5 ? 34 : 17; c.biome = SEAMS; c.ka = e < -2.5 ? 2 : 1; }
        else if (c.biome == NEEDLES) needles.near(x, z, (k, t, dx, dz) -> {
            // agulha inclinada: encosta suave de um lado, corte a prumo do outro
            double u = dx / k.r, v = Math.abs(dz) / (k.r * 0.55);
            if (v < 1 && u > -0.35 && u < 1) s[0] = Math.max(s[0], Math.min(1 - v, u < 0 ? 1 : 1 - u) * (17 + 40 * k.age));
        });
        c.sa = patch.at(x, z); c.sb = s[0]; c.h = h + s[0];
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.biome == SEAMS) return c.ka == 2 && d < 2 ? oxide : core;
        if (c.sb > 0) return d < 3 + c.sb ? brushed : core;
        return d < 3 ? c.biome == PLAINS ? mirror : c.sa > 0.3 ? mirror : brushed : core;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "planicie", 2, c -> c.biome == PLAINS);
        marks(m, "agulha", 3, c -> c.sb > 20);
        marks(m, "fresta", 3, c -> c.ka == 2);
        return m;
    }
}
