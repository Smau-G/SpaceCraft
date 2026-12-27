package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Janssen: placas facetadas de grafite tombadas num mar de lava, com uma so crista continua na faixa de sombra. */
final class JanssenTerrain extends Relief {
    private static final int BERGS = 0, SHORE = 1, RIDGE = 2, LEVEL = 50;
    private final int graphite, slag, glass, diamond, lava;
    private final Noise zone, rise, crystal;
    private final Cells bergs, facets;

    JanssenTerrain(Body b) {
        super(b);
        graphite = block("graphite_rock"); slag = block("facet_slag"); glass = block("cinder_glass"); diamond = block("diamond_lattice"); lava = block("minecraft:lava", 0xF0701A);
        zone = noise(1, 1500, 4); rise = noise(2, 420, 3); crystal = noise(3, 30, 2);
        bergs = new Cells(20, 96); facets = new Cells(21, 17);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), v = zone.at(x, z), ridge = step(0.075, 0.045, Math.abs(v)), shore = step(0.19, 0.13, Math.abs(v));
        Cell o = new Cell(), f = new Cell();
        bergs.at(x, z, o); facets.at(x, z, f);
        // placa: beira reta, topo plano e tombado; umas afundadas, outras muito altas
        double size = bergs.rand(o, 1), gap = 5 + 11 * (1 - shore) * bergs.rand(o, 3), up = size < 0.22 ? -14 : 6 + 58 * Math.pow(size, 2.2);
        double h = o.edge > gap ? LEVEL + up + bergs.tilted(o, 0.45) + Math.floor(facets.rand(f, 1) * 3) * 1.6 : LEVEL - 14;
        c.biome = BERGS;
        if (shore > 0) {
            double y = LEVEL + 3 + 5 * rise.at(x, z) + facets.tilted(f, 0.35) + facets.rand(f, 2) * 5;
            h = lerp(h, y, shore); if (shore > 0.6) c.biome = SHORE;
        }
        if (ridge > 0) {
            double y = LEVEL + 22 + 24 * step(-0.5, 0.7, rise.at(x, z)) + facets.tilted(f, 0.5) + facets.rand(f, 3) * 6;
            h = lerp(h, y, ridge); if (ridge > 0.5) c.biome = RIDGE;
        }
        c.sa = f.edge; c.sb = facets.rand(f, 4); c.sc = crystal.at(x, z); c.sd = h;
        if (h < LEVEL) c.kb = 1;
        c.h = c.kb == 1 ? LEVEL + 0.5 : h + r * 0.2;
        if (c.biome == RIDGE) { double n = rise.at(x * 1 + 200, z); if (n > 0.25) c.span(22 - 14 * (n - 0.25), 24 + 26 * Math.min(1, (n - 0.25) * 2)); }
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int floor = c.kb == 1 ? Noise.floor(c.sd) : c.top, d = floor - y;
        if (y > floor) return lava;
        if (c.spans > 0) { if (c.open(y)) return y < 18 ? lava : AIR; if (c.open(y - 2) || c.open(y + 2)) return diamond; }
        if (c.biome == SHORE) return d < 3 ? c.sb > 0.72 ? glass : slag : graphite;
        if (c.biome == RIDGE) return d < 3 ? c.sb > 0.45 ? glass : graphite : graphite;
        return d < 2 && c.kb == 0 && c.sb > 0.93 && c.sa > 2 ? diamond : graphite;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "placa", 3, c -> c.biome == BERGS && c.kb == 0 && c.h > 80);
        marks(m, "praia", 2, c -> c.biome == SHORE && c.kb == 0);
        marks(m, "crista", 3, c -> c.biome == RIDGE);
        marks(m, "lava", 2, c -> c.kb == 1);
        return m;
    }
}
