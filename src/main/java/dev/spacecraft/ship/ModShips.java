package dev.spacecraft.ship;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.net.Net;
import com.mojang.serialization.MapCodec;
import dev.spacecraft.world.ModWorld;
import java.util.LinkedHashMap;
import java.util.Map;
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

    /** Uma entidade e um item por ficha em spacecraft/ships/, com o mesmo id. */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<ShipEntity>>> TYPES = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> SHIPS = new LinkedHashMap<>();

    static {
        for (ShipSpec s : ShipSpec.ALL.values()) {
            TYPES.put(s.id(), ENTITIES.register(s.id(), () -> EntityType.Builder.<ShipEntity>of(ShipEntity::new, MobCategory.MISC)
                    .sized((float) s.width(), (float) s.height()).clientTrackingRange(16).updateInterval(1).fireImmune().build(s.id())));
            SHIPS.put(s.id(), ITEMS.register(s.id(), () -> new ShipItem(s.id(), new Item.Properties().stacksTo(1))));
        }
    }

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
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) SHIPS.values().forEach(e::accept);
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
