package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Tudo macio: o chapeu chega depois do corpo, o corpo incha e murcha como quem respira pela pele. */
final class PauruModel extends AlienModel {
    private final ModelPart[] leg = pair("leg_"), veil = bones("veil_", 1, 18), root = bones("root_", 1, 8), shelf = bones("cap_", 1, 2);
    private final ModelPart[] up = new ModelPart[4], lo = new ModelPart[4];
    private final ModelPart bud = bone("head_bud"), lantern = bone("lantern"), garden = bone("garden"), small = bone("garden_small"), crown = bone("crown");

    PauruModel(ModelPart r) {
        super(r);
        String[] n = {"front_right", "front_left", "back_right", "back_left"};
        for (int i = 0; i < 4; i++) { up[i] = bone("leg_" + n[i]); lo[i] = bone("leg_" + n[i] + "_lower"); }
    }

    @Override
    protected void act(Alien e) {
        boolean sprout = e.is("sprout"), healer = e.is("healer"), walker = e.is("walker"), mother = e.is("rootmother");
        float phase = e.gait(pt) * 2 * PI / (sprout ? 0.6F : walker ? 2.2F : 1.5F), amp = Math.min(1.3F, pace * 0.8F), s = Mth.sin(phase), sway = e.sway.get(pt), t = state, open = e.open.get(pt);
        float breath = Mth.sin(age * (mother ? 0.035F : 0.08F));
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s;
            leg[i].xRot -= o * (sprout ? 1.0F : 0.6F) * amp;
            arm[i].xRot += o * 0.35F * amp * (healer && i == 0 ? 0.2F : 1) + Mth.sin(age * 0.05F + i * 2) * 0.05F;
            arm[i].zRot += (i == 0 ? 1 : -1) * (0.05F + breath * 0.05F);
        }
        for (int i = 0; i < 4; i++) {
            float p = phase + (i == 0 || i == 3 ? 0 : PI) + (i > 1 ? 0.4F : 0), l = Math.max(0, Mth.cos(p));
            up[i].xRot += -Mth.sin(p) * 0.45F * amp - l * 0.12F * amp; lo[i].xRot += l * 0.6F * amp; lo[i].zRot += (i % 2 == 0 ? 1 : -1) * l * 0.2F * amp;
        }
        body.zRot += s * amp * (sprout ? 0.18F : 0.05F);
        body.y += Math.abs(Mth.cos(phase)) * amp * (sprout ? -1.2F : -0.6F);
        // o chapeu e pesado: atrasa um quarto de passo e abre e fecha com a respiracao
        head.zRot += Mth.sin(phase - 0.9F) * amp * (sprout ? 0.14F : 0.05F) + Mth.sin(age * 0.045F) * (mother ? 0.008F : 0.03F);
        head.xRot += Mth.sin(phase * 2 - 1.1F) * amp * 0.05F;
        scale(head, 1 + breath * (mother ? 0.008F : 0.014F) + open * 0.05F, 1 - breath * 0.018F);
        float air = (float) e.getDeltaMovement().y;
        if (sprout && !e.onGround()) { scale(head, 1.08F, Mth.clamp(1 - air * 0.8F, 0.85F, 1.15F)); for (int i = 0; i < 2; i++) { arm[i].zRot += (i == 0 ? 1 : -1) * 1.2F; leg[i].xRot += (i == 0 ? 0.5F : -0.5F); } }
        bud.zRot += Mth.sin(age * 0.11F) * 0.08F + Mth.sin(phase * 2 - 1.6F) * amp * 0.2F;
        for (int i = 0; i < veil.length; i++) {
            veil[i].xRot += sway * 0.45F + Mth.sin(age * 0.06F + i * 0.9F) * 0.07F + Mth.sin(phase * 2 - 1.2F + i * 0.4F) * amp * 0.09F;
            veil[i].zRot += Mth.sin(age * 0.05F + i * 1.4F) * 0.07F;
        }
        garden.zRot += Mth.sin(phase - 0.8F) * amp * 0.05F + Mth.sin(age * 0.04F) * 0.02F; garden.xRot += Mth.sin(phase * 2 - 0.9F) * amp * 0.03F;
        small.zRot += Mth.sin(phase - 1.3F) * amp * 0.09F + Mth.sin(age * 0.06F + 1) * 0.03F;
        for (int i = 0; i < 8; i++) { root[i].zRot += Mth.sin(age * 0.03F + i * 1.7F) * 0.03F; root[i].yRot += Mth.sin(age * 0.021F + i) * 0.03F; }
        for (int i = 0; i < 2; i++) shelf[i].zRot += Mth.sin(age * 0.035F + i * 2) * 0.03F;
        crown.zRot += Mth.sin(age * 0.045F) * 0.05F;
        switch (e.state()) {
            case Alien.GREET -> {
                float k = bump(t, 0, 10, mother ? 66 : 42);
                body.xRot += bump(t, 4, 14, 28) * (mother ? 0.03F : 0.28F); head.xRot += bump(t, 6, 16, 30) * (mother ? 0.1F : 0.2F);
                for (int i = 0; i < 2; i++) if (!(healer && i == 0)) { arm[i].xRot = mix(arm[i].xRot, -0.9F, k); arm[i].zRot += (i == 0 ? 1 : -1) * k * 0.7F; }
                if (sprout) body.y -= Math.abs(Mth.sin(t * 0.4F)) * k * 3;
                for (ModelPart v : veil) v.zRot += Mth.sin(t * 0.5F) * 0.15F * k;
            }
            case Alien.CALL -> {   // ergue o lampiao; a luz sai no tick 22
                float k = bump(t, 0, 18, 46), push = bump(t, 18, 23, 36);
                arm[0].xRot = mix(arm[0].xRot, -1.9F + push * 0.5F, k); arm[1].xRot = mix(arm[1].xRot, -1.4F, k); arm[1].zRot -= 0.3F * k;
                body.y -= k * 1.5F; head.xRot -= k * 0.25F; lantern.zRot += Mth.sin(t * 0.7F) * 0.3F * k; scale(lantern, 1 + push * 0.35F, 1 + push * 0.35F);
                for (ModelPart v : veil) v.xRot -= 0.3F * push;
            }
            case Alien.HURL -> {   // murcha, enche e solta os esporos no tick 14
                float in = bump(t, 0, 9, 14), out = bump(t, 11, 15, 38);
                scale(head, 1 - in * 0.12F + out * 0.16F, 1 + in * 0.14F - out * 0.18F); body.yScale = 1 + in * 0.05F - out * 0.06F;
                head.yRot += Mth.sin(t * 1.4F) * 0.03F * out;
                for (int i = 0; i < 2; i++) arm[i].zRot += (i == 0 ? 1 : -1) * out * 1.1F;
                for (ModelPart v : veil) { v.zRot += Mth.sin(t + v.x) * 0.25F * out; }
            }
            case Alien.STRIKE -> {   // Andarilho: empina e pisa no tick 13
                float back = bump(t, 0, 9, 13), fall = bump(t, 12, 14, 27);
                body.xRot += -back * 0.5F + fall * 0.12F; body.y -= back * 5; body.y += fall * 1.5F;
                for (int i = 0; i < 2; i++) { up[i].xRot -= back * 0.7F; lo[i].xRot += back * 0.9F; up[i + 2].xRot += back * 0.5F; }
                garden.xRot += back * 0.25F - fall * 0.2F; head.xRot += back * 0.3F;
            }
            default -> {}
        }
        if (healer) weapon.xRot -= (arm[0].xRot - arm[0].getInitialPose().xRot) + body.xRot;
    }
}
