package dev.spacecraft.life.client;

import dev.spacecraft.life.VitalsPayload;
import dev.spacecraft.life.suit.Suit;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Painel do capacete, desenhado pixel a pixel. Some quando a pessoa esta na Terra e sem traje. */
final class SuitHud {
    private static final String[] O2 = {".##....", "#..#...", "#..#.##", "#..#..#", ".##..#.", "....###"};
    private static final String[] BOLT = {"...##..", "..##...", ".#####.", "...##..", "..##...", ".##...."};
    private static final String[] TEMP = {"..#....", ".#.#...", ".#.#...", ".#.#...", "#..#...", ".##...."};
    private static final String[] ATOM = {"##...##", "##...##", "...#...", "..###..", ".##.##.", "......."};
    private static final int W = 86;

    private static void icon(GuiGraphics g, String[] px, int x, int y, int color) {
        for (int r = 0; r < px.length; r++) for (int c = 0; c < px[r].length(); c++)
            if (px[r].charAt(c) == '#') g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
    }

    /** Barra de dez tracos. */
    private static void bar(GuiGraphics g, int x, int y, double f, int color) {
        int on = (int) Math.ceil(Math.clamp(f, 0, 1) * 10);
        for (int i = 0; i < 10; i++) {
            int a = x + i * 4;
            g.fill(a, y, a + 3, y + 5, i < on ? color : 0xFF22303A);
            if (i < on) g.fill(a, y, a + 3, y + 1, light(color));
        }
    }

    private static int light(int c) {
        int r = Math.min(255, (c >> 16 & 255) + 50), gr = Math.min(255, (c >> 8 & 255) + 50), b = Math.min(255, (c & 255) + 50);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    static void panel(GuiGraphics g, DeltaTracker t) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        VitalsPayload v = LifeClient.vitals;
        Suit s = Suit.of(p);
        boolean rough = !v.air() || v.dose() > 1 || Math.abs(v.heat()) > 1 || v.radiation() > 0;
        if (s == null && !rough) return;
        boolean blink = Util.getMillis() / 300 % 2 == 0;
        int rows = (s != null ? 2 : 0) + 1 + (v.radiation() > 0 || v.dose() > 1 ? 1 : 0);
        int h = rows * 10 + 5, x = 4, y = g.guiHeight() - h - 4;
        g.fill(x + 1, y, x + W - 1, y + h, 0xB00B1218);
        g.fill(x, y + 1, x + W, y + h - 1, 0xB00B1218);
        g.fill(x + 1, y, x + W - 1, y + 1, 0xFF3C5A6A);
        int ry = y + 4;
        if (s != null) {
            double air = s.oxygen() / (double) s.maxOxygen(), en = s.energy() / (double) s.maxEnergy();
            int c = air < 0.1 ? blink ? 0xFFFF5040 : 0xFF802820 : air < 0.25 ? 0xFFF0B030 : 0xFF50C8E8;
            icon(g, O2, x + 4, ry, c);
            bar(g, x + 14, ry, air, c);
            small(g, mc, s.oxygen() / 120 + "m", x + 56, ry, c);
            ry += 10;
            int e = en < 0.1 && blink ? 0xFFFF5040 : 0xFFF0D050;
            icon(g, BOLT, x + 4, ry, e);
            bar(g, x + 14, ry, en, e);
            small(g, mc, Math.round(en * 100) + "%", x + 56, ry, e);
            ry += 10;
        }
        // Temperatura: o marcador anda do azul ao vermelho conforme o corpo.
        int tc = Math.abs(v.heat()) > 60 && blink ? 0xFFFFFFFF : v.heat() < -10 ? 0xFF70B0FF : v.heat() > 10 ? 0xFFFF8040 : 0xFF80D890;
        icon(g, TEMP, x + 4, ry, tc);
        for (int i = 0; i < 39; i++) {
            float f = i / 38f;
            int col = f < 0.5f ? mix(0xFF3868D8, 0xFF58B868, f * 2) : mix(0xFF58B868, 0xFFE05030, f * 2 - 1);
            g.fill(x + 14 + i, ry + 1, x + 15 + i, ry + 4, col);
        }
        int mx = x + 14 + Math.round((v.heat() + 100) / 200 * 38);
        g.fill(mx - 1, ry, mx + 2, ry + 5, 0xFF0B1218);
        g.fill(mx, ry, mx + 1, ry + 5, 0xFFFFFFFF);
        String deg = Math.round(v.outside()) + "\u00b0";
        small(g, mc, deg, x + 56, ry, tc);
        // Seta: o dia esta esquentando ou esfriando este mundo.
        if (v.trend() != 0) {
            int ax = x + 57 + mc.font.width(deg), ac = v.trend() > 0 ? 0xFFFF8040 : 0xFF70B0FF;
            for (int i = 0; i < 3; i++) g.fill(ax + 2 - i, ry + (v.trend() > 0 ? 1 + i : 4 - i), ax + 3 + i, ry + (v.trend() > 0 ? 2 + i : 5 - i), ac);
        }
        ry += 10;
        if (v.radiation() > 0 || v.dose() > 1) {
            int rc = v.danger() > 0 ? blink ? 0xFFB8F040 : 0xFF6A9020 : 0xFF90A860;
            icon(g, ATOM, x + 4, ry, rc);
            bar(g, x + 14, ry, v.dose() / 100, 0xFFB8F040);
            small(g, mc, Math.round(v.dose()) + "", x + 56, ry, rc);
        }
        String warn = s == null && !v.air() && !p.getAbilities().invulnerable ? "no_suit" : s != null && s.oxygen() <= 0 && !v.air() ? "oxygen" : v.heat() <= -60 ? "cold"
                : v.heat() >= 60 ? "heat" : v.dose() >= 60 ? "radiation" : null;
        if (warn != null && blink) {
            Component m = Component.translatable("warning.spacecraft." + warn);
            g.drawCenteredString(mc.font, m, g.guiWidth() / 2, 24, 0xFFFF5040);
        }
    }

    /** Numeros a 3/4 do tamanho nao ficam nitidos; por isso usam a fonte do jogo no tamanho certo. */
    private static void small(GuiGraphics g, Minecraft mc, String s, int x, int y, int c) { g.drawString(mc.font, s, x, y - 1, c, true); }

    private static int mix(int a, int b, float f) {
        int r = (int) ((a >> 16 & 255) * (1 - f) + (b >> 16 & 255) * f), g = (int) ((a >> 8 & 255) * (1 - f) + (b >> 8 & 255) * f), l = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    /** Tela alaranjada no calor, escurecendo sem ar. O gelo nas bordas e o do proprio jogo. */
    static void overlay(GuiGraphics g, DeltaTracker t) {
        VitalsPayload v = LifeClient.vitals;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.isSpectator()) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (v.heat() > 30) edges(g, w, h, 0xFF5010, (v.heat() - 30) / 70 * 0.45f);
        if (!v.air() && p.getAirSupply() < p.getMaxAirSupply()) edges(g, w, h, 0x000000, (1 - Math.max(0, p.getAirSupply()) / (float) p.getMaxAirSupply()) * 0.85f);
    }

    private static void edges(GuiGraphics g, int w, int h, int rgb, float a) {
        int c = (int) (Math.clamp(a, 0, 1) * 255) << 24 | rgb;
        g.fillGradient(0, 0, w, h / 3, c, rgb);
        g.fillGradient(0, h - h / 3, w, h, rgb, c);
    }
}
