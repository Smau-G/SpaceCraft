package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.Hull;
import dev.spacecraft.hangar.HangarNet;
import dev.spacecraft.hangar.Limb;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Pedacos arrancados: a propria malha da nave, so com os ossos que se soltaram, caindo, girando e soltando fumaca. */
final class Pieces {
    private static final class Piece {
        final String ship;
        final CompoundTag parts;
        final ShipPose pose;
        final double pivot, size;
        final boolean space;
        /** Malha, ossos que ficam e ossos que nao entram. */
        final List<Cut> cuts = new ArrayList<>();
        final Vector3f center = new Vector3f();
        Vec3 pos, old, vel;
        final Quaternionf rot = new Quaternionf(), rotO = new Quaternionf();
        final Vector3f spin = new Vector3f();
        int age, life = 260, rest;
        Piece(ShipEntity s, ShipPose p, double size) { ship = s.shipId(); parts = s.parts().copy(); pose = p; pivot = s.spec().pivot(); this.size = size; space = s.inSpace(); rot.set(s.rot()); rotO.set(rot); }
    }
    private record Cut(String mesh, Set<String> roots, Set<String> others) {}
    private static final List<Piece> ALL = new ArrayList<>();

    // ---------------------------------------------------------------- quais ossos sao cada pedaco

    static Set<String> roots(String mesh, Limb l) {
        boolean r = l == Limb.WING_R || l == Limb.TAIL_R;
        String s = r ? "_r" : "_l";
        if (l.wing()) return switch (mesh) {
            case "swallow", "hawk", "harpy", "carcara" -> Set.of("wing" + s);
            case "macaw" -> Set.of("root" + s);
            case "beija_flor" -> Set.of("w0" + s, "w1" + s);
            default -> mesh.startsWith("uirapuru_wings") ? Set.of("arm" + s) : Set.of();
        };
        return switch (mesh) {
            case "swallow" -> Set.of("tail" + s, "prong" + s);
            case "hawk" -> Set.of("tail" + s);
            case "carcara" -> Set.of("tail" + s, "elev" + s);
            case "macaw", "beija_flor" -> r ? Set.of("t0", "t1", "t2") : Set.of("t3", "t4");
            case "harpy" -> r ? Set.of("t0", "t1", "t2") : Set.of("t3", "t4", "t5", "t6");
            case "uirapuru_tail_fork" -> Set.of("fin" + s);
            default -> mesh.startsWith("uirapuru_tail") ? Set.of("hub") : Set.of();
        };
    }
    static List<String> torn(String mesh, CompoundTag parts) {
        if (!parts.contains("Limbs")) return List.of();
        List<String> o = new ArrayList<>();
        for (Limb l : Limb.values()) if (l.torn(parts)) o.addAll(roots(mesh, l));
        return o;
    }
    private static final Set<String> CHUNKS = Set.of("hull", "stern", "hold", "rear", "neck", "eng_r", "eng_l", "eng_c", "boost_r", "boost_l", "ion_r", "ion_l", "canopy");

    // ---------------------------------------------------------------- nascer

    static void tear(HangarNet.Torn m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(m.ship()) instanceof ShipEntity s)) return;
        ShipPose p = new ShipPose();
        p.gear = s.engine().z;
        p.canopy = 1;
        p.air = 1;
        List<String> ids = HangarShip.meshes(s.shipId(), s.parts());
        if (m.limb() != HangarNet.Torn.ALL) {
            Limb l = Limb.values()[m.limb()];
            Piece q = new Piece(s, p, Hull.span(s) * 0.3);
            q.parts.remove("Limbs");
            for (String id : ids) { Set<String> r = roots(id, l); if (!r.isEmpty()) q.cuts.add(new Cut(id, r, Set.of())); }
            start(q, s, 0.35);
            burst(s, q, 1);
            return;
        }
        // nave inteira: cada parte grande vai para um lado, o corpo cai queimado
        Set<String> used = new HashSet<>();
        for (String id : ids) for (Limb l : Limb.values()) used.addAll(roots(id, l));
        for (String id : ids) used.addAll(CHUNKS);
        for (Limb l : Limb.values()) if (!l.torn(s.parts())) for (String id : ids) one(s, p, id, roots(id, l), Set.of(), Hull.span(s) * 0.3);
        for (String id : ids) {
            ShipMesh mesh = ShipMesh.of(id);
            Set<String> rest = new HashSet<>();
            for (ShipMesh.Bone b : mesh.bones.values()) {
                if (CHUNKS.contains(b.name)) { Set<String> o = new HashSet<>(used); o.remove(b.name); one(s, p, id, Set.of(b.name), o, Hull.length(s) * 0.2); }
                else if (b.parent == null && !used.contains(b.name)) rest.add(b.name);
            }
            if (!rest.isEmpty()) one(s, p, id, rest, used, Hull.length(s) * 0.35);
        }
        Vec3 c = s.position().add(0, s.spec().pivot(), 0);
        double w = s.spec().width();
        for (int i = 0; i < 10 + w * 3; i++) {
            Vec3 d = new Vec3(s.getRandom().nextGaussian(), s.getRandom().nextGaussian(), s.getRandom().nextGaussian()).normalize();
            Vec3 a = c.add(d.scale(w * 0.4));
            mc.level.addParticle(i % 4 == 0 ? ParticleTypes.EXPLOSION : ParticleTypes.LAVA, true, a.x, a.y, a.z, d.x, d.y, d.z);
            mc.level.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, a.x, a.y, a.z, d.x * 0.12, d.y * 0.12 + 0.04, d.z * 0.12);
            mc.level.addParticle(ParticleTypes.FLAME, true, a.x, a.y, a.z, d.x * 0.7, d.y * 0.7, d.z * 0.7);
        }
        ShotFx.boom(c, (int) Math.clamp(w * 0.55, 3, 7));
        mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, true, c.x, c.y, c.z, 1, 0, 0);
        if (mc.player != null) ShotFx.quake(Math.clamp(3 - mc.player.position().distanceTo(c) / 40, 0, 3));
    }

    private static void one(ShipEntity s, ShipPose p, String id, Set<String> roots, Set<String> others, double size) {
        if (roots.isEmpty() || roots.stream().noneMatch(ShipMesh.of(id).bones::containsKey)) return;
        Piece q = new Piece(s, p, Math.max(1, size));
        q.cuts.add(new Cut(id, roots, others));
        q.parts.putFloat("Hull", Math.min(s.hull(), 1));
        start(q, s, 0.9);
    }

    private static void start(Piece q, ShipEntity s, double force) {
        List<ShipMesh> m = meshes(q);
        if (m.isEmpty()) return;
        float[] b = ShipMesh.bounds(m);
        if (b[3] < 0 || b[3] > 1000) return;
        q.center.set(b[0], (float) (b[1] - q.pivot), b[2]);
        q.pos = q.old = Hull.world(s, new Vec3(q.center));
        Vec3 out = q.pos.subtract(s.position().add(0, q.pivot, 0));
        out = out.lengthSqr() < 0.01 ? new Vec3(0, 0.2, 0) : out.normalize();
        var r = s.getRandom();
        q.vel = s.getDeltaMovement().scale(0.85).add(out.scale(force * (0.4 + r.nextDouble() * 0.5))).add(0, 0.12 + r.nextDouble() * 0.25, 0);
        q.spin.set((r.nextFloat() - 0.5F) * 0.3F, (r.nextFloat() - 0.5F) * 0.24F, (r.nextFloat() - 0.5F) * 0.42F);
        ALL.add(q);
        if (ALL.size() > 60) ALL.remove(0);
    }

    private static void burst(ShipEntity s, Piece q, double k) {
        if (q.pos == null) return;
        for (int i = 0; i < 26; i++) {
            double x = s.getRandom().nextGaussian(), y = s.getRandom().nextGaussian(), z = s.getRandom().nextGaussian();
            s.level().addParticle(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : i % 3 == 1 ? ParticleTypes.FLAME : ParticleTypes.ELECTRIC_SPARK, true, q.pos.x + x * 0.5, q.pos.y + y * 0.5, q.pos.z + z * 0.5, x * 0.2 * k, y * 0.2 * k, z * 0.2 * k);
        }
        s.level().addParticle(ParticleTypes.EXPLOSION, true, q.pos.x, q.pos.y, q.pos.z, 0, 0, 0);
    }

    // ---------------------------------------------------------------- viver

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ALL.clear(); return; }
        ALL.removeIf(q -> ++q.age > q.life);
        for (Piece q : ALL) {
            q.old = q.pos;
            q.rotO.set(q.rot);
            if (q.rest > 6) { if (q.age % 5 == 0) mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, q.pos.x, q.pos.y + 0.4, q.pos.z, 0, 0.05, 0); continue; }
            if (!q.space) q.vel = q.vel.scale(0.985).add(0, -0.045, 0);
            HitResult h = mc.level.clip(new ClipContext(q.pos, q.pos.add(q.vel), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (h.getType() == HitResult.Type.MISS) q.pos = q.pos.add(q.vel);
            else {
                // quica pesado e para
                var n = ((net.minecraft.world.phys.BlockHitResult) h).getDirection().getNormal();
                q.pos = h.getLocation().add(n.getX() * 0.06, n.getY() * 0.06, n.getZ() * 0.06);
                double into = q.vel.x * n.getX() + q.vel.y * n.getY() + q.vel.z * n.getZ();
                q.vel = q.vel.subtract(n.getX() * into * 1.3, n.getY() * into * 1.3, n.getZ() * into * 1.3).scale(0.6);
                q.spin.mul(0.55F);
                if (into < -0.25) {
                    for (int i = 0; i < 12; i++) mc.level.addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, mc.level.getBlockState(((net.minecraft.world.phys.BlockHitResult) h).getBlockPos())), true,
                            q.pos.x + mc.level.random.nextGaussian(), q.pos.y + 0.2, q.pos.z + mc.level.random.nextGaussian(), 0, 0.3, 0);
                    mc.level.playLocalSound(q.pos.x, q.pos.y, q.pos.z, net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.NEUTRAL, 1.2F, 0.5F + mc.level.random.nextFloat() * 0.2F, false);
                }
                if (q.vel.lengthSqr() < 0.02) q.rest++;
            }
            q.rot.rotateXYZ(q.spin.x, q.spin.y, q.spin.z).normalize();
            for (int i = 0; i < 2; i++) mc.level.addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, true, q.pos.x + mc.level.random.nextGaussian() * q.size * 0.15, q.pos.y, q.pos.z + mc.level.random.nextGaussian() * q.size * 0.15, 0, 0.02, 0);
        }
    }

    private static List<ShipMesh> meshes(Piece q) {
        List<ShipMesh> o = new ArrayList<>();
        for (Cut c : q.cuts) {
            ShipMesh m = ShipMesh.of(c.mesh).reset();
            Motion.apply(m, q.pose, Motion.Action.NONE);
            m.pose().keep(c.roots, c.others);
            o.add(m);
        }
        return o;
    }

    static void draw(PoseStack ps, MultiBufferSource buf, float part) {
        Minecraft mc = Minecraft.getInstance();
        for (Piece q : ALL) {
            Vec3 at = q.old.lerp(q.pos, part);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at).above());
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            ps.mulPose(new Quaternionf(q.rotO).slerp(q.rot, part));
            // some encolhendo no fim, em vez de piscar fora
            float k = Math.min(1, (q.life - q.age) / 12F);
            ps.scale(k, k, k);
            ps.translate(-q.center.x, -q.center.y - q.pivot, -q.center.z);
            List<String> ids = q.cuts.stream().map(Cut::mesh).toList();
            HangarShip.solid(ps, buf, light, ids, meshes(q), Livery.of(q.ship, q.parts), Math.max(2, HangarShip.soot(q.ship, q.parts)), false);
            ps.popPose();
        }
    }
}
