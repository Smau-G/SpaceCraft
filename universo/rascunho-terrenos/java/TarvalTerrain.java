package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.Map;
import java.util.TreeMap;

/** Tarval: vales em concha com degraus em espiral, estepe de cobre com torres e mata muda de feltro. */
final class TarvalTerrain extends Relief {
    private static final int SHELLS = 0, STEPPE = 1, MUTE = 2;
    private final int plum, shell, verdigris, felt, copper;
    private final Noise zone, land, patch, wire;
    private final Craters shells, towers;

    TarvalTerrain(Body b) {
        super(b);
        plum = block("tarval_plum_soil"); shell = block("tarval_shell_stone"); verdigris = block("tarval_verdigris_grass"); felt = block("tarval_felt_moss"); copper = block("tarval_listening_copper");
        zone = noise(1, 900, 4); land = noise(2, 420, 3); patch = noise(3, 48, 3); wire = noise(4, 20, 2);
        shells = scatter(20, 520, 0.85, 85, 250, 1.3, (x, z) -> true); towers = scatter(21, 88, 0.6, 5, 10, 1, (x, z) -> even(zone.at(x, z)) < 0.66 && closest(shells, x, z) > 1.1);
    }

    @Override protected void sample(double x, double z, Column c) {
        double r = grain.at(x, z), a = bentX.at(x, z), w = even(zone.at(x, z)), h = 108 + land.at(x, z) * 13 + r * 0.4;
        c.biome = w < 0.66 ? STEPPE : MUTE; c.sa = patch.at(x, z); c.sb = 9;
        double[] q = {9, 0, 0, 0};
        shells.near(x, z, (k, t, dx, dz) -> { if (t < q[0]) { q[0] = t; q[1] = Math.atan2(dz, dx) / 6.2832 + 0.5; q[2] = k.age; q[3] = k.r; } });
        if (q[0] < 1.06) {
            // concha: uma rampa em caracol, cada volta um degrau mais fundo
            double turn = q[2] > 0.5 ? q[1] : 1 - q[1], n = 5, s = q[0] * n + turn, k = Math.floor(s), f = s - k, deep = 46 + 26 * q[2];
            double level = Math.min(1, Math.max(0, (k - turn + 0.5) / n)), lip = f > 0.86 ? 1.6 : 0;
            double y = 108 - deep * (1 - level * level) + (q[0] > 0.16 ? lip : 0);
            if (q[0] < 0.16) y = 108 - deep - 3 * (1 - q[0] / 0.16);
            h = lerp(Math.min(y, 112), h, step(0.94, 1.06, q[0])); c.sb = q[0]; c.sc = f;
            if (q[0] < 1) c.biome = SHELLS;
        }
        double[] t = {0};
        if (c.biome == STEPPE) towers.near(x, z, (k, u, dx, dz) -> { double e = u + a * 0.06; if (e < 1) t[0] = Math.max(t[0], Math.pow(1 - e * e, 0.35) * (13 + 26 * k.age) * (e < 0.35 ? 0.9 : 1)); });
        if (c.biome == MUTE) h += Math.max(0, c.sa) * 4;
        c.sd = t[0]; c.se = wire.at(x, z); c.h = h + t[0];
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        int d = c.top - y;
        if (c.sd > 1) return d < c.sd + 2 ? c.se > -0.25 ? copper : verdigris : shell;
        return switch (c.biome) {
            case SHELLS -> c.sb < 0.16 ? d < 2 ? plum : shell : c.sc > 0.86 || c.slope > 2.4 ? shell : d < 2 && c.sa > -0.05 ? plum : shell;
            case STEPPE -> d == 0 && c.sa > -0.5 ? verdigris : d < 5 ? plum : shell;
            default -> d < 3 ? felt : d < 7 ? plum : shell;
        };
    }

    @Override public Map<String, double[]> landmarks() {
        var m = new TreeMap<String, double[]>();
        marks(m, "concha", 4, c -> c.sb < 0.1);
        marks(m, "beira", 3, c -> c.sb > 0.8 && c.sb < 0.95);
        marks(m, "torre", 3, c -> c.sd > 20);
        marks(m, "mata", 2, c -> c.biome == MUTE);
        return m;
    }
}
