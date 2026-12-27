package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.PressureGolem;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class PressureGolemModel extends CreatureModel<PressureGolem> {
    private final ModelPart body = bone("torso"), top = bone("torso_upper"), head = bone("head"), eye = bone("eye");
    private final ModelPart armL = bone("arm_left"), armR = bone("arm_right"), fistL = bone("fist_left"), fistR = bone("fist_right"), legL = bone("leg_left"), legR = bone("leg_right");

    public PressureGolemModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(PressureGolem e, float age, float headYaw, float headPitch) {
        float arms = e.arms.get(pt), up = Math.max(0, arms), down = Math.max(0, -arms), crush = e.crush.get(pt) + e.step.get(pt) * 0.35F, crack = e.crack.get(pt);
        float walk = e.gait(pt) * Mth.PI / 0.75F, move = Mth.clamp(e.pace.get(pt) * 14, 0, 1), sway = Mth.sin(walk) * move;
        float breath = Mth.sin(age * 0.05F) * 0.012F;
        scale(body, 1 + crush * 0.12F - breath, 1 - crush * 0.18F + breath);
        // peso: o corpo tomba para o pe que apoia
        body.zRot += sway * 0.10F;
        body.xRot += -up * 0.22F + down * 0.30F;
        body.y += Math.max(0, crush) * 1.5F;
        legL.xRot += sway * 0.55F;
        legR.xRot -= sway * 0.55F;
        legL.y -= Math.max(0, Mth.cos(walk)) * 1.2F * move;
        legR.y -= Math.max(0, -Mth.cos(walk)) * 1.2F * move;
        armL.xRot += -sway * 0.35F - up * 2.6F - down * 1.05F;
        armR.xRot += sway * 0.35F - up * 2.6F - down * 1.05F;
        armL.zRot -= up * 0.25F;
        armR.zRot += up * 0.25F;
        fistL.xRot += -up * 0.35F + down * 0.5F;
        fistR.xRot += -up * 0.35F + down * 0.5F;
        head.yRot += Mth.clamp(headYaw, -0.5F, 0.5F);
        head.xRot += up * 0.15F - down * 0.2F;
        // rachado, a metade de cima escorrega e treme
        top.zRot += crack * 0.12F + crack * Mth.sin(age * 1.1F) * 0.015F;
        top.x += crack * 0.9F;
        top.y -= crack * 0.6F;
        eye.x += Mth.sin(age * 0.04F + e.getId()) * 1.2F;
        eye.yScale = (age + e.getId() * 7) % 110 < 4 ? 0.2F : 1 + up * 0.6F;
    }
}
