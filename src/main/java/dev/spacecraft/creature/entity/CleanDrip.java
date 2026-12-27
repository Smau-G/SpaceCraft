package dev.spacecraft.creature.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A Flor-Balao bebe acido e pinga agua limpa: um balde por minuto, na mao ou num caldeirao embaixo dela. */
final class CleanDrip extends Habit {
    private int full;

    CleanDrip(GenCreature e) { super(e); }

    @Override
    boolean tick() {
        if (e.tickCount % 400 != 0) return false;
        // um terco de caldeirao a cada 20 s
        BlockPos.MutableBlockPos m = e.blockPosition().mutable();
        for (int i = 0; i < 24; i++, m.move(0, -1, 0)) {
            BlockState s = e.level().getBlockState(m);
            if (s.isAir()) continue;
            if (s.is(Blocks.CAULDRON)) e.level().setBlockAndUpdate(m, Blocks.WATER_CAULDRON.defaultBlockState());
            else if (s.is(Blocks.WATER_CAULDRON) && s.getValue(LayeredCauldronBlock.LEVEL) < 3) e.level().setBlockAndUpdate(m, s.cycle(LayeredCauldronBlock.LEVEL));
            break;
        }
        return false;
    }

    @Override
    void show() {
        if (e.getRandom().nextInt(14) == 0) e.level().addParticle(ParticleTypes.FALLING_WATER, e.getRandomX(0.3), e.getY() + 0.05, e.getRandomZ(0.3), 0, 0, 0);
    }

    @Override
    boolean use(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!s.is(Items.BUCKET)) return false;
        if (e.level() instanceof ServerLevel l) {
            if (e.tickCount < full) { l.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY(), e.getZ(), 4, 0.2, 0, 0.2, 0); return true; }
            full = e.tickCount + 1200;
            p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, new ItemStack(Items.WATER_BUCKET)));
            e.playSound(SoundEvents.BUCKET_FILL, 1, 1.1F);
        }
        return true;
    }
}
