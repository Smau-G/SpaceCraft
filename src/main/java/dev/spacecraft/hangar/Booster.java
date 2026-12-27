package dev.spacecraft.hangar;

import dev.spacecraft.core.Frames;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Foguetes auxiliares: uma carga de propulsor solido empurra mais e paga o combustivel de uma subida ate o espaco. */
public final class Booster {
    /** Item da frente dos combustiveis que recarrega os foguetes. */
    private static final ResourceLocation CHARGE = ResourceLocation.fromNamespaceAndPath("spacecraft", "solid_booster");
    private static final String TAG = "Booster";
    /** Metros de subida que uma carga paga: do chao ao espaco, com folga para manobra. */
    static final int CLIMB = (int) (Frames.SWAP_ALTITUDE * 1.15);

    public static boolean loaded(CompoundTag parts) { return parts.getInt(TAG) > 0; }

    static void interact(PlayerInteractEvent.EntityInteract e) {
        ItemStack st = e.getItemStack();
        if (!(e.getTarget() instanceof ShipEntity s) || !BuiltInRegistries.ITEM.getKey(st.getItem()).equals(CHARGE)) return;
        CompoundTag parts = s.parts();
        if (!parts.getCompound("slots").getString("belly").equals("booster")) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (parts.getInt(TAG) >= CLIMB) { p.displayClientMessage(Component.translatable("spacecraft.booster.full"), true); return; }
        set(s, CLIMB);
        st.consume(1, p);
        p.displayClientMessage(Component.translatable("spacecraft.booster.loaded"), true);
        s.level().playSound(null, s.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 1, 0.6F);
    }

    /** Uma vez por tique no servidor, depois que o voo ja cobrou o tanque. */
    static void tick(ShipEntity s, Hangar.State st) {
        double y = s.getY(), up = y - st.y;
        int tank = s.fuel(), before = st.tank;
        st.y = y;
        st.tank = tank;
        int left = s.parts().getInt(TAG);
        if (left <= 0) return;
        // chegou ao espaco: a carga comecada acaba ali, mesmo que sobre
        if (s.inSpace()) { if (left < CLIMB) burnt(s, st); return; }
        if (s.phase() != ShipEntity.Phase.FLIGHT || !(up > 0.05 && up < 60)) return;
        if (before > tank) { s.setFuel(before); st.tank = s.fuel(); }
        st.climbed += up;
        if (st.climbed >= left) burnt(s, st);
        else if (st.climbed >= 100) { int m = (int) st.climbed; set(s, left - m); st.climbed -= m; }
    }

    private static void burnt(ShipEntity s, Hangar.State st) {
        st.climbed = 0;
        set(s, 0);
        if (s.getControllingPassenger() instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("spacecraft.booster.empty"), true);
        s.level().playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2, 0.5F);
        if (s.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY(), s.getZ(), 40, 1.5, 0.5, 1.5, 0.05);
    }

    private static void set(ShipEntity s, int left) {
        CompoundTag t = s.parts().copy();
        if (left > 0) t.putInt(TAG, left); else t.remove(TAG);
        s.setParts(t);
    }
}
