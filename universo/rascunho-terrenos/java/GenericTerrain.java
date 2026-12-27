package dev.spacecraft.core.terrain;

import com.google.gson.JsonObject;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.WorldDef;

/** Mundo sem receita propria: relevo tirado da ficha (base_y, amplitude, biomas), com carater que muda com a semente. */
final class GenericTerrain extends Terrain {
    private final Noise land, ridge, detail, zone, zone2;
    private final double base, amp;
    private final int[] surface, under;
    private final double[] cut;

    GenericTerrain(Body b) {
        super(b);
        JsonObject t = b.def.json.getAsJsonObject("terrain");
        amp = WorldDef.num(t, "amplitude", 30);
        base = b.baseY();
        var list = b.def.json.getAsJsonArray("biomes");
        surface = new int[list.size()]; under = new int[list.size()]; cut = new double[list.size()];
        double sum = 0;
        for (int i = 0; i < list.size(); i++) {
            JsonObject o = list.get(i).getAsJsonObject();
            surface[i] = block(o.get("surface").getAsString());
            under[i] = block(o.get("under").getAsString());
            cut[i] = sum += WorldDef.num(o, "share", 1);
        }
        for (int i = 0; i < cut.length; i++) cut[i] /= sum;
        land = new Noise(seed + 1, circ, 620, 5, 0.5);
        ridge = new Noise(seed + 2, circ, 300, 5, 0.5);
        detail = new Noise(seed + 3, circ, 40, 2, 0.5);
        zone = new Noise(seed + 4, circ, 900, 4, 0.5);
        zone2 = new Noise(seed + 5, circ, 240, 2, 0.5);
    }

    @Override protected void sample(double x, double z, Column c) {
        // ruido -> 0..1 com distribuicao quase uniforme, para respeitar o share de cada bioma
        double v = 1 / (1 + Math.exp(-6.2 * (zone.at(x, z) + zone2.at(x, z) * 0.12)));
        int i = 0;
        while (i < cut.length - 1 && v > cut[i]) i++;
        c.biome = i;
        double l = land.at(x, z), m = step(0.0, 0.45, l);
        double h = base + l * amp * 0.55 + m * Math.pow(ridge.ridge(x, z), 1.4) * amp * 1.5 + detail.at(x, z) * 1.6;
        // planaltos: achata o topo em patamares largos em parte do mundo
        double k = step(0.1, 0.35, zone.at(x + 3000, z)), q = h / 9, f = q - Math.floor(q);
        h = lerp(h, (Math.floor(q) + step(0.7, 1, f)) * 9, k);
        c.h = h;
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        return c.top - y < 3 && c.slope < 1.6 ? surface[c.biome] : under[c.biome];
    }
}
