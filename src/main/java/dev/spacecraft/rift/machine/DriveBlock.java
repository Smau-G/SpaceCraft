package dev.spacecraft.rift.machine;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Por onde a rotacao entra nas estruturas gigantes. O eixo encaixa na face da frente. */
public class DriveBlock extends DirectionalKineticBlock implements IBE<KineticBlockEntity> {
    public DriveBlock(Properties p) { super(p); }
    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction face) { return face == s.getValue(FACING); }
    @Override public Direction.Axis getRotationAxis(BlockState s) { return s.getValue(FACING).getAxis(); }
    @Override public Class<KineticBlockEntity> getBlockEntityClass() { return KineticBlockEntity.class; }
    @Override public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() { return Machines.DRIVE_ENTITY.get(); }
}
