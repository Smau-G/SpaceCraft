package dev.spacecraft.rift.machine;

import com.mojang.serialization.Codec;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.WorldDef;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tudo que se registra para o incursor e os teleportadores de mundos. */
public final class Machines {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpaceCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SpaceCraft.ID);
    private static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SpaceCraft.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SpaceCraft.ID);

    /** De que mundo e o coracao. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> WORLD =
            DATA.registerComponentType("world", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredBlock<CoreBlock> INCURSOR = block("cataclysm_incursor", () -> new CoreBlock(Blueprint.INCURSOR, heavy().noOcclusion().lightLevel(s -> 7)));
    public static final DeferredBlock<CoreBlock> GATE = block("world_displacer", () -> new CoreBlock(Blueprint.GATE, heavy().lightLevel(s -> 7)));
    public static final DeferredBlock<DriveBlock> DRIVE = block("resonance_drive", () -> new DriveBlock(heavy()));
    public static final DeferredBlock<CoilBlock> COIL = block("resonance_coil", () -> new CoilBlock(heavy().noOcclusion().lightLevel(s -> 9)));
    public static final DeferredBlock<SocketBlock> SOCKET = block("heart_pedestal", () -> new SocketBlock(heavy().noOcclusion()));
    public static final DeferredBlock<SiphonBlock> SIPHON = block("world_siphon", () -> new SiphonBlock(heavy().noOcclusion()));
    public static final DeferredItem<HeartItem> HEART = ITEMS.register("world_heart", () -> new HeartItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final Supplier<BlockEntityType<CoreEntity>> CORE_ENTITY = ENTITIES.register("rift_core", () -> BlockEntityType.Builder.of(CoreEntity::new, INCURSOR.get(), GATE.get()).build(null));
    public static final Supplier<BlockEntityType<SocketBlock.Entity>> SOCKET_ENTITY = ENTITIES.register("heart_pedestal", () -> BlockEntityType.Builder.of(SocketBlock.Entity::new, SOCKET.get()).build(null));
    public static final Supplier<BlockEntityType<SiphonEntity>> SIPHON_ENTITY = ENTITIES.register("world_siphon", () -> BlockEntityType.Builder.of(SiphonEntity::new, SIPHON.get()).build(null));
    public static final Supplier<BlockEntityType<KineticBlockEntity>> DRIVE_ENTITY = ENTITIES.register("resonance_drive", () -> BlockEntityType.Builder.of(Machines::drive, DRIVE.get()).build(null));

    static {
        TABS.register("rift", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.spacecraft.rift")).icon(() -> INCURSOR.get().asItem().getDefaultInstance())
                .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());
    }

    private Machines() {}

    private static KineticBlockEntity drive(net.minecraft.core.BlockPos p, net.minecraft.world.level.block.state.BlockState s) { return new KineticBlockEntity(DRIVE_ENTITY.get(), p, s); }

    private static Properties heavy() { return Properties.of().mapColor(MapColor.COLOR_BLACK).strength(8, 1200).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK); }

    private static <T extends Block> DeferredBlock<T> block(String id, Supplier<T> make) {
        DeferredBlock<T> b = BLOCKS.register(id, make);
        ITEMS.registerSimpleBlockItem(b, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
        return b;
    }

    /** Nome do mundo na lingua do jogador, se houver; senao o da ficha. */
    public static MutableComponent worldName(String id) {
        WorldDef d = WorldDef.get(id);
        String fallback = d != null && d.json.has("name") ? d.json.getAsJsonObject("name").get("pt").getAsString() : id;
        return Component.translatableWithFallback("world.spacecraft." + id, fallback);
    }

    public static void init(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        DATA.register(bus);
        TABS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(DRIVE.get(), () -> 256);
            BlockStressValues.IMPACTS.register(SIPHON.get(), () -> 64);
        }));
    }
}
