package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Tritao: casca de melao em covas ovais, calota rosa lisa com leques de fuligem, e lagos gelados em degraus. */
final class TritonTerrain extends Relief {
    private static final int RIND = 0, CAP = 1, LAKES = 2;
    private final int rind, pink, clear, soot, ice;
    private final Noise land, coast, tone, spray;
    private final Cells pits;
    private final Paths ridges;
    private final Craters lakes, geysers;

    TritonTerrain(Body b) {
        super(b);
        rind = block("triton_rind"); pink = block("triton_pink_frost"); clear = block("triton_clear_nitrogen"); soot = block("triton_soot"); ice = block("triton_bedrock_ice");
        land = noise(1, 420, 3); coast = noise(2, 330, 5); tone = noise(3, 55, 3); spray = noise(4, 26, 3);
        pits = new Cells(20, 27); ridges = walks(21, 26, 110, 24, 9, 14, 0.015, 2.2, (x, z) -> cap(x, z) < 0.05);
        lakes = scatter(22, 470, 0.7, 95, 225, 1, (x, z) -> cap(x, z) < 0.02); geysers = scatter(23, 170, 0.75, 45, 88, 1, (x, z) -> cap(x, z) > 0.12);
    }

    /** Positivo na calota do sul. */
    private double cap(double x, double z) { return z / halfZ - 0.30 + coast.at(x, z) * 0.13; }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), k = step(-0.01, 0.03, cap(x, z)), h = 110 + land.at(x, z) * 9;
        c.biome = k > 0.5 ? CAP : RIND;
        if (k < 1) {
            Cell o = new Cell();
            pits.at(lap(x + a * 2.5), z + b * 2.5, o);
            // cova oval de beira redonda: quanto mais perto da emenda, mais alto
            double bowl = step(1.2, 11, o.edge);
            h += (1 - k) * (4 - bowl * (6.5 + 3 * pits.rand(o, 1)) + r * 0.5);
            c.sa = o.edge;
            Paths.Hit p = new Paths.Hit();
            if (ridges.nearest(lap(x + a * 3), z + b * 3, p) && p.t < 1.4) {
                double t = p.t, y = t < 0.2 ? 1 : t < 0.65 ? 1 + 8 * step(0.2, 0.55, t) : 9 * step(1.4, 0.65, t);
                h = lerp(h, 113, step(1.4, 1, t)) + y * (1 - k); c.kb = 1;
            }
            double t = closest(lakes, lap(x + a * 24), z + b * 24) + coast.at(x + 200, z) * 0.16;
            if (t < 1.08) {
                // lago congelado: tres degraus lisos ate o fundo
                double level = t < 0.45 ? 92 : t < 0.70 ? 97 : t < 0.92 ? 102 : 0;
                double y = level > 0 ? level : lerp(102, Math.max(h, 114), step(0.92, 1.08, t));
                h = lerp(y, h, k); if (t < 0.93 && k < 0.5) { c.biome = LAKES; c.ka = 1; }
            }
        }
        if (k > 0) {
            h = lerp(h, 119 + land.at(x, z) * 4 + tone.at(x, z) * 0.7, k);
            double[] q = {0, 0};
            geysers.near(x, z, (g, t, dx, dz) -> {
                if (t < 0.07) { q[1] = 1; return; }
                // leque de fuligem: vento sempre para nordeste
                double u = (dx * 0.86 - dz * 0.5) / g.r, w = Math.abs(dz * 0.86 + dx * 0.5) / g.r;
                if (u > -0.05 && u < 1.7) q[0] = Math.max(q[0], step(0.10 + 0.32 * u, 0.02 + 0.2 * u, w + spray.at(x, z) * 0.06) * step(1.7, 0.4, u));
            });
            c.sb = q[0] * k; if (q[1] > 0 && k > 0.9) { h -= 14; c.ka = 2; }
        }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        double r = dice(c);
        if (c.biome == CAP) {
            if (c.ka == 2) return d < 1 ? soot : clear;
            if (d < 1 && c.sb > 0.25 + r * 0.5) return soot;
            return d < 2 ? tone.at(c.x, c.z) < -0.5 ? clear : pink : d < 26 ? clear : ice;
        }
        if (c.biome == LAKES) return ice;
        if (d > 16) return ice;
        return c.kb == 0 && c.sa > 8 && d < 1 && tone.at(c.x, c.z) + r * 0.3 > 0.35 ? pink : rind;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 20, 0.2, 2.6, c -> c.biome == RIND ? ice : -1, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "melao", 3, c -> c.biome == RIND && c.kb == 0); marks(m, "leque", 3, c -> c.sb > 0.8); marks(m, "lago", 2, c -> c.ka == 1); marks(m, "crista", 2, c -> c.kb == 1);
        return m;
    }
}
