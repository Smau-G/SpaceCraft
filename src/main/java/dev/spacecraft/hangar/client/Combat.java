package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.hangar.Arm;
import dev.spacecraft.hangar.Hull;
import dev.spacecraft.hangar.HangarNet;
import dev.spacecraft.hangar.ShipArms;
import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.life.ship.Vessel;
import dev.spacecraft.ship.ShipEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

/**
 * Pilotar em combate: escolhe o alvo mais perto da mira, trava, atira, solta iscas e gira para escapar.
 * A postura liga sozinha ao atirar, ao apanhar ou quando alguem trava em voce, e desliga na tecla propria.
 */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
final class Combat {
    private static final String CAT = "key.categories.spacecraft";
    static final KeyMapping POD = key("missile", GLFW.GLFW_KEY_R), FLARES = key("flares", GLFW.GLFW_KEY_G), STANCE = key("combat", GLFW.GLFW_KEY_V);
    private static KeyMapping key(String n, int k) { return new KeyMapping("key.spacecraft." + n, InputConstants.Type.KEYSYM, k, CAT); }
    private static final ResourceLocation ART = SpaceCraft.id("textures/gui/combat.png");
    private static final double REACH = 460;
    /** No espaco a postura segura a nave numa velocidade em que da para lutar. */
    private static final double SPACE_TOP = 150;

    private static boolean on;
    @Nullable private static Entity target;
    private static float lock, lockO, heat, zoom, zoomO, hullO = -1;
    private static int hot, gunWait, podWait, podFull = 1, flareWait, dodgeWait, tapSide, sinceTap, lost;
    private static boolean wasLeft, wasRight;
    private static double roll, rollDir;
    private static long marked = -1000, frame;
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 eye = Vec3.ZERO;

    static void marker() { if (Util.getMillis() - marked > 60) play(SoundEvents.ARROW_HIT_PLAYER, 1.6F, 0.35F); marked = Util.getMillis(); }
    private static void play(SoundEvent s, float pitch, float loud) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, loud)); }

    @Nullable private static ShipEntity ship() { var p = Minecraft.getInstance().player; return p != null && FlightClient.get() != null && p.getVehicle() instanceof ShipEntity s ? s : null; }

    // ---------------------------------------------------------------- cada passo

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ShipEntity s = ship();
        FlightClient f = FlightClient.get();
        if (s == null || f.phase != ShipEntity.Phase.FLIGHT && f.phase != ShipEntity.Phase.LIFTOFF || s.pilot() != mc.player) { on = false; target = null; lock = lockO = zoom = zoomO = 0; hullO = -1; drain(); return; }
        Arm gun = Arm.on(s.shipId(), s.parts(), "gun"), pod = Arm.on(s.shipId(), s.parts(), "pod");
        boolean play = mc.screen == null, dead = ShipDamage.disabled(s);
        lockO = lock;
        zoomO = zoom;
        gunWait--; podWait--; flareWait--; dodgeWait--; hot--; sinceTap++;
        if (hot <= 0) heat = Math.max(0, heat - 0.011F);
        // apanhou: treme, avisa e entra na postura
        if (hullO >= 0 && s.hull() < hullO - 0.5F) { ShotFx.quake(Math.min(3, (hullO - s.hull()) / s.maxHull() * 22)); if (gun != null || pod != null) on = true; }
        hullO = s.hull();
        List<Vec3> coming = ShotFx.coming(s);
        if (!coming.isEmpty() && mc.level.getGameTime() % 5 == 0) play(SoundEvents.NOTE_BLOCK_BIT.value(), 1.9F, 0.5F);
        while (STANCE.consumeClick()) if (gun != null || pod != null) { on = !on; play(SoundEvents.LEVER_CLICK, on ? 1.4F : 1, 0.6F); }
        while (FLARES.consumeClick()) if (play && !dead && flareWait <= 0) { flareWait = 160; send(s, ShipArms.FLARES, 0); }
        dodge(mc, s, f, play && !dead);
        if (dead) { drain(); target = null; lock = 0; return; }

        if (on) pick(mc, s, f); else { target = null; lock = 0; }
        Vec3 dir = nose(f);
        double off = target == null ? 180 : Math.toDegrees(Math.acos(Mth.clamp(middle(target, 1).subtract(center(f)).normalize().dot(dir), -1, 1)));
        if (pod != null && target != null && off < 15 && middle(target, 1).distanceTo(center(f)) < pod.range) {
            float was = lock;
            lock = Math.min(1, lock + (pod == Arm.TORPEDO ? 0.022F : pod == Arm.SWARM ? 0.06F : 0.04F));
            if (was < 1 && lock >= 1) play(SoundEvents.NOTE_BLOCK_BIT.value(), 1.7F, 0.6F);
            else if (lock < 1 && mc.level.getGameTime() % 4 == 0) play(SoundEvents.NOTE_BLOCK_BIT.value(), 1.1F, 0.25F);
        } else lock = Math.max(0, lock - 0.07F);

        if (play && gun != null && mc.options.keyAttack.isDown()) {
            on = true;
            if (gunWait <= 0 && hot <= 0) {
                gunWait = gun.every;
                heat += gun.heat;
                if (heat >= 1) { heat = 1; hot = 50; play(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.6F); }
                send(s, ShipArms.GUN, target != null && off < 10 ? target.getId() : -1);
            }
        }
        while (POD.consumeClick()) if (play && pod != null) {
            on = true;
            if (podWait > 0) { play(SoundEvents.DISPENSER_FAIL, 1.2F, 0.5F); continue; }
            podWait = podFull = pod.every;
            send(s, ShipArms.POD, lock >= 1 && target != null ? target.getId() : -1);
        }
        zoom += ((play && on && mc.options.keyUse.isDown() ? 1 : 0) - zoom) * 0.35F;
        if (on && s.inSpace()) f.throttle = Math.min(f.throttle, SPACE_TOP / s.spec().cruise());
        // sem uma asa a nave puxa para o lado que falta
        if (!s.inSpace()) for (var l : dev.spacecraft.hangar.Limb.values()) if (l.wing() && l.torn(s.parts())) f.rot.rotateZ((l == dev.spacecraft.hangar.Limb.WING_R ? -1 : 1) * 0.055);
    }
    private static void drain() { while (POD.consumeClick()) { } while (FLARES.consumeClick()) { } while (STANCE.consumeClick()) { } }

    private static void send(ShipEntity s, byte act, int target) { Vec3 d = nose(FlightClient.get()); PacketDistributor.sendToServer(new HangarNet.Trigger(s.getId(), act, d, target)); }
    private static Vec3 nose(FlightClient f) { Vector3d d = f.rot.transform(new Vector3d(0, 0, -1)); return new Vec3(d.x, d.y, d.z); }
    private static Vec3 center(FlightClient f) { ShipEntity s = ship(); return new Vec3(f.pos.x, f.pos.y + (s == null ? 0 : s.spec().pivot()), f.pos.z); }
    static Vec3 middle(Entity e, float part) { return e.getPosition(part).add(0, e instanceof ShipEntity s ? s.spec().pivot() : e.getBbHeight() / 2, 0); }

    /** Nave viva vale mais que bicho, e o alvo de agora vale mais que um novo: a mira nao fica pulando. */
    private static void pick(Minecraft mc, ShipEntity s, FlightClient f) {
        Vec3 c = center(f), dir = nose(f);
        Entity best = null;
        double top = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == s || e.isPassenger() || !e.isAlive() || !(e instanceof ShipEntity || e instanceof Vessel || e instanceof Enemy)) continue;
            Vec3 to = middle(e, 1).subtract(c);
            double far = to.length(), cos = to.normalize().dot(dir);
            if (far > REACH || cos < (e == target ? 0.55 : 0.86)) continue;
            boolean boat = !(e instanceof LivingEntity);
            double v = cos + (e == target ? 0.10 : 0) + (boat && !ShipDamage.disabled(e) ? 0.08 : 0) + (boat && e.getPassengers().isEmpty() ? -0.05 : 0) - far / REACH * 0.05;
            if (v > top) { top = v; best = e; }
        }
        if (best != target) { if (best == null && ++lost < 12 && target != null && target.isAlive()) return; target = best; lock = 0; }
        lost = 0;
    }

    /** Dois toques rapidos para o lado: a nave da uma volta inteira e desliza. */
    private static void dodge(Minecraft mc, ShipEntity s, FlightClient f, boolean play) {
        boolean l = mc.options.keyLeft.isDown(), r = mc.options.keyRight.isDown();
        int side = l && !wasLeft ? -1 : r && !wasRight ? 1 : 0;
        wasLeft = l;
        wasRight = r;
        if (side == 0) return;
        if (play && side == tapSide && sinceTap <= 6 && dodgeWait <= 0 && f.phase == ShipEntity.Phase.FLIGHT) {
            dodgeWait = 30;
            tapSide = 0;
            roll = Math.PI * 2;
            rollDir = -side;
            Vector3d w = f.aim.transform(new Vector3d(side, 0, 0)).mul(18 + Math.min(40, f.vel.length() * 0.35));
            f.vel.add(w);
            send(s, ShipArms.DODGE, side);
        } else { tapSide = side; sinceTap = 0; }
    }

    /** Giro das outras naves: a rotacao delas ja chega pronta pelo piloto. */
    static void spin(ShipEntity s, int side) { }

    @SubscribeEvent static void frame(RenderFrameEvent.Pre e) {
        long now = Util.getNanos();
        double dt = Math.min(0.1, (now - frame) / 1e9);
        frame = now;
        FlightClient f = FlightClient.get();
        if (f == null) { roll = 0; return; }
        f.lift += ((on ? 0.16 : 0) - f.lift) * Math.min(1, dt * 3);
        if (roll <= 0 || Minecraft.getInstance().isPaused()) return;
        // comeca forte e assenta no fim
        double step = Math.min(roll, dt * (4 + roll * 2.4));
        roll -= step;
        f.rot.rotateZ(rollDir * step);
    }

    @SubscribeEvent static void fov(ViewportEvent.ComputeFov e) {
        float z = Mth.lerp((float) e.getPartialTick(), zoomO, zoom);
        if (z > 0.01F) e.setFOV(e.getFOV() * (1 - z * 0.52F));
    }

    @SubscribeEvent static void matrices(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        VIEW.set(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
        eye = e.getCamera().getPosition();
    }

    // ---------------------------------------------------------------- mira na tela

    /** x, y na tela e 1 se esta na frente; atras, o ponto sai espelhado para a seta saber o lado. */
    private static float[] screen(GuiGraphics g, Vec3 p) {
        Vector4f v = VIEW.transform(new Vector4f((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z), 1));
        boolean front = v.w > 0.05F;
        float w = Math.max(0.05F, Math.abs(v.w)), k = front ? 1 : -1;
        return new float[] {(v.x / w * k * (front ? 1 : -1) * 0.5F + 0.5F) * g.guiWidth(), (0.5F - v.y / w * 0.5F) * g.guiHeight(), front ? 1 : 0};
    }
    private static void art(GuiGraphics g, float x, float y, int u, int v, int w, int h) {
        g.pose().pushPose();
        g.pose().translate(Math.round(x), Math.round(y), 0);
        g.blit(ART, 0, 0, u, v, w, h, 128, 64);
        g.pose().popPose();
    }

    static void hud(GuiGraphics g, net.minecraft.client.DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        ShipEntity s = ship();
        if (s == null || mc.options.hideGui || BoardingScene.playing()) return;
        FlightClient f = FlightClient.get();
        float part = d.getGameTimeDeltaPartialTick(false);
        long now = Util.getMillis();
        List<Vec3> coming = ShotFx.coming(s);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (Vec3 p : coming) arrow(g, p, 58, 32, 32);
        if (!coming.isEmpty() && now / 180 % 2 == 0) { Component w = Component.translatable("spacecraft.hud.missile", Math.round(coming.stream().mapToDouble(p -> p.distanceTo(center(f))).min().orElse(0))); g.drawCenteredString(mc.font, w, cx, cy + 66, 0xFFFF5A48); }
        if (!on) return;
        Arm gun = Arm.on(s.shipId(), s.parts(), "gun"), pod = Arm.on(s.shipId(), s.parts(), "pod");
        // mira: onde os tiros se cruzam, a frente do nariz
        float[] m = screen(g, center(f).add(nose(f).scale(260)));
        if (m[2] > 0) {
            art(g, m[0] - 8, m[1] - 8, 0, 0, 17, 17);
            if (now - marked < 130) art(g, m[0] - 8, m[1] - 8, 17, 0, 17, 17);
            if (gun != null) gauge(g, (int) m[0] - 17, (int) m[1] - 9, heat, hot > 0 ? (now / 100 % 2 == 0 ? 0xFFFF5A48 : 0xFF7A2A20) : heat > 0.7F ? 0xFFFF9430 : 0xFFFFD766);
            if (pod != null) gauge(g, (int) m[0] + 14, (int) m[1] - 9, 1 - Math.clamp(podWait / (float) podFull, 0, 1), podWait > 0 ? 0xFF8A8E97 : 0xFF6FE3F0);
        }
        if (target != null && target.isAlive()) {
            Vec3 p = middle(target, part);
            float[] q = screen(g, p);
            boolean seen = q[2] > 0 && q[0] > 6 && q[1] > 6 && q[0] < g.guiWidth() - 6 && q[1] < g.guiHeight() - 6;
            double far = p.distanceTo(center(f));
            if (!seen) arrow(g, p, 44, 32, 40);
            else {
                double size = target instanceof ShipEntity t ? Math.max(Hull.length(t), Hull.span(t)) * 0.45 : Math.max(target.getBbWidth(), target.getBbHeight()) * 0.7;
                float[] up = screen(g, p.add(0, size, 0));
                float l = Mth.lerp(part, lockO, lock), r = Mth.clamp(Math.abs(up[1] - q[1]), 9, 90) + (1 - l) * 12;
                int v = l >= 1 ? 9 : 0;
                boolean blink = l >= 1 && now / 120 % 2 == 0;
                if (!blink || l < 1) { art(g, q[0] - r - 4, q[1] - r - 4, 40, v, 8, 8); art(g, q[0] + r - 3, q[1] - r - 4, 49, v, 8, 8); art(g, q[0] - r - 4, q[1] + r - 3, 58, v, 8, 8); art(g, q[0] + r - 3, q[1] + r - 3, 67, v, 8, 8); }
                float hull = target instanceof Vessel w ? w.hull() / w.maxHull() : target instanceof LivingEntity w ? w.getHealth() / w.getMaxHealth() : 1;
                int bw = 34, bx = (int) q[0] - bw / 2, by = (int) (q[1] - r - 13);
                g.fill(bx - 1, by - 1, bx + bw + 1, by + 3, 0xFF1B1C26);
                g.fill(bx, by, bx + Math.round(bw * hull), by + 2, hull > 0.5F ? 0xFF62D060 : hull > 0.25F ? 0xFFFFC24A : 0xFFFF5A48);
                float sh = ShipDamage.shield(target);
                if (sh > 0) { g.fill(bx - 1, by - 4, bx + bw + 1, by - 1, 0xFF1B1C26); g.fill(bx, by - 3, bx + Math.round(bw * sh), by - 1, 0xFF6CC8F0); }
                g.drawCenteredString(mc.font, target.getDisplayName().copy().append(" " + Math.round(far) + " m"), (int) q[0], (int) (q[1] + r + 6), l >= 1 ? 0xFFFF8A6A : 0xFFF2F0E8);
            }
        }
        // armas no canto, uma por linha
        int y = g.guiHeight() - 14;
        if (pod != null) { label(g, "ship_pod_" + pod.id(), POD, podWait <= 0, y); y -= 11; }
        if (gun != null) { label(g, "ship_gun_" + gun.id(), mc.options.keyAttack, hot <= 0, y); y -= 11; }
        g.drawString(mc.font, Component.translatable("spacecraft.hud.flares", FLARES.getTranslatedKeyMessage()), g.guiWidth() - 8 - mc.font.width(Component.translatable("spacecraft.hud.flares", FLARES.getTranslatedKeyMessage())), y, flareWait <= 0 ? 0xFFF2F0E8 : 0xFF8A8E97);
    }
    private static void label(GuiGraphics g, String item, KeyMapping k, boolean ready, int y) {
        var font = Minecraft.getInstance().font;
        Component c = Component.translatable("item.spacecraft." + item).append(" [").append(k.getTranslatedKeyMessage()).append("]");
        g.drawString(font, c, g.guiWidth() - 8 - font.width(c), y, ready ? 0xFFF2F0E8 : 0xFF8A8E97);
    }
    private static void gauge(GuiGraphics g, int x, int y, float v, int c) {
        g.fill(x, y, x + 4, y + 19, 0xC01B1C26);
        int h = Math.round(17 * Math.clamp(v, 0, 1));
        g.fill(x + 1, y + 18 - h, x + 3, y + 18, c);
    }
    /** Seta num circulo em volta do meio, apontando para fora da tela. */
    private static void arrow(GuiGraphics g, Vec3 p, float r, int u, int v) {
        float[] q = screen(g, p);
        float dx = q[0] - g.guiWidth() / 2F, dy = q[1] - g.guiHeight() / 2F;
        if (q[2] == 0) dy = Math.abs(dy) + 20;
        float a = (float) Math.atan2(dy, dx);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2F + Mth.cos(a) * r, g.guiHeight() / 2F + Mth.sin(a) * r, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(a));
        g.pose().translate(-4, -4, 0);
        g.blit(ART, 0, 0, u, v, 8, 8, 128, 64);
        g.pose().popPose();
    }
}
