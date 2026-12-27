package dev.spacecraft.rift.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Pedestal de um coracao de mundo. */
public class SocketBlock extends Block implements EntityBlock {
    public SocketBlock(Properties p) { super(p); }

    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }

    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof Entity e) || !held.is(Machines.HEART.get()) || !e.heart.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!l.isClientSide) {
            e.set(held.copyWithCount(1));
            held.consume(1, who);
            l.playSound(null, p, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 0.6F);
        }
        return ItemInteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof Entity e) || e.heart.isEmpty()) return InteractionResult.PASS;
        if (!l.isClientSide) {
            if (!who.getInventory().add(e.heart.copy())) popResource(l, p, e.heart.copy());
            e.set(ItemStack.EMPTY);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!now.is(this) && l.getBlockEntity(p) instanceof Entity e && !e.heart.isEmpty()) popResource(l, p, e.heart);
        super.onRemove(s, l, p, now, moved);
    }

    public static class Entity extends BlockEntity {
        public ItemStack heart = ItemStack.EMPTY;
        public Entity(BlockPos p, BlockState s) { super(Machines.SOCKET_ENTITY.get(), p, s); }

        void set(ItemStack s) {
            heart = s;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }

        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (!heart.isEmpty()) t.put("heart", heart.save(r)); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); heart = t.contains("heart") ? ItemStack.parseOptional(r, t.getCompound("heart")) : ItemStack.EMPTY; }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
