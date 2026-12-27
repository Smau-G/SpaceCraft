package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.Boarding;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.client.ship.ShipModel;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.HangarNet;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.hangar.PartItems;
import dev.spacecraft.hangar.ShipArms;
import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.hangar.ShipStats;
import dev.spacecraft.ship.ModShips;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.ship.ShipSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/** Lado do cliente das naves: liga desenho, embarque, oficina, gatilho, tiros e fumaca das avarias. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class HangarClient {
    /** O desenho recebe so as pecas: por elas se acha de quem e a nave. */
    private static final Map<Integer, ShipEntity> BY_PARTS = new java.util.HashMap<>();
    static Motion.Action action(String ship, CompoundTag parts, ShipPose p) {
        float drill = p.mainThrust > 0.05F && ShipStats.has(ship, parts, "drill") ? p.seconds * 2.2F % 1 : 0;
        ShipEntity s = BY_PARTS.get(System.identityHashCode(parts));
        ShotFx.Recent r = s == null ? null : ShotFx.seen(s);
        if (r == null) return drill == 0 ? Motion.Action.NONE : new Motion.Action(0, 0, 0, 0, drill, false);
        long now = Util.getMillis();
        float back = (now - r.aimed) > 3000 ? 0 : r.yaw, k = kick(now - r.gun);
        r.swing = net.minecraft.util.Mth.rotLerp(0.2F, r.swing, back);
        return new Motion.Action(k, k, r.swing, r.pitch, drill, now - r.pod < r.podWait);
    }
    private static float kick(long ms) { return ms > 180 ? 0 : 1 - ms / 180F; }

    // ---------------------------------------------------------------- cada tick

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { BY_PARTS.clear(); Pieces.tick(); ShotFx.tick(); return; }
        if (mc.isPaused()) return;
        BY_PARTS.clear();
        for (var n : mc.level.entitiesForRendering()) if (n instanceof ShipEntity s) {
            BY_PARTS.put(System.identityHashCode(s.parts()), s);
            wounds(s);
        }
        Pieces.tick();
        ShotFx.tick();
        Combat.tick();
    }

    /** Em voo o botao de ataque e o gatilho, nao a mao. */
    @SubscribeEvent static void click(InputEvent.InteractionKeyMappingTriggered e) {
        if (FlightClient.get() != null && Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof ShipEntity) { e.setCanceled(true); e.setSwingHand(false); }
    }

    @SubscribeEvent static void tag(net.neoforged.neoforge.client.event.RenderNameTagEvent e) { if (BoardingScene.isActor(e.getEntity())) e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE); }
    /** Durante a cena de entrar e sair nao ha painel nem dica na tela. */
    @SubscribeEvent static void quiet(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) { if (BoardingScene.playing() && e.getName().getNamespace().equals(SpaceCraft.ID)) e.setCanceled(true); }

    /** Fumaca no motor, faisca no computador, combustivel pingando, ar escapando em jato. */
    private static void wounds(ShipEntity s) {
        if (!s.parts().contains("Hull") || s.hull() >= s.maxHull()) return;
        var r = s.getRandom();
        boolean dead = ShipDamage.disabled(s);
        double w = s.spec().width() * 0.35, len = s.spec().json().has("length") ? s.spec().json().get("length").getAsDouble() / 2 : w;
        double engine = ShipDamage.system(s, ShipDamage.System.ENGINE), tank = ShipDamage.system(s, ShipDamage.System.TANK), pc = ShipDamage.system(s, ShipDamage.System.COMPUTER), air = ShipDamage.system(s, ShipDamage.System.AIR);
        int many = Math.max(1, (int) (w / 1.5));
        for (int i = 0; i < many; i++) {
            if (dead || r.nextFloat() < engine) at(s, engine > 0.6 || dead ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, (r.nextDouble() - 0.5) * w, 0.3, len * (0.55 + r.nextDouble() * 0.3), 0, 0.05, 0);
            if (engine > 0.6 && r.nextInt(4) == 0) at(s, ParticleTypes.FLAME, (r.nextDouble() - 0.5) * w, 0.2, len * 0.8, 0, 0.02, 0);
            if (r.nextFloat() < pc * 0.4F) at(s, ParticleTypes.ELECTRIC_SPARK, (r.nextDouble() - 0.5) * w, 0.6, -len * (0.4 + r.nextDouble() * 0.4), (r.nextDouble() - 0.5) * 0.4, 0.2, (r.nextDouble() - 0.5) * 0.4);
            if (tank > 0.15 && r.nextFloat() < tank * 0.7F) at(s, ParticleTypes.FALLING_HONEY, (r.nextDouble() - 0.5) * w, -s.spec().pivot() * 0.4, (r.nextDouble() - 0.5) * len, 0, 0, 0);
            if (air > 0.2 && r.nextFloat() < air) at(s, ParticleTypes.CLOUD, w, 0.4, (r.nextDouble() - 0.5) * len * 0.3, 0.35, 0.02, 0);
        }
        if (dead && r.nextInt(3) == 0) at(s, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, 0, 0.8, len * 0.4, 0, 0.07, 0);
    }

    private static void at(ShipEntity s, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        Vector3f v = s.rot().transform(new Vector3f((float) x, (float) y, (float) z)), d = s.rot().transform(new Vector3f((float) vx, (float) vy, (float) vz));
        s.level().addParticle(p, true, s.getX() + v.x, s.getY() + s.spec().pivot() + v.y, s.getZ() + v.z, d.x, d.y, d.z);
    }

    // ---------------------------------------------------------------- desenho solto no mundo

    @SubscribeEvent static void world(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        var buf = mc.renderBuffers().bufferSource();
        PoseStack ps = new PoseStack();
        ps.translate(-cam.x, -cam.y, -cam.z);
        BoardingScene.draw(ps, buf, e.getPartialTick().getGameTimeDeltaPartialTick(false));
        Pieces.draw(ps, buf, e.getPartialTick().getGameTimeDeltaPartialTick(false));
        ShotFx.draw(ps, buf, cam, e.getPartialTick().getGameTimeDeltaPartialTick(false));
        buf.endBatch();
    }

    // ---------------------------------------------------------------- avarias em palavras, so quando ha

    private static void report(GuiGraphics g, net.minecraft.client.DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof ShipEntity s)) return;
        List<Component> l = new ArrayList<>();
        List<Integer> c = new ArrayList<>();
        float h = s.hull() / s.maxHull(), sh = ShipDamage.shield(s);
        if (ShipStats.value(s.shipId(), s.parts(), "shield", 0) > 0) { l.add(Component.translatable("spacecraft.hud.shield", Math.round(sh * 100))); c.add(0xFF6CC8F0); }
        if (h < 1) { l.add(Component.translatable("spacecraft.hud.hull", (int) Math.ceil(h * 100))); c.add(h < 0.3F ? 0xFFFF5B4A : 0xFFE4E4E0); }
        for (var y : ShipDamage.System.values()) {
            double v = ShipDamage.system(s, y);
            if (v > 0.15) { l.add(Component.translatable("spacecraft.hud.broken." + y.id() + (v > 0.6 ? ".bad" : ""))); c.add(v > 0.6 ? 0xFFFF5B4A : 0xFFF0B040); }
        }
        if (ShipDamage.disabled(s)) { l.add(Component.translatable("spacecraft.hud.dead")); c.add(0xFFFF5B4A); }
        int y = g.guiHeight() - 8 - l.size() * 10;
        for (int i = 0; i < l.size(); i++) g.drawString(mc.font, l.get(i), 118, y + i * 10, c.get(i));
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            for (ShipSpec s : ShipSpec.ALL.values()) if (HangarShip.mine(s.id())) ShipModel.register(s.id(), () -> new HangarShip(s.id(), s.pivot()));
            Boarding.script[0] = new BoardingScene();
            HangarNet.onOpen = m -> { if (Minecraft.getInstance().level.getEntity(m.ship()) instanceof ShipEntity s) Minecraft.getInstance().setScreen(new WorkshopScreen(s)); };
            HangarNet.onShot = ShotFx::shot;
            HangarNet.onRocket = ShotFx::rocket;
            HangarNet.onTorn = Pieces::tear;
        }
        @SubscribeEvent static void keys(RegisterKeyMappingsEvent e) { e.register(Combat.POD); e.register(Combat.FLARES); e.register(Combat.STANCE); }
        @SubscribeEvent static void layers(RegisterGuiLayersEvent e) { e.registerAboveAll(SpaceCraft.id("ship_damage"), HangarClient::report); e.registerAboveAll(SpaceCraft.id("ship_combat"), Combat::hud); }
        @SubscribeEvent static void reload(RegisterClientReloadListenersEvent e) {
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> { Paint.clear(); ShipMesh.clear(); });
        }
        @SubscribeEvent static void items(RegisterClientExtensionsEvent e) {
            for (var i : ModShips.SHIPS.entrySet()) if (HangarShip.mine(i.getKey())) e.registerItem(ShipIcon.INSTANCE, i.getValue().get());
            for (var i : PartItems.ALL.values()) e.registerItem(ShipIcon.INSTANCE, i.get());
        }
    }
}
