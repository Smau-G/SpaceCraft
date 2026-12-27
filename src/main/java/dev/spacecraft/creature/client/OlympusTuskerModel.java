package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.OlympusTusker;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class OlympusTuskerModel extends CreatureModel<OlympusTusker> {
    private final ModelPart body = bone("body"), head = bone("head"), tail = bone("tail"), earR = bone("ear_right"), earL = bone("ear_left");
    private final ModelPart[] trunk = bones("trunk_", 1, 4), leg = {bone("leg_front_right"), bone("leg_back_left"), bone("leg_front_left"), bone("leg_back_right")};
    private final ModelPart upR = bone("tusk_upper_right_1"), upL = bone("tusk_upper_left_1"), loR = bone("tusk_lower_right_1"), loL = bone("tusk_lower_left_1");

    public OlympusTuskerModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(OlympusTusker e, float age, float headYaw, float headPitch) {
        float clash = e.clash.get(pt), lean = Mth.clamp(e.lean.get(pt), 0, 1.1F), daze = Mth.clamp(e.daze.get(pt), 0, 1), scrape = Mth.clamp(e.scrape.get(pt), 0, 1);
        float walk = e.gait(pt) * Mth.lerp(lean, 1.55F, 1.1F), move = Mth.clamp(e.pace.get(pt) * 22, 0, 1), breath = Mth.sin(age * 0.045F + e.getId());
        // o peso passa de um lado para o outro a cada passo
        body.y += breath * 0.3F - Math.abs(Mth.sin(walk)) * (0.8F + lean * 1.6F) * move + daze * 3;
        body.zRot += Mth.sin(walk) * 0.035F * move + Mth.sin(age * 0.11F) * 0.07F * daze;
        body.xRot += lean * (0.07F + Mth.cos(walk * 2) * 0.05F * move);
        head.xRot += lean * 0.5F + daze * (0.4F + Mth.sin(age * 0.13F) * 0.1F) + scrape * (0.35F + Mth.sin(age * 0.26F) * 0.22F) - clash * 0.45F + Mth.sin(walk * 2) * 0.03F * move;
        head.yRot += Mth.sin(age * 0.03F + e.getId()) * 0.12F * (1 - lean) + scrape * Mth.sin(age * 0.13F) * 0.25F + daze * Mth.sin(age * 0.17F) * 0.35F;
        // as presas abrem e batem uma na outra
        upR.yRot -= clash * 0.45F; upL.yRot += clash * 0.45F; loR.yRot += clash * 0.35F; loL.yRot -= clash * 0.35F;
        for (int i = 0; i < 4; i++) {
            trunk[i].xRot += -lean * 0.35F + Mth.sin(age * 0.06F - i * 0.7F) * 0.06F * (1 + i * 0.3F) + scrape * 0.12F - Math.max(0, clash) * 0.3F;
            trunk[i].zRot += Mth.sin(age * 0.045F - i * 0.6F) * 0.05F + Mth.sin(walk - i * 0.5F) * 0.05F * move;
            float a = walk + (i < 2 ? 0 : Mth.PI) + (i % 2) * 0.5F;
            leg[i].xRot += Mth.sin(a) * Mth.lerp(lean, 0.32F, 0.62F) * move;
            leg[i].y -= Math.max(0, Mth.cos(a)) * Mth.lerp(lean, 1.6F, 3F) * move + daze * 3;
        }
        float fan = Mth.sin(age * 0.09F) * 0.16F;
        earR.yRot += -fan - lean * 0.4F; earL.yRot += fan + lean * 0.4F;
        tail.zRot += Mth.sin(age * 0.08F) * 0.2F;
        tail.xRot += lean * 0.6F;
    }
}
