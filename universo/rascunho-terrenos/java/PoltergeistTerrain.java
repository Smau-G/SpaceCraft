package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Poltergeist: colinas arrancadas que pairam sobre o proprio buraco e espinhos de areia magnetica. */
final class PoltergeistTerrain extends Relief {
    private static final int HILLS = 0, SPIKES = 1, TOWN = 2;
    private final int moss, slate, filings, brick;
    private final Noise zone, land, under, crack, field;
    private final Craters lifted, spikes;

    PoltergeistTerrain(Body b) {
        super(b);
        moss = block("haunt_moss"); slate = block("lodestone_slate"); filings = block("iron_filing_sand"); brick = block("hovering_brick");
        zone = noise(1, 1000, 4); land = noise(2, 300, 4); under = noise(3, 13, 2); crack = noise(4, 260, 3); field = noise(5, 200, 2);
        lifted = scatter(20, 150, 0.8, 24, 58, 1.2, (x, z) -> even(zone.at(x, z)) < 0.44); spikes = scatter(21, 11, 0.7, 2.6, 5.4, 1.4, (x, z) -> { double w = even(zone.at(x, z)); return w > 0.44 && w < 0.78; });
    }

    @Override protected void sample(double x, double z, Column c) {
        double a = bentX.at(x, z), b = bentZ.at(x, z), r = grain.at(x, z), w = even(zone.at(x, z)), h = 84 + land.at(x, z) * 17 + r * 0.4;
        c.biome = w < 0.44 ? HILLS : w < 0.78 ? SPIKES : TOWN;
        // fenda em ziguezague
        double saw = Math.abs(phase(x, z, 34, 0, 0) - 0.5) * 0.24, f = Math.abs(crack.at(x, z) + saw - 0.06);
        if (f < 0.022) { h -= 22 * step(0.022, 0.012, f); c.ka = 3; }
        double[] q = {0, 0, 0};
        lifted.near(lap(x + a * 5), z + b * 5, (k, t, dx, dz) -> {
            if (t >= 1) return;
            double body = 1 - t * t, y = 7 + k.r * 0.28;
            q[0] = body * y; q[1] = 20 + 38 * k.age; q[2] = body * k.r * 0.55;
        });
        if (q[0] > 0) {
            // o buraco tem o formato da colina; ela flutua em cima, com raizes de pedra penduradas
            double hole = h - q[2], bottom = h + q[1] - q[2] - 9 * Math.max(0, under.at(x, z)) * step(0, 6, q[2]);
            c.sb = hole; c.h = h + q[1] + q[0];
            if (bottom > hole + 2) c.span(Noise.floor(hole) + 1, bottom);
            c.ka = 1;
        } else c.h = h;
        double[] s = {0};
        if (c.biome == SPIKES && c.ka == 0) {
            double lx = field.at(x, z) * 3, lz = field.at(x + 999, z) * 3;
            spikes.near(lap(x + lx), z + lz, (k, t, dx, dz) -> s[0] = Math.max(s[0], spike(Math.min(1, t)) * (6 + 19 * k.age)));
            c.h += s[0];
        }
        c.sc = s[0]; c.sa = under.at(x, z);
        if (c.biome == TOWN && c.ka == 0) { double gx = Math.floorMod((int) x, 32), gz = Math.floorMod((int) z, 32); if (gx < 3 || gz < 3) c.kb = 1; }
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.spans > 0 && c.open(y)) return AIR;
        int d = c.top - y;
        if (c.ka == 1) return d == 0 && c.slope < 3 ? moss : slate;
        if (c.ka == 3) return slate;
        if (c.biome == SPIKES) return d < 5 + c.sc ? filings : slate;
        if (c.kb == 1 && d == 0 && c.sa > -0.35) return brick;
        return d == 0 && c.slope < 2.6 ? moss : slate;
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "colina", 4, c -> c.ka == 1 && c.spans > 0);
        marks(m, "espinho", 3, c -> c.biome == SPIKES && c.sc > 12);
        marks(m, "vila", 2, c -> c.biome == TOWN && c.kb == 1);
        marks(m, "fenda", 2, c -> c.ka == 3);
        return m;
    }
}
