package dev.spacecraft.life.item;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Tapa o furo mais perto com uma chapa de casco, a ate 6 blocos, sem precisar mirar. */
public class SealPatchItem extends Item {
    public SealPatchItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (l.isClientSide) return InteractionResultHolder.success(st);
        AirZone z = Air.leakNear(l, p.blockPosition(), 6);
        BlockPos hole = z == null ? null : z.leak();
        if (hole == null || !l.getBlockState(hole).canBeReplaced() || !p.mayInteract(l, hole)
                || !l.isUnobstructed(LifeContent.HULL.get().defaultBlockState(), hole, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
            p.displayClientMessage(Component.translatable("message.spacecraft.patch_no_leak"), true);
            return InteractionResultHolder.fail(st);
        }
        l.setBlockAndUpdate(hole, LifeContent.HULL.get().defaultBlockState());
        l.playSound(null, hole, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        st.consume(1, p);
        return InteractionResultHolder.consume(st);
    }
}
