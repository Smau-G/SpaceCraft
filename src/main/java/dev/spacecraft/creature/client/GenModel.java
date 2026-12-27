package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.GenCreature;
import dev.spacecraft.creature.gen.GenKind;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Move qualquer bicho montado: cada corpo tem a sua passada; cabecas e dorsos tem vida propria por cima dela. */
public final class GenModel extends CreatureModel<GenCreature> {
    private static final ModelPart NONE = new ModelPart(List.of(), Map.of());
    private static final float PI = Mth.PI, TAU = Mth.TWO_PI;

    private final Map<String, ModelPart> parts;
    private final GenKind k;
    /** Pixels por pixel de fabrica, na altura e na largura. */
    private final float px;
    /** Radianos de passada por bloco andado. */
    private final float stride;

    // do quadro atual
    private GenCreature e;
    private float age, walk, move, run, act, snap, hide, alert, show, air, land, beat, lookX, lookY, phase;

    GenModel(ModelPart root, Map<String, ModelPart> parts, GenKind k, boolean sheer) {
        super(root, sheer ? RenderType::entityTranslucent : RenderType::entityCutoutNoCull);
        this.parts = parts;
        this.k = k;
        px = parts == null ? 1 : (float) Math.cbrt(k.width() * k.width() * k.height());
        double leg = switch (k.shape()) {
            case "own_ice_skater" -> 2.4;
            case "own_tumble_crab" -> 1.2;
            case "strider", "wader", "tripod" -> k.height() * 0.62;
            case "stalker", "crab", "swarm_mite" -> k.width() * 0.45;
            case "plated_crawler" -> k.width() * 0.3;
            case "golem" -> k.height() * 0.36;
            default -> k.height() * 0.45;
        };
        stride = (float) (TAU / Math.max(0.2, leg * 2.1));
    }

    private ModelPart p(String name) { return parts == null ? bone(name) : parts.getOrDefault(name, NONE); }

    @Override
    protected void pose(GenCreature e, float age, float headYaw, float headPitch) {
        this.e = e;
        this.age = age;
        phase = (e.getId() * 37 % 100) * 0.0628F;
        walk = e.gait(pt) * stride;
        move = Mth.clamp(e.pace.get(pt) * stride * 1.1F, 0, 1);
        run = Mth.clamp(e.run.get(pt), 0, 1);
        act = Mth.clamp(e.act.get(pt), 0, 1.2F);
        snap = e.snap.get(pt);
        hide = Mth.clamp(e.hide.get(pt), 0, 1);
        alert = Mth.clamp(e.alert.get(pt), 0, 1.1F);
        show = Mth.clamp(e.show.get(pt), 0, 1.1F);
        air = Mth.clamp(e.air.get(pt), 0, 1);
        land = e.land.get(pt);
        beat = e.beat(pt);
        lookY = Mth.clamp(headYaw, -0.9F, 0.9F);
        lookX = Mth.clamp(headPitch, -0.7F, 0.7F);
        p("ball").visible = false;
        switch (k.shape()) {
            case "quadruped" -> quadruped();
            case "hopper" -> hopper();
            case "strider" -> strider();
            case "wader" -> wader();
            case "plated_crawler" -> crawler();
            case "serpent" -> serpent();
            case "floater" -> floater();
            case "glider" -> glider();
            case "shoal_fish", "long_fish" -> fish();
            case "leviathan" -> leviathan();
            case "golem" -> golem();
            case "stalker" -> stalker();
            case "tripod" -> tripod();
            case "burrower" -> burrower();
            case "sessile" -> sessile();
            case "clam" -> clam();
            case "roller" -> roller();
            case "wisp" -> wisp();
            case "swarm_mite" -> mite();
            case "bird" -> bird();
            case "squat" -> squat();
            case "crab" -> crab();
            case "snail" -> snail();
            case "own_ore_tick" -> tick();
            case "own_void_jelly" -> jelly();
            case "own_rock_mimic" -> mimic();
            case "own_lantern_shoal" -> fish();
            case "own_choir_ray" -> choir();
            case "own_under_ice_hunter" -> hunter();
            case "own_sulfur_drake" -> drake();
            case "own_acid_petal" -> petal();
            case "own_galena_yak" -> yak();
            case "own_vent_crab" -> dancer();
            case "own_ribbon_eel" -> ribbon();
            case "own_ice_skater" -> skater();
            case "own_tumble_crab" -> tumbler();
            case "own_hull_barnacle" -> barnacle();
            case "own_lode_whale" -> lode();
            default -> {}
        }
        if (parts == null) return;
        head();
        back();
    }

    /** Onda lenta, cada bicho no seu tempo. */
    private float slow(float speed, float late) { return Mth.sin(age * speed + phase - late); }

    // ---------------------------------------------------------------- corpos

    private void quadruped() {
        ModelPart b = p("body");
        float s = Mth.sin(walk), c = Mth.cos(walk), breath = slow(0.08F, 0);
        b.y += -Math.abs(c) * move * (0.5F + run) * px + land * 5 * px + breath * 0.15F * px + act * 1.2F * px;
        b.xRot += run * move * s * 0.10F - act * 0.12F + snap * 0.22F - show * 0.05F;
        b.zRot += (1 - run) * move * s * 0.05F;
        p("rump").xRot += -run * move * c * 0.20F + act * 0.16F;
        p("neck").xRot += graze() * 1.0F - alert * 0.22F + act * 0.5F - snap * 0.9F - run * 0.15F + run * move * c * 0.12F;
        p("neck").yRot += slow(0.031F, 1) * 0.16F * (1 - move) + lookY * 0.35F;
        float swing = Mth.lerp(run, 0.62F, 0.95F) * move;
        // passo em X; na corrida as duas da frente vao quase juntas
        leg("leg_front_right", walk, swing, 1);
        leg("leg_front_left", walk + Mth.lerp(run, PI, 0.6F), swing, 1);
        leg("leg_back_right", walk + Mth.lerp(run, PI, 2.7F), swing, -1);
        leg("leg_back_left", walk + Mth.lerp(run, 0, 3.3F), swing, -1);
        for (String n : new String[] {"leg_front_right", "leg_front_left"}) { p(n).xRot += act * 0.45F - snap * 0.5F; p(n + "_lower").xRot += act * 0.3F; }
        tail(2, 0.18F);
    }

    /** Uma perna de duas juntas: o joelho dobra quando o pe vai para a frente. */
    private void leg(String n, float at, float swing, int knee) {
        p(n).xRot += Mth.sin(at) * swing;
        p(n + "_lower").xRot += knee * Math.max(0, -Mth.cos(at)) * swing * 1.25F;
    }

    private float graze() {
        boolean calm = k.niche().equals("grazer") && e.state() == GenCreature.IDLE;
        return calm ? Mth.clamp(Mth.sin(age * 0.013F + phase * 3) * 3 - 1, 0, 1) * (0.92F + 0.08F * Mth.sin(age * 0.5F)) : 0;
    }

    private void tail(int n, float wag) {
        for (int i = 1; i <= n; i++) {
            p("tail_" + i).yRot += (slow(0.11F, i * 0.8F) * wag + Mth.sin(walk - i * 0.7F) * 0.16F * move) * (1 + show) - e.turn.get(pt) * 0.02F;
            p("tail_" + i).xRot += run * 0.18F + alert * 0.12F - e.climb.get(pt) * 0.6F + slow(0.07F, i) * 0.03F;
        }
    }

    private void hopper() {
        ModelPart b = p("body");
        float up = e.climb.get(pt) * 2.4F, crouch = (1 - air) * (act * 0.8F + Math.max(0, land) * 2.2F);
        b.y += crouch * 4 * px + slow(0.09F, 0) * 0.15F * px;
        b.xRot += air * Mth.clamp(-up, -0.5F, 0.6F) + act * 0.2F - alert * 0.25F;
        p("neck").xRot += graze() * 1.2F - alert * 0.2F - air * Mth.clamp(-up, -0.4F, 0.4F) - snap * 0.6F;
        p("neck").yRot += slow(0.04F, 2) * 0.25F * (1 - air) + lookY * 0.3F;
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "right" : "left";
            p("leg_" + s).xRot += -crouch * 0.5F + air * 0.85F;
            p("leg_" + s + "_lower").xRot += crouch * 0.7F - air * 0.75F;
            p("leg_" + s + "_foot").xRot += -crouch * 0.2F + air * 0.7F;
            p("arm_" + s).xRot += air * 0.5F + slow(0.2F, i) * 0.06F + show * Mth.sin(age * 0.7F + i * PI) * 0.6F;
        }
        // a cauda corrige depois do pouso
        for (int i = 1; i < 4; i++) { p("tail_" + i).xRot += Mth.clamp(up * 0.35F, -0.3F, 0.35F) * air + land * 0.7F * (4 - i) * 0.4F; p("tail_" + i).yRot += slow(0.10F, i * 0.7F) * 0.13F; }
    }

    private void strider() {
        ModelPart b = p("body");
        b.y += (Mth.sin(walk * 2) * 0.7F * move + slow(0.05F, 0) * 0.3F + act * 4 + land * 6) * px;
        b.zRot += Mth.sin(walk) * 0.06F * move;
        b.xRot += act * 0.15F - snap * 0.1F;
        float g = graze();
        p("neck").xRot += g * 1.5F + Mth.sin(walk * 2 + 0.6F) * 0.07F * move + act * 0.4F - snap * 1.1F - alert * 0.15F;
        p("neck_2").xRot += g * 0.6F - Mth.sin(walk * 2) * 0.07F * move - snap * 0.4F;
        p("neck").yRot += slow(0.026F, 0) * 0.3F * (1 - move) + lookY * 0.4F;
        tall("leg_front_right", 0); tall("leg_front_left", PI); tall("leg_back_right", PI); tall("leg_back_left", 0);
        tail(1, 0.3F);
    }

    /** Perna comprida: a coxa avanca, o joelho recolhe e o pe chega primeiro. */
    private void tall(String n, float off) {
        float s = Mth.sin(walk + off), lift = Math.max(0, Mth.cos(walk + off)) * move, back = n.contains("back") ? -1 : 1, bend = act * 0.35F + Math.max(0, land) * 0.7F;
        p(n).xRot += -s * 0.42F * move - lift * 0.35F - bend * back;
        p(n + "_lower").xRot += lift * 0.75F + bend * 1.6F * back;
        p(n + "_foot").xRot += -lift * 0.35F - bend * 0.7F * back;
    }

    private void wader() {
        ModelPart b = p("body");
        b.y += (Mth.sin(walk * 2) * 0.6F * move + slow(0.05F, 0) * 0.25F + act * 3 + land * 5) * px;
        b.xRot += run * 0.2F + act * 0.2F;
        float g = graze();
        p("neck").xRot += g * 1.7F + act * 0.7F - snap * 1.4F + Mth.sin(walk * 2) * 0.12F * move;
        p("neck_2").xRot += g * 0.5F - Mth.sin(walk * 2) * 0.12F * move + act * 0.4F;
        p("neck").yRot += slow(0.03F, 0) * 0.3F * (1 - move) + lookY * 0.4F;
        for (int i = 0; i < 2; i++) {
            float at = walk + i * PI, s = Mth.sin(at), lift = Math.max(0, Mth.cos(at)) * move;
            String n = i == 0 ? "leg_front_right" : "leg_front_left";
            p(n).xRot += -s * 0.5F * move - lift * 0.5F;
            p(n + "_lower").xRot += lift * 1.1F;
            // parado, as vezes recolhe um pe
            float one = i == e.getId() % 2 ? Mth.clamp(slow(0.011F, 0) * 4 - 2, 0, 1) * (1 - move) : 0;
            p(n).xRot -= one * 1.1F;
            p(n + "_lower").xRot += one * 2.1F;
            float open = Math.max(show, Math.max(alert * 0.7F, run * 0.35F)), flap = Mth.sin(age * 0.8F) * 0.35F * open, side = i == 0 ? 1 : -1;
            p(i == 0 ? "wing_right_1" : "wing_left_1").zRot += side * (open * 1.35F + flap);
            p(i == 0 ? "wing_right_2" : "wing_left_2").zRot += side * flap;
        }
        tail(1, 0.12F);
    }

    private void crawler() {
        ModelPart b = p("body");
        b.y += (Mth.sin(walk * 2) * 0.25F * move + hide * 4 + act * 1.5F - alert * 0.8F + land * 4) * px;
        b.xRot += -act * 0.10F + snap * 0.12F;
        for (int i = 1; i < 4; i++) {
            float puff = Mth.sin(age * 0.07F + phase - i * 0.7F) * 0.35F + alert * 1.6F + show * Math.max(0, Mth.sin(age * 0.45F - i * 0.9F)) * 2;
            p("plate_" + i).y -= puff * px * (1 - hide);
            p("plate_" + i).xRot -= (alert * 0.12F + show * Math.max(0, Mth.sin(age * 0.45F - i * 0.9F)) * 0.16F) * (1 - hide);
            // a onda anda de tras para a frente
            for (int s = 0; s < 2; s++) paddle("leg_" + (s == 0 ? "right_" : "left_") + i, walk + i * 1.15F + s * PI, s == 0 ? 1 : -1, 0.42F);
        }
        p("mount_head").z += hide * 5 * px;
    }

    /** Perna lateral de artropode: varre para tras no chao e volta levantada. */
    private void paddle(String n, float at, int side, float sweep) {
        float lift = Math.max(0, Mth.cos(at)) * move;
        p(n).yRot += side * Mth.sin(at) * sweep * move;
        p(n).zRot += side * (lift * 0.38F - act * 0.18F + hide * 0.5F);
        p(n + "_lower").zRot -= side * (lift * 0.25F + hide * 0.5F);
    }

    private void serpent() {
        boolean swims = k.medium().equals("air") || k.medium().equals("water");
        float rear = Math.max(act, alert * 0.7F) * (swims ? 0 : 1);
        for (int i = 1; i < 10; i++) {
            ModelPart s = p("seg_" + i);
            float wave = Mth.sin(walk * (swims ? 0.5F : 0.8F) + (swims ? beat * 0.5F : 0) - i * 0.85F) * (swims ? 0.22F : 0.30F) * Math.max(swims ? 0.5F : 0.22F, move);
            s.yRot += (i > 1 ? e.body.bend(i - 1, pt) : 0) + wave;
            if (swims) s.xRot += Mth.sin(beat * 0.4F - i * 0.7F) * 0.07F;
            else s.xRot += slow(0.06F, i * 0.6F) * 0.012F;
        }
        // arma o bote: a frente sobe em S, o resto fica no chao
        p("seg_1").xRot -= rear * 0.55F - snap * 0.5F;
        p("seg_2").xRot += rear * 0.15F;
        p("seg_3").xRot += rear * 0.42F;
        p("seg_1").y -= rear * 6 * px;
        p("seg_1").z -= Math.max(0, snap) * 9 * px;
        p("mount_head").xRot += rear * 0.4F;
        root.y += hide * 3 * px;
    }

    private void floater() {
        float t = age * 0.105F + phase, puff = Mth.sin(t) * 0.5F + 0.5F, squeeze = puff * puff * (1 + run);
        ModelPart b = p("body");
        scale(b, 1 - squeeze * 0.09F + act * 0.10F, 1 + squeeze * 0.10F - act * 0.08F);
        b.y += (Mth.sin(t - 0.7F) * 1.5F) * px;
        b.xRot += Mth.clamp(move * 0.3F, 0, 0.3F);
        b.zRot += slow(0.04F, 1) * 0.05F;
        for (int i = 1; i < 5; i++) for (int s = 0; s < 2; s++) {
            String n = "tendril_" + (s == 0 ? "right_" : "left_") + i;
            float late = t - 1.1F - i * 0.3F - s * 0.2F;
            p(n).xRot += Mth.sin(late) * 0.20F + move * 0.5F + act * -0.5F + snap * 0.6F;
            p(n).zRot += (s == 0 ? 1 : -1) * (0.10F + squeeze * 0.18F + alert * 0.35F);
            p(n + "_b").xRot += Mth.sin(late - 0.9F) * 0.32F + move * 0.35F - act * 0.7F;
            p(n + "_b").zRot += Mth.sin(late * 0.7F) * 0.12F;
        }
    }

    private void glider() {
        ModelPart b = p("body");
        // bate uma vez e plana
        float w = beat * 0.75F, glide = Mth.lerp(run, 0.45F + 0.55F * Math.max(0, slow(0.03F, 0)), 1), dive = e.attack("dive") ? Math.max(0, snap) : 0;
        b.y += Mth.sin(w - 0.4F) * -0.9F * glide * px + land * 2;
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "wing_right_" : "wing_left_";
            p(n + 1).zRot += side * (Mth.sin(w) * 0.34F * glide + 0.05F + act * 0.5F - dive * 0.3F - hide * 0.25F);
            p(n + 2).zRot += side * (Mth.sin(w - 0.8F) * 0.42F * glide + act * 0.35F - hide * 0.2F);
            p(n + 3).zRot += side * (Mth.sin(w - 1.6F) * 0.5F * glide + 0.08F);
            p(n + 1).yRot += side * dive * 0.7F;
            p(n + 1).xRot += Mth.sin(w + 0.9F) * 0.08F * glide;
        }
        for (int i = 1; i < 4; i++) { p("tail_" + i).yRot += slow(0.09F, i * 0.8F) * 0.10F - e.turn.get(pt) * 0.03F; p("tail_" + i).xRot += Mth.sin(w - 1.2F - i * 0.5F) * 0.07F * glide + act * 0.3F; }
    }

    private void fish() {
        float w = beat * 1.9F, force = 0.35F + 0.65F * Math.max(move, run), dash = Math.max(0, snap);
        p("body").yRot += Mth.sin(w) * 0.10F * force;
        p("body").y += slow(0.08F, 0) * 0.5F * px;
        p("rump").yRot += Mth.sin(w - 0.8F) * 0.16F * force * (1 - dash);
        p("tail_1").yRot += Mth.sin(w - 1.6F) * 0.34F * force - e.turn.get(pt) * 0.03F;
        p("tail_2").yRot += Mth.sin(w - 2.3F) * 0.36F * force;
        p("tail_fin").yRot += Mth.sin(w - 3) * 0.45F * force;
        p("fin_right").zRot += Mth.sin(age * 0.25F + phase) * 0.2F; p("fin_left").zRot -= Mth.sin(age * 0.25F + phase) * 0.2F;
        p("fin_right").yRot += dash * 0.5F; p("fin_left").yRot -= dash * 0.5F;
        p("fin_top").zRot += Mth.sin(w - 0.5F) * 0.08F;
        if (!e.isInWater() && k.medium().equals("water")) { root.zRot = 1.45F; root.y = 5; p("body").yRot += Mth.sin(age * 1.1F) * 0.4F; }
    }

    private void leviathan() {
        float w = beat * 0.42F, a = 0.6F + 0.4F * move;
        p("body").y += Mth.sin(w) * 3 * px * 0.4F;
        p("body").xRot += Mth.sin(w - 0.5F) * 0.045F * a;
        p("head_block").xRot += Mth.sin(w + 0.6F) * 0.05F * a - act * 0.12F + snap * 0.25F;
        p("head_block").yRot += lookY * 0.1F + e.turn.get(pt) * 0.02F;
        p("rump").xRot += Mth.sin(w - 1.1F) * 0.09F * a;
        for (int i = 1; i < 4; i++) { p("tail_" + i).xRot += Mth.sin(w - 1.3F - i * 0.65F) * (0.10F + i * 0.045F) * a; p("tail_" + i).yRot -= e.turn.get(pt) * 0.03F; }
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            p("fin_front_" + n).zRot += side * Mth.sin(w - 0.4F) * 0.22F;
            p("fin_front_" + n + "_2").zRot += side * Mth.sin(w - 1.3F) * 0.26F;
            p("fin_back_" + n).zRot += side * Mth.sin(w - 1.8F) * 0.18F;
        }
    }

    private void golem() {
        float s = Mth.sin(walk), heavy = Math.abs(Mth.cos(walk));
        p("hips").y += (-heavy * 0.8F * move + land * 5 + hide * 5 + act * 1.5F) * px;
        p("hips").zRot += s * 0.05F * move;
        p("body").yRot += s * 0.12F * move + lookY * 0.2F;
        p("body").xRot += act * -0.28F + Math.max(0, snap) * 0.75F + hide * 0.5F + slow(0.05F, 0) * 0.02F + run * 0.12F;
        p("mount_head").yRot += slow(0.03F, 1) * 0.2F * (1 - move);
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "right" : "left";
            float at = walk + i * PI;
            p("leg_" + n).xRot += -Mth.sin(at) * 0.5F * move - hide * 0.7F;
            p("leg_" + n + "_lower").xRot += Math.max(0, Mth.cos(at)) * 0.5F * move + hide * 0.9F;
            // o ombro respira, porque as pedras nao encostam umas nas outras
            p("arm_" + n).y += slow(0.06F, 0.8F + i) * 0.6F * px;
            p("arm_" + n).xRot += Mth.sin(at) * 0.42F * move - act * 2.3F + Math.max(0, snap) * 1.5F;
            p("arm_" + n + "_lower").xRot += -act * 0.5F + snap * 0.5F - Math.max(0, -Mth.sin(at)) * 0.3F * move;
            p("arm_" + n).zRot += (i == 0 ? 1 : -1) * (alert * 0.3F + show * (0.35F + 0.15F * Mth.sin(age * 0.6F)));
            p("chest_" + n).y -= Math.max(0, slow(0.06F, 0.4F)) * 0.4F * px;
        }
    }

    private void stalker() {
        ModelPart b = p("body");
        b.y += (hide * 4 + act * 2.5F + slow(0.09F, 0) * 0.2F + land * 4 - alert) * px;
        b.xRot += act * 0.18F - snap * 0.35F - air * 0.2F;
        p("abdomen").xRot += slow(0.07F, 1) * 0.04F - act * 0.35F + show * Mth.sin(age * 0.9F) * 0.2F;
        for (int i = 1; i < 4; i++) for (int s = 0; s < 2; s++) {
            String n = "leg_" + (s == 0 ? "right_" : "left_") + i;
            int side = s == 0 ? 1 : -1;
            // tripe alternado, com tremor curto
            paddle(n, walk + (i + s) % 2 * PI, side, 0.36F);
            p(n).zRot += side * (hide * 0.35F + act * 0.22F + air * 0.35F);
            p(n + "_lower").zRot -= side * (hide * 0.4F + act * 0.2F - air * 0.4F);
            if (i == 1) p(n).zRot += side * (alert * 0.55F + Math.max(0, snap) * 0.5F);
        }
    }

    private void tripod() {
        ModelPart b = p("body");
        // o tronco gira 120 graus a cada passada inteira; a cabeca desfaz o giro
        b.y += (Mth.sin(walk * 1.5F) * 1.2F * move + slow(0.06F, 0) * 0.3F + act * 4 + land * 5 + hide * 6) * px;
        b.xRot += Mth.sin(walk) * 0.07F * move - act * 0.1F + snap * 0.2F;
        b.zRot += Mth.cos(walk) * 0.07F * move;
        for (int i = 1; i < 4; i++) {
            float at = walk + i * TAU / 3, lift = Math.max(0, Mth.sin(at)) * move, bend = act * 0.35F + hide * 0.5F + Math.max(0, land) * 0.6F;
            p("leg_" + i).xRot += -lift * 0.55F + Mth.cos(at) * 0.25F * move - bend;
            p("leg_" + i + "_lower").xRot += lift * 0.7F + bend * 1.7F;
        }
        p("body").yRot += show * Mth.sin(age * 0.3F) * 0.5F;
    }

    private void burrower() {
        for (int i = 1; i < 8; i++) {
            ModelPart s = p("seg_" + i);
            s.yRot += (i > 1 ? e.body.bend(i - 1, pt) : 0) + Mth.sin(walk - i * 0.9F) * 0.10F * move;
            // peristalse: um anel incha depois do outro
            float ring = Math.max(0, Mth.sin(walk * 1.4F + age * 0.05F - i * 0.95F)) * (0.05F + 0.07F * move);
            s.xScale = 1 + ring; s.yScale = 1 + ring;
            s.xRot += air * Mth.clamp(e.climb.get(pt) * 0.5F, -0.2F, 0.2F) + act * (i == 1 ? -0.4F : i == 3 ? 0.35F : 0);
        }
        p("seg_1").xRot += -snap * 0.3F;
        float open = Math.max(Math.max(act, snap), show * 0.6F) + 0.08F + slow(0.08F, 0) * 0.05F;
        for (int s = 0; s < 2; s++) for (int i = 1; i < 3; i++) {
            ModelPart q = p("plate_" + (s == 0 ? "right_" : "left_") + i);
            q.yRot += (s == 0 ? 1 : -1) * open * 0.55F;
            q.xRot += (i == 1 ? -1 : 1) * open * 0.55F;
        }
    }

    private void sessile() {
        float wind = slow(0.045F, 0), shut = hide, strike = Math.max(0, snap);
        p("stem_1").zRot += wind * 0.06F; p("stem_1").xRot += slow(0.037F, 1) * 0.05F - act * 0.35F + strike * 0.9F;
        p("stem_2").zRot += slow(0.045F, 0.8F) * 0.07F; p("stem_2").xRot += -act * 0.3F + strike * 0.8F;
        p("cup").xRot += strike * 0.5F - act * 0.2F;
        float open = 0.32F + slow(0.05F, 0) * 0.08F + act * 0.65F + show * 0.4F - shut * 0.45F - strike * 0.6F;
        p("gore_1").xRot += open; p("gore_2").xRot -= open;
        p("gore_right").zRot -= open; p("gore_left").zRot += open;
        for (int s = 0; s < 2; s++) for (int i = 1; i < 3; i++) p("root_" + (s == 0 ? "right_" : "left_") + i).zRot += (s == 0 ? 1 : -1) * act * 0.12F;
    }

    /** Uma tampa so, pesada: abre devagar, para e a lingua levanta a perola. */
    private void clam() {
        float open = Mth.clamp(show, 0, 1), breath = slow(0.03F, 0) * 0.5F + 0.5F;
        p("valve").xRot -= open * 0.95F + breath * 0.02F;
        p("tongue").y -= open * 3 * px;
        p("pearl").visible = !e.getMainHandItem().isEmpty() && open > 0.02F;
        p("pearl").y -= open * (1.5F + breath) * px;
        p("pearl").yRot += age * 0.02F;
    }

    private void roller() {
        boolean ram = k.attack().equals("ram") && e.state() == GenCreature.STRIKE || e.state() == GenCreature.FLEE;
        float curl = Math.max(hide, Math.max(run * (ram ? 1 : 0), act));
        boolean ball = curl > 0.72F;
        p("ball").visible = ball;
        p("body").visible = !ball;
        if (ball) {
            // giro igual a distancia andada
            p("ball").xRot = e.gait(pt) / (float) Math.max(0.2, k.height() * 0.5) + age * act * 0.5F;
            p("ball").y += slow(0.3F, 0) * 0.2F;
            return;
        }
        ModelPart b = p("body");
        b.y += (-Math.abs(Mth.cos(walk)) * 0.5F * move + curl * 3 + land * 3) * px;
        b.zRot += Mth.sin(walk) * 0.05F * move;
        p("plate_1").xRot += curl * 0.8F; p("plate_3").xRot -= curl * 0.8F;
        for (int i = 1; i < 4; i++) p("plate_" + i).y -= (Math.max(0, slow(0.08F, i * 0.6F)) * 0.3F + alert * 0.8F) * px;
        p("mount_head").xRot += curl * 1.2F + graze() * 0.4F;
        p("tail_1").yRot += slow(0.1F, 0) * 0.2F;
        String[] n = {"leg_front_right", "leg_front_left", "leg_back_left", "leg_back_right"};
        for (int i = 0; i < 4; i++) p(n[i]).xRot += Mth.sin(walk + (i % 2) * PI) * 0.7F * move + curl;
    }

    private void wisp() {
        float t = age * 0.05F + phase, calm = 1 - Math.min(1, Math.max(act, Math.max(0, snap))), spread = 1 + alert * 0.25F + show * 0.4F * Math.abs(Mth.sin(age * 0.2F)) - hide * 0.45F + Math.max(0, snap) * 0.6F;
        ModelPart c = p("core");
        c.y += slow(0.07F, 0) * 1.2F * px;
        float pulse = 1 + Mth.sin(age * (0.15F + act * 0.9F) + phase) * 0.07F + act * 0.25F;
        c.xScale = c.yScale = c.zScale = pulse;
        // ao mirar, os aneis param e tudo aponta para a frente
        p("ring_1").yRot += t * 1.9F; p("ring_1").xRot += slow(0.03F, 0) * 0.25F * calm;
        p("ring_2").yRot -= t * 1.4F; p("ring_2").zRot += slow(0.04F, 1) * 0.3F * calm;
        p("ring_3").yRot += t * 2.6F;
        for (int i = 1; i < 11; i++) {
            ModelPart s = p("shard_" + i);
            s.z *= spread;
            s.y += slow(0.09F, i * 1.3F) * 0.8F * px;
            s.zRot += Mth.sin(t * 1.3F + i) * 0.5F * calm + act * 0.5F;
            s.xRot += act * 1.45F;
        }
    }

    private void mite() {
        p("body").y += (slow(0.4F, 0) * 0.1F + land * 2 + hide * 1.5F + act * 0.6F) * px;
        p("body").xRot += -act * 0.35F + snap * 0.5F + show * Mth.sin(age * 1.2F) * 0.12F;
        for (int i = 1; i < 5; i++) for (int s = 0; s < 2; s++) paddle("leg_" + (s == 0 ? "right_" : "left_") + i, walk + i * 1.6F + s * PI, s == 0 ? 1 : -1, 0.45F);
        float bite = Math.max(act, Mth.abs(Mth.sin(age * 0.35F)) * 0.3F);
        p("fang_right").yRot += bite * 0.6F; p("fang_left").yRot -= bite * 0.6F;
    }

    private void bird() {
        float w = beat * 2.6F, fly = Math.max(air, show * 0.6F), rest = 1 - fly, glide = Mth.clamp(slow(0.06F, 0) * 2 - 0.6F, 0, 1) * (1 - run);
        float flap = Mth.sin(w) * (1 - glide * 0.85F), dive = e.attack("dive") ? Math.max(0, snap) : 0;
        ModelPart b = p("body");
        b.y += (-Mth.sin(w - 0.3F) * 0.8F * fly * (1 - glide) + land * 3 - rest * Math.abs(Mth.sin(walk * 1.5F)) * 1.6F * move) * px;
        b.xRot += fly * 0.15F + rest * (act * 0.3F + graze() * 0.6F);
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            ModelPart a = p(s == 0 ? "wing_right_1" : "wing_left_1"), c = p(s == 0 ? "wing_right_2" : "wing_left_2");
            a.zRot += side * (fly * flap * 0.95F - rest * 1.42F + dive * 0.2F);
            a.yRot += side * (dive * 0.9F + rest * 0.25F);
            c.zRot += side * (fly * (Mth.sin(w - 0.9F) * 0.6F * (1 - glide)) - rest * 0.1F);
            c.yRot += side * (rest * 1.3F + dive * 0.4F);
        }
        p("neck").xRot += -b.xRot * 0.6F + Mth.sin(walk * 1.5F + 0.4F) * 0.2F * move * rest + graze() * 0.9F;
        p("neck").yRot += snappy(0.022F) * 0.6F * rest + lookY * 0.3F;
        p("neck").zRot += snappy(0.031F) * 0.25F * rest;
        p("tail_1").xRot += fly * Mth.sin(w - 1.4F) * 0.12F - rest * slow(0.3F, 0) * 0.08F + land * 0.8F;
        p("tail_1").yRot -= e.turn.get(pt) * 0.04F;
        for (int s = 0; s < 2; s++) p(s == 0 ? "leg_right" : "leg_left").xRot += fly * 1.1F + rest * Mth.sin(walk * 1.5F) * 0.5F * move;
    }

    /** Viradas secas de passaro: fica, e de repente olha para outro lado. */
    private float snappy(float speed) {
        float t = age * speed + phase, i = Mth.floor(t), f = Mth.clamp((t - i) * 6, 0, 1);
        return Mth.lerp(f, Mth.sin(i * 12.9F), Mth.sin((i + 1) * 12.9F));
    }

    private void squat() {
        float croak = Math.max(show, Mth.clamp(slow(0.05F, 0) * 6 - 5, 0, 1)), up = e.climb.get(pt) * 1.6F, hop = Math.abs(Mth.sin(walk)) * move;
        ModelPart b = p("body");
        b.y += (-hop * 2.2F + act * 1.2F + hide * 2.5F + land * 3 + slow(0.12F, 0) * 0.12F) * px;
        b.xRot += Mth.cos(walk) * 0.12F * move - act * 0.15F + snap * 0.3F - air * Mth.clamp(up, -0.4F, 0.5F);
        scale(p("sac"), 1 + croak * (0.28F + 0.1F * Mth.sin(age * 0.8F)), 1 + croak * 0.7F);
        for (int s = 0; s < 2; s++) {
            String n = s == 0 ? "right" : "left";
            p("leg_back_" + n).xRot += (hop * 0.8F + air * 0.9F + Math.max(0, snap) * 0.8F);
            p("leg_back_" + n + "_lower").xRot += -(hop * 0.9F + air * 1.0F);
            p("leg_front_" + n).xRot += -hop * 0.7F - air * 0.6F + Mth.sin(walk) * 0.2F * move;
        }
    }

    private void crab() {
        ModelPart b = p("body");
        b.y += (Mth.sin(walk * 2) * 0.35F * move + hide * 3 + act - alert * 1.2F + land * 3 + slow(0.09F, 0) * 0.15F) * px;
        b.zRot += Mth.sin(walk) * 0.04F * move;
        for (int i = 1; i < 5; i++) for (int s = 0; s < 2; s++) {
            // anda de lado: as pernas abrem e fecham em vez de ir para a frente
            String n = "leg_" + (s == 0 ? "right_" : "left_") + i;
            int side = s == 0 ? 1 : -1;
            float at = walk + i * 1.7F + s * PI * 0.8F, lift = Math.max(0, Mth.cos(at)) * move;
            p(n).zRot += side * (lift * 0.45F + hide * 0.3F);
            p(n + "_lower").zRot += side * (Mth.sin(at) * 0.35F * move - hide * 0.2F);
            p(n).yRot += side * Mth.cos(at) * 0.08F * move;
        }
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            // a pinca grande acena; a pequena leva comida a boca
            float wave = s == 0 ? Math.max(show, Mth.clamp(slow(0.02F, 0) * 5 - 4, 0, 1)) * (0.7F + 0.4F * Mth.sin(age * 0.25F)) : 0, eat = s == 1 && e.state() == GenCreature.IDLE ? Math.max(0, Mth.sin(age * 0.18F)) * 0.45F : 0;
            p("arm_" + n).zRot += side * (wave * 0.8F + alert * 0.45F + act * 0.5F - eat * 0.4F);
            p("arm_" + n).yRot += side * (act * 0.5F - snap * 0.9F - eat * 0.4F + hide * -0.3F);
            p("claw_" + n).xRot += -wave * 0.6F - alert * 0.4F - snap * 0.3F;
            p("pincer_" + n).xRot += -0.12F - alert * 0.4F - act * 0.6F + Math.max(0, snap) * 0.8F - Math.abs(Mth.sin(age * 0.18F + side)) * 0.08F;
            p("eye_" + n).xRot += snappy(0.02F + s * 0.007F) * 0.25F; p("eye_" + n).zRot += snappy(0.017F) * 0.2F;
            p("eye_" + n).y += hide * 3 * px;
        }
    }

    private void snail() {
        float in = hide;
        p("neck").z += in * 7 * px; p("neck").y += in * px;
        p("neck").xRot += graze() * 0.4F - alert * 0.25F + slow(0.05F, 0) * 0.06F;
        p("neck").yRot += slow(0.028F, 0) * 0.25F + lookY * 0.3F;
        p("body").zScale = 1 + Mth.sin(walk * 0.8F) * 0.06F * move - in * 0.25F;
        p("tail_1").zScale = 1 + Mth.sin(walk * 0.8F - 1.4F) * 0.10F * move - in * 0.6F;
        p("shell").y += in * 2 * px;
        p("shell").zRot += Mth.sin(walk * 0.5F) * 0.05F * move + slow(0.03F, 0) * 0.01F;
        p("shell").xRot += Mth.cos(walk * 0.8F) * 0.04F * move + act * 0.15F - snap * 0.2F;
    }

    // ---------------------------------------------------------------- modelo proprio

    private void tick() {
        mite();
        // a barriga cheia balanca atras do passo e incha quando ele rumina o minerio
        scale(p("belly"), 1 + Math.max(0, slow(0.06F, 0)) * 0.06F + show * 0.12F, 1 + Math.max(0, slow(0.06F, 0.5F)) * 0.08F + show * 0.15F);
        p("belly").yRot += Mth.sin(walk - 0.8F) * 0.08F * move;
        p("head").xRot += lookX * 0.4F - alert * 0.25F + Math.abs(Mth.sin(age * 0.3F)) * 0.08F * (1 - move);
        p("head").yRot += lookY * 0.4F;
    }

    private void jelly() {
        // pulso de 3 segundos: fecha depressa, abre devagar, e cada braco chega depois do anterior
        float t = age * Mth.TWO_PI / 60 + phase, shut = squeeze(t);
        ModelPart b = p("bell");
        scale(b, 1 - shut * 0.13F, 1 + shut * 0.12F);
        b.y -= Mth.sin(t - 0.9F) * 3;
        b.xRot += move * 0.18F;
        for (String n : new String[] {"front", "back", "right", "left"}) p("skirt_" + n).xRot += 0.35F - shut * 0.85F;
        p("core").yScale = 1 + shut * 0.12F;
        for (int i = 1; i < 5; i++) for (int j = 1; j < 4; j++) {
            ModelPart a = p("arm_" + i + "_" + j);
            a.xRot += Mth.sin(t - j * 0.8F - i * 0.35F) * 0.13F * j + act * 0.2F;
            a.zRot += Mth.sin(t * 0.6F - j * 0.9F + i) * 0.07F;
        }
        for (int i = 1; i < 9; i++) for (int j = 1; j < 5; j++) {
            ModelPart a = p("tentacle_" + i + "_" + j);
            float late = t - 0.6F - j * 0.75F;
            a.xRot += (Mth.sin(late) * 0.16F + (j == 1 ? 0.12F - squeeze(late) * 0.25F : 0)) + alert * 0.10F;
            a.zRot += Mth.sin(t * 0.7F - j * 0.8F + i * 1.3F) * 0.08F;
        }
    }

    private static float squeeze(float t) { float s = Mth.sin(t) * 0.5F + 0.5F; return s * s * s; }

    private void mimic() {
        float open = Mth.clamp(act + Math.max(0, snap) * 0.2F + show * 0.3F, 0, 1.15F) * (1 - Mth.clamp(snap - 0.55F, 0, 1)), tremble = act > 0.05F && act < 0.8F ? Mth.sin(age * 3.1F) * 0.02F : 0;
        ModelPart u = p("jaw_upper"), l = p("jaw_lower");
        // fechado, as duas metades encostam e so uma fresta verde respira
        float seam = 0.157F - slow(0.05F, 0) * 0.008F;
        u.xRot += seam - 0.02F - open * 0.72F + tremble;
        l.xRot -= seam - 0.02F - open * 0.50F + tremble;
        p("throat").zScale = 1 + Math.max(0, Mth.sin(age * 0.5F)) * 0.1F * open;
        for (int i = 1; i < 4; i++) p("crystal_" + i).yScale = 1 + Math.max(0, slow(0.08F, i)) * 0.06F + act * 0.25F;
        p("body").yRot += (1 - Math.min(1, act + run)) * Mth.sin(age * 0.004F + phase) * 0.35F;
        p("body").xRot += -act * 0.18F + snap * 0.16F;
        p("body").y += slow(0.03F, 0) * 2;
    }

    private void choir() {
        float w = beat * 0.42F;
        p("body").y += Mth.sin(w - 0.4F) * -2.2F;
        p("body").xRot += Mth.sin(w + 0.4F) * 0.03F;
        p("head").xRot += Mth.sin(w + 1.1F) * 0.05F - show * 0.22F + lookX * 0.2F;
        p("head").yRot += lookY * 0.2F;
        // canta de boca aberta, uma nota por vez
        p("jaw").xRot += show * (0.28F + 0.18F * Math.abs(Mth.sin(age * 0.22F)));
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "wing_right_" : "wing_left_";
            for (int i = 1; i < 4; i++) { p(n + i).zRot += side * Mth.sin(w - (i - 1) * 0.85F) * (0.16F + i * 0.07F); p(n + i).yRot += side * Mth.sin(w - i * 0.85F + 1) * 0.05F; }
            p(s == 0 ? "horn_right" : "horn_left").yRot += side * slow(0.05F, s) * 0.06F;
        }
        for (int i = 1; i < 5; i++) { p("tail_" + i).xRot += Mth.sin(w - 1.2F - i * 0.6F) * 0.085F; p("tail_" + i).yRot -= e.turn.get(pt) * 0.02F; }
        p("fluke").xRot += Mth.sin(w - 4.2F) * 0.22F;
    }

    private void hunter() {
        float feel = slow(0.09F, 0);
        p("body").y += (Mth.sin(walk * 2) * 0.4F * move + act * 1.5F);
        p("body").xRot += -act * 0.25F + snap * 0.2F;
        p("head").yRot += snappy(0.02F) * 0.25F * (1 - act);
        p("head").xRot += -act * 0.35F + snap * 0.3F;
        float open = Math.max(0, act - snap * 0.5F);
        p("jaw").xRot += open * 0.7F + 0.05F + feel * 0.03F;
        p("inner_jaw").z -= Math.max(0, snap) * 7;
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            p("mandible_" + n).yRot += side * (open * 0.5F + 0.08F * feel - Math.max(0, snap) * 0.5F);
            p("antenna_" + n).xRot += slow(0.13F, s * 1.7F) * 0.22F; p("antenna_" + n).yRot += side * slow(0.10F, s + 1) * 0.25F;
            p("arm_" + n).yRot += side * (act * 0.55F - snap * 0.8F); p("arm_" + n).xRot += -act * 0.5F + slow(0.08F, s) * 0.05F;
            p("claw_" + n).yRot += side * (-act * 0.6F + snap * 0.5F);
            p("pincer_" + n).yRot -= side * (0.1F + act * 0.6F - Math.max(0, snap) * 0.6F);
            for (int i = 1; i < 5; i++) paddle("leg_" + n + "_" + i, walk + i * 1.05F + s * PI, side, 0.42F);
        }
        // enrola em S no bote e solta
        for (int i = 1; i < 7; i++) {
            ModelPart q = p("segment_" + i);
            q.yRot += e.body.bend(i, pt) + Mth.sin(walk * 0.9F - i * 0.75F) * 0.13F * move + slow(0.05F, i * 0.6F) * 0.05F + act * 0.35F * Mth.sin(i * 1.4F);
            q.xRot += slow(0.06F, i * 0.5F) * 0.03F;
        }
        for (int s = 0; s < 2; s++) p("tail_fan").xRot += slow(0.08F, 3) * 0.08F;
    }

    private void drake() {
        glider();
        ModelPart t = p("throat");
        float full = act * 0.75F + show * 0.35F + Math.max(0, slow(0.09F, 0)) * 0.06F;
        scale(t, 1 + full, 1 + full * 0.8F);
        p("neck").xRot += -act * 0.35F + snap * 0.6F; p("neck").yRot += lookY * 0.4F;
        p("head").xRot += lookX * 0.4F + act * 0.2F - snap * 0.3F;
        p("jaw").xRot += Math.max(0, snap) * 0.8F + act * 0.12F;
        p("tail_fin").yRot += slow(0.09F, 3) * 0.2F;
        for (String n : new String[] {"front_right", "front_left", "back_right", "back_left"}) p("leg_" + n).xRot += 0.9F + slow(0.1F, n.length()) * 0.1F - Math.max(0, snap) * 0.4F;
    }

    private void petal() {
        float gas = slow(0.045F, 0), touch = Math.max(hide, run);
        p("body").y += gas * 2.5F;
        p("body").yRot += age * 0.006F + phase;
        p("body").zRot += slow(0.03F, 1) * 0.06F;
        for (int i = 1; i < 4; i++) {
            ModelPart g = p("petal_" + i + "_gas");
            // os gomos enchem um depois do outro
            float f = 1 + slow(0.045F, i * 0.5F - 0.8F) * 0.07F - touch * 0.12F;
            g.xScale = g.yScale = g.zScale = f;
            g.xRot -= slow(0.045F, i * 0.5F) * 0.05F - touch * 0.12F;
            p("sepal_" + i).xRot += slow(0.06F, i) * 0.12F;
        }
        for (int i = 1; i < 6; i++) {
            p("root_" + i + "_1").xRot += slow(0.07F, i * 1.1F) * 0.14F + move * 0.35F + touch * 0.6F;
            p("root_" + i + "_1").zRot += slow(0.055F, i * 0.7F) * 0.09F;
            p("root_" + i + "_2").xRot += slow(0.07F, i * 1.1F + 0.9F) * 0.22F + touch * 1.5F;
        }
    }

    private void yak() {
        quadruped();
        float g = graze(), shake = show * Mth.sin(age * 1.5F);
        p("head").xRot += g * 0.75F + act * 0.55F - snap * 0.9F + lookX * 0.3F + run * 0.25F; p("head").y += g * 5;
        p("head").yRot += lookY * 0.5F + slow(0.03F, 0) * 0.12F * (1 - g);
        p("body").zRot += shake * 0.06F;
        // a la de agulhas tilinta em onda, atrasada do corpo
        for (int s = 0; s < 2; s++) {
            String n = s == 0 ? "right" : "left";
            int side = s == 0 ? 1 : -1;
            p("fringe_" + n).zRot += side * (Mth.sin(walk * 2 - 0.9F) * 0.10F * move + slow(0.07F, s) * 0.03F) + show * Mth.sin(age * 1.5F - 1.1F) * 0.22F;
            p("ear_" + n).zRot += side * Mth.clamp(Mth.sin(age * 0.045F + phase + s * 2) * 12 - 11, 0, 1) * Mth.sin(age * 1.4F) * 0.4F;
        }
        p("tail").xRot += slow(0.09F, 0) * 0.08F + run * 0.4F; p("tail").zRot += slow(0.12F, 0) * 0.25F;
    }

    private void dancer() {
        crab();
        // todas dancam no mesmo compasso, por isso o tempo aqui e o do mundo e nao o de cada uma
        float d = (e.level().getGameTime() % 24000 + pt) * 0.16F, on = (1 - move) * (1 - alert) * (1 - act) * (1 - hide);
        p("body").y += Math.abs(Mth.sin(d)) * -0.6F * on;
        p("body").zRot += Mth.sin(d) * 0.07F * on;
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            p("arm_" + n).zRot += side * (0.35F + 0.35F * Mth.sin(d + s * PI)) * on;
            p("claw_" + n).xRot -= (0.3F + 0.35F * Mth.sin(d + s * PI + 0.6F)) * on;
        }
    }

    private void ribbon() {
        for (int i = 1; i < 15; i++) {
            ModelPart q = p("body_" + i);
            // duas ondas que se cruzam: uma de lado, comprida, e outra de cima para baixo, curta
            q.yRot += (i > 1 && i < 10 ? e.body.bend(i - 1, pt) * 0.6F : 0) + Mth.sin(beat * 0.55F - i * 0.52F) * (0.10F + 0.06F * move) + act * 0.42F * (i % 2 == 0 ? 0.4F : 1) * (1 - Math.max(0, snap));
            q.xRot += Mth.sin(beat * 0.31F - i * 0.8F + 1) * 0.07F;
            q.zRot += Mth.sin(beat * 0.2F - i * 0.4F) * 0.05F;
        }
        p("body_1").z -= Math.max(0, snap) * 8;
        p("jaw").xRot += act * 0.6F + show * 0.3F; p("tail_fin").yRot += Mth.sin(beat * 0.55F - 8) * 0.3F;
        p("head").xRot += lookX * 0.3F;
    }

    private void skater() {
        ModelPart b = p("body");
        float lean = Mth.sin(walk) * 0.20F * move;
        b.y += (move * 2.2F + act * 1.5F + slow(0.06F, 0) * 0.3F + land * 3);
        b.zRot += lean - e.turn.get(pt) * 0.03F;
        b.xRot += run * 0.18F;
        p("neck").xRot += run * 0.5F + act * 0.4F - snap * 1.2F + slow(0.05F, 0) * 0.04F; p("neck").zRot -= lean * 0.7F;
        p("head").xRot += -run * 0.45F + lookX * 0.4F + graze() * 0.8F; p("head").yRot += snappy(0.02F) * 0.5F * (1 - move) + lookY * 0.3F;
        p("tail").xRot += slow(0.08F, 0) * 0.08F - run * 0.2F - land * 0.4F;
        for (int s = 0; s < 2; s++) for (int i = 1; i < 4; i++) {
            // empurra com um lado enquanto o outro desliza parado
            int side = s == 0 ? 1 : -1;
            String n = "leg_" + (s == 0 ? "right_" : "left_") + i;
            float at = walk + s * PI - i * 0.35F, push = Math.max(0, Mth.sin(at)) * move, lift = Math.max(0, Mth.sin(at - 1.6F)) * move;
            p(n).yRot += side * (push * 0.55F - 0.12F * move);
            p(n).zRot += side * (lift * 0.22F - push * 0.16F + act * 0.12F);
            p(n + "_lower").zRot += side * (push * 0.32F - lift * 0.10F);
            p(n + "_blade").zRot -= side * push * 0.2F;
        }
    }

    private void tumbler() {
        // rola de face em face: acelera ao cair e para um instante de pe em cada pata
        float turns = walk / (Mth.PI / 2), i = Mth.floor(turns), f = turns - i, eased = f * f * (3 - 2 * f);
        ModelPart b = p("body");
        b.xRot = (i + Mth.lerp(move, 0, eased)) * Mth.HALF_PI + act * 0.3F;
        b.y -= Mth.sin(f * PI) * 2.2F * move - land * 2;
        String[] six = {"front", "back", "right", "left", "up", "down"};
        for (int n = 0; n < 6; n++) {
            float breath = slow(0.08F, n * 1.05F), squash = n > 3 || n < 2 ? Math.max(0, land) * 0.3F : 0;
            p("leg_" + six[n]).yScale = 1 + breath * 0.07F - squash - hide * 0.6F + show * 0.25F * Mth.sin(age * 0.5F + n);
            p("foot_" + six[n]).yRot += slow(0.05F, n) * 0.25F;
        }
    }

    private void barnacle() {
        // as linguas saem em leque, varrem o vacuo e recolhem no susto
        for (int i = 1; i < 6; i++) {
            float out = Mth.clamp(0.8F + slow(0.05F, i * 0.5F) * 0.25F - hide * 1.1F - alert * 0.5F + act * 0.4F, 0, 1.2F);
            ModelPart a = p("tongue_" + i + "_2"), c = p("tongue_" + i + "_3");
            a.xRot += (1 - out) * 0.35F + slow(0.07F, i * 1.25F) * 0.14F - snap * 0.4F;
            c.xRot += (1 - out) * 0.7F + slow(0.07F, i * 1.25F + 0.8F) * 0.22F;
            a.yScale = c.yScale = 0.25F + 0.75F * Math.min(1, out);
        }
        scale(p("body"), 1 + slow(0.05F, 0) * 0.015F, 1 - slow(0.05F, 0) * 0.02F);
    }

    private void lode() {
        float w = age * Mth.TWO_PI / 400 * 2 + phase;
        p("body").y += Mth.sin(w) * 4;
        p("body").xRot += Mth.sin(w - 0.6F) * 0.035F; p("body").zRot += slow(0.012F, 0) * 0.04F;
        p("head").xRot += Mth.sin(w + 0.7F) * 0.05F; p("head").yRot += lookY * 0.15F + e.turn.get(pt) * 0.02F;
        p("jaw").xRot += 0.03F + show * 0.25F;
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            p("fin_" + n + "_1").zRot += side * Mth.sin(w * 1.5F - 0.4F) * 0.20F; p("fin_" + n + "_1").yRot += side * Mth.cos(w * 1.5F) * 0.08F;
            p("fin_" + n + "_2").zRot += side * Mth.sin(w * 1.5F - 1.3F) * 0.24F;
            p("fluke_" + n).zRot += side * Mth.sin(w * 1.5F - 3.4F) * 0.12F;
        }
        for (int i = 1; i < 4; i++) { p("tail_" + i).xRot += Mth.sin(w * 1.5F - 0.9F - i * 0.7F) * (0.05F + i * 0.03F); p("tail_" + i).yRot -= e.turn.get(pt) * 0.03F; }
        p("fluke").xRot += Mth.sin(w * 1.5F - 3.6F) * 0.2F;
    }

    // ---------------------------------------------------------------- cabecas

    private void head() {
        ModelPart m = p("mount_head"), h = p("head/head");
        if (h == NONE) return;
        boolean bell = k.body().equals("floater") || k.body().equals("sessile") || k.body().equals("tripod");
        if (!bell) { m.xRot += lookX * 0.55F - snap * 0.25F; h.yRot += lookY * 0.45F; h.zRot += k.hunts() ? 0 : snappy(0.012F) * 0.12F; }
        float open = Math.max(0, act * 0.75F - snap * 0.4F) + show * 0.35F * Math.abs(Mth.sin(age * 0.35F)), chew = graze() > 0.6F ? Math.max(0, Mth.sin(age * 0.6F)) * 0.18F : 0;
        p("head/jaw").xRot += open * 0.7F + chew + (k.head().equals("lure_lamp") ? slow(0.06F, 0) * 0.04F : 0);
        for (int s = 0; s < 2; s++) {
            int side = s == 0 ? 1 : -1;
            String n = s == 0 ? "right" : "left";
            float flick = Mth.clamp(Mth.sin(age * 0.041F + phase + s * 2.3F) * 14 - 13, 0, 1) * Mth.sin(age * 1.5F);
            if (k.head().equals("trunk_face")) p("head/ear_" + n).yRot += side * (-slow(0.10F, s * 0.4F) * 0.22F - alert * 0.7F);
            else { p("head/ear_" + n).zRot += side * (flick * 0.4F - run * 0.5F + alert * 0.25F); p("head/ear_" + n).yRot += side * flick * 0.3F; }
            // a boca de quatro partes respira fechada e abre inteira no bote
            float jaw = 0.05F + Math.max(0, slow(0.09F, 0)) * 0.05F + open * 0.8F;
            p("head/jaw_up_" + n).xRot -= jaw; p("head/jaw_up_" + n).yRot -= -side * jaw * 0.6F;
            p("head/jaw_low_" + n).xRot += jaw; p("head/jaw_low_" + n).yRot -= -side * jaw * 0.6F;
            p("head/barb_" + n).xRot += slow(0.12F, s) * 0.2F + move * 0.3F; p("head/barb_" + n).zRot += side * 0.15F;
            for (int i = 1; i < 4; i++) {
                // cada olho pisca sozinho
                float blink = Mth.clamp(Mth.sin(age * 0.05F + phase + i * 1.9F + s * 2.7F) * 20 - 19, 0, 1);
                ModelPart eye = p("head/eye_" + n + "_" + i);
                eye.yScale = 1 - blink * 0.85F;
                eye.zRot += slow(0.03F, i) * 0.1F;
            }
        }
        float curl = act * 0.5F - snap * 0.6F + graze() * 0.3F;
        for (int i = 1; i < 5; i++) { p("head/trunk_" + i).xRot += slow(0.07F, i * 0.6F) * 0.10F - show * 0.55F + curl * (i > 1 ? -0.5F : 0.3F); p("head/trunk_" + i).yRot += slow(0.05F, i * 0.7F) * 0.09F; }
        for (int i = 1; i < 4; i++) { p("head/lure_" + i).xRot += slow(0.08F, i * 0.8F) * 0.12F - act * 0.3F + move * 0.08F; p("head/lure_" + i).zRot += slow(0.06F, i) * 0.10F; }
        for (int i = 1; i < 6; i++) p("head/petal_" + i).xRot += slow(0.06F, i * 0.4F) * 0.06F + open * 1.1F + act * 0.4F - Math.max(0, snap) * 0.7F - hide * 0.35F;
        p("head/crest").xRot += -alert * 0.5F - show * 0.4F + run * 0.3F;
        p("head/halo").zRot += age * 0.04F;
        p("head/halo").z -= act * 2 * px;
    }

    // ---------------------------------------------------------------- dorsos

    private void back() {
        if (k.back().equals("plain")) return;
        for (Map.Entry<String, ModelPart> x : parts.entrySet()) {
            int cut = x.getKey().indexOf('/');
            if (cut < 0 || !x.getKey().startsWith("mount_")) continue;
            String n = x.getKey().substring(cut + 1);
            ModelPart q = x.getValue();
            int i = Character.isDigit(n.charAt(n.length() - 1)) ? n.charAt(n.length() - 1) - '0' : 0;
            switch (k.back()) {
                case "sail" -> {
                    // fecha para dormir e correr, abre para se mostrar
                    if (i > 0) { float shut = Mth.clamp(0.35F + run * 0.5F + hide - alert - show, 0, 1); q.xRot = Mth.lerp(shut * 0.75F, q.xRot, -1.35F) + slow(0.06F, i * 0.5F) * 0.04F; }
                }
                case "spine_row" -> q.xRot += Mth.clamp(alert + act, 0, 1) * 0.42F - run * 0.25F + slow(0.08F, i * 0.7F) * 0.04F;
                case "crystal_growth" -> { q.xScale = q.zScale = 1 + slow(0.05F, i) * 0.02F; }
                case "light_sacs" -> { if (i > 0) { float s = 1 + Math.max(0, Mth.sin(age * 0.12F + phase - i * 1.1F)) * (0.14F + show * 0.25F); q.xScale = q.yScale = q.zScale = s; } }
                case "back_garden" -> { if (i > 0) { q.zRot += slow(0.05F, i) * 0.07F + Mth.sin(walk) * 0.04F * move; q.xRot += slow(0.043F, i) * 0.05F - move * 0.05F; } }
                case "fin_pair" -> q.xRot += slow(0.09F, 0) * 0.14F - run * 0.35F;
                case "club_tail" -> { if (n.equals("club")) q.zRot += slow(0.09F, 1) * 0.08F + Math.max(0, snap) * 0.9F * (e.attack("tail_sweep") ? 1 : 0); }
                case "long_antennae" -> {
                    float side = n.contains("right") ? 1 : -1;
                    q.xRot += slow(0.10F, i * 0.9F + side * 0.7F) * 0.16F + move * 0.12F - alert * 0.2F;
                    q.zRot += side * slow(0.07F, i + side) * 0.12F;
                }
                case "veil" -> { q.xRot += slow(0.09F, i * 0.9F + (n.endsWith("b") ? 1.1F : 0)) * 0.20F - Mth.clamp(e.pace.get(pt) * 2.5F, 0, 0.7F); q.zRot += slow(0.07F, i) * 0.08F; }
                case "pebble_ring" -> {
                    if (n.equals("orbit")) q.yRot += age * 0.03F * (1 + alert * 2) + phase;
                    else if (n.startsWith("stone")) { q.y += slow(0.06F, i * 1.4F) * 1.2F * px; q.xRot += age * 0.03F + i; }
                }
                case "egg_pouch" -> { if (n.startsWith("baby")) { q.y += Mth.clamp(slow(0.04F, i * 1.7F) * 3 - 0.8F + alert * 3 + run * 3, 0, 3) * px; q.yRot += snappy(0.02F + i * 0.003F) * 0.9F; } }
                default -> {}
            }
        }
    }
}
