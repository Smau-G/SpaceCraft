package dev.spacecraft.life.client;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.kinetic.RotorBlock;
import dev.spacecraft.life.machine.MachineBlock;
import dev.spacecraft.life.machine.MachineKind;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tudo que gira nas nossas maquinas, pelos dois caminhos do Create: o acelerado (Flywheel, a maioria dos computadores)
 * e o comum. O eixo e o do proprio Create. As partes de dentro sao block/NOME_spin.json, com o centro em 8 8 8.
 */
public final class Spin {
    /** Parte de dentro que gira: em z (deitada, junto com o eixo) ou em y (em pe). fixed = velocidade propria, sem depender do eixo. */
    public record Part(PartialModel model, Axis axis, float fixed) {}

    private static final Part ROTOR = new Part(PartialModel.of(SpaceCraft.id("block/dynamo_rotor")), Axis.Z, 0);
    private static final Part ANTENNA = new Part(PartialModel.of(SpaceCraft.id("block/planetary_analyzer_spin")), Axis.Y, 0);
    private static final Map<MachineKind, Part> INSIDE = new EnumMap<>(MachineKind.class);

    /** Precisa rodar antes de os modelos carregarem. */
    public static void load() {
        part(MachineKind.COLLECTOR, Axis.Z, 0);
        part(MachineKind.DISTRIBUTOR, Axis.Y, 0);
        part(MachineKind.ROUTE, Axis.Y, 2);
    }

    private static void part(MachineKind k, Axis a, float fixed) { INSIDE.put(k, new Part(PartialModel.of(SpaceCraft.id("block/" + k.id + "_spin")), a, fixed)); }

    public static Part inside(MachineKind k) { return INSIDE.get(k); }

    /** Lado por onde sai o eixo. */
    private static Direction side(BlockState s) {
        return s.hasProperty(MachineBlock.FACING) ? s.getValue(MachineBlock.FACING).getOpposite() : s.getValue(RotorBlock.FACING);
    }

    private static boolean shaft(BlockState s) { return !(s.getBlock() instanceof MachineBlock m) || m.kind.shaft; }

    private static Part inside(BlockState s) {
        if (s.getBlock() instanceof MachineBlock m) return INSIDE.get(m.kind);
        return s.is(LifeContent.DYNAMO.get()) ? ROTOR : s.is(LifeContent.SCANNER.get()) ? ANTENNA : null;
    }

    /** Maquinas que tem alguma coisa girando. */
    static boolean turns(MachineKind k) { return k.shaft || INSIDE.containsKey(k); }

    /** Eixo no mundo: em pe, ou o mesmo do eixo da maquina. */
    private static Axis axis(Part p, BlockState s) { return p.axis == Axis.Y ? Axis.Y : side(s).getAxis(); }

    public static void register() {
        visual(LifeContent.DYNAMO_ENTITY.get());
        visual(LifeContent.MOTOR_ENTITY.get());
        visual(LifeContent.SCANNER_ENTITY.get());
        for (MachineKind k : MachineKind.values()) if (turns(k)) visual(LifeContent.MACHINE_ENTITIES.get(k).get());
    }

    private static <T extends KineticBlockEntity> void visual(BlockEntityType<T> t) {
        SimpleBlockEntityVisualizer.builder(t).factory(Visual::new).neverSkipVanillaRender().apply();
    }

    /** Caminho acelerado. */
    private static final class Visual extends KineticBlockEntityVisual<KineticBlockEntity> {
        private RotatingInstance shaft, in;
        private final Part part = inside(blockState);

        Visual(VisualizationContext c, KineticBlockEntity be, float pt) {
            super(c, be, pt);
            if (Spin.shaft(blockState)) shaft = add(AllPartialModels.SHAFT_HALF);
            if (part != null) in = add(part.model);
            update(pt);
        }

        private RotatingInstance add(PartialModel m) {
            RotatingInstance r = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(m)).createInstance();
            r.rotateToFace(Direction.SOUTH, side(blockState)).setPosition(getVisualPosition());
            return r;
        }

        private List<RotatingInstance> parts() { return Stream.of(shaft, in).filter(Objects::nonNull).toList(); }

        @Override public void update(float pt) {
            if (shaft != null) shaft.setup(blockEntity).setChanged();
            if (in != null) in.setup(blockEntity, axis(part, blockState), part.fixed != 0 ? part.fixed : blockEntity.getSpeed()).setChanged();
        }
        @Override public void updateLight(float pt) { relight(parts().toArray(RotatingInstance[]::new)); }
        @Override protected void _delete() { parts().forEach(RotatingInstance::delete); }
        @Override public void collectCrumblingInstances(Consumer<Instance> c) { parts().forEach(c); }
    }

    /** Caminho comum. */
    public static class Renderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
        public Renderer(BlockEntityRendererProvider.Context c) { super(c); }
        @Override protected void renderSafe(T be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) { draw(be, ps, buf, light); }
    }

    static void draw(KineticBlockEntity be, PoseStack ps, MultiBufferSource buf, int light) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) return;
        BlockState s = be.getBlockState();
        var out = buf.getBuffer(RenderType.cutoutMipped());
        if (shaft(s)) KineticBlockEntityRenderer.renderRotatingBuffer(be, CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, s, side(s)), ps, out, light);
        Part in = inside(s);
        if (in == null) return;
        Axis a = axis(in, s);
        float angle = in.fixed != 0 ? AnimationTickHolder.getRenderTime(be.getLevel()) * in.fixed * 0.3f % 360 * Mth.DEG_TO_RAD : KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), a);
        KineticBlockEntityRenderer.kineticRotationTransform(CachedBuffers.partialFacing(in.model, s, side(s)), be, a, angle, light).renderInto(ps, out);
    }
}
