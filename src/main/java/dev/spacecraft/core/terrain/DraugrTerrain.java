package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Draugr: lajes quebradas, fileiras de menires em curvas concentricas, montes funerarios e a cicatriz reta do feixe. */
final class DraugrTerrain extends Relief {
    private static final int MENHIRS = 0, BARROWS = 1, SCAR = 2;
    private final int dust, rock, ash, glass;
    private final Noise zone, land, streak;
    private final Cells slabs, regions, stones;
    private final Craters mounds;

    DraugrTerrain(Body b) {
        super(b);
        dust = block("grave_dust"); rock = block("revenant_rock"); ash = block("pale_ash_turf"); glass = block("fused_bone_glass");
        zone = noise(1, 640, 3); land = noise(2, 260, 3); streak = noise(3, 24, 2);
        slabs = new Cells(20, 26); regions = new Cells(21, 330); stones = new Cells(22, 7);
        mounds = scatter(23, 78, 0.9, 15, 26, 1, (x, z) -> even(zone.at(x, z)) > 0.62);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), w = even(zone.at(x, z)), a = bentX.at(x, z);
        Cell o = new Cell(), g = new Cell(), s = new Cell();
        slabs.at(x, z, o); regions.at(x, z, g); stones.at(x, z, s);
        double h = 74 + land.at(x, z) * 10 + slabs.tilted(o, 0.38) + (slabs.rand(o, 1) - 0.5) * 5 - (o.edge < 1.1 ? 3 : 0) + r * 0.3;
        c.biome = w > 0.62 ? BARROWS : MENHIRS;
        // o feixe da estrela passou aqui: um vale reto que da a volta ao mundo
        double beam = Math.abs(z / halfZ - 0.28 * Math.sin(x / circ * 6.2832) + 0.12) * halfZ, cut = step(62, 20, beam);
        double[] q = {0, 0};
        if (cut < 0.2) mounds.near(x, z, (k, t, dx, dz) -> {
            double y = pancake(Math.min(1, t)) * (9 + 5 * k.age);
            if (t < 1 && y > q[0]) { q[0] = y; q[1] = t < 0.42 ? 1 : Math.abs(dz) < 1.6 && dx > 0 ? 2 : 0; }
        });
        if (q[0] > 0) { double base = 74 + land.at(x, z) * 10; h = Math.max(h, base + q[0]); c.ka = 1; if (q[1] == 1 && q[0] > 7) c.span(base + 1, base + 5); else if (q[1] == 2 && q[0] > 4) c.span(base + 1, base + 3); }
        if (c.biome == MENHIRS && cut == 0 && q[0] == 0) {
            double ring = g.near / 14 - Math.floor(g.near / 14);
            if (Math.abs(ring - 0.5) < 0.14 && s.near < 1.25 && stones.rand(s, 1) < 0.72) { h += 2.5 + 4.5 * stones.rand(s, 2); c.kb = 1; }
        }
        if (cut > 0) { h = lerp(h, 60 + r * 0.5 + Math.sin(beam * 0.35) * 0.8, cut); if (cut > 0.45) c.biome = SCAR; }
        c.sa = streak.at(x, z); c.sb = beam; c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        int d = c.top - y;
        if (c.biome == SCAR) return d < 3 && c.slope < 4 ? glass : rock;
        if (c.kb == 1) return rock;
        if (c.ka == 1) return d < 2 ? ash : rock;
        return c.slope > 1.9 || d > 2 ? rock : c.biome == BARROWS && c.sa > -0.1 ? ash : dust;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "menir", 3, c -> c.kb == 1);
        marks(m, "monte", 3, c -> c.ka == 1 && c.spans > 0);
        marks(m, "cicatriz", 3, c -> c.biome == SCAR && c.sb < 5);
        return m;
    }
}
