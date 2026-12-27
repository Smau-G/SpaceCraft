package dev.spacecraft.client.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Desenha tudo que esta no ceu, de tras para frente e sem mexer na profundidade. As contas sao todas em eixos do espaco com a camera na
 * origem; por isso o quadro e o mesmo no chao de um mundo e no espaco, no instante da troca.
 */
public final class SkyRenderer {
    /** Tamanho angular de um pixel dos mapas e da grade das silhuetas. */
    private static final float TEXEL = 0.0078F, GRID = 0.0039F;
    private static RenderTarget layer, copy;

    record Seen(Body body, Vector3d dir, double dist) {
        double angle() { return Math.asin(Math.min(1, body.radius / dist)); }
    }

    private SkyRenderer() {}

    public static void render(SkyView view, Matrix4f modelView, Matrix4f projection, Camera camera) {
        if (!SkyShaders.ready()) return;
        if (warmed != SkyShaders.paste) warm(view, new Matrix4f(projection).mul(modelView));
        double w = SkyViews.strength(view);
        if (w <= 0) {
            Incursions.overVanilla(view, new Matrix4f(projection).mul(modelView).rotate(new Quaternionf(view.toLocal())));
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (w < 1) {
            layer = fit(layer, main);
            layer.bindWrite(true);
        }
        begin();
        paint(view, new Matrix4f(projection).mul(modelView).rotate(new Quaternionf(view.toLocal())));
        if (w < 1) {
            main.bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            ShaderInstance s = SkyShaders.paste;
            s.setSampler("Sky", layer);
            s.safeGetUniform("Alpha").set((float) w);
            cube(s, new Matrix4f(projection).mul(modelView));
        }
        end();
        if (view.overworld()) Incursions.overVanilla(view, new Matrix4f(projection).mul(modelView).rotate(new Quaternionf(view.toLocal())));
    }

    private static ShaderInstance warmed;

    /** O primeiro uso de cada shader trava o quadro enquanto o driver o prepara; aqui isso acontece ao entrar no mundo, e nao no meio da subida. */
    private static void warm(SkyView view, Matrix4f mat) {
        warmed = SkyShaders.paste;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        layer = fit(layer, main);
        layer.bindWrite(true);
        begin();
        paint(view, new Matrix4f(mat).rotate(new Quaternionf(view.toLocal())));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        SkyShaders.blackHole.setSampler("Scene", painted());
        for (ShaderInstance s : new ShaderInstance[]{SkyShaders.sun, SkyShaders.ring, SkyShaders.blackHole, SkyShaders.body}) cube(s, mat);
        copy = fit(copy, main);
        RenderSystem.disableBlend();
        SkyShaders.heat.setSampler("Scene", copy);
        SkyShaders.heat.setSampler("Depth", main.getDepthTextureId());
        SkyShaders.dissolve.setSampler("Sky", copy);
        cube(SkyShaders.heat, mat);
        cube(SkyShaders.dissolve, mat);
        main.bindWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        SkyShaders.paste.setSampler("Sky", layer);
        SkyShaders.paste.safeGetUniform("Alpha").set(0F);
        cube(SkyShaders.paste, mat);
        end();
    }

    static void begin() {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void end() {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.activeTexture(33984);
    }

    private static void paint(SkyView v, Matrix4f mat) {
        MapTexture.newFrame();
        MapTexture sky = BodyMaps.sky();
        ShaderInstance s = SkyShaders.background;
        s.setSampler("Map", sky.id());
        s.safeGetUniform("MapN").set((float) sky.activeSize());
        // embaixo de nuvem grossa, como a de Venus, nao se ve estrela nem planeta, nem de noite
        double open = v.ground() != null && v.ground().pressure() > 10 ? Noise3.step(250, 700, v.altitude()) : 1;
        s.safeGetUniform("Open").set((float) open);
        cube(s, mat);

        List<Seen> all = new ArrayList<>();
        Seen host = null;
        for (Body b : Incursions.bodies(v)) {
            if (b.kind == Body.Kind.BELT) continue;
            Vector3d d = new Vector3d(b.pos).sub(v.cam());
            double dist = Math.max(d.length(), b.radius * 1.00001);
            Seen q = new Seen(b, d.normalize(), dist);
            all.add(q);
            if (b.kind != Body.Kind.GAS_GIANT && b.kind != Body.Kind.STAR && AirLook.of(b).exists() && dist < b.radius * 4
                    && (host == null || dist - b.radius < host.dist - host.body.radius)) host = q;
        }
        all.sort(Comparator.comparingDouble((Seen q) -> q.dist).reversed());

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        s = SkyShaders.star;
        s.safeGetUniform("SkyMat").set(mat);
        s.safeGetUniform("Time").set((float) (v.seconds() % 7200));
        double inside = host == null ? 0 : 1 - Noise3.step(200, 900, AirLook.altitudeBlocks(host.body, host.dist));
        s.safeGetUniform("Twinkle").set((float) (0.45 * inside));
        s.safeGetUniform("Behind").set(0F);
        s.safeGetUniform("Open").set((float) open);
        s.apply();
        StarField.stars().bind();
        StarField.stars().draw();
        VertexBuffer.unbind();
        s.clear();

        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        // o buraco negro redesenha o fundo entortado, entao vem logo depois dele
        if (host != null) body(v, mat, host, null);
        for (Seen q : all) {
            if (q == host || open < 0.5 && q.body.kind != Body.Kind.STAR && q.body.kind != Body.Kind.BLACK_HOLE) continue;
            // tudo que esta mais longe ja foi pintado, entao tambem aparece dobrado
            if (q.body.kind == Body.Kind.BLACK_HOLE) { blackHole(v, mat, q); continue; }
            Seen before = host != null && q.dist > host.dist ? host : null;
            if (q.body.kind == Body.Kind.STAR) sun(v, mat, q, before);
            else {
                if (q.angle() > 0.0006) body(v, mat, q, before);
                if (q.angle() < 0.0045) dot(v, mat, q, before);
            }
        }
        Incursions.clash(v, mat);
        SkyExtras.paint(v, mat);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void host(ShaderInstance s, Seen h) {
        s.safeGetUniform("Behind").set(h == null ? 0F : 1F);
        if (h == null) { s.safeGetUniform("HostGeo").set(0F, 0F, 0F, 0F); return; }
        AirLook a = AirLook.of(h.body);
        Vector3d sun = AirLook.sunFrom(h.body);
        vec(s, "HostC", h.dir);
        s.safeGetUniform("HostGeo").set((float) (h.dist / h.body.radius), (float) ((h.dist - h.body.radius) / h.body.radius), a.scale(), 1F);
        s.safeGetUniform("HostAir").set(a.density(), a.haze(), AirLook.gain(AirLook.altitudeBlocks(h.body, h.dist)));
        s.safeGetUniform("HostTop").set(a.top());
        s.safeGetUniform("HostHor").set(a.horizon());
        s.safeGetUniform("HostNear").set(a.near());
        s.safeGetUniform("HostFar").set(a.far());
        vec(s, "HostSun", sun);
    }

    private static float grid(double angle) { return (float) (GRID * (1 - Noise3.step(0.25, 0.6, angle))); }

    private static Vector3f starLight(SkyView v) {
        int[] p = v.system().star().palette;
        return new Vector3f(1, 1, 1).lerp(AirLook.rgb(p[p.length - 1]), 0.22F);
    }

    /** Eixo de rotacao: so corpos sem chao sao tombados, porque o chao usa o norte do espaco. */
    static Vector3d axis(Body b) {
        if (b.landable()) return new Vector3d(0, 1, 0);
        return switch (b.id) {
            case "saturn" -> new Vector3d(0.38, 0.88, 0.28).normalize();
            case "uranus" -> new Vector3d(0.93, 0.22, 0.30).normalize();
            case "neptune" -> new Vector3d(-0.36, 0.88, 0.3).normalize();
            case "jupiter" -> new Vector3d(0.05, 1, 0.02).normalize();
            default -> b.kind == Body.Kind.GAS_GIANT ? new Vector3d(Noise3.rnd(1, 2, 3, (int) b.seed) - 0.5, 1, Noise3.rnd(3, 2, 1, (int) b.seed) - 0.5).normalize() : new Vector3d(0, 1, 0);
        };
    }

    static void body(SkyView v, Matrix4f mat, Seen q, Seen host) {
        Body b = q.body;
        ShaderInstance s = SkyShaders.body;
        double k = q.dist / b.radius, blocks = AirLook.altitudeBlocks(b, q.dist), spin = Frames.spin(b, v.dayTime());
        AirLook a = AirLook.of(b);
        MapTexture map = BodyMaps.of(b), clouds = BodyMaps.clouds(b);
        s.setSampler("Map", map.id());
        s.setSampler("Clouds", clouds == null ? map.id() : clouds.id());
        s.safeGetUniform("MapInfo").set((float) map.activeSize(), (float) map.activeLevels());
        vec(s, "BodyC", q.dir);
        s.safeGetUniform("BodyGeo").set((float) k, (float) (k - 1), grid(q.angle()), TEXEL);
        Matrix3f rot = new Matrix3f().rotateY((float) (-(spin % (2 * Math.PI))));
        Vector3d axis = axis(b);
        if (axis.y < 0.9999999) rot.mul(new Matrix3f().rotation(new Quaternionf().rotationTo((float) axis.x, (float) axis.y, (float) axis.z, 0, 1, 0)));
        s.safeGetUniform("BodyRot").set(rot);
        vec(s, "SunDir", AirLook.sunFrom(b));
        s.safeGetUniform("SunCol").set(starLight(v));
        s.safeGetUniform("Cities").set(b.earthLike() ? 1F : 0F);
        // nuvens so existem para quem esta acima delas
        float shown = clouds == null || !clouds.isReady() ? 0 : (float) Noise3.step(150, b.isEarth() ? 330 : 700, blocks);
        s.safeGetUniform("CloudGeo").set((float) (1 + 130 / b.surfaceRadius()), shown, 256F, (float) (v.dayTime() / 24000 * 0.22 % (2 * Math.PI)));
        GroundPatch.Ready patch = null;
        if (blocks < 6000 && b.landable()) {
            Vector3d g = Frames.toSurface(b, v.cam(), v.dayTime());
            patch = b.isEarth() ? GroundPatch.earth() : GroundPatch.of(b, g.x, g.z);
        }
        s.setSampler("Patch", patch == null ? map.id() : patch.texture());
        s.safeGetUniform("PatchGeo").set(patch == null ? 0 : (float) patch.dx(), patch == null ? 0 : (float) patch.dz(), (float) GroundPatch.SIZE * GroundPatch.CELL,
                patch == null ? 0 : (float) b.surfaceRadius());
        boolean rings = b.ringOut > 0;
        s.safeGetUniform("Ring").set((float) b.ringIn, (float) b.ringOut, !rings ? 0F : b.id.equals("uranus") ? 0.35F : 1F, 0F);
        vec(s, "RingN", axis);
        s.safeGetUniform("AirInfo").set(a.density(), a.haze(), AirLook.gain(blocks));
        s.safeGetUniform("AirX").set(a.scale());
        s.safeGetUniform("AirTop").set(a.top());
        s.safeGetUniform("AirHor").set(a.horizon());
        s.safeGetUniform("AirNear").set(a.near());
        s.safeGetUniform("AirFar").set(a.far());
        float low = b == v.ground() && !v.overworld() && a.exists() ? (float) (1 - Noise3.step(24, 90, v.altitude())) : 0;
        Vector3f mist = low > 0 ? mist(v, a, Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector()) : new Vector3f();
        s.safeGetUniform("Mist").set(mist.x, mist.y, mist.z, low);
        host(s, host);
        double reach = a.exists() ? Math.max(1 + 9 / a.scale(), clouds == null ? 1 : 1.06) : 1;
        billboard(s, mat, q, k <= reach ? 9 : Math.asin(reach / k));
        if (rings) {
            ShaderInstance r = SkyShaders.ring;
            vec(r, "BodyC", q.dir);
            r.safeGetUniform("BodyGeo").set((float) k, (float) (k - 1), grid(q.angle()), GRID);
            vec(r, "SunDir", AirLook.sunFrom(b));
            r.safeGetUniform("SunCol").set(starLight(v));
            r.safeGetUniform("Ring").set((float) b.ringIn, (float) b.ringOut, b.id.equals("uranus") ? 0.6F : 1F, b.seed % 97);
            vec(r, "RingN", axis);
            palette(r, b.palette);
            host(r, host);
            billboard(r, mat, q, k <= b.ringOut ? 9 : Math.asin(b.ringOut / k));
        }
    }

    /** Cor da nevoa que o chao real usa quando se olha para la. */
    static Vector3f mist(SkyView v, AirLook a, Vector3f look) {
        Vector3d sun = v.toLocal().transform(AirLook.sunFrom(v.ground()));
        double l = Math.max(1e-4, Math.hypot(look.x, look.z)), m = Math.max(1e-4, Math.hypot(sun.x, sun.z));
        return a.fog(SkyViews.sunHeight(v), (look.x * sun.x + look.z * sun.z) / l / m * Math.sqrt(Math.max(0, 1 - sun.y * sun.y)));
    }

    private static void palette(ShaderInstance s, int[] p) {
        s.safeGetUniform("ColDark").set(AirLook.rgb(p[0]));
        s.safeGetUniform("ColMid").set(AirLook.rgb(p[p.length / 2]));
        s.safeGetUniform("ColLight").set(AirLook.rgb(p[p.length - 1]));
    }

    private static void sun(SkyView v, Matrix4f mat, Seen q, Seen host) {
        ShaderInstance s = SkyShaders.sun;
        double k = q.dist / q.body.radius;
        vec(s, "BodyC", q.dir);
        s.safeGetUniform("BodyGeo").set((float) k, (float) (k - 1), GRID, TEXEL);
        palette(s, q.body.palette);
        s.safeGetUniform("Time").set((float) (v.seconds() % 7200));
        host(s, host);
        billboard(s, mat, q, q.angle() + 0.9);
    }

    private static void blackHole(SkyView v, Matrix4f mat, Seen q) {
        ShaderInstance s = SkyShaders.blackHole;
        s.setSampler("Scene", painted());
        s.safeGetUniform("Live").set(1F);
        MapTexture sky = BodyMaps.sky();
        double k = q.dist / q.body.radius, reach = Math.min(1.35, Math.atan(26 / k));
        s.setSampler("Map", sky.id());
        s.safeGetUniform("MapN").set((float) sky.activeSize());
        vec(s, "BodyC", q.dir);
        s.safeGetUniform("BodyGeo").set((float) k, (float) (k - 1), GRID * 0.75F, TEXEL);
        vec(s, "RingN", new Vector3d(0.10, 0.99, 0.06).normalize());
        s.safeGetUniform("Disk").set(2.3F, 11F * Incursions.diskGrowth(q.body()));
        s.safeGetUniform("Edge").set((float) Math.cos(reach));
        s.safeGetUniform("Time").set((float) (v.seconds() % 7200));
        billboard(s, mat, q, reach);
    }

    /** Longe demais para ser disco: um ponto quadrado que nunca some. */
    static void dot(SkyView v, Matrix4f mat, Seen q, Seen host) {
        ShaderInstance s = SkyShaders.star;
        s.safeGetUniform("SkyMat").set(mat);
        s.safeGetUniform("Twinkle").set(0F);
        host(s, host);
        float a = (float) (1 - Noise3.step(0.0025, 0.0045, q.angle()));
        int c = q.body.palette[q.body.palette.length - 1];
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        StarField.quad(b, q.dir, 0, 0, 0.0036, 0.0036, c, a, 0, 0);
        s.apply();
        BufferUploader.draw(b.buildOrThrow());
        s.clear();
    }

    private static void billboard(ShaderInstance s, Matrix4f mat, Seen q, double angle) {
        if (angle > 1.15) { cube(s, mat); return; }
        double t = Math.tan(angle) * 1.02 + 2 * GRID;
        Vector3d e = StarField.side(q.dir), u = new Vector3d(q.dir).cross(e);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        int[] sx = {-1, 1, 1, -1}, sy = {-1, -1, 1, 1};
        for (int i = 0; i < 4; i++) {
            double x = t * sx[i], y = t * sy[i];
            b.addVertex((float) (q.dir.x + e.x * x + u.x * y), (float) (q.dir.y + e.y * x + u.y * y), (float) (q.dir.z + e.z * x + u.z * y));
        }
        s.safeGetUniform("SkyMat").set(mat);
        s.apply();
        BufferUploader.draw(b.buildOrThrow());
        s.clear();
    }

    static void cube(ShaderInstance s, Matrix4f mat) {
        s.safeGetUniform("SkyMat").set(mat);
        s.apply();
        StarField.cube().bind();
        StarField.cube().draw();
        VertexBuffer.unbind();
        s.clear();
    }

    static void vec(ShaderInstance s, String n, Vector3d v) { s.safeGetUniform(n).set((float) v.x, (float) v.y, (float) v.z); }

    /** Um efeito de tela inteira, com dir saindo da camera nos eixos do mundo. */
    static void pass(ShaderInstance s, Matrix4f mat) {
        begin();
        cube(s, mat);
        end();
    }

    private static RenderTarget scene;

    /** Copia do que ja foi pintado neste quadro, para os efeitos que dobram a luz. */
    static RenderTarget painted() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        int from = org.lwjgl.opengl.GL11.glGetInteger(36006);
        scene = fit(scene, main);
        GlStateManager._glBindFramebuffer(36008, from);
        GlStateManager._glBindFramebuffer(36009, scene.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, scene.width, scene.height, 16384, 9728);
        GlStateManager._glBindFramebuffer(36160, from);
        return scene;
    }

    static RenderTarget fit(RenderTarget t, RenderTarget main) {
        if (t == null) return new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        if (t.width != main.width || t.height != main.height) t.resize(main.width, main.height, Minecraft.ON_OSX);
        return t;
    }

    /** Guarda o ceu pronto antes do chao ser desenhado. */
    static void keepCopy(SkyView v) {
        if (!dissolves(v)) return;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        copy = fit(copy, main);
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384, 9728);
        main.bindWrite(true);
    }

    static boolean dissolves(SkyView v) {
        return v.ground() != null && v.altitude() > (v.overworld() ? SkyViews.BLEND_LOW : 24) && v.altitude() < 1400;
    }

    private static RenderTarget solid;

    /** Copia a profundidade do que ja foi desenhado: o shader precisa saber a que distancia cada ponto esta de verdade. */
    private static int solidDepth() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (solid == null) solid = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        else if (solid.width != main.width || solid.height != main.height) solid.resize(main.width, main.height, Minecraft.ON_OSX);
        // os dois precisam do mesmo formato para a copia valer
        if (main.isStencilEnabled() && !solid.isStencilEnabled()) solid.enableStencil();
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, solid.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, solid.width, solid.height, 256, 9728);
        main.bindWrite(true);
        return solid.getDepthTextureId();
    }

    /** Depois do chao solido e antes de criaturas e naves: a borda dos chunks se desfaz no globo pintado. */
    static void dissolve(SkyView v, Matrix4f modelView, Matrix4f projection, Camera camera, float renderDistance) {
        if (copy == null || !dissolves(v)) return;
        // conta do chao de verdade: num planalto a altitude do mundo ja passa de 24 com os pes no chao, e o globo cobria casas e bichos
        double above = v.altitude();
        if (!v.overworld() && dev.spacecraft.core.Surface.of(v.ground()) instanceof dev.spacecraft.core.terrain.Terrain g) {
            var c = camera.getPosition();
            above = Math.min(above, c.y - g.height(c.x - v.ground().originX(), c.z - v.ground().originZ()));
        }
        double end = (renderDistance - 14) * (1 - Noise3.step(380, 1080, above)), in = v.overworld() ? Noise3.step(150, 300, above) : Noise3.step(24, 60, above);
        if (in <= 0) return;
        int depth = solidDepth();
        begin();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(519);
        RenderSystem.depthMask(true);
        ShaderInstance s = SkyShaders.dissolve;
        s.setSampler("Sky", copy);
        s.setSampler("Solid", depth);
        s.safeGetUniform("Ground").set((float) v.altitude(), (float) (end - 72), (float) end + 0.01F, (float) in);
        s.safeGetUniform("CamCell").set((float) (camera.getPosition().x % 4096), (float) (camera.getPosition().z % 4096));
        cube(s, new Matrix4f(projection).mul(modelView));
        end();
    }
}
