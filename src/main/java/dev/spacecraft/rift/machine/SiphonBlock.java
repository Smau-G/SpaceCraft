package dev.spacecraft.rift.machine;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Tira o coracao do mundo em que esta. Leva um dia inteiro, com o eixo entrando por cima. */
public class SiphonBlock extends KineticBlock implements IBE<SiphonEntity> {
    public SiphonBlock(Properties p) { super(p); }
    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction face) { return face == Direction.UP; }
    @Override public Direction.Axis getRotationAxis(BlockState s) { return Direction.Axis.Y; }
    @Override public Class<SiphonEntity> getBlockEntityClass() { return SiphonEntity.class; }
    @Override public BlockEntityType<? extends SiphonEntity> getBlockEntityType() { return Machines.SIPHON_ENTITY.get(); }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        return onBlockEntityUse(l, p, e -> e.take(who));
    }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) { IBE.onRemove(s, l, p, now); }
}
