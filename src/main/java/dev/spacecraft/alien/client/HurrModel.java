package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Seis patas em dois trios alternados, cabeca baixa que marca o passo, cauda que varre. */
final class HurrModel extends AlienModel {
    private final ModelPart[][] leg = new ModelPart[2][], shin = new ModelPart[2][];
    private final ModelPart jaw = bone("jaw"), saddle = bone("saddle");
    private final ModelPart[] tail = bones("tail_", 1, 3);

    HurrModel(ModelPart r) {
        super(r);
        for (int i = 0; i < 2; i++) {
            String s = "leg_" + (i == 0 ? "right" : "left") + "_";
            leg[i] = bones(s, 1, 3);
            shin[i] = new ModelPart[] {bone(s + "1_lower"), bone(s + "2_lower"), bone(s + "3_lower")};
        }
    }

    @Override
    protected void act(Alien e) {
        float phase = e.gait(pt) * 2 * PI / 2.1F, amp = Math.min(1.3F, pace * 0.8F), t = state, open = e.open.get(pt), sway = e.sway.get(pt), run = Mth.clamp(pace - 1, 0, 1);
        for (int i = 0; i < 2; i++) for (int k = 0; k < 3; k++) {
            float p = phase + ((i + k) % 2 == 0 ? 0 : PI) + k * 0.35F, o = Mth.sin(p), l = Math.max(0, Mth.cos(p));
            leg[i][k].xRot -= (o * 0.5F + l * 0.18F) * amp;
            shin[i][k].xRot += l * 0.75F * amp;
            leg[i][k].zRot += (i == 0 ? 1 : -1) * 0.04F * amp;
        }
        float hop = Mth.sin(phase * 2);
        body.y += hop * 0.55F * amp - run * Math.abs(Mth.sin(phase)) * 1.4F;
        body.xRot += Mth.sin(phase) * 0.035F * amp * (1 + run); body.zRot += Mth.sin(phase) * 0.025F * amp;
        neck.xRot += -hop * 0.06F * amp + Mth.sin(age * 0.045F) * 0.04F + open * 0.16F;
        head.xRot += hop * 0.05F * amp + open * 0.18F;
        head.zRot += Mth.sin(age * 0.05F + 1) * 0.03F;
        float chew = pace < 0.1F && open < 0.3F && Mth.sin(age * 0.021F) > 0.2F ? 1 : 0;
        jaw.xRot += chew * Math.max(0, Mth.sin(age * 0.33F)) * 0.18F + open * 0.12F;
        jaw.yRot += chew * Mth.cos(age * 0.33F) * 0.06F;
        if (open > 0.3F && pace < 0.2F) { float paw = Math.max(0, Mth.sin(age * 0.2F)); leg[0][0].xRot -= paw * 0.5F; shin[0][0].xRot += paw * 0.8F; }   // cava o chao antes de investir
        for (int i = 0; i < 3; i++) { tail[i].yRot += Mth.sin(age * 0.055F - i * 0.8F) * (0.13F + 0.1F * open); tail[i].xRot += sway * 0.22F + Mth.sin(phase - i) * 0.05F * amp; }
        body.yScale = 1 + Mth.sin(age * 0.055F) * 0.012F;
        saddle.y -= Math.abs(hop) * amp * 0.25F;
        if (e.state() == Alien.STRIKE) {   // baixa a cabeca, trava e levanta os chifres no tick 9
            float in = ramp(t, 0, 5), up = snap(t, 6, 9), k = in * (1 - ramp(t, 13, 22));
            neck.xRot += k * mix(0.55F, -0.55F, up); head.xRot += k * mix(0.45F, -0.45F, up);
            body.z += k * mix(2.5F, -4, up); body.xRot += k * mix(0.1F, -0.13F, up);
            for (int i = 0; i < 2; i++) { leg[i][0].xRot -= k * 0.3F * up; leg[i][2].xRot += k * 0.35F * up; }
            jaw.xRot += k * up * 0.35F;
        }
    }
}
