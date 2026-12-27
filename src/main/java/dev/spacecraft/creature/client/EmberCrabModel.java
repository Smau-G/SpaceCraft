package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.EmberCrab;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class EmberCrabModel extends CreatureModel<EmberCrab> {
    private final ModelPart body = bone("body"), shell = bone("shell"), eyeL = bone("eye_left"), eyeR = bone("eye_right");
    private final ModelPart clawL = bone("arm_left"), clawR = bone("arm_right"), pincerL = bone("pincer_left"), pincerR = bone("pincer_right");
    private final ModelPart[] legL = bones("leg_left_", 1, 3), legR = bones("leg_right_", 1, 3);
    private final ModelPart[] shinL = {bone("leg_left_1_lower"), bone("leg_left_2_lower"), bone("leg_left_3_lower")}, shinR = {bone("leg_right_1_lower"), bone("leg_right_2_lower"), bone("leg_right_3_lower")};

    public EmberCrabModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(EmberCrab e, float age, float headYaw, float headPitch) {
        float shut = Mth.clamp(e.shell.get(pt), 0, 1.1F), pinch = e.pinch.get(pt), chew = e.chew.get(pt), move = Mth.clamp(e.pace.get(pt) * 9, 0, 1) * (1 - Math.min(1, shut));
        float walk = e.gait(pt) * 4.6F, breath = Mth.sin(age * 0.08F + e.getId()) * 0.25F;
        // fechado, encosta a barriga no chao e as placas descem sobre as patas
        body.y += shut * 2.6F + breath * (1 - shut) + Math.abs(Mth.sin(walk)) * 0.4F * move;
        body.zRot += Mth.sin(walk) * 0.04F * move;
        // a casca abre um dedo para comer e desce de vez para se fechar
        shell.xRot += -0.05F - chew * 0.05F - breath * 0.03F + shut * 0.12F;
        shell.y += shut * 1.4F;
        for (int i = 0; i < 3; i++) {
            // tres pares em onda: quem esta do lado da frente puxa, o outro empurra
            float a = walk + i * 2.09F, lift = Math.max(0, Mth.cos(a)) * move, reach = Mth.sin(a) * 0.42F * move;
            float b = a + Mth.PI, liftR = Math.max(0, Mth.cos(b)) * move, reachR = Mth.sin(b) * 0.42F * move;
            legL[i].zRot += -lift * 0.35F + reach - shut * 0.5F;
            shinL[i].zRot += lift * 0.25F - reach * 0.8F + shut * 1.5F;
            legR[i].zRot -= -liftR * 0.35F + reachR - shut * 0.5F;
            shinR[i].zRot -= liftR * 0.25F - reachR * 0.8F + shut * 1.5F;
        }
        float nibble = Mth.sin(age * 0.5F) * chew, idle = Mth.sin(age * 0.06F + e.getId()) * 0.06F;
        clawL.yRot += shut * 0.9F - pinch * 0.7F + idle + chew * 0.5F;
        clawR.yRot -= shut * 0.9F - pinch * 0.7F + idle + chew * 0.5F;
        clawL.xRot += -Math.max(0, pinch) * 0.5F + pinch * 0.2F + Math.max(0, nibble) * 0.5F;
        clawR.xRot += -Math.max(0, pinch) * 0.5F + pinch * 0.2F + Math.max(0, -nibble) * 0.5F;
        clawL.z -= Math.max(0, pinch) * 4;
        clawR.z -= Math.max(0, pinch) * 4;
        // abre no preparo, fecha de estalo no golpe
        float open = Math.max(0, -pinch) * 1.4F + 0.12F + idle;
        pincerL.xRot -= open + Math.max(0, nibble) * 0.4F;
        pincerR.xRot -= open + Math.max(0, -nibble) * 0.4F;
        eyeL.y += shut * 2.2F;
        eyeR.y += shut * 2.2F;
        eyeL.xRot += Mth.sin(age * 0.09F) * 0.15F;
        eyeR.xRot += Mth.sin(age * 0.09F + 1.4F) * 0.15F;
    }
}
