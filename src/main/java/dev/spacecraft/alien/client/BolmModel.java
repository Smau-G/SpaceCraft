package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Pesados e calmos, como quem anda no fundo do mar mesmo em terra; guelras que ondulam uma depois da outra. */
final class BolmModel extends AlienModel {
    private final ModelPart[][] gill = {bones("gill_right_", 1, 3), bones("gill_left_", 1, 3)};
    private final ModelPart[] leg = pair("leg_"), tail = bones("tail_", 1, 3), walk = {bone("leg_front_right"), bone("leg_front_left"), bone("leg_back_right"), bone("leg_back_left")};
    private final ModelPart lid = bone("lid"), lantern = bone("lantern"), bubble = bone("bubble"), crane = bone("crane"), crane2 = bone("crane_2"), hook = bone("hook"), swim = bone("swim"), pack = bone("pack");

    BolmModel(ModelPart r) { super(r); }

    @Override
    protected void act(Alien e) {
        boolean fry = e.is("fry"), eng = e.is("engineer"), glass = e.is("glassmaker"), wet = e.isInWater();
        float phase = e.gait(pt) * 2 * PI / (eng ? 1.6F : 1.05F), amp = Math.min(1.2F, pace * 0.85F), s = Mth.sin(phase), t = state, sway = e.sway.get(pt), open = e.open.get(pt);
        for (int i = 0; i < 2; i++) for (int k = 0; k < 3; k++) {
            float m = i == 0 ? 1 : -1, w = age * 0.09F - k * 0.8F;
            gill[i][k].zRot += m * (Mth.sin(w) * 0.13F + open * 0.18F); gill[i][k].yRot += m * (Mth.cos(w) * 0.16F - sway * 0.6F);
        }
        for (int i = 0; i < 3; i++) { tail[i].yRot += Mth.sin((wet ? age * 0.16F : age * 0.06F) - i * 0.8F) * (wet ? 0.3F : 0.16F) + Mth.sin(phase - i * 0.7F) * 0.14F * amp; tail[i].xRot += Mth.sin(age * 0.05F - i) * 0.04F; }
        head.zRot += Mth.sin(age * 0.04F) * 0.05F;
        if (fry) {   // dentro da bolha: a bolha rola, ele nada para ficar em pe
            float roll = e.gait(pt) * 2.2F; body.y -= Math.abs(Mth.sin(roll)) * 1.2F * amp; body.zRot += Mth.sin(roll) * 0.10F * amp; body.xRot += amp * 0.12F;
            swim.y += Mth.sin(age * 0.1F) * 0.7F; swim.zRot += -Mth.sin(roll) * 0.1F * amp + Mth.sin(age * 0.07F) * 0.1F; swim.yRot += Mth.sin(age * 0.035F) * 0.35F * (1 - Math.min(1, amp));
            float sq = Mth.sin(age * 0.3F) * 0.02F + e.hurtKick.get(pt) * 0.3F; body.yScale = 1 - sq; body.xScale = body.zScale = 1 + sq * 0.6F;
            if (e.state() == Alien.GREET) { float k = bump(t, 0, 6, 44); swim.xRot -= k * t * 0.42F % (2 * PI); body.y -= Math.abs(Mth.sin(t * 0.3F)) * 3 * k; }
            return;
        }
        if (eng) {
            for (int i = 0; i < 4; i++) { float p = phase + (i == 0 || i == 3 ? 0 : PI); walk[i].xRot -= Mth.sin(p) * 0.5F * amp; walk[i].y -= Math.max(0, Mth.cos(p)) * 1.8F * amp; }
            body.y += Mth.sin(phase * 2) * 0.5F * amp; body.zRot += s * 0.05F * amp;
            crane.xRot += Mth.sin(age * 0.04F) * 0.03F + sway * 0.15F; hook.xRot += -body.xRot + Mth.sin(age * 0.08F) * 0.12F + sway * 0.6F; hook.zRot += Mth.sin(age * 0.063F) * 0.1F + s * 0.15F * amp;
        } else {
            for (int i = 0; i < 2; i++) { float o = i == 0 ? s : -s, l = Math.max(0, i == 0 ? Mth.cos(phase) : -Mth.cos(phase)); leg[i].xRot -= o * 0.6F * amp; leg[i].y -= l * 1.1F * amp; }
            body.y += Math.abs(s) * 0.5F * amp; body.zRot += s * amp * 0.13F; head.zRot -= s * amp * 0.09F; body.xRot += amp * 0.08F;
        }
        for (int i = 0; i < 2; i++) { arm[i].xRot += (i == 0 ? s : -s) * 0.4F * amp * (glass ? 0.2F : 1) + Mth.sin(age * 0.055F + i * 2) * 0.05F; arm[i].zRot += (i == 0 ? 1 : -1) * 0.03F * Mth.sin(age * 0.05F); }
        lantern.xRot += -arm[0].xRot + arm[0].getInitialPose().xRot + sway * 0.4F + Mth.sin(age * 0.08F) * 0.06F; lantern.zRot += s * amp * 0.15F;
        lid.xRot -= Math.max(0, Mth.sin(age * 0.05F) - 0.93F) * 4;   // de vez em quando a tampa solta uma bolha
        pack.y += Mth.sin(phase * 2) * amp * 0.25F;
        body.yScale = 1 + Mth.sin(age * 0.06F) * 0.012F;
        if (glass) { float b = 1 + Mth.sin(age * 0.11F) * 0.03F; bubble.xScale = bubble.zScale = b; bubble.yScale = 2 - b; }
        switch (e.state()) {
            case Alien.GREET -> {   // levanta a mao aberta e inclina a cabeca, bem devagar
                float k = bump(t, 0, 12, 46); int i = glass ? 1 : 0;
                arm[i].xRot = mix(arm[i].xRot, -2.5F, k); arm[i].zRot += (i == 0 ? 1 : -1) * k * (0.25F + 0.22F * Mth.sin(t * 0.28F)); head.zRot += k * 0.22F * Mth.sin(t * 0.14F); body.xRot += k * 0.08F; lid.xRot -= bump(t, 14, 18, 30) * 0.5F;
            }
            case Alien.CALL -> {
                if (glass) {   // sopra: a bolha cresce e no 40 fica pronta
                    float k = bump(t, 0, 8, 62), g = ramp(t, 10, 38) * (1 - ramp(t, 42, 46)), puff = Math.max(0, Mth.sin(t * 0.4F)) * k;
                    float z = 1 + g * 1.1F + puff * 0.06F; bubble.xScale = bubble.yScale = bubble.zScale = z; head.xRot += k * 0.22F; body.xScale = 1 + puff * 0.04F; arm[0].zRot += Mth.sin(t * 0.25F) * 0.08F * k; weapon.yRot += t * 0.22F * k;
                    for (int i = 0; i < 2; i++) for (ModelPart p : gill[i]) p.zRot += (i == 0 ? 1 : -1) * puff * 0.3F;
                } else if (eng) {   // gira o guindaste, desce o gancho nos ticks 24 e 44
                    float k = bump(t, 0, 10, 64), dip = bump(t, 16, 24, 32) + bump(t, 36, 44, 54); crane.yRot += k * Mth.sin(t * 0.1F) * 0.8F; crane2.xRot += dip * 0.35F; hook.y += dip * 3; arm[0].xRot += k * (-0.6F + 0.3F * Mth.sin(t * 0.3F)); arm[1].xRot += k * (-0.6F - 0.3F * Mth.sin(t * 0.3F)); head.xRot -= k * 0.25F;
                } else { float k = bump(t, 0, 10, 34); arm[0].xRot = mix(arm[0].xRot, -1.5F, k); arm[1].xRot = mix(arm[1].xRot, -1.5F, k); lid.xRot -= k * 0.9F; body.xRot += k * 0.1F; }
            }
            case Alien.STRIKE -> {   // o gancho passa por cima da cabeca e desce no 14
                float back = ramp(t, 0, 8), go = snap(t, 9, 14), k = back * (1 - ramp(t, 18, 28));
                crane.xRot += k * mix(-0.55F, 1.0F, go); crane2.xRot += k * mix(-0.5F, 0.35F, go); hook.xRot += k * mix(0.7F, -0.9F, go); body.xRot += k * mix(-0.12F, 0.2F, go);
                arm[0].xRot += k * mix(0.3F, -0.6F, go); arm[1].xRot += k * mix(0.3F, -0.6F, go);
            }
            default -> {}
        }
    }
}
