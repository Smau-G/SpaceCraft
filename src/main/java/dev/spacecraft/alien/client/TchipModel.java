package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Corpo pequeno que pula de um pe para o outro, maos enormes que nunca param quietas, orelhas que contam o humor. */
final class TchipModel extends AlienModel {
    private final ModelPart[] leg = pair("leg_"), ear = pair("ear_"), thumb = pair("thumb_");
    private final ModelPart[][] finger = {bones("finger_right_", 1, 3), bones("finger_left_", 1, 3)};
    private final ModelPart pack = bone("pack"), scarf = bone("scarf");

    TchipModel(ModelPart root) { super(root); }

    @Override
    protected void act(Alien e) {
        boolean thief = e.is("thief"), boss = e.is("boss"), armed = e.is("mechanic") || boss;
        float phase = e.gait(pt) * 2 * PI / 0.95F, amp = Math.min(1.4F, pace * 0.8F), sway = e.sway.get(pt), t = state, s = Mth.sin(phase), open = e.open.get(pt);
        boolean sneaking = thief && pace < 0.95F;
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s;
            leg[i].xRot -= o * 0.95F * amp;
            leg[i].y -= Math.max(0, i == 0 ? Mth.cos(phase) : -Mth.cos(phase)) * amp * (sneaking ? 2.2F : 1.1F);
            // as maos quase arrastam: balancam ao contrario e com peso
            arm[i].xRot += o * 0.5F * amp * (armed && i == 0 ? 0.35F : 1) + Mth.sin(age * 0.07F + i * 2) * 0.05F;
            arm[i].zRot += (i == 0 ? 1 : -1) * (0.05F + Math.abs(s) * amp * 0.08F);
            hand[i].xRot += -o * 0.3F * amp;
            for (int f = 0; f < 3; f++) finger[i][f].zRot += (i == 0 ? 1 : -1) * (0.12F + 0.16F * Mth.sin(age * 0.19F + f * 1.1F + i * 2));   // dedilha o ar
            thumb[i].zRot += (i == 0 ? 1 : -1) * 0.1F * Mth.sin(age * 0.13F + i);
            float flick = Math.max(0, Mth.sin(age * 0.06F + i * 2.1F) - 0.93F) * 9;
            ear[i].zRot += (i == 0 ? 1 : -1) * (mix(0.45F, -0.4F, open) + flick * 0.5F + sway * 0.35F);
            ear[i].xRot += sway * 0.5F + Mth.sin(phase * 2 + i) * amp * 0.1F;
        }
        body.y -= Math.abs(Mth.sin(phase)) * amp * 1.3F;
        body.zRot += s * amp * (boss ? 0.16F : 0.1F);
        body.xRot += amp * 0.12F + (sneaking ? amp * 0.3F : 0);
        head.xRot -= amp * 0.1F + (sneaking ? amp * 0.3F : 0);
        head.zRot += Mth.sin(age * 0.04F) * 0.07F - s * amp * 0.06F;
        body.yScale = 1 + Mth.sin(age * 0.1F) * 0.012F;
        pack.zRot += Mth.sin(phase - 0.7F) * amp * 0.1F; pack.y += Mth.sin(phase * 2 - 0.9F) * amp * 0.5F;
        scarf.xRot += sway * 1.1F + Mth.sin(age * 0.16F) * (0.05F + sway * 0.15F);
        if (sneaking) { for (int i = 0; i < 2; i++) { arm[i].xRot -= amp * 0.9F; hand[i].xRot += amp * 0.9F; } }
        switch (e.state()) {
            case Alien.GREET -> {   // aceno com a mao inteira, dando pulinhos
                float k = bump(t, 0, 6, 40);
                arm[1].xRot = mix(arm[1].xRot, -2.75F, k); arm[1].zRot += Mth.sin(t * 0.75F) * 0.5F * k;
                hand[1].zRot += Mth.sin(t * 0.75F - 0.7F) * 0.35F * k; spread(1, k);
                body.y -= Math.abs(Mth.sin(t * 0.38F)) * 2 * k;
                head.zRot += Mth.sin(t * 0.38F) * 0.16F * k;
            }
            case Alien.ALERT -> {
                if (thief) {   // assobia olhando para o ceu, maos para tras
                    float k = ramp(t, 0, 5);
                    head.xRot = mix(head.xRot, -0.6F, k); head.zRot += Mth.sin(t * 0.16F) * 0.12F * k;
                    for (int i = 0; i < 2; i++) { arm[i].xRot = mix(arm[i].xRot, 0.75F, k); arm[i].zRot = mix(arm[i].zRot, (i == 0 ? -1 : 1) * 0.35F, k); }
                    body.xRot += Mth.sin(t * 0.32F) * 0.05F * k;
                } else {   // acha uma peca: agacha, gira na mao, joga no saco
                    float down = bump(t, 0, 6, 14), look = bump(t, 9, 13, 19), toss = bump(t, 18, 22, 27);
                    body.xRot += down * 0.65F; body.y += down * 1.5F; head.xRot += look * 0.25F - down * 0.2F;
                    arm[1].xRot += -down * 0.9F - look * 1.3F - toss * 2.9F; hand[1].yRot += look * Mth.sin(t * 0.9F) * 0.9F; arm[1].zRot += toss * 0.3F;
                    arm[0].xRot -= look * 1.1F; pack.yScale += toss * 0.07F;
                }
            }
            case Alien.HURL -> {   // o bote: mao comprida entra e volta
                float out = bump(t, 1, 5, 11);
                arm[0].xRot = mix(arm[0].xRot, -1.65F, out); arm[0].yScale += out * 0.35F; hand[0].yScale /= 1 + out * 0.35F;
                body.xRot += out * 0.3F; spread(0, t < 5 ? 1 : 0);
            }
            case Alien.CALL -> {   // marteladas com a chave, uma a cada 14 ticks, faisca no 9
                float c = t % 14, up = ramp(c, 0, 6), down = snap(c, 6, 9), k = up * (1 - down);
                arm[0].xRot = mix(-0.75F, -2.3F, k); body.xRot += mix(0.3F, -0.1F, k); head.xRot += mix(0.05F, 0.2F, k);
                arm[1].xRot = -1.05F; hand[1].xRot = 0.4F; body.y += (1 - k) * 0.8F;
            }
            case Alien.STRIKE -> {
                float up = ramp(t, 0, 6), down = snap(t, 6, 9), k = up * (1 - ramp(t, 12, 20));
                arm[0].xRot = mix(arm[0].xRot, mix(-2.8F, -0.55F, down), k); body.xRot += k * mix(-0.25F, 0.45F, down); body.yRot += k * mix(0.4F, -0.3F, down); body.y -= k * mix(2, 0, down);
            }
            default -> {
                if (open > 0.8F && e.getTarget() == null && armed) { arm[1].xRot = mix(arm[1].xRot, -1.2F + Mth.sin(age * 0.2F) * 0.2F, open); }
            }
        }
        if (!e.getOffhandItem().isEmpty()) for (int i = 0; i < 2; i++) { arm[i].xRot = -1.9F + Mth.sin(phase * 2) * amp * 0.1F; arm[i].zRot = (i == 0 ? 1 : -1) * 0.35F; }   // corre com o roubo no alto
        if (armed) weapon.xRot -= (arm[0].xRot - arm[0].getInitialPose().xRot) * (e.state() == Alien.STRIKE || e.state() == Alien.CALL ? 0 : 0.8F);
    }

    private void spread(int side, float k) { for (int f = 0; f < 3; f++) finger[side][f].xRot += (f - 1) * 0.35F * k; }
}
