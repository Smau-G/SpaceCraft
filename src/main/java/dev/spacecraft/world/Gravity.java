package dev.spacecraft.world;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Gravidade de cada ponto do cosmos, em multiplos da Terra. Entra no jogo por EntityGravityMixin. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Gravity {
    /** 1 fora do cosmos, 0 no espaco aberto. */
    public static double at(Level level, double x, double z) {
        if (level.dimension() != ModWorld.COSMOS) return 1;
        if (dev.spacecraft.habitat.Cells.inside(level, x, z)) return 1;
        Body b = Universe.surfaceAt(x, z);
        return b == null ? 0 : b.gravity();
    }

    public static double at(Entity e) { return at(e.level(), e.getX(), e.getZ()); }

    /** Distancia x g: a altura segura vira 3 / g blocos, e acima dela o dano cresce na mesma proporcao. */
    @SubscribeEvent
    static void fall(LivingFallEvent e) {
        double g = at(e.getEntity()) * dev.spacecraft.rift.Rift.weight(e.getEntity().level());
        if (g != 1) e.setDistance((float) (e.getDistance() * g));
    }
}
