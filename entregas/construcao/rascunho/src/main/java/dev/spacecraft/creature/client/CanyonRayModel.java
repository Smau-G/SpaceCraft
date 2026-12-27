package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.CanyonRay;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class CanyonRayModel extends CreatureModel<CanyonRay> {
    private final ModelPart head = bone("head");
    private final ModelPart[] left = bones("wing_left_", 1, 3), right = bones("wing_right_", 1, 3), tail = bones("tail_", 1, 3);

    public CanyonRayModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(CanyonRay e, float age, float headYaw, float headPitch) {
        float beat = Mth.lerp(pt, e.beatO, e.beat), on = Mth.clamp(e.perch.get(pt), 0, 1), amp = (0.10F + 0.34F * e.effort.get(pt)) * (1 - on * 0.85F);
        float turn = Mth.clamp(e.turn.get(pt) * 0.05F, -0.35F, 0.35F), climb = e.pitch.get(pt);
        head.xRot += climb * 0.25F;
        head.yRot += turn * 0.5F;
        root.y -= Mth.sin(beat - 0.6F) * 1.4F * amp;
        for (int i = 0; i < 3; i++) {
            // cada parte da asa atrasa um pouco: a onda corre do corpo para a ponta e da frente para tras
            float w = Mth.sin(beat - i * 0.95F) * amp * (0.8F + 0.35F * i), lag = Mth.cos(beat - i * 0.95F) * amp * 0.35F;
            left[i].zRot += w;
            right[i].zRot -= w;
            left[i].xRot += lag;
            right[i].xRot += lag;
            // na curva a asa de dentro encolhe
            left[i].zRot += Math.max(0, turn) * 0.25F;
            right[i].zRot += Math.min(0, turn) * 0.25F;
        }
        for (int i = 0; i < 3; i++) {
            tail[i].yRot += turn * 0.6F + Mth.sin(age * 0.09F - i * 0.8F + e.getId()) * (0.07F + 0.03F * i);
            tail[i].xRot += Mth.sin(beat - 1.6F - i * 0.7F) * (0.05F + 0.25F * amp) * (1 - on) - climb * 0.18F;
        }
    }
}
