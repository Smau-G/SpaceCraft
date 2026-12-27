package dev.spacecraft.life.probe;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.Gauge;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class DialEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public double value;
    public float target, needle, before;

    public DialEntity(BlockPos p, BlockState s) { super(LifeContent.DIAL_ENTITY.get(), p, s); setLazyTickRate(20); }

    public Dial dial() { return ((DialBlock) getBlockState().getBlock()).dial; }

    @Override public void addBehaviours(List<BlockEntityBehaviour> list) {}

    @Override public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) return;
        double now = dial().read(level, worldPosition);
        if (Math.abs(now - value) < 0.0005) return;
        int was = Math.round(target * 15);
        boolean show = !dial().text(now).equals(dial().text(value));
        value = now;
        target = dial().needle(now);
        if (show) notifyUpdate(); else setChanged();
        if (Math.round(target * 15) != was) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    /** O ponteiro persegue o valor e treme no fim da escala, como o do velocimetro. */
    @Override public void tick() {
        super.tick();
        if (!level.isClientSide) return;
        before = needle;
        needle += (target - needle) * .125f;
        if (target >= 1 && level.random.nextInt(3) == 0) needle -= level.random.nextFloat() * .03f;
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) { super.write(t, r, client); t.putDouble("Value", value); }
    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) { super.read(t, r, client); value = t.getDouble("Value"); target = dial().needle(value); }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        com.simibubi.create.foundation.utility.CreateLang.translate("gui.gauge.info_header").forGoggles(out);
        Gauge.label(out, dial().id);
        Gauge.line(out, dial().text(value), ChatFormatting.AQUA);
        return true;
    }
}
