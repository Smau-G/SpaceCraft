package dev.spacecraft.habitat.part;

import dev.spacecraft.habitat.HabitatContent;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rampa: uma porta de qualquer largura e altura na parede do casco, que tomba para fora ate o chao. facing aponta para fora. */
public final class RampBlock extends BaseEntityBlock {
    public enum Move implements StringRepresentable {
        CLOSED, OPENING, OPEN, CLOSING;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
        public boolean down() { return this == OPENING || this == OPEN; }
    }

    public static final com.mojang.serialization.MapCodec<RampBlock> CODEC = simpleCodec(RampBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Move> MOVE = EnumProperty.create("move", Move.class);
    /** Duracao do movimento, em ticks. */
    public static final int TIME = 50;
    /** Quanto a ponta da rampa pode descer abaixo da soleira, em blocos. */
    private static final int MAX_DROP = 4;

    public RampBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(MOVE, Move.CLOSED)); }
    @Override protected com.mojang.serialization.MapCodec<RampBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, MOVE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return s.getValue(MOVE) == Move.CLOSED ? RenderShape.MODEL : RenderShape.INVISIBLE; }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(MOVE).down() ? Shapes.empty() : Shapes.block(); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
    @Override protected VoxelShape getOcclusionShape(BlockState s, BlockGetter l, BlockPos p) { return s.getValue(MOVE) == Move.CLOSED ? Shapes.block() : Shapes.empty(); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? createTickerHelper(t, HabitatContent.RAMP_ENTITY.get(), (a, b, c, e) -> e.animate()) : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l instanceof ServerLevel sl) {
            var ship = dev.spacecraft.habitat.Habitats.of(sl.getServer()).at(sl, p);
            // voando a rampa fica travada
            if (ship != null && ship.leg.kind() != dev.spacecraft.habitat.Leg.Kind.LANDED && s.getValue(MOVE) == Move.CLOSED) {
                who.displayClientMessage(net.minecraft.network.chat.Component.translatable("spacecraft.habitat.ramp_locked"), true);
                return InteractionResult.CONSUME;
            }
            set(sl, p, !s.getValue(MOVE).down());
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    /** Todas as pecas da mesma porta: encostadas, no mesmo plano. */
    public static Set<BlockPos> panel(BlockGetter l, BlockPos start) {
        Direction f = l.getBlockState(start).getValue(FACING), side = f.getClockWise();
        Set<BlockPos> all = new LinkedHashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start.immutable());
        all.add(start.immutable());
        while (!open.isEmpty() && all.size() < 256) {
            BlockPos p = open.poll();
            for (Direction d : new Direction[] {Direction.UP, Direction.DOWN, side, side.getOpposite()}) {
                BlockPos n = p.relative(d);
                BlockState s = l.getBlockState(n);
                if (s.getBlock() instanceof RampBlock && s.getValue(FACING) == f && all.add(n)) open.add(n);
            }
        }
        return all;
    }

    public static void set(ServerLevel l, BlockPos at, boolean open) {
        Set<BlockPos> all = panel(l, at);
        boolean moved = false;
        for (BlockPos p : all) {
            BlockState s = l.getBlockState(p);
            if (s.getValue(MOVE).down() == open) continue;
            moved = true;
            l.setBlock(p, s.setValue(MOVE, open ? Move.OPENING : Move.CLOSING), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            l.scheduleTick(p, s.getBlock(), TIME);
            if (!open) steps(l, p, false);
        }
        if (moved) l.playSound(null, at, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.2F, 0.5F);
    }

    @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        Move m = s.getValue(MOVE);
        if (m == Move.OPENING) { l.setBlock(p, s.setValue(MOVE, Move.OPEN), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE); steps(l, p, true); }
        if (m == Move.CLOSING) l.setBlock(p, s.setValue(MOVE, Move.CLOSED), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        if (m == Move.OPENING || m == Move.CLOSING) if (below(l, p) == 0) l.playSound(null, p, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 0.6F);
    }

    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!moved && !now.is(this) && s.getValue(MOVE).down()) steps(l, p, false);
        super.onRemove(s, l, p, now, moved);
    }

    /** Pecas da mesma coluna embaixo desta. */
    public static int below(BlockGetter l, BlockPos p) {
        int n = 0;
        while (n < 32 && l.getBlockState(p.below(n + 1)).getBlock() instanceof RampBlock) n++;
        return n;
    }

    public static int column(BlockGetter l, BlockPos p) {
        int n = below(l, p) + 1;
        while (n < 32 && l.getBlockState(p.above(n - below(l, p))).getBlock() instanceof RampBlock) n++;
        return n;
    }

    /** Quanto a ponta desce ate achar chao, a partir da soleira. */
    public static int drop(BlockGetter l, BlockPos bottom, Direction f, int length) {
        for (int d = 1; d <= Math.min(MAX_DROP, length); d++) {
            BlockPos g = bottom.relative(f, (int) Math.floor(Math.sqrt(length * length - d * d)) + 1).below(d + 1);
            if (l.getBlockState(g).isCollisionShapeFullBlock(l, g)) return d;
        }
        return 1;
    }

    /** Degraus invisiveis de um pixel de folga sob a chapa inclinada, para subir andando. */
    private static void steps(Level l, BlockPos p, boolean put) {
        if (below(l, p) > 0) return;
        Direction f = l.getBlockState(p).getBlock() instanceof RampBlock ? l.getBlockState(p).getValue(FACING) : null;
        if (f == null) return;
        int n = column(l, p), drop = drop(l, p, f, n), reach = (int) Math.ceil(Math.sqrt(n * n - drop * drop));
        for (int k = 1; k <= reach; k++) {
            if (!put) { for (int d = 1; d <= MAX_DROP; d++) { BlockPos q = p.relative(f, k).below(d); if (l.getBlockState(q).is(HabitatContent.RAMP_STEP.get())) l.removeBlock(q, false); } continue; }
            double high = drop * (1 - (k - 0.5) / reach), y = Math.ceil(high) - 1;
            BlockPos q = p.relative(f, k).below((int) (drop - y));
            if (l.getBlockState(q).canBeReplaced()) l.setBlock(q, HabitatContent.RAMP_STEP.get().defaultBlockState().setValue(Step.HIGH, Math.clamp((int) Math.round((high - y) * 8), 1, 8)), UPDATE_CLIENTS);
        }
    }

    /** Apoio invisivel da rampa aberta. */
    public static final class Step extends Block {
        public static final IntegerProperty HIGH = IntegerProperty.create("high", 1, 8);
        public Step(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(HIGH, 8)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HIGH); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Block.box(0, 0, 0, 16, s.getValue(HIGH) * 2, 16); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    }

    public static final class Entity extends BlockEntity {
        public float turn = -1, turnO;
        public Entity(BlockPos p, BlockState s) { super(HabitatContent.RAMP_ENTITY.get(), p, s); }
        void animate() {
            float to = getBlockState().getValue(MOVE).down() ? 1 : 0;
            if (turn < 0) turn = getBlockState().getValue(MOVE) == Move.OPENING ? 0 : to;
            turnO = turn;
            turn = to > turn ? Math.min(to, turn + 1F / TIME) : Math.max(to, turn - 1F / TIME);
        }
    }
}
