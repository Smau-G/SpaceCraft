package dev.spacecraft.habitat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.ship.JetDust;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.habitat.Course;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.HabitatContent;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.part.EngineBlock;
import dev.spacecraft.ship.ModShips;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** Fogo dos motores, a poeira que ele levanta e a cortina de poeira que cobre as janelas quando a nave troca de lugar. */
final class ShipSmoke {
    private static final ResourceLocation DUST = SpaceCraft.id("textures/environment/ship_dust.png");
    private static final int EARTH = 0x8E8068;

    private record Mouth(Vector3f at, Direction way) {}
    private static final Map<UUID, List<Mouth>> MOUTHS = new HashMap<>();
    private static final Map<UUID, Integer> SOIL = new HashMap<>();

    private ShipSmoke() {}

    /** Guarda onde estao as bocas livres, olhando os blocos. */
    static void remember(ClientLevel l, Habitat h) {
        if (!l.hasChunkAt(h.min) || !l.hasChunkAt(h.min.offset(h.size))) return;
        List<Mouth> all = new ArrayList<>();
        int sx = h.size.getX(), sz = h.size.getZ();
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            if (h.inner.get(i)) continue;
            int x = i % sx, z = i / sx % sz, y = i / (sx * sz);
            BlockPos p = h.min.offset(x, y, z);
            BlockState s = l.getBlockState(p);
            if (!s.is(HabitatContent.ENGINE.get())) continue;
            Direction d = s.getValue(EngineBlock.FACING);
            if (l.getBlockState(p.relative(d)).getBlock() instanceof EngineBlock) continue;
            all.add(new Mouth(new Vector3f(x + 0.5F + d.getStepX() * 0.5F, y + 0.5F + d.getStepY() * 0.5F, z + 0.5F + d.getStepZ() * 0.5F), d));
        }
        if (!all.isEmpty()) MOUTHS.put(h.id, all);
        if (!h.leg.kind().aloft()) {
            BlockState ground = l.getBlockState(h.min.offset(sx / 2, -1, sz / 2));
            if (!ground.isAir()) SOIL.put(h.id, JetDust.soil(ground));
        }
    }

    private static int soil(Habitat h) {
        if (h.leg.kind() == Leg.Kind.DESCENT) {
            Body b = dev.spacecraft.core.Universe.SOL.body(h.leg.from());
            if (b.isEarth()) return EARTH;
            Vector3d u = Course.under(b, h.leg.planeB());
            int c = Surface.of(b).color(u.x, u.z);
            SOIL.put(h.id, c);
            return c;
        }
        return SOIL.getOrDefault(h.id, EARTH);
    }

    /** m leva do canto minimo da nave para a tela. */
    static void fire(Habitat h, Course.Fix f, Matrix4f m) {
        if (f.main() < 0.03 && f.lift() < 0.03) return;
        List<Mouth> all = MOUTHS.get(h.id);
        if (all == null) return;
        Direction back = h.front.getOpposite();
        double t = Util.getMillis() / 1000.0;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean any = false;
        for (Mouth o : all) {
            float k = (float) (o.way == back ? f.main() : o.way == Direction.DOWN ? f.lift() : 0);
            if (k < 0.03F) continue;
            any = true;
            ShipFx.plume(m, b, o.at, o.way.step(), k * (o.way == Direction.DOWN ? 0.6F : 1), o.at.x * 3 + o.at.y * 7, t);
        }
        var mesh = b.build();
        if (any && mesh != null) with(new Matrix4f(), () -> BufferUploader.drawWithShader(mesh));
        end();
    }

    private static void with(Matrix4f mv, Runnable r) {
        var st = RenderSystem.getModelViewStack();
        st.pushMatrix();
        st.identity().mul(mv);
        RenderSystem.applyModelViewMatrix();
        r.run();
        st.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void end() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static Vector3d sunFrom(dev.spacecraft.core.Body b) {
        return new Vector3d(b.system.star().pos).sub(b.pos).normalize();
    }

    private static float veil;

    private static final net.minecraft.resources.ResourceLocation FIRE = dev.spacecraft.SpaceCraft.id("textures/environment/ship_fire.png");

    /** O ar em chamas em volta do casco durante a descida, visto pelas janelas; sobe rapido e e mais forte embaixo e na frente. */
    static void plasma(Habitat h, Course.Fix f, RenderLevelStageEvent e, Vec3 cam) {
        float k = (float) f.heat();
        if (k < 0.02F) return;
        double t = Util.getMillis() / 1000.0;
        k *= 0.88F + 0.12F * (float) Math.sin(t * 23) * (float) Math.sin(t * 13.7);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, FIRE);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float x = (float) (h.min.getX() - cam.x), y = (float) (h.min.getY() - cam.y), z = (float) (h.min.getZ() - cam.z);
        for (int i = 0; i < 3; i++) {
            float o = 0.6F + i * 1.3F, a = k * (0.75F - 0.18F * i);
            shell(b, x - o, y - o, z - o, x + h.size.getX() + o, y + h.size.getY() + o, z + h.size.getZ() + o, (float) (t * (i - 1) * 0.6 % 4), (float) (t * (9 + 5 * i) % 4), 1, 0.95F - 0.12F * i, 0.9F - 0.2F * i, a, false);
        }
        with(e.getModelViewMatrix(), () -> BufferUploader.drawWithShader(b.buildOrThrow()));
        RenderSystem.defaultBlendFunc();
        end();
    }

    /** Camadas de poeira em volta do casco, vistas so de dentro: escondem o instante em que o chao troca. */
    static void curtain(Habitat h, Course.Fix f, RenderLevelStageEvent e, Vec3 cam) {
        // enquanto os chunks de fora nao chegam, a poeira nao abre
        veil = HabitatClient.waiting(h) ? 1 : Math.max(0, veil - 0.012F);
        float k = Math.max((float) f.dust(), veil * veil * (3 - 2 * veil));
        if (k <= 0.004F) return;
        int c = soil(h);
        float light = 0.55F + 0.45F * (float) (f.body() == null ? 1 : Math.clamp(sunFrom(f.body()).dot(new Vector3d(f.pos()).sub(f.body().pos).normalize()) * 3 + 0.2, 0.1, 1));
        float r = (0.25F + 0.75F * (c >> 16 & 255) / 255F) * light, g = (0.25F + 0.75F * (c >> 8 & 255) / 255F) * light, bl = (0.25F + 0.75F * (c & 255) / 255F) * light;
        double t = Util.getMillis() / 1000.0;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, DUST);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float x = (float) (h.min.getX() - cam.x), y = (float) (h.min.getY() - cam.y), z = (float) (h.min.getZ() - cam.z);
        for (int i = 3; i >= 0; i--) {
            float o = 0.4F + i * 0.9F, dim = 0.72F + 0.09F * (3 - i), sx = (float) (t * (0.5 + 0.35 * i) % 4), sy = (float) (t * (0.9 + 0.5 * i) % 4);
            // a de fora fecha tudo quando a poeira esta no maximo
            for (int pass = i == 3 ? 0 : 1; pass < 2; pass++)
                shell(b, x - o, y - o, z - o, x + h.size.getX() + o, y + h.size.getY() + o, z + h.size.getZ() + o, sx, sy, r * dim, g * dim, bl * dim, k, pass == 0);
        }
        with(e.getModelViewMatrix(), () -> BufferUploader.drawWithShader(b.buildOrThrow()));
        end();
    }

    private static void shell(BufferBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float s, float t, float r, float g, float bl, float k, boolean solid) {
        // textura de 4 blocos, 16 px por bloco; a parte solida usa um unico ponto claro dela
        float a = solid ? Math.min(1, k * 1.15F) : k, w = (x1 - x0) / 4, h = (y1 - y0) / 4, d = (z1 - z0) / 4;
        float[][] f = {{x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, w, h}, {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, w, h}, {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, d, h},
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, d, h}, {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, w, d}, {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, w, d}};
        for (float[] q : f) for (int i = 0; i < 4; i++) {
            float u = (i == 1 || i == 2 ? q[12] : 0) + s / 4, v = (i >= 2 ? -q[13] : 0) + t / 4;
            if (solid) { u = SOLID_U; v = SOLID_V; }
            b.addVertex(q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).setUv(u, v).setColor(r, g, bl, a);
        }
    }
    /** Um ponto da textura com opacidade cheia; o script da textura garante que ele existe. */
    private static final float SOLID_U = 0.5F / 64, SOLID_V = 0.5F / 64;

    /** Nuvem no chao em volta da nave, para quem esta fora. */
    static void tick(ClientLevel l, Habitat h, Course.Fix f) {
        if (h.dim == l.dimension() && l.getGameTime() % 40 == 0) remember(l, h);
        Leg.Kind k = h.leg.kind();
        if (f.body() == null || f.lift() < 0.1 || k != Leg.Kind.IGNITION && k != Leg.Kind.ASCENT && k != Leg.Kind.DESCENT) return;
        var cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        boolean earth = l.dimension() == net.minecraft.world.level.Level.OVERWORLD;
        Body here = earth ? dev.spacecraft.core.Universe.SOL.body("earth") : dev.spacecraft.core.Universe.surfaceAt(cam.x, cam.z);
        if (here != f.body()) return;
        Vector3d u = Course.under(here, k == Leg.Kind.DESCENT ? h.leg.planeB() : h.leg.planeA()).add(earth ? h.anchor.getX() : here.originX(), 0, earth ? h.anchor.getZ() : here.originZ());
        if (cam.distanceToSqr(u.x, cam.y, u.z) > 160 * 160 || !l.hasChunkAt(BlockPos.containing(u.x, 0, u.z))) return;
        double low = f.altitude() + here.baseY() - (k == Leg.Kind.DESCENT ? h.leg.altB() : h.leg.altA()), force = f.lift() * (1 - Math.max(0, low) / 60);
        if (force <= 0) return;
        int c = soil(h), dust = 0xFF000000 | (int) (70 + 0.72 * (c >> 16 & 255)) << 16 | (int) (70 + 0.72 * (c >> 8 & 255)) << 8 | (int) (70 + 0.72 * (c & 255));
        var r = l.random;
        int n = (int) (force * Math.min(90, 14 + (h.size.getX() + h.size.getZ()) * 0.7));
        for (int i = 0; i < n; i++) {
            // sai da borda da nave para fora
            double a = r.nextDouble() * Math.PI * 2, ca = Math.cos(a), sa = Math.sin(a), hx = h.size.getX() / 2.0, hz = h.size.getZ() / 2.0, e = Math.min(hx / Math.max(1e-3, Math.abs(ca)), hz / Math.max(1e-3, Math.abs(sa)));
            double near = k == Leg.Kind.IGNITION ? 1.02 : 0.7, px = u.x + ca * e * (near + 0.4 * r.nextDouble()), pz = u.z + sa * e * (near + 0.4 * r.nextDouble()), sp = force * (0.5 + r.nextDouble() * 0.9);
            int gy = l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(px), (int) Math.floor(pz));
            if (gy > h.min.getY() + 3 && k == Leg.Kind.IGNITION) gy = h.min.getY();
            l.addParticle(ColorParticleOption.create(ModShips.JET_DUST.get(), dust), px, gy + 0.3 + r.nextDouble(), pz, ca * sp, here.pressure() > 0.001 ? 0.05 + r.nextDouble() * 0.14 : r.nextDouble() * 0.04, sa * sp);
        }
    }
}
