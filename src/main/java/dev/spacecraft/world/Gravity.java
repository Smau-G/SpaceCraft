package dev.spacecraft.world;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Gravidade de cada ponto do cosmos, em multiplos da Terra. Seres vivos usam o atributo do jogo; itens, flechas e areia
 * caindo passam por EntityGravityMixin.
 */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Gravity {
    private static final ResourceLocation ID = SpaceCraft.id("world_gravity");

    /** 1 fora do cosmos, 0 no espaco aberto. */
    public static double at(Level level, double x, double z) {
        if (level.dimension() != ModWorld.COSMOS) return 1;
        Body b = Universe.surfaceAt(x, z);
        return b == null ? 0 : b.gravity();
    }

    public static double at(Entity e) { return at(e.level(), e.getX(), e.getZ()); }

    @SubscribeEvent
    static void tick(EntityTickEvent.Pre e) {
        if (!(e.getEntity() instanceof LivingEntity l)) return;
        var a = l.getAttribute(Attributes.GRAVITY);
        if (a == null) return;
        double want = at(l) - 1;
        AttributeModifier m = a.getModifier(ID);
        if (m == null ? want == 0 : m.amount() == want) return;
        a.removeModifier(ID);
        if (want != 0) a.addTransientModifier(new AttributeModifier(ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Distancia x g: a altura segura vira 3 / g blocos, e acima dela o dano cresce na mesma proporcao. */
    @SubscribeEvent
    static void fall(LivingFallEvent e) {
        double g = at(e.getEntity());
        if (g != 1) e.setDistance((float) (e.getDistance() * g));
    }
}
