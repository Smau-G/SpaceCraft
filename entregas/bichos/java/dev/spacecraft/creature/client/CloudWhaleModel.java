package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.CloudWhale;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** O corpo todo entra na onda: ela nasce na cabeca e cresce ate a cauda. */
public final class CloudWhaleModel extends CreatureModel<CloudWhale> {
    private final ModelPart jaw = bone("jaw"), head = bone("head");
    private final ModelPart finL = bone("fin_left_1"), finR = bone("fin_right_1"), tipL = bone("fin_left_2"), tipR = bone("fin_right_2"), flukeL = bone("fluke_left"), flukeR = bone("fluke_right");
    private final ModelPart[] tail = bones("tail_", 1, 3), baleenL = bones("baleen_left_", 1, 4), baleenR = bones("baleen_right_", 1, 4);

    public CloudWhaleModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    @Override
    protected void pose(CloudWhale e, float age, float headYaw, float headPitch) {
        float s = e.stroke(pt), song = e.song.get(pt), pitch = e.pitch.get(pt), bend = Mth.clamp(e.turn.get(pt) * 0.09F, -0.3F, 0.3F);
        // o dorso mexe pouco, para quem esta em pe nele; a cauda leva a onda
        head.xRot += Mth.sin(s + 0.9F) * 0.035F - song * 0.05F;
        head.yRot -= bend * 0.5F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += Mth.sin(s - 0.55F * (i + 1)) * (0.08F + 0.06F * i) - pitch * 0.08F;
            tail[i].yRot += bend * 0.6F;
        }
        float lash = Mth.sin(s - 2.9F) * 0.32F;
        flukeL.xRot += lash;
        flukeR.xRot += lash;
        float flap = Mth.sin(s * 0.5F) * 0.22F, late = Mth.sin(s * 0.5F - 0.8F) * 0.25F;
        finL.zRot += flap + 0.05F;
        finR.zRot -= flap + 0.05F;
        tipL.zRot += late;
        tipR.zRot -= late;
        finL.yRot += pitch * 0.5F;
        finR.yRot -= pitch * 0.5F;
        jaw.xRot += 0.05F + Mth.sin(age * 0.03F) * 0.03F + song * (0.16F + Mth.sin(age * 0.5F) * 0.02F);
        for (int i = 0; i < baleenL.length; i++) {
            float drag = Mth.sin(age * 0.05F - i * 0.5F) * 0.08F + 0.10F, sway = Mth.sin(age * 0.037F + i) * 0.05F;
            baleenL[i].xRot += drag;
            baleenR[i].xRot += drag;
            baleenL[i].zRot += sway + bend * 0.4F;
            baleenR[i].zRot += -sway + bend * 0.4F;
        }
    }
}
