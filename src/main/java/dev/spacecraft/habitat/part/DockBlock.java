package dev.spacecraft.habitat.part;

import dev.spacecraft.habitat.Docking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Escotilha de acoplagem: o anel fica para fora do casco. Clique para atravessar, agachado para prender ou soltar. */
public final class DockBlock extends HorizontalDirectionalBlock {
    public static final com.mojang.serialization.MapCodec<DockBlock> CODEC = simpleCodec(DockBlock::new);
    public DockBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected com.mojang.serialization.MapCodec<DockBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    /** Quem coloca por dentro da nave, olhando para fora, ja deixa o anel do lado certo. */
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l instanceof ServerLevel sl && who instanceof ServerPlayer sp) Docking.use(sl, p, sp);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
