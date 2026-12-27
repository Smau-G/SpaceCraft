package dev.spacecraft.fuel;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.env.Climate;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Campos de petroleo. Saem da semente do mundo, entao nada precisa ser salvo: cada quadrado de 192 blocos tem ou nao um campo redondo dentro. */
public final class OilField {
    private static final int GRID = 192;
    /** Centro do campo, raio em blocos e quanto rende no meio, 0 a 1. */
    private record Field(int x, int z, int radius, double rich) {
        double at(int px, int pz) {
            double d = Math.hypot(px - x, pz - z) / radius;
            return d >= 1 ? 0 : rich * Math.min(1, 1.4 * (1 - d) + 0.2);
        }
    }

    private OilField() {}

    /** O que existe debaixo deste planeta: petroleo onde ha ou houve vida, metano liquido em mundos como Tita, nada no resto. */
    public static String fluid(Level l, BlockPos p) {
        if (l.dimension() == Level.OVERWORLD) return "crude_oil";
        Air air = Air.at(l, p);
        return air == Air.BREATHABLE ? "crude_oil" : air == Air.METHANE ? "liquid_methane" : null;
    }

    private static Field field(ServerLevel l, int gx, int gz) {
        long seed = l.getSeed() * 31 + 0x0117;
        if (l.dimension() == ModWorld.COSMOS) seed ^= 0x5C0;
        RandomSource r = RandomSource.create(seed ^ gx * 341873128712L ^ gz * 132897987541L);
        r.nextInt();
        if (r.nextInt(3) != 0) return null;
        int rad = 24 + r.nextInt(40);
        return new Field(gx * GRID + rad + r.nextInt(GRID - 2 * rad), gz * GRID + rad + r.nextInt(GRID - 2 * rad), rad, 0.35 + 0.65 * r.nextDouble());
    }

    /** Quanto rende um poco aqui, 0 a 1. */
    public static double richness(ServerLevel l, BlockPos p) {
        if (fluid(l, p) == null) return 0;
        Field f = field(l, Math.floorDiv(p.getX(), GRID), Math.floorDiv(p.getZ(), GRID));
        return f == null ? 0 : f.at(p.getX(), p.getZ());
    }

    /** Centro do campo mais perto ate 400 blocos, ou null. */
    public static BlockPos nearest(ServerLevel l, BlockPos p) {
        if (fluid(l, p) == null) return null;
        int gx = Math.floorDiv(p.getX(), GRID), gz = Math.floorDiv(p.getZ(), GRID);
        BlockPos best = null;
        double near = 400;
        for (int i = -3; i <= 3; i++) for (int k = -3; k <= 3; k++) {
            Field f = field(l, gx + i, gz + k);
            if (f == null) continue;
            double d = Math.hypot(f.x - p.getX(), f.z - p.getZ());
            if (d < near) { near = d; best = new BlockPos(f.x, p.getY(), f.z); }
        }
        return best;
    }

    /** O ar que a usina criogenica encontra em cada mundo. */
    public enum Air {
        NONE, BREATHABLE, CARBON_DIOXIDE, METHANE, HYDROGEN, NITROGEN;

        public final String id = name().toLowerCase(java.util.Locale.ROOT);

        /** Quanto do ar deste mundo e este gas, de 0 a 1. Mundos da ficha guardam em atmosphere, os gerados em conditions. */
        private static double share(Body b, String gas) {
            if (b.def == null) return 0;
            for (String k : new String[]{"atmosphere", "conditions"}) {
                if (!(b.def.json.get(k) instanceof com.google.gson.JsonObject o) || !(o.get("gases") instanceof com.google.gson.JsonObject g) || g.isEmpty()) continue;
                double all = 0;
                for (var e : g.entrySet()) all += e.getValue().getAsDouble();
                return all > 0 && g.has(gas) ? g.get(gas).getAsDouble() / all : 0;
            }
            return 0;
        }

        public static Air at(Level l, BlockPos p) {
            Climate c = Climate.at(l, p);
            if (c.pressure() <= 0.003) return NONE;
            if (c.breathable()) return BREATHABLE;
            Body b = l.dimension() == ModWorld.COSMOS ? Universe.surfaceAt(p.getX(), p.getZ()) : null;
            if (b == null) return l.dimension() == Level.OVERWORLD ? BREATHABLE : NONE;
            if (b.kind == Body.Kind.GAS_GIANT) return HYDROGEN;
            double h2 = share(b, "H2"), ch4 = share(b, "CH4"), co2 = share(b, "CO2"), n2 = share(b, "N2");
            if (h2 >= 0.4) return HYDROGEN;
            if (ch4 >= 0.03) return METHANE;
            if (co2 >= 0.03) return CARBON_DIOXIDE;
            if (n2 >= 0.1) return NITROGEN;
            // ficha sem lista de gases: mundos frios com ar grosso guardam metano, como Tita
            return c.temperature() < -120 && c.pressure() > 0.5 ? METHANE : CARBON_DIOXIDE;
        }
    }
}
