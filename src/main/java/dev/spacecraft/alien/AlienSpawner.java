package dev.spacecraft.alien;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.core.Body;
import dev.spacecraft.creature.WorldSense;
import dev.spacecraft.world.ModWorld;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Encontros raros na superficie: um grupo por vez, longe o bastante para se ver chegando. */
public final class AlienSpawner {
    /** chance por tentativa; ha uma tentativa a cada 30 s por jogador. */
    private record Band(String people, boolean hostile, float chance, Set<String> worlds, String... members) {
        boolean lives(Body b) { return worlds == ANY || (worlds == GENERATED ? b.id.startsWith("gen/") : worlds.contains(b.id)); }
        boolean sea() { return people.equals("bolm"); }
    }

    private static final Set<String> GENERATED = Set.of("*gen"), ANY = Set.of("*");
    private static final List<Band> BANDS = List.of(
            new Band("numi", false, 0.05F, Set.of("mars", "titan", "enceladus", "daybreak", "ganymede", "triton"), "numi_guide", "numi_trader", "numi_cook?", "numi_porter"),
            new Band("tchip", false, 0.06F, Set.of("asteroid_belt", "ceres", "kuiper_belt", "moon", "eris", "pluto"), "tchip_boss", "tchip_mechanic", "tchip_scavenger", "tchip_scavenger?", "tchip_thief?"),
            new Band("tchip", false, 0.03F, Set.of("asteroid_belt", "ceres", "kuiper_belt", "moon", "mars", "ganymede"), "tchip_thief"),
            new Band("pauru", false, 0.10F, Set.of("trappist_1f", "trappist_1e"), "pauru_healer", "pauru_sprout", "pauru_sprout", "pauru_sprout?", "pauru_walker?"),
            new Band("okrun", true, 0.08F, Set.of("venus", "mercury"), "okrun_guardian", "okrun_spark", "okrun_spark", "okrun_smith?"),
            new Band("okrun", true, 0.03F, Set.of("janssen"), "okrun_colossus"),
            new Band("okrun", true, 0.12F, Set.of("janssen"), "okrun_guardian", "okrun_smith", "okrun_spark?"),
            new Band("drenn", true, 0.12F, Set.of("proxima_b", "twinshade"), "drenn_hurr", "drenn_rider", "drenn_harpooner", "drenn_harpooner?", "drenn_tamer?"),
            new Band("bolm", false, 0.15F, Set.of("europa", "shallows", "enceladus"), "bolm_diver", "bolm_engineer?", "bolm_glassmaker?", "bolm_fry", "bolm_fry?"),
            new Band("ixel", true, 0.06F, GENERATED, "ixel_swarm", "ixel_swarm", "ixel_swarm", "ixel_swarm", "ixel_swarm?", "ixel_swarm?"),
            new Band("sarn", false, 0.012F, ANY, "sarn_apprentice"),
            new Band("sarn", false, 0.010F, ANY, "sarn_tracker"),
            new Band("sarn", false, 0.010F, ANY, "sarn_hunter"),
            new Band("sarn", false, 0.008F, ANY, "sarn_elder"),
            new Band("tarv", true, 0.30F, Set.of("tarval"), "tarv_soldier", "tarv_soldier", "tarv_scout", "tarv_scout?", "tarv_shieldbearer?"),
            new Band("tarv", true, 0.03F, Set.of("titan", "proxima_b", "mars"), "tarv_scout"));

    private AlienSpawner() {}

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != ModWorld.COSMOS || level.getGameTime() % 600 != 7 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) {
            Body b = p.isSpectator() ? null : WorldSense.body(level, p.getX(), p.getZ());
            if (b == null) continue;
            boolean sky = level.canSeeSky(p.blockPosition().above());
            for (Band d : BANDS) {
                if (!d.lives(b) || !(d.sea() ? p.isInWater() : sky) || d.people.equals("sarn") && !dev.spacecraft.alien.entity.Sarn.worthy(d.members[0], p) || d.hostile && level.getDifficulty() == Difficulty.PEACEFUL || level.random.nextFloat() >= d.chance) continue;
                if (level.getEntitiesOfClass(Alien.class, p.getBoundingBox().inflate(128, 100, 128)).isEmpty()) { band(level, p, d); break; }
            }
        }
    }

    private static void band(ServerLevel level, ServerPlayer p, Band d) {
        RandomSource r = level.random;
        double a = r.nextDouble() * Math.PI * 2, far = d.sea() ? 18 + r.nextInt(10) : 42 + r.nextInt(20);
        for (String m : d.members) {
            if (m.endsWith("?") && r.nextBoolean()) continue;
            Alien x = ModAliens.type(m.replace("?", "")).create(level);
            if (x == null) continue;
            for (int tries = 0; tries < 6; tries++) {
                int bx = (int) (p.getX() + Math.cos(a) * far + r.nextGaussian() * 3), bz = (int) (p.getZ() + Math.sin(a) * far + r.nextGaussian() * 3);
                BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(bx, 0, bz));
                if (d.sea()) {   // no fundo, sob o jogador
                    at = new BlockPos(bx, p.getBlockY(), bz);
                    while (at.getY() > level.getMinBuildHeight() + 1 && !level.getFluidState(at.below()).isEmpty()) at = at.below();
                    if (level.getFluidState(at).isEmpty()) continue;
                }
                if (!level.isPositionEntityTicking(at) || !d.sea() && !level.getFluidState(at.below()).isEmpty() || at.getY() <= level.getMinBuildHeight() + 1) continue;
                x.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360, 0);
                if (!level.noCollision(x)) continue;
                x.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
                level.addFreshEntity(x);
                break;
            }
        }
    }
}
