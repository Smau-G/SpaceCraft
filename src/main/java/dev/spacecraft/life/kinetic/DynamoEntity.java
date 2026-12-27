package dev.spacecraft.life.kinetic;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.Gauge;
import dev.spacecraft.life.machine.Links;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/** Rotacao vira energia: meio FE por tick para cada giro por minuto. */
public class DynamoEntity extends KineticBlockEntity {
    /** Forca (SU) pedida por giro, e energia por giro. */
    public static final double STRESS = 8, YIELD = 0.5;

    public final EnergyStorage energy = new EnergyStorage(20_000, 0, 1024);
    private final Links links = new Links(true);
    private double rest;

    public DynamoEntity(BlockPos p, BlockState s) { super(LifeContent.DYNAMO_ENTITY.get(), p, s); }

    public double rate() { return Math.abs(getSpeed()) * YIELD; }

    @Override public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        rest += rate();
        int n = (int) rest;
        rest -= n;
        int now = Math.min(energy.getMaxEnergyStored(), energy.getEnergyStored() + n);
        if (now != energy.getEnergyStored()) { energy.deserializeNBT(level.registryAccess(), net.minecraft.nbt.IntTag.valueOf(now)); setChanged(); }
        links.pushEnergy(this, energy, 1024, false);
        if (level.getGameTime() % 10 == 0 && !Gauge.watchers(level, worldPosition).isEmpty()) sendData();
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) { super.write(t, r, client); t.put("fe", energy.serializeNBT(r)); }
    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client);
        if (t.contains("fe")) energy.deserializeNBT(r, t.get("fe"));
    }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        Gauge.title(out, "generator");
        Gauge.rate(out, "producing", rate(), "at_speed");
        Gauge.energy(out, energy.getEnergyStored(), energy.getMaxEnergyStored());
        super.addToGoggleTooltip(out, sneaking);
        return true;
    }
}
