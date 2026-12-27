package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.CliffGoat;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class CliffGoatModel extends CreatureModel<CliffGoat> {
    private final ModelPart body = bone("body"), neck = bone("neck"), head = bone("head"), earR = bone("ear_right"), earL = bone("ear_left"), tail = bone("tail");
    private final ModelPart fR = bone("leg_front_right"), fL = bone("leg_front_left"), bR = bone("leg_back_right"), bL = bone("leg_back_left");

    public CliffGoatModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(CliffGoat e, float age, float headYaw, float headPitch) {
        float up = Mth.clamp(e.wall.get(pt), 0, 1.1F), low = e.low.get(pt), hop = e.hop.get(pt);
        float walk = e.gait(pt) * 5, move = Mth.clamp(e.pace.get(pt) * 11, 0, 1) * (1 - Math.min(1, up)), run = e.state() == CliffGoat.RAM ? 1 : 0;
        body.y -= Math.abs(Mth.sin(walk)) * (0.5F + run) * move;
        body.xRot += run * Mth.cos(walk) * 0.12F * move;
        neck.xRot += low * 0.95F - up * 0.35F + Mth.sin(walk * 2) * 0.05F * move;
        head.xRot += low * (run > 0 ? 0.35F : -0.25F) + up * 0.25F;
        // pastando, a cabeca vai de um lado a outro e mastiga
        head.yRot += headYaw * 0.4F + (low > 1 ? Mth.sin(age * 0.05F) * 0.35F : 0);
        head.zRot += low > 1 ? Mth.sin(age * 0.7F) * 0.04F : 0;
        float flick = Math.max(0, Mth.sin(age * 0.06F + e.getId() * 1.7F) - 0.9F) * Mth.sin(age * 1.5F) * 5;
        earR.zRot += flick - run * 0.4F; earL.zRot -= flick - run * 0.4F;
        tail.xRot += Mth.sin(age * 0.3F) * 0.1F + up * 0.4F;
        float s = 0.65F * move;
        fR.xRot += Mth.sin(walk) * s; bL.xRot += Mth.sin(walk) * s; fL.xRot -= Mth.sin(walk) * s; bR.xRot -= Mth.sin(walk) * s;
        if (e.state() == CliffGoat.PAW) { float p = Math.max(0, Mth.sin(e.stateAge(pt) * 0.78F)); fR.xRot -= 0.9F * p; fR.y -= p; }
        // na parede: encolhe, estica, gruda
        fR.xRot -= up * (0.25F + hop * 0.6F); fL.xRot -= up * (0.05F + hop * 0.6F); bR.xRot += up * (0.15F + hop * 0.7F); bL.xRot += up * (0.35F + hop * 0.7F);
        body.y += up * (1 - hop) * 1.2F;
    }
}
