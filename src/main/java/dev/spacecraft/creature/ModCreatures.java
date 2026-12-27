package dev.spacecraft.creature;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.entity.CanyonRay;
import dev.spacecraft.creature.entity.CloudWhale;
import dev.spacecraft.creature.entity.DuneMaw;
import dev.spacecraft.creature.entity.DustHopper;
import dev.spacecraft.creature.entity.EmberCrab;
import dev.spacecraft.creature.entity.PressureGolem;
import dev.spacecraft.creature.entity.RustStrider;
import dev.spacecraft.creature.entity.ShadeWisp;
import dev.spacecraft.creature.entity.TubeStalker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bichos dos planetas. Para ligar no mod: ModCreatures.init(bus). */
public final class ModCreatures {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, SpaceCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);

    /** Ovos de criacao, para a aba criativa do mod. */
    public static final List<DeferredItem<? extends Item>> EGGS = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<DustHopper>> DUST_HOPPER = type("dust_hopper", DustHopper::new, MobCategory.CREATURE,
            0x96979B, 0x2E2F33, b -> b.sized(0.6F, 0.7F).eyeHeight(0.45F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<TubeStalker>> TUBE_STALKER = type("tube_stalker", TubeStalker::new, MobCategory.MONSTER,
            0x26272B, 0xE08A3C, b -> b.sized(1.6F, 0.9F).eyeHeight(0.5F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<ShadeWisp>> SHADE_WISP = type("shade_wisp", ShadeWisp::new, MobCategory.MONSTER,
            0x2C4A66, 0xB9D3E0, b -> b.sized(0.8F, 1.6F).eyeHeight(1.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<RustStrider>> RUST_STRIDER = type("rust_strider", RustStrider::new, MobCategory.CREATURE,
            0xA84E2C, 0xF0CFA8, b -> b.sized(1.2F, 2.4F).eyeHeight(2.2F).passengerAttachments(new net.minecraft.world.phys.Vec3(0, 1.85, 0.15)).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<CanyonRay>> CANYON_RAY = type("canyon_ray", CanyonRay::new, MobCategory.CREATURE,
            0xC96F42, 0xF0CFA8, b -> b.sized(2.2F, 0.4F).eyeHeight(0.2F).clientTrackingRange(12).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<DuneMaw>> DUNE_MAW = type("dune_maw", DuneMaw::new, MobCategory.MONSTER,
            0xA84E2C, 0x4A2018, b -> b.sized(2.0F, 2.0F).eyeHeight(1.6F).clientTrackingRange(8).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<EmberCrab>> EMBER_CRAB = type("ember_crab", EmberCrab::new, MobCategory.CREATURE,
            0x241E1E, 0xF07A20, b -> b.sized(1.4F, 0.8F).eyeHeight(0.6F).fireImmune().clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<CloudWhale>> CLOUD_WHALE = type("cloud_whale", CloudWhale::new, MobCategory.CREATURE,
            0xF2E4C0, 0xD8A850, b -> b.sized(6, 4.5F).eyeHeight(2.4F).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<PressureGolem>> PRESSURE_GOLEM = type("pressure_golem", PressureGolem::new, MobCategory.MONSTER,
            0x5A4632, 0xFF8A2A, b -> b.sized(1.8F, 1.6F).eyeHeight(1.2F).fireImmune().clientTrackingRange(8).updateInterval(2));

    public static final DeferredItem<Item> DUST_FUR = ITEMS.registerSimpleItem("dust_fur");
    public static final DeferredItem<Item> GLASS_FANG = ITEMS.registerSimpleItem("glass_fang");
    public static final DeferredItem<Item> RUST_PLATE = ITEMS.registerSimpleItem("rust_plate");
    public static final DeferredItem<Item> GLIDE_MEMBRANE = ITEMS.registerSimpleItem("glide_membrane");
    public static final DeferredItem<Item> MAW_TOOTH = ITEMS.registerSimpleItem("maw_tooth");
    public static final DeferredItem<Item> EMBER_SHELL = ITEMS.registerSimpleItem("ember_shell");
    public static final DeferredItem<Item> BUOYANT_MEMBRANE = ITEMS.registerSimpleItem("buoyant_membrane");

    /** Chao onde o Saltapo cava. */
    public static final TagKey<Block> HOPPER_BURROW = blockTag("dust_hopper_burrow");
    /** Chao por onde a Boca da Duna nada. */
    public static final TagKey<Block> MAW_SWIM = blockTag("dune_maw_swim");
    /** Luzes quentes que espantam o Vulto Frio, no chao ou na mao. */
    public static final TagKey<Block> WARM_LIGHTS = blockTag("warm_lights");
    public static final TagKey<Item> WARM_LIGHT_ITEMS = itemTag("warm_lights");
    /** Frio que racha o Prensado: bloco perto dele, ou item na mao de quem bate. */
    public static final TagKey<Block> COLD_BLOCKS = blockTag("cold");
    public static final TagKey<Item> COLD_ITEMS = itemTag("cold");
    public static final TagKey<Item> CRAB_TREATS = itemTag("ember_crab_treats");
    public static final TagKey<Item> HOPPER_LURES = itemTag("dust_hopper_lures");
    public static final TagKey<Item> STRIDER_TREATS = itemTag("rust_strider_treats");

    private ModCreatures() {}

    public static void init(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(ModCreatures::attributes);
        bus.addListener(ModCreatures::tabs);
        NeoForge.EVENT_BUS.addListener(CreatureSpawner::tick);
        NeoForge.EVENT_BUS.addListener(Steps::tick);
    }

    /** Os sons vem de sounds.json, registrados por ModSounds; se um faltar, o bicho fica mudo em vez de derrubar o jogo. */
    public static SoundEvent sound(String id) {
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(SpaceCraft.id("entity." + id));
        return s == null ? SoundEvents.EMPTY : s;
    }

    private static void attributes(EntityAttributeCreationEvent e) {
        e.put(DUST_HOPPER.get(), DustHopper.attributes().build());
        e.put(TUBE_STALKER.get(), TubeStalker.attributes().build());
        e.put(SHADE_WISP.get(), ShadeWisp.attributes().build());
        e.put(RUST_STRIDER.get(), RustStrider.attributes().build());
        e.put(CANYON_RAY.get(), CanyonRay.attributes().build());
        e.put(DUNE_MAW.get(), DuneMaw.attributes().build());
        e.put(EMBER_CRAB.get(), EmberCrab.attributes().build());
        e.put(CLOUD_WHALE.get(), CloudWhale.attributes().build());
        e.put(PRESSURE_GOLEM.get(), PressureGolem.attributes().build());
    }

    private static void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.forEach(e::accept);
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(DUST_FUR); e.accept(GLASS_FANG); e.accept(RUST_PLATE); e.accept(GLIDE_MEMBRANE); e.accept(MAW_TOOTH); e.accept(EMBER_SHELL); e.accept(BUOYANT_MEMBRANE);
        }
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, MobCategory cat,
                                                                                    int back, int spots, UnaryOperator<EntityType.Builder<T>> b) {
        DeferredHolder<EntityType<?>, EntityType<T>> h = TYPES.register(id, () -> b.apply(EntityType.Builder.of(f, cat)).build(SpaceCraft.ID + ":" + id));
        EGGS.add(ITEMS.registerItem(id + "_spawn_egg", p -> new DeferredSpawnEggItem(h, back, spots, p)));
        return h;
    }

    private static TagKey<Block> blockTag(String id) { return TagKey.create(Registries.BLOCK, SpaceCraft.id(id)); }
    private static TagKey<Item> itemTag(String id) { return TagKey.create(Registries.ITEM, SpaceCraft.id(id)); }
}
