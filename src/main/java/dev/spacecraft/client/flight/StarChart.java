package dev.spacecraft.client.flight;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.spacecraft.ModSounds;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Generated;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import dev.spacecraft.ship.Warp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Carta das estrelas em volta: arrastar gira, a roda aproxima, clicar escolhe. Os setores sorteados chegam aos poucos de outra linha de execucao. */
public final class StarChart extends Screen {
    private static final ResourceLocation TEX = SpaceCraft.id("textures/gui/star_chart.png");
    private static final int W = 320, H = 204, PX = 10, PY = 10, PW = 216, PH = 184, RX = 236, BX = 273, BY = 158, BR = 14;
    private static final int INK = 0xFFDCE8EC, FAINT = 0xFF7FA6C0, STEM = 0xFF3E6E98, HOT = 0xFFFFB060, PAPER = 0xFF1F4468, CREAM = 0xFFF2EDDA, GREY = 0xFFA8B2B0;
    private static final int SECTORS = 3;

    /** Um ponto da carta. worlds &lt; 0: a carta nao sabe. */
    private record Dot(String id, String pt, String en, double[] ly, int color, String type, int worlds, boolean famous) {
        String name() { return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("pt") || en == null ? pt : en; }
    }

    private static final Map<Long, List<Dot>> KNOWN = new ConcurrentHashMap<>();
    private static Object knownFor;
    private static double yaw = 0.6, pitch = 0.55, reach = 16;

    private final StarSystem here;
    private final List<Dot> famous = new ArrayList<>();
    private Dot chosen, hover;
    private double wantReach = reach, dragged;
    private boolean pressed;
    private volatile boolean closed;

    public StarChart() {
        super(Component.translatable("spacecraft.chart.title"));
        FlightClient f = FlightClient.get();
        var p = f == null ? null : f.placed().pos();
        here = p == null ? Universe.SOL : Universe.systemAt(p.x, p.z);
        for (StarSystem s : Universe.systems()) if (s.model == null)
            famous.add(new Dot(s.id, s.name, s.nameEn, s.positionLy, s.star().palette[s.star().palette.length / 2], s.star().kind == Body.Kind.BLACK_HOLE ? "black_hole" : null,
                    (int) s.bodies.stream().filter(Body::landable).count(), true));
        load();
    }

    /** Do setor de casa para fora, para a carta encher a partir do centro. */
    private void load() {
        var gen = Generated.generator();
        if (knownFor != gen) { KNOWN.clear(); knownFor = gen; }
        double size = Generated.catalog().sector.num("size_ly");
        int x = (int) Math.floor(here.positionLy[0] / size), y = (int) Math.floor(here.positionLy[1] / size), z = (int) Math.floor(here.positionLy[2] / size);
        List<int[]> order = new ArrayList<>();
        for (int a = -SECTORS; a <= SECTORS; a++) for (int b = -SECTORS; b <= SECTORS; b++) for (int c = -SECTORS; c <= SECTORS; c++) order.add(new int[] {x + a, y + b, z + c, a * a + b * b + c * c});
        order.sort(java.util.Comparator.comparingInt(o -> o[3]));
        Util.backgroundExecutor().execute(() -> {
            for (int[] o : order) {
                if (closed) return;
                KNOWN.computeIfAbsent(key(o[0], o[1], o[2]), k -> {
                    List<Dot> out = new ArrayList<>();
                    for (int i = 0, n = gen.systemCount(o[0], o[1], o[2]); i < n; i++) {
                        var s = gen.system(o[0], o[1], o[2], i);
                        out.add(new Dot(s.id(), s.name(), null, s.positionLy(), s.star().type().color(), s.star().type().id(), s.landable().size(), false));
                    }
                    return List.copyOf(out);
                });
            }
        });
    }

    private static long key(int x, int y, int z) { return (x & 0x1FFFFFL) << 42 | (y & 0x1FFFFFL) << 21 | z & 0x1FFFFFL; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { closed = true; }
    @Override protected void renderBlurredBackground(float partial) {}

    /** Na tela: x, y e profundidade. */
    private double[] project(double[] ly) {
        double x = ly[0] - here.positionLy[0], y = ly[1] - here.positionLy[1], z = ly[2] - here.positionLy[2], k = PW / 2.0 / reach;
        double a = x * Math.cos(yaw) - z * Math.sin(yaw), b = x * Math.sin(yaw) + z * Math.cos(yaw);
        return new double[] {left() + PX + PW / 2.0 + a * k, top() + PY + PH / 2.0 - (y * Math.cos(pitch) - b * Math.sin(pitch)) * k, b * Math.cos(pitch) + y * Math.sin(pitch), top() + PY + PH / 2.0 + b * Math.sin(pitch) * k};
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private boolean onMap(double x, double y) { return x > left() + PX + 2 && y > top() + PY + 2 && x < left() + PX + PW - 3 && y < top() + PY + PH - 3; }
    private double far(Dot d) { return Warp.distance(here.positionLy, d.ly); }

    private List<Dot> shown() {
        List<Dot> all = new ArrayList<>(famous);
        for (var l : KNOWN.values()) for (Dot d : l) if (far(d) < Math.min(reach * 1.25, 27)) all.add(d);
        return all;
    }

    /** Alcance util da nave agora, em anos-luz. */
    private double range() {
        FlightClient f = FlightClient.get();
        return f == null ? 0 : Warp.range(f.spec);
    }
    private boolean free() { return minecraft.player.getAbilities().instabuild; }

    private Component verdict() {
        FlightClient f = FlightClient.get();
        if (chosen == null) return Component.translatable("spacecraft.chart.pick");
        if (f == null || !f.space()) return Component.translatable("spacecraft.chart.space_only");
        if (free()) return Component.translatable("spacecraft.chart.free");
        if (range() <= 0) return Component.translatable("spacecraft.chart.no_drive");
        double d = far(chosen);
        return Component.translatable(d > range() ? "spacecraft.chart.far" : d <= 12 ? "spacecraft.chart.short" : "spacecraft.chart.crystal");
    }
    private boolean ready() {
        FlightClient f = FlightClient.get();
        return chosen != null && !chosen.id.equals(here.id) && f != null && f.space() && !WarpClient.busy() && (free() || range() >= far(chosen));
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        reach += (wantReach - reach) * 0.2;
        int l = left(), t = top();
        RenderSystem.enableBlend();
        g.blit(TEX, l, t, 0, 0, W, H, W, 256);
        g.enableScissor(l + PX, t + PY, l + PX + PW, t + PY + PH);
        // aros no plano da galaxia, um a cada tanto de anos-luz
        double step = reach > 200 ? 100 : reach > 60 ? 25 : reach > 24 ? 10 : 5;
        for (double r = step; r < reach * 1.5; r += step) ring(g, r, STEM, 1);
        if (range() > 0) ring(g, range(), HOT, 2);
        List<Dot> all = shown();
        all.sort(java.util.Comparator.comparingDouble(d -> -project(d.ly)[2]));
        hover = null;
        double best = 7;
        if (onMap(mx, my)) for (Dot d : all) {
            double[] p = project(d.ly);
            double off = Math.hypot(p[0] - mx, p[1] - my) - (d.famous ? 1.5 : 0);
            if (off < best) { best = off; hover = d; }
        }
        double[] me = project(here.positionLy);
        if (chosen != null) dashed(g, me, project(chosen.ly));
        for (Dot d : all) star(g, d);
        for (Dot d : all) if (d.famous && d != hover && d != chosen && !d.id.equals(here.id)) name(g, d, FAINT);
        if (chosen != null) { mark(g, chosen, HOT); name(g, chosen, HOT); }
        if (hover != null && hover != chosen) { mark(g, hover, INK); name(g, hover, INK); }
        int cx = (int) me[0], cy = (int) me[1];
        for (int s = -1; s <= 1; s += 2) { g.fill(cx + s * 5 - 1, cy, cx + s * 5 + 2, cy + 1, INK); g.fill(cx, cy + s * 5 - 1, cx + 1, cy + s * 5 + 2, INK); }
        g.drawString(font, title, l + PX + 6, t + PY + 10, INK, false);
        g.disableScissor();
        panel(g, l, t, mx, my);
    }

    private void panel(GuiGraphics g, int l, int t, int mx, int my) {
        Dot d = chosen != null ? chosen : hover;
        g.drawString(font, Component.translatable("spacecraft.chart.destination"), l + RX + 1, t + 11, CREAM, false);
        if (d != null) {
            String n = d.id.equals(here.id) ? Component.translatable("spacecraft.chart.here").getString() : d.name();
            int y = t + 25;
            for (var line : font.split(Component.literal(n), 68).stream().limit(2).toList()) { g.drawString(font, line, l + RX + 4, y, CREAM, false); y += 10; }
            y = t + 47;
            Component kind = d.type != null ? Component.translatable("spacecraft.star." + d.type) : null;
            if (kind != null) for (var line : font.split(kind, 68).stream().limit(2).toList()) { g.drawString(font, line, l + RX + 4, y, GREY, false); y += 10; }
            Component w = d.worlds == 1 ? Component.translatable("spacecraft.chart.world") : Component.translatable("spacecraft.chart.worlds", d.worlds);
            for (var line : font.split(w, 68).stream().limit(2).toList()) { if (y < t + 82) g.drawString(font, line, l + RX + 4, y, GREY, false); y += 10; }
        }
        g.drawString(font, Component.translatable("spacecraft.chart.distance"), l + RX + 1, t + 92, CREAM, false);
        // contador de rodas: quatro casas, a ultima e decimo quando cabe
        double ly = d == null ? 0 : far(d);
        boolean tenth = ly < 999.5;
        String num = String.format("%06d", Math.min(999999, Math.round(tenth ? ly * 10 : ly)));
        for (int i = 0; i < 6; i++) {
            boolean last = tenth && i == 5;
            if (last) g.fill(l + RX + 2 + i * 12, t + 104, l + RX + 13 + i * 12, t + 119, 0xFFE2DBC2);
            g.drawString(font, num.substring(i, i + 1), l + RX + 5 + i * 12, t + 108, last ? 0xFF26221C : CREAM, false);
        }
        boolean on = ready(), over = Math.hypot(mx - l - BX, my - t - BY) < BR;
        int u = !on ? 80 : pressed && over ? 40 : 0;
        g.blit(TEX, l + BX - 16, t + BY - 16, u, 208, 33, 33, W, 256);
        g.drawCenteredString(font, Component.translatable("spacecraft.chart.jump"), l + BX, t + 128, on ? HOT : GREY);
        int y = t + 178;
        for (var line : font.split(verdict(), 70).stream().limit(2).toList()) { g.drawString(font, line, l + RX + 4, y, on ? CREAM : GREY, false); y += 9; }
    }

    private void ring(GuiGraphics g, double r, int color, int dash) {
        int last = Integer.MIN_VALUE, n = (int) Math.clamp(r / reach * PW * 2.2, 60, 1400);
        for (int i = 0; i < n; i++) {
            if (dash > 1 && i % 9 > 5) continue;
            double a = i * Math.PI * 2 / n;
            double[] p = project(new double[] {here.positionLy[0] + Math.cos(a) * r, here.positionLy[1], here.positionLy[2] + Math.sin(a) * r});
            int x = (int) p[0], y = (int) p[1];
            if (x * 5000 + y == last || !onMap(x, y)) continue;
            last = x * 5000 + y;
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void dashed(GuiGraphics g, double[] a, double[] b) {
        int n = (int) Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1])), run = (int) (Util.getMillis() / 90 % 6);
        for (int i = 6; i < Math.min(n - 3, 600); i++) {
            if ((i + 600 - run) % 6 > 3) continue;
            int x = (int) (a[0] + (b[0] - a[0]) * i / n), y = (int) (a[1] + (b[1] - a[1]) * i / n);
            g.fill(x, y, x + 1, y + 1, HOT);
        }
    }

    private void star(GuiGraphics g, Dot d) {
        double[] p = project(d.ly);
        int x = (int) p[0], y = (int) p[1], c = 0xFF000000 | d.color, foot = (int) p[3];
        if (!onMap(x, y)) return;
        boolean lit = d == hover || d == chosen;
        // haste ate o plano, para dar para ler a altura
        if (d.famous || lit) for (int i = Math.min(y, foot); i < Math.max(y, foot); i += 2) g.fill(x, i, x + 1, i + 1, lit ? FAINT : STEM);
        boolean near = p[2] < reach * 0.15;
        if ("black_hole".equals(d.type)) { g.fill(x - 2, y - 1, x + 3, y + 2, c); g.fill(x - 1, y - 2, x + 2, y + 3, c); g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF05070C); return; }
        if (!d.famous && !near && !lit) { g.fill(x, y, x + 1, y + 1, c); return; }
        g.fill(x - 1, y, x + 2, y + 1, c);
        g.fill(x, y - 1, x + 1, y + 2, c);
        if (d.famous) { g.fill(x - 2, y, x + 3, y + 1, c); g.fill(x, y - 2, x + 1, y + 3, c); g.fill(x - 1, y - 1, x + 2, y + 2, c); }
        g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
    }

    private void mark(GuiGraphics g, Dot d, int c) {
        double[] p = project(d.ly);
        int x = (int) p[0], y = (int) p[1];
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            int cx = x + a * 5, cy = y + b * 5;
            g.fill(Math.min(cx, cx - a * 2), cy, Math.max(cx, cx - a * 2) + 1, cy + 1, c);
            g.fill(cx, Math.min(cy, cy - b * 2), cx + 1, Math.max(cy, cy - b * 2) + 1, c);
        }
    }

    private void name(GuiGraphics g, Dot d, int c) {
        double[] p = project(d.ly);
        if (!onMap(p[0], p[1])) return;
        int w = font.width(d.name()), x = (int) p[0] + 8, y = (int) p[1] - 4;
        if (x + w > left() + PX + PW - 3) x = (int) p[0] - 7 - w;
        if (c != FAINT) g.fill(x - 1, y - 1, x + w + 1, y + 9, PAPER);
        g.drawString(font, d.name(), x, y, c, false);
    }

    @Override public boolean mouseClicked(double x, double y, int b) {
        dragged = 0;
        pressed = Math.hypot(x - left() - BX, y - top() - BY) < BR && ready();
        if (pressed) click();
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int b) {
        if (pressed && Math.hypot(x - left() - BX, y - top() - BY) < BR) jump();
        else if (!pressed && dragged < 4 && onMap(x, y) && hover != null) { chosen = hover; click(); }
        pressed = false;
        return true;
    }

    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        dragged += Math.abs(dx) + Math.abs(dy);
        if (!pressed && onMap(x, y)) { yaw += dx * 0.012; pitch = Math.clamp(pitch + dy * 0.012, 0.05, 1.5); }
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { wantReach = Math.clamp(wantReach * Math.pow(1.25, -sy), 6, 260_000); return true; }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.STAR_CHART.matches(key, scan)) { onClose(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER && ready()) { jump(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.of("ship.switch").get(), 1, 0.6F)); }

    private void jump() {
        PacketDistributor.sendToServer(new Net.WarpAsk(chosen.id));
        onClose();
    }

    /** Para as cenas de teste. */
    public boolean choose(String id) {
        for (Dot d : shown()) if (d.id.equals(id)) { chosen = d; return true; }
        return false;
    }
}
