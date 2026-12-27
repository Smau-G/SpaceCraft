package dev.spacecraft.hangar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.hangar.Arm;
import dev.spacecraft.hangar.Hull;
import dev.spacecraft.hangar.HangarNet;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.hangar.Parts;
import dev.spacecraft.hangar.ShipArms;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Tudo o que sai das armas: balas, feixes, raios, misseis, iscas e clarao. O servidor so diz quem atirou e onde pegou. */
final class ShotFx {
    /** O que cada nave fez ha pouco: recuo dos canos, trilho vazio e mira da torre. */
    static final class Recent { long gun = -10000, pod = -100000, aimed = -10000; int podWait; float yaw, pitch, swing; }
    private static final Map<ShipEntity, Recent> RECENT = new WeakHashMap<>();
    static Recent recent(ShipEntity s) { return RECENT.computeIfAbsent(s, k -> new Recent()); }
    @Nullable static Recent seen(ShipEntity s) { return RECENT.get(s); }

    private record Fx(byte kind, @Nullable ShipEntity ship, List<Vector3f> mouths, Vec3 from, Vec3 to, int color, long born, long life, boolean hit, long seed) {
        Vec3 mouth(int i, float part) { return ship == null || mouths.isEmpty() ? from : ship.getPosition(part).add(new Vec3(ship.rot().transform(new Vector3f(mouths.get(i))))); }
        /** Tamanho da explosao, guardado na cor. */
        int big() { return color; }
        int count() { return ship == null || mouths.isEmpty() ? 1 : mouths.size(); }
    }
    private static final List<Fx> ALL = new ArrayList<>();
    private static final double BULLET = 0.42;

    private static final class Rocket {
        final Arm arm; Vec3 old, pos, vel; long at; int target, roll;
        Rocket(Arm a, Vec3 p, Vec3 v) { arm = a; old = p.subtract(v); pos = p; vel = v; }
    }
    static final Map<Integer, Rocket> ROCKETS = new HashMap<>();
    private static final class Flare { Vec3 pos, vel; int age; Flare(Vec3 p, Vec3 v) { pos = p; vel = v; } }
    private static final List<Flare> FLARES = new ArrayList<>();

    /** Misseis vindo para esta nave. */
    static List<Vec3> coming(ShipEntity s) { List<Vec3> o = new ArrayList<>(); for (Rocket r : ROCKETS.values()) if (r.target == s.getId()) o.add(r.pos); return o; }

    static void quake(double k) { FlightClient f = FlightClient.get(); if (f != null) f.shake = Math.min(5, f.shake + k); }

    /** Bocas das armas montadas, em blocos, a partir do chao da nave e nos eixos dela. */
    private static List<Vector3f> mouths(ShipEntity s, String slot) {
        List<Vector3f> o = new ArrayList<>();
        String ship = s.shipId();
        CompoundTag parts = s.parts();
        Arm a = Arm.on(ship, parts, slot);
        ShipMesh body = ShipMesh.of(ship);
        boolean beak = ship.equals("uirapuru") && Parts.chosen(ship, HangarShip.slot(ship, slot), parts).equals("none");
        if (a != null && !beak && body.meta != null && body.meta.has("mounts") && body.meta.getAsJsonObject("mounts").has(slot)) {
            JsonArray m = ShipMesh.of("arm_" + a.id()).meta.getAsJsonArray("mouth");
            List<String> gone = Pieces.torn(ship, parts);
            for (JsonElement e : body.meta.getAsJsonObject("mounts").getAsJsonArray(slot)) for (int side = 1; side >= -1; side -= 2) {
                JsonArray j = e.getAsJsonArray();
                String bone = j.get(3).getAsString();
                if (gone.contains(side < 0 ? bone.replace("_r", "_l") : bone)) continue;
                o.add(new Vector3f(side * j.get(0).getAsFloat() + m.get(0).getAsFloat(), j.get(1).getAsFloat() + m.get(1).getAsFloat(), j.get(2).getAsFloat() + m.get(2).getAsFloat()).div(16));
            }
        }
        if (o.isEmpty()) {
            float x = Math.min(1.6F, s.spec().json().get("width").getAsFloat() * 0.2F), y = (float) s.spec().pivot() - 0.2F, z = (float) -Hull.length(s) / 2 + 1;
            o.add(new Vector3f(x, y, z));
            o.add(new Vector3f(-x, y, z));
        }
        return o;
    }

    // ---------------------------------------------------------------- avisos do servidor

    static void shot(HangarNet.Shot m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ShipEntity s = mc.level.getEntity(m.ship()) instanceof ShipEntity n ? n : null;
        long now = Util.getMillis();
        boolean mine = s != null && mc.player != null && mc.player.getVehicle() == s;
        int color = 0xFFB43C;
        if (s != null) { Livery l = Livery.of(s.shipId(), s.parts()); if (l.light() != null) color = l.light().ramp[2]; }
        byte w = m.weapon();
        if (w == ShipArms.TURRET && s != null) {
            Recent r = recent(s);
            Vector3f mouth = m.from().toVector3f();
            Vector3f d = new Quaternionf(s.rot()).conjugate().transform(m.to().subtract(s.position().add(new Vec3(s.rot().transform(new Vector3f(mouth))))).toVector3f());
            r.aimed = now;
            r.yaw = (float) Math.toDegrees(Math.atan2(-d.x, -d.z));
            r.pitch = (float) Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
            ALL.add(new Fx((byte) Arm.CANNON.ordinal(), s, List.of(mouth), m.to(), m.to(), color, now, 500, true, now));
            return;
        }
        if (w == ShipArms.HOP) { ALL.add(new Fx((byte) Arm.TESLA.ordinal(), null, List.of(), m.from(), m.to(), 0x9FD0FF, now, 260, true, now * 31 + ALL.size())); return; }
        if (s == null) return;
        if (w == ShipArms.FLARE) {
            for (int i = -3; i <= 3; i++) if (i != 0) {
                Vec3 p = Hull.world(s, new Vec3(i * 0.3, -0.6, Hull.length(s) * 0.35)), v = Hull.world(s, new Vec3(i * 0.3 + i * 0.32, -1.1, Hull.length(s) * 0.35 + 0.7)).subtract(p);
                FLARES.add(new Flare(p, v.add(s.getDeltaMovement().scale(0.5))));
            }
            return;
        }
        if (w == ShipArms.ROLL) { if (!mine) Combat.spin(s, m.from().x > 0 ? 1 : -1); return; }
        if (w == ShipArms.CHARGE) { ALL.add(new Fx(w, s, mouths(s, "gun"), m.to(), m.to(), 0x8FE8FF, now, 700, false, now)); return; }
        Arm a = Arm.values()[w];
        if (a.guided()) { Recent r = recent(s); r.pod = now; r.podWait = a.every * 50; if (mine) quake(0.5); return; }
        recent(s).gun = now;
        long life = switch (a) { case LASER -> 130; case RAIL -> 650; case TESLA -> 260; default -> 900; };
        ALL.add(new Fx(w, s, mouths(s, "gun"), m.to(), m.to(), a == Arm.TESLA ? 0x9FD0FF : a == Arm.RAIL ? 0x8FE8FF : color, now, life, m.hit(), now));
        if (mine) { quake(switch (a) { case RAIL -> 3; case TESLA -> 0.8; case LASER -> 0.06; default -> 0.22; }); if (m.hit()) Combat.marker(); }
        if (a == Arm.RAIL) for (int i = 0; i < 24; i++) spark(ParticleTypes.ELECTRIC_SPARK, m.to(), 0.9);
        if (a == Arm.LASER) { spark(ParticleTypes.LAVA, m.to(), 0.1); spark(ParticleTypes.SMOKE, m.to(), 0.08); }
    }

    private static void spark(ParticleOptions p, Vec3 at, double v) {
        var r = Minecraft.getInstance().level.random;
        Minecraft.getInstance().level.addParticle(p, true, at.x, at.y, at.z, r.nextGaussian() * v, r.nextGaussian() * v, r.nextGaussian() * v);
    }

    /** Explosao solta, para nave que se desfaz. */
    static void boom(Vec3 p, int big) { ALL.add(new Fx((byte) 30, null, List.of(), p, p, big, Util.getMillis(), 380 + 170 * big, true, Util.getMillis())); }

    static void rocket(HangarNet.Rocket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Arm a = Arm.values()[m.arm()];
        Rocket r = ROCKETS.computeIfAbsent(m.id(), k -> new Rocket(a, m.pos(), m.vel()));
        if (r.at != 0) { r.old = r.pos; r.pos = m.pos(); }
        r.vel = m.vel();
        r.target = m.target();
        r.at = Util.getMillis();
        trail(r);
        if (m.state() == 0) return;
        ROCKETS.remove(m.id());
        if (m.state() == 2) return;
        Vec3 p = m.pos();
        int big = a == Arm.TORPEDO ? 4 : a == Arm.MISSILE ? 2 : 1;
        mc.level.addParticle(big > 1 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, true, p.x, p.y, p.z, 1, 0, 0);
        for (int i = 0; i < 9 * big * big; i++) spark(i % 3 == 0 ? ParticleTypes.LAVA : i % 3 == 1 ? ParticleTypes.FLAME : ParticleTypes.CAMPFIRE_COSY_SMOKE, p, (i % 3 == 2 ? 0.05 : 0.22) * big);
        ALL.add(new Fx((byte) 30, null, List.of(), p, p, big, Util.getMillis(), 380 + 170 * big, true, m.id()));
        if (mc.player != null) quake(Math.clamp(big * 1.2 - mc.player.position().distanceTo(p) / 30, 0, 4));
    }

    private static void trail(Rocket r) {
        var l = Minecraft.getInstance().level;
        int n = r.arm == Arm.SWARM ? 2 : Mth.clamp((int) (r.pos.distanceTo(r.old) * 1.2), 2, 9);
        for (int i = 0; i < n; i++) {
            Vec3 q = r.old.lerp(r.pos, i / (double) n);
            l.addParticle(r.arm == Arm.TORPEDO ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : r.arm == Arm.SWARM ? ParticleTypes.SMOKE : ParticleTypes.CAMPFIRE_COSY_SMOKE, true, q.x, q.y, q.z, l.random.nextGaussian() * 0.008, l.random.nextGaussian() * 0.008, l.random.nextGaussian() * 0.008);
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ROCKETS.clear(); FLARES.clear(); ALL.clear(); return; }
        long now = Util.getMillis();
        ROCKETS.values().removeIf(r -> now - r.at > 1500);
        FLARES.removeIf(f -> ++f.age > 46);
        for (Flare f : FLARES) {
            f.pos = f.pos.add(f.vel);
            f.vel = f.vel.scale(0.9).add(0, -0.02, 0);
            mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, f.pos.x, f.pos.y, f.pos.z, 0, 0.01, 0);
            if (f.age % 2 == 0) mc.level.addParticle(ParticleTypes.END_ROD, true, f.pos.x, f.pos.y, f.pos.z, mc.level.random.nextGaussian() * 0.04, 0, mc.level.random.nextGaussian() * 0.04);
        }
    }

    // ---------------------------------------------------------------- desenho

    static void draw(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float part) {
        long now = Util.getMillis();
        ALL.removeIf(f -> now - f.born > f.life);
        // corpo cheio, para aparecer contra o ceu claro; o brilho vem por cima
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            VertexConsumer vc = buf.getBuffer(glow ? Fire.FIRE : Fire.SOLID);
            for (Fx f : ALL) paint(ps, vc, f, cam, now - f.born, part, glow);
            for (Rocket r : ROCKETS.values()) {
                Vec3 p = at(r, now), w = r.vel.normalize();
                float k = r.arm == Arm.TORPEDO ? 2.1F : r.arm == Arm.MISSILE ? 1 : 0.6F, flick = 0.8F + (now / 30 % 3) * 0.2F;
                if (glow) { beam(ps, vc, p.subtract(w.scale(k * (2.2 + flick))), p.subtract(w.scale(k * 1.1)), cam, 0.42F * k, 0xB0FF8020); beam(ps, vc, p.subtract(w.scale(k * 1.7)), p.subtract(w.scale(k)), cam, 0.8F * k, 0x60FFB050); }
                else {
                    beam(ps, vc, p.subtract(w.scale(k * (1.6 + flick))), p.subtract(w.scale(k * 1.1)), cam, 0.17F * k, 0xFFFFE28A);
                    if (r.arm == Arm.SWARM) { beam(ps, vc, p.subtract(w.scale(0.55)), p.add(w.scale(0.3)), cam, 0.1F, 0xFFE4E0D6); beam(ps, vc, p.add(w.scale(0.3)), p.add(w.scale(0.45)), cam, 0.07F, 0xFFC8442A); }
                }
            }
            for (Flare f : FLARES) { Vec3 p = f.pos.add(f.vel.scale(part)); float k = f.age > 38 ? 0.4F : 1; beam(ps, vc, p.add(0, -0.25 * k, 0), p.add(0, 0.25 * k, 0), cam, (glow ? 0.9F : 0.25F) * k, glow ? 0x90FFC860 : 0xFFFFFFF0); }
            buf.endBatch();
        }
        for (Rocket r : ROCKETS.values()) if (r.arm != Arm.SWARM) {
            ShipMesh m = ShipMesh.of("arm_" + r.arm.id()).reset().pose();
            m.keep(List.of("m0"), List.of());
            Vec3 p = at(r, now), w = r.vel.normalize();
            ps.pushPose();
            ps.translate(p.x, p.y, p.z);
            ps.mulPose(Axis.YP.rotation((float) Math.atan2(-w.x, -w.z)));
            ps.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(w.y, -1, 1))));
            ps.mulPose(Axis.ZP.rotation(now % 2000 / 2000F * Mth.TWO_PI));
            if (r.arm == Arm.TORPEDO) ps.translate(0, 1, 0); else ps.translate(-0.5, 14 / 16F, 0);
            HangarShip.solid(ps, buf, LightTexture.FULL_BRIGHT, List.of("arm_" + r.arm.id()), List.of(m), Livery.NONE, 0, true);
            ps.popPose();
        }
        buf.endBatch();
    }
    /** O servidor manda um ponto por passo; entre um e outro o missil anda por igual. */
    private static Vec3 at(Rocket r, long now) { return r.old.lerp(r.pos, Math.min(1.4, (now - r.at) / 50.0)); }

    private static void paint(PoseStack ps, VertexConsumer vc, Fx t, Vec3 cam, long age, float part, boolean glow) {
        float left = 1 - age / (float) t.life;
        if (t.kind == 30) { blast(ps, vc, t.to, t.seed, t.big(), left, glow); return; }
        for (int i = 0; i < t.count(); i++) {
            Vec3 m = t.mouth(i, part), d = t.to.subtract(m), f = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
            double len = d.length();
            if (t.kind == ShipArms.CHARGE) {
                // carga: brasa que cresce na boca, com fiapos girando em volta
                float r = (float) Math.pow(1 - left, 1.5) * 0.7F;
                Vec3 z = new Vec3(t.ship.rot().transform(new Vector3f(0, 0, -1)));
                beam(ps, vc, m.subtract(z.scale(r)), m.add(z.scale(r)), cam, glow ? r * 1.6F : r * 0.6F, glow ? 0x90000000 | t.color : 0xFFF0FFFF);
                for (int k = 0; k < 4; k++) {
                    double a = age * 0.02 + k * 1.57, q = 1.6 * left + 0.2;
                    Vec3 s = m.add(new Vec3(t.ship.rot().transform(new Vector3f((float) (Math.cos(a) * q), (float) (Math.sin(a) * q), -0.6F))));
                    beam(ps, vc, s, s.lerp(m, 0.45), cam, glow ? 0.14F : 0.05F, glow ? 0xA0000000 | t.color : 0xFFFFFFFF);
                }
                continue;
            }
            float far = (float) Math.max(1, t.to.distanceTo(cam) / 60);
            if (t.kind == Arm.LASER.ordinal()) {
                float r = 0.09F * (0.8F + (age / 25 % 2) * 0.4F);
                if (!glow) beam(ps, vc, m, t.to, cam, r * 2.6F, 0xB0000000 | t.color);
                beam(ps, vc, m, t.to, cam, glow ? r * 3.4F : r, glow ? 0x88000000 | t.color : 0xFFFFFFFF);
                beam(ps, vc, t.to.subtract(f.scale(0.35 * far)), t.to.add(f.scale(0.1)), cam, (glow ? 0.9F : 0.3F) * far, glow ? 0xA0000000 | t.color : 0xFFFFFFFF);
                flash(ps, vc, m, f, cam, 0.7F, t.color, glow);
            } else if (t.kind == Arm.RAIL.ordinal()) {
                float r = 0.34F * left * left;
                if (!glow) beam(ps, vc, m, t.to, cam, r * 2.4F + 0.05F, (int) (0xC0 * left) << 24 | t.color);
                beam(ps, vc, m, t.to, cam, glow ? r * 3 + 0.05F : r, glow ? (int) (0xB0 * left) << 24 | t.color : 0xFFFFFFFF);
                // argola de ar rasgado a cada 9 blocos
                for (double s = 6; s < Math.min(len, 170); s += 9) { Vec3 p = m.add(f.scale(s)); beam(ps, vc, p, p.add(f.scale(0.12)), cam, (0.5F + (1 - left) * 1.5F) * (glow ? 1 : 0.7F), glow ? (int) (0x60 * left) << 24 | t.color : (int) (0x70 * left) << 24 | 0xFFFFFF); }
                if (age < 160) flash(ps, vc, m, f, cam, 2.6F * (1 - age / 160F), t.color, glow);
            } else if (t.kind == Arm.TESLA.ordinal()) {
                // muda de forma tres vezes antes de apagar
                Random q = new Random(t.seed * 7919 + i * 131 + age / 60);
                jagged(ps, vc, m, t.to, cam, q, glow, left, t.color);
                if (age < 120 && t.ship != null) flash(ps, vc, m, f, cam, 1.6F, t.color, glow);
            } else {
                double head = age * BULLET, tail = head - 13;
                if (tail < len) {
                    Vec3 a = m.lerp(t.to, Math.max(0, tail) / Math.max(1e-3, len)), b = m.lerp(t.to, Math.min(len, head) / Math.max(1e-3, len));
                    float thick = (float) Math.max(1, b.distanceTo(cam) / 34);
                    beam(ps, vc, a, b, cam, (glow ? 0.3F : 0.11F) * thick, glow ? 0xB0000000 | t.color : 0xFF000000 | mix(t.color, 0xFFFFFF, 0.45F));
                }
                if (age < 60) flash(ps, vc, m, f, cam, 1.5F * (1 - age / 60F), t.color, glow);
                double hit = age - len / BULLET;
                if (hit >= 0 && hit < 90 && len < Arm.CANNON.range - 2) {
                    float r = (float) (1 - hit / 90) * (float) Math.max(1, t.to.distanceTo(cam) / 30);
                    beam(ps, vc, t.to.subtract(f.scale(0.4 * r)), t.to.add(f.scale(0.1)), cam, (glow ? 1.1F : 0.4F) * r, glow ? 0x90000000 | t.color : 0xFFFFF0C0);
                }
            }
        }
    }

    static int mix(int a, int b, float k) {
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255), c = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | c;
    }

    private static void flash(PoseStack ps, VertexConsumer vc, Vec3 m, Vec3 f, Vec3 cam, float r, int color, boolean glow) {
        beam(ps, vc, m, m.add(f.scale(0.7 * r)), cam, glow ? 0.36F * r : 0.13F * r, glow ? 0xB0000000 | color : 0xFFFFF4CC);
        beam(ps, vc, m.add(f.scale(0.1 * r)), m.add(f.scale(0.28 * r)), cam, glow ? 0.62F * r : 0.3F * r, glow ? 0x90000000 | color : 0xFF000000 | mix(color, 0xFFFFFF, 0.6F));
    }

    private static void jagged(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 cam, Random q, boolean glow, float left, int color) {
        double len = a.distanceTo(b);
        int n = Mth.clamp((int) (len / 2.2), 4, 40);
        Vec3 last = a;
        for (int i = 1; i <= n; i++) {
            double k = i / (double) n, off = i == n ? 0 : Math.min(2.6, 0.5 + len * 0.03) * Math.sin(k * Math.PI);
            Vec3 p = a.lerp(b, k).add(q.nextGaussian() * off, q.nextGaussian() * off, q.nextGaussian() * off);
            if (!glow) beam(ps, vc, last, p, cam, 0.27F, (int) (0xD0 * left) << 24 | 0x4C86F0);
            beam(ps, vc, last, p, cam, glow ? 0.42F : 0.11F, glow ? (int) (0x90 * left) << 24 | color : 0xFFF4FAFF);
            if (q.nextInt(4) == 0) { Vec3 t = p.add(q.nextGaussian() * 2.2, q.nextGaussian() * 2.2, q.nextGaussian() * 2.2); beam(ps, vc, p, t, cam, glow ? 0.2F : 0.05F, glow ? (int) (0x70 * left) << 24 | color : 0xFFDCECFF); }
            last = p;
        }
    }

    private static final int[] BLAZE = {0xFFFFF4, 0xFFF0A8, 0xFFC24A, 0xF07A24, 0xB83E20, 0x4A3A3A, 0x2E2A2E};
    /** Bola de fogo em cubos, que esfria de branco a fuligem enquanto abre. */
    private static void blast(PoseStack ps, VertexConsumer vc, Vec3 c, long seed, int big, float left, boolean glow) {
        Random q = new Random(seed);
        float age = 1 - left, open = 1 - (float) Math.pow(1 - age, 3);
        for (int i = 0; i < 16 * big; i++) {
            Vec3 d = new Vec3(q.nextGaussian(), q.nextGaussian(), q.nextGaussian()).normalize();
            double far = (0.35 + q.nextDouble()) * big * 1.25 * open;
            float size = (0.22F + q.nextFloat() * 0.42F) * (0.6F + big * 0.32F) * Math.min(1, left * 1.9F), cool = age * 1.15F + q.nextFloat() * 0.22F;
            int k = Math.min(BLAZE.length - 1, (int) (cool * BLAZE.length));
            if (glow && k > 3) continue;
            cube(ps, vc, c.add(d.scale(far)), glow ? size * 1.35F : size, BLAZE[k], glow ? 0x38 : 0xFF);
        }
    }
    private static void cube(PoseStack ps, VertexConsumer vc, Vec3 c, float r, int color, int alpha) {
        for (int f = 0; f < 6; f++) {
            float shade = f == 0 ? 1 : f == 1 ? 0.62F : f < 4 ? 0.86F : 0.76F;
            int col = alpha << 24 | mix(0, color, shade);
            Vec3 n = f < 2 ? new Vec3(0, f == 0 ? r : -r, 0) : f < 4 ? new Vec3(f == 2 ? r : -r, 0, 0) : new Vec3(0, 0, f == 4 ? r : -r), u = f < 2 ? new Vec3(r, 0, 0) : new Vec3(0, r, 0), v = f == 2 || f == 3 || f < 2 ? new Vec3(0, 0, r) : new Vec3(r, 0, 0);
            Vec3 m = c.add(n);
            vert(ps, vc, m.add(u).add(v), col); vert(ps, vc, m.add(u).subtract(v), col); vert(ps, vc, m.subtract(u).subtract(v), col); vert(ps, vc, m.subtract(u).add(v), col);
        }
    }

    static void beam(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 cam, float r, int c) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 u = d.cross(cam.subtract(a)).normalize().scale(r), v = d.cross(u).normalize().scale(r);
        for (Vec3 s : new Vec3[] {u, v}) { vert(ps, vc, a.add(s), c); vert(ps, vc, b.add(s), c); vert(ps, vc, b.subtract(s), c); vert(ps, vc, a.subtract(s), c); }
    }
    private static void vert(PoseStack ps, VertexConsumer vc, Vec3 p, int c) { vc.addVertex(ps.last().pose(), (float) p.x, (float) p.y, (float) p.z).setColor(c); }
}
