package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.CraterGrazer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class CraterGrazerModel extends CreatureModel<CraterGrazer> {
    private final ModelPart body = bone("body"), shell = bone("shell"), neck = bone("neck"), head = bone("head"), tail = bone("tail");
    private final ModelPart[] leg = {bone("leg_front_right"), bone("leg_back_left"), bone("leg_front_left"), bone("leg_back_right")};

    public CraterGrazerModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(CraterGrazer e, float age, float headYaw, float headPitch) {
        float t = Mth.clamp(e.tuck.get(pt), 0, 1.15F), free = 1 - Math.min(1, t), sweep = e.sweep.get(pt) * free;
        float walk = e.gait(pt) * 3.4F, move = Mth.clamp(e.pace.get(pt) * 25, 0, 1) * free;
        root.yRot += Mth.lerp(pt, e.whirlO, e.whirl);
        body.y += t * 4.2F + Math.abs(Mth.sin(walk)) * 0.35F * move;
        body.zRot += Mth.sin(walk) * 0.045F * move;
        shell.y += t * 0.8F - Mth.sin(age * 0.06F + e.getId()) * 0.12F * free;
        // a cabeca varre o po de um lado a outro, rente ao chao
        neck.z += t * 9;
        neck.yRot += Mth.sin(age * 0.055F) * 0.5F * sweep;
        neck.xRot += 0.12F * sweep;
        head.yRot += Mth.sin(age * 0.055F - 0.7F) * 0.35F * sweep + headYaw * 0.3F * free;
        head.xRot += Mth.sin(age * 0.33F) * 0.05F * sweep;
        tail.z -= t * 7;
        tail.yRot += Mth.sin(age * 0.05F + 1) * 0.2F * free + Mth.sin(walk) * 0.2F * move;
        for (int i = 0; i < 4; i++) {
            float a = walk + (i < 2 ? 0 : Mth.PI) + (i % 2) * 0.35F;
            leg[i].yRot += Mth.sin(a) * 0.38F * move * (leg[i].x < 0 ? 1 : -1);
            leg[i].y -= Math.max(0, Mth.cos(a)) * 1.3F * move + t * 4;
            leg[i].x *= 1 - 0.35F * Math.min(1, t);
            leg[i].z *= 1 - 0.25F * Math.min(1, t);
        }
    }
}
