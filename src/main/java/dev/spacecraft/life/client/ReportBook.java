package dev.spacecraft.life.client;

import dev.spacecraft.life.probe.Conditions;
import dev.spacecraft.life.probe.Dial;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Monta as paginas do relatorio de um mundo. */
public final class ReportBook {
    private static final int WIDTH = 114, LINES = 14;

    public static void open(Conditions c) { Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages(c)))); }

    /** Leitor de bolso: a primeira parte e o aviso de que o resto pede o Analisador. */
    public static void glance(Conditions c) {
        List<Component> out = new ArrayList<>();
        section(out, c.name(), basics(c), false);
        section(out, t("more"), List.of(t("more_hint")), false);
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(out)));
    }

    private static MutableComponent t(String k, Object... a) { return Component.translatable("gui.spacecraft.report." + k, a); }
    private static Component value(Component v) { return v.copy().withStyle(ChatFormatting.DARK_BLUE); }

    private static List<Component> basics(Conditions c) {
        List<Component> first = new ArrayList<>();
        first.add(t("pressure", value(Dial.BAROMETER.text(c.number("atmosphere", "pressure")))));
        first.add(t("gravity", value(Dial.GRAVIMETER.text(c.number(null, "gravity")))));
        first.add(t("day", value(Dial.THERMOMETER.text(c.number("temperature", "day")))));
        first.add(t("night", value(Dial.THERMOMETER.text(c.number("temperature", "night")))));
        first.add(t("radiation", value(Dial.RADIOMETER.text(c.number(null, "radiation")))));
        first.add(t("wind", value(t("wind." + (int) Math.min(3, Math.ceil(c.number("atmosphere", "wind") * 3))))));
        first.add(t("magnetic", value(t("magnetic." + (c.number("conditions", "magnetic_field") <= 0.05 ? "none" : c.number("conditions", "magnetic_field") < 2 ? "some" : "strong")))));
        first.add(Component.empty());
        first.add(t(c.breathable() ? "breathable" : "deadly").withStyle(c.breathable() ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
        return first;
    }

    static List<Component> pages(Conditions c) {
        List<Component> out = new ArrayList<>();
        section(out, c.name(), basics(c), false);
        section(out, t("gases"), c.gases(), false);
        section(out, t("minerals"), c.minerals(), false);
        section(out, t("formations"), c.formations(), false);
        section(out, t("life"), c.life(), true);
        return out;
    }

    /** Uma parte do relatorio, quebrada em quantas paginas precisar. */
    private static void section(List<Component> out, Component title, List<Component> lines, boolean gaps) {
        var font = Minecraft.getInstance().font;
        MutableComponent head = title.copy().withStyle(ChatFormatting.BOLD).append("\n\n"), page = Component.empty().append(head);
        int used = 2;
        if (lines.isEmpty()) lines = List.of(Component.translatable("gui.spacecraft.scan.none").withStyle(ChatFormatting.GRAY));
        for (Component l : lines) {
            int need = Math.max(1, font.split(l, WIDTH).size()) + (gaps ? 1 : 0);
            if (used + need > LINES + (gaps ? 1 : 0)) { out.add(page); page = Component.empty(); used = 0; }
            page.append(l).append(gaps ? "\n\n" : "\n");
            used += need;
        }
        out.add(page);
    }
}
