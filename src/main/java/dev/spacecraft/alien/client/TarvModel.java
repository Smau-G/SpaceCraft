package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Tarv;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Os cinco Tarv. O leque de escuta e o rosto deles: fechado andando, armado na briga, todo aberto quando param para ouvir. */
final class TarvModel extends AlienModel {
    private final ModelPart[][] fan = new ModelPart[4][], gown = new ModelPart[3][];
    private final ModelPart shield = bone("shield"), bell = bone("bell"), clapper = bone("clapper"), note = bone("note"), horn = bone("horn"), jaw = bone("jaw");
    private final ModelPart clothF = bone("cloth_front"), clothB = bone("cloth_back"), train = bone("train"), tip = bone("tip");
    private final ModelPart[] low = pair("arm_low_"), lowFore = pair("forearm_low_"), pipe = pair("pipe_"), tail = bones("tail_", 1, 3);
    private final Leg[] legs;
    private final float stride;

    TarvModel(ModelPart root, String id) {
        super(root);
        String[] sets = {"fan_right_", "fan_left_", "plume_right_", "plume_left_"};
        for (int i = 0; i < 4; i++) fan[i] = bones(sets[i], 1, 5);
        int[] n = {6, 5, 4};
        for (int t = 0; t < 3; t++) { gown[t] = new ModelPart[n[t]]; for (int i = 0; i < n[t]; i++) gown[t][i] = bone("gown_" + (t + 1) + "_" + (i + 1) + "_flap"); }
        float[] r = neutral("leg", "shin", "ankle");
        legs = new Leg[] {new Leg("right", r), new Leg("left", r)};
        stride = id.endsWith("scout") ? 2.1F : id.endsWith("breaker") ? 3.1F : 2.5F;
    }

    @Override
    protected void act(Alien e) {
        float open = e.open.get(pt), sway = e.sway.get(pt), phase = e.gait(pt) * 2 * PI / stride, amp = Math.min(1.25F, pace * 0.8F);
        boolean listening = e.state() == Alien.ALERT;
        fans(open, listening);
        float breath = Mth.sin(age * 0.07F);
        chest.xRot += breath * 0.025F;
        if (listening) {   // procura o som: gira a cabeca em paradas curtas
            float s = Mth.sin(state * 0.32F);
            head.zRot += Math.signum(s) * Mth.sqrt(Math.abs(s)) * 0.2F * ramp(state, 2, 7);
            head.xRot -= 0.12F * open;
        }
        if (e.is("scout")) scout(e, phase, amp, sway);
        else if (e.is("commander")) commander(e, sway);
        else walker(e, phase, amp, sway);
        if (die > 0) fall();
    }

    private void fans(float open, boolean listening) {
        for (int s = 0; s < 4; s++) for (int i = 0; i < 5; i++) {
            ModelPart p = fan[s][i];
            float o = Mth.clamp(open * 1.25F - i * 0.07F, -0.05F, 1.15F), rx = p.getInitialPose().xRot, rz = p.getInitialPose().zRot;
            float tremor = listening ? Mth.sin(age * 1.1F + i * 1.7F + s) * 0.05F : Mth.sin(age * 0.09F + i * 0.9F + s * 2) * 0.03F;
            p.xRot = mix(-1.45F + i * 0.10F, rx, o) + tremor * 0.6F;
            p.zRot = mix(rz * 0.42F, rz, o) + (s % 2 == 0 ? -1 : 1) * tremor * o;
        }
    }

    private void walker(Alien e, float phase, float amp, float sway) {
        boolean breaker = e.is("breaker"), shielded = e.is("shieldbearer");
        float s = Mth.sin(phase), bob = Math.abs(Mth.cos(phase));
        legs[0].step(phase, amp, die * 0.9F);
        legs[1].step(phase + PI, amp, die * 0.9F);
        body.y += (1 - bob) * amp * (breaker ? 1.6F : 1.1F) - amp * 0.3F;
        body.zRot += s * amp * (breaker ? 0.07F : 0.035F);
        body.yRot += s * amp * 0.10F;
        chest.yRot -= s * amp * 0.17F;
        chest.xRot += amp * 0.07F;
        head.yRot += s * amp * 0.07F;
        head.xRot -= amp * 0.05F;
        clothF.xRot += -0.55F * sway - Math.abs(s) * amp * 0.12F + Mth.sin(age * 0.09F) * 0.03F;
        clothB.xRot += 0.6F * sway + Mth.sin(phase * 2) * amp * 0.08F + Mth.sin(age * 0.08F + 1) * 0.03F;
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? s : -s;
            if (!shielded) { arm[i].xRot += o * 0.45F * amp + Mth.sin(age * 0.06F + i * 2) * 0.03F; fore[i].xRot -= Math.max(0, -o) * 0.25F * amp; }
            arm[i].zRot += (i == 0 ? 1 : -1) * Mth.sin(age * 0.07F) * 0.02F;
        }
        float t = state;
        int hit = ((Tarv) e).hitTick();
        if (breaker) {
            clapper.xRot += Mth.sin(phase - 0.6F) * amp * 0.5F + Mth.sin(age * 0.1F) * 0.06F;
            if (e.state() == Alien.STRIKE) {   // ergue o sino, segura, despenca
                float up = ramp(t, 0, hit - 5), down = snap(t, hit - 4, hit), back = ramp(t, hit + 8, hit + 20), k = up * (1 - back);
                arm[0].xRot = mix(arm[0].xRot, mix(-2.9F, -0.75F, down), k);
                arm[0].zRot = mix(arm[0].zRot, mix(-0.15F, 0.1F, down), k);
                fore[0].xRot = mix(fore[0].xRot, mix(-0.35F, -0.1F, down), k);
                arm[1].xRot = mix(arm[1].xRot, mix(0.5F, -0.9F, down), k);
                chest.xRot += k * mix(-0.42F, 0.62F, down);
                chest.yRot += k * mix(0.35F, -0.2F, down);
                body.y += k * mix(-1, 3.5F, down);
                legs[0].step(phase, amp, k * down * 0.35F); legs[1].step(phase + PI, amp, k * down * 0.35F);
                float ring = t > hit ? (float) Math.exp(-(t - hit) * 0.16F) * Mth.sin((t - hit) * 1.9F) : 0;
                clapper.xRot += ring * 1.1F;
                bell.zRot += ring * 0.08F;
                for (ModelPart p : pipe) { float q = 1 + Math.abs(ring) * 0.35F; p.xScale = p.zScale = q; p.yScale = 1 + Math.abs(ring) * 0.15F; }
            }
        } else if (shielded) {
            shield.xRot += Mth.sin(phase * 2) * amp * 0.03F;
            shield.y += Mth.sin(age * 0.07F) * 0.25F + bobbing(phase) * amp;
            if (e.state() == Alien.STRIKE) {
                float pull = bump(t, 0, hit - 3, hit), push = bump(t, hit - 3, hit, hit + 10);
                shield.z += pull * 3 - push * 9;
                shield.xRot += pull * 0.15F - push * 0.35F;
                chest.xRot += -pull * 0.2F + push * 0.4F;
                for (int i = 0; i < 2; i++) { arm[i].xRot += pull * 0.35F - push * 0.55F; fore[i].xRot += -pull * 0.3F + push * 0.45F; }
            } else if (e.state() == Alien.STUN) {
                float k = bump(t, 0, 4, 25);
                shield.y += k * 7; shield.xRot -= k * 0.9F; shield.zRot += k * 0.3F;
                chest.xRot -= k * 0.35F; head.zRot += k * Mth.sin(t * 0.9F) * 0.25F;
                for (ModelPart a : arm) a.xRot += k * 0.6F;
            }
        } else lance(e, t, hit);
    }

    private float bobbing(float phase) { return Mth.sin(phase * 2) * 0.4F; }

    /** Lanca: de pe andando, deitada para atirar, estocada de perto. A soma dos angulos ate a mao define para onde ela aponta. */
    private void lance(Alien e, float t, int hit) {
        float aim = Mth.clamp(e.aim.get(pt), 0, 1.05F);
        boolean stab = e.state() == Alien.STRIKE, shoot = e.state() == Alien.SHOOT;
        float kick = shoot ? bump(t, 20, 21.5F, 30) : 0, pull = stab ? bump(t, 0, hit - 3, hit) : 0, thrust = stab ? bump(t, hit - 3, hit, hit + 8) : 0;
        chest.yRot += aim * (0.45F + pull * 0.35F - thrust * 0.8F);
        chest.xRot += thrust * 0.3F - kick * 0.15F;
        head.yRot -= aim * 0.45F;
        arm[0].xRot = mix(arm[0].xRot, -0.75F + pull * 0.9F - thrust * 0.75F + kick * 0.35F, aim);
        arm[0].yRot += aim * -0.35F;
        fore[0].xRot = mix(fore[0].xRot, -0.95F - pull * 0.4F + thrust * 0.75F, aim);
        arm[1].xRot = mix(arm[1].xRot, -1.15F - thrust * 0.2F, aim);
        arm[1].yRot += aim * 0.55F;
        fore[1].xRot = mix(fore[1].xRot, -0.35F, aim);
        float sum = waist.xRot + chest.xRot + arm[0].xRot + fore[0].xRot;
        weapon.xRot = mix(-1.35F - sum, -sum - head.xRot * 0.2F, aim);
        weapon.yRot += aim * -0.12F;
        weapon.z += thrust * -3 + kick * 2;
    }

    private void scout(Alien e, float phase, float amp, float sway) {
        float gallop = Mth.clamp(pace - 1.1F, 0, 0.8F) / 0.8F, lag = mix(PI, 0.7F, gallop);
        legs[0].step(phase, amp, die); legs[1].step(phase + lag, amp, die);
        for (int i = 0; i < 2; i++) {
            float p = phase + PI * 0.9F + (i == 0 ? 0 : lag), f = Mth.sin(p), l = Math.max(0, Mth.cos(p));
            arm[i].xRot = 0.5F - f * 0.6F * amp;
            fore[i].xRot = -1.02F - l * 0.8F * amp;
            hand[i].xRot = -(arm[i].xRot + fore[i].xRot) + l * 0.7F * amp;
        }
        body.xRot += Mth.sin(phase + 0.5F) * amp * mix(0.04F, 0.2F, gallop);
        body.y += -Math.abs(Mth.sin(phase + 0.4F)) * amp * mix(0.8F, 2.4F, gallop);
        chest.xRot -= Mth.sin(phase + 0.9F) * amp * mix(0.03F, 0.22F, gallop);
        head.xRot -= body.xRot * 0.6F;
        for (int i = 0; i < 3; i++) { tail[i].yRot += Mth.sin(age * 0.12F - i * 0.9F) * (0.12F + 0.08F * i); tail[i].xRot += Mth.sin(phase - i * 0.8F) * amp * 0.15F - sway * 0.1F; }
        jaw.xRot += 0.06F + Mth.sin(age * 0.2F) * 0.04F;
        float t = state;
        if (e.state() == Alien.STRIKE) {
            int hit = ((Tarv) e).hitTick();
            float crouch = bump(t, 0, hit - 3, hit), leap = bump(t, hit - 3, hit, hit + 9);
            body.y += crouch * 3 - leap * 3; body.xRot += crouch * 0.15F - leap * 0.35F;
            legs[0].step(phase, amp, crouch * 0.7F); legs[1].step(phase, amp, crouch * 0.7F);
            for (int i = 0; i < 2; i++) { legs[i].a.xRot += leap * 0.7F; arm[i].xRot -= leap * 1.3F; fore[i].xRot += leap * 0.6F; }
            jaw.xRot += leap * 0.7F + crouch * 0.2F; head.xRot -= leap * 0.3F;
        } else if (e.state() == Alien.CALL) {   // senta, joga a cabeca para tras e a corneta sobe do lombo
            float k = bump(t, 0, 9, 50), blow = Math.max(bump(t, 10, 13, 26), bump(t, 32, 35, 48));
            body.xRot -= k * 0.62F; body.y += k * 2.5F;
            legs[0].step(0, 0, k * 0.55F); legs[1].step(0, 0, k * 0.55F);
            for (int i = 0; i < 2; i++) { legs[i].a.xRot += k * 0.3F; legs[i].d.xRot += k * 0.32F; arm[i].xRot += k * 0.75F; hand[i].xRot -= k * 0.2F; }
            neck.xRot -= k * 0.35F; head.xRot -= k * 0.35F; jaw.xRot += blow * 0.8F;
            horn.xRot -= k * 0.9F; horn.y -= k * 2;
            float q = 1 + blow * (0.12F + 0.06F * Mth.sin(age * 2.4F)); horn.xScale = horn.yScale = q;
        }
    }

    private void commander(Alien e, float sway) {
        float t = state, open = e.open.get(pt);
        body.y += Mth.sin(age * 0.075F) * 1.6F - 1;
        body.xRot += sway * 0.38F;
        waist.xRot -= sway * 0.12F; neck.xRot -= sway * 0.18F;
        for (int r = 0; r < 3; r++) for (int i = 0; i < gown[r].length; i++) {
            ModelPart f = gown[r][i];
            float a = 2 * PI * i / gown[r].length;
            f.xRot += Mth.sin(age * 0.075F - r * 0.7F + i * 0.4F) * 0.07F - open * 0.10F + sway * 0.5F * Mth.cos(a) * (r + 1) / 3 - sway * 0.12F;
        }
        tip.xRot += sway * 0.6F + Mth.sin(age * 0.07F) * 0.08F;
        train.xRot += sway * 0.7F + Mth.sin(age * 0.08F) * 0.05F;
        note.yRot += age * 0.09F; note.y += Mth.sin(age * 0.13F) * 0.5F;
        for (int i = 0; i < 2; i++) {   // as maos pequenas nunca param: contam alguma coisa
            low[i].xRot += Mth.sin(age * 0.05F + i * PI) * 0.06F;
            lowFore[i].xRot += Mth.sin(age * 0.16F + i * 2.1F) * 0.13F;
            lowFore[i].zRot += Mth.cos(age * 0.12F + i) * 0.10F;
        }
        arm[1].xRot += Mth.sin(age * 0.06F) * 0.05F; arm[1].zRot += Mth.sin(age * 0.05F) * 0.04F;
        float staff = -PI / 2;
        if (e.state() == Alien.SHOOT) {
            float k = bump(t, 0, 12, 46);
            arm[0].xRot = mix(arm[0].xRot, -1.35F, k); fore[0].xRot = mix(fore[0].xRot, -0.3F, k);
            chest.yRot += k * 0.35F; head.yRot -= k * 0.35F;
            float puls = t < 20 ? ramp(t, 6, 20) * 0.6F : Math.abs(Mth.sin((t - 20) / 6 * PI)) * 0.8F;
            note.xScale = note.yScale = note.zScale = 1 + puls * k;
            staff = mix(staff, -0.35F, k);
        } else if (e.state() == Alien.CALL) {
            float k = bump(t, 0, 12, 50);
            body.y -= k * 5;
            for (int i = 0; i < 2; i++) { arm[i].xRot = mix(arm[i].xRot, -2.3F, k); arm[i].zRot += (i == 0 ? 1 : -1) * k * 0.5F; fore[i].xRot = mix(fore[i].xRot, -0.25F, k); low[i].zRot += (i == 0 ? 1 : -1) * k * 0.7F; }
            head.xRot -= k * 0.35F;
            note.xScale = note.yScale = note.zScale = 1 + k * (0.7F + 0.3F * Mth.sin(age));
            for (ModelPart[] g : gown) for (ModelPart f : g) f.xRot -= k * 0.35F;
        }
        weapon.xRot = PI / 2 + staff - (body.xRot + waist.xRot + chest.xRot + arm[0].xRot + fore[0].xRot);
    }

    /** Os joelhos cedem, o leque fecha, ele cai para a frente. */
    private void fall() {
        float k = die * die;
        root.y = 0;
        body.y += k * 9;
        chest.xRot += k * 0.9F; head.xRot += k * 0.6F; body.zRot += k * 0.35F; body.xRot += k * 0.5F;
        for (int i = 0; i < 2; i++) arm[i].xRot -= k * 0.8F;
        shield.y += k * 9; shield.xRot -= k * 0.8F;
    }
}
