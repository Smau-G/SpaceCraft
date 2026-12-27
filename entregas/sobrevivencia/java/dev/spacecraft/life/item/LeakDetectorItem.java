package dev.spacecraft.life.item;

import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Mostra o furo com uma coluna de faiscas e diz a distancia. */
public class LeakDetectorItem extends Item {
    public LeakDetectorItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        p.getCooldowns().addCooldown(this, 20);
        if (!(l instanceof ServerLevel s)) return InteractionResultHolder.success(st);
        AirZone z = Air.leakNear(l, p.blockPosition(), 64);
        if (z == null) {
            p.displayClientMessage(Component.translatable("message.spacecraft.no_leak"), true);
            return InteractionResultHolder.consume(st);
        }
        BlockPos b = z.leak();
        for (int i = 0; i < 40; i++) s.sendParticles((ServerPlayer) p, ParticleTypes.END_ROD, true, b.getX() + 0.5, b.getY() + 0.5 + i * 0.1, b.getZ() + 0.5, 1, 0.05, 0, 0.05, 0);
        p.displayClientMessage(Component.translatable("message.spacecraft.leak_at", b.getX(), b.getY(), b.getZ(), Math.round(Math.sqrt(b.distSqr(p.blockPosition())))), true);
        l.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6f, 1.8f);
        return InteractionResultHolder.consume(st);
    }
}
