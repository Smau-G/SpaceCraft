package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Ixel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Um corpo feito de corpos: cada bichinho se mexe sozinho, e o conjunto anda. Ao nascer eles chegam voando; ao morrer, desabam. */
final class IxelModel extends AlienModel {
    private final ModelPart[] unit;
    private final ModelPart[] leg = pair("leg_"), low = {bone("arm_right_lower"), bone("arm_left_lower")}, shin = {bone("leg_right_lower"), bone("leg_left_lower")}, stage = bones("stage_", 1, 4), limb = bones("arm_", 1, 6), up = new ModelPart[6], end = new ModelPart[6];
    private final ModelPart[] walk = {bone("leg_front_right"), bone("leg_front_left"), bone("leg_back_right"), bone("leg_back_left")}, foot = new ModelPart[4];
    private final ModelPart pincerA = bone("pincer_a"), pincerB = bone("pincer_b"), brow = bone("brow"), eye = bone("eye");

    IxelModel(ModelPart r) {
        super(r);
        List<ModelPart> l = new ArrayList<>();
        for (int i = 1; i < 120; i++) { String n = "unit_" + i; if (r.getAllParts().anyMatch(p -> p.hasChild(n))) l.add(bone(n)); }
        unit = l.toArray(ModelPart[]::new);
        String[] w = {"front_right", "front_left", "back_right", "back_left"};
        for (int i = 0; i < 4; i++) foot[i] = bone("leg_" + w[i] + "_lower");
        for (int i = 0; i < 6; i++) { up[i] = bone("arm_" + (i + 1) + "_a"); end[i] = bone("arm_" + (i + 1) + "_b"); }
    }

    @Override
    protected void act(Alien e) {
        boolean swarm = e.is("swarm"), tower = e.is("tower"), claw = e.is("claw");
        float t = state, firm = e.open.get(pt), join = e.state() == Alien.CALL ? 1 - ramp(t, 0, 26) : 0, loose = (1 - firm) * 0.10F;
        float amp = Math.min(1.3F, pace * 0.85F), hurt = e.hurtKick.get(pt);
        for (int i = 0; i < unit.length; i++) {
            ModelPart p = unit[i];
            float w = age * (0.13F + (i % 5) * 0.012F) + i * 2.4F;
            if (swarm) {   // tres soltos: cada um corre com o proprio pulinho
                float h = e.gait(pt) * 9 + i * 2.1F;
                p.y -= Math.abs(Mth.sin(h)) * 1.4F * amp + Math.max(0, Mth.sin(age * 0.09F + i * 2.6F) - 0.9F) * 8;
                p.x += Mth.sin(age * 0.05F + i * 2) * 0.8F; p.z += Mth.cos(age * 0.043F + i * 2.6F) * 0.8F;
                p.yRot = mix(p.yRot, 0, Math.min(1, amp)) + Mth.sin(age * 0.07F + i * 1.7F) * 0.35F * (1 - Math.min(1, amp)); p.zRot += Mth.sin(h) * 0.16F * amp;
                p.y += die * 0.5F; p.x *= 1 + die; p.z *= 1 + die; p.zRot += die * (i % 2 == 0 ? 2.8F : -2.8F);
                continue;
            }
            p.xRot += Mth.sin(w) * (0.07F + loose); p.zRot += Mth.cos(w * 0.8F) * (0.06F + loose); p.yRot += Mth.sin(w * 0.5F) * 0.07F;
            float out = Math.max(0, Mth.sin(w * 0.23F) - 0.86F) * 2 + loose + hurt * 0.7F;
            p.x *= 1 + out * 0.25F; p.z *= 1 + out * 0.25F;
            if (join > 0) { float k = Mth.clamp(join * 1.7F - (i % 7) * 0.1F, 0, 1), a = i * 2.4F; p.x += Mth.cos(a) * 26 * k; p.z += Mth.sin(a) * 26 * k; p.y += k * (10 - Mth.sin(k * PI) * 16); p.yRot += k * 5; }
            if (die > 0) { float a = i * 2.4F; p.x += Mth.cos(a) * 9 * die; p.z += Mth.sin(a) * 9 * die; p.zRot += die * 2.2F * (i % 2 == 0 ? 1 : -1); }
        }
        if (swarm) { if (e.state() == Alien.STRIKE) { body.xRot -= bump(t, 0, 4, 12) * 0.35F; body.y -= bump(t, 0, 4, 12); } return; }
        if (die > 0) { float[] fall = {0, 7, 9, 9}; for (int i = 1; i < 4; i++) stage[i].y += die * fall[i]; if (tower) head.y += die * 9; else body.y += die * (claw ? 7 : 11); if (!tower && !claw) { head.y += die * 9; for (int i = 0; i < 2; i++) { arm[i].y += die * 7; leg[i].zRot += (i == 0 ? 1 : -1) * die * 1.4F; } } }
        if (tower) tower(e, t, amp); else if (claw) claw(e, t, amp); else walker(e, t, amp);
        if (join > 0) { head.y += join * 20; head.xScale = head.yScale = head.zScale = 1 - join * 0.6F; }
    }

    private void walker(Alien e, float t, float amp) {   // anda torto, como quem ainda esta aprendendo a ser um corpo
        float phase = e.gait(pt) * 2 * PI / 1.7F, s = Mth.sin(phase);
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s, l = Math.max(0, i == 0 ? Mth.cos(phase) : -Mth.cos(phase));
            leg[i].xRot -= (o * 0.55F + l * 0.2F) * amp; shin[i].xRot += l * (i == 0 ? 0.9F : 0.5F) * amp;
            arm[i].xRot += o * 0.5F * amp + Mth.sin(age * 0.06F + i * 2) * 0.07F; arm[i].zRot += (i == 0 ? 1 : -1) * 0.2F; low[i].xRot -= Mth.sin(age * 0.07F + i) * 0.1F + amp * 0.2F;
        }
        body.zRot += s * amp * 0.13F + Mth.sin(age * 0.045F) * 0.03F; body.xRot += amp * 0.15F; body.y += Math.abs(s) * amp;
        head.zRot += -s * amp * 0.12F + Mth.sin(age * 0.05F) * 0.1F;
        if (e.state() == Alien.STRIKE) {   // chicotada: o braco estica e os bichinhos do braco se soltam um pouco
            float back = ramp(t, 0, 5), go = snap(t, 5, 9), k = back * (1 - ramp(t, 13, 21));
            arm[0].xRot = mix(arm[0].xRot, mix(-2.8F, -1.0F, go), k); low[0].xRot = mix(low[0].xRot, mix(-1.2F, 0, go), k); low[0].y += k * go * 3.5F;
            arm[1].xRot += k * 0.5F * go; body.yRot += k * mix(0.5F, -0.55F, go); body.xRot += k * mix(-0.15F, 0.35F, go);
        }
    }

    private void claw(Alien e, float t, float amp) {
        float phase = e.gait(pt) * 2 * PI / 2.2F;
        for (int i = 0; i < 4; i++) {
            float p = phase + (i == 0 || i == 3 ? 0 : PI), o = Mth.sin(p), l = Math.max(0, Mth.cos(p)), m = i % 2 == 0 ? 1 : -1;
            walk[i].yRot += m * o * 0.45F * amp; walk[i].zRot += m * l * 0.45F * amp; foot[i].zRot -= m * l * 0.35F * amp;
        }
        body.y += Mth.sin(phase * 2) * 0.6F * amp + Mth.sin(age * 0.05F) * 0.3F; body.zRot += Mth.sin(phase) * 0.05F * amp;
        arm[0].xRot += Mth.sin(age * 0.05F) * 0.05F - amp * 0.1F; float snap = Math.max(0, Mth.sin(age * 0.1F) - 0.8F) * 1.4F;
        pincerA.zRot += snap; pincerB.zRot -= snap; brow.y += Mth.sin(age * 0.04F) * 0.3F;
        if (e.state() == Alien.STRIKE) {   // ergue a pinca aberta, desce no 14 e fecha
            float rise = ramp(t, 0, 9), down = snap(t, 10, 14), k = rise * (1 - ramp(t, 19, 27)), shut = ramp(t, 13, 16);
            arm[0].xRot = mix(arm[0].xRot, mix(-2.5F, -0.95F, down), k); arm[0].yRot += k * -0.35F; low[0].xRot = mix(low[0].xRot, mix(-0.9F, -0.25F, down), k);
            float gape = k * mix(0.55F, -0.35F, shut); pincerA.zRot += gape; pincerB.zRot -= gape;
            body.xRot += k * mix(-0.25F, 0.22F, down); body.z -= k * down * 3; walk[2].zRot -= k * 0.1F; walk[3].zRot += k * 0.1F;
        }
    }

    private void tower(Alien e, float t, float amp) {
        for (int i = 0; i < 4; i++) { float w = age * 0.045F - i * 0.75F; stage[i].zRot += Mth.sin(w) * 0.05F; stage[i].xRot += Mth.cos(w * 0.8F) * 0.045F + amp * (i == 0 ? 0.06F : 0.02F); stage[i].yRot += Mth.sin(age * 0.03F + i) * 0.12F; }
        head.zRot += Mth.sin(age * 0.045F - 3) * 0.06F; eye.yRot += Mth.sin(age * 0.06F) * 0.15F;
        for (int i = 0; i < 6; i++) { up[i].xRot += Mth.sin(age * 0.08F + i * 1.05F) * 0.22F; end[i].xRot += Mth.sin(age * 0.08F + i * 1.05F - 1) * 0.3F; limb[i].yRot += Mth.sin(age * 0.05F + i) * 0.1F; }
        if (e.state() == Alien.HURL) {   // enrola para tras, joga no 16 e no 24
            float in = bump(t, 0, 12, 17), a = bump(t, 13, 16, 22), b = bump(t, 21, 24, 32);
            for (int i = 1; i < 4; i++) stage[i].xRot += -in * 0.16F + (a + b) * 0.13F;
            head.xRot += (a + b) * 0.3F - in * 0.2F;
            for (int i = 0; i < 6; i++) { float k = i % 2 == 0 ? a : b; up[i].xRot += -in * 0.9F - k * 0.5F; end[i].xRot += in * -0.6F + k * 1.1F; }
        }
        if (e.state() == Alien.STRIKE) {   // roda inteira com os bracos esticados
            float k = bump(t, 1, 9, 24); stage[1].yRot += snap(t, 4, 14) * 2 * PI * (t < 24 ? 1 : 0);
            for (int i = 0; i < 6; i++) { up[i].xRot = mix(up[i].xRot, -1.45F, k); end[i].xRot = mix(end[i].xRot, -0.1F, k); }
        }
        if (e instanceof Ixel && amp > 0.1F) stage[0].y -= Math.abs(Mth.sin(e.gait(pt) * 2.4F)) * 1.2F * amp;
    }
}
