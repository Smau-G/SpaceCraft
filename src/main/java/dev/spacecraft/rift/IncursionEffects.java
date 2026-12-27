package dev.spacecraft.rift;

import dev.spacecraft.SpaceCraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** O que a incursao faz com quem esta no chao. Nada aqui mexe em blocos. */
final class IncursionEffects {
    static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, SpaceCraft.id("incursion"));

    private IncursionEffects() {}

    static void approach(ServerLevel l, double p) {
        if (p < 0.55) return;
        // raios que nao queimam nada, cada vez mais perto e mais seguidos
        double chance = 0.004 * Math.pow((p - 0.55) / 0.45, 2) + 0.0004;
        for (ServerPlayer s : l.players()) if (l.random.nextDouble() < chance) bolt(l, s, 30 + 90 * (1 - p));
    }

    private static void bolt(ServerLevel l, ServerPlayer s, double near) {
        double a = l.random.nextDouble() * Math.PI * 2, r = near + l.random.nextDouble() * 60;
        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(s.getX() + Math.cos(a) * r, 0, s.getZ() + Math.sin(a) * r));
        if (!l.isLoaded(at)) return;
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
        if (b == null) return;
        b.moveTo(Vec3.atBottomCenterOf(at));
        b.setVisualOnly(true);
        l.addFreshEntity(b);
    }

    /** Os animais sentem antes: correm do lado de onde vem o tranco. */
    static void pulse(ServerLevel l, float force) {
        for (ServerPlayer s : l.players()) for (Animal a : l.getEntitiesOfClass(Animal.class, s.getBoundingBox().inflate(40)))
            if (a.getNavigation().isDone()) {
                double t = l.random.nextDouble() * Math.PI * 2;
                a.getNavigation().moveTo(a.getX() + Math.cos(t) * 14, a.getY(), a.getZ() + Math.sin(t) * 14, 1.6 + 0.4 * force);
            }
    }

    static void contact(ServerLevel l, int t) {
        for (ServerPlayer s : l.players()) if (l.random.nextInt(8) == 0) bolt(l, s, 8);
    }

    /** O fim: ninguem e nada do que esta no Overworld sobra. */
    static void end(ServerLevel l) {
        DamageSource d = new DamageSource(l.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
        List<Entity> all = new ArrayList<>();
        l.getAllEntities().forEach(all::add);
        for (Entity e : all) {
            if (e instanceof ServerPlayer s) {
                if (s.isSpectator()) continue;
                s.stopRiding();
                // nem totem nem inventario: a mochila vai junto com o mundo
                s.getInventory().clearContent();
                s.setHealth(0);
                s.die(d);
            } else e.discard();
        }
    }
}
