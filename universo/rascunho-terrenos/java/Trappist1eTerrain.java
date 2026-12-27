package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** TRAPPIST-1 e: cristas compridas no rumo do vento, em degraus de 6, com arcos de pedra e pocas turquesa na beira da sombra. */
final class Trappist1eTerrain extends Relief {
    private static final int TERRACES = 0, ARCHES = 1, SHADOW = 2;
    private final int turf, stone, gravel, singing, glow;
    private final Noise lane, tall, zone, hole, patch, pool;

    Trappist1eTerrain(Body b) {
        super(b);
        turf = block("lilac_turf"); stone = block("dusk_stone"); gravel = block("dusk_gravel"); singing = block("singing_stone"); glow = block("minecraft:water", 0x5FE0D0);
        lane = noise(1, 520, 3); tall = noise(2, 620, 3); zone = noise(3, 1100, 4); hole = noise(4, 62, 2); patch = noise(5, 40, 3); pool = noise(6, 90, 3);
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), r = grain.at(x, z), dark = step(-0.52, -0.62, Math.cos(x / circ * 6.2832) + zone.at(x, z) * 0.12);
        double g = crest(phase(x, z, 0, 104, lane.at(x, z) * 0.55 + a * 0.03), 1.25), up = step(-0.45, 0.5, tall.at(x, z));
        double w = even(zone.at(x + 3000, z));
        c.biome = dark > 0.5 ? SHADOW : w > 0.56 ? ARCHES : TERRACES;
        double arch = step(0.53, 0.60, w) * (1 - dark), h = 88 + g * (30 + 62 * up) * (1 - 0.35 * dark);
        h = terrace(h + a * 1.5, 6, lerp(0.3, 0.5, arch)) + r * 0.3;
        c.sa = patch.at(x, z); c.sb = g;
        if (arch > 0.5 && h > 104) {
            // furo de vento: comeca no pe da crista e deixa um teto de pedra
            double n = hole.at(x, z);
            if (n > 0.10) { double floor = 100 + 2 * r, roof = floor + 12 + 46 * Math.min(1, (n - 0.10) * 2.4); if (h > roof + 6) c.span(floor, roof); else h = floor - 0.5; }
        }
        if (dark > 0.8 && h < 90.2) { c.kb = 1; c.sc = h - 1.5 - 2 * Math.max(0, pool.at(x, z)); h = 90.5; }
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        int d = c.top - y;
        if (c.kb == 1) return y > c.sc ? glow : gravel;
        if (c.biome == SHADOW) return d < 4 && c.slope < 2.5 ? gravel : stone;
        if (d == 0 && c.slope < 2.6) return turf;
        return c.biome == ARCHES && y > 112 && c.sa > 0.42 ? singing : stone;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "degraus", 3, c -> c.biome == TERRACES && c.sb < 0.3);
        marks(m, "arco", 4, c -> c.biome == ARCHES && c.spans > 0 && c.hi[0] - c.lo[0] > 20);
        marks(m, "sombra", 2, c -> c.kb == 1);
        return m;
    }
}
