package dev.spacecraft.client.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3d;

/** O horizonte que treme de calor. O mundo diz a forca em heat_haze; lava, fogo e motores ligados fazem o deles por perto. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class HeatHaze {
    private static final int REACH = 18, MOST = 3;

    private static final class Source {
        final BlockPos at;
        float power;
        boolean dying;
        Source(BlockPos at) { this.at = at; }
    }

    private static final List<Source> SOURCES = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static ClientLevel level;
    private static RenderTarget copy;
    private static double ambient;

    private HeatHaze() {}

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (mc.level != level) { level = mc.level; SOURCES.clear(); ambient = 0; }
        if (level == null) return;
        Camera cam = mc.gameRenderer.getMainCamera();
        ambient += (want(cam) - ambient) * 0.03;
        BlockPos c = cam.getBlockPosition();
        SOURCES.removeIf(s -> {
            if (!s.at.closerThan(c, REACH + 6) || RANDOM.nextInt(10) == 0 && !hot(s.at)) s.dying = true;
            s.power = Math.clamp(s.power + (s.dying ? -0.06F : 0.06F), 0, 1);
            return s.dying && s.power == 0;
        });
        // amostras soltas em vez de varrer tudo: em um segundo a lava por perto ja apareceu
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 120 && SOURCES.size() < MOST; i++) {
            p.set(c.getX() + RANDOM.nextInt(REACH * 2) - REACH, c.getY() + RANDOM.nextInt(16) - 11, c.getZ() + RANDOM.nextInt(REACH * 2) - REACH);
            if (hot(p) && SOURCES.stream().noneMatch(s -> s.at.closerThan(p, 6))) SOURCES.add(new Source(p.immutable()));
        }
    }

    private static boolean hot(BlockPos p) {
        BlockState s = level.getBlockState(p);
        boolean fire = s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES) && s.getValue(CampfireBlock.LIT);
        return fire && level.getBlockState(p.above()).isAir();
    }

    private static double want(Camera cam) {
        BlockPos c = cam.getBlockPosition();
        if (level.dimension() == Level.NETHER) return 0.6;
        if (level.dimension() == Level.OVERWORLD) {
            // deserto e savana ao sol forte, a ceu aberto
            float t = level.getBiome(c).value().getBaseTemperature();
            if (t < 1.5F || level.isRaining()) return 0;
            double noon = Noise3.step(0.45, 0.95, Math.cos(level.getSunAngle(1)));
            return 0.42 * noon * (c.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ()) - 1 ? 1 : 0.2);
        }
        SkyView v = SkyViews.current(cam, 1);
        Body b = v == null ? null : v.ground();
        if (b == null || b.def == null || !b.def.json.has("heat_haze")) return 0;
        var h = b.def.json.getAsJsonObject("heat_haze");
        double day = h.has("when") && h.get("when").getAsString().equals("sempre") ? 1 : Noise3.step(0.05, 0.4, SkyViews.sunHeight(v));
        return h.get("strength").getAsDouble() * day * (1 - Noise3.step(60, 260, v.altitude()));
    }

    @SubscribeEvent static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || SkyShaders.heat == null || level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        Matrix4f src = new Matrix4f().zero();
        int n = 0;
        FlightClient f = FlightClient.get();
        if (f != null && !f.cockpit()) {
            // atras dos bocais principais, ou embaixo da nave parada com os motores ligados
            double main = Math.min(1, f.main) * f.air(), lift = Math.min(1, f.vertical);
            Vector3d at = main > lift ? f.nozzle(1.2) : new Vector3d(f.pos.x, f.pos.y + 0.2, f.pos.z);
            double k = Math.max(main, lift * f.air());
            if (k > 0.05) src.setColumn(n++, new org.joml.Vector4f((float) (at.x - cam.x), (float) (at.y - cam.y), (float) (at.z - cam.z), (float) k * 0.9F));
        }
        for (Source s : SOURCES) if (n < 4 && s.power > 0) src.setColumn(n++, new org.joml.Vector4f((float) (s.at.getX() + 0.5 - cam.x), (float) (s.at.getY() + 1 - cam.y), (float) (s.at.getZ() + 0.5 - cam.z), s.power * 0.55F));
        if (n == 0 && ambient < 0.01) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        copy = SkyRenderer.fit(copy, main);
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384, 9728);
        main.bindWrite(true);
        ShaderInstance s = SkyShaders.heat;
        s.setSampler("Scene", copy);
        s.setSampler("Depth", main.getDepthTextureId());
        Matrix4f p = e.getProjectionMatrix();
        s.safeGetUniform("Sources").set(src);
        s.safeGetUniform("Lens").set(p.m22(), p.m32(), (float) ambient, (float) (net.minecraft.Util.getMillis() % 3_600_000 / 1000.0));
        s.safeGetUniform("Mist").set(Math.min(190F, mc.options.getEffectiveRenderDistance() * 16 * 0.8F));
        SkyRenderer.pass(s, new Matrix4f(p).mul(e.getModelViewMatrix()));
    }
}
