package dev.spacecraft.fuel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.fuel.FuelMachine;
import dev.spacecraft.fuel.FuelMachineEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** O que se mexe nas maquinas de combustivel: eixo, balancim, braco, valvulas, ponteiros e o nivel atras dos visores. */
public class FuelRenderer extends SafeBlockEntityRenderer<FuelMachineEntity> {
    private static final PartialModel BEAM = part("pumpjack/beam"), CRANK = part("pumpjack/crank"), ROD = part("pumpjack/rod"), CABLE = part("pumpjack/cable"),
            ARM = part("fuel_tower/arm"), BOOM = part("fuel_tower/boom"), HOSE = part("fuel_tower/hose"), VALVE = part("combustion_engine/valve");

    public FuelRenderer(BlockEntityRendererProvider.Context c) {}

    private static PartialModel part(String n) { return PartialModel.of(SpaceCraft.id("block/" + n)); }
    static void load() {}

    @Override protected void renderSafe(FuelMachineEntity e, float pt, PoseStack ms, MultiBufferSource buf, int light, int overlay) {
        FuelMachine m = e.machine;
        VertexConsumer vb = buf.getBuffer(RenderType.cutoutMipped());
        if (m.shaft != null) {
            Direction d = FuelMachine.turn(e.facing()).rotate(m.shaft);
            BlockPos out = e.getBlockPos().relative(d);
            KineticBlockEntityRenderer.renderRotatingBuffer(e, CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, e.getBlockState(), d), ms, vb, LevelRenderer.getLightColor(e.getLevel(), out));
        }
        ms.pushPose();
        // daqui em diante as medidas sao pixels da estrutura, com a frente para o norte
        ms.translate(0.5, 0, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(180 - e.facing().toYRot()));
        var c = m.cells.get(m.controller);
        ms.translate(-0.5 - c.getX(), -c.getY(), -0.5 - c.getZ());
        ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
        switch (m) {
            case PUMPJACK -> pumpjack(e, pt, ms, vb);
            case FUEL_TOWER -> tower(e, pt, ms, vb);
            case COMBUSTION_ENGINE -> engine(e, pt, ms, vb);
            default -> {}
        }
        for (FuelMachine.Gauge g : m.gauges) dial(e, g, pt, ms, vb);
        for (FuelMachine.Window w : m.windows) window(e, w, pt, ms, buf);
        ms.popPose();
    }

    /** Desenha uma peca com o pivo dela em (x, y, z) pixels; os modelos sao gravados 4 vezes menores. */
    private static void draw(FuelMachineEntity e, PartialModel p, PoseStack ms, VertexConsumer vb, double lx, double ly, double lz) {
        Vec3 w = e.point(lx, ly, lz);
        ms.pushPose();
        ms.scale(64, 64, 64);
        CachedBuffers.partial(p, e.getBlockState()).light(LevelRenderer.getLightColor(e.getLevel(), BlockPos.containing(w))).renderInto(ms, vb);
        ms.popPose();
    }

    private static void pumpjack(FuelMachineEntity e, float pt, PoseStack ms, VertexConsumer vb) {
        double a = Math.toRadians(Mth.lerp(pt, e.phaseOld, e.phase));
        // pino da manivela a 8 px do eixo (24,28,62); a biela tem 30 px e termina 24 px atras do pivo da viga (24,58,38)
        double py = 28 + 8 * Math.cos(a), pz = 62 + 8 * Math.sin(a);
        double t = 0;
        for (int i = 0; i < 6; i++) { // acha o angulo da viga em que a biela mede 30
            double y = 58 - 24 * Math.sin(t), z = 38 + 24 * Math.cos(t), dy = y - py, dz = z - pz, f = Math.hypot(dy, dz) - 30;
            double g = (dy * -24 * Math.cos(t) + dz * -24 * Math.sin(t)) / Math.hypot(dy, dz);
            t -= f / g;
        }
        double by = 58 - 24 * Math.sin(t), bz = 38 + 24 * Math.cos(t);
        ms.pushPose();
        ms.translate(24, 58, 38);
        ms.mulPose(Axis.XP.rotation((float) t));
        draw(e, BEAM, ms, vb, 24, 66, 38);
        ms.popPose();
        ms.pushPose();
        ms.translate(24, 28, 62);
        ms.mulPose(Axis.XP.rotation((float) a));
        draw(e, CRANK, ms, vb, 24, 34, 62);
        ms.popPose();
        ms.pushPose();
        ms.translate(24, py, pz);
        ms.mulPose(Axis.XP.rotation((float) Math.atan2(bz - pz, by - py)));
        draw(e, ROD, ms, vb, 24, 50, 62);
        ms.popPose();
        ms.pushPose();
        ms.translate(24, 58 + 28 * t, 8);
        draw(e, CABLE, ms, vb, 24, 40, 8);
        ms.popPose();
    }

    private static void tower(FuelMachineEntity e, float pt, PoseStack ms, VertexConsumer vb) {
        float a = Mth.lerp(pt, e.armOld, e.arm), h = Mth.lerp(pt, e.hoseOld, e.hose) * 16;
        ms.pushPose();
        ms.translate(24, 92, 36);
        ms.mulPose(Axis.YP.rotationDegrees(-a));
        draw(e, ARM, ms, vb, 24, 104, 36);
        float out = Mth.lerp(pt, e.boomOld, e.boom) * 16;
        ms.translate(0, 0, -out);
        draw(e, BOOM, ms, vb, 24, 104, 0);
        ms.translate(0, -4, -56);
        // a mangueira desce em gomos: cada um some dentro da ponta do braco quando recolhe
        for (float y = h; y > -0.01f; y -= 13) {
            ms.pushPose();
            ms.translate(0, -y, 0);
            draw(e, HOSE, ms, vb, 24, 104, 0);
            ms.popPose();
        }
        ms.popPose();
    }

    private static void engine(FuelMachineEntity e, float pt, PoseStack ms, VertexConsumer vb) {
        float a = Mth.lerp(pt, e.phaseOld, e.phase);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            float x = 24 + s * 9, z = 9 + 15 * i;
            double up = 1 + Math.sin(Math.toRadians(a + i * 120 + (s > 0 ? 60 : 0)));
            ms.pushPose();
            ms.translate(x, 17, z);
            ms.mulPose(Axis.ZP.rotationDegrees(-22.5f * s));
            ms.translate(0, 15.2 + up, 0);
            draw(e, VALVE, ms, vb, x, 40, z);
            ms.popPose();
        }
    }

    /** Ponteiro do relogio da caldeira do Create, com a mesma volta de 145 graus. */
    private static void dial(FuelMachineEntity e, FuelMachine.Gauge g, float pt, PoseStack ms, VertexConsumer vb) {
        float v = Mth.lerp(pt, e.levelOld[g.tank()], e.level[g.tank()]);
        ms.pushPose();
        face(ms, g.face(), g.plane(), g.y() - 2, g.x());
        ms.translate(3.1, 0, 0);
        ms.mulPose(Axis.XP.rotationDegrees(-145 * Mth.clamp(v, 0, 1) + 90));
        ms.scale(16, 16, 16);
        ms.translate(-16.5 / 16, -6 / 16.0, -0.5);
        int l = LevelRenderer.getLightColor(e.getLevel(), BlockPos.containing(at(e, g.face(), g.plane(), g.y(), g.x(), 8)));
        CachedBuffers.partial(AllPartialModels.BOILER_GAUGE_DIAL, e.getBlockState()).light(l).renderInto(ms, vb);
        ms.popPose();
    }

    /** Leva a origem para o ponto da face; x+ passa a sair da parede. */
    private static void face(PoseStack ms, Direction f, float plane, float y, float across) {
        if (f.getAxis() == Direction.Axis.X) ms.translate(plane, y, across); else ms.translate(across, y, plane);
        ms.mulPose(Axis.YP.rotationDegrees(switch (f) { case WEST -> 180; case NORTH -> 90; case SOUTH -> -90; default -> 0; }));
    }
    private static Vec3 at(FuelMachineEntity e, Direction f, float plane, float y, float across, float out) {
        return f.getAxis() == Direction.Axis.X ? e.point(plane + f.getStepX() * out, y, across) : e.point(across, y, plane + f.getStepZ() * out);
    }

    private static void window(FuelMachineEntity e, FuelMachine.Window w, float pt, PoseStack ms, MultiBufferSource buf) {
        var f = e.tanks[w.tank()].getFluid();
        float v = Mth.lerp(pt, e.levelOld[w.tank()], e.level[w.tank()]);
        if (f.isEmpty() || v < 0.004f) return;
        float h = Math.max(1, v * w.height()), in = 0.05f, out = 0.6f;
        int l = LevelRenderer.getLightColor(e.getLevel(), BlockPos.containing(at(e, w.face(), w.plane(), w.y() + 8, w.x(), 8)));
        float p0 = w.plane(), s = w.face().getAxisDirection().getStep();
        float a = Math.min(p0 + s * in, p0 + s * out), b = Math.max(p0 + s * in, p0 + s * out);
        ms.pushPose();
        ms.scale(16, 16, 16);
        if (w.face().getAxis() == Direction.Axis.X) NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(f, a / 16, w.y() / 16, (w.x() - 4) / 16, b / 16, (w.y() + h) / 16, (w.x() + 4) / 16, buf, ms, l, false, false);
        else NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(f, (w.x() - 4) / 16, w.y() / 16, a / 16, (w.x() + 4) / 16, (w.y() + h) / 16, b / 16, buf, ms, l, false, false);
        ms.popPose();
    }

    @Override public boolean shouldRenderOffScreen(FuelMachineEntity e) { return true; }
    @Override public int getViewDistance() { return 128; }
}
