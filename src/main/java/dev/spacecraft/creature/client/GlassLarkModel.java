package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.GlassLark;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class GlassLarkModel extends CreatureModel<GlassLark> {
    private final ModelPart body = bone("body"), head = bone("head"), tail = bone("tail"), legR = bone("leg_right"), legL = bone("leg_left");
    private final ModelPart[] right = bones("blade_right_", 1, 2), left = bones("blade_left_", 1, 2);

    public GlassLarkModel(ModelPart root) { super(root, RenderType::entityTranslucentCull); }

    @Override
    protected void pose(GlassLark e, float age, float headYaw, float headPitch) {
        float open = e.blades.get(pt), dip = e.dip.get(pt), tilt = e.tilt.get(pt), folded = Mth.clamp(1 - open, 0, 1.35F);
        float air = e.state() == GlassLark.DART || e.state() == GlassLark.FLOCK ? 1 : 0;
        // lancada, vira uma agulha: corpo reto, pernas para tras, girando no proprio eixo
        body.y += dip * 1.4F - air * 2;
        body.xRot += air * 0.24F - tilt * 0.9F + dip * 0.18F;
        body.zRot += Mth.lerp(pt, e.spinO, e.spin);
        float flap = open > 0.5F ? Mth.sin(age * 0.45F + e.getId()) * 0.35F : 0;
        for (int i = 0; i < 2; i++) {
            float k = i == 0 ? 1 : 0.8F, shiver = Mth.sin(age * 2.2F + i) * 0.03F * Math.max(0, dip);
            right[i].yRot += folded * 0.95F * k;
            left[i].yRot -= folded * 0.95F * k;
            right[i].zRot += flap * k - folded * 0.28F + shiver;
            left[i].zRot -= flap * k - folded * 0.28F + shiver;
        }
        legR.xRot += air * 1.4F - dip * 0.5F;
        legL.xRot += air * 1.4F - dip * 0.5F;
        legR.y -= Math.max(0, dip) * 1.2F;
        legL.y -= Math.max(0, dip) * 1.2F;
        // olha em volta aos estalos, como passaro
        float peck = (age * 0.05F + e.getId() * 0.37F), step = Mth.floor(peck), a = Mth.sin(step * 12.9898F) * 0.8F, b = Mth.sin((step + 1) * 12.9898F) * 0.8F;
        head.yRot += (1 - air) * Mth.lerp(Mth.clamp((peck - step) * 6 - 5, 0, 1), a, b);
        head.xRot -= air * 0.1F;
        tail.xRot += (1 - air) * Math.max(0, Mth.sin(age * 0.35F)) * 0.12F + dip * 0.3F + air * 0.17F;
    }
}
