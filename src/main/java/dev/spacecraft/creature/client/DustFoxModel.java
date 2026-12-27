package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.DustFox;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class DustFoxModel extends CreatureModel<DustFox> {
    private final ModelPart body = bone("body"), head = bone("head"), earR = bone("ear_right"), earL = bone("ear_left");
    private final ModelPart tR = bone("tail_right_1"), tR2 = bone("tail_right_2"), tL = bone("tail_left_1"), tL2 = bone("tail_left_2");
    private final ModelPart fR = bone("leg_front_right"), fL = bone("leg_front_left"), bR = bone("leg_back_right"), bL = bone("leg_back_left");

    public DustFoxModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(DustFox e, float age, float headYaw, float headPitch) {
        float low = Math.max(0, e.crouch.get(pt)), dive = e.dive.get(pt), dig = Mth.clamp(e.dig.get(pt), 0, 1), run = Mth.clamp(e.run.get(pt), 0, 1);
        float walk = e.gait(pt) * Mth.lerp(run, 6.5F, 4.2F), move = Mth.clamp(e.pace.get(pt) * 10, 0, 1), beat = Mth.sin(walk);
        boolean air = e.state() == DustFox.POUNCE;
        // galope: o corpo dobra e estica; mirando, desce e rebola
        body.y += low * 2.6F + dig * 1.2F - run * move * Math.abs(beat) * 1.5F;
        body.xRot += dive * 0.95F + run * move * Mth.cos(walk) * 0.14F;
        body.yRot += low * Mth.sin(age * 1.1F) * 0.1F;
        body.zRot += dig * Mth.sin(age * 1.6F) * 0.07F;
        head.xRot += -dive * 0.35F - run * move * Mth.cos(walk) * 0.1F + low * 0.12F + dig * (0.5F + Mth.sin(age * 1.6F) * 0.12F);
        head.yRot += headYaw * 0.4F + (1 - low) * (1 - run) * Mth.sin(age * 0.05F + e.getId()) * 0.25F;
        earR.yRot += e.earR.get(pt); earL.yRot += e.earL.get(pt);
        earR.zRot -= run * 0.5F + dive * 0.2F; earL.zRot += run * 0.5F + dive * 0.2F;
        // as duas caudas atrasam e cruzam
        float sway = Mth.sin(age * 0.12F) * 0.18F, lift = run * 0.35F + dive * 0.5F;
        tR.yRot += sway + Mth.sin(walk) * 0.2F * move; tL.yRot += -sway * 0.6F + Mth.sin(walk + 0.8F) * 0.2F * move;
        tR.xRot += lift + e.climb.get(pt) * 1.2F; tL.xRot += lift + e.climb.get(pt) * 1.2F;
        tR2.yRot += Mth.sin(age * 0.12F - 0.9F) * 0.25F; tL2.yRot += Mth.sin(age * 0.12F + 1.6F) * 0.25F;
        tR2.xRot += lift * 0.5F; tL2.xRot += lift * 0.5F;
        float swing = Mth.lerp(run, 0.6F, 0.95F) * move, off = Mth.lerp(run, Mth.PI, 0.5F), back = Mth.lerp(run, Mth.PI, Mth.PI * 0.9F);
        fR.xRot += Mth.sin(walk) * swing; fL.xRot += Mth.sin(walk + off) * swing;
        bL.xRot += Mth.sin(walk + back - Mth.PI + (run > 0.5F ? Mth.PI : 0)) * swing; bR.xRot += Mth.sin(walk + back) * swing;
        float paw = Mth.sin(age * 1.6F) * dig;
        fR.xRot += -dig * 0.7F + paw * 0.8F - (air ? 0.9F : 0); fL.xRot += -dig * 0.7F - paw * 0.8F - (air ? 0.9F : 0);
        bR.xRot += air ? 0.8F : -low * 0.35F - dive * 0.5F * dig; bL.xRot += air ? 0.8F : -low * 0.35F - dive * 0.5F * dig;
        fR.y -= low * 2; fL.y -= low * 2; bR.y -= low * 1.2F; bL.y -= low * 1.2F;
    }
}
