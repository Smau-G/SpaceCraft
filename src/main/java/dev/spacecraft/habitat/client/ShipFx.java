package dev.spacecraft.habitat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.habitat.Course;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.HabitatContent;
import dev.spacecraft.habitat.part.RampBlock;
import dev.spacecraft.habitat.part.SolarWingBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Pecas da nave que se mexem. */
final class ShipFx {
    private static final ResourceLocation WING = SpaceCraft.id("textures/entity/ship_solar_wing.png");
    private static final ResourceLocation BRASS = ResourceLocation.fromNamespaceAndPath("create", "textures/block/brass_casing.png");
    private static final ResourceLocation RAMP_IN = SpaceCraft.id("textures/block/ship_ramp.png"), RAMP_OUT = SpaceCraft.id("textures/block/ship_ramp_out.png"), PLAIN = SpaceCraft.id("textures/block/ship_armor_plain.png");

    private ShipFx() {}

    static void init() {
        SolarWingBlock.Entity.animate = w -> {
            Habitat h = HabitatClient.aloft(Vec3.atCenterOf(w.getBlockPos()));
            boolean out = false;
            if (h != null) out = clear(HabitatClient.fix(h));
            w.openO = w.open;
            w.open = Mth.approach(w.open, out ? 1 : 0, 1 / 160F);
            w.turnO = w.turn;
            if (!w.tracks()) return;
            float want = 0;
            if (h != null && w.open > 0.95F) {
                want = toSun(HabitatClient.fix(h), w.getBlockState().getValue(SolarWingBlock.FACING));
            }
            // meio grau por tick: da para ver girando, sem pressa
            w.turn += Mth.clamp(Mth.wrapDegrees(want - w.turn), -0.8F, 0.8F);
        };
    }

    /** Ja da para abrir as asas? Fora do ar e sem motor de pouso. */
    private static boolean clear(Course.Fix f) {
        return f.heat() <= 0 && (f.body() == null || f.altitude() > 900 || f.altitude() > 260 && f.body().pressure() < 0.01) && f.lift() < 0.05;
    }

    /** Giro, em graus, que poe a face azul de frente para o sol. */
    private static float toSun(Course.Fix f, Direction d) {
        var sun = dev.spacecraft.habitat.Habitats.sunward(f);
        Vector3f s = new Matrix4f().rotate(base(d)).invert().transformDirection(new Vector3f((float) sun.x, (float) sun.y, (float) sun.z));
        return (float) Math.toDegrees(Math.atan2(s.z, s.y));
    }

    /** Asas de uma nave vista de longe, onde nao ha blocos de verdade; at leva o canto dela para a camera. */
    static void wings(Habitat h, HabitatMesh mesh, Matrix4f at, MultiBufferSource buf) {
        if (mesh.wings.isEmpty()) return;
        Course.Fix f = HabitatClient.fix(h);
        mesh.open = Mth.approach(mesh.open, clear(f) ? 1 : 0, (float) HabitatClient.frameTicks / 160F);
        if (mesh.open <= 0) return;
        PoseStack ps = new PoseStack();
        ps.mulPose(at);
        for (HabitatMesh.WingAt w : mesh.wings) {
            ps.pushPose();
            ps.translate(w.pos().getX() + 0.5, w.pos().getY() + 0.5, w.pos().getZ() + 0.5);
            Wing.draw(ps, buf, net.minecraft.client.renderer.LightTexture.FULL_SKY, w.out(), w.tracks(), mesh.open, w.tracks() ? toSun(f, w.out()) * Math.clamp(mesh.open * 20 - 19, 0, 1) : 0);
            ps.popPose();
        }
    }

    /** Leva +X para fora do casco e +Y para o lado azul. */
    private static org.joml.Quaternionf base(Direction d) {
        return d.getAxis().isVertical() ? Axis.ZP.rotationDegrees(d == Direction.UP ? 90 : -90) : Axis.YP.rotationDegrees(-d.toYRot() - 90);
    }

    /** Um retangulo com duas faces; os cantos vem na ordem do desenho: cima-esquerda, baixo-esquerda, baixo-direita, cima-direita. */
    private static void quad(PoseStack.Pose p, VertexConsumer b, int light, Vector3f a, Vector3f c, Vector3f d, Vector3f e, float u0, float v0, float u1, float v1) {
        Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(e).sub(a)).normalize();
        put(p, b, light, a, u0, v0, n); put(p, b, light, c, u0, v1, n); put(p, b, light, d, u1, v1, n); put(p, b, light, e, u1, v0, n);
    }

    private static void put(PoseStack.Pose p, VertexConsumer b, int light, Vector3f v, float u, float w, Vector3f n) {
        b.addVertex(p, v.x, v.y, v.z).setColor(-1).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, n.x, n.y, n.z);
    }

    private static Vector3f v(float x, float y, float z) { return new Vector3f(x, y, z); }

    static void box(PoseStack.Pose p, VertexConsumer b, int light, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        quad(p, b, light, v(x0, y1, z0), v(x0, y1, z1), v(x1, y1, z1), v(x1, y1, z0), u0, v0, u1, v1);
        quad(p, b, light, v(x0, y0, z1), v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), u0, v0, u1, v1);
        quad(p, b, light, v(x0, y1, z1), v(x0, y0, z1), v(x1, y0, z1), v(x1, y1, z1), u0, v0, u1, v1);
        quad(p, b, light, v(x1, y1, z0), v(x1, y0, z0), v(x0, y0, z0), v(x0, y1, z0), u0, v0, u1, v1);
        quad(p, b, light, v(x0, y1, z0), v(x0, y0, z0), v(x0, y0, z1), v(x0, y1, z1), u0, v0, u1, v1);
        quad(p, b, light, v(x1, y1, z1), v(x1, y0, z1), v(x1, y0, z0), v(x1, y1, z0), u0, v0, u1, v1);
    }

    /** O painel abre em sanfona: cada dobra vai de quase em pe a deitada. */
    record Wing() implements BlockEntityRenderer<SolarWingBlock.Entity> {
        @Override public void render(SolarWingBlock.Entity w, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            float t = Mth.lerp(pt, w.openO, w.open);
            if (t <= 0) return;
            Direction d = w.getBlockState().getValue(SolarWingBlock.FACING);
            light = net.minecraft.client.renderer.LevelRenderer.getLightColor(w.getLevel(), w.getBlockPos().relative(d));
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            draw(ps, buf, light, d, w.tracks(), t, Mth.rotLerp(pt, w.turnO, w.turn));
            ps.popPose();
        }

        static void draw(PoseStack ps, MultiBufferSource buf, int light, Direction d, boolean tracks, float t, float turn) {
            t = t * t * (3 - 2 * t);
            ps.pushPose();
            // daqui em diante o painel sai para +X, com a face azul para cima
            ps.mulPose(base(d));
            ps.translate(0.5, 0, 0);
            if (tracks) {
                // braco fixo e colar de latao; do colar em diante tudo gira
                float arm = 2 * Math.min(1, t * 5);
                VertexConsumer brass = buf.getBuffer(RenderType.entityCutoutNoCull(BRASS));
                box(ps.last(), brass, light, 0, -0.125F, -0.125F, arm, 0.125F, 0.125F, 0, 6 / 16F, 1, 10 / 16F);
                ps.translate(arm, 0, 0);
                ps.mulPose(Axis.XP.rotationDegrees(turn));
                box(ps.last(), brass, light, -0.25F, -0.25F, -0.25F, 0.05F, 0.25F, 0.25F, 4 / 16F, 4 / 16F, 12 / 16F, 12 / 16F);
            }
            VertexConsumer b = buf.getBuffer(RenderType.entityCutoutNoCull(WING));
            var p = ps.last();
            float tilt = Mth.lerp(t, 1.5F, 0.07F), step = 0.5F * Mth.cos(tilt), up = 0.5F * Mth.sin(tilt), x = 0.1F;
            float len = x + step * SolarWingBlock.Entity.FOLDS;
            box(p, b, light, 0, -0.16F, -0.09F, len + 0.1F, -0.02F, 0.09F, 0, 16 / 32F, 16 / 64F, 19 / 32F);
            for (int i = 0; i < SolarWingBlock.Entity.FOLDS; i++) {
                float y0 = (i & 1) == 0 ? 0 : up, y1 = (i & 1) == 0 ? up : 0;
                for (int s = -1; s <= 1; s += 2) {
                    float z0 = s < 0 ? -1.62F : 0.12F, z1 = z0 + 1.5F, u0 = s < 0 ? 0 : 24 / 64F;
                    Vector3f a = v(x, y0, z0), c = v(x + step, y1, z0), e = v(x + step, y1, z1), f = v(x, y0, z1);
                    face(p, b, light, a, c, e, f, u0, 0, false);
                    face(p, b, light, v(x, y0 - 0.02F, z0), v(x + step, y1 - 0.02F, z0), v(x + step, y1 - 0.02F, z1), v(x, y0 - 0.02F, z1), u0, 8 / 32F, true);
                }
                x += step;
            }
            box(p, b, light, x, -0.1F, -1.7F, x + 0.12F, 0.06F, 1.7F, 48 / 64F, 0, 56 / 64F, 4 / 32F);
            box(p, b, light, 0, -0.1F, -1.7F, 0.1F, 0.06F, 1.7F, 48 / 64F, 0, 56 / 64F, 4 / 32F);
            ps.popPose();
        }

        /** a, c: borda z menor; e, f: borda z maior. 24 px de largura por 8 de comprimento. */
        private static void face(PoseStack.Pose p, VertexConsumer b, int light, Vector3f a, Vector3f c, Vector3f e, Vector3f f, float u, float v, boolean down) {
            Vector3f n = new Vector3f(f).sub(a).cross(new Vector3f(c).sub(a)).normalize();
            if (n.y < 0 != down) n.negate();
            float u1 = u + 24 / 64F, v1 = v + 8 / 32F;
            put(p, b, light, a, u, v, n); put(p, b, light, f, u1, v, n); put(p, b, light, e, u1, v1, n); put(p, b, light, c, u, v1, n);
        }

        @Override public AABB getRenderBoundingBox(SolarWingBlock.Entity w) { return new AABB(w.getBlockPos()).inflate(17); }
        @Override public int getViewDistance() { return 256; }
        @Override public boolean shouldRenderOffScreen(SolarWingBlock.Entity w) { return true; }
    }

    /** Cada peca da rampa gira em torno da soleira da propria coluna. */
    record Ramp() implements BlockEntityRenderer<RampBlock.Entity> {
        @Override public void render(RampBlock.Entity r, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            var s = r.getBlockState();
            if (s.getValue(RampBlock.MOVE) == RampBlock.Move.CLOSED || r.turn < 0) return;
            BlockPos p = r.getBlockPos();
            Direction f = s.getValue(RampBlock.FACING);
            int k = RampBlock.below(r.getLevel(), p), n = RampBlock.column(r.getLevel(), p), drop = RampBlock.drop(r.getLevel(), p.below(k), f, n);
            float t = Mth.lerp(pt, r.turnO, r.turn);
            t = t < 1 ? t * t * (3 - 2 * t) : 1;
            // bate no chao e assenta
            float angle = t * (Mth.HALF_PI + (float) Math.asin((double) drop / n));
            light = net.minecraft.client.renderer.LevelRenderer.getLightColor(r.getLevel(), p.relative(f));
            ps.pushPose();
            ps.translate(0.5, -k, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(180 - f.toYRot()));
            // frente em -Z; dobradica na quina de fora da soleira
            ps.translate(0, 0, -0.5);
            ps.mulPose(Axis.XP.rotation(-angle));
            ps.translate(0, k, 0);
            var pose = ps.last();
            float th = 0.25F;
            quad(pose, buf.getBuffer(RenderType.entityCutoutNoCull(RAMP_IN)), light, v(-0.5F, 1, th), v(-0.5F, 0, th), v(0.5F, 0, th), v(0.5F, 1, th), 0, 0, 1, 1);
            quad(pose, buf.getBuffer(RenderType.entityCutoutNoCull(RAMP_OUT)), light, v(0.5F, 1, 0), v(0.5F, 0, 0), v(-0.5F, 0, 0), v(-0.5F, 1, 0), 0, 0, 1, 1);
            VertexConsumer b = buf.getBuffer(RenderType.entityCutoutNoCull(PLAIN));
            quad(pose, b, light, v(-0.5F, 1, 0), v(-0.5F, 0, 0), v(-0.5F, 0, th), v(-0.5F, 1, th), 0, 0, th, 1);
            quad(pose, b, light, v(0.5F, 1, th), v(0.5F, 0, th), v(0.5F, 0, 0), v(0.5F, 1, 0), 0, 0, th, 1);
            if (k == n - 1) quad(pose, b, light, v(-0.5F, 1, 0), v(-0.5F, 1, th), v(0.5F, 1, th), v(0.5F, 1, 0), 0, 0, 1, th);
            ps.popPose();
        }
        @Override public AABB getRenderBoundingBox(RampBlock.Entity r) { return new AABB(r.getBlockPos()).inflate(12); }
        @Override public int getViewDistance() { return 128; }
        @Override public boolean shouldRenderOffScreen(RampBlock.Entity r) { return true; }
    }

    // ---------------------------------------------------------------- fogo dos motores

    /** Jatos atras das bocas acesas. at: canto da boca em relacao a camera; f: para onde sopra. */
    static void plume(Matrix4f m, VertexConsumer b, Vector3f center, Vector3f f, float power, float seed, double time) {
        float flick = 0.9F + 0.1F * Mth.sin((float) (time * 37 + seed * 5)) * Mth.sin((float) (time * 23 + seed));
        cone(m, b, center, f, 0.42F, 0.15F, 6.5F * power * flick, 0xFF7A20, 0.34F * power);
        cone(m, b, center, f, 0.26F, 0.04F, 3.6F * power * flick, 0xFFE0A0, 0.6F * power);
    }

    private static void cone(Matrix4f m, VertexConsumer b, Vector3f c, Vector3f f, float r0, float r1, float len, int rgb, float a) {
        Vector3f s = Math.abs(f.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0).cross(f).normalize(), u = new Vector3f(f).cross(s);
        float red = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, bl = (rgb & 255) / 255F;
        for (int i = 0; i < 4; i++) {
            Vector3f p = new Vector3f(i == 0 ? s : i == 1 ? u : i == 2 ? new Vector3f(s).negate() : new Vector3f(u).negate());
            Vector3f q = new Vector3f(i == 0 ? u : i == 1 ? new Vector3f(s).negate() : i == 2 ? new Vector3f(u).negate() : s);
            Vector3f a0 = new Vector3f(p).add(q).mul(r0).add(c), b0 = new Vector3f(p).sub(q).mul(r0).add(c);
            Vector3f a1 = new Vector3f(p).add(q).mul(r1).add(c).add(new Vector3f(f).mul(len)), b1 = new Vector3f(p).sub(q).mul(r1).add(c).add(new Vector3f(f).mul(len));
            b.addVertex(m, a0.x, a0.y, a0.z).setColor(red, g, bl, a);
            b.addVertex(m, b0.x, b0.y, b0.z).setColor(red, g, bl, a);
            b.addVertex(m, b1.x, b1.y, b1.z).setColor(red, g, bl, 0);
            b.addVertex(m, a1.x, a1.y, a1.z).setColor(red, g, bl, 0);
        }
    }
}
