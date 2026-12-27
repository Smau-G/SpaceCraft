package dev.spacecraft.client.sky;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.SpaceCraft;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** Liga o ceu ao jogo. */
public final class SkyHooks {
    private SkyHooks() {}

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent
        static void shaders(RegisterShadersEvent e) throws IOException { SkyShaders.register(e); }

        @SubscribeEvent
        static void effects(RegisterDimensionSpecialEffectsEvent e) { e.register(SpaceCraft.id("cosmos"), new Cosmos()); }
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Frame {
        @SubscribeEvent
        static void stage(RenderLevelStageEvent e) {
            Minecraft mc = Minecraft.getInstance();
            boolean sky = e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY;
            if (!sky && e.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || mc.level == null) return;
            if (blind(e.getCamera())) return;
            SkyView v = SkyViews.current(e.getCamera(), e.getPartialTick().getGameTimeDeltaPartialTick(false));
            if (v == null) return;
            if (!sky) {
                // dentro da nave habitavel os blocos sao a propria nave: nada se desfaz no globo
                if (dev.spacecraft.habitat.client.HabitatClient.inside(e.getCamera().getPosition())) return;
                SkyRenderer.dissolve(v, e.getModelViewMatrix(), e.getProjectionMatrix(), e.getCamera(), mc.options.getEffectiveRenderDistance() * 16);
                return;
            }
            if (mc.level.dimension() == Level.OVERWORLD) {
                GroundPatch.learn(mc.level, e.getCamera().getPosition().x, e.getCamera().getPosition().z);
                SkyRenderer.render(v, e.getModelViewMatrix(), e.getProjectionMatrix(), e.getCamera());
            }
            SkyRenderer.keepCopy(v);
        }

        /** Pinta os mapas assim que o jogador entra, na ordem em que ele vai ve-los, e nao quando a nave ja esta la. */
        @SubscribeEvent
        static void join(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn e) {
            BodyMaps.sky();
            var sol = dev.spacecraft.core.Universe.SOL;
            for (String id : new String[] {"earth", "moon", "mars"}) { BodyMaps.of(sol.body(id)); BodyMaps.clouds(sol.body(id)); }
            sol.bodies.forEach(b -> { if (b.kind != dev.spacecraft.core.Body.Kind.BELT && b.kind != dev.spacecraft.core.Body.Kind.STAR) { BodyMaps.of(b); BodyMaps.clouds(b); } });
        }

        @SubscribeEvent
        static void chunk(ChunkEvent.Load e) {
            if (e.getLevel() instanceof ClientLevel l) GroundPatch.chunkLoaded(l, e.getChunk().getPos());
        }

        @SubscribeEvent
        static void fogColor(ViewportEvent.ComputeFogColor e) {
            if (sunken(e.getCamera())) {
                // o jogo clareia a agua ate o azul puro; no mar fechado a cor certa e quase preta
                e.setRed(0.012F); e.setGreen(0.035F); e.setBlue(0.085F);
                return;
            }
            if (e.getCamera().getFluidInCamera() != FogType.NONE || blind(e.getCamera())) return;
            SkyView v = SkyViews.current(e.getCamera(), (float) e.getPartialTick());
            if (v == null) return;
            float w = (float) SkyViews.strength(v);
            if (w <= 0) return;
            Vector3f c = new Vector3f();
            if (v.ground() != null && AirLook.of(v.ground()).exists()) {
                c = SkyRenderer.mist(v, AirLook.of(v.ground()), e.getCamera().getLookVector());
            }
            e.setRed(e.getRed() + (c.x - e.getRed()) * w);
            e.setGreen(e.getGreen() + (c.y - e.getGreen()) * w);
            e.setBlue(e.getBlue() + (c.z - e.getBlue()) * w);
        }

        @SubscribeEvent
        static void fog(ViewportEvent.RenderFog e) {
            if (e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || blind(e.getCamera())) return;
            SkyView v = SkyViews.current(e.getCamera(), (float) e.getPartialTick());
            if (v == null) return;
            if (v.overworld()) {
                double w = SkyViews.strength(v);
                if (w <= 0) return;
                // a nevoa recua depressa: quem esconde a borda dos chunks la em cima e o globo pintado
                float k = (float) (1 + 40 * w * w + 3 * w);
                e.scaleNearPlaneDistance(k);
                e.scaleFarPlaneDistance(k);
            } else if (v.ground() == null || dev.spacecraft.habitat.client.HabitatClient.aloft(e.getCamera().getPosition()) != null || !AirLook.of(v.ground()).exists()) {
                e.setNearPlaneDistance(1e8F);
                e.setFarPlaneDistance(2e8F);
            } else {
                double end = v.ground().def == null ? 400 : v.ground().def.fogEndBlocks, a = Math.max(0, v.altitude()) / 160;
                end = Math.min(end, e.getFarPlaneDistance() * 1.15) * (1 + 3 * a * a);
                e.setNearPlaneDistance((float) (end * Math.min(0.9, 0.12 + a * 0.3)));
                e.setFarPlaneDistance((float) end);
            }
            e.setCanceled(true);
        }
    }

    /** Mergulhado debaixo de gelo ou pedra: nao ha ceu, so a cor da agua. */
    private static boolean sunken(Camera c) {
        Minecraft mc = Minecraft.getInstance();
        return c.getFluidInCamera() == FogType.WATER && mc.level != null && mc.level.dimension() != Level.OVERWORLD && mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, c.getBlockPosition()) == 0;
    }

    private static boolean blind(Camera c) {
        return c.getFluidInCamera() == FogType.LAVA || c.getFluidInCamera() == FogType.POWDER_SNOW
                || c.getEntity() instanceof LivingEntity l && (l.hasEffect(MobEffects.BLINDNESS) || l.hasEffect(MobEffects.DARKNESS));
    }

    /** 1 = nuvens do vanilla inteiras, 0 = escondidas. Usado pelo mixin. */
    public static float vanillaClouds() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return 1;
        SkyView v = SkyViews.current(mc.gameRenderer.getMainCamera(), 1);
        return v == null || !v.overworld() ? 1 : (float) (1 - Noise3.step(170, 420, v.altitude()));
    }

    /** O cosmos inteiro: espaco e todos os mundos. */
    static final class Cosmos extends DimensionSpecialEffects {
        Cosmos() { super(Float.NaN, false, SkyType.NONE, false, false); }

        @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return Vec3.ZERO; }
        @Override public boolean isFoggyAt(int x, int z) { return false; }
        @Override public float[] getSunriseColor(float time, float partial) { return null; }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f modelView, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
            SkyView v = SkyViews.current(camera, partial);
            if (sunken(camera)) return true;
            if (v != null && !blind(camera)) SkyRenderer.render(v, modelView, projection, camera);
            return true;
        }

        @Override
        public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack pose, double x, double y, double z, Matrix4f modelView, Matrix4f projection) { return true; }
        @Override
        public boolean renderSnowAndRain(ClientLevel level, int ticks, float partial, LightTexture light, double x, double y, double z) { return true; }
        @Override
        public boolean tickRain(ClientLevel level, int ticks, Camera camera) { return true; }

        @Override
        public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float flicker, float skyLight, int block, int sky, Vector3f out) {
            SkyView v = SkyViews.current(Minecraft.getInstance().gameRenderer.getMainCamera(), partial);
            if (v == null) return;
            double h = SkyViews.sunHeight(v), s = LightTexture.getBrightness(level.dimensionType(), sky);
            AirLook air = v.ground() == null ? null : AirLook.of(v.ground());
            boolean open = air != null && air.exists();
            double day = air == null ? 1 : open ? Noise3.clamp(h * 2 + 0.2) * 0.86 + 0.14 : Noise3.clamp(h * 3.2 + 0.05) * 0.92 + 0.08;
            // sem ar a sombra e mais funda: a luz do ceu nao se espalha
            if (!open) s = s * (0.45 + 0.55 * s);
            Vector3f c = new Vector3f((float) day, (float) day, 1).lerp(new Vector3f(1, 1, 1), 0.35F).mul((float) (s * day));
            if (open) {
                double low = Math.exp(-Math.pow((h - 0.06) / 0.16, 2)) * 0.45;
                c.mul(new Vector3f(1, 1, 1).lerp(air.near(), (float) low)).mul(new Vector3f(1.04F, 1.04F, 1.04F).lerp(air.horizon(), 0.14F));
            }
            float b = LightTexture.getBrightness(level.dimensionType(), block) * flicker;
            out.set(b, b * ((b * 0.6F + 0.4F) * 0.6F + 0.4F), b * (b * b * 0.6F + 0.4F)).add(c).lerp(new Vector3f(0.75F, 0.75F, 0.75F), 0.015F);
        }
    }
}
