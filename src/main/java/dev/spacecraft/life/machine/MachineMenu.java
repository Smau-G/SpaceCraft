package dev.spacecraft.life.machine;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.MachineViewPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/** Um menu so para todas as maquinas; os espacos vem da ficha em {@link MachineKind}. */
public class MachineMenu extends AbstractContainerMenu {
    public final MachineEntity machine;
    private final Player player;
    private CompoundTag sent;
    private int wait;

    public MachineMenu(int id, Inventory inv, BlockPos pos) { this(id, inv, (MachineEntity) inv.player.level().getBlockEntity(pos)); }

    public MachineMenu(int id, Inventory inv, MachineEntity m) {
        super(LifeContent.MACHINE_MENU.get(), id);
        machine = m;
        player = inv.player;
        MachineKind k = m.kind;
        for (int i = 0; i < k.slots(); i++) {
            boolean out = i >= k.in;
            addSlot(new SlotItemHandler(m.items, i, k.slotX(i), k.slotY(i)) {
                @Override public boolean mayPlace(ItemStack st) { return !out && super.mayPlace(st); }
            });
        }
        int x = k.playerX(), y = k.playerY();
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, x + c * 18, y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, x + c * 18, y + 58));
    }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (!(player instanceof ServerPlayer p) || wait-- > 0) return;
        wait = 2;
        CompoundTag now = machine.gui();
        if (now.equals(sent)) return;
        sent = now;
        PacketDistributor.sendToPlayer(p, new MachineViewPayload(machine.getBlockPos(), now));
    }

    @Override public boolean clickMenuButton(Player p, int id) {
        if (p instanceof ServerPlayer s) machine.button(s, id);
        return true;
    }

    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), was = st.copy();
        int n = machine.kind.slots();
        if (i < n) { if (!moveItemStackTo(st, n, n + 36, true)) return ItemStack.EMPTY; }
        else if (machine.kind.in == 0 || !moveItemStackTo(st, 0, machine.kind.in, false)) {
            if (i < n + 27 ? !moveItemStackTo(st, n + 27, n + 36, false) : !moveItemStackTo(st, n, n + 27, false)) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
        if (st.getCount() == was.getCount()) return ItemStack.EMPTY;
        s.onTake(p, st);
        return was;
    }

    @Override public boolean stillValid(Player p) {
        return !machine.isRemoved() && p.distanceToSqr(machine.getBlockPos().getCenter()) <= 64;
    }
}
