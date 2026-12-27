package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Okrun;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Pedras que flutuam: cada uma tem seu balanco, e todas se afastam do miolo quando ele esquenta. Estatua: tudo encosta e para. */
final class OkrunModel extends AlienModel {
    private final ModelPart rootBone = bone("root"), jaw = bone("jaw");
    private final ModelPart[] leg = pair("leg_"), shield = pair("shield_"), slab = bones("slab_", 1, 6), spire = bones("spire_", 1, 5), low = new ModelPart[2], shin = new ModelPart[2];
    private final boolean spark;

    OkrunModel(ModelPart r, String id) {
        super(r);
        spark = id.endsWith("spark");
        for (int i = 0; i < 2; i++) { String s = i == 0 ? "right" : "left"; low[i] = bone("arm_" + s + "_lower"); shin[i] = bone("leg_" + s + "_lower"); }
    }

    @Override
    protected void act(Alien e) {
        boolean big = e.is("colossus"), guard = e.is("guardian"), smith = e.is("smith");
        float live = Mth.clamp(e.open.get(pt) / 0.6F, 0, 1), heat = Mth.clamp(e.open.get(pt) - 0.6F, 0, 0.6F) * 2.5F, slow = big ? 0.5F : 1;
        float phase = e.gait(pt) * 2 * PI / (big ? 4.2F : guard ? 2.4F : 2), amp = Math.min(1.2F, pace * 0.8F) * live, s = Mth.sin(phase), t = state;
        for (int i = 0; i < slab.length; i++) {
            ModelPart p = slab[i];
            float w = age * 0.06F * slow + i * 1.9F, away = Mth.sin(w) * 0.03F + heat * 0.11F;
            // cada pedra se afasta na direcao em que ja estava; apagado, encostam todas
            float cy = spark ? 0 : big ? -16 : -7, k = 1 + away * live - (1 - live) * 0.14F;
            p.x *= k; p.z *= k; p.y = cy + (p.y - cy) * k + Mth.sin(w * 0.8F + 1) * (big ? 0.8F : 0.45F) * live;
            p.xRot += Mth.sin(w * 0.7F) * 0.04F * live; p.zRot += Mth.cos(w * 0.9F) * 0.04F * live;
        }
        for (int i = 0; i < 5; i++) spire[i].y += Mth.sin(age * 0.05F * slow + i) * 0.8F * live - heat * 2;
        if (spark) { spark(e, live, heat, t); return; }
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s, l = Math.max(0, i == 0 ? Mth.cos(phase) : -Mth.cos(phase)), m = i == 0 ? 1 : -1;
            leg[i].xRot -= o * 0.5F * amp + l * 0.2F * amp; shin[i].xRot += l * 0.6F * amp; shin[i].y += l * amp * (big ? 1.5F : 0.7F) + Mth.sin(age * 0.05F + i) * 0.15F * live;
            leg[i].zRot += m * 0.02F;
            arm[i].xRot += o * 0.3F * amp * (guard ? 0.3F : 1) + Mth.sin(age * 0.05F * slow + i * 2) * 0.04F * live;
            arm[i].y += Mth.sin(age * 0.07F * slow + i * 1.3F) * (big ? 0.9F : 0.4F) * live;
            low[i].y += (Mth.sin(age * 0.07F * slow + i * 1.3F - 0.8F) * (big ? 1 : 0.4F) + heat * (big ? 2 : 0.8F)) * live - (1 - live) * 0.8F;
            arm[i].zRot += m * heat * 0.08F;
        }
        float land = (1 - Math.abs(Mth.cos(phase))) * amp;
        rootBone.y += land * (big ? 1.8F : 0.8F);
        body.y += Mth.sin(age * 0.05F * slow) * 0.35F * live + land * 0.6F;
        body.zRot += s * amp * (big ? 0.06F : 0.045F); body.yRot += s * amp * 0.08F;
        head.y += Mth.sin(age * 0.055F * slow + 0.7F) * (big ? 0.9F : 0.5F) * live - heat * (big ? 1.5F : 0.7F) + (1 - live) * 1.2F;
        head.xRot += (1 - live) * 0.35F;
        jaw.xRot += heat * 0.15F;
        if (guard) for (int i = 0; i < 2; i++) { shield[i].z += Mth.sin(age * 0.06F + i) * 0.3F * live; if (e.state() == Alien.IDLE && heat > 0) { arm[i].yRot += (i == 0 ? -1 : 1) * heat * 0.35F; } }   // fecha os escudos na frente
        int hit = ((Okrun) e).hitTick();
        switch (e.state()) {
            case Alien.STRIKE -> {
                float up = ramp(t, 0, hit - 5), down = snap(t, hit - 4, hit), k = up * (1 - ramp(t, hit + 6, hit + (big ? 21 : 12)));
                if (guard) { for (int i = 0; i < 2; i++) { arm[i].xRot += k * mix(0.5F, -0.75F, down); low[i].z -= k * down * 4; } body.xRot += k * mix(-0.15F, 0.3F, down); }
                else {
                    arm[0].xRot = mix(arm[0].xRot, mix(-2.9F, -0.65F, down), k); low[0].xRot = mix(low[0].xRot, mix(-0.5F, -0.1F, down), k);
                    if (big) { arm[1].xRot = mix(arm[1].xRot, mix(-2.9F, -0.65F, down), k); low[0].y += k * down * 6; low[1].y += k * down * 6; }
                    body.xRot += k * mix(-0.25F, big ? 0.6F : 0.4F, down); body.yRot += big ? 0 : k * mix(0.3F, -0.25F, down); rootBone.y += k * down * (big ? 3 : 1);
                }
            }
            case Alien.HURL -> {   // arranca um pedaco do proprio peito e joga no tick 26
                float grab = bump(t, 0, 9, 15), up = ramp(t, 10, 20), go = snap(t, 21, 26), k = ramp(t, 8, 13) * (1 - ramp(t, 29, 38));
                arm[1].xRot = mix(arm[1].xRot, -1.1F, grab); arm[1].yRot += grab * -0.5F; arm[0].xRot = mix(arm[0].xRot, mix(-3.0F * up, -0.9F, go), k);
                body.yRot += k * mix(0.45F, -0.4F, go); body.xRot += k * mix(-0.2F, 0.35F, go); slab[1].z -= grab * 3;
            }
            case Alien.CALL -> {   // ruge: as pedras voam para fora e a mandibula cai
                float k = bump(t, 4, 14, 34);
                for (ModelPart p : slab) { p.x *= 1 + k * 0.35F; p.z *= 1 + k * 0.3F; }
                for (int i = 0; i < 2; i++) { arm[i].xRot -= k * 0.4F; arm[i].zRot += (i == 0 ? 1 : -1) * k * 0.7F; }
                head.xRot -= k * 0.5F; jaw.xRot += k * 0.7F; body.xRot -= k * 0.15F; body.zRot += Mth.sin(t * 2.3F) * 0.02F * k;
            }
            case Alien.GREET -> { float k = bump(t, 0, 8, 42); arm[1].xRot = mix(arm[1].xRot, -1.5F, k); body.xRot += k * 0.2F; head.y -= bump(t, 10, 15, 22) * 2.5F; }
            default -> {}
        }
        if (smith) weapon.xRot -= e.state() == Alien.STRIKE ? 0 : (arm[0].xRot - arm[0].getInitialPose().xRot) * 0.6F;
    }

    /** A Faisca nao tem pernas: quica no ar e as cascas giram em volta. */
    private void spark(Alien e, float live, float heat, float t) {
        body.y += Mth.sin(age * 0.13F) * 1.3F * live + (1 - live) * 3.4F - Math.abs(Mth.sin(e.gait(pt) * 3)) * 2.5F * pace * live;
        body.xRot += pace * 0.25F * live;
        float spin = age * (0.03F + heat * 0.05F) * live;
        for (int i = 1; i < 4; i++) { ModelPart p = slab[i]; float c = Mth.cos(spin), n = Mth.sin(spin), x = p.x, z = p.z; p.x = x * c - z * n; p.z = x * n + z * c; p.yRot -= spin; }
        if (e.state() == Alien.HURL) { float in = bump(t, 0, 9, 13), out = bump(t, 11, 13, 22); for (ModelPart p : slab) { float k = 1 - in * 0.2F + out * 0.5F; p.x *= k; p.y *= k; p.z *= k; } body.z += -out * 2 + in * 2; }
        if (e.state() == Alien.STRIKE) { float k = bump(t, 0, 7, 16); body.z -= k * 6; head.xRot += k * 0.5F; }
    }
}
