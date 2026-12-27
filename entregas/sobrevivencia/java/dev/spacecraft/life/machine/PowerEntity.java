package dev.spacecraft.life.machine;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.ship.Vessel;
import dev.spacecraft.life.env.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Geradores, bateria e tanque. */
public class PowerEntity extends MachineEntity {
    /** Energia por tick que esta saindo agora, para a tela. */
    private int rate;
    private double sun;

    public PowerEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    /** Ticks que uma unidade alimenta o gerador de fusao; 0 = nao serve. */
    private static int fusion(ItemStack st) {
        String id = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
        return switch (id) {
            case SpaceCraft.ID + ":helium3_dust" -> 2400;
            case SpaceCraft.ID + ":deuterium_ice" -> 1200;
            case SpaceCraft.ID + ":deuterium_canister" -> 6000;
            case SpaceCraft.ID + ":metallic_hydrogen" -> 48000;
            default -> 0;
        };
    }

    @Override protected boolean accepts(int slot, ItemStack st) {
        return switch (kind) {
            case COMBUSTION -> st.getBurnTime(null) > 0 && st.getCraftingRemainingItem().isEmpty();
            case FUSION -> fusion(st) > 0;
            case BATTERY -> st.getCapability(Capabilities.EnergyStorage.ITEM) != null;
            default -> false;
        };
    }

    @Override protected boolean acceptsFluid(FluidStack f) { return kind == MachineKind.TANK || f.is(LifeContent.OXYGEN_FLUID.get()); }

    @Override protected void work(ServerLevel level) {
        switch (kind) {
            case COMBUSTION -> burn(level);
            case FUSION -> fuse();
            case SOLAR -> solar(level);
            case BATTERY -> battery(level);
            case TANK -> refuel(level);
            default -> {}
        }
    }

    /** Tanque encostado numa nave pousada abastece ela sozinho. */
    private void refuel(ServerLevel level) {
        if (level.getGameTime() % 10 != 0 || tanks[0].isEmpty()) return;
        for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(worldPosition).inflate(3), x -> x instanceof Vessel)) {
            Vessel v = (Vessel) e;
            var sheet = v.sheet();
            var fluid = BuiltInRegistries.FLUID.getKey(tanks[0].getFluid().getFluid());
            if (sheet == null || !fluid.getNamespace().equals(SpaceCraft.ID) || !sheet.accepts(fluid.getPath())) continue;
            // Combustiveis diferentes nao se misturam: so troca com o tanque vazio.
            if (v.fuel() <= 0) v.setFuelId(fluid.getPath());
            else if (!sheet.fluid().equals(fluid.getPath())) continue;
            int n = Math.min(200, sheet.tank() - v.fuel());
            if (n > 0) v.setFuel(v.fuel() + tanks[0].drain(n, FluidAction.EXECUTE).getAmount());
        }
    }

    private void burn(ServerLevel level) {
        rate = 0;
        boolean full = energy.getEnergyStored() >= energy.getMaxEnergyStored();
        if (progress <= 0 && !full) {
            ItemStack st = items.getStackInSlot(0);
            int t = st.isEmpty() ? 0 : st.getBurnTime(null);
            if (t > 0) { items.extractItem(0, 1, false); progress = progressMax = t; }
        }
        if (progress > 0) {
            // Fogo precisa de ar: fora da Terra, ou esta numa sala com ar, ou queima do tanque.
            if (level.getGameTime() % 20 == 0 && !full && !air(level) && tanks[0].drain(4, FluidAction.EXECUTE).getAmount() < 4) { status = "no_oxygen"; lit(false); return; }
            if (status.equals("no_oxygen") && level.getGameTime() % 20 != 0) { lit(false); return; }
            if (full) { status = "full"; lit(false); return; }
            progress--;
            rate = 40;
            energy.add(rate);
            status = "working";
        } else status = full ? "full" : "no_fuel";
        lit(rate > 0);
    }

    private boolean air(ServerLevel level) {
        for (var d : net.minecraft.core.Direction.values()) if (Air.breathable(level, worldPosition.relative(d))) return true;
        return false;
    }

    private void fuse() {
        rate = 0;
        if (energy.getEnergyStored() >= energy.getMaxEnergyStored()) { status = "full"; lit(false); return; }
        if (progress <= 0) {
            int t = fusion(items.getStackInSlot(0));
            if (t > 0) { items.extractItem(0, 1, false); progress = progressMax = t; }
        }
        if (progress > 0) { progress--; rate = 1200; energy.add(rate); status = "working"; } else status = "no_fuel";
        lit(rate > 0);
    }

    private void solar(ServerLevel level) {
        if (level.getGameTime() % 40 == worldPosition.hashCode() % 40 || sun == 0 && progressMax == 0) {
            sun = Climate.at(level, worldPosition.above()).sun();
            progressMax = 1;
        }
        rate = (int) Math.round(sun * 24);
        energy.add(rate);
        status = rate > 0 ? "working" : "no_sun";
        lit(rate > 0);
    }

    private void battery(ServerLevel level) {
        IEnergyStorage to = items.getStackInSlot(0).getCapability(Capabilities.EnergyStorage.ITEM);
        if (to != null) energy.extractEnergy(to.receiveEnergy(Math.min(2000, energy.getEnergyStored()), false), false);
        status = "storing";
        if (level.getGameTime() % 20 != 0) return;
        int c = (int) Math.ceil(energy.getEnergyStored() * 4.0 / energy.getMaxEnergyStored());
        if (getBlockState().getValue(MachineBlock.CHARGE) != c) level.setBlock(worldPosition, getBlockState().setValue(MachineBlock.CHARGE, c), 2);
    }

    @Override public CompoundTag gui() {
        CompoundTag t = super.gui();
        if (kind.generator()) t.putInt("rate", rate);
        return t;
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) { super.write(t, r, client); if (client) return; t.putInt("max", progressMax); }
    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) { super.read(t, r, client); if (client) return; if (kind != MachineKind.SOLAR) progressMax = t.getInt("max"); }
}
