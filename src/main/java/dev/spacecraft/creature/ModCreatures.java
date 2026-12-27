package dev.spacecraft.creature;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.GenKinds;
import dev.spacecraft.creature.entity.GenCreature;
import dev.spacecraft.creature.entity.CanyonRay;
import dev.spacecraft.creature.entity.ChoirSong;
import dev.spacecraft.creature.entity.CliffGoat;
import dev.spacecraft.creature.entity.CloudWhale;
import dev.spacecraft.creature.entity.CraterGrazer;
import dev.spacecraft.creature.entity.DuneMaw;
import dev.spacecraft.creature.entity.DustFox;
import dev.spacecraft.creature.entity.DustHopper;
import dev.spacecraft.creature.entity.EarthshineMoth;
import dev.spacecraft.creature.entity.EmberCrab;
import dev.spacecraft.creature.entity.FrostShrimp;
import dev.spacecraft.creature.entity.GlassLark;
import dev.spacecraft.creature.entity.IceScarab;
import dev.spacecraft.creature.entity.LakeGhost;
import dev.spacecraft.creature.entity.OlympusTusker;
import dev.spacecraft.creature.entity.OpalViper;
import dev.spacecraft.creature.entity.PressureGolem;
import dev.spacecraft.creature.entity.RegolithMole;
import dev.spacecraft.creature.entity.RustStrider;
import dev.spacecraft.creature.entity.SailCrab;
import dev.spacecraft.creature.entity.ShadeWisp;
import dev.spacecraft.creature.entity.StormCrow;
import dev.spacecraft.creature.entity.TideMimic;
import dev.spacecraft.creature.entity.TubeStalker;
import dev.spacecraft.creature.entity.VaultCrawler;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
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
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, SpaceCraft.ID);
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

    public static final DeferredHolder<EntityType<?>, EntityType<GlassLark>> GLASS_LARK = type("glass_lark", GlassLark::new, MobCategory.CREATURE,
            0xBFD6E8, 0x5A7CA0, b -> b.sized(0.45F, 0.45F).eyeHeight(0.35F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<CraterGrazer>> CRATER_GRAZER = type("crater_grazer", CraterGrazer::new, MobCategory.CREATURE,
            0x6E6F76, 0xE08A3C, b -> b.sized(1.6F, 0.8F).eyeHeight(0.4F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<RegolithMole>> REGOLITH_MOLE = type("regolith_mole", RegolithMole::new, MobCategory.CREATURE,
            0x8A8B90, 0xE58FA0, b -> b.sized(0.75F, 0.55F).eyeHeight(0.3F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<TideMimic>> TIDE_MIMIC = type("tide_mimic", TideMimic::new, MobCategory.MONSTER,
            0xC9A84A, 0xD8D8D8, b -> b.sized(1.9F, 2.2F).eyeHeight(1.8F).clientTrackingRange(10).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<EarthshineMoth>> EARTHSHINE_MOTH = type("earthshine_moth", EarthshineMoth::new, MobCategory.CREATURE,
            0x8C8E96, 0x4FA8FF, b -> b.sized(0.7F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<VaultCrawler>> VAULT_CRAWLER = type("vault_crawler", VaultCrawler::new, MobCategory.CREATURE,
            0xD9D2C0, 0xFFC96A, b -> b.sized(1.2F, 0.4F).eyeHeight(0.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<IceScarab>> ICE_SCARAB = type("ice_scarab", IceScarab::new, MobCategory.CREATURE,
            0x4F93C8, 0xCFEFFF, b -> b.sized(0.8F, 0.6F).eyeHeight(0.3F).clientTrackingRange(8).updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<SailCrab>> SAIL_CRAB = type("sail_crab", SailCrab::new, MobCategory.CREATURE,
            0xB5583A, 0xF0D8A8, b -> b.sized(0.6F, 0.6F).eyeHeight(0.35F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<DustFox>> DUST_FOX = type("dust_fox", DustFox::new, MobCategory.CREATURE,
            0xB0562E, 0xF2C89A, b -> b.sized(0.7F, 0.85F).eyeHeight(0.7F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<CliffGoat>> CLIFF_GOAT = type("cliff_goat", CliffGoat::new, MobCategory.CREATURE,
            0x9C5A3C, 0xE8C49A, b -> b.sized(0.9F, 1.3F).eyeHeight(1.15F).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostShrimp>> FROST_SHRIMP = type("frost_shrimp", FrostShrimp::new, MobCategory.CREATURE,
            0xF4E6EC, 0xE89AB0, b -> b.sized(0.45F, 0.3F).eyeHeight(0.2F).clientTrackingRange(6).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<OlympusTusker>> OLYMPUS_TUSKER = type("olympus_tusker", OlympusTusker::new, MobCategory.CREATURE,
            0x4A3A38, 0x2F6FD0, b -> b.sized(3.0F, 3.1F).eyeHeight(2.4F).clientTrackingRange(12).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<LakeGhost>> LAKE_GHOST = type("lake_ghost", LakeGhost::new, MobCategory.AMBIENT,
            0x9FC8E0, 0xF4EEDC, b -> b.sized(0.7F, 0.7F).eyeHeight(0.4F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<OpalViper>> OPAL_VIPER = type("opal_viper", OpalViper::new, MobCategory.MONSTER,
            0xE9E4EE, 0x3FB8B0, b -> b.sized(1.1F, 0.4F).eyeHeight(0.35F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<StormCrow>> STORM_CROW = type("storm_crow", StormCrow::new, MobCategory.MONSTER,
            0x1C1A20, 0xD23A30, b -> b.sized(0.8F, 0.7F).eyeHeight(0.45F).clientTrackingRange(10).updateInterval(1));

    /** Bichos montados por pecas: um tipo por corpo, muitas especies em cada um. */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<GenCreature>>> GEN = new LinkedHashMap<>();
    static {
        for (String body : GenKinds.BODIES) GEN.put(body, TYPES.register("gen_" + body, () -> EntityType.Builder.<GenCreature>of(GenCreature::new, MobCategory.CREATURE)
                .sized(1, 1).clientTrackingRange(10).updateInterval(2).build(SpaceCraft.ID + ":gen_" + body)));
    }
    public static final DeferredItem<GenEgg> GEN_EGG = ITEMS.registerItem("creature_egg", GenEgg::new);

    /** Veneno da Vibora-Opala: leite colorido no visor. O desenho por cima da tela esta em CreatureClient. */
    public static final DeferredHolder<MobEffect, MobEffect> FOGGED_VISOR = EFFECTS.register("fogged_visor", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xBFE8E0) {});

    public static final DeferredItem<Item> DUST_FUR = ITEMS.registerSimpleItem("dust_fur");
    public static final DeferredItem<Item> GLASS_FANG = ITEMS.registerSimpleItem("glass_fang");
    public static final DeferredItem<Item> RUST_PLATE = ITEMS.registerSimpleItem("rust_plate");
    public static final DeferredItem<Item> GLIDE_MEMBRANE = ITEMS.registerSimpleItem("glide_membrane");
    public static final DeferredItem<Item> MAW_TOOTH = ITEMS.registerSimpleItem("maw_tooth");
    public static final DeferredItem<Item> EMBER_SHELL = ITEMS.registerSimpleItem("ember_shell");
    public static final DeferredItem<Item> BUOYANT_MEMBRANE = ITEMS.registerSimpleItem("buoyant_membrane");
    public static final DeferredItem<Item> EARTHSHINE_SCALE = ITEMS.registerSimpleItem("earthshine_scale");
    public static final DeferredItem<Item> TUBE_GLOW = ITEMS.registerSimpleItem("tube_glow");
    public static final DeferredItem<Item> DESERT_FUR = ITEMS.registerSimpleItem("desert_fur");
    public static final DeferredItem<Item> CANYON_HIDE = ITEMS.registerSimpleItem("canyon_hide");
    public static final DeferredItem<Item> STORM_FEATHER = ITEMS.registerSimpleItem("storm_feather");
    public static final DeferredItem<Item> ION_FILAMENT = ITEMS.registerSimpleItem("ion_filament");
    public static final DeferredItem<Item> BIOLUME_GEL = ITEMS.registerSimpleItem("biolume_gel");
    public static final DeferredItem<Item> HUNTER_CHITIN = ITEMS.registerSimpleItem("hunter_chitin");
    /** Mata a fome, mas cobra: ninguem sabe direito o que e. */
    public static final DeferredItem<Item> ALIEN_MEAT = ITEMS.registerSimpleItem("alien_meat", new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 400), 0.4F).build()));
    /** Tudo o que os bichos soltam, para as abas. */
    public static final List<DeferredItem<Item>> DROPS = List.of(DUST_FUR, GLASS_FANG, EARTHSHINE_SCALE, TUBE_GLOW, RUST_PLATE, GLIDE_MEMBRANE, MAW_TOOTH, DESERT_FUR, CANYON_HIDE, STORM_FEATHER,
            EMBER_SHELL, BUOYANT_MEMBRANE, ION_FILAMENT, BIOLUME_GEL, HUNTER_CHITIN, ALIEN_MEAT);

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
    /** Luzes soltas que o Corvo da Tempestade arranca, e lampadas fortes que o afastam. */
    public static final TagKey<Block> CROW_LOOT = blockTag("storm_crow_loot");
    public static final TagKey<Block> CROW_WARDS = blockTag("storm_crow_wards");
    public static final TagKey<Item> CRAB_TREATS = itemTag("ember_crab_treats");
    public static final TagKey<Item> HOPPER_LURES = itemTag("dust_hopper_lures");
    public static final TagKey<Item> STRIDER_TREATS = itemTag("rust_strider_treats");

    private ModCreatures() {}

    public static void init(IEventBus bus) {
        GenKinds.maker = dev.spacecraft.creature.gen.GenMaker::of;
        TYPES.register(bus);
        EFFECTS.register(bus);
        ITEMS.register(bus);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, ModCreatures::spoils);
        bus.addListener(ModCreatures::attributes);
        bus.addListener(ModCreatures::tabs);
        NeoForge.EVENT_BUS.addListener(CreatureSpawner::tick);
        NeoForge.EVENT_BUS.addListener(Steps::tick);
        NeoForge.EVENT_BUS.addListener(ChoirSong::note);
        NeoForge.EVENT_BUS.addListener(ChoirSong::strike);
        NeoForge.EVENT_BUS.addListener(ChoirSong::tune);
    }

    /** Os sons vem de sounds.json, registrados por ModSounds; se um faltar, o bicho fica mudo em vez de derrubar o jogo. */
    public static SoundEvent sound(String id) {
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(SpaceCraft.id("entity." + id));
        return s == null ? SoundEvents.EMPTY : s;
    }

    private static void attributes(EntityAttributeCreationEvent e) {
        GEN.values().forEach(t -> e.put(t.get(), GenCreature.attributes().build()));
        e.put(DUST_HOPPER.get(), DustHopper.attributes().build());
        e.put(TUBE_STALKER.get(), TubeStalker.attributes().build());
        e.put(SHADE_WISP.get(), ShadeWisp.attributes().build());
        e.put(RUST_STRIDER.get(), RustStrider.attributes().build());
        e.put(CANYON_RAY.get(), CanyonRay.attributes().build());
        e.put(DUNE_MAW.get(), DuneMaw.attributes().build());
        e.put(EMBER_CRAB.get(), EmberCrab.attributes().build());
        e.put(CLOUD_WHALE.get(), CloudWhale.attributes().build());
        e.put(PRESSURE_GOLEM.get(), PressureGolem.attributes().build());
        e.put(GLASS_LARK.get(), GlassLark.attributes().build());
        e.put(CRATER_GRAZER.get(), CraterGrazer.attributes().build());
        e.put(REGOLITH_MOLE.get(), RegolithMole.attributes().build());
        e.put(TIDE_MIMIC.get(), TideMimic.attributes().build());
        e.put(EARTHSHINE_MOTH.get(), EarthshineMoth.attributes().build());
        e.put(VAULT_CRAWLER.get(), VaultCrawler.attributes().build());
        e.put(ICE_SCARAB.get(), IceScarab.attributes().build());
        e.put(SAIL_CRAB.get(), SailCrab.attributes().build());
        e.put(DUST_FOX.get(), DustFox.attributes().build());
        e.put(CLIFF_GOAT.get(), CliffGoat.attributes().build());
        e.put(FROST_SHRIMP.get(), FrostShrimp.attributes().build());
        e.put(OLYMPUS_TUSKER.get(), OlympusTusker.attributes().build());
        e.put(LAKE_GHOST.get(), LakeGhost.attributes().build());
        e.put(OPAL_VIPER.get(), OpalViper.attributes().build());
        e.put(STORM_CROW.get(), StormCrow.attributes().build());
    }

    /** O que os bichos dos planetas gerados podem soltar. */
    private static final List<String> COMMON = List.of("woven_fur", "elastic_hide", "chitin_plate", "living_gravel", "bio_metal_scale", "hard_wax", "hum_crystal", "never_ice_chip", "flex_glass",
            "clear_membrane", "alien_meat", "gland_glow", "core_mote");
    private static final List<Item> SPOILS = new java.util.ArrayList<>();

    /** Registra o que as fichas dizem que os bichos soltam e ninguem registrou ainda. Roda por ultimo, para nunca repetir um item de outra parte do mod. */
    private static void spoils(net.neoforged.neoforge.registries.RegisterEvent e) {
        if (!e.getRegistryKey().equals(Registries.ITEM)) return;
        var ids = new java.util.LinkedHashSet<>(COMMON);
        for (GenKind k : GenKinds.fixed()) for (GenKind.Loot d : k.drops()) if (!d.item().contains(":")) ids.add(d.item());
        for (String id : ids) if (!BuiltInRegistries.ITEM.containsKey(SpaceCraft.id(id))) {
            Item i = new Item(new Item.Properties());
            e.register(Registries.ITEM, SpaceCraft.id(id), () -> i);
            SPOILS.add(i);
        }
    }

    private static void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            EGGS.forEach(e::accept);
            for (GenKind k : GenKinds.fixed()) e.accept(GenEgg.of(k));
        }
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            DROPS.forEach(e::accept);
            SPOILS.forEach(e::accept);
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
