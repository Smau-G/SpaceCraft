package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.FrostShrimp;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class FrostShrimpModel extends CreatureModel<FrostShrimp> {
    private final ModelPart[] seg = bones("segment_", 1, 5), right = bones("leg_right_", 1, 5), left = bones("leg_left_", 1, 5);
    private final ModelPart fan = bone("tail_fan"), antR = bone("antenna_right"), antL = bone("antenna_left");

    public FrostShrimpModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    @Override
    protected void pose(FrostShrimp e, float age, float headYaw, float headPitch) {
        float flick = e.flick.get(pt), size = Mth.clamp(e.size.get(pt), 0.1F, 1), walk = age * 1.5F, move = Mth.clamp(e.pace.get(pt) * 14, 0, 1);
        root.xScale = root.yScale = root.zScale = size;
        root.y += 24 * (1 - size);
        // a cauda estala para baixo e joga o corpo para a frente
        for (int i = 1; i < 5; i++) seg[i].xRot -= flick * 0.42F - Mth.sin(age * 0.12F - i * 0.6F) * 0.03F;
        seg[0].xRot += flick * 0.25F;
        fan.xRot -= flick * 0.4F;
        fan.xScale = 1 + Math.max(0, -flick) * 0.6F;
        for (int i = 0; i < 5; i++) {
            float a = walk - i * 1.1F;
            right[i].xRot += Mth.sin(a) * (0.12F + 0.5F * move); left[i].xRot += Mth.sin(a + Mth.PI) * (0.12F + 0.5F * move);
        }
        antR.yRot += Mth.sin(age * 0.21F) * 0.25F; antL.yRot += Mth.sin(age * 0.25F + 1) * 0.25F;
        antR.xRot += flick * 0.5F; antL.xRot += flick * 0.5F;
    }
}
