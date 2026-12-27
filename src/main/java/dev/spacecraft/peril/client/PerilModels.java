package dev.spacecraft.peril.client;

import dev.spacecraft.creature.client.CreatureModel;
import dev.spacecraft.peril.Castaway;
import dev.spacecraft.peril.HullRipper;
import dev.spacecraft.peril.Raider;
import dev.spacecraft.peril.RaiderSkiff;
import dev.spacecraft.peril.StarEater;
import dev.spacecraft.peril.WreckStowaway;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** O movimento de cada um. A forma vem das classes geradas pela arte. */
final class PerilModels {
    private static float sin(float a) { return Mth.sin(a); }
    private static float c01(float v) { return Mth.clamp(v, 0, 1); }

    static final class Ripper extends CreatureModel<HullRipper> {
        private final ModelPart body = bone("body"), head = bone("head"), brow = bone("brow"), outer = bone("teeth_out"), inner = bone("teeth_in"), sailR = bone("sail_right"), sailL = bone("sail_left"), anchor = bone("anchor");
        private final ModelPart[] tail = bones("tail_", 1, 4), plate = bones("plate_", 1, 4);
        private final ModelPart[][] arm = {arm("front_right"), arm("front_left"), arm("back_right"), arm("back_left")};
        Ripper(ModelPart r) { super(r, RenderType::entityCutoutNoCull); }
        private ModelPart[] arm(String n) { return new ModelPart[] {bone("arm_" + n), bone("arm_" + n + "_fore"), bone("arm_" + n + "_fore_pick"), bone("arm_" + n + "_fore_pick_tip")}; }

        @Override protected void pose(HullRipper e, float age, float yaw, float pitch) {
            float open = e.sails.get(pt), g = e.grip.get(pt), work = c01(e.grind.get(pt)), spin = Mth.lerp(pt, e.spinO, e.spin), t = age * 0.07F + e.getId();
            boolean wild = e.state() == HullRipper.FLUNG || e.deathTime > 0;
            outer.zRot += spin * 0.7F;
            inner.zRot -= spin * 1.1F;
            head.xRot += 0.25F * g + work * sin(age * 0.9F) * 0.06F;
            brow.xRot -= work * 0.25F + 0.05F * sin(t * 1.3F);
            body.y += sin(t) * 0.8F * (1 - c01(g)) + g * 2.5F + work * c01(g) * sin(age * 1.7F) * 0.5F;
            for (int i = 0; i < 4; i++) plate[i].xRot += (0.05F + 0.09F * work) * sin(t * 1.2F - i * 0.7F);
            // velas abrem na luz e fecham feito leque para nao rasgar no salto
            for (int s = -1; s <= 1; s += 2) {
                ModelPart v = s < 0 ? sailR : sailL;
                v.yRot += s * (0.75F - open * 0.95F);
                v.zRot += s * (0.25F - open * 0.05F + sin(t * 0.8F + (s < 0 ? 0.4F : 0)) * 0.09F * open);
                v.xRot += sin(t * 0.6F) * 0.05F;
            }
            for (int i = 0; i < 4; i++) {
                int s = i % 2 == 0 ? -1 : 1;
                float o = i * 1.7F, crawl = c01(g) * Math.max(0, sin(age * 0.11F + o)) * 0.25F, flail = wild ? sin(age * 0.8F + o * 2) * 0.7F : 0;
                // g negativo: garras armadas para a frente; positivo: cravadas
                arm[i][0].zRot += s * (sin(t + o) * 0.07F * (1 - c01(g)) - crawl - Math.max(0, -g) * 0.55F) + flail;
                arm[i][0].yRot += s * (i < 2 ? -1 : 1) * Math.max(0, -g) * 0.35F;
                arm[i][1].zRot += s * (sin(t * 0.9F + o) * 0.10F * (1 - c01(g)) - Math.max(0, -g) * 0.7F + c01(g) * 0.12F) + flail * 0.6F;
                arm[i][2].zRot += s * (c01(g) * 0.15F - Math.max(0, -g) * 0.4F);
            }
            for (int i = 0; i < 4; i++) {
                tail[i].xRot += sin(t * 1.1F - i * 0.8F) * 0.14F + Math.max(0, g) * -0.10F;
                tail[i].yRot += sin(t * 0.8F - i * 0.7F) * 0.16F + e.turn.get(pt) * -0.03F;
            }
            anchor.zRot += t * 0.2F;
        }
    }

    static final class Eater extends CreatureModel<StarEater> {
        private final ModelPart body = bone("body"), head = bone("head"), snout = bone("snout"), jaw = bone("jaw"), wingR = bone("wing_right"), wingL = bone("wing_left"), tipR = bone("wing_right_tip"), tipL = bone("wing_left_tip"),
                flukeR = bone("fluke_right"), flukeL = bone("fluke_left"), lamp = bone("lamp"), mast = bone("wreck_mast"), furnace = bone("furnace");
        private final ModelPart[] seg = bones("segment_", 1, 4);
        Eater(ModelPart r) { super(r, RenderType::entityCutoutNoCull); }

        @Override protected void pose(StarEater e, float age, float yaw, float pitch) {
            float w = Mth.lerp(pt, e.strokeO, e.stroke), j = e.jaw.get(pt), dead = c01((e.deathTime + (e.deathTime > 0 ? pt : 0)) / 60);
            float turn = Mth.clamp(e.turn.get(pt) * 0.10F, -0.35F, 0.35F), amp = 1 - dead;
            jaw.xRot += -0.36F + j * 0.72F + dead * 0.4F + sin(w * 0.5F) * 0.02F;
            snout.xRot += -j * 0.14F;
            head.xRot += -0.06F - j * 0.22F + sin(w + 0.6F) * 0.05F * amp;
            head.yRot += turn;
            body.y += sin(w) * 2.4F * amp;
            body.xRot += sin(w + 0.5F) * 0.04F * amp;
            // o corpo inteiro ondula, da nuca a cauda, cada parte um pouco depois da outra
            for (int i = 0; i < 4; i++) {
                seg[i].xRot += sin(w - 0.7F - i * 0.75F) * (0.09F + 0.045F * i) * amp + dead * 0.12F;
                seg[i].yRot += -turn * (0.8F + i * 0.3F);
            }
            float up = sin(w), late = sin(w - 1.1F);
            wingR.zRot += (up * 0.34F + 0.06F) * amp + dead * 0.8F; wingL.zRot -= (up * 0.34F + 0.06F) * amp + dead * 0.8F;
            wingR.xRot += Mth.cos(w) * 0.12F; wingL.xRot += Mth.cos(w) * 0.12F;
            tipR.zRot += late * 0.42F * amp; tipL.zRot -= late * 0.42F * amp;
            flukeR.xRot += sin(w - 3.6F) * 0.25F; flukeL.xRot += sin(w - 3.6F) * 0.25F;
            flukeR.zRot += sin(w - 3.9F) * 0.2F; flukeL.zRot -= sin(w - 3.9F) * 0.2F;
            mast.xRot += sin(w * 1.3F) * 0.05F;
            // a luz de socorro da nave que ele comeu: tres curtas, tres longas, tres curtas
            lamp.visible = e.deathTime == 0 && sos((int) (age / 3));
            furnace.visible = j > 0.08F || dead > 0;
        }

        private static final String SOS = "1010100011101110111000101010000000000";
        private static boolean sos(int i) { return SOS.charAt(Math.floorMod(i, SOS.length())) == '1'; }
    }

    static final class Stowaway extends CreatureModel<WreckStowaway> {
        private final ModelPart body = bone("body"), hip = bone("hip"), neck = bone("neck"), head = bone("head"), armR = bone("arm_right"), armL = bone("arm_left"), foreR = bone("arm_right_fore"), foreL = bone("arm_left_fore"),
                bladeR = bone("arm_right_fore_blade"), bladeL = bone("arm_left_fore_blade"), handR = bone("hand_right"), handL = bone("hand_left"), legR = bone("leg_right"), legL = bone("leg_left"), lowR = bone("leg_right_lower"), lowL = bone("leg_left_lower");
        private final ModelPart[] petal = new ModelPart[5], frill = bones("frill_", 1, 6), back = bones("back_", 1, 3);
        Stowaway(ModelPart r) { super(r, RenderType::entityCutoutNoCull); for (int i = 0; i < 5; i++) petal[i] = bone("petal_" + (i + 1) + "_b"); }

        @Override protected void pose(WreckStowaway e, float age, float yaw, float pitch) {
            float u = Mth.clamp(e.unfold.get(pt), -0.1F, 1.15F), b = Mth.clamp(e.bloom.get(pt), 0, 1.25F), hit = e.strike.get(pt), f = 1 - u, t = age * 0.08F + e.getId();
            float go = Mth.clamp(e.crawl.get(pt) * 5, 0, 1.2F), step = age * (0.28F + go * 0.35F);
            boolean still = e.state() == WreckStowaway.FROZEN;
            float live = still ? 0 : 1;
            body.y += f * 7 + sin(t) * 0.5F * live;
            body.xRot += f * 1.0F + go * 0.45F * (1 - b * 0.3F) - hit * 0.3F;
            hip.xRot -= f * 0.9F;
            neck.xRot += f * 1.1F - go * 0.35F + sin(t * 0.7F) * 0.06F * live;
            head.xRot += pitch * 0.6F - f * 0.3F - go * 0.2F;
            head.yRot += yaw * 0.6F + sin(t * 0.45F) * 0.25F * live * (1 - b);
            // tremor de quem esta preso pela luz
            float shake = still ? sin(age * 2.9F) * 0.05F : 0;
            head.zRot += shake; body.zRot += shake * 0.4F;
            for (int i = 0; i < 5; i++) petal[i].xRot += -0.23F + Mth.clamp(b, 0, 1.2F) * 0.95F + sin(t * 1.6F + i) * 0.03F * live + hit * 0.25F;
            for (int i = 0; i < 6; i++) {
                float side = i - 2.5F;
                // dobrado: as seis varetas deitam juntas nas costas
                frill[i].zRot *= c01(b);
                frill[i].zRot += side * 0.03F;
                bone("frill_" + (i + 1) + "_s").xRot += -(1 - c01(b)) * 2.55F + sin(age * 0.9F + i) * 0.05F * b * live;
            }
            for (int i = 0; i < 3; i++) back[i].xRot += b * 0.12F;
            float a = sin(step) * 0.5F * go * live, a2 = sin(step + Mth.PI) * 0.5F * go * live;
            armR.xRot += a - hit * 1.3F - f * 0.6F; armL.xRot += a2 - hit * 1.3F - f * 0.6F;
            armR.zRot += b * 0.35F - f * -0.3F; armL.zRot -= b * 0.35F - f * -0.3F;
            foreR.xRot += -f * 1.1F + hit * 0.9F - a * 0.4F; foreL.xRot += -f * 1.1F + hit * 0.9F - a2 * 0.4F;
            bladeR.xRot += f * 1.4F - hit * 0.9F - b * 0.35F; bladeL.xRot += f * 1.4F - hit * 0.9F - b * 0.35F;
            handR.xRot += sin(t * 2.3F) * 0.18F * live; handL.xRot += sin(t * 2.3F + 1.4F) * 0.18F * live;
            legR.xRot += a2 * 0.8F - f * 0.5F; legL.xRot += a * 0.8F - f * 0.5F;
            lowR.xRot += Math.max(0, -a2) * 0.7F + f * 0.4F; lowL.xRot += Math.max(0, -a) * 0.7F + f * 0.4F;
        }
    }

    /** Gente flutuando: pernas soltas atras do corpo, bracos que compensam. */
    private static void drift(ModelPart rl, ModelPart ll, ModelPart ra, ModelPart la, float t, float lean) {
        rl.xRot += 0.22F + lean * 0.9F + sin(t) * 0.10F; ll.xRot += 0.06F + lean * 0.7F + sin(t + 2) * 0.12F;
        rl.zRot += 0.07F; ll.zRot -= 0.07F;
        ra.zRot += 0.22F + sin(t * 0.8F) * 0.06F; la.zRot -= 0.22F + sin(t * 0.8F + 1) * 0.06F;
        ra.xRot += lean * 0.3F; la.xRot += lean * 0.3F;
    }

    static final class Pirate extends CreatureModel<Raider> {
        private final ModelPart head = bone("head"), body = bone("body"), ra = bone("right_arm"), la = bone("left_arm"), rl = bone("right_leg"), ll = bone("left_leg"), coat = bone("coat"), coat2 = bone("coat_lower"), antenna = bone("antenna");
        private final ModelPart[] claw = {bone("clamp_1_j"), bone("clamp_2_j"), bone("clamp_3_j")};
        Pirate(ModelPart r) { super(r, RenderType::entityCutoutNoCull); }
        @Override protected void pose(Raider e, float age, float yaw, float pitch) {
            float t = age * 0.07F + e.getId(), aim = c01(e.aiming.get(pt)), hit = e.swing.get(pt), lean = Mth.clamp(e.lean.get(pt), -0.5F, 0.6F);
            pitch = e.pitch(pt) * Mth.DEG_TO_RAD;
            head.xRot += pitch * 0.8F; head.yRot += yaw;
            float f = e.floating() ? 1 : 0.2F;
            drift(rl, ll, ra, la, t, lean * f + 0.1F * f);
            root.y += sin(t * 0.9F) * 0.7F * f;
            // mira com os dois bracos
            ra.xRot += aim * (-1.45F + pitch) - ra.xRot * 0; ra.yRot += aim * -0.12F; ra.zRot *= 1 - aim * 0.8F;
            la.xRot += aim * (-1.30F + pitch); la.yRot += aim * 0.55F; la.zRot *= 1 - aim * 0.8F;
            ra.xRot -= hit * 1.4F; body.yRot += hit * -0.3F;
            antenna.xRot += sin(t * 2.2F) * 0.08F - lean * 0.3F;
            coat.xRot += lean * 1.0F * f + 0.10F + sin(t * 1.1F) * 0.05F; coat2.xRot += lean * 0.7F * f + sin(t * 1.1F - 0.8F) * 0.09F;
            for (ModelPart c : claw) c.xRot += 0.18F + sin(t * 1.7F) * 0.10F - hit * 0.5F - aim * 0.3F;
        }
    }

    static final class Lost extends CreatureModel<Castaway> {
        private final ModelPart head = bone("head"), ra = bone("right_arm"), la = bone("left_arm"), rl = bone("right_leg"), ll = bone("left_leg");
        Lost(ModelPart r) { super(r, RenderType::entityCutoutNoCull); }
        @Override protected void pose(Castaway e, float age, float yaw, float pitch) {
            float t = age * 0.06F + e.getId(), w = c01(e.wave.get(pt));
            head.xRot += e.pitch(pt) * Mth.DEG_TO_RAD * 0.8F + (1 - w) * 0.3F; head.yRot += yaw;
            drift(rl, ll, ra, la, t, 0.12F);
            la.xRot -= 0.3F;
            ra.zRot += w * (2.3F + sin(age * 0.28F) * 0.32F);
        }
    }

    static final class Skiff extends CreatureModel<RaiderSkiff> {
        private final ModelPart barrel = bone("barrel"), cannon = bone("cannon"), flag = bone("flag"), wing = bone("wing_right"), tip = bone("wing_tip"), left = bone("pylon_left"), right = bone("pylon_right"), crate = bone("crate"), lampA = bone("lamp_1"), lampB = bone("lamp_2");
        private final ModelPart[] tail = bones("tail_", 1, 3), claw = {bone("claw_1_a"), bone("claw_2_a"), bone("claw_3_a")}, claw2 = {bone("claw_1_b"), bone("claw_2_b"), bone("claw_3_b")};
        Skiff(ModelPart r) { super(r, RenderType::entityCutoutNoCull); }
        @Override protected void pose(RaiderSkiff e, float age, float yaw, float pitch) {
            float th = c01(e.thrust.get(pt)), t = age * 0.08F, turn = Mth.clamp(e.turn.get(pt) * 0.08F, -0.4F, 0.4F), back = e.recoil.get(pt), c = c01(e.claw.get(pt));
            // cada motor treme num ritmo: nada aqui foi feito para voar junto
            left.zRot += sin(age * 1.9F) * 0.012F * th; left.y += sin(age * 1.3F) * 0.18F * th;
            right.zRot += sin(age * 2.7F + 1) * 0.022F * th; right.y += sin(age * 2.3F) * 0.25F * th;
            wing.zRot += sin(t) * 0.03F + turn * 0.4F; tip.zRot += turn * 0.8F;
            for (int i = 0; i < 3; i++) { tail[i].xRot += -0.12F * th + sin(t * 1.4F + i) * 0.03F; tail[i].zRot += turn * 0.8F; }
            barrel.z -= back * 5; cannon.xRot += 0.04F * sin(t);
            flag.yRot += sin(age * 0.35F) * 0.22F * (0.4F + th); flag.zRot += sin(age * 0.22F) * 0.05F;
            crate.y += sin(age * 1.7F) * 0.10F * th;
            for (int i = 0; i < 3; i++) { claw[i].xRot += c * 0.5F; claw2[i].xRot += c * 0.7F; }
            lampA.visible = (int) (age / 9) % 3 == 0; lampB.visible = (int) (age / 9) % 3 == 1;
        }
    }
}
