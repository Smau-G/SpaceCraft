package dev.spacecraft.client.flight;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.ship.ShipDraw;
import dev.spacecraft.client.dev.Film;
import dev.spacecraft.net.Net;
import dev.spacecraft.ship.ModShips;
import dev.spacecraft.ship.ShipClientHooks;
import dev.spacecraft.ship.ShipEntity;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
final class FlightEvents {
    private static final Set<ResourceLocation> HIDDEN = Set.of(VanillaGuiLayers.CROSSHAIR, VanillaGuiLayers.HOTBAR, VanillaGuiLayers.EXPERIENCE_BAR,
            VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.JUMP_METER, VanillaGuiLayers.SELECTED_ITEM_NAME, VanillaGuiLayers.OVERLAY_MESSAGE);
    private static long last;

    @SubscribeEvent static void tick(ClientTickEvent.Post e) { if (!Minecraft.getInstance().isPaused()) FlightClient.tick(); }

    @SubscribeEvent static void frame(RenderFrameEvent.Pre e) {
        long now = Util.getNanos();
        double dt = Film.on() ? Film.STEP : (now - last) / 1e9;
        last = now;
        Minecraft mc = Minecraft.getInstance();
        FlightClient f = FlightClient.get();
        if (f != null && mc.level != null && mc.player != null && !mc.isPaused()) f.frame(dt);
    }

    @SubscribeEvent static void clone(ClientPlayerNetworkEvent.Clone e) {
        FlightClient f = FlightClient.get();
        if (f != null) f.levelChanged(e.getOldPlayer(), e.getNewPlayer());
    }

    @SubscribeEvent static void out(ClientPlayerNetworkEvent.LoggingOut e) { FlightClient.stop(); }

    @SubscribeEvent static void fov(ViewportEvent.ComputeFov e) {
        FlightClient f = FlightClient.get();
        if (f != null && e.usedConfiguredFov()) e.setFOV(Math.min(120, e.getFOV() + f.fov * Minecraft.getInstance().options.fovEffectScale().get()));
        if (e.usedConfiguredFov()) FlightHud.fov = e.getFOV();
    }

    @SubscribeEvent static void hand(RenderHandEvent e) { if (FlightClient.get() != null) e.setCanceled(true); }

    @SubscribeEvent static void player(RenderPlayerEvent.Pre e) {
        if (e.getEntity().getVehicle() instanceof ShipEntity && !ShipDraw.drawingPilot) e.setCanceled(true);
        if (e.getEntity() == Minecraft.getInstance().player && FlightClient.get() != null && !ShipDraw.drawingPilot) e.setCanceled(true);
    }

    @SubscribeEvent static void gui(RenderGuiLayerEvent.Pre e) { if (FlightClient.get() != null && HIDDEN.contains(e.getName())) e.setCanceled(true); }

    /** A nave do piloto sai daqui e nao da entidade: posicao do proprio quadro, e existe mesmo sem entidade. */
    @SubscribeEvent static void ship(RenderLevelStageEvent e) {
        FlightClient f = FlightClient.get();
        if (f == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = new PoseStack();
        ps.translate(f.pos.x - cam.x, f.pos.y + f.spec.pivot() - cam.y, f.pos.z - cam.z);
        // no alto e no espaco nada faz sombra: nao espera a luz dos chunks novos, que chega alguns quadros depois da troca
        int light = f.altitude() > 400 ? LightTexture.pack(0, 15) : LevelRenderer.getLightColor(mc.level, BlockPos.containing(f.pos.x, f.pos.y + 2, f.pos.z));
        var buf = mc.renderBuffers().bufferSource();
        ShipDraw.draw(f.spec, f.parts, ps, buf, f.rot, f.pose(), light, f.cockpit() || !f.seated() ? null : mc.player);
        buf.endBatch();
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            for (var t : ModShips.TYPES.values()) e.registerEntityRenderer(t.get(), dev.spacecraft.client.ship.ShipRenderer::new);
            ShipClientHooks.soil = dev.spacecraft.client.ship.JetDust::soil;
            ShipClientHooks.steered = s -> FlightClient.get() != null && FlightClient.get().steers(s);
            ShipClientHooks.local = s -> FlightClient.get() != null && FlightClient.get().isLocal(s);
            Net.onEarth = m -> dev.spacecraft.client.sky.EarthMap.set(m.rgb());
            Net.onArm = FlightClient::arm;
            Net.onCorrect = FlightClient::correct;
        }
        @SubscribeEvent static void particles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) { e.registerSpriteSet(ModShips.JET_DUST.get(), dev.spacecraft.client.ship.JetDust.Provider::new); }
        @SubscribeEvent static void keys(RegisterKeyMappingsEvent e) { e.register(Keys.FREE_LOOK); }
        @SubscribeEvent static void layers(RegisterGuiLayersEvent e) { e.registerAboveAll(SpaceCraft.id("flight"), FlightHud::draw); }
    }
}
