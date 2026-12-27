package dev.spacecraft.life.probe;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.Gauge;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ScannerEntity extends KineticBlockEntity {
    public static final int PAPER = 0, REPORT = 1;
    public static final double STRESS = 4;
    /** Giros por minuto vezes ticks de uma leitura inteira: um minuto a 32 RPM. */
    private static final float WHOLE = 32 * 1200;
    /** Quando cada parte fica pronta. */
    private static final float GASES = 0.3f, MINERALS = 0.65f;

    /** 0 a 1. */
    public float work;
    private String body = "";
    public final ItemStackHandler items = new ItemStackHandler(2) {
        @Override public boolean isItemValid(int slot, ItemStack st) { return slot == PAPER && st.is(Items.PAPER); }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };

    public ScannerEntity(BlockPos p, BlockState s) { super(LifeContent.SCANNER_ENTITY.get(), p, s); }

    @Override public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20 == 0) {
            Conditions c = Conditions.at(level, worldPosition);
            String now = c == null ? "" : c.id();
            if (!now.equals(body)) { body = now; work = 0; sendData(); }
            if (!Gauge.watchers(level, worldPosition).isEmpty()) sendData();
        }
        if (body.isEmpty()) return;
        if (work < 1 && getSpeed() != 0) {
            float was = work;
            work = Math.min(1, work + Math.abs(getSpeed()) / WHOLE);
            setChanged();
            if ((int) (was * 15) != (int) (work * 15)) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            for (float step : new float[]{GASES, MINERALS, 1}) if (was < step && work >= step) {
                sendData();
                level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.4f, step == 1 ? 1.6f : 1.2f);
            }
        }
        if (work >= 1 && !items.getStackInSlot(PAPER).isEmpty() && items.getStackInSlot(REPORT).isEmpty()) {
            items.extractItem(PAPER, 1, false);
            ItemStack st = new ItemStack(LifeContent.item("planet_report"));
            st.set(LifeContent.REPORT, body);
            items.setStackInSlot(REPORT, st);
            level.playSound(null, worldPosition, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8f, 1);
            sendData();
        }
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client);
        t.putFloat("Work", work);
        t.putString("Body", body);
        t.put("Items", items.serializeNBT(r));
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client);
        work = t.getFloat("Work");
        body = t.getString("Body");
        if (t.contains("Items")) items.deserializeNBT(r, t.getCompound("Items"));
    }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        Gauge.title(out, "scanner");
        Conditions c = body.isEmpty() ? null : Conditions.of(body);
        if (c == null) Gauge.line(out, Component.translatable("gui.spacecraft.scan.nothing"), ChatFormatting.GOLD);
        else {
            Gauge.line(out, c.name().append("  " + (int) (work * 100) + "%"), ChatFormatting.AQUA);
            if (work >= GASES) list(out, "gases", c.gases());
            if (work >= MINERALS) list(out, "minerals", c.minerals());
            if (work >= 1) Gauge.line(out, Component.translatable("gui.spacecraft.scan." + (!items.getStackInSlot(REPORT).isEmpty() ? "ready" : "paper")), ChatFormatting.GOLD);
        }
        super.addToGoggleTooltip(out, sneaking);
        return true;
    }

    private static void list(List<Component> out, String key, List<Component> what) {
        Gauge.label(out, key);
        if (what.isEmpty()) Gauge.line(out, Component.translatable("gui.spacecraft.scan.none"), ChatFormatting.DARK_GRAY);
        for (Component x : what) Gauge.line(out, x, ChatFormatting.AQUA);
    }
}
