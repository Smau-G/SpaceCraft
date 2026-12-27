package dev.spacecraft.hangar;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Oficina: chave do Create na mao e a nave parada na frente. Pintar, batizar e escolher o genio nao custa; peca nova sai do inventario e a velha volta. */
public final class Workshop {
    private static final int NAME = 16;
    private static final double REACH = 24;

    static void interact(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof ShipEntity s) || !AllItems.WRENCH.isIn(e.getItemStack())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (s.isVehicle() || s.phase() != ShipEntity.Phase.PARKED) { p.displayClientMessage(Component.translatable("spacecraft.workshop.busy"), true); return; }
        PacketDistributor.sendToPlayer(p, new HangarNet.Open(s.getId()));
    }

    static void edit(HangarNet.Edit m, IPayloadContext c) {
        Player p = c.player();
        if (!(p.level().getEntity(m.ship()) instanceof ShipEntity s) || s.isVehicle() || s.phase() != ShipEntity.Phase.PARKED || p.distanceTo(s) > REACH + s.spec().camera()) return;
        String ship = s.shipId();
        CompoundTag old = s.parts(), t = old.copy(), slots = new CompoundTag();
        float whole = s.hull() / s.maxHull();
        boolean free = p.getAbilities().instabuild, missing = false, changed = false;
        for (Parts.Slot k : Parts.slots(ship)) {
            String had = Parts.chosen(ship, k, old), want = Parts.chosen(ship, k, m.parts());
            if (!had.equals(want) && !free) {
                int at = want.equals("none") ? -1 : p.getInventory().findSlotMatchingItem(new ItemStack(PartItems.get(ship, k.id(), want)));
                if (at < 0 && !want.equals("none")) { missing = true; want = had; }
                else {
                    if (at >= 0) p.getInventory().removeItem(at, 1);
                    if (!had.equals("none")) p.getInventory().placeItemBackInInventory(new ItemStack(PartItems.get(ship, k.id(), had)));
                }
            }
            changed |= !had.equals(want);
            if (!want.equals(k.options().get(0))) slots.putString(k.id(), want);
        }
        if (slots.isEmpty()) t.remove("slots"); else t.put("slots", slots);
        // so o que a oficina muda: avarias, tanque e casco continuam do servidor
        t.remove("paint");
        Livery.of(ship, m.parts()).saveOver(ship, t);
        String name = m.parts().getString("name").strip();
        if (name.length() > NAME) name = name.substring(0, NAME);
        if (name.isEmpty()) t.remove("name"); else t.putString("name", net.minecraft.util.StringUtil.filterText(name));
        if (Voice.MOODS.contains(m.parts().getString("voice"))) t.putString("voice", m.parts().getString("voice"));
        // motor de outra familia nao aproveita o que esta no tanque
        boolean swap = ShipStats.has(ship, old, "nuclear") != ShipStats.has(ship, t, "nuclear");
        if (swap) t.remove("FuelId");
        s.setParts(t);
        if (swap && s.fuel() > 0) { s.setFuel(0); p.displayClientMessage(Component.translatable("spacecraft.workshop.drained"), true); }
        if (t.contains("Hull")) s.setHull(whole * s.maxHull());
        if (missing) p.displayClientMessage(Component.translatable("spacecraft.workshop.missing"), true);
        AllSoundEvents.WRENCH_ROTATE.playOnServer(p.level(), s.blockPosition(), 1, changed ? 0.7F : 1.1F);
    }
}
