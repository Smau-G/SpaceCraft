package dev.spacecraft.life.machine;

import dev.spacecraft.life.kinetic.DynamoEntity;
import dev.spacecraft.life.LifeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import dev.spacecraft.life.MachineViewPayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Base de toda maquina: itens, energia, tanques, estado para a tela. */
public abstract class MachineEntity extends com.simibubi.create.content.kinetics.base.KineticBlockEntity implements MenuProvider {
    public final MachineKind kind;
    public final ItemStackHandler items;
    public final Battery energy;
    public final FluidTank[] tanks;
    protected final Links power = new Links(true), pipes = new Links(false);
    /** Texto curto da tela: chave status.spacecraft.<status>. */
    protected String status = "idle";
    protected int progress, progressMax;
    protected boolean dirty = true;
    private int litOff;
    /** Copia do estado no cliente, enviada enquanto a tela esta aberta. */
    public CompoundTag view = new CompoundTag();

    public final class Battery extends EnergyStorage {
        Battery(int cap) { super(cap); }
        public void set(int v) { energy = Math.clamp(v, 0, capacity); }
        public boolean use(int n) {
            if (energy < n) return false;
            energy -= n;
            setChanged();
            return true;
        }
        public void add(int n) { set(energy + n); setChanged(); }
        @Override public int receiveEnergy(int n, boolean sim) { int r = super.receiveEnergy(n, sim); if (r > 0 && !sim) setChanged(); return r; }
        @Override public int extractEnergy(int n, boolean sim) { int r = super.extractEnergy(n, sim); if (r > 0 && !sim) setChanged(); return r; }
    }

    protected MachineEntity(MachineKind kind, BlockPos pos, BlockState state) {
        super(LifeContent.MACHINE_ENTITIES.get(kind).get(), pos, state);
        this.kind = kind;
        items = new ItemStackHandler(kind.slots()) {
            @Override public boolean isItemValid(int slot, ItemStack st) { return slot < kind.in && accepts(slot, st); }
            @Override public int getSlotLimit(int slot) { return kind == MachineKind.STATION && slot != 1 ? 1 : super.getSlotLimit(slot); }
            @Override protected void onContentsChanged(int slot) { dirty = true; setChanged(); }
        };
        energy = new Battery(kind.energy);
        tanks = new FluidTank[kind.tanks()];
        for (int i = 0; i < tanks.length; i++) {
            boolean input = i < kind.tanksIn;
            tanks[i] = new FluidTank(kind.tankSize(), f -> !input || acceptsFluid(f)) {
                @Override protected void onContentsChanged() { dirty = true; setChanged(); }
            };
        }
    }

    protected abstract boolean accepts(int slot, ItemStack st);
    protected boolean acceptsFluid(FluidStack f) { return true; }
    protected abstract void work(ServerLevel level);
    /** Botao da tela apertado. */
    public void button(ServerPlayer p, int id) {}

    @Override public void tick() {
        super.tick();
        if (level instanceof ServerLevel) serverTick();
    }

    /** Rotacao do Create no eixo de tras: vale como energia, sem cabo. */
    public double spin() { return kind.shaft ? Math.abs(getSpeed()) * DynamoEntity.YIELD : 0; }
    /** A partir de 128 giros a maquina trabalha em dobro. */
    protected int pace() { return kind.shaft && Math.abs(getSpeed()) >= 128 ? 2 : 1; }

    private double rest;

    public void serverTick() {
        rest += spin();
        if (rest >= 1) { energy.add((int) rest); rest -= (int) rest; }
        work((ServerLevel) level);
        if ((level.getGameTime() + worldPosition.hashCode()) % 10 == 0) for (Player w : Gauge.watchers(level, worldPosition)) if (w instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new MachineViewPayload(worldPosition, gui()));
        if (kind.generator() || kind == MachineKind.BATTERY) power.pushEnergy(this, energy, 4_000, kind.storage);
        if (kind == MachineKind.TANK) pipes.pushFluid(this, tanks[0], 200, true);
        for (int i = kind.tanksIn; i < tanks.length; i++) pipes.pushFluid(this, tanks[i], 200, false);
    }

    /** Acende na hora e apaga com meio segundo de atraso, para nao piscar. */
    protected void lit(boolean on) {
        litOff = on ? 10 : Math.max(0, litOff - 1);
        boolean show = litOff > 0;
        BlockState s = getBlockState();
        if (s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) != show)
            level.setBlock(worldPosition, s.setValue(BlockStateProperties.LIT, show), 2);
    }

    /** O que a tela mostra. */
    public CompoundTag gui() {
        CompoundTag t = new CompoundTag();
        t.putInt("e", energy.getEnergyStored());
        t.putInt("p", progress);
        t.putInt("m", progressMax);
        t.putString("s", status);
        if (kind.shaft) t.putInt("rpm", (int) Math.abs(getSpeed()));
        ListTag l = new ListTag();
        for (FluidTank k : tanks) l.add(k.getFluid().saveOptional(level.registryAccess()));
        t.put("f", l);
        return t;
    }

    /** Leitura dos oculos: o que esta fazendo, energia, tanques e, se tem eixo, a forca que pede. */
    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        if (view.isEmpty()) return super.addToGoggleTooltip(out, sneaking);
        Gauge.title(out, "machine");
        String s = view.getString("s");
        boolean good = s.equals("working") || s.equals("storing") || s.equals("full") || s.equals("sealed") || s.equals("idle");
        Gauge.line(out, Component.translatable("status.spacecraft." + s), good ? ChatFormatting.AQUA : ChatFormatting.GOLD);
        if (view.getInt("m") > 1 && view.getInt("p") > 0 && kind.processor()) Gauge.line(out, Component.literal(view.getInt("p") * 100 / view.getInt("m") + "%"), ChatFormatting.DARK_GRAY);
        if (view.contains("rate")) Gauge.rate(out, "producing", view.getInt("rate"), "now");
        if (kind.energy > 0) Gauge.energy(out, view.getInt("e"), kind.energy);
        if (tanks.length > 0) {
            FluidTank[] seen = new FluidTank[tanks.length];
            for (int i = 0; i < seen.length; i++) { seen[i] = new FluidTank(kind.tankSize()); seen[i].setFluid(viewFluid(i)); }
            containedFluidTooltip(out, sneaking, new IFluidHandler() {
                @Override public int getTanks() { return seen.length; }
                @Override public FluidStack getFluidInTank(int i) { return seen[i].getFluid(); }
                @Override public int getTankCapacity(int i) { return seen[i].getCapacity(); }
                @Override public boolean isFluidValid(int i, FluidStack f) { return false; }
                @Override public int fill(FluidStack f, FluidAction a) { return 0; }
                @Override public FluidStack drain(FluidStack f, FluidAction a) { return FluidStack.EMPTY; }
                @Override public FluidStack drain(int n, FluidAction a) { return FluidStack.EMPTY; }
            });
        }
        super.addToGoggleTooltip(out, sneaking);
        return true;
    }

    public FluidStack viewFluid(int i) { return FluidStack.parseOptional(level.registryAccess(), view.getList("f", 10).getCompound(i)); }

    // ------------------------------------------------ capacidades

    public IItemHandler itemsFor(Direction side) {
        if (kind.slots() == 0) return null;
        return new IItemHandler() {
            @Override public int getSlots() { return items.getSlots(); }
            @Override public ItemStack getStackInSlot(int s) { return items.getStackInSlot(s); }
            @Override public ItemStack insertItem(int s, ItemStack st, boolean sim) { return items.insertItem(s, st, sim); }
            @Override public ItemStack extractItem(int s, int n, boolean sim) { return s >= kind.in ? items.extractItem(s, n, sim) : ItemStack.EMPTY; }
            @Override public int getSlotLimit(int s) { return items.getSlotLimit(s); }
            @Override public boolean isItemValid(int s, ItemStack st) { return items.isItemValid(s, st); }
        };
    }

    public IEnergyStorage energyFor(Direction side) {
        if (kind.energy == 0) return null;
        boolean gives = kind.generator() || kind == MachineKind.BATTERY, takes = !kind.generator();
        return new IEnergyStorage() {
            @Override public int receiveEnergy(int n, boolean sim) { return takes ? energy.receiveEnergy(n, sim) : 0; }
            @Override public int extractEnergy(int n, boolean sim) { return gives ? energy.extractEnergy(n, sim) : 0; }
            @Override public int getEnergyStored() { return energy.getEnergyStored(); }
            @Override public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
            @Override public boolean canExtract() { return gives; }
            @Override public boolean canReceive() { return takes; }
        };
    }

    public IFluidHandler fluidsFor(Direction side) {
        if (tanks.length == 0) return null;
        return new IFluidHandler() {
            @Override public int getTanks() { return tanks.length; }
            @Override public FluidStack getFluidInTank(int i) { return tanks[i].getFluid(); }
            @Override public int getTankCapacity(int i) { return tanks[i].getCapacity(); }
            @Override public boolean isFluidValid(int i, FluidStack f) { return i < kind.tanksIn && tanks[i].isFluidValid(f); }
            @Override public int fill(FluidStack f, FluidAction a) {
                for (int i = 0; i < kind.tanksIn; i++) { int n = tanks[i].fill(f, a); if (n > 0) return n; }
                return 0;
            }
            @Override public FluidStack drain(FluidStack f, FluidAction a) {
                for (int i = first(); i < tanks.length; i++) { FluidStack r = tanks[i].drain(f, a); if (!r.isEmpty()) return r; }
                return FluidStack.EMPTY;
            }
            @Override public FluidStack drain(int n, FluidAction a) {
                for (int i = first(); i < tanks.length; i++) { FluidStack r = tanks[i].drain(n, a); if (!r.isEmpty()) return r; }
                return FluidStack.EMPTY;
            }
            private int first() { return kind == MachineKind.TANK ? 0 : kind.tanksIn; }
        };
    }

    // ------------------------------------------------ guardar

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client);
        if (client) return;
        t.put("items", items.serializeNBT(r));
        t.putInt("energy", energy.getEnergyStored());
        t.putInt("progress", progress);
        for (int i = 0; i < tanks.length; i++) t.put("tank" + i, tanks[i].writeToNBT(r, new CompoundTag()));
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client);
        if (client) return;
        if (t.contains("items")) {
            CompoundTag c = t.getCompound("items").copy();
            c.putInt("Size", kind.slots());
            items.deserializeNBT(r, c);
        }
        energy.set(t.getInt("energy"));
        progress = t.getInt("progress");
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(r, t.getCompound("tank" + i));
    }

    /** Itens que caem alem dos espacos. */
    public void dropExtra() {}

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return new MachineMenu(id, inv, this); }
}
