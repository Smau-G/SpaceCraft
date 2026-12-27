package dev.spacecraft.habitat.part;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Motor: sopra para onde a boca aponta. Virado para tras empurra a nave; virado para baixo levanta e freia. */
public final class EngineBlock extends DirectionalBlock {
    public static final com.mojang.serialization.MapCodec<EngineBlock> CODEC = simpleCodec(EngineBlock::new);
    public EngineBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.SOUTH).setValue(BlockStateProperties.LIT, false)); }
    @Override protected com.mojang.serialization.MapCodec<EngineBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, BlockStateProperties.LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getNearestLookingDirection().getOpposite()); }
}
