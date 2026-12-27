package dev.spacecraft.life.probe;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.spacecraft.life.LifeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Analisador Planetario: gira a antena, le o mundo e escreve o relatorio no papel que recebeu. Sem tela. */
public class ScannerBlock extends HorizontalKineticBlock implements IBE<ScannerEntity> {
    public ScannerBlock(Properties p) { super(p); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction d = getPreferredHorizontalFacing(c);
        return d == null || c.getPlayer() != null && c.getPlayer().isShiftKeyDown() ? super.getStateForPlacement(c) : defaultBlockState().setValue(HORIZONTAL_FACING, d.getOpposite());
    }

    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction face) { return face == s.getValue(HORIZONTAL_FACING).getOpposite(); }
    @Override public Axis getRotationAxis(BlockState s) { return s.getValue(HORIZONTAL_FACING).getAxis(); }

    @Override protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) {
        if (AllItems.WRENCH.isIn(st)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!(l.getBlockEntity(p) instanceof ScannerEntity e) || !e.items.isItemValid(ScannerEntity.PAPER, st)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!l.isClientSide) {
            ItemStack rest = e.items.insertItem(ScannerEntity.PAPER, st.copy(), false);
            if (rest.getCount() < st.getCount()) l.playSound(null, p, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.7f, 1);
            st.consume(st.getCount() - rest.getCount(), who);
        }
        return ItemInteractionResult.sidedSuccess(l.isClientSide);
    }

    /** Mao vazia: tira o relatorio pronto; sem relatorio, devolve o papel. */
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof ScannerEntity e)) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        for (int i : new int[]{ScannerEntity.REPORT, ScannerEntity.PAPER}) {
            ItemStack st = e.items.getStackInSlot(i);
            if (st.isEmpty()) continue;
            e.items.setStackInSlot(i, ItemStack.EMPTY);
            who.getInventory().placeItemBackInInventory(st);
            l.playSound(null, p, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3f, 1.4f);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!now.is(this) && l.getBlockEntity(p) instanceof ScannerEntity e) for (int i = 0; i < 2; i++) popResource(l, p, e.items.getStackInSlot(i));
        super.onRemove(s, l, p, now, moved);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) { return getBlockEntityOptional(l, p).map(e -> (int) (e.work * 15)).orElse(0); }
    @Override public Class<ScannerEntity> getBlockEntityClass() { return ScannerEntity.class; }
    @Override public BlockEntityType<? extends ScannerEntity> getBlockEntityType() { return LifeContent.SCANNER_ENTITY.get(); }
}
