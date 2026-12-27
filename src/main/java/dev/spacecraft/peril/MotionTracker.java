package dev.spacecraft.peril;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Na mao, apita quando algo vivo se move por perto. Diz a que distancia, nunca o que e. Quem fica parado nao aparece. */
public class MotionTracker extends Item {
    private static final double RANGE = 30;
    public MotionTracker(Properties p) { super(p); }

    @Override public void inventoryTick(ItemStack stack, Level l, Entity owner, int slot, boolean selected) {
        if (!(owner instanceof ServerPlayer p) || p.getMainHandItem() != stack && p.getOffhandItem() != stack) return;
        // com alguma coisa perto apita mais depressa
        if (l.getGameTime() % 5 != 0) return;
        Vec3 near = null;
        double best = RANGE * RANGE;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RANGE), x -> x != p && x != p.getVehicle() && x.isAlive() && !x.isSpectator())) {
            double moved = Mth.square(e.getX() - e.xOld) + Mth.square(e.getY() - e.yOld) + Mth.square(e.getZ() - e.zOld), d = e.distanceToSqr(p);
            if (moved > 0.0004 && d < best) { best = d; near = e.position(); }
        }
        if (near == null) {
            if (l.getGameTime() % 40 == 0) { p.displayClientMessage(Component.translatable("spacecraft.tracker.none"), true); p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.25F, 0.7F); }
            return;
        }
        double m = Math.sqrt(best);
        int gap = m < 7 ? 5 : m < 15 ? 10 : 20;
        if (l.getGameTime() % gap != 0) return;
        Vec3 d = near.subtract(p.position());
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(d.z, d.x)) - 90 - p.getYRot());
        String arrow = Math.abs(turn) < 30 ? "\u25B2" : Math.abs(turn) > 150 ? "\u25BC" : turn > 0 ? "\u25B6" : "\u25C0";
        p.displayClientMessage(Component.translatable("spacecraft.tracker.near", arrow, (int) m), true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5F, 2F - (float) (m / RANGE));
    }
}
