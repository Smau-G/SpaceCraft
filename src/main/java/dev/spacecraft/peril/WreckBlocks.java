package dev.spacecraft.peril;

import dev.spacecraft.SpaceCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocos das naves perdidas. */
public final class WreckBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpaceCraft.ID);
    private static final List<Supplier<? extends Block>> ALL = new ArrayList<>();

    public static final DeferredBlock<Block> PLATING = add("wreck_plating", () -> new Block(metal()));
    /** A mesma chapa, queimada e furada. */
    public static final DeferredBlock<Block> SCORCHED = add("scorched_wreck_plating", () -> new Block(metal().mapColor(MapColor.COLOR_BLACK)));
    public static final DeferredBlock<Block> STRIPED = add("striped_wreck_plating", () -> new Block(metal().mapColor(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<Block> PANEL = add("wreck_panel", () -> new Block(metal().mapColor(MapColor.TERRACOTTA_WHITE)));
    public static final DeferredBlock<Block> DECK = add("wreck_deck", () -> new Block(metal().mapColor(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<RotatedPillarBlock> GIRDER = add("wreck_girder", () -> new RotatedPillarBlock(metal()));
    public static final DeferredBlock<Facing> VENT = add("wreck_vent", () -> new Facing(metal()));
    public static final DeferredBlock<Facing> CONSOLE = add("dead_console", () -> new Facing(metal().lightLevel(s -> 3)));
    public static final DeferredBlock<Lamp> LAMP = add("failing_lamp", () -> new Lamp(metal().lightLevel(s -> s.getValue(Lamp.LIT) ? 11 : 0).randomTicks()));
    public static final DeferredBlock<BarrelBlock> LOCKER = add("wreck_locker", () -> new BarrelBlock(metal()));

    /** Casco morto: o que o macarico dos saqueadores corta. Armarios ficam. */
    static boolean hull(BlockState s) { return s.is(PLATING) || s.is(SCORCHED) || s.is(STRIPED) || s.is(PANEL) || s.is(DECK) || s.is(VENT) || s.is(GIRDER) || s.is(CONSOLE); }

    private WreckBlocks() {}

    private static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK); }

    private static <T extends Block> DeferredBlock<T> add(String id, Supplier<T> s) {
        DeferredBlock<T> b = BLOCKS.register(id, s);
        Peril.ITEMS.registerSimpleBlockItem(b);
        ALL.add(b);
        return b;
    }

    static void init(IEventBus bus) {
        BLOCKS.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> e.modify(BlockEntityType.BARREL, LOCKER.get()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ALL.forEach(b -> e.accept(b.get())); });
    }

    public static class Facing extends DirectionalBlock {
        public static final com.mojang.serialization.MapCodec<Facing> CODEC = simpleCodec(Facing::new);
        public Facing(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
        @Override protected com.mojang.serialization.MapCodec<? extends DirectionalBlock> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getNearestLookingDirection().getOpposite()); }
        @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    }

    /** Lampada no fim da vida: apaga sozinha por uns segundos e volta. E quando ela apaga que alguma coisa se mexe. */
    public static final class Lamp extends Block {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        public Lamp(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(LIT, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) { if (!old.is(this)) l.scheduleTick(p, this, 60 + l.random.nextInt(300)); }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (!l.getBlockTicks().hasScheduledTick(p, this)) l.scheduleTick(p, this, 20); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            boolean on = !s.getValue(LIT);
            l.setBlock(p, s.setValue(LIT, on), 2);
            // piscadas curtas em sequencia, depois um descanso longo
            l.scheduleTick(p, this, on ? r.nextInt(3) == 0 ? 160 + r.nextInt(500) : 3 + r.nextInt(6) : r.nextInt(5) == 0 ? 50 + r.nextInt(60) : 2 + r.nextInt(4));
        }
    }
}
