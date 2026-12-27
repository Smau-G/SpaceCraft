package dev.spacecraft.life.machine;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import dev.spacecraft.life.env.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Enche uma sala fechada de ar e mostra por onde ele foge. */
public class DistributorEntity extends MachineEntity {
    public static final int CAPACITY = 4096, FILTER_LIFE = 24_000;
    private final AirZone zone;
    private boolean joined, on;
    private int alarmIn;
    private int filter;

    public DistributorEntity(MachineKind k, BlockPos p, BlockState s) {
        super(k, p, s);
        zone = new AirZone(p, CAPACITY);
    }

    public AirZone zone() { return zone; }
    public int signal() { return Math.round(zone.pressure * 15); }

    @Override protected boolean accepts(int slot, ItemStack st) { return st.is(LifeContent.item("oxygen_filter")); }
    @Override protected boolean acceptsFluid(FluidStack f) { return f.is(LifeContent.OXYGEN_FLUID.get()); }

    @Override protected void work(ServerLevel level) {
        if (!joined) { Air.add(level, zone); joined = true; }
        long now = level.getGameTime();
        int may = Air.takeBudget(level, 256);
        if (may > 0) zone.scan(level, now, may);
        lit(on);
        if (now % 10 != 0) return;

        int size = zone.volume();
        boolean powered = energy.use((10 + size / 128) * 10);
        on = powered && zone.state() == AirZone.State.SEALED;

        double out = Climate.at(level, worldPosition).temperature();
        double rest = Climate.COMFORT + (out - Climate.COMFORT) * 0.4;
        zone.temperature = Double.isNaN(zone.temperature) ? rest : zone.temperature + (rest - zone.temperature) * 0.01;

        if (zone.state() == AirZone.State.LEAKING) {
            status = "leaking";
            if (zone.pressure > 0.1f && --alarmIn <= 0) {
                alarmIn = 4;
                level.playSound(null, worldPosition, dev.spacecraft.life.Sfx.of("alarm.pressure"), SoundSource.BLOCKS, 1.5f, 1);
            }
            // 15 segundos ate a sala ficar sem ar.
            zone.pressure = Math.max(0, zone.pressure - 1 / 30f);
            zone.temperature += (out - zone.temperature) * 0.05;
            showLeak(level);
            setChanged();
            return;
        }
        alarmIn = 0;
        if (zone.state() == AirZone.State.SCANNING || size == 0) { status = "scanning"; return; }
        if (!powered) { status = "no_power"; fade(); return; }
        if (zone.pressure < 1) {
            float add = Math.min(1 - zone.pressure, Math.clamp(160f / size, 0.01f, 0.1f));
            int cost = Math.max(1, Math.round(add * size / 8));
            if (tanks[0].getFluidAmount() < cost) { status = "no_oxygen"; fade(); return; }
            tanks[0].drain(cost, FluidAction.EXECUTE);
            zone.pressure += add;
            status = "filling";
        } else status = "sealed";
        if (now % 20 == 0) breathe(level, size);
        setChanged();
    }

    /** O ar gasto por quem respira e pelo tamanho da sala; o filtro limpa o ar e corta o gasto para um quarto. */
    private void breathe(ServerLevel level, int size) {
        int people = 0;
        for (Player p : level.players()) if (p.distanceToSqr(worldPosition.getCenter()) < 128 * 128 && zone.contains(BlockPos.containing(p.getEyePosition()))) people++;
        int need = 1 + size / 128 + people;
        if (filter <= 0 && items.getStackInSlot(0).is(LifeContent.item("oxygen_filter"))) { items.extractItem(0, 1, false); filter = FILTER_LIFE; }
        if (filter > 0) {
            filter -= 20;
            if (level.getGameTime() % 80 != 0) return;
        }
        if (tanks[0].drain(need, FluidAction.EXECUTE).getAmount() < need) { status = "no_oxygen"; fade(); }
    }

    /** Sem reposicao o ar dura uns dois minutos. */
    private void fade() { zone.pressure = Math.max(0, zone.pressure - 0.004f); setChanged(); }

    private void showLeak(ServerLevel level) {
        if (zone.leak() == null) return;
        var path = zone.leakPath();
        int end = Math.min(path.size() - 1, path.indexOf(zone.leak().asLong()) + 6);
        for (int i = Math.max(0, end - 24); i < end; i += 2) {
            long a = path.getLong(i), b = path.getLong(i + 1);
            double dx = BlockPos.getX(b) - BlockPos.getX(a), dy = BlockPos.getY(b) - BlockPos.getY(a), dz = BlockPos.getZ(b) - BlockPos.getZ(a);
            level.sendParticles(ParticleTypes.CLOUD, BlockPos.getX(a) + 0.5, BlockPos.getY(a) + 0.5, BlockPos.getZ(a) + 0.5, 0, dx, dy, dz, 0.25);
        }
        var c = zone.leak().getCenter();
        level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 4, 0.25, 0.25, 0.25, 0.02);
        if (zone.pressure > 0.02f) for (var it : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(zone.leak()).inflate(8)))
            if (zone.contains(it.blockPosition())) it.push(c.subtract(it.position()).normalize().scale(0.12));
    }

    @Override public void invalidate() {
        super.invalidate();
        if (joined && level != null) { Air.remove(level, zone); joined = false; }
    }

    @Override public CompoundTag gui() {
        CompoundTag t = super.gui();
        t.putInt("vol", zone.volume());
        t.putInt("cap", CAPACITY);
        t.putInt("air", Math.round(zone.pressure * 100));
        t.putInt("temp", (int) Math.round(zone.temperature));
        t.putInt("filter", filter * 100 / FILTER_LIFE);
        if (zone.state() == AirZone.State.LEAKING && zone.leak() != null) t.putIntArray("leak", new int[]{zone.leak().getX(), zone.leak().getY(), zone.leak().getZ()});
        return t;
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client); if (client) return;
        t.putFloat("pressure", zone.pressure);
        t.putInt("filter", filter);
        if (!Double.isNaN(zone.temperature)) t.putDouble("temperature", zone.temperature);
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client); if (client) return;
        zone.pressure = t.getFloat("pressure");
        filter = t.getInt("filter");
        if (t.contains("temperature")) zone.temperature = t.getDouble("temperature");
    }
}
