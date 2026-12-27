package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Japeto: metade preta, metade branca, com fronteira de manchas duras, e a muralha que da a volta no equador. */
final class IapetusTerrain extends Relief {
    private static final int BLACK = 0, WHITE = 1, PATCH = 2, WALL = 3;
    private final int crust, ice, stone;
    private final Noise land, patch, patchFine, ridge, ledge, gate, triple;
    private final Craters basins, medium, small;

    IapetusTerrain(Body b) {
        super(b);
        crust = block("iapetus_dark_crust"); ice = block("iapetus_white_ice"); stone = block("iapetus_ridge_stone");
        land = noise(1, 420, 4); patch = noise(2, 150, 4); patchFine = noise(3, 34, 3); ridge = noise(4, 240, 3); ledge = noise(5, 60, 3); gate = noise(6, 700, 1); triple = noise(7, 500, 2);
        basins = scatter(20, 420, 0.8, 90, 215, 1.2, (x, z) -> Math.abs(z) > 150); medium = scatter(21, 110, 0.75, 16, 55, 1.6, (x, z) -> true); small = scatter(22, 36, 0.5, 4, 14, 2, (x, z) -> true);
    }

    /** -1 no meio do lado preto, 1 no meio do branco. */
    private double side(double x) { return Math.sin(x / circ * 2 * Math.PI); }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), px = lap(x + a * 8), pz = z + b * 8, r = grain.at(x, z);
        double h = 62 + land.at(x, z) * 12 + r * 0.6 + dents(basins, px, pz, 0.95) + dents(medium, px, pz, 0.8) + dents(small, x, z, 0.8);
        double s = side(x) * 3.4 + patch.at(x, z) * 1.5 + patchFine.at(x, z) * 0.45 + z / halfZ * 0.25;
        c.sa = s;
        double edge = Math.abs(side(x));
        c.biome = edge < 0.26 ? PATCH : s > 0 ? WHITE : BLACK;
        // muralha: paredao com saliencias a cada 8 blocos, topo largo
        double d = Math.abs(z + ridge.at(x, z) * 26 + b * 3), open = step(0.60, 0.72, gate.at(x, 9)), half = 42 + 10 * ridge.at(x + 900, z);
        double k = step(half + 16, half - 22, d + ledge.at(x, z) * 5);
        double top = 232 + 26 * ridge.at(x + 500, 0) + ledge.at(x, z) * 5 - open * 165;
        if (k > 0) {
            if (triple.at(x, 5) > 0.05) top -= 34 * crest(((d / half) * 1.5 + 0.25) % 1, 1.2) * step(0.05, 0.3, triple.at(x, 5));
            double y = lerp(h, top, Math.pow(k, 0.8));
            if (k < 0.97) y = Math.max(h, terrace(y + a * 2, 8, 0.62));
            h = y;
            if (k > 0.05) c.biome = WALL;
            c.sb = k;
            // corredores internos: retos demais
            if (k > 0.9 && open < 0.1 && d < half * 0.45) {
                if (Math.abs(z) % 24 < 3.2 || x % 48 < 3.2) for (int i = 0; i < 3; i++) c.span(80 + i * 48, 80 + i * 48 + 11);
            }
        }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        int d = c.top - y;
        if (c.biome == WALL && c.sb > 0.12) return d == 0 && c.slope < 0.8 && c.h > 150 && c.sa > 0.6 ? ice : stone;
        if (d > 5) return ice;
        // sem cinza: ou preto inteiro, ou branco inteiro; o fundo das crateras do lado branco junta crosta
        return c.sa < 0 ? d < 3 && c.slope < 2.6 ? crust : ice : ice;
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 18, 0.35, 3.6, c -> c.biome == WALL ? c.sb < 0.3 ? stone : -1 : c.sa < 0 ? crust : ice, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        m.put("muralha_branca", new double[] {circ * 0.25, 130}); m.put("muralha_preta", new double[] {circ * 0.75, 130}); m.put("fronteira", new double[] {circ * 0.5, 280}); marks(m, "topo", 2, c -> c.biome == WALL && c.h > 220);
        return m;
    }
}
