package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.StormCrow;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class StormCrowModel extends CreatureModel<StormCrow> {
    private final ModelPart body = bone("body"), head = bone("head"), jaw = bone("jaw"), tail = bone("tail"), legR = bone("leg_right"), legL = bone("leg_left");
    private final ModelPart fR = bone("wing_front_right"), fL = bone("wing_front_left"), bR = bone("wing_back_right"), bL = bone("wing_back_left");

    public StormCrowModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(StormCrow e, float age, float headYaw, float headPitch) {
        float tuck = Mth.clamp(e.tuck.get(pt), 0, 1), caw = e.caw.get(pt), t = age * 0.95F + e.getId();
        // quatro asas em dois tempos: quando a da frente desce, a de tras sobe
        float front = Mth.sin(t) * 0.75F * (1 - tuck), back = Mth.sin(t + 2.4F) * 0.7F * (1 - tuck);
        body.y -= 4 + Mth.sin(t - 0.6F) * 0.7F * (1 - tuck);
        body.xRot += 0.28F + e.pitch.get(pt);
        body.zRot += e.roll.get(pt);
        fR.zRot += front + tuck * 0.15F; fL.zRot -= front + tuck * 0.15F;
        bR.zRot += back; bL.zRot -= back;
        fR.yRot += tuck * 1.05F; fL.yRot -= tuck * 1.05F;
        bR.yRot += tuck * 1.25F; bL.yRot -= tuck * 1.25F;
        head.xRot += -0.28F - e.pitch.get(pt) * 0.6F - caw * 0.4F;
        head.yRot += (1 - tuck) * Mth.sin(age * 0.13F + e.getId()) * 0.3F;
        head.zRot -= e.roll.get(pt) * 0.5F;
        jaw.xRot += Math.max(0, caw) * 1.1F;
        tail.xRot += Mth.sin(age * 0.6F) * 0.08F + tuck * 0.15F - 0.12F;
        tail.zRot -= e.roll.get(pt) * 0.4F;
        legR.xRot += 0.9F * (1 - tuck) + tuck * (e.state() == StormCrow.STEAL ? -0.9F : 1.2F);
        legL.xRot += 0.9F * (1 - tuck) + tuck * (e.state() == StormCrow.STEAL ? -0.9F : 1.2F);
    }
}
