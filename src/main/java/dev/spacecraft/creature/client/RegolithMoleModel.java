package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.RegolithMole;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class RegolithMoleModel extends CreatureModel<RegolithMole> {
    private final ModelPart body = bone("body"), head = bone("head"), star = bone("star"), tail = bone("tail"), armR = bone("arm_right"), armL = bone("arm_left"), clawR = bone("claw_right"), clawL = bone("claw_left");
    private final ModelPart[] ray = bones("star_", 1, 6);

    public RegolithMoleModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(RegolithMole e, float age, float headYaw, float headPitch) {
        float up = Mth.clamp(e.up.get(pt), 0, 1.1F), open = e.star.get(pt), dig = Mth.clamp(e.dig.get(pt), 0, 1);
        // sai de focinho para cima, como quem sobe num poco, e so depois deita o corpo
        float rear = Mth.clamp((1 - up) / 0.62F, 0, 1), bury = Mth.clamp((0.38F - up) / 0.38F, 0, 1), sniff = rear * (1 - bury);
        body.xRot -= rear * 1.3F;
        body.y += rear * 8 + bury * 17;
        body.z += rear * 3;
        body.zRot += Mth.sin(age * 0.9F) * 0.08F * dig;
        float walk = e.gait(pt) * 7, move = Mth.clamp(e.pace.get(pt) * 14, 0, 1) * (1 - rear);
        body.y += Math.abs(Mth.sin(walk)) * 0.5F * move;
        body.yRot += Mth.sin(walk) * 0.1F * move;
        head.yRot += Mth.sin(age * 0.23F) * 0.3F * sniff + headYaw * 0.4F * (1 - rear);
        head.xRot += Mth.sin(age * 0.31F) * 0.2F * sniff;
        star.zRot += Mth.sin(age * 0.16F) * 0.15F;
        // os seis dedos do focinho tateiam cada um no seu tempo
        for (int i = 0; i < 6; i++) ray[i].xRot += Mth.clamp(1 - open, -0.2F, 1) * 1.15F + Mth.sin(age * 0.8F + i * 1.7F) * 0.16F * (0.3F + open);
        float row = Mth.sin(age * 0.8F) * dig;
        armR.yRot += Mth.sin(walk) * 0.6F * move + row * 0.7F;
        armL.yRot += Mth.sin(walk) * 0.6F * move + row * 0.7F;
        armR.zRot += Math.max(0, Mth.cos(walk)) * 0.35F * move;
        armL.zRot -= Math.max(0, -Mth.cos(walk)) * 0.35F * move;
        clawR.xRot += row * 0.4F;
        clawL.xRot -= row * 0.4F;
        tail.yRot += Mth.sin(age * 0.2F) * 0.25F + Mth.sin(walk) * 0.3F * move;
    }
}
