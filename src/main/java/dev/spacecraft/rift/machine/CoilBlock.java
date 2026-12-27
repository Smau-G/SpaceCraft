package dev.spacecraft.rift.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Bobina. A do altar responde pelo nucleo, que flutua fora do alcance da mao. */
public class CoilBlock extends Block {
    public CoilBlock(Properties p) { super(p); }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (!(l.getBlockEntity(p.above(Blueprint.ALTAR)) instanceof CoreEntity e) || e.plan() != Blueprint.INCURSOR) return InteractionResult.PASS;
        e.use(who);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
