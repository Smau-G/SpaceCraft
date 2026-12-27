package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Os quatro Numi. Tudo que carregam pende de um osso proprio e responde ao passo com atraso. */
final class NumiModel extends AlienModel {
    private final ModelPart[] trunk = bones("trunk_", 1, 3), lantern = bones("lantern_", 1, 4), ear = pair("ear_"), bag = pair("bag_");
    private final ModelPart arch = bone("arch"), cargo = bone("cargo"), awning = bone("awning"), tip = bone("hood_tip"), tip2 = bone("hood_tip_2"), scarf = bone("scarf"), pot = bone("pot"), spoon = bone("spoon"), quiver = bone("quiver"), tail = bone("tail");
    private final ModelPart[] up = new ModelPart[4], lo = new ModelPart[4];
    private final float stride, sit;

    NumiModel(ModelPart root, String id) {
        super(root);
        String[] n = {"front_right", "front_left", "back_right", "back_left"};
        for (int i = 0; i < 4; i++) { up[i] = bone("leg_" + n[i]); lo[i] = bone("leg_" + n[i] + "_lower"); }
        stride = id.endsWith("porter") ? 2.3F : id.endsWith("guide") ? 1.7F : 1.25F;
        sit = id.endsWith("porter") ? 11.5F : id.endsWith("guide") ? 9.5F : id.endsWith("cook") ? 5 : 6.5F;
    }

    @Override
    protected void act(Alien e) {
        float phase = e.gait(pt) * 2 * PI / stride, amp = Math.min(1.3F, pace * 0.85F), sway = e.sway.get(pt), rest = Mth.clamp(e.rest.get(pt), 0, 1), open = e.open.get(pt), t = state;
        boolean porter = e.is("porter");
        for (int i = 0; i < 4; i++) {
            float p = phase + (i == 0 || i == 3 ? 0 : PI) + (i > 1 ? 0.35F : 0), l = Math.max(0, Mth.cos(p));
            float walkU = -Mth.sin(p) * 0.5F * amp - l * 0.15F * amp, walkL = l * 0.8F * amp;
            float dir = i < 2 ? -1 : 1;
            up[i].xRot = mix(walkU, dir * 1.35F, rest);
            lo[i].xRot = mix(walkL, -dir * 2.5F * (i < 2 ? 0.92F : 1), rest);
            up[i].zRot += (i % 2 == 0 ? 1 : -1) * rest * 0.22F;
        }
        float step = Mth.sin(phase * 2 + 0.6F);
        body.y += rest * sit + step * amp * (porter ? 0.7F : 0.45F) - amp * 0.2F;
        body.zRot += Mth.sin(phase) * amp * 0.05F;
        body.xRot += Mth.sin(phase * 2) * amp * 0.02F;
        float breath = Mth.sin(age * mix(0.08F, 0.045F, rest));
        chest.xRot += breath * 0.03F + rest * 0.05F;
        head.xRot += Mth.sin(phase * 2 - 0.5F) * amp * 0.06F + rest * 0.2F + breath * 0.02F;
        head.zRot += Mth.sin(age * 0.031F) * 0.04F;
        for (int i = 0; i < 3; i++) {   // tromba: curiosa parada, levanta no cumprimento
            trunk[i].xRot += Mth.sin(age * 0.11F - i * 0.8F) * 0.10F - sway * 0.2F - open * (i == 0 ? 1.1F : 0.75F);
            trunk[i].zRot += Mth.sin(age * 0.067F - i * 0.7F) * 0.10F;
        }
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            float flick = Math.max(0, Mth.sin(age * 0.05F + i * 2.4F) - 0.94F) * 9;
            ear[i].zRot += s * (sway * 0.3F + flick * 0.5F + open * 0.35F);
            bag[i].zRot += s * -0.02F + Mth.sin(phase + i) * amp * 0.09F;
            bag[i].xRot += Mth.sin(phase * 2 + i) * amp * 0.08F;
            arm[i].xRot += Mth.sin(phase + (i == 0 ? PI : 0)) * amp * 0.14F + Mth.sin(age * 0.05F + i) * 0.03F;
        }
        tip.xRot += sway * 0.25F + Mth.sin(phase * 2 - 1) * amp * 0.08F; tip2.xRot += sway * 0.4F + Mth.sin(phase * 2 - 1.8F) * amp * 0.16F + Mth.sin(age * 0.06F) * 0.04F;
        tip2.zRot += Mth.sin(age * 0.05F) * 0.08F;
        scarf.xRot += (scarf.getInitialPose().xRot > 0 ? 1 : -0.4F) * sway * 0.9F + Mth.sin(age * 0.1F) * 0.05F;
        for (int i = 0; i < 4; i++) {   // as lanternas pendem retas: desfazem a inclinacao de quem as leva
            lantern[i].xRot += Mth.sin(phase * 2 - 0.9F + i) * amp * 0.16F + Mth.sin(age * 0.07F + i * 1.9F) * 0.05F - sway * 0.25F - body.xRot;
            lantern[i].zRot += Mth.sin(phase - 0.7F + i * 0.6F) * amp * 0.22F + Mth.sin(age * 0.055F + i) * 0.05F - body.zRot;
        }
        arch.zRot += -Mth.sin(phase - 0.5F) * amp * 0.03F;
        cargo.zRot += Mth.sin(phase - 0.6F) * amp * 0.035F; cargo.y += Mth.sin(phase * 2 - 0.8F) * amp * 0.4F;
        awning.xRot += Mth.sin(age * 0.09F) * 0.015F;
        quiver.zRot += Mth.sin(phase) * amp * 0.05F;
        tail.zRot += Mth.sin(age * 0.09F) * 0.25F; tail.xRot += sway * 0.3F;
        float stir = age * 0.09F;
        spoon.xRot += Mth.sin(stir) * 0.28F; spoon.zRot += Mth.cos(stir) * 0.28F;
        pot.zRot += Mth.sin(phase - 0.4F) * amp * 0.04F;
        if (e.state() == Alien.GREET) {
            float k = bump(t, 0, 9, 46), w = Mth.sin(t * 0.55F) * bump(t, 6, 12, 42);
            head.xRot -= k * 0.15F; head.zRot += w * 0.08F;
            arm[1].xRot = mix(arm[1].xRot, -2.5F, k); arm[1].zRot += w * 0.45F - k * 0.25F; fore[1].xRot = mix(fore[1].xRot, -0.35F, k);
            chest.xRot += bump(t, 4, 12, 24) * 0.22F;
            body.y -= Math.abs(Mth.sin(t * 0.27F)) * k * 0.9F;
        } else if (open > 0.05F && e.state() == Alien.IDLE) {   // negociando: as duas maos na frente, mostrando
            for (int i = 0; i < 2; i++) { arm[i].xRot = mix(arm[i].xRot, -0.95F + Mth.sin(age * 0.12F + i * 1.6F) * 0.12F, open * (weaponless(e, i) ? 1 : 0)); fore[i].xRot = mix(fore[i].xRot, -0.6F, open * (weaponless(e, i) ? 1 : 0)); }
            head.zRot += Mth.sin(age * 0.06F) * 0.08F * open;
        }
        if (e.state() == Alien.STRIKE) {   // carregador: empina e baixa a testa
            float back = bump(t, 0, 7, 11), ram = bump(t, 8, 11, 22);
            body.xRot += -back * 0.30F + ram * 0.16F; body.z += back * 4 - ram * 9; body.y -= back * 3;
            neck.xRot += back * -0.3F + ram * 0.55F; head.xRot += ram * 0.4F;
            up[0].xRot -= back * 0.9F; up[1].xRot -= back * 0.7F; lo[0].xRot += back * 1.1F; lo[1].xRot += back * 0.9F;
        }
        if (e.is("guide")) weapon.xRot += -(arm[0].xRot - arm[0].getInitialPose().xRot) - chest.xRot * 0.6F;
    }

    private static boolean weaponless(Alien e, int i) { return i == 1 || e.is("trader"); }
}
