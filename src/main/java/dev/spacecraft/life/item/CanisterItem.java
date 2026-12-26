package dev.spacecraft.life.item;

import dev.spacecraft.life.suit.Suit;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Cilindro reserva: mais 5 minutos de ar no traje. */
public class CanisterItem extends Item {
    public static final int AIR = 600;

    public CanisterItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        Suit s = Suit.of(p);
        if (s == null || s.oxygen() >= s.maxOxygen()) return InteractionResultHolder.fail(st);
        if (!l.isClientSide) {
            s.addOxygen(AIR);
            st.consume(1, p);
            l.playSound(null, p.blockPosition(), dev.spacecraft.life.Sfx.of("suit.refill"), SoundSource.PLAYERS, 0.7f, 1);
        }
        p.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
}
