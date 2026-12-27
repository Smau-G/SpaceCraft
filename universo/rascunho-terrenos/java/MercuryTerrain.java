package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Mercurio: planicie tostada, escarpas do encolhimento com fendas de sombra no pe, pocos azuis dentro das crateras e gelo no escuro dos polos. */
final class MercuryTerrain extends Relief {
    private static final int PLAIN = 0, SCARPS = 1, HOLLOWS = 2, POLAR = 3;
    private final int dust, rock, graphite, hollow, packed, blue;
    private final Noise land, fault, faultFine, tall, wx, wz, rough, pits, mix, pole, crack;
    private final Craters basins, medium, small;
    private final List<Craters.Crater> rayed = new ArrayList<>();

    MercuryTerrain(Body b) {
        super(b);
        dust = block("mercury_dust"); rock = block("mercury_rock"); graphite = block("mercury_graphite_rock"); hollow = block("mercury_hollow_stone");
        packed = block("minecraft:packed_ice", 0x8DB4FA); blue = block("minecraft:blue_ice", 0x74A8FD);
        land = noise(1, 760, 4); fault = noise(2, 1500, 2); faultFine = noise(3, 230, 3); tall = noise(4, 700, 2); wx = noise(5, 60, 3); wz = noise(6, 60, 3);
        rough = noise(7, 20, 2); pits = noise(8, 44, 3); mix = noise(9, 170, 4); pole = noise(10, 500, 3); crack = noise(11, 60, 2);
        basins = scatter(20, 520, 0.85, 95, 210, 1.5, (x, z) -> true);
        medium = scatter(21, 150, 0.62, 24, 62, 2, (x, z) -> true);
        small = scatter(22, 46, 0.5, 6, 20, 2, (x, z) -> true);
        for (var c : basins.all) if (c.age < 0.16) rayed.add(c);
        for (var c : medium.all) if (c.age < 0.035) rayed.add(c);
    }

    private double fault(double x, double z) { return fault.at(x, z) + faultFine.at(x, z) * 0.035; }

    @Override protected void sample(double x, double z, Column c) {
        double a = wx.at(x, z), b = wz.at(x, z), px = lap(x + a * 9), pz = z + b * 9, r = rough.at(x, z);
        double polar = step(halfZ * 0.80, halfZ * 0.84, Math.abs(z) + pole.at(x, z) * 330);
        double h = 70 + land.at(x, z) * 15 + r * 0.9;
        double[] q = {0, 9, 0, 0, 0};
        basins.near(px, pz, (k, t, dx, dz) -> {
            double deep = polar > 0.5 ? 1.7 : 1;
            q[0] += Craters.profile(k, t, 0.8) * deep;
            if (t < 0.22) { double p = 1 - t / 0.22; q[0] += k.depth * 0.8 * deep * p * p * (3 - 2 * p) * (1 + a * 0.5); }
            if (t < q[1]) { q[1] = t; q[2] = k.age < 0.62 ? 1 : 0; q[3] = k.r; }
        });
        medium.near(px, pz, (k, t, dx, dz) -> { q[0] += Craters.profile(k, t) * (1 - 0.4 * step(1, 0.5, q[1])); if (t < 1 && t > 0.35 && k.age < 0.5) q[4] = 1; });
        small.near(x, z, (k, t, dx, dz) -> q[0] += Craters.profile(k, t));
        h += q[0];

        // escarpa: de um lado do degrau o planeta subiu; o alto volta devagar ao nivel da planicie
        double s = fault(x, z), high = 25 + 35 * step(-0.4, 0.5, tall.at(x, z));
        double edge = s + a * 0.004, lift = step(-0.004, 0.010, edge) * (1 - step(0.05, 0.42, s));
        h += lift * high;
        c.sa = lift; c.sb = s;
        c.biome = polar > 0.5 ? POLAR : s > -0.03 && s < 0.13 ? SCARPS : PLAIN;
        // fendas de sombra: altas e estreitas, ao pe do paredao
        if (edge < -0.006 && edge > -0.017 && crack.at(x, z) > -0.12) {
            double w = step(-0.006, -0.0085, edge) * step(-0.017, -0.0145, edge);
            h -= w * (24 + 12 * crack.at(x, z)); if (w > 0.4) c.ka = 1;
        }
        if (q[2] > 0 && q[1] < 0.95 && polar < 0.5) {
            double p = pits.at(x, z) + step(0.75, 0.2, q[1]) * 0.18 - 0.10 - step(0.55, 0.95, q[1]) * 0.3;
            double pit = step(0.02, 0.075, p);
            h -= pit * (5 + 5 * step(0.1, 0.5, p));
            c.sc = p;
            if (q[1] < 0.8) c.biome = HOLLOWS;
        } else c.sc = -1;
        c.sd = q[1]; c.se = q[4]; c.kb = q[3] > 110 ? 1 : 0;
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        double r = Noise.rand((int) c.x, (int) c.z, 43);
        if (d > 12) return y < (c.biome == POLAR ? 10 : -8) + r * 8 ? graphite : rock;
        if (c.biome == POLAR) {
            if (c.sd < 0.5 && c.slope < 1.2 && d < 5) { double p = c.sd + pits.at(c.x, c.z) * 0.12; if (p < 0.16) return blue; if (p < 0.38) return packed; }
            return d < 4 ? c.slope > 1.7 ? rock : graphite : y < 10 + r * 6 ? graphite : rock;
        }
        if (c.ka == 1) return y < c.top - 1 || r < 0.7 ? rock : graphite;
        if (c.sc > -0.035 && d < 9) {
            if (c.sc > 0.02) return d < 3 ? hollow : graphite;
            if (d < 2 && c.sc > -0.035 + r * 0.04) return hollow; // halo claro na beira do poco
        }
        if (c.biome == HOLLOWS) return d < 1 && c.slope < 1.3 && mix.at(c.x, c.z) + r * 0.2 > 0.05 ? dust : graphite;
        if (c.slope > 1.35 + r * 0.6 || c.sa > 0.02 && c.sa < 0.98 && c.slope > 0.9) return y < 12 ? graphite : rock;
        double m = mix.at(c.x, c.z) + (r - 0.5) * 0.25;
        if (c.biome == SCARPS && m < 0.12) return rock;
        if (m < -0.42 && d == 0) return rock;
        return d < 4 ? dust : y < -8 + r * 8 ? graphite : rock;
    }

    /** Raios claros das crateras novas. */
    @Override protected int tint(Column c, int rgb) {
        if (c.biome == POLAR) return rgb;
        double v = 0;
        for (var k : rayed) {
            double m = Math.min(330, k.r * 6), dx = wrapDx(c.x - k.x), dz = c.z - k.z;
            if (Math.abs(dx) > m || Math.abs(dz) > m) continue;
            double e = Math.sqrt(dx * dx + dz * dz), t = e / k.r;
            if (e > m || t < 0.7) continue;
            double a = Math.atan2(dz, dx), id = k.x + k.z, n = Math.sin(a * 7 + id) + Math.sin(a * 13 + id * 2.3) * 0.8 + Math.sin(a * 23 + id * 1.7) * 0.6;
            v = Math.max(v, step(0.2, 1.5, n + (1.6 - t) * 0.9) * (1 - e / m));
        }
        return mix(rgb, 0xD8B898, v * 0.6);
    }

    @Override public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {
        rocks(x0, z0, x1, z1, 18, 0.4, 3.6, c -> c.ka == 1 || c.sc > 0 ? -1 : c.se > 0 || c.sa > 0 && c.sa < 0.4 || c.sb < 0 && c.sb > -0.05 ? rock : Noise.rand((int) c.x, 5, 6) < 0.25 ? rock : -1, out);
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "escarpa", 4, c -> c.biome == SCARPS && c.sa > 0.3 && c.sa < 0.7); marks(m, "fenda", 3, c -> c.ka == 1);
        marks(m, "poco", 3, c -> c.biome == HOLLOWS && c.sc > 0.1); marks(m, "polo", 3, c -> c.biome == POLAR && c.sd < 0.2);
        return m;
    }
}
