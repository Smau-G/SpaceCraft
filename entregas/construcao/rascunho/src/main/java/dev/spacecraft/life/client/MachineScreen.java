package dev.spacecraft.life.client;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.core.Body;
import dev.spacecraft.life.machine.AssemblerEntity;
import dev.spacecraft.life.machine.RouteEntity;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.machine.MachineMenu;
import dev.spacecraft.life.recipe.AssemblyRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/** A tela de todas as maquinas, no desenho do vanilla: painel cinza, espacos fundos e um visor escuro com o estado. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int TEXT = 0xFF404040, LCD = 0xFF7FE0C8, LCD_BAD = 0xFFFF7060, LCD_DIM = 0xFF4A8478;
    private final MachineEntity m;
    private final MachineKind k;
    private List<Component> tip = List.of();

    public MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        m = menu.machine;
        k = m.kind;
        imageWidth = 176;
        imageHeight = k.playerY() + 82;
    }

    private CompoundTag v() { return m.view; }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        tip = List.of();
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        if (!tip.isEmpty() && hoveredSlot == null) g.renderComponentTooltip(font, tip, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { g.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, TEXT, false); }

    private boolean over(int x, int y, int w, int h, int mx, int my) { return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h; }

    /** Moldura funda: escuro em cima e na esquerda, claro embaixo e na direita. */
    private void well(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, 0xFFFFFFFF);
        g.fill(x, y, x + w - 1, y + h - 1, 0xFF373737);
        g.fill(x + w - 1, y, x + w, y + 1, 0xFF8B8B8B);
        g.fill(x, y + h - 1, x + 1, y + h, 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void raised(GuiGraphics g, int x, int y, int w, int h, boolean hot) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 1, y + 1, x + w - 2, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, hot ? 0xFF7886C8 : 0xFF6F6F6F);
    }

    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x + 2, y, x + w - 2, y + h, 0xFF000000);
        g.fill(x, y + 2, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000);
        g.fill(x + 3, y + 1, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 1, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 1, y + 1, x + w - 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
        for (Slot s : menu.slots) well(g, x + s.x - 1, y + s.y - 1, 18, 18, 0xFF8B8B8B);

        if (k == MachineKind.ASSEMBLER) { assembler(g, x, y, mx, my); return; }
        if (k == MachineKind.ROUTE) { route(g, x, y, mx, my); return; }
        if (k.energy > 0) energy(g, x + 8, y + 18, 58, mx, my);
        for (int i = 0; i < k.tanks(); i++) tank(g, i, k.tankX(i), 18, mx, my);
        int max = v().getInt("m"), p = v().getInt("p");
        if (k.processor()) arrow(g, x + (k.in > 1 ? 86 : 84), y + 37, max == 0 ? 0 : p / (float) max);
        else if (k == MachineKind.COMBUSTION || k == MachineKind.FUSION) flame(g, x + 81, y + 57, max == 0 ? 0 : p / (float) max);
        if (k == MachineKind.STATION) modules(g, mx, my);
        if (k == MachineKind.DISTRIBUTOR || k == MachineKind.THERMAL || k.generator()) facts(g, x + 102, y + 18);
        lcd(g, x + 8, y + 80, 160, 20);
    }

    private void energy(GuiGraphics g, int x, int y, int h, int mx, int my) {
        well(g, x, y, 10, h, 0xFF2A1414);
        int e = v().getInt("e"), f = Math.round((h - 2) * (e / (float) k.energy));
        for (int i = 0; i < f; i++) {
            int yy = y + h - 2 - i;
            g.fill(x + 1, yy, x + 9, yy + 1, i % 3 == 2 ? 0xFF8A1C14 : 0xFFE0402C);
            if (i % 3 != 2) g.fill(x + 1, yy, x + 3, yy + 1, 0xFFFF8468);
        }
        if (over(x - leftPos, y - topPos, 10, h, mx, my)) tip = List.of(Component.translatable("gui.spacecraft.energy", fmt(e), fmt(k.energy)));
    }

    private void tank(GuiGraphics g, int i, int tx, int ty, int mx, int my) {
        int x = leftPos + tx, y = topPos + ty, h = 58;
        well(g, x, y, 16, h, 0xFF26282C);
        FluidStack f = v().contains("f") ? m.viewFluid(i) : FluidStack.EMPTY;
        if (!f.isEmpty()) {
            var ext = IClientFluidTypeExtensions.of(f.getFluid());
            int c = ext.getTintColor(f), fill = Math.max(1, Math.round((h - 2) * f.getAmount() / (float) k.tankSize()));
            var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(f));
            g.enableScissor(x + 1, y + h - 1 - fill, x + 15, y + h - 1);
            for (int o = 0; o < fill; o += 16)
                g.blit(x + 1, y + h - 17 - o, 0, 16, 16, sprite, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
            g.disableScissor();
        }
        for (int s = 1; s < 4; s++) g.fill(x + 1, y + h * s / 4, x + (s == 2 ? 8 : 5), y + h * s / 4 + 1, 0xFF9A2A20);
        if (over(tx, ty, 16, h, mx, my)) tip = List.of(f.isEmpty() ? Component.translatable("gui.spacecraft.tank_empty") : f.getHoverName(),
                Component.translatable("gui.spacecraft.tank", fmt(f.getAmount()), fmt(k.tankSize())));
    }

    private void arrow(GuiGraphics g, int x, int y, float f) {
        shape(g, x, y, 24, 0xFF8B8B8B);
        g.enableScissor(x, y, x + Math.round(24 * f), y + 16);
        shape(g, x, y, 24, 0xFFFFFFFF);
        g.disableScissor();
    }

    private void shape(GuiGraphics g, int x, int y, int w, int c) {
        g.fill(x, y + 6, x + w - 8, y + 10, c);
        for (int i = 0; i < 8; i++) g.fill(x + w - 8 + i, y + i, x + w - 7 + i, y + 16 - i, c);
    }

    private void flame(GuiGraphics g, int x, int y, float f) {
        String[] px = {"......#.......", "......##......", "...#..###.....", "...##.####....", "..#####.##.#..", "..####..#####.", ".####....####.", ".###......###.", ".###......###.", "..##......##..", "...##....##..."};
        for (int r = 0; r < px.length; r++) for (int c = 0; c < 14; c++) if (px[r].charAt(c) == '#') {
            boolean on = r >= px.length * (1 - f) && f > 0;
            g.fill(x + c, y + r, x + c + 1, y + r + 1, on ? r < 5 ? 0xFFF8C030 : 0xFFF07820 : 0xFF8B8B8B);
        }
    }

    private void line(GuiGraphics g, int x, int y, String key, Object... a) { g.drawString(font, Component.translatable(key, a), x, y, TEXT, false); }

    private void facts(GuiGraphics g, int x, int y) {
        CompoundTag t = v();
        if (k == MachineKind.DISTRIBUTOR) {
            line(g, x, y, "gui.spacecraft.air", t.getInt("air"));
            line(g, x, y + 12, "gui.spacecraft.volume", t.getInt("vol"));
            line(g, x, y + 24, "gui.spacecraft.temp", t.getInt("temp"));
            line(g, x, y + 36, "gui.spacecraft.filter", t.getInt("filter"));
        } else if (k == MachineKind.THERMAL) {
            String s = t.getInt("temp") + "\u00b0C";
            g.pose().pushPose();
            g.pose().translate(leftPos + 88 - font.width(s), y + 14, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(font, s, 0, 0, TEXT, false);
            g.pose().popPose();
        } else line(g, x, y + 22, "gui.spacecraft.rate", t.getInt("rate"));
    }

    private List<String> installed() { return m.items.getStackInSlot(0).getOrDefault(LifeContent.MODULES, List.of()); }

    private void modules(GuiGraphics g, int mx, int my) {
        List<String> l = installed();
        well(g, leftPos + 101, topPos + 18, 67, 58, 0xFF10181C);
        for (int i = 0; i < 3; i++) for (int c = 0; c < 2; c++) {
            int n = i * 2 + c, x = 108 + c * 28, y = 20 + i * 18;
            g.fill(leftPos + x, topPos + y, leftPos + x + 18, topPos + y + 18, n < l.size() ? 0xFF1E3A40 : 0xFF162226);
            if (n >= l.size()) continue;
            ItemStack st = new ItemStack(LifeContent.item(l.get(n)));
            g.renderItem(st, leftPos + x + 1, topPos + y + 1);
            if (over(x, y, 18, 18, mx, my)) tip = List.of(st.getHoverName(), Component.translatable("gui.spacecraft.remove_module"));
        }
    }

    private void lcd(GuiGraphics g, int x, int y, int w, int h) {
        well(g, x, y, w, h, 0xFF10181C);
        String s = v().getString("s");
        boolean bad = s.startsWith("no_") || s.startsWith("missing") || s.equals("leaking") || s.equals("full") || s.startsWith("module_");
        Component t = Component.translatable("status.spacecraft." + (s.isEmpty() ? "idle" : s));
        if (h > 12) {
            int[] leak = v().getIntArray("leak");
            Component low = leak.length == 3 ? Component.translatable("gui.spacecraft.leak", leak[0], leak[1], leak[2])
                    : s.isEmpty() ? Component.empty() : Component.translatableWithFallback("hint.spacecraft." + s, "");
            boolean one = low.getString().isEmpty();
            slide(g, t, x + 4, y + (one ? 6 : 2), w - 8, bad ? LCD_BAD : LCD);
            if (!one) slide(g, low, x + 4, y + 11, w - 8, LCD_DIM);
        } else slide(g, t, x + 3, y + 2, w - 6, bad ? LCD_BAD : LCD);
    }

    /** Texto que nao cabe corre de um lado para o outro, como nos botoes do vanilla. */
    private void slide(GuiGraphics g, Component t, int x, int y, int w, int color) {
        int over = font.width(t) - w;
        if (over <= 0) { g.drawString(font, t, x, y, color, false); return; }
        double turn = Math.max(over * 0.5, 3), wave = Math.sin(Math.PI / 2 * Math.cos(Math.PI * 2 * net.minecraft.Util.getMillis() / 1000.0 / turn)) / 2 + 0.5;
        g.enableScissor(x, y - 1, x + w, y + 9);
        g.drawString(font, t, x - (int) (wave * over), y, color, false);
        g.disableScissor();
    }

    // ------------------------------------------------ hangar

    private void assembler(GuiGraphics g, int x, int y, int mx, int my) {
        energy(g, x + 158, y + 18, 62, mx, my);
        AssemblyRecipe r = AssemblerEntity.project(m.getLevel(), ResourceLocation.tryParse(v().getString("project")));
        boolean started = v().getBoolean("started");
        if (!started) { button(g, 8, 18, 12, 14, "<", mx, my); button(g, 142, 18, 12, 14, ">", mx, my); }
        well(g, x + 22, y + 18, 118, 14, 0xFF10181C);
        if (r != null) {
            Component n = r.result().getHoverName();
            slide(g, n, x + Math.max(25, 81 - font.width(n) / 2), y + 21, 112, LCD);
            int stage = started ? v().getInt("stage") : 0, total = r.stages().size();
            int sw = 146 / total;
            for (int i = 0; i < total; i++) {
                int a = x + 8 + i * sw;
                float f = i < stage ? 1 : i > stage || !started ? 0 : v().getInt("m") == 0 ? 0 : v().getInt("p") / (float) v().getInt("m");
                g.fill(a, y + 35, a + sw - 2, y + 40, 0xFF373737);
                g.fill(a + 1, y + 36, a + 1 + Math.round((sw - 4) * f), y + 39, 0xFF50C878);
            }
            AssemblyRecipe.Stage s = r.stages().get(Math.min(stage, total - 1));
            g.drawString(font, Component.translatable("gui.spacecraft.stage", stage + 1, total, Component.translatable("assembly.spacecraft.stage." + s.name())), x + 8, y + 43, TEXT, false);
            int[] given = v().getIntArray("given");
            for (int i = 0; i < s.items().size(); i++) {
                SizedIngredient in = s.items().get(i);
                ItemStack[] all = in.getItems();
                if (all.length == 0) continue;
                ItemStack st = all[(int) (net.minecraft.Util.getMillis() / 1200 % all.length)];
                int ix = 8 + i * 18, left = in.count() - (i < given.length && started ? given[i] : 0);
                well(g, x + ix, y + 54, 18, 18, left <= 0 ? 0xFF4E8A5C : 0xFF8B8B8B);
                g.renderItem(st, x + ix + 1, y + 55);
                g.renderItemDecorations(font, st, x + ix + 1, y + 55, left <= 0 ? "" : left + "");
                if (over(ix, 54, 18, 18, mx, my)) {
                    List<Component> l = new ArrayList<>();
                    l.add(st.getHoverName());
                    l.add(Component.translatable(left <= 0 ? "gui.spacecraft.part_ok" : "gui.spacecraft.part_left", left));
                    tip = l;
                }
            }
        }
        float f = !started || v().getInt("m") == 0 ? 0 : v().getInt("p") / (float) v().getInt("m");
        arrow(g, x + 119, y + 93, f);
        lcd(g, x + 8, y + 121, 108, 12);
        button(g, 119, 121, 49, 12, Component.translatable(started ? "gui.spacecraft.cancel" : "gui.spacecraft.start").getString(), mx, my);
    }

    // ------------------------------------------------ mesa de trajetoria

    private Body body(String key) {
        Body from = RouteEntity.origin(m.getLevel(), m.getBlockPos());
        return from == null || v().getString(key).isEmpty() ? null : from.system.body(v().getString(key));
    }

    private void route(GuiGraphics g, int x, int y, int mx, int my) {
        well(g, x + 8, y + 17, 149, 62, 0xFF070B14);
        energy(g, x + 158, y + 17, 62, mx, my);
        Body from = body("from"), to = body("to");
        int need = v().getInt("need");
        if (from != null && to != null) {
            boolean busy = v().getString("s").equals("route_plotting");
            double done = need >= 0 ? 1 : busy ? v().getInt("p") / (double) RouteEntity.TIME : 0;
            g.enableScissor(x + 9, y + 18, x + 156, y + 78);
            g.drawManaged(() -> RouteMap.draw(g, x + 9, y + 18, 147, 60, from, to, v().getBoolean("back"), done, need >= 0));
            g.disableScissor();
        }
        button(g, 8, 82, 12, 14, "<", mx, my);
        button(g, 91, 82, 12, 14, ">", mx, my);
        well(g, x + 21, y + 82, 69, 14, 0xFF10181C);
        if (to != null) {
            Component n = Component.translatable("spacecraft.body." + to.id);
            slide(g, n, x + Math.max(24, 55 - font.width(n) / 2), y + 85, 63, LCD);
        }
        button(g, 105, 82, 63, 14, Component.translatable(v().getBoolean("back") ? "gui.spacecraft.route_back" : "gui.spacecraft.route_go").getString(), mx, my);
        ResourceLocation ship = ResourceLocation.tryParse(v().getString("ship"));
        if (!v().getString("ship").isEmpty() && ship != null) {
            Component n = BuiltInRegistries.ITEM.get(ship).getDescription();
            slide(g, n, x + 30, y + 101, 72, TEXT);
            int have = v().getInt("have"), tank = v().getInt("tank");
            line(g, x + 30, y + 110, have < 0 ? "gui.spacecraft.route_tank" : "gui.spacecraft.route_have", have < 0 ? fmt(tank) : fmt(have), fmt(tank));
            if (over(30, 100, 72, 20, mx, my)) tip = List.of(n, Component.translatable("fluid_type.spacecraft." + v().getString("fuel")));
        }
        button(g, 105, 102, 63, 14, Component.translatable("gui.spacecraft.route_plot").getString(), mx, my);
        well(g, x + 8, y + 121, 160, 22, 0xFF10181C);
        String st = v().getString("s");
        if (need >= 0) {
            boolean fits = need <= v().getInt("tank");
            slide(g, Component.translatable("gui.spacecraft.route_need", String.format(net.minecraft.client.Minecraft.getInstance().getLocale(), "%,d", need)), x + 12, y + 124, 152, LCD);
            slide(g, fits ? Component.translatable("fluid_type.spacecraft." + v().getString("fuel")) : Component.translatable("gui.spacecraft.route_too_far"), x + 12, y + 133, 152, fits ? LCD_DIM : LCD_BAD);
        } else {
            boolean bad = st.equals("no_power") || st.equals("route_no_ship") || st.equals("route_unknown");
            Component low = Component.translatableWithFallback("hint.spacecraft." + st, "");
            boolean one = low.getString().isEmpty();
            slide(g, Component.translatable("status.spacecraft." + (st.isEmpty() ? "idle" : st)), x + 12, y + (one ? 128 : 124), 152, bad ? LCD_BAD : LCD);
            if (!one) slide(g, low, x + 12, y + 133, 152, LCD_DIM);
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String s, int mx, int my) {
        raised(g, leftPos + x, topPos + y, w, h, over(x, y, w, h, mx, my));
        g.drawString(font, s, leftPos + x + (w - font.width(s)) / 2 + (w < 20 ? 1 : 0), topPos + y + (h - 8) / 2, 0xFFFFFFFF, true);
    }

    private boolean press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        return true;
    }

    @Override public boolean mouseClicked(double dx, double dy, int b) {
        int mx = (int) dx, my = (int) dy;
        if (k == MachineKind.ASSEMBLER) {
            boolean started = v().getBoolean("started");
            if (!started && over(8, 18, 12, 14, mx, my)) return press(AssemblerEntity.PREV);
            if (!started && over(142, 18, 12, 14, mx, my)) return press(AssemblerEntity.NEXT);
            if (over(119, 121, 49, 12, mx, my)) return press(started ? AssemblerEntity.CANCEL : AssemblerEntity.START);
        }
        if (k == MachineKind.ROUTE) {
            if (over(8, 82, 12, 14, mx, my)) return press(RouteEntity.PREV);
            if (over(91, 82, 12, 14, mx, my)) return press(RouteEntity.NEXT);
            if (over(105, 82, 63, 14, mx, my)) return press(RouteEntity.BACK);
            if (over(105, 102, 63, 14, mx, my)) return press(RouteEntity.PLOT);
        }
        if (k == MachineKind.STATION) for (int n = 0; n < installed().size(); n++)
            if (over(108 + n % 2 * 28, 20 + n / 2 * 18, 18, 18, mx, my)) return press(n);
        return super.mouseClicked(dx, dy, b);
    }

    private static String fmt(int n) { return n >= 1_000_000 ? String.format("%.1fM", n / 1e6) : n >= 10_000 ? n / 1000 + "k" : n + ""; }
}
