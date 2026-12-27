package dev.spacecraft.life.kinetic;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.Links;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import com.simibubi.create.AllShapes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Dinamo e motor: a ponte entre a rotacao do Create e a energia das nossas maquinas. O eixo sai pela frente. */
public class RotorBlock extends DirectionalKineticBlock implements IBE<KineticBlockEntity> {
    /** true gira gastando energia; false gera energia girando. */
    public final boolean motor;

    public RotorBlock(boolean motor, Properties p) { super(p); this.motor = motor; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction d = getPreferredFacing(c);
        if (d == null || c.getPlayer() != null && c.getPlayer().isShiftKeyDown()) return super.getStateForPlacement(c);
        return defaultBlockState().setValue(FACING, d);
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return motor ? AllShapes.MOTOR_BLOCK.get(s.getValue(FACING)) : super.getShape(s, g, p, c); }

    @Override public void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) {
        super.onPlace(s, l, p, old, moved);
        if (!old.is(this)) Links.bump(l);
    }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        super.onRemove(s, l, p, now, moved);
        if (!now.is(this)) Links.bump(l);
    }

    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction face) { return face == s.getValue(FACING); }
    @Override public Axis getRotationAxis(BlockState s) { return s.getValue(FACING).getAxis(); }
    @Override public Class<KineticBlockEntity> getBlockEntityClass() { return KineticBlockEntity.class; }
    @Override public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return motor ? LifeContent.MOTOR_ENTITY.get() : LifeContent.DYNAMO_ENTITY.get();
    }
}
