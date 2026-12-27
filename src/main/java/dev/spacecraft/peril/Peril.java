package dev.spacecraft.peril;

import com.mojang.brigadier.Command;
import dev.spacecraft.SpaceCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Perigos do espaco aberto: piratas, naves perdidas e monstros. Para ligar no mod: Peril.init(bus). */
public final class Peril {
    /** So nas cenas automaticas: os perigos aceitam piloto no criativo. */
    static final boolean TESTING = System.getProperty("spacecraft.cena", "").startsWith("perigos");

    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, SpaceCraft.ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);
    public static final List<DeferredItem<? extends Item>> EGGS = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<HullRipper>> HULL_RIPPER = type("hull_ripper", HullRipper::new, MobCategory.MONSTER, 0x272637, 0xF0842A,
            b -> b.sized(2.0F, 1.5F).eyeHeight(0.8F).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<StarEater>> STAR_EATER = type("star_eater", StarEater::new, MobCategory.MONSTER, 0x0D0E18, 0x7FB6E0,
            b -> b.sized(3.6F, 3.2F).eyeHeight(1.6F).clientTrackingRange(20).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WreckStowaway>> WRECK_STOWAWAY = type("wreck_stowaway", WreckStowaway::new, MobCategory.MONSTER, 0xDAD1C1, 0x84304A,
            b -> b.sized(0.8F, 1.7F).eyeHeight(1.4F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Raider>> RAIDER = type("raider", Raider::new, MobCategory.MONSTER, 0x453D42, 0xF08A2E,
            b -> b.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Raider>> RAIDER_CAPTAIN = type("raider_captain", Raider::new, MobCategory.MONSTER, 0x8E2A1C, 0xE0A83A,
            b -> b.sized(0.7F, 2.0F).eyeHeight(1.65F).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<RaiderSkiff>> RAIDER_SKIFF = type("raider_skiff", RaiderSkiff::new, MobCategory.MONSTER, 0x53545F, 0xB8482C,
            b -> b.sized(3.6F, 2.2F).eyeHeight(1.1F).clientTrackingRange(20).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Castaway>> CASTAWAY = type("castaway", Castaway::new, MobCategory.CREATURE, 0xDCD7CA, 0xF08A2E,
            b -> b.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Bolt>> BOLT = TYPES.register("raider_bolt", () -> EntityType.Builder.<Bolt>of(Bolt::new, MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(12).updateInterval(20).fireImmune().build("spacecraft:raider_bolt"));

    public static final DeferredItem<Item> RIPPER_HOOK = ITEMS.registerSimpleItem("ripper_hook", new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    public static final DeferredItem<Item> STARLESS_HIDE = ITEMS.registerSimpleItem("starless_hide", new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant());
    public static final DeferredItem<MotionTracker> MOTION_TRACKER = ITEMS.registerItem("motion_tracker", MotionTracker::new, new Item.Properties().stacksTo(1));

    /** Ar que o naufrago aceita. */
    public static final TagKey<Item> AIR_GIFTS = TagKey.create(Registries.ITEM, SpaceCraft.id("castaway_air"));

    private Peril() {}

    public static void init(IEventBus bus) {
        WreckBlocks.init(bus);
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(HULL_RIPPER.get(), HullRipper.attributes().build());
            e.put(STAR_EATER.get(), StarEater.attributes().build());
            e.put(WRECK_STOWAWAY.get(), WreckStowaway.attributes().build());
            e.put(RAIDER.get(), Raider.attributes(false).build());
            e.put(RAIDER_CAPTAIN.get(), Raider.attributes(true).build());
            e.put(RAIDER_SKIFF.get(), RaiderSkiff.attributes().build());
            e.put(CASTAWAY.get(), Castaway.attributes().build());
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.forEach(e::accept);
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(MOTION_TRACKER);
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) { e.accept(RIPPER_HOOK); e.accept(STARLESS_HIDE); }
        });
        NeoForge.EVENT_BUS.addListener(Encounters::tick);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> {
            Command<net.minecraft.commands.CommandSourceStack> pay = c -> {
                var p = c.getSource().getPlayerOrException();
                int n = 0;
                var near = p.serverLevel().getEntitiesOfClass(RaiderSkiff.class, p.getBoundingBox().inflate(80));
                for (RaiderSkiff s : near) if (n == 0) n = s.takeTribute(p);
                if (n > 0) near.forEach(RaiderSkiff::settle);
                if (n == 0) c.getSource().sendFailure(Component.translatable("spacecraft.raider.nobody"));
                return n;
            };
            e.getDispatcher().register(Commands.literal("gralha").then(Commands.literal("pagar").executes(pay)));
            e.getDispatcher().register(Commands.literal("perigo").requires(s -> s.hasPermission(2))
                    .then(Commands.argument("tipo", com.mojang.brigadier.arguments.StringArgumentType.word())
                            .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Encounters.names(), b))
                            .executes(c -> Encounters.start(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "tipo")) ? 1 : 0)));
        });
    }

    /** Som pelo id de sounds.json; se faltar, silencio. */
    static SoundEvent sound(String id) {
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(SpaceCraft.id(id));
        return s == null ? SoundEvents.EMPTY : s;
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, MobCategory cat, int back, int spots, UnaryOperator<EntityType.Builder<T>> b) {
        DeferredHolder<EntityType<?>, EntityType<T>> h = TYPES.register(id, () -> b.apply(EntityType.Builder.of(f, cat)).build(SpaceCraft.ID + ":" + id));
        EGGS.add(ITEMS.registerItem(id + "_spawn_egg", p -> new DeferredSpawnEggItem(h, back, spots, p)));
        return h;
    }
}
