package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.IceScarab;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class IceScarabModel extends CreatureModel<IceScarab> {
    private final ModelPart body = bone("body"), head = bone("head"), shellR = bone("shell_right"), shellL = bone("shell_left");
    private final ModelPart[] right = bones("leg_right_", 1, 3), left = bones("leg_left_", 1, 3);
    private final ModelPart[] shinR = {bone("leg_right_1_lower"), bone("leg_right_2_lower"), bone("leg_right_3_lower")}, shinL = {bone("leg_left_1_lower"), bone("leg_left_2_lower"), bone("leg_left_3_lower")};

    public IceScarabModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    @Override
    protected void pose(IceScarab e, float age, float headYaw, float headPitch) {
        float push = Mth.clamp(e.push.get(pt), 0, 1.1F), open = Math.max(0, e.shell.get(pt)), lunge = e.lunge.get(pt);
        float walk = e.gait(pt) * 9, move = Mth.clamp(e.pace.get(pt) * 14, 0, 1);
        // de costas, cabeca baixa e as patas de tras subindo na bola
        body.xRot += push * 0.42F - lunge * 0.3F;
        body.y += -push * 1.5F + Math.abs(Mth.sin(walk)) * 0.25F * move;
        body.z -= lunge * 3;
        body.zRot += Mth.sin(walk) * 0.05F * move;
        head.xRot -= push * 0.15F + lunge * 0.4F;
        head.yRot += Mth.sin(age * 0.12F) * 0.12F + headYaw * 0.3F;
        float buzz = open * (0.5F + Mth.sin(age * 3.1F) * 0.12F);
        shellR.zRot += buzz; shellL.zRot -= buzz;
        shellR.yRot += buzz * 0.5F; shellL.yRot -= buzz * 0.5F;
        for (int i = 0; i < 3; i++) {
            float a = (push > 0.5F ? -walk : walk) + i * 2.09F, b = a + Mth.PI, back = i == 2 ? push : 0;
            right[i].yRot += Mth.sin(a) * 0.45F * move * (1 - back) + back * 0.5F;
            left[i].yRot -= Mth.sin(b) * 0.45F * move * (1 - back) + back * 0.5F;
            float ra = Math.max(0, Mth.cos(a)) * 0.35F * move, la = Math.max(0, Mth.cos(b)) * 0.35F * move;
            right[i].zRot += ra + back * (0.45F + 0.3F * Mth.sin(a));
            left[i].zRot -= la + back * (0.45F + 0.3F * Mth.sin(b));
            shinR[i].zRot -= back * 0.1F - ra * 0.3F;
            shinL[i].zRot += back * 0.1F - la * 0.3F;
        }
    }
}
