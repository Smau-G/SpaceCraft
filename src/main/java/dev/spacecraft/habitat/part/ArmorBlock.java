package dev.spacecraft.habitat.part;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Chapa de casco. O desenho ocupa 4 x 4 blocos e cada um mostra a parte do lugar onde foi posto, entao uma parede nao se repete a cada bloco. */
public final class ArmorBlock extends Block {
    public static final IntegerProperty PX = IntegerProperty.create("px", 0, 3), PY = IntegerProperty.create("py", 0, 3), PZ = IntegerProperty.create("pz", 0, 3);

    public ArmorBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(PX, 0).setValue(PY, 0).setValue(PZ, 0)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PX, PY, PZ); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return at(c.getClickedPos()); }

    public BlockState at(BlockPos p) { return defaultBlockState().setValue(PX, p.getX() & 3).setValue(PY, p.getY() & 3).setValue(PZ, p.getZ() & 3); }
}
