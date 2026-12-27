package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Economia de movimento: parado como estaca, e de repente um golpe so. O manto pesa e chega sempre atrasado. */
final class SarnModel extends AlienModel {
    private final ModelPart rootBone = bone("root"), cape = bone("cape"), weapon2 = bone("weapon_2"), trophy = bone("trophy"), quiver = bone("quiver");
    private final ModelPart[] cloth = bones("cape_", 1, 4), fold = pair("fold_"), crest = pair("crest_"), relic = bones("relic_", 1, 3);
    private final ModelPart[][] feeler = {bones("feeler_right_", 1, 3), bones("feeler_left_", 1, 3)};
    private final Leg[] legs;
    private final float stride, length;

    SarnModel(ModelPart r, String id) {
        super(r);
        float[] n = neutral("leg", "shin", "ankle");
        legs = new Leg[] {new Leg("right", n), new Leg("left", n)};
        length = id.endsWith("elder") ? 20 : id.endsWith("hunter") ? 17 : id.endsWith("tracker") ? 15 : 13;
        stride = length / 16 * 2.1F;
    }

    @Override
    protected void act(Alien e) {
        boolean twin = e.is("apprentice"), track = e.is("tracker"), elder = e.is("elder");
        float phase = e.gait(pt) * 2 * PI / stride, amp = Math.min(1.35F, pace * 0.85F), s = Mth.sin(phase), t = state, sway = e.sway.get(pt), open = e.open.get(pt);
        float guard = e.isAggressive() || e.getTarget() != null ? 1 : 0, crouch = 0.12F * guard + (e.state() == Alien.ALERT ? 0.3F : 0);
        for (int i = 0; i < 2; i++) {
            legs[i].step(phase + (i == 0 ? 0 : PI), amp, crouch);
            arm[i].xRot += (i == 0 ? s : -s) * 0.22F * amp + Mth.sin(age * 0.04F + i) * 0.02F;
            float m = i == 0 ? 1 : -1;
            fold[i].yRot += m * mix(0.45F, -0.55F, open) - m * sway * 0.25F; fold[i].zRot += m * mix(-0.05F, 0.12F, open);
            crest[i].xRot += Mth.sin(age * 0.05F + i) * 0.03F + sway * 0.15F;
            for (int k = 0; k < 3; k++) { feeler[i][k].zRot += m * Mth.sin(age * 0.12F + k * 1.3F + i * 2) * 0.16F; feeler[i][k].xRot += Mth.sin(age * 0.09F + k + i) * 0.12F + sway * 0.4F; }
        }
        rootBone.y += crouch * length * 0.16F + Math.abs(s) * 0.7F * amp;
        body.xRot += amp * 0.16F + crouch * 0.25F; body.yRot -= s * amp * 0.07F; chest.yRot += s * amp * 0.1F;
        neck.xRot -= amp * 0.12F + crouch * 0.2F;
        head.zRot += Mth.sin(age * 0.021F) > 0.75F ? Mth.sin((age * 0.021F % PI) * 8) * 0.10F : 0;   // inclina a mascara, curioso
        cape.xRot += sway * 0.35F - body.xRot * 0.35F;
        for (int i = 0; i < 4; i++) { cloth[i].xRot += sway * (0.10F + i * 0.05F) + Mth.sin(age * 0.07F - i * 0.8F) * (0.015F + sway * 0.05F) + Mth.sin(phase * 2 - i) * 0.03F * amp; cloth[i].zRot += Mth.sin(phase - i * 0.6F) * 0.03F * amp; }
        trophy.xRot += s * amp * 0.25F + sway * 0.2F; for (int i = 0; i < 3; i++) relic[i].xRot += Mth.sin(phase + i) * amp * 0.2F + Mth.sin(age * 0.06F + i * 1.4F) * 0.04F;
        quiver.zRot += s * amp * 0.04F;
        chest.yScale = 1 + Mth.sin(age * 0.05F) * 0.01F;
        switch (e.state()) {
            case Alien.GREET -> {   // abre o manto, arma ao peito, mascara baixa
                float k = bump(t, 0, 14, 60), bow = bump(t, 16, 30, 52);
                arm[0].xRot = mix(arm[0].xRot, -1.0F, k); arm[0].yRot += k * -0.55F; fore[0].xRot = mix(fore[0].xRot, -1.35F, k); weapon.xRot = mix(weapon.xRot, 0.85F, k);
                arm[1].zRot -= k * 0.55F; chest.xRot += bow * 0.35F; neck.xRot += bow * 0.35F; legs[0].a.xRot += bow * 0.2F; cape.zRot += k * 0.05F;
            }
            case Alien.REST -> {   // um joelho no chao, arma fincada
                float k = ramp(t, 0, 16); rootBone.y += k * length * 0.42F;
                legs[0].a.xRot = mix(legs[0].a.xRot, -1.45F, k); legs[0].b.xRot = mix(legs[0].b.xRot, 1.75F, k); legs[0].c.xRot = mix(legs[0].c.xRot, -0.45F, k); legs[0].d.xRot = mix(legs[0].d.xRot, 0.15F, k);
                legs[1].a.xRot = mix(legs[1].a.xRot, 0.15F, k); legs[1].b.xRot = mix(legs[1].b.xRot, 1.45F, k); legs[1].c.xRot = mix(legs[1].c.xRot, 0.05F, k); legs[1].d.xRot = mix(legs[1].d.xRot, 0.7F, k);
                body.xRot += k * 0.22F; neck.xRot += k * 0.45F; arm[0].xRot = mix(arm[0].xRot, -0.9F, k); fore[0].xRot = mix(fore[0].xRot, -0.5F, k); weapon.xRot = mix(weapon.xRot, 1.2F, k); arm[1].xRot = mix(arm[1].xRot, -0.75F, k); fore[1].xRot = mix(fore[1].xRot, -0.7F, k);
                body.y += Mth.sin(age * 0.12F) * 0.25F * k;
            }
            case Alien.STRIKE -> {
                if (twin) {   // direita no 10, esquerda no 16
                    slash(0, t, 0, 10, 16, 0.5F); slash(1, t, 8, 16, 24, 0.5F);
                } else {
                    float back = ramp(t, 0, 7), go = snap(t, 7, 10), k = back * (1 - ramp(t, 14, 22));
                    arm[0].xRot = mix(arm[0].xRot, mix(-2.5F, -0.85F, go), k); arm[0].zRot += k * mix(0.55F, -0.5F, go); fore[0].xRot = mix(fore[0].xRot, mix(-1.0F, -0.1F, go), k); weapon.xRot += k * mix(0.2F, 0.75F, go);
                    chest.yRot += k * mix(0.7F, -0.75F, go); body.xRot += k * mix(-0.15F, 0.28F, go); arm[1].xRot += k * mix(-0.6F, 0.7F, go); head.yRot -= k * mix(0.5F, -0.5F, go); lunge(k * go);
                }
            }
            case Alien.HURL -> {   // encolhe ate o 9, voa com a arma erguida, finca
                float down = bump(t, 0, 7, 10), up = ramp(t, 9, 13), land = e.onGround() && t > 13 ? 1 : 0, k = 1 - ramp(t, 40, 60);
                rootBone.y += down * length * 0.25F; for (Leg l : legs) { l.a.xRot -= down * 0.7F + up * (1 - land) * 0.5F; l.b.xRot += down * 1.3F + up * (1 - land) * 0.9F; l.c.xRot -= down * 0.6F; }
                float a = up * k; arm[0].xRot = mix(arm[0].xRot, mix(-2.8F, -0.8F, land), a); fore[0].xRot = mix(fore[0].xRot, -0.25F, a); if (twin) { arm[1].xRot = mix(arm[1].xRot, mix(-2.8F, -0.8F, land), a); fore[1].xRot = mix(fore[1].xRot, -0.25F, a); } else arm[1].zRot -= a * 0.8F * (1 - land);
                weapon.xRot += a * land * 0.5F; body.xRot += a * mix(-0.2F, 0.4F, land); for (ModelPart c : cloth) c.xRot += a * (1 - land) * 0.45F;
            }
            case Alien.SHOOT -> {   // arco: puxa ate o 18, solta no 20
                float k = ramp(t, 0, 7) * (1 - ramp(t, 25, 31)), draw = ramp(t, 5, 17) * (t < 20 ? 1 : 0), kick = bump(t, 19, 21, 26);
                body.yRot += k * -0.9F; head.yRot += k * 0.85F; body.xRot = mix(body.xRot, 0.1F, k); neck.xRot = mix(neck.xRot, -0.15F, k);
                arm[1].xRot = mix(arm[1].xRot, -1.55F, k); arm[1].yRot += k * 0.75F; fore[1].xRot = mix(fore[1].xRot, 0, k); weapon.xRot = mix(weapon.xRot, 1.55F, k); weapon.zRot += kick * 0.15F;
                arm[0].xRot = mix(arm[0].xRot, -1.5F, k); arm[0].yRot += k * mix(0.55F, -0.35F, draw); fore[0].xRot = mix(fore[0].xRot, mix(-0.3F, -1.9F, draw), k); arm[0].xRot += kick * 0.3F;
            }
            default -> {}
        }
        if (elder && e.state() == Alien.IDLE && amp < 0.2F) weapon.xRot += Mth.sin(age * 0.03F) * 0.02F;
        // tras a mira para baixo do rastreador de volta a horizontal quando corre
        if (track) neck.xRot += amp * 0.05F;
    }

    private void slash(int i, float t, float from, float hit, float end, float wide) {
        float back = ramp(t, from, hit - 3), go = snap(t, hit - 3, hit), k = back * (1 - ramp(t, hit + 2, end + 3)), m = i == 0 ? 1 : -1;
        arm[i].xRot = mix(arm[i].xRot, mix(-2.6F, -0.7F, go), k); arm[i].zRot += m * k * mix(wide, -wide, go); fore[i].xRot = mix(fore[i].xRot, mix(-1.1F, -0.1F, go), k);
        (i == 0 ? weapon : weapon2).xRot += k * go * 0.6F; chest.yRot += m * k * mix(0.55F, -0.5F, go); body.xRot += k * go * 0.18F; head.yRot -= m * k * mix(0.4F, -0.35F, go);
        if (i == 0) lunge(k * go);
    }

    private void lunge(float k) { legs[1].a.xRot -= k * 0.5F; legs[1].b.xRot += k * 0.35F; legs[0].a.xRot += k * 0.45F; rootBone.y += k * 1.6F; }
}
