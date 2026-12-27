package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.RustStrider;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class RustStriderModel extends CreatureModel<RustStrider> {
    private final ModelPart body = bone("body"), neck = bone("neck"), head = bone("head"), jaw = bone("jaw"), tail = bone("tail"), tailTip = bone("tail_tip"), earL = bone("ear_l"), earR = bone("ear_r"), saddle = bone("saddle");
    private final ModelPart[] sail = bones("sail_", 1, 4);
    private final ModelPart[] leg = new ModelPart[4], lower = new ModelPart[4], foot = new ModelPart[4];

    public RustStriderModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        String[] n = {"leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right"};
        for (int i = 0; i < 4; i++) { leg[i] = bone(n[i]); lower[i] = bone(n[i] + "_lower"); foot[i] = bone(n[i] + "_lower_foot"); }
    }

    @Override
    protected void pose(RustStrider e, float age, float headYaw, float headPitch) {
        float v = e.pace.get(pt), run = Mth.clamp((v - 0.25F) * 4, 0, 1), amp = Mth.clamp(v * 9, 0, 1), air = Mth.clamp(e.air.get(pt), 0, 1);
        float phase = e.gait(pt) * Mth.TWO_PI / Mth.lerp(run, 2.6F, 4.6F), ground = 1 - air, idle = age * 0.05F + e.getId();
        saddle.visible = e.isSaddled();

        // andar: girafa, as duas pernas do mesmo lado quase juntas. correr: as da frente contra as de tras
        float bob = Mth.sin(phase * 2) * (0.5F + run) * amp * ground;
        body.y += bob;
        body.xRot += Mth.sin(phase) * 0.09F * run * ground - e.climb.get(pt) * 0.5F * air;
        body.zRot += Mth.sin(phase) * 0.045F * amp * (1 - run) + Mth.clamp(e.turn.get(pt) * 0.02F, -0.25F, 0.25F);
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2, left = (i & 1) == 0;
            float walk = (left ? 0 : Mth.PI) + (front ? 0.7F : 0), gallop = (front ? 0 : Mth.PI) + (left ? 0.35F : -0.35F);
            float p = phase + Mth.lerp(run, walk > Mth.PI ? walk - Mth.TWO_PI : walk, gallop);
            float reach = (0.42F + 0.28F * run) * amp * ground, swing = Mth.cos(p) * reach, lift = Math.max(0, Mth.sin(p)) * amp * ground;
            leg[i].xRot += swing - body.xRot + (front ? -0.55F : 0.5F) * air;
            leg[i].y += bob;
            lower[i].xRot += lift * (0.6F + 0.4F * run) + (front ? 0.7F : 0.25F) * air;
            foot[i].xRot += -swing * 0.5F - lift * 0.35F + 0.4F * air;
        }
        // de pernas abertas o corpo fica mais baixo: assim o pe nao flutua
        root.y += 19 * (1 - Mth.cos((0.42F + 0.28F * run) * amp * ground * Math.abs(Mth.cos(phase))));
        float nod = Mth.cos(phase * 2 + 0.8F) * 0.07F * amp * ground, bite = e.bite.get(pt);
        neck.xRot += nod + 0.35F * run * amp + 0.3F * air + bite * 0.9F + Mth.sin(idle) * 0.03F;
        neck.yRot += Mth.clamp(headYaw, -1, 1) * 0.5F;
        head.yRot += Mth.clamp(headYaw, -1, 1) * 0.4F;
        head.xRot += Mth.clamp(headPitch, -0.6F, 0.7F) * 0.7F - nod * 1.2F - 0.3F * run * amp - 0.25F * air - bite * 0.4F;
        jaw.xRot += Math.max(0, bite) * 0.7F + Math.max(0, Mth.sin(idle * 1.9F) - 0.9F) * 2.2F;
        tail.xRot += 0.35F * run + 0.5F * air + Mth.sin(phase * 2) * 0.1F * amp;
        tail.zRot += Mth.sin(idle * 1.7F) * 0.16F;
        tailTip.xRot += Mth.sin(phase * 2 - 0.9F) * 0.16F * amp;
        tailTip.zRot += Mth.sin(idle * 1.7F - 0.9F) * 0.2F;
        earL.xRot -= 0.5F * run; earR.xRot -= 0.5F * run;
        earL.zRot += Math.max(0, Mth.sin(idle * 2.3F) - 0.92F) * 5;

        // a vela deita de lado sobre o flanco e se ergue com o vento; a onda corre da frente para tras no pano
        float open = Mth.clamp(e.sail.get(pt), 0, 1.15F), belly = e.billow.get(pt);
        if (e.isSaddled()) sail[0].z += 6;
        sail[0].zRot += (1 - open) * 1.25F + Mth.sin(age * 0.09F) * 0.04F;
        for (int i = 0; i < 4; i++) {
            // sem vento o pano dobra em sanfona; cheio, vira uma barriga so
            float fold = (i & 1) == 0 ? -1 : 1;
            sail[i].yRot += (1 - Math.min(1, open)) * 0.16F * fold + belly * (i == 0 ? 0.24F : -0.15F)
                    + Mth.sin(age * (0.3F + 0.45F * belly) - i * 1.1F) * (0.03F + 0.09F * belly);
        }
    }
}
