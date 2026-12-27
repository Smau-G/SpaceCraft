package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.TubeStalker;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class TubeStalkerModel extends CreatureModel<TubeStalker> {
    private final ModelPart body = bone("body"), head = bone("head"), abdomen = bone("abdomen"), fangL = bone("fang_left"), fangR = bone("fang_right");
    private final ModelPart[] left = bones("leg_left_", 1, 3), right = bones("leg_right_", 1, 3);
    private final ModelPart[] leftLow = {bone("leg_left_1_lower"), bone("leg_left_2_lower"), bone("leg_left_3_lower")};
    private final ModelPart[] rightLow = {bone("leg_right_1_lower"), bone("leg_right_2_lower"), bone("leg_right_3_lower")};

    public TubeStalkerModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(TubeStalker e, float age, float headYaw, float headPitch) {
        float phase = e.gait(pt) * Mth.TWO_PI / 1.5F, amp = Mth.clamp(e.pace.get(pt) * 9, 0, 1), crouch = e.crouch.get(pt), spread = e.spread.get(pt), glow = e.glow.get(pt);
        float turn = Mth.clamp(e.turn.get(pt) * 0.03F, -0.4F, 0.4F), idle = age * 0.07F + e.getId();
        float dip = crouch * 2.5F + Mth.sin(idle) * 0.25F - Mth.sin(phase * 2) * 0.35F * amp;
        body.y += dip; head.y += dip; abdomen.y += dip;
        body.zRot += Mth.sin(phase) * 0.05F * amp;
        head.yRot += Mth.clamp(headYaw, -0.7F, 0.7F) * 0.6F + turn;
        head.xRot += headPitch * 0.4F + crouch * 0.25F;
        abdomen.yRot -= turn * 1.4F + Mth.sin(phase) * 0.06F * amp;
        abdomen.xRot += Mth.sin(idle * 0.9F) * 0.04F - spread * 0.35F + crouch * 0.2F;
        float bite = Mth.sin(attackTime * Mth.PI), tremble = crouch * Mth.sin(age * 2.4F) * 0.05F;
        fangL.zRot -= 0.2F * glow + bite * 0.5F + tremble;
        fangR.zRot += 0.2F * glow + bite * 0.5F + tremble;
        head.xRot -= bite * 0.4F;
        for (int i = 0; i < 3; i++) for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1 : -1;
            // onda que corre de tras para a frente, com os dois lados alternados
            float p = phase - i * 2.1F + (s == 0 ? 0 : Mth.PI), swing = Mth.cos(p) * 0.42F * amp, lift = Math.max(0, Mth.sin(p)) * 0.5F * amp;
            float tap = i == 0 && amp < 0.1F ? Math.max(0, Mth.sin(idle * 1.7F + s * 2.6F) - 0.75F) * 1.2F : 0;
            ModelPart up = s == 0 ? left[i] : right[i], low = s == 0 ? leftLow[i] : rightLow[i];
            up.y += dip * 0.8F;
            up.yRot += side * swing + side * (1 - i) * 0.25F * spread;
            up.zRot -= side * (lift + tap + 0.45F * spread + 0.35F * crouch) + side * tremble;
            low.zRot += side * (lift * 0.8F - 0.55F * spread + 0.55F * crouch);
        }
    }
}
