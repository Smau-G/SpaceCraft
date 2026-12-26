package dev.spacecraft.ship;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.net.Net;
import com.mojang.serialization.MapCodec;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModShips {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SpaceCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ShipEntity>> SPARROW = ENTITIES.register("sparrow",
            () -> EntityType.Builder.<ShipEntity>of(ShipEntity::new, MobCategory.MISC).sized(4.4F, 2.9F).clientTrackingRange(16)
                    .updateInterval(1).fireImmune().build("sparrow"));
    public static final DeferredItem<Item> SPARROW_ITEM = ITEMS.register("sparrow", () -> new ShipItem(new Item.Properties().stacksTo(1)));

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, SpaceCraft.ID);
    /** Nuvem grossa levantada pelos motores, na cor do chao. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> JET_DUST = PARTICLES.register("jet_dust", () -> new ParticleType<ColorParticleOption>(true) {
        @Override public MapCodec<ColorParticleOption> codec() { return ColorParticleOption.codec(this); }
        @Override public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() { return ColorParticleOption.streamCodec(this); }
    });

    public static void init(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        PARTICLES.register(bus);
        bus.addListener(Net::register);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(SPARROW_ITEM);
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            // agachar em voo nao joga o piloto para fora
            if (e.isDismounting() && e.getEntityBeingMounted() instanceof ShipEntity s && s.phase() != ShipEntity.Phase.PARKED
                    && !s.swapping && !s.isRemoved() && e.getEntityMounting().isAlive() && e.getEntityMounting().isShiftKeyDown()) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            var en = e.getEntity();
            if (e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && en.level().dimension() == ModWorld.COSMOS && en.getVehicle() instanceof ShipEntity) e.setCanceled(true);
        });
    }
}
