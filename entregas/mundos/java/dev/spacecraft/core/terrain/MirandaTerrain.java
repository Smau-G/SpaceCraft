package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Miranda: um mundo remendado. Placas com relevos que nao combinam, coroas de sulcos em V e o paredao de Verona. */
final class MirandaTerrain extends Relief {
    private static final int OLD = 0, CORONA = 1, VERONA = 2, SEAMS = 3;
    private final int frost, patch, groove, fault;
    private final Noise land, cliff, shelf, fine;
    private final Cells quilt;
    private final Craters soft;

    MirandaTerrain(Body b) {
        super(b);
        frost = block("miranda_frost"); patch = block("miranda_patch_ice"); groove = block("miranda_groove_ice"); fault = block("miranda_fault_rock");
        land = noise(1, 260, 4); cliff = noise(2, 900, 2); shelf = noise(3, 90, 3); fine = noise(4, 30, 2);
        quilt = new Cells(20, 150); soft = scatter(21, 70, 0.8, 8, 34, 1.5, (x, z) -> true);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z);
        Cell o = new Cell();
        quilt.at(lap(x + a * 3), z + b * 3, o);
        double k = quilt.rand(o, 1), kind = quilt.rand(o, 2), h = 196 + k * 62 + land.at(x, z) * 9;
        if (kind < 0.48) {
            double t = quilt.rand(o, 3) * Math.PI, u = o.dx * Math.cos(t) + o.dz * Math.sin(t), v = o.dz * Math.cos(t) - o.dx * Math.sin(t);
            // metade das coroas tem sulcos em V, a outra e uma pista oval
            double w = kind < 0.24 ? Math.abs(u) * 0.75 + v : Math.max(Math.abs(u) - 26, 0) == 0 ? Math.abs(v) : Math.hypot(Math.abs(u) - 26, v);
            double f = w / 11 - Math.floor(w / 11);
            h += (f < 0.55 ? 0 : 5) + (Math.floor(w / 11) % 3 == 0 ? 3 : 0) + r * 0.3;
            c.biome = CORONA; c.sa = f;
        } else { h += dents(soft, x, z, 0.75) + r * 0.5 + fine.at(x, z) * 1.2; c.biome = OLD; }
        // Verona: o mundo cai 200 blocos de um lado da linha, com prateleiras
        double n = cliff.at(x, z) + a * 0.006, side = Math.abs(z) / halfZ;
        double fall = step(0.30, 0.345, n) * step(0.62, 0.52, n);
        if (fall > 0) {
            double drop = terrace(fall * 200 + shelf.at(x, z) * 16 * fall * (1 - fall) * 4, 50, 0.42);
            h -= Math.max(0, Math.min(200, drop));
            if (fall > 0.03 && fall < 0.97 || n > 0.33 && n < 0.40) c.biome = VERONA;
            c.sb = fall;
        }
        if (o.edge < 6 && c.biome != VERONA) c.biome = SEAMS;
        double gap = 1.3 + 1.5 * quilt.rand(o, 5);
        if (o.edge < gap && fine.at(x + 500, z) > -0.35) { h -= 70 + 50 * k; c.ka = 1; }
        c.sc = o.edge;
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.ka == 1 || c.biome == VERONA && (c.slope > 0.9 || d > 2)) return fault;
        if (y < 90) return fault;
        return switch (c.biome) {
            case CORONA -> d < 9 ? c.sa < 0.55 && d < 2 && dice(c) < 0.35 ? frost : groove : patch;
            case VERONA -> frost;
            case SEAMS -> d < 5 ? patch : d < 40 ? patch : fault;
            default -> c.slope > 1.8 ? patch : d < 4 ? frost : patch;
        };
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) { rocks(x0, z0, x1, z1, 17, 0.35, 3.8, c -> c.ka == 1 ? -1 : c.biome == VERONA ? fault : c.biome == OLD ? patch : -1, out); }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "verona", 4, c -> c.sb > 0.01 && c.sb < 0.05); marks(m, "coroa", 3, c -> c.biome == CORONA && c.sc > 40); marks(m, "emenda", 2, c -> c.ka == 1);
        return m;
    }
}
