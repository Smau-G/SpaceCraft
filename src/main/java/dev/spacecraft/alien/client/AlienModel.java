package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.creature.client.CreatureModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Partes de movimento que todos os povos usam: passada que nao escorrega, respiro, golpe, queda. Angulos em radianos; negativo em x leva a perna para a frente. */
abstract class AlienModel extends CreatureModel<Alien> {
    protected static final float PI = Mth.PI, D = Mth.DEG_TO_RAD;
    protected final ModelPart body = bone("body"), waist = bone("waist"), chest = bone("chest"), neck = bone("neck"), head = bone("head");
    protected final ModelPart[] arm = pair("arm_"), fore = pair("forearm_"), hand = pair("hand_");
    protected final ModelPart weapon = bone("weapon");
    /** Quanto anda agora: 0 parado, 1 no passo normal, mais que 1 correndo. */
    protected float pace, age, state, die;

    AlienModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    protected final ModelPart[] pair(String n) { return new ModelPart[] {bone(n + "right"), bone(n + "left")}; }

    @Override
    protected final void pose(Alien e, float age, float yaw, float pitch) {
        this.age = age + e.getId() * 13;
        pace = Mth.clamp(e.pace.get(pt) / 0.11F, 0, 2);
        state = e.stateAge(pt);
        die = e.deathTime > 0 ? Mth.clamp((e.deathTime + pt) / 16, 0, 1) : 0;
        head.yRot += yaw * 0.7F;
        neck.yRot += yaw * 0.3F;
        head.xRot += pitch * 0.8F;
        act(e);
        float k = e.hurtKick.get(pt);
        chest.xRot -= k; head.xRot += k * 1.2F; head.zRot += k * 0.6F;
    }

    protected abstract void act(Alien e);

    /** Perna de tres juntas que anda na ponta do pe. */
    protected final class Leg {
        final ModelPart a, b, c, d;
        final float na, nb, nc;
        Leg(String suffix, float[] n) { a = bone("leg_" + suffix); b = bone("shin_" + suffix); c = bone("ankle_" + suffix); d = bone("foot_" + suffix); na = n[0]; nb = n[1]; nc = n[2]; }
        /** phase em radianos; amp 0 a 1,5; crouch dobra o joelho. */
        void step(float phase, float amp, float crouch) {
            float fwd = Mth.sin(phase), lift = Math.max(0, Mth.cos(phase));
            a.xRot = na - fwd * 0.52F * amp - lift * 0.22F * amp - crouch * 0.5F;
            b.xRot = nb + lift * 0.85F * amp + crouch;
            c.xRot = nc - lift * 0.45F * amp + Math.max(0, -fwd) * 0.18F * amp - crouch * 0.5F;
            d.xRot = -(a.xRot + b.xRot + c.xRot) + lift * 0.5F * amp + Math.max(0, -fwd - 0.55F) * 1.1F * amp;
        }
    }

    /** Media das duas pernas desenhadas no meio do passo: e a pose parada. */
    protected final float[] neutral(String... bones) {
        float[] r = new float[bones.length];
        for (int i = 0; i < bones.length; i++) r[i] = (bone(bones[i] + "_right").getInitialPose().xRot + bone(bones[i] + "_left").getInitialPose().xRot) / 2;
        return r;
    }

    /** 0 antes de a, 1 depois de b, com arranque e chegada macios. */
    protected static float ramp(float t, float a, float b) { float x = Mth.clamp((t - a) / (b - a), 0, 1); return x * x * (3 - 2 * x); }
    /** Sobe ate b e volta ate c. */
    protected static float bump(float t, float a, float b, float c) { return t < b ? ramp(t, a, b) : 1 - ramp(t, b, c); }
    /** Golpe: acelera ate o fim. */
    protected static float snap(float t, float a, float b) { float x = Mth.clamp((t - a) / (b - a), 0, 1); return x * x * x; }
    protected static float mix(float from, float to, float f) { return Mth.lerp(f, from, to); }
}
