package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.SailCrab;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class SailCrabModel extends CreatureModel<SailCrab> {
    private final ModelPart body = bone("body"), sail = bone("sail"), eyeR = bone("eye_right"), eyeL = bone("eye_left"), clawR = bone("claw_right"), clawL = bone("claw_left");
    private final ModelPart[] right = bones("leg_right_", 1, 3), left = bones("leg_left_", 1, 3);

    public SailCrabModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    @Override
    protected void pose(SailCrab e, float age, float headYaw, float headPitch) {
        float sink = Mth.clamp(e.sink.get(pt), 0, 1), fill = Mth.clamp(e.fill.get(pt), 0, 1.4F), walk = e.gait(pt) * 9, move = Mth.clamp(e.pace.get(pt) * 14, 0, 1);
        // enterrado, sobra so a ponta da vela dobrada
        body.y += sink * 7.5F - fill * 0.6F * move + Math.abs(Mth.sin(walk)) * 0.4F * move;
        body.xRot += Mth.sin(age * 0.9F) * 0.05F * sink * (1 - sink) * 4;
        body.zRot += Mth.sin(walk * 0.5F) * 0.1F * move;
        sail.yRot += e.trim.get(pt) * (1 - sink) - 0.31F;
        sail.xRot += fill * 0.28F + Mth.sin(age * 1.3F) * 0.05F * fill + sink * 1.25F;
        // a vela estufa: mais larga cheia, murcha parada
        sail.xScale = 0.86F + fill * 0.16F;
        float up = Mth.sin(age * 0.08F + e.getId()) * 0.14F;
        eyeR.xRot += up; eyeL.xRot -= up;
        eyeR.y += sink * 1.5F; eyeL.y += sink * 1.5F;
        clawR.yRot += sink * 0.7F + Mth.sin(age * 0.11F) * 0.12F; clawL.yRot -= sink * 0.7F + Mth.sin(age * 0.11F + 1) * 0.12F;
        for (int i = 0; i < 3; i++) {
            float a = walk + i * 2.1F, b = a + Mth.PI;
            // so tocam o chao para corrigir o rumo
            right[i].zRot += Math.max(0, Mth.cos(a)) * 0.55F * move + sink * 0.5F;
            left[i].zRot -= Math.max(0, Mth.cos(b)) * 0.55F * move + sink * 0.5F;
            right[i].yRot += Mth.sin(a) * 0.3F * move; left[i].yRot -= Mth.sin(b) * 0.3F * move;
        }
    }
}
