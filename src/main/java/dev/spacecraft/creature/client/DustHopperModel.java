package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.DustHopper;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class DustHopperModel extends CreatureModel<DustHopper> {
    private final ModelPart body = bone("body"), eyelid = bone("eyelid"), tuft = bone("tuft"), tail = bone("tail"), tailTip = bone("tail_tip"), earL = bone("ear_l"), earR = bone("ear_r");
    private final ModelPart[] leg = {bone("leg_left"), bone("leg_right")}, shin = {bone("shin_left"), bone("shin_right")}, foot = {bone("foot_left"), bone("foot_right")};

    public DustHopperModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(DustHopper e, float age, float headYaw, float headPitch) {
        float sq = e.squash.get(pt), l = e.legs.get(pt), sink = Mth.clamp(e.sink.get(pt), 0, 1), tilt = e.tilt.get(pt);
        float breath = Mth.sin(age * 0.11F + e.getId()) * 0.02F;
        scale(body, 1 + sq * 0.14F + breath, 1 - sq * 0.2F - breath);
        float crouch = Math.max(0, -l), stretch = Math.max(0, l);
        // o corpo desce entre as pernas dobradas; no ar as pernas abrem e esticam para tras
        float low = Math.max(0, sq) * 2.6F + crouch * 1.2F, lag = Mth.clamp(e.climb.get(pt) * -1.6F, -0.7F, 0.7F);
        body.y += low;
        tail.y += low;
        tail.xRot += -lag * 0.9F - crouch * 0.35F + Mth.sin(age * 0.1F) * 0.06F;
        tailTip.xRot += -lag * 0.7F + Mth.sin(age * 0.1F - 1) * 0.08F;
        tail.yRot += Mth.sin(age * 0.07F) * 0.12F;
        // as orelhas atrasam: deitam na subida, levantam na queda, e as vezes uma treme
        float twitch = Math.max(0, Mth.sin(age * 0.045F + e.getId()) - 0.96F) * Mth.sin(age * 1.8F) * 8;
        earL.xRot += lag - crouch * 0.5F + twitch;
        earR.xRot += lag - crouch * 0.5F;
        earL.zRot += stretch * 0.15F;
        earR.zRot -= stretch * 0.15F;
        body.xRot -= tilt;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1, kick = Mth.sin(age * 0.18F + i * 2.1F) * 0.12F * stretch;
            leg[i].y += Math.max(0, sq) * 1.6F;
            leg[i].xRot += -0.5F * crouch + 0.75F * stretch + kick - tilt * 0.4F;
            leg[i].zRot -= side * 0.4F * stretch;
            shin[i].xRot += 0.8F * crouch - 0.85F * stretch + kick;
            foot[i].xRot += -0.3F * crouch + 0.7F * stretch;
        }
        tuft.xRot += Mth.clamp(-tilt * 0.9F + e.climb.get(pt) * -1.5F, -0.9F, 0.9F) + Mth.sin(age * 0.2F) * 0.04F;
        tuft.zRot += Mth.sin(age * 0.13F + 1) * 0.05F;
        // pisca as vezes; dormindo na poeira fica de olho fechado
        float blink = (age + e.getId() * 13) % 83;
        eyelid.y += e.state() == DustHopper.DIG || e.isHidden() ? 4 : blink < 5 ? 4 * Mth.sin(blink / 5 * Mth.PI) : crouch * 1.2F;
        if (sink > 0.001F) {
            // cava em espiral e deixa so a ponta do tufo de fora
            root.y += sink * 15;
            if (e.state() == DustHopper.DIG) { root.yRot += Mth.sin(age * 1.3F) * 0.35F; root.x += Mth.sin(age * 2.1F) * 0.5F; }
        }
    }
}
