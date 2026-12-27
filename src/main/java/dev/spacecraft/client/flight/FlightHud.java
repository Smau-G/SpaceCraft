package dev.spacecraft.client.flight;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.ship.ShipEntity.Phase;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Painel discreto no canto e marcadores dos corpos no espaco. */
final class FlightHud {
    static double fov = 70;
    private static final int BACK = 0x90101318, EDGE = 0xFF3B4350, TEXT = 0xFFE4E4E0, DIM = 0xFF9AA3AE, HOT = 0xFFF08A35, COLD = 0xFF6CC8F0;

    static void draw(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        FlightClient f = FlightClient.get();
        if (f == null || mc.options.hideGui || mc.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        Font font = mc.font;
        boolean space = f.space();
        Body body = f.ground();
        if (space && !WarpClient.holds()) markers(g, font, f, w, h);

        int x = 8, y = h - 58;
        g.fill(x, y, x + 104, y + 50, BACK);
        g.renderOutline(x, y, 104, 50, EDGE);
        line(g, font, x + 6, y + 6, "altitude", space ? "--" : (int) Math.max(0, f.waitingGround || f.altitude() > 400 ? f.altitude() : Math.min(f.agl(), f.altitude() + 40)) + " m");
        double sp = f.vel.length();
        line(g, font, x + 6, y + 17, "speed", space ? String.format("%.1f u/s", sp) : (int) sp + " m/s");
        g.drawString(font, Component.translatable("spacecraft.hud.throttle"), x + 6, y + 28, DIM);
        for (int i = 0; i < 12; i++) {
            boolean on = i < Math.round(f.throttle * 12);
            g.fill(x + 32 + i * 5, y + 29, x + 36 + i * 5, y + 35, on ? i > 9 ? HOT : TEXT : 0xFF2A303A);
        }
        Component state = WarpClient.busy() ? Component.translatable("spacecraft.hud.warp") : f.waitingGround ? Component.translatable("spacecraft.hud.waiting") : switch (f.phase) {
            case PARKED -> body == null ? Component.empty() : name(body);
            case IGNITION -> Component.translatable("spacecraft.hud.ignition");
            case LIFTOFF -> Component.translatable("spacecraft.hud.liftoff");
            case FLIGHT -> Component.translatable(space ? "spacecraft.hud.space" : f.heat > 0.15 ? "spacecraft.hud.reentry" : f.boost > 0.2 ? "spacecraft.hud.climb"
                    : f.controls.down && f.agl() < 70 ? "spacecraft.hud.landing" : "spacecraft.hud.flight");
        };
        g.drawString(font, state, x + 6, y + 39, f.heat > 0.15 || f.phase == Phase.IGNITION ? HOT : COLD);

        Component hint = f.phase == Phase.PARKED ? Component.translatable("spacecraft.hud.parked", mc.options.keyJump.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage())
                : f.phase == Phase.FLIGHT && !space && f.throttle == 0 && f.boost == 0 && !f.controls.down && f.agl() < 40
                ? Component.translatable("spacecraft.hud.hint_climb", mc.options.keyJump.getTranslatedKeyMessage()) : null;
        if (hint != null) g.drawCenteredString(font, hint, w / 2, h - 24, TEXT);
    }

    private static void line(GuiGraphics g, Font font, int x, int y, String key, String value) {
        g.drawString(font, Component.translatable("spacecraft.hud." + key), x, y, DIM);
        g.drawString(font, value, x + 92 - font.width(value), y, TEXT);
    }

    private static void markers(GuiGraphics g, Font font, FlightClient f, int w, int h) {
        var view = f.skyView();
        Quaterniond inv = new Quaterniond(f.cameraRotation()).conjugate();
        double k = h / 2.0 / Math.tan(Math.toRadians(fov) / 2);
        // so um nome por vez: o corpo mais perto da mira
        Body near = null;
        double best = 60;
        for (Body b : view.system().bodies) {
            Vector3d v = inv.transform(new Vector3d(b.pos).sub(view.cam()));
            if (v.z >= 0) continue;
            double off = Math.hypot(v.x / -v.z * k, v.y / -v.z * k) - b.radius / -v.z * k * 0.8;
            if (b.parent != null && b.parent.kind != Body.Kind.STAR && v.length() > 6000) off += 40;
            if (off < best) { best = off; near = b; }
        }
        for (Body b : view.system().bodies) {
            Vector3d v = new Vector3d(b.pos).sub(view.cam());
            double dist = v.length() - b.radius;
            inv.transform(v);
            if (v.z >= 0) continue;
            int sx = (int) (w / 2.0 + v.x / -v.z * k), sy = (int) (h / 2.0 - v.y / -v.z * k);
            if (sx < 6 || sy < 6 || sx > w - 6 || sy > h - 6) continue;
            double size = b.radius / -v.z * k;
            boolean focus = b == near;
            // luas distantes nao ganham moldura, para nao empilhar sobre o planeta
            if (!focus && b.parent != null && b.parent.kind != Body.Kind.STAR && dist > 6000) continue;
            int r = (int) Math.clamp(size + 4, 5, h), c = focus ? TEXT : 0xB09AA3AE;
            if (r < h / 3) for (int sgx = -1; sgx <= 1; sgx += 2) for (int sgy = -1; sgy <= 1; sgy += 2) {
                int cx = sx + sgx * r, cy = sy + sgy * r;
                g.fill(Math.min(cx, cx - sgx * 3), cy, Math.max(cx, cx - sgx * 3) + 1, cy + 1, c);
                g.fill(cx, Math.min(cy, cy - sgy * 3), cx + 1, Math.max(cy, cy - sgy * 3) + 1, c);
            }
            if (focus) {
                int ty = Math.max(10, sy - r - 24); // em cima: embaixo a propria nave taparia
                g.drawCenteredString(font, name(b), sx, ty, TEXT);
                g.drawCenteredString(font, dist > 10000 ? String.format("%.0f mil u", dist / 1000) : (int) dist + " u", sx, ty + 10, DIM);
            }
        }
    }

    static Component name(Body b) {
        if (b.def != null && !b.isEarth())
            return Component.literal(Minecraft.getInstance().getLanguageManager().getSelected().startsWith("pt") ? b.def.namePt : b.def.nameEn);
        return b.name != null ? Component.literal(b.name) : Component.translatable("spacecraft.body." + b.id);
    }
}
