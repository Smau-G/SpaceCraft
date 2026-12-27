package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.client.model.SparrowModel;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;

/** A Pardal: casco, brilho e fogo. */
final class SparrowShip implements ShipModel {
    private static final float RAD = (float) (Math.PI / 180);
    private static SparrowModel<ShipEntity> model;
    /** Do casco ate cada bocal, na ordem em que as transformacoes se somam. */
    private static List<ModelPart> left, right;
    private static final List<List<ModelPart>> VTOL = new ArrayList<>();

    private static SparrowModel<ShipEntity> model() {
        if (model != null) return model;
        SparrowModel<ShipEntity> m = new SparrowModel<>(SparrowModel.createBodyLayer().bakeRoot());
        left = List.of(m.root(), m.hull, m.engineLeft, m.nozzleMainLeft, m.flameLeft);
        right = List.of(m.root(), m.hull, m.engineRight, m.nozzleMainRight, m.flameRight);
        VTOL.add(List.of(m.root(), m.hull, m.nozzleVtol1, m.flameVtol1));
        VTOL.add(List.of(m.root(), m.hull, m.nozzleVtol2, m.flameVtol2));
        VTOL.add(List.of(m.root(), m.hull, m.nozzleVtol3, m.flameVtol3));
        VTOL.add(List.of(m.root(), m.hull, m.nozzleVtol4, m.flameVtol4));
        return model = m;
    }

    @Override public void draw(PoseStack ps, MultiBufferSource buf, int light, ShipPose p, CompoundTag parts) {
        SparrowModel<ShipEntity> m = model();
        ps.pushPose();
        // ModelPart tem o y para baixo e o chao em 24 px; a sola da nave fica 1,6 abaixo do pivo
        ps.scale(-1, -1, 1);
        ps.translate(0, 1.6 - 1.5, 0);
        animate(m, p);
        m.root().render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(SparrowModel.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        if (p.lights) m.root().render(ps, buf.getBuffer(RenderType.eyes(SparrowModel.GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        Flames.jets(ps, buf, left, right, VTOL, p);
        ps.popPose();
    }

    /** O eixo x do modelo aponta para a esquerda, entao os sinais de arfagem e guinada saem trocados. */
    private static void animate(SparrowModel<ShipEntity> m, ShipPose p) {
        m.root().getAllParts().forEach(ModelPart::resetPose);
        float in = 1 - p.gear * p.gear * (3 - 2 * p.gear), up = p.gearSquash * 4.5F;
        m.gearFront.xRot += in * 105 * RAD;
        m.gearLeft.zRot += in * 108 * RAD;
        m.gearRight.zRot -= in * 108 * RAD;
        m.gearFront.visible = m.gearLeft.visible = m.gearRight.visible = in < 0.98F;
        m.gearFrontLower.y -= up + in * 5;
        m.gearLeftLower.y -= up + in * 5;
        m.gearRightLower.y -= up + in * 5;
        m.canopy.xRot -= (1 - p.canopy) * 62 * RAD;
        m.ladder.visible = p.gear > 0.98F && p.mainThrust + p.verticalThrust < 0.02F;
        m.flapLeft.xRot -= (p.pitch * 24 + p.roll * 20) * RAD;
        m.flapRight.xRot -= (p.pitch * 24 - p.roll * 20) * RAD;
        for (ModelPart n : new ModelPart[] {m.nozzleMainLeft, m.nozzleMainRight}) {
            n.xRot += p.pitch * 9 * RAD;
            n.yRot -= p.yaw * 9 * RAD;
        }
    }
}
