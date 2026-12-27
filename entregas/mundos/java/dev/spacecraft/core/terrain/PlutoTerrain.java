package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Plutao: o coracao de nitrogenio em celulas, montanhas de gelo de agua boiando na borda oeste, laminas ao sul e a faixa escura do equador. */
final class PlutoTerrain extends Relief {
    private static final int HEART = 0, MOUNTAINS = 1, BLADES = 2, DARK = 3;
    private final int glacier, water, blade, tar;
    private final Noise land, wx, wz, rough, coast, fine, tall, dust, frost, wall;
    private final Cells cells, bergs, strays;
    private final Craters craters, small;

    PlutoTerrain(Body b) {
        super(b);
        glacier = block("pluto_glacier_ice"); water = block("pluto_water_ice"); blade = block("pluto_blade_ice"); tar = block("pluto_tar_dust");
        land = noise(1, 520, 4); wx = noise(2, 80, 3); wz = noise(3, 80, 3); rough = noise(4, 17, 2); coast = noise(5, 360, 5); fine = noise(6, 34, 2);
        tall = noise(7, 260, 3); dust = noise(8, 210, 4); frost = noise(9, 70, 3); wall = noise(10, 26, 2);
        cells = new Cells(20, 56); bergs = new Cells(21, 62); strays = new Cells(22, 150);
        craters = scatter(23, 230, 0.75, 24, 92, 1.8, (x, z) -> true);
        small = scatter(24, 60, 0.55, 6, 20, 2, (x, z) -> true);
    }

    /** Positivo dentro do coracao: dois lobulos em cima, ponta embaixo. Em fracao do tamanho. */
    private double heart(double x, double z) {
        double s = circ * 0.23, u = wrapDx(x - circ * 0.12) / s, v = z / s + 0.12;
        double lobe = Math.sqrt(Math.abs(u) + 0.04) * 0.62;
        return 1 - Math.hypot(u * 0.92, (v + lobe - 0.38) * 1.18);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), px = lap(x + a * 7), pz = z + b * 7, r = rough.at(x, z), l = land.at(x, z);
        double e = heart(x, z) + coast.at(x, z) * 0.24 + land.at(x + 700, z) * 0.10, u = wrapDx(x - circ * 0.12) / (circ * 0.23);
        double in = step(-0.02, 0.05, e);
        double plain = 88 + fine.at(x, z) * 0.35;
        double out = 112 + l * 16 + r * 0.8 + step(0, 0.3, dust.at(x, z)) * 4;
        double south = step(0.10, 0.20, z / halfZ - 0.34 + coast.at(x + 1500, z) * 0.42);
        if (in < 1) out += dents(craters, px, pz, 1) + dents(small, x, z, 1 - south);

        Cell o = new Cell();
        double h = lerp(out, plain, in);
        c.biome = in > 0.5 ? HEART : DARK;
        if (in > 0.6) {
            cells.at(lap(x + a * 4), z + b * 4, o);
            // celula: centro levemente estufado, valeta de 2 na emenda
            h += 1.6 * step(0, 24, o.edge) - 2.4 * step(2.2, 0.8, o.edge);
            c.sa = o.edge;
        }
        // montanhas: blocos de gelo tombados, juntos na borda oeste, raros e soltos dentro da geleira
        double west = step(-0.45, -0.75, u) * step(-0.30, -0.10, e) * step(0.30, 0.16, e);
        if (west > 0) {
            bergs.at(px, pz, o);
            double k = bergs.rand(o, 1), gap = step(1.2, 3.2, o.edge) , size = (30 + 95 * k * k) * west;
            if (k > 0.22) {
                double top = size + bergs.tilted(o, 1.15) + r * 1.5 + fine.at(x, z) * 3;
                // cada bloco tem ate dois ombros, como tabua lascada
                top = Math.min(top, size * (0.72 + 0.5 * step(-0.05, 0.05, wall.at(x * 1, z) + bergs.rand(o, 3) - 0.4)));
                double y = Math.max(h, plain + top * gap);
                if (y > h + 1.5) { h = y; c.kb = 1; }
            }
            if (west > 0.4) c.biome = MOUNTAINS;
        } else if (in > 0.95) {
            strays.at(px, pz, o);
            double k = strays.rand(o, 1), s = 7 + 13 * strays.rand(o, 2);
            if (k < 0.24 && o.near < s * 1.2) {
                double y = plain - 1 + (s * 1.35 + strays.tilted(o, 1.1)) * step(1.15, 0.8, o.near / s + wall.at(x, z) * 0.2);
                if (y > h + 1) { h = y; c.kb = 1; c.biome = MOUNTAINS; }
            }
        }
        if (south > 0 && in < 0.5) {
            // laminas: paredes finas lado a lado, com corredores entre elas
            double f = phase(x, z, 13, 0, coast.at(x, z) * 2.2 + a * 0.35 + z / 240), k = Math.abs(f - 0.5) * 2;
            double height = (20 + 25 * step(-0.5, 0.5, tall.at(x, z))) * (0.75 + 0.25 * wall.at(x, z)) * step(-0.62, -0.25, frost.at(x, z) + 0.18);
            double y = step(0.42, 0.22, k) * height * south;
            h += y;
            c.sb = y;
            if (south > 0.5) c.biome = BLADES;
        }
        c.sc = l; c.sd = out;
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        double r = Noise.rand((int) c.x, (int) c.z, 43);
        switch (c.biome) {
            case HEART -> { return y < 42 + r * 5 ? water : c.sa < 0.9 && d < 2 && r < 0.35 ? tar : glacier; }
            case MOUNTAINS -> { return c.kb == 1 ? c.slope < 1.2 && d < 2 && c.h > 140 ? glacier : water : y < 42 ? water : c.sd - 6 > y ? water : glacier; }
            case BLADES -> { return d < 6 + c.sb + 3 ? c.sb < 1.5 && d < 1 && r < 0.12 ? tar : blade : water; }
            default -> {
                if (c.slope > 1.5) return water;
                // geada clara nos altos e nas bordas de cratera
                if (d < 2 && c.h > 122 + frost.at(c.x, c.z) * 9 + r * 2) return glacier;
                return d < 4 ? dust.at(c.x, c.z) + r * 0.12 < -0.38 ? water : tar : water;
            }
        }
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 16, 0.35, 3.4, c -> c.biome == MOUNTAINS && c.kb == 0 ? water : c.biome == DARK && Noise.rand((int) c.x, 5, 6) < 0.3 ? water : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        m.put("coracao", new double[] {circ * 0.12, -40});
        marks(m, "montanha", 4, c -> c.biome == MOUNTAINS && c.h > 165); marks(m, "lamina", 3, c -> c.biome == BLADES && c.sb < 1); marks(m, "escuro", 2, c -> c.biome == DARK);
        return m;
    }
}
