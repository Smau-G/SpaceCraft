package dev.spacecraft.life.probe;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.mojang.serialization.MapCodec;
import dev.spacecraft.life.LifeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mostrador de ponteiro, primo do velocimetro do Create. Nao gasta nada; comparador le o ponteiro. */
public class DialBlock extends HorizontalDirectionalBlock implements IBE<DialEntity>, IWrenchable {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 2, 15), Block.box(2, 2, 2, 14, 14, 14));
    public final Dial dial;

    public DialBlock(Dial dial, Properties p) { super(p); this.dial = dial; }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new DialBlock(dial, p)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) { return getBlockEntityOptional(l, p).map(e -> Math.round(e.target * 15)).orElse(0); }
    @Override public Class<DialEntity> getBlockEntityClass() { return DialEntity.class; }
    @Override public BlockEntityType<? extends DialEntity> getBlockEntityType() { return LifeContent.DIAL_ENTITY.get(); }
}
