package dev.spacecraft.life.client;

import dev.spacecraft.core.Body;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Vector2d;

import java.util.Random;

/** O mapa da mesa de trajetoria, em pixels do jogo: orbitas inclinadas, mundos e a rota que aparece ponto a ponto. */
final class RouteMap {
    private static final double TILT = 0.36;
    private final int cx, cy;
    private final double reach;
    private final Body center;

    private RouteMap(int cx, int cy, int w, Body from, Body to) {
        this.cx = cx; this.cy = cy;
        Body c = from.parent == to ? to : to.parent == from ? from : from.parent != null && from.parent == to.parent ? from.parent : from.system.bodies.getFirst();
        center = c;
        reach = Math.max(far(from), far(to)) * 1.12;
        half = w / 2.0 - 6;
    }

    private final double half;

    /** Quem manda na orbita deste corpo neste mapa: a lua de outro planeta conta pela orbita do planeta. */
    private Body holder(Body b) { return b != center && b.parent != center && b.parent != null ? b.parent : b; }
    private double far(Body b) { return holder(b).pos.distance(center.pos); }

    private Vector2d polar(Body b) {
        Body h = holder(b);
        return new Vector2d(Math.sqrt(far(b) / reach) * half, Math.atan2(-(h.pos.z - center.pos.z), h.pos.x - center.pos.x));
    }

    private Vector2d xy(double r, double a) { return new Vector2d(cx + r * Math.cos(a), cy - r * TILT * Math.sin(a)); }
    private Vector2d at(Body b) {
        Vector2d p = polar(b), q = xy(p.x, p.y);
        return holder(b) == b ? q : q.add(6, -4);
    }

    /** done de 0 a 1: quanto da rota ja apareceu; ready: conta pronta, a nave anda pela linha. */
    static void draw(GuiGraphics g, int x, int y, int w, int h, Body from, Body to, boolean back, double done, boolean ready) {
        Random r = new Random(from.system.index * 31L + 7);
        for (int i = 0; i < 46; i++) dot(g, x + 2 + r.nextInt(w - 4), y + 2 + r.nextInt(h - 4), r.nextInt(5) == 0 ? 0xFF8890A8 : 0xFF3A4258);
        for (int i = x + 16; i < x + w - 1; i += 16) g.fill(i, y + 1, i + 1, y + h - 1, 0x18408090);
        for (int i = y + 15; i < y + h - 1; i += 15) g.fill(x + 1, i, x + w - 1, i + 1, 0x18408090);
        RouteMap m = new RouteMap(x + w / 2, y + h / 2, w, from, to);
        for (Body b : from.system.bodies) if (b.parent == m.center && m.far(b) <= m.reach) m.orbit(g, b, b == from || b == to);
        if (done > 0) {
            if (back) m.path(g, to, from, 0xFFF0A040, done * 2 - 1, -1);
            m.path(g, from, to, 0xFF60E8F0, back ? done * 2 : done, 1);
        }
        m.planet(g, m.center, m.center.kind == Body.Kind.STAR ? 5 : 4);
        for (Body b : from.system.bodies) if (b.parent == m.center && b != from && b != to && m.far(b) <= m.reach) m.planet(g, b, b.radius > 400 ? 3 : 2);
        m.planet(g, from, from.radius > 400 ? 4 : 3);
        m.planet(g, to, to.radius > 400 ? 4 : 3);
        double t = net.minecraft.Util.getMillis() / 1000.0;
        Vector2d a = m.at(to);
        int s = (int) (t * 2) % 2 == 0 ? 6 : 7, ax = (int) a.x, ay = (int) a.y;
        for (int i = 0; i < 4; i++) {
            int px = i % 2 == 0 ? -s : s, py = i < 2 ? -s : s, ix = -Integer.signum(px), iy = -Integer.signum(py);
            dot(g, ax + px, ay + py, 0xFFFFFFFF); dot(g, ax + px + ix, ay + py, 0xFFFFFFFF); dot(g, ax + px, ay + py + iy, 0xFFFFFFFF);
        }
        if (ready) {
            double leg = t / 4 % (back ? 2 : 1);
            Vector2d p = leg < 1 ? m.along(from, to, leg, 1) : m.along(to, from, leg - 1, -1);
            int px = (int) p.x, py = (int) p.y;
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFFFFF);
            dot(g, px, py, 0xFFE06028);
        }
    }

    private void orbit(GuiGraphics g, Body b, boolean hot) {
        double r = polar(b).x;
        int n = (int) Math.max(24, r * 3);
        for (int i = 0; i < n; i++) if (hot || i % 2 == 0) {
            Vector2d p = xy(r, Math.PI * 2 * i / n);
            dot(g, (int) p.x, (int) p.y, hot ? 0xFF3E6A80 : 0xFF263648);
        }
    }

    /** A rota abre de uma orbita para a outra em espiral, como uma transferencia de verdade. */
    private Vector2d along(Body from, Body to, double t, int side) {
        Vector2d a = at(from), b = at(to);
        if (from != center && to != center && from.parent == center && to.parent == center) {
            Vector2d p = polar(from), q = polar(to);
            double turn = Math.IEEEremainder(q.y - p.y, Math.PI * 2), ease = t * t * (3 - 2 * t);
            Vector2d c = xy(p.x + (q.x - p.x) * ease, p.y + turn * t), d = new Vector2d(a).lerp(b, t);
            return side > 0 ? c : c.lerp(d, 0.45 * Math.sin(Math.PI * t));
        }
        Vector2d mid = new Vector2d(a).lerp(b, 0.5), n = new Vector2d(-(b.y - a.y), b.x - a.x).mul(0.28);
        mid.add(n);
        return new Vector2d(a).lerp(mid, t).lerp(new Vector2d(mid).lerp(b, t), t);
    }

    private void path(GuiGraphics g, Body from, Body to, int color, double done, int side) {
        double len = at(from).distance(at(to)) * 1.6;
        int n = (int) Math.max(20, len * 1.5);
        long shift = net.minecraft.Util.getMillis() / 120;
        for (int i = 0; i < n * Math.min(1, done); i++) {
            Vector2d p = along(from, to, i / (double) n, side);
            boolean bright = Math.floorMod(i - shift, 9) < 3;
            dot(g, (int) p.x, (int) p.y, bright ? 0xFFFFFFFF : color);
        }
    }

    private void planet(GuiGraphics g, Body b, int r) {
        Vector2d p = at(b);
        int px = (int) p.x, py = (int) p.y, dark = shade(b, 0), mid = shade(b, 0.5), light = shade(b, 1);
        boolean star = b.kind == Body.Kind.STAR;
        if (star) { g.fill(px - r - 2, py - r + 2, px + r + 3, py + r - 1, 0x40FFB040); g.fill(px - r + 2, py - r - 2, px + r - 1, py + r + 3, 0x40FFB040); }
        for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
            if (dx * dx + dy * dy > r * r + r * 0.6) continue;
            double lit = star ? 1 - Math.hypot(dx, dy) / (r + 1) : (-dx - dy) / (r * 1.6);
            dot(g, px + dx, py + dy, lit > 0.35 ? light : lit > -0.35 ? mid : dark);
        }
        if (b.ringOut > 0) for (int dx = -r - 3; dx <= r + 3; dx++) if (Math.abs(dx) > r - 1 || dx % 2 == 0) dot(g, px + dx, py + dx / 4, light);
    }

    private static int shade(Body b, double k) { return 0xFF000000 | b.palette[(int) Math.round(k * (b.palette.length - 1))]; }
    private static void dot(GuiGraphics g, int x, int y, int c) { g.fill(x, y, x + 1, y + 1, c); }
}
