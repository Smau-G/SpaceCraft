package dev.spacecraft.life.item;

import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import java.util.List;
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

/** Vela de oxigenio: enche de ar uma sala que ja esta vedada, sem gastar tanque nem energia. */
public class CandleItem extends Item {
    public CandleItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (l.isClientSide) return InteractionResultHolder.success(st);
        List<AirZone> rooms = Air.zonesAt(l, BlockPos.containing(p.getEyePosition()));
        AirZone z = rooms.stream().filter(r -> r.state() == AirZone.State.SEALED).findFirst().orElse(null);
        if (z == null) {
            p.displayClientMessage(Component.translatable("message.spacecraft.candle_no_room"), true);
            return InteractionResultHolder.fail(st);
        }
        z.pressure = Math.min(1, z.pressure + 400f / Math.max(400, z.volume()));
        st.consume(1, p);
        l.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 0.7f);
        return InteractionResultHolder.consume(st);
    }
}
