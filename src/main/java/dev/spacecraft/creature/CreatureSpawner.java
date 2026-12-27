package dev.spacecraft.creature;

import dev.spacecraft.core.Body;
import dev.spacecraft.creature.entity.CloudWhale;
import dev.spacecraft.creature.entity.GenCreature;
import dev.spacecraft.creature.entity.LodeBack;
import dev.spacecraft.creature.entity.TubeStalker;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.GenKinds;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Nascimento dos bichos no cosmos. O sorteio do vanilla conta bichos por dimensao; como todos os mundos dividem uma so,
 * aqui a conta e por jogador e pelo corpo em que ele pisa.
 */
public final class CreatureSpawner {
    private enum Place { SURFACE, AIR, TUBE, CLOUD }
    private enum When { ANY, NIGHT, DUSK, STORM }

    /** chance: por tentativa, uma tentativa a cada 2 s. cap: quantos cabem em volta do jogador. */
    private record Rule(String world, Supplier<? extends EntityType<? extends Mob>> type, Place place, When when, boolean hostile,
                        int min, int max, int cap, float chance, String... biomes) {}

    private static final int NEAR = 26, FAR = 60, COUNT = 96;
    private static final List<Rule> RULES = List.of(
            new Rule("moon", ModCreatures.DUST_HOPPER, Place.SURFACE, When.ANY, false, 3, 6, 10, 0.12F, "lunar_mare"),
            new Rule("moon", ModCreatures.TUBE_STALKER, Place.TUBE, When.ANY, true, 1, 2, 4, 0.25F),
            new Rule("moon", ModCreatures.SHADE_WISP, Place.SURFACE, When.NIGHT, true, 1, 3, 4, 0.15F, "lunar_shadow_crater"),
            new Rule("moon", ModCreatures.GLASS_LARK, Place.SURFACE, When.ANY, false, 5, 9, 9, 0.08F, "lunar_mare"),
            new Rule("moon", ModCreatures.REGOLITH_MOLE, Place.SURFACE, When.ANY, false, 1, 2, 3, 0.06F, "lunar_mare"),
            new Rule("moon", ModCreatures.TIDE_MIMIC, Place.SURFACE, When.ANY, true, 1, 1, 1, 0.012F, "lunar_mare"),
            new Rule("moon", ModCreatures.CRATER_GRAZER, Place.SURFACE, When.ANY, false, 1, 3, 4, 0.08F, "lunar_highlands"),
            new Rule("moon", ModCreatures.EARTHSHINE_MOTH, Place.SURFACE, When.NIGHT, false, 4, 10, 10, 0.12F, "lunar_highlands"),
            new Rule("moon", ModCreatures.VAULT_CRAWLER, Place.TUBE, When.ANY, false, 1, 3, 4, 0.2F),
            new Rule("moon", ModCreatures.ICE_SCARAB, Place.SURFACE, When.ANY, false, 2, 4, 5, 0.12F, "lunar_shadow_crater"),
            new Rule("mars", ModCreatures.RUST_STRIDER, Place.SURFACE, When.ANY, false, 4, 8, 8, 0.08F, "mars_dunes"),
            new Rule("mars", ModCreatures.CANYON_RAY, Place.AIR, When.ANY, false, 2, 5, 6, 0.12F, "mars_canyon"),
            new Rule("mars", ModCreatures.DUNE_MAW, Place.SURFACE, When.NIGHT, true, 1, 1, 1, 0.06F, "mars_dunes"),
            new Rule("mars", ModCreatures.SAIL_CRAB, Place.SURFACE, When.ANY, false, 8, 16, 18, 0.10F, "mars_dunes"),
            new Rule("mars", ModCreatures.DUST_FOX, Place.SURFACE, When.ANY, false, 1, 3, 3, 0.06F, "mars_dunes"),
            new Rule("mars", ModCreatures.CLIFF_GOAT, Place.SURFACE, When.ANY, false, 3, 6, 7, 0.10F, "mars_canyon"),
            new Rule("mars", ModCreatures.FROST_SHRIMP, Place.SURFACE, When.ANY, false, 6, 14, 16, 0.14F, "mars_polar"),
            new Rule("mars", ModCreatures.OLYMPUS_TUSKER, Place.SURFACE, When.ANY, false, 1, 2, 2, 0.05F, "mars_volcanic"),
            new Rule("mars", ModCreatures.LAKE_GHOST, Place.SURFACE, When.DUSK, false, 5, 12, 12, 0.20F, "mars_ancient_lake"),
            new Rule("mars", ModCreatures.OPAL_VIPER, Place.SURFACE, When.ANY, true, 1, 1, 2, 0.05F, "mars_ancient_lake"),
            new Rule("mars", ModCreatures.STORM_CROW, Place.AIR, When.STORM, true, 3, 7, 7, 0.25F),
            new Rule("venus", ModCreatures.EMBER_CRAB, Place.SURFACE, When.ANY, false, 2, 4, 6, 0.10F, "venus_lava_plains"),
            new Rule("venus", ModCreatures.CLOUD_WHALE, Place.CLOUD, When.ANY, false, 1, 1, 1, 0.05F),
            new Rule("venus", ModCreatures.PRESSURE_GOLEM, Place.SURFACE, When.ANY, true, 1, 1, 2, 0.05F, "venus_tessera"));

    private CreatureSpawner() {}

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != ModWorld.COSMOS || level.getGameTime() % 40 != 0
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) {
            Body b = p.isSpectator() ? null : WorldSense.body(level, p.getX(), p.getZ());
            if (b == null) continue;
            parts(level, p, b);
            for (Rule r : RULES) {
                if (!r.world.equals(b.id) || r.hostile && level.getDifficulty() == Difficulty.PEACEFUL) continue;
                int alive = level.getEntities(r.type.get(), p.getBoundingBox().inflate(COUNT, 200, COUNT), Mob::isAlive).size();
                // mundo vazio enche mais depressa; depois o ritmo volta ao normal
                if (alive < r.cap && level.random.nextFloat() < r.chance * (alive == 0 ? 2.5F : 1)) group(level, p, r, Math.min(r.cap - alive, r.min + level.random.nextInt(r.max - r.min + 1)));
            }
        }
    }

    private static void group(ServerLevel level, ServerPlayer p, Rule r, int n) {
        RandomSource rnd = level.random;
        for (int tries = r.place == Place.TUBE ? 32 : 6; tries > 0; tries--) {
            double a = rnd.nextDouble() * Math.PI * 2, d = r.place == Place.TUBE ? 14 + rnd.nextInt(34) : NEAR + rnd.nextInt(FAR - NEAR);
            Vec3 center = spot(level, r, p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d, rnd);
            if (center == null || level.getNearestPlayer(center.x, center.y, center.z, r.place == Place.TUBE ? 12 : NEAR - 2, false) != null) continue;
            for (int i = 0; i < n; i++) {
                Vec3 at = i == 0 ? center : spot(level, r, center.x + rnd.nextGaussian() * 3, center.y, center.z + rnd.nextGaussian() * 3, rnd);
                if (at != null) spawn(level, r, at, rnd);
            }
            return;
        }
    }

    private static Vec3 spot(ServerLevel level, Rule r, double x, double y, double z, RandomSource rnd) {
        BlockPos c = BlockPos.containing(x, y, z);
        if (!level.isPositionEntityTicking(c)) return null;
        double gy;
        if (r.place == Place.TUBE) {
            gy = WorldSense.ground(level, x, y - 12 + rnd.nextInt(24), z, 4, 12);
            if (Double.isNaN(gy)) return null;
            BlockPos at = BlockPos.containing(x, gy, z);
            double top = WorldSense.ceiling(level, x, gy + 1, z, TubeStalker.REACH);
            if (Double.isNaN(top) || top - gy < 3.5 || level.canSeeSky(at)) return null;
        } else {
            gy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            if (gy <= level.getMinBuildHeight() + 1) return null;
        }
        BlockPos at = BlockPos.containing(x, gy, z);
        if (!level.getFluidState(at).isEmpty() || !WorldSense.inBiome(level, at, r.biomes)) return null;
        if (r.when == When.DUSK && Math.abs(WorldSense.sun(level, x, z)) > 0.22) return null;
        if (r.when == When.STORM && !Omens.now(level, Omens.Kind.STORM, new Vec3(x, y, z))) return null;
        if (r.when == When.NIGHT && WorldSense.sun(level, x, z) > -0.05) {
            // a cratera da sombra eterna e sempre noite
            if (level.getBiome(at).unwrapKey().map(k -> !k.location().getPath().equals("lunar_shadow_crater")).orElse(true)) return null;
        }
        if (r.type == ModCreatures.DUNE_MAW && !level.getBlockState(at.below()).is(ModCreatures.MAW_SWIM)) return null;
        if (r.place == Place.CLOUD) return gy > CloudWhale.LOW - 16 ? null : new Vec3(x, CloudWhale.LOW + rnd.nextInt(CloudWhale.HIGH - CloudWhale.LOW), z);
        return new Vec3(x, r.place == Place.AIR ? gy + 12 + rnd.nextInt(8) : gy, z);
    }

    private static void spawn(ServerLevel level, Rule r, Vec3 at, RandomSource rnd) {
        Mob m = r.type.get().create(level);
        if (m == null) return;
        m.moveTo(at.x, at.y, at.z, rnd.nextFloat() * 360, 0);
        AABB box = m.getBoundingBox();
        if (!level.noCollision(m, box.deflate(0.05))) { m.discard(); return; }
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.NATURAL, null);
        level.addFreshEntityWithPassengers(m);
    }

    // ---------------------------------------------------------------- montados por pecas

    /** Quantos bichos montados cabem em volta de um jogador, somando todas as especies. */
    private static final int CROWD = 34;

    /** Primeiro o lugar, depois quem vive ali: assim cada bioma tem a sua gente, e um lugar vazio enche depressa. */
    private static void parts(ServerLevel level, ServerPlayer p, Body b) {
        List<GenKind> all = GenKinds.of(b.id);
        if (all.isEmpty()) return;
        Map<GenKind, Integer> alive = new HashMap<>();
        int total = 0;
        for (GenCreature g : level.getEntitiesOfClass(GenCreature.class, p.getBoundingBox().inflate(COUNT, 200, COUNT), Mob::isAlive)) {
            total++;
            if (g.kind() != null) alive.merge(g.kind(), 1, Integer::sum);
        }
        RandomSource rnd = level.random;
        if (total >= CROWD || rnd.nextFloat() > (total < 10 ? 1 : total < 20 ? 0.4F : 0.15F)) return;
        for (int tries = 0; tries < 5; tries++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = NEAR + rnd.nextInt(FAR - NEAR), x = p.getX() + Math.cos(a) * d, z = p.getZ() + Math.sin(a) * d;
            BlockPos c = BlockPos.containing(x, 0, z);
            if (!level.isPositionEntityTicking(c)) continue;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            if (top <= level.getMinBuildHeight() + 1) continue;
            // quem esta numa caverna ou debaixo do gelo encontra os bichos de la, e nao os de cima
            int from = p.getY() < top - 8 ? floor(level, c.atY(p.getBlockY() + 8), 44) : top;
            // mar fundo demais para ver o leito: so quem nada nasce, na altura do mergulhador
            boolean midwater = from == Integer.MIN_VALUE && !level.getFluidState(c.atY(p.getBlockY())).isEmpty();
            if (midwater) from = p.getBlockY();
            if (from == Integer.MIN_VALUE) continue;
            BlockPos at = c.atY(from);
            boolean under = from != top, wet = under ? !level.getFluidState(at).isEmpty() : !level.getFluidState(at.below()).isEmpty(), night = WorldSense.sun(level, x, z) < -0.05;
            List<GenKind> fit = new ArrayList<>();
            double sum = 0;
            for (GenKind k : all) {
                boolean swims = k.medium().equals("water"), deep = !swims && k.biomes().stream().anyMatch(o -> o.endsWith("_ocean"));
                if (midwater && !swims || swims && !wet || !swims && wet && !(deep && under) || deep && !wet || under && !swims && (k.medium().equals("air") || k.giant()) || k.night() && !night || k.hunts() && level.getDifficulty() == Difficulty.PEACEFUL
                        || k.id().equals("lode_whale") && LodeBack.grieves(p) || alive.getOrDefault(k, 0) >= cap(k) || !lives(level, k, at, under ? wet ? "_ocean" : "_hollow" : null)) continue;
                fit.add(k);
                sum += weight(k);
            }
            if (fit.isEmpty()) continue;
            double pick = rnd.nextDouble() * sum;
            GenKind k = fit.get(fit.size() - 1);
            for (GenKind f : fit) if ((pick -= weight(f)) < 0) { k = f; break; }
            int n = Math.min(Math.min(cap(k) - alive.getOrDefault(k, 0), CROWD - total), k.min() + rnd.nextInt(Math.max(1, k.max() - k.min() + 1))), born = 0;
            double spread = 1.5 + k.width() * 1.2;
            for (int i = 0; i < n; i++) if (place(level, k, midwater ? p.getBlockY() : under ? p.getBlockY() + 8 : Integer.MAX_VALUE, midwater, i == 0 ? x : x + rnd.nextGaussian() * spread, i == 0 ? z : z + rnd.nextGaussian() * spread, rnd)) born++;
            if (born > 0) return;
        }
    }

    /** O mapa de biomas e plano: o mar debaixo do gelo e o oco de Deimos nao aparecem nele, entao quem esta la dentro ja esta no bioma deles. */
    private static boolean lives(ServerLevel level, GenKind k, BlockPos at, @Nullable String below) {
        return k.biomes().isEmpty() || below != null && k.biomes().stream().anyMatch(o -> o.endsWith(below)) || WorldSense.inBiome(level, at, k.biomes().toArray(String[]::new));
    }

    private static int cap(GenKind k) { return k.giant() ? k.max() : Math.min(14, k.max() + k.max() / 2); }

    /** Quem caca e quem e enorme aparece menos do que quem pasta. */
    private static double weight(GenKind k) { return k.giant() ? 0.2 : k.hunts() ? 0.45 : k.guards() ? 0.4 : 1; }

    /** Primeiro chao com espaco em cima, de start para baixo; a agua conta como espaco. */
    private static int floor(ServerLevel level, BlockPos start, int max) {
        BlockPos.MutableBlockPos m = start.mutable();
        boolean open = false;
        for (int i = 0; i < max && m.getY() > level.getMinBuildHeight(); i++, m.move(0, -1, 0)) {
            boolean solid = !level.getBlockState(m).getCollisionShape(level, m).isEmpty();
            if (solid && open) return m.getY() + 1;
            open = !solid;
        }
        return Integer.MIN_VALUE;
    }

    /** ceiling: acima disso nao interessa (caverna, mar debaixo do gelo); MAX_VALUE e a ceu aberto. */
    private static boolean place(ServerLevel level, GenKind k, int ceiling, boolean midwater, double x, double z, RandomSource rnd) {
        BlockPos c = BlockPos.containing(x, 0, z);
        if (!level.isPositionEntityTicking(c)) return false;
        boolean under = ceiling != Integer.MAX_VALUE;
        double y = midwater ? ceiling - 10 : under ? floor(level, c.atY(ceiling), 44) : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
        if (y < level.getMinBuildHeight()) return false;
        if (k.medium().equals("water")) {
            // conta a agua livre: do fundo para cima quando ha teto, da tona para baixo a ceu aberto
            int depth = 0, step = under ? 1 : -1, first = (int) y - (under ? 0 : 1);
            while (depth < 24 && !level.getFluidState(c.atY(first + step * depth)).isEmpty()) depth++;
            double room = depth - k.height() - 0.3;
            if (room < 0) return false;
            y = (under ? y : y - depth) + 0.1 + rnd.nextDouble() * room;
        } else if (k.medium().equals("air")) {
            if (!k.body().equals("bird")) y += 4 + k.height() + rnd.nextInt(8);
        } else if (!under && !level.getFluidState(c.atY((int) y - 1)).isEmpty()) return false;
        GenCreature g = ModCreatures.GEN.get(k.body()).get().create(level);
        if (g == null) return false;
        g.become(k);
        g.moveTo(x, y, z, rnd.nextFloat() * 360, 0);
        if (!level.noCollision(g, g.getBoundingBox().deflate(0.05))) { g.discard(); return false; }
        g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()), MobSpawnType.NATURAL, null);
        level.addFreshEntityWithPassengers(g);
        return true;
    }
}
