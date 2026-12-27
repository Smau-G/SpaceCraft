package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Magros e curvados contra o vento; a vela das costas enche quando correm e fecha quando esperam. */
final class DrennModel extends AlienModel {
    private final ModelPart rootBone = bone("root"), sail = bone("sail"), mantle = bone("mantle"), bell = bone("bell"), pennant = bone("pennant"), harpoon = bone("harpoon"), coil = bone("coil");
    private final ModelPart[] leg = pair("leg_"), arm = pair("arm_"), low = {bone("arm_right_lower"), bone("arm_left_lower")}, shin = {bone("leg_right_lower"), bone("leg_left_lower")};
    private final ModelPart[] near = {bone("sail_right_1"), bone("sail_left_1")}, far = {bone("sail_right_2"), bone("sail_left_2")}, charm = bones("charm_", 1, 4);

    DrennModel(ModelPart r) { super(r); }

    @Override
    protected void act(Alien e) {
        boolean ride = e.isPassenger(), tamer = e.is("tamer"), rider = e.is("rider");
        float phase = e.gait(pt) * 2 * PI / 1.75F, amp = ride ? 0 : Math.min(1.35F, pace * 0.85F), s = Mth.sin(phase), t = state, open = e.open.get(pt), sway = e.sway.get(pt);
        float gust = Mth.sin(age * 0.11F) + 0.5F * Mth.sin(age * 0.27F + 1);
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s, lift = Math.max(0, i == 0 ? Mth.cos(phase) : -Mth.cos(phase)), m = i == 0 ? 1 : -1;
            leg[i].xRot -= (o * 0.62F + lift * 0.3F) * amp;
            shin[i].xRot += lift * 0.95F * amp;
            arm[i].xRot += o * (i == 0 ? 0.12F : 0.45F) * amp + Mth.sin(age * 0.06F + i * 2) * 0.03F;
            low[i].xRot -= Math.max(0, -o) * 0.25F * amp;
            // vela: fechada encosta nas costas, aberta enche e treme na ponta
            near[i].yRot = m * mix(-1.25F, -0.25F, open) + m * gust * 0.05F * open;
            near[i].zRot = m * mix(-0.35F, -0.10F, open);
            far[i].yRot = m * mix(0.95F, 0.35F, open) + m * (0.07F * open + 0.02F) * Mth.sin(age * 0.45F - 1 + i * 0.4F);
            far[i].zRot += m * gust * 0.03F * open;
            if (ride) { leg[i].xRot = -1.15F; leg[i].zRot = m * 0.55F; shin[i].xRot = 0.95F; }
        }
        float bounce = Math.abs(Mth.cos(phase)) * amp;
        rootBone.y -= bounce * 1.1F;
        body.xRot += amp * 0.24F + (ride ? sway * 0.35F : 0);
        body.zRot += s * amp * 0.05F; body.yRot -= s * amp * 0.08F;
        head.xRot -= amp * 0.2F + (ride ? sway * 0.3F : 0);
        head.zRot += Mth.sin(age * 0.05F) * 0.04F;
        body.yScale = 1 + Mth.sin(age * 0.09F) * 0.01F;
        sail.xRot += -sway * 0.2F + gust * 0.02F;
        mantle.xRot += sway * 0.12F;
        pennant.yRot += 0.25F * Mth.sin(age * 0.3F) * (0.4F + sway); pennant.zRot += 0.12F * Mth.sin(age * 0.37F + 1);
        for (int i = 0; i < 4; i++) { charm[i].xRot += -body.xRot * 0.5F + sway * 0.5F + 0.10F * Mth.sin(age * 0.17F + i); charm[i].zRot += 0.14F * Mth.sin(phase + i) * amp; }
        coil.zRot += s * amp * 0.12F;
        bell.xRot += 0.08F * Mth.sin(age * 0.12F) + s * amp * 0.2F;
        if (ride) { rootBone.y += 1; body.y += Mth.sin(age * 0.5F) * sway * 0.5F; arm[1].xRot = -0.75F; low[1].xRot = -0.55F; }
        switch (e.state()) {
            case Alien.STRIKE -> {   // recua o peso e estoca; o cavaleiro baixa a lanca e segura
                float back = ramp(t, 0, 6), go = snap(t, 6, 9), k = back * (1 - ramp(t, 12, 20));
                float a = ride ? mix(-0.95F, -1.25F, go) : mix(-0.15F, -1.35F, go);
                arm[0].xRot = mix(arm[0].xRot, a, k); low[0].xRot = mix(low[0].xRot, mix(-1.5F, -0.15F, go), k);
                weapon.xRot += k * mix(0.85F, 1.2F, go) * (tamer ? 0.6F : 1);
                body.yRot += k * mix(0.45F, -0.4F, go); body.xRot += k * mix(-0.12F, 0.35F, go);
                if (!ride) { leg[0].xRot += k * 0.35F * go; leg[1].xRot -= k * 0.55F * go; shin[1].xRot += k * 0.3F * go; }
            }
            case Alien.SHOOT -> {   // arpoador: ergue, mira, coice no tick 18 e puxa a corda com as duas maos
                float up = ramp(t, 0, 9), kick = bump(t, 17, 19, 25), pull = Mth.clamp((t - 23) / 11, 0, 1), k = up * (1 - ramp(t, 31, 36));
                arm[0].xRot = mix(arm[0].xRot, -1.5F, k); low[0].xRot = mix(low[0].xRot, -0.1F, k); weapon.xRot = mix(weapon.xRot, 1.55F, k);
                arm[1].xRot = mix(arm[1].xRot, -1.35F + Mth.sin(pull * PI * 3) * 0.4F, k); arm[1].yRot += k * 0.45F; low[1].xRot = mix(low[1].xRot, -0.35F - Math.abs(Mth.sin(pull * PI * 3)) * 0.8F, k);
                body.yRot += k * 0.35F; head.yRot -= k * 0.35F; body.xRot += k * 0.1F - kick * 0.4F; arm[0].xRot -= kick * 0.35F;
                leg[0].xRot += k * 0.3F; leg[1].xRot -= k * 0.35F; shin[1].xRot += k * 0.25F;
                harpoon.visible = t < 18 || t > 34;
            }
            case Alien.CALL -> {   // tres badaladas nos ticks 10, 20 e 30
                float k = bump(t, 0, 7, 40), c = t % 10, hit = t > 6 && t < 36 ? bump(c, 0, 2, 9) : 0;
                arm[0].xRot = mix(arm[0].xRot, -2.35F + hit * 0.35F, k); low[0].xRot = mix(low[0].xRot, -0.2F, k); weapon.xRot = mix(weapon.xRot, 2.2F, k);
                bell.xRot += Mth.sin(t * 1.25F) * 0.75F * k; arm[1].xRot = mix(arm[1].xRot, -1.9F, k); arm[1].zRot -= k * 0.6F;
                head.xRot -= k * 0.35F; body.xRot -= k * 0.18F; rootBone.y += hit * 0.8F;
            }
            default -> {}
        }
        if (rider) pennant.xRot += sway * 0.2F;
    }
}
