package dev.spacecraft.life.machine;

import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import dev.spacecraft.life.env.Climate;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Segura 21 graus nas salas encostadas. Gasta mais quanto mais longe disso estiver. */
public class ThermalEntity extends MachineEntity {
    private int temp = 21;
    private boolean on;

    public ThermalEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    @Override protected boolean accepts(int slot, ItemStack st) { return false; }

    @Override protected void work(ServerLevel level) {
        lit(on);
        if (level.getGameTime() % 10 != 0) return;
        on = false;
        Set<AirZone> rooms = new HashSet<>();
        for (Direction d : Direction.values()) rooms.addAll(Air.zonesAt(level, worldPosition.relative(d)));
        rooms.removeIf(z -> z.pressure < 0.1f || Double.isNaN(z.temperature));
        if (rooms.isEmpty()) { status = "no_room"; return; }
        double out = Climate.at(level, worldPosition).temperature();
        for (AirZone z : rooms) {
            temp = (int) Math.round(z.temperature);
            double off = Climate.COMFORT - z.temperature;
            if (!energy.use((int) (100 + Math.min(600, Math.abs(out - Climate.COMFORT)) * Math.sqrt(z.volume()) / 12))) { status = "no_power"; return; }
            double step = Math.clamp(800.0 / z.volume(), 0.8, 4) + Math.abs(out - Climate.COMFORT) * 0.004;
            z.temperature += Math.clamp(off, -step, step);
            on = true;
        }
        status = Math.abs(temp - Climate.COMFORT) < 3 ? "stable" : temp < Climate.COMFORT ? "heating" : "cooling";
        setChanged();
    }

    @Override public CompoundTag gui() {
        CompoundTag t = super.gui();
        t.putInt("temp", temp);
        return t;
    }
}
