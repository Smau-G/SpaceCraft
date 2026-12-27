package dev.spacecraft.fuel;

import com.simibubi.create.AllSoundEvents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Bate no chao e escuta: diz se ha petroleo ali ou para que lado ele esta. */
public class SeismographItem extends Item {
    public SeismographItem(Properties p) { super(p); }

    @Override public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() == null) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        BlockPos p = c.getClickedPos();
        int here = (int) Math.round(OilField.richness(l, p) * 100);
        BlockPos far = OilField.nearest(l, p);
        Component say;
        if (here > 0) say = Component.translatable("spacecraft.fuel.scan_here", here).withStyle(ChatFormatting.GREEN);
        else if (far == null) say = Component.translatable("spacecraft.fuel.scan_none").withStyle(ChatFormatting.RED);
        else {
            int dx = far.getX() - p.getX(), dz = far.getZ() - p.getZ();
            Direction d = Direction.getNearest(dx, 0, dz);
            say = Component.translatable("spacecraft.fuel.scan_far", (int) Math.hypot(dx, dz), Component.translatable("spacecraft.fuel.dir." + d.getName())).withStyle(ChatFormatting.GOLD);
        }
        c.getPlayer().displayClientMessage(say, true);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(p)), p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 24, 0.5, 0.05, 0.5, 0.1);
        AllSoundEvents.MECHANICAL_PRESS_ACTIVATION.playOnServer(l, p, 0.6f, 0.7f);
        c.getPlayer().getCooldowns().addCooldown(this, 30);
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack st, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("item.spacecraft.seismograph.tip").withStyle(ChatFormatting.GRAY)); }
}
