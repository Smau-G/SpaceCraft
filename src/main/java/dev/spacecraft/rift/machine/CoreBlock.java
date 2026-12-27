package dev.spacecraft.rift.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Nucleo do incursor ou de um teleportador de mundos. */
public class CoreBlock extends Block implements EntityBlock {
    public final Blueprint plan;
    public CoreBlock(Blueprint plan, Properties p) { super(p); this.plan = plan; }

    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CoreEntity(p, s); }

    @SuppressWarnings("unchecked")
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return t == Machines.CORE_ENTITY.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<CoreEntity>) (w, p, st, e) -> e.tick() : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l.getBlockEntity(p) instanceof CoreEntity e) e.use(who);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
