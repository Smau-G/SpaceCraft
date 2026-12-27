package dev.spacecraft.life.machine;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.suit.Suit;
import dev.spacecraft.life.suit.SuitItem;
import dev.spacecraft.life.suit.SuitModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Recarrega trajes: o que esta no espaco 0 e o de quem chega perto. Espaco 1 instala modulo, espaco 2 recebe o que foi tirado. */
public class StationEntity extends MachineEntity {
    private boolean on;

    public StationEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    @Override protected boolean accepts(int slot, ItemStack st) {
        return slot == 0 ? chest(st) : SuitModule.byId(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath()) != null;
    }

    private static boolean chest(ItemStack st) { return st.getItem() instanceof SuitItem s && s.getType() == net.minecraft.world.item.ArmorItem.Type.CHESTPLATE; }
    @Override protected boolean acceptsFluid(FluidStack f) { return f.is(LifeContent.OXYGEN_FLUID.get()); }

    @Override protected void work(ServerLevel level) {
        lit(on);
        if (level.getGameTime() % 5 != 0) return;
        ItemStack st = items.getStackInSlot(0);
        on = false;
        status = "idle";
        if (chest(st)) {
            Suit s = new Suit(((SuitItem) st.getItem()).tier, st);
            charge(s);
            install(level, st);
            if (!on) status = "ready";
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(worldPosition.getCenter()) > 9) continue;
            Suit s = Suit.of(p);
            if (s != null) charge(s);
        }
    }

    private void charge(Suit s) {
        int air = Math.min(60, tanks[0].getFluidAmount()), got = air > 0 ? s.addOxygen(air) : 0;
        if (got > 0) tanks[0].drain(got, FluidAction.EXECUTE);
        int e = Math.min(6000, energy.getEnergyStored()), used = e > 0 ? s.addEnergy(e) : 0;
        if (used > 0) energy.use(used);
        if (got > 0 || used > 0) { on = true; status = "charging"; setChanged(); }
    }

    private void install(ServerLevel level, ItemStack chest) {
        ItemStack m = items.getStackInSlot(1);
        if (m.isEmpty()) return;
        String id = BuiltInRegistries.ITEM.getKey(m.getItem()).getPath();
        List<String> have = new ArrayList<>(chest.getOrDefault(LifeContent.MODULES, List.of()));
        if (have.contains(id)) { status = "module_repeated"; on = true; return; }
        if (have.size() >= ((SuitItem) chest.getItem()).tier.slots) { status = "module_full"; on = true; return; }
        have.add(id);
        chest.set(LifeContent.MODULES, List.copyOf(have));
        items.extractItem(1, 1, false);
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1, 1.3f);
    }

    /** Tira o modulo numero id do traje que esta na maquina. */
    @Override public void button(ServerPlayer p, int id) {
        ItemStack st = items.getStackInSlot(0);
        if (!chest(st) || !items.getStackInSlot(2).isEmpty()) return;
        List<String> have = new ArrayList<>(st.getOrDefault(LifeContent.MODULES, List.of()));
        if (id < 0 || id >= have.size()) return;
        items.setStackInSlot(2, new ItemStack(LifeContent.item(have.remove(id))));
        st.set(LifeContent.MODULES, List.copyOf(have));
        setChanged();
    }
}
