package dev.spacecraft.life.kinetic;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.spacecraft.life.LifeContent;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.spacecraft.life.machine.Gauge;
import java.util.List;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.world.level.LevelAccessor;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.EnergyStorage;

/** Energia vira rotacao, com perda: leva as maquinas do Create para onde nao ha agua nem vento. */
public class MotorEntity extends GeneratingKineticBlockEntity {
    /** Forca (SU) por giro, e energia por giro. Gasta mais do que o dinamo devolve, para nao virar energia de graca. */
    public static final double CAPACITY = 8, COST = 0.75;

    public final EnergyStorage energy = new EnergyStorage(20_000, 2048, 0);
    private ScrollValueBehaviour wanted;
    private boolean on;

    public MotorEntity(BlockPos p, BlockState s) { super(LifeContent.MOTOR_ENTITY.get(), p, s); }

    @Override public void addBehaviours(List<BlockEntityBehaviour> list) {
        super.addBehaviours(list);
        wanted = new KineticScrollValueBehaviour(Component.translatable("gui.spacecraft.motor_speed"), this, new Box());
        wanted.between(-256, 256);
        wanted.value = 32;
        wanted.withCallback(i -> updateGeneratedRotation());
        list.add(wanted);
    }

    public int cost() { return (int) Math.ceil(Math.abs(wanted.getValue()) * COST); }

    @Override public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) updateGeneratedRotation();
    }

    @Override public float getGeneratedSpeed() {
        return on && getBlockState().getBlock() instanceof RotorBlock ? convertToDirection(wanted.getValue(), getBlockState().getValue(RotorBlock.FACING)) : 0;
    }

    @Override public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        int c = cost(), have = energy.getEnergyStored();
        // So liga com um segundo de energia guardada, para nao ficar piscando.
        boolean now = c > 0 && have >= (on ? c : c * 20);
        if (now) { energy.deserializeNBT(level.registryAccess(), net.minecraft.nbt.IntTag.valueOf(have - c)); setChanged(); }
        if (level.getGameTime() % 10 == 0 && !Gauge.watchers(level, worldPosition).isEmpty()) sendData();
        if (now != on) { on = now; updateGeneratedRotation(); }
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client);
        t.put("fe", energy.serializeNBT(r));
        t.putBoolean("on", on);
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client);
        if (t.contains("fe")) energy.deserializeNBT(r, t.get("fe"));
        on = t.getBoolean("on");
    }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        super.addToGoggleTooltip(out, sneaking);
        Gauge.title(out, "motor");
        Gauge.rate(out, "using", on ? cost() : 0, "at_speed");
        if (!on) Gauge.line(out, Component.translatable("gui.spacecraft.motor_off", cost()), ChatFormatting.GOLD);
        Gauge.energy(out, energy.getEnergyStored(), energy.getMaxEnergyStored());
        return true;
    }

    /** Onde aparece a caixinha para escolher a velocidade. */
    private static final class Box extends ValueBoxTransform.Sided {
        @Override protected Vec3 getSouthLocation() { return VecHelper.voxelSpace(8, 8, 12.5); }
        @Override public Vec3 getLocalOffset(LevelAccessor l, BlockPos p, BlockState s) {
            return super.getLocalOffset(l, p, s).add(Vec3.atLowerCornerOf(s.getValue(RotorBlock.FACING).getNormal()).scale(-1 / 16f));
        }
        @Override public void rotate(LevelAccessor l, BlockPos p, BlockState s, PoseStack ps) {
            super.rotate(l, p, s, ps);
            Direction f = s.getValue(RotorBlock.FACING);
            if (f.getAxis() != Direction.Axis.Y && getSide() == Direction.UP) TransformStack.of(ps).rotateZDegrees(-AngleHelper.horizontalAngle(f) + 180);
        }
        @Override protected boolean isSideActive(BlockState s, Direction d) {
            Direction f = s.getValue(RotorBlock.FACING);
            return d.getAxis() != f.getAxis() && (f.getAxis() == Direction.Axis.Y || d != Direction.DOWN);
        }
    }
}
