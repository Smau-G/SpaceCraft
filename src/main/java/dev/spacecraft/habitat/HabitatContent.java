package dev.spacecraft.habitat;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.habitat.part.ArmorBlock;
import dev.spacecraft.habitat.part.EngineBlock;
import dev.spacecraft.habitat.part.RampBlock;
import dev.spacecraft.habitat.part.SolarWingBlock;
import dev.spacecraft.habitat.part.SupportBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocos da nave habitavel. */
public final class HabitatContent {
    /** O que conta como casco; o resto so viaja se estiver fechado por dentro. */
    public static final TagKey<Block> HULL = TagKey.create(Registries.BLOCK, SpaceCraft.id("ship_hull"));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpaceCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);

    public static final DeferredBlock<Helm> HELM = BLOCKS.registerBlock("ship_helm", Helm::new,
            BlockBehaviour.Properties.of().strength(4, 8).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> 5));

    private static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().strength(5, 14).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK); }

    public static final DeferredBlock<ArmorBlock> ARMOR = BLOCKS.registerBlock("ship_armor", ArmorBlock::new, metal());
    public static final DeferredBlock<ArmorBlock> ARMOR_WHITE = BLOCKS.registerBlock("ship_armor_white", ArmorBlock::new, metal());
    public static final DeferredBlock<StairBlock> SLOPE = BLOCKS.registerBlock("ship_armor_slope", p -> new StairBlock(net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), p), metal().noOcclusion());
    public static final DeferredBlock<StairBlock> SLOPE_WHITE = BLOCKS.registerBlock("ship_armor_white_slope", p -> new StairBlock(net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), p), metal().noOcclusion());
    public static final DeferredBlock<SlabBlock> SLAB = BLOCKS.registerBlock("ship_armor_slab", SlabBlock::new, metal());
    public static final DeferredBlock<SlabBlock> SLAB_WHITE = BLOCKS.registerBlock("ship_armor_white_slab", SlabBlock::new, metal());
    public static final DeferredBlock<Block> HAZARD = BLOCKS.registerBlock("ship_hazard", Block::new, metal());
    public static final DeferredBlock<Block> RIBS = BLOCKS.registerBlock("ship_ribs", Block::new, metal());
    public static final DeferredBlock<ArmorBlock> PANEL = BLOCKS.registerBlock("ship_panel", ArmorBlock::new, metal());
    public static final DeferredBlock<Block> FLOOR = BLOCKS.registerBlock("ship_floor", Block::new, metal());
    public static final DeferredBlock<Block> LIGHTS = BLOCKS.registerBlock("ship_lights", Block::new, metal().lightLevel(s -> 9));
    public static final DeferredBlock<EngineBlock> ENGINE = BLOCKS.registerBlock("ship_engine", EngineBlock::new, metal().lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 15 : 0));
    public static final DeferredBlock<SolarWingBlock> SOLAR_WING = BLOCKS.registerBlock("ship_solar_wing", SolarWingBlock::new, metal());
    public static final DeferredBlock<SolarWingBlock> SOLAR_TRACKER = BLOCKS.registerBlock("ship_solar_tracker", SolarWingBlock::new, metal());
    public static final DeferredBlock<SupportBlock> SUPPORT = BLOCKS.registerBlock("ship_life_support", SupportBlock::new, metal().noOcclusion().lightLevel(s -> 5));
    public static final DeferredBlock<dev.spacecraft.habitat.part.DockBlock> DOCK = BLOCKS.registerBlock("ship_dock", dev.spacecraft.habitat.part.DockBlock::new, metal().noOcclusion());
    public static final DeferredBlock<RampBlock> RAMP = BLOCKS.registerBlock("ship_ramp", RampBlock::new, metal().noOcclusion());
    public static final DeferredBlock<RampBlock.Step> RAMP_STEP = BLOCKS.registerBlock("ship_ramp_step", RampBlock.Step::new, BlockBehaviour.Properties.of().replaceable().noLootTable().noOcclusion().sound(SoundType.METAL));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SpaceCraft.ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarWingBlock.Entity>> SOLAR_WING_ENTITY = ENTITIES.register("ship_solar_wing", () -> BlockEntityType.Builder.of(SolarWingBlock.Entity::new, SOLAR_WING.get(), SOLAR_TRACKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RampBlock.Entity>> RAMP_ENTITY = ENTITIES.register("ship_ramp", () -> BlockEntityType.Builder.of(RampBlock.Entity::new, RAMP.get()).build(null));

    /** Chapa no meio da linha de montagem. */
    private static final net.neoforged.neoforge.registries.DeferredItem<?> INCOMPLETE = ITEMS.registerSimpleItem("incomplete_ship_armor", new net.minecraft.world.item.Item.Properties());
    private static final DeferredRegister<net.minecraft.world.item.CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SpaceCraft.ID);

    static void register(IEventBus bus) {
        TABS.register("habitat", () -> net.minecraft.world.item.CreativeModeTab.builder().title(net.minecraft.network.chat.Component.translatable("itemGroup.spacecraft.habitat"))
                .icon(() -> new net.minecraft.world.item.ItemStack(HELM.get())).displayItems((x, out) -> { for (var i : ITEMS.getEntries()) if (i != INCOMPLETE) out.accept(i.get()); }).build());
        TABS.register(bus);
        for (DeferredBlock<?> b : java.util.List.of(HELM, ARMOR, ARMOR_WHITE, SLOPE, SLOPE_WHITE, SLAB, SLAB_WHITE, HAZARD, RIBS, LIGHTS, ENGINE, SOLAR_WING, SOLAR_TRACKER, SUPPORT, DOCK, RAMP, PANEL, FLOOR)) ITEMS.registerSimpleBlockItem(b);
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e) ->
                e.registerBlock(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, (l, p, s, be, side) -> l instanceof ServerLevel sl ? SupportBlock.battery(sl, p) : null, SUPPORT.get()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    /** Painel de comando. Quem o coloca fica olhando para a frente da nave. */
    public static final class Helm extends HorizontalDirectionalBlock {
        public static final com.mojang.serialization.MapCodec<Helm> CODEC = simpleCodec(Helm::new);
        public Helm(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH)); }
        @Override protected com.mojang.serialization.MapCodec<Helm> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            if (l instanceof ServerLevel sl && who instanceof ServerPlayer sp) Habitats.use(sl, p, s.getValue(FACING), sp);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    static String id(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(); }
}
