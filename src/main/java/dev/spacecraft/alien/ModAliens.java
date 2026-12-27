package dev.spacecraft.alien;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Sarn;
import dev.spacecraft.alien.entity.Ixel;
import dev.spacecraft.alien.entity.Hurr;
import dev.spacecraft.alien.entity.Drenn;
import dev.spacecraft.alien.entity.Bolm;
import dev.spacecraft.alien.entity.Mothership;
import dev.spacecraft.alien.entity.Numi;
import dev.spacecraft.alien.entity.Okrun;
import dev.spacecraft.alien.entity.Pauru;
import dev.spacecraft.alien.entity.Tarv;
import dev.spacecraft.alien.entity.TarvPod;
import dev.spacecraft.alien.entity.Tchip;
import dev.spacecraft.alien.entity.ToneBolt;
import dev.spacecraft.alien.invasion.InvasionConfig;
import dev.spacecraft.alien.invasion.Invasions;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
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

/** Povos alienigenas e a invasao Tarv. Para ligar no mod: ModAliens.init(bus). */
public final class ModAliens {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, SpaceCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);

    public static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Alien>>> ALIENS = new LinkedHashMap<>();
    public static final List<DeferredItem<? extends Item>> EGGS = new ArrayList<>();

    /** Blocos que os Tarv nunca quebram, alem de tudo que guarda coisas. */
    public static final TagKey<Block> TARV_SPARE = TagKey.create(Registries.BLOCK, SpaceCraft.id("tarv_spare"));
    /** Blocos que fazem barulho de radio, do mais fraco ao mais forte. */
    public static final TagKey<Block> RADIO_LOW = TagKey.create(Registries.BLOCK, SpaceCraft.id("radio_noise_low"));
    public static final TagKey<Block> RADIO_HIGH = TagKey.create(Registries.BLOCK, SpaceCraft.id("radio_noise_high"));
    /** Quem nao precisa de ar nem sofre com o frio do vacuo. */
    public static final TagKey<EntityType<?>> TARV = TagKey.create(Registries.ENTITY_TYPE, SpaceCraft.id("tarv"));

    static {
        tarv(new Kind("tarv_scout", "tarv", 0.9F, 1.3F, 22, 4, 2, 0.36, 0.1), 0x422547, 0x6FB096);
        tarv(new Kind("tarv_soldier", "tarv", 0.8F, 2.5F, 36, 7, 6, 0.27, 0.3), 0x2F5C50, 0xC88A4A);
        tarv(new Kind("tarv_shieldbearer", "tarv", 1.2F, 2.3F, 60, 8, 10, 0.23, 0.8), 0x4C8C78, 0xFFC24C);
        tarv(new Kind("tarv_breaker", "tarv", 1.9F, 3.0F, 140, 16, 12, 0.21, 1.0), 0x1C3B38, 0xE88A24);
        tarv(new Kind("tarv_commander", "tarv", 0.9F, 3.1F, 180, 11, 8, 0.25, 0.9), 0xB95A66, 0xFBE0AC);
        numi(new Kind("numi_trader", "numi", 0.9F, 1.7F, 30, 2, 0, 0.21, 0.2), 0xAE5239, 0xEBBE54);
        numi(new Kind("numi_porter", "numi", 1.7F, 3.0F, 90, 8, 2, 0.19, 0.9), 0x5F758A, 0xCC9430);
        numi(new Kind("numi_guide", "numi", 0.8F, 2.1F, 30, 3, 0, 0.23, 0.2), 0x435894, 0xEADBB6);
        numi(new Kind("numi_cook", "numi", 1.1F, 1.7F, 40, 3, 0, 0.19, 0.4), 0x56A07C, 0xFFD466);
        folk(new Kind("tchip_scavenger", "tchip", 0.7F, 1.15F, 18, 2, 0, 0.27, 0), 0xCF9C58, 0xE07628, Tchip::new);
        folk(new Kind("tchip_mechanic", "tchip", 0.7F, 1.15F, 22, 3, 2, 0.25, 0), 0x2A7A8A, 0xF5A24A, Tchip::new);
        folk(new Kind("tchip_thief", "tchip", 0.6F, 1.15F, 16, 2, 0, 0.33, 0), 0x4C5562, 0xE07628, Tchip::new);
        folk(new Kind("tchip_boss", "tchip", 1.0F, 1.6F, 60, 6, 8, 0.23, 0.6), 0xE07628, 0xE8C23C, Tchip::new);
        folk(new Kind("pauru_sprout", "pauru", 0.6F, 0.95F, 12, 1, 0, 0.23, 0), 0xDFCDB0, 0x84344A, Pauru::new);
        folk(new Kind("pauru_healer", "pauru", 0.8F, 2.1F, 34, 3, 0, 0.21, 0.2), 0x84344A, 0x7CDCB4, Pauru::new);
        folk(new Kind("pauru_walker", "pauru", 1.5F, 2.3F, 90, 9, 4, 0.18, 0.9), 0x938A48, 0x84344A, Pauru::new);
        folk(new Kind("pauru_rootmother", "pauru", 2.2F, 4.4F, 260, 10, 8, 0, 1), 0x542338, 0xD8FFE4, Pauru::new);
        okrun(new Kind("okrun_spark", "okrun", 0.7F, 0.95F, 18, 5, 4, 0.26, 0), 0x383540, 0xFFA83C);
        okrun(new Kind("okrun_smith", "okrun", 1.1F, 2.2F, 80, 11, 12, 0.19, 0.8), 0x504C58, 0xE8641A);
        okrun(new Kind("okrun_guardian", "okrun", 1.3F, 2.7F, 110, 12, 14, 0.19, 1), 0x26232C, 0xC8A478);
        okrun(new Kind("okrun_colossus", "okrun", 2.8F, 5.2F, 420, 22, 16, 0.17, 1), 0x17151B, 0xFFE89A);
        foe(new Kind("drenn_rider", "drenn", 0.8F, 1.75F, 32, 7, 4, 0.27, 0.2), 0x5A6E86, 0xC8553A, Drenn::new);
        foe(new Kind("drenn_harpooner", "drenn", 0.8F, 1.75F, 34, 6, 5, 0.24, 0.3), 0x44546A, 0xD8C49A, Drenn::new);
        foe(new Kind("drenn_tamer", "drenn", 0.8F, 1.75F, 46, 5, 5, 0.23, 0.3), 0x7A3E30, 0xE4C064, Drenn::new);
        folk(new Kind("drenn_hurr", "drenn", 1.5F, 1.8F, 80, 9, 4, 0.24, 0.8), 0xB8A888, 0x5A4634, Hurr::new);
        foe(new Kind("ixel_swarm", "ixel", 0.8F, 0.45F, 6, 2, 0, 0.30, 0), 0x3A2C4E, 0xB8F05A, Ixel::new);
        foe(new Kind("ixel_walker", "ixel", 0.8F, 1.9F, 34, 6, 2, 0.24, 0.3), 0x2E2440, 0xB8F05A, Ixel::new);
        foe(new Kind("ixel_claw", "ixel", 1.5F, 1.5F, 80, 11, 6, 0.22, 0.8), 0x4A3560, 0xE8FF90, Ixel::new);
        foe(new Kind("ixel_tower", "ixel", 1.5F, 3.9F, 160, 12, 6, 0.10, 1), 0x241C34, 0xE8FF90, Ixel::new);
        folk(new Kind("bolm_diver", "bolm", 0.8F, 1.35F, 34, 4, 4, 0.19, 0.4), 0x9A6E3C, 0x7CE0D8, Bolm::new);
        folk(new Kind("bolm_glassmaker", "bolm", 0.8F, 1.35F, 30, 3, 2, 0.18, 0.4), 0xE8A0A8, 0xBDF4EC, Bolm::new);
        folk(new Kind("bolm_engineer", "bolm", 1.3F, 1.9F, 90, 10, 10, 0.17, 0.9), 0x7C5428, 0x4CB8B0, Bolm::new);
        folk(new Kind("bolm_fry", "bolm", 0.65F, 0.7F, 10, 1, 0, 0.24, 0), 0xBDF4EC, 0xF0A0B0, Bolm::new);
        folk(new Kind("sarn_apprentice", "sarn", 0.7F, 1.95F, 60, 6, 6, 0.33, 0.3), 0x5C6A78, 0xD0E4EC, Sarn::new);
        folk(new Kind("sarn_hunter", "sarn", 0.8F, 2.35F, 110, 10, 10, 0.32, 0.6), 0x2C3440, 0xD0E4EC, Sarn::new);
        folk(new Kind("sarn_tracker", "sarn", 0.8F, 2.0F, 80, 8, 6, 0.34, 0.3), 0x3E4A44, 0xE0B870, Sarn::new);
        folk(new Kind("sarn_elder", "sarn", 0.9F, 2.7F, 220, 14, 14, 0.30, 0.9), 0xE4E8EA, 0xB08A48, Sarn::new);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<ToneBolt>> TONE_BOLT = TYPES.register("tone_bolt", () ->
            EntityType.Builder.<ToneBolt>of(ToneBolt::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).noSave().build("spacecraft:tone_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<TarvPod>> TARV_POD = TYPES.register("tarv_pod", () ->
            EntityType.Builder.<TarvPod>of(TarvPod::new, MobCategory.MISC).sized(2.6F, 3.4F).fireImmune().clientTrackingRange(16).updateInterval(1).build("spacecraft:tarv_pod"));

    public static final DeferredHolder<EntityType<?>, EntityType<Mothership>> MOTHERSHIP = TYPES.register("tarv_mothership", () ->
            EntityType.Builder.<Mothership>of(Mothership::new, MobCategory.MISC).sized(30, 8).fireImmune().noSave().noSummon().clientTrackingRange(32).updateInterval(1).build("spacecraft:tarv_mothership"));

    private ModAliens() {}

    public static void init(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(ModAliens::attributes);
        bus.addListener(ModAliens::tabs);
        InvasionConfig.init();
        NeoForge.EVENT_BUS.register(Hearing.class);
        NeoForge.EVENT_BUS.register(Invasions.class);
        NeoForge.EVENT_BUS.addListener(AlienSpawner::tick);
    }

    public static EntityType<Alien> type(String id) { return ALIENS.get(id).get(); }

    private static void tarv(Kind k, int back, int spots) { add(k, Tarv::new, MobCategory.MONSTER, back, spots); }
    private static void folk(Kind k, int back, int spots, EntityType.EntityFactory<? extends Alien> f) { add(k, f, MobCategory.CREATURE, back, spots); }
    private static void foe(Kind k, int back, int spots, EntityType.EntityFactory<? extends Alien> f) { add(k, f, MobCategory.MONSTER, back, spots); }
    private static void okrun(Kind k, int back, int spots) { add(k, Okrun::new, MobCategory.MONSTER, back, spots); }
    private static void numi(Kind k, int back, int spots) { add(k, Numi::new, MobCategory.CREATURE, back, spots); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Kind k, EntityType.EntityFactory<? extends Alien> f, MobCategory cat, int back, int spots) {
        KINDS.put(k.id(), k);
        DeferredHolder<EntityType<?>, EntityType<Alien>> h = TYPES.register(k.id(), () -> EntityType.Builder.<Alien>of((EntityType.EntityFactory) f, cat)
                .sized(k.width(), k.height()).eyeHeight(k.height() * 0.85F).clientTrackingRange(10).updateInterval(2).build(SpaceCraft.ID + ":" + k.id()));
        ALIENS.put(k.id(), h);
        EGGS.add(ITEMS.registerItem(k.id() + "_spawn_egg", p -> new DeferredSpawnEggItem(h, back, spots, p)));
    }

    private static void attributes(EntityAttributeCreationEvent e) { ALIENS.forEach((id, h) -> e.put(h.get(), Alien.attributes(KINDS.get(id)).build())); }

    private static void tabs(BuildCreativeModeTabContentsEvent e) { if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.forEach(e::accept); }
}
