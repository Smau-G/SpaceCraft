package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Ganimedes: feixes de sulcos paralelos trancados, planalto escuro com crateras chatas, afloramentos de magnetita e geada em pe nos polos. */
final class GanymedeTerrain extends Relief {
    private static final int GROOVES = 0, DARK = 1, REEF = 2, POLE = 3;
    private final int groove, dark, rock, lode, frost;
    private final Noise zone, land, band, reef, pole, hair;
    private final Craters flat, small, rayed;
    private final Cells sheets;

    GanymedeTerrain(Body b) {
        super(b);
        groove = block("ganymede_groove_ice"); dark = block("ganymede_dark_ice"); rock = block("ganymede_rock"); lode = block("ganymede_lodestone"); frost = block("ganymede_polar_frost");
        zone = noise(1, 1100, 4); land = noise(2, 500, 4); band = noise(3, 260, 2); reef = noise(4, 420, 3); pole = noise(5, 300, 4); hair = noise(6, 7, 1);
        flat = scatter(20, 230, 0.7, 30, 98, 1.6, (x, z) -> true); small = scatter(21, 60, 0.5, 5, 17, 2, (x, z) -> true); rayed = scatter(22, 800, 0.4, 40, 70, 1, (x, z) -> true);
        sheets = new Cells(23, 230);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), px = lap(x + a * 6), pz = z + b * 6;
        double v = even(zone.at(x, z)), old = step(0.655, 0.675, v), polar = step(0.80, 0.86, Math.abs(z) / halfZ + pole.at(x, z) * 0.09);
        double h = 84 + land.at(x, z) * 9 + r * 0.4;
        c.biome = old > 0.5 ? DARK : GROOVES;
        if (old < 1) {
            // cada placa tem a direcao dela; na emenda, um feixe passa por cima do outro
            Cell o = new Cell();
            sheets.at(lap(x + a * 9), z + b * 9, o);
            double t = sheets.rand(o, 1) * Math.PI, across = o.dx * Math.cos(t) + o.dz * Math.sin(t) + band.at(x, z) * 9;
            double width = 9 + 5 * sheets.rand(o, 2), f = across / width; f -= Math.floor(f);
            double pack = 0.5 + 0.5 * Math.sin(across / width * 0.57 + 6 * sheets.rand(o, 3));
            double g = crest(f, 1.6);
            h += (1 - old) * (sheets.rand(o, 4) * 7 + g * (2.6 + 3.6 * pack) - step(3, 1, o.edge) * 3);
            c.sa = g; c.sb = pack;
        }
        if (old > 0) h += old * (14 + dents(flat, px, pz, 0.55) + dents(small, x, z, 0.8) + Math.max(0, r) * 0.8);
        h += dents(rayed, px, pz, 0.8);
        c.sd = closest(rayed, px, pz);
        double m = reef.at(px, pz), knob = step(0.30, 0.37, m);
        if (knob > 0) {
            // recife de magnetita: laminas curvas em volta do veio, como limalha em volta de ima
            double f = (m * 26) - Math.floor(m * 26);
            h += knob * (5 + 26 * step(0.36, 0.8, m) + (f < 0.45 ? 7 : 0) * (0.6 + 0.5 * a));
            if (knob > 0.5) c.biome = REEF;
        }
        if (polar > 0.5 && c.biome != REEF) { c.biome = POLE; double n = hair.at(x, z); if (n > 0.55) h += (n - 0.55) * 12; }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (d > 10) return c.biome == REEF && d < 24 ? lode : rock;
        double r = dice(c);
        return switch (c.biome) {
            case REEF -> lode;
            case POLE -> d < 3 ? frost : groove;
            case DARK -> c.sd < 1.4 && d < 3 && r < 1.6 - c.sd ? groove : c.slope > 1.7 ? rock : dark;
            default -> d < 5 ? c.sa < 0.15 && c.sb > 0.55 && r < 0.8 ? dark : groove : rock;
        };
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 20, 0.3, 3.2, c -> c.biome == DARK ? rock : c.biome == REEF ? lode : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "sulco", 3, c -> c.biome == GROOVES && c.sb > 0.8); marks(m, "recife", 3, c -> c.biome == REEF && c.h > 105); marks(m, "escuro", 2, c -> c.biome == DARK); marks(m, "polo", 2, c -> c.biome == POLE);
        return m;
    }
}
