package dev.spacecraft.life.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.core.Body;
import dev.spacecraft.life.machine.AssemblerEntity;
import dev.spacecraft.life.machine.RouteEntity;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.machine.MachineMenu;
import dev.spacecraft.life.recipe.AssemblyRecipe;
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

/** A tela de todas as maquinas: chapa pintada, latao e ponteiros. O fundo vem pronto em textures/gui/maquina; aqui so o que se mexe. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int TEXT = 0xFFF2EDDA, DIM = 0xFFA8B2B0, BAD = 0xFFFF9A6A, INK = 0xFF26221C;
    private static final ResourceLocation PARTS = art("pecas");
    private final ResourceLocation back;
    /** Os ponteiros andam com peso ate o valor. */
    private float needle = -1, air = -1;
    private final MachineEntity m;
    private final MachineKind k;
    private List<Component> tip = List.of();

    public MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        m = menu.machine;
        k = m.kind;
        back = art(k.id);
        imageWidth = k.width();
        imageHeight = k.playerY() + 84;
    }

    private static ResourceLocation art(String n) { return SpaceCraft.id("textures/gui/maquina/" + n + ".png"); }
    private CompoundTag v() { return m.view; }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        tip = List.of();
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        if (!tip.isEmpty() && hoveredSlot == null) g.renderComponentTooltip(font, tip, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        if (k != MachineKind.ROUTE) g.drawString(font, title, (imageWidth - font.width(title)) / 2, 7, TEXT, false);
    }

    private boolean over(int x, int y, int w, int h, int mx, int my) { return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h; }

    private void part(GuiGraphics g, int x, int y, int u, int w, int v, int h) { g.blit(PARTS, x, y, u, v, w, h, 256, 64); }

    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(back, x, y, 0, 0, imageWidth, imageHeight, k == MachineKind.ROUTE ? 512 : 256, 256);
        if (k == MachineKind.ASSEMBLER) { assembler(g, x, y, mx, my); return; }
        if (k == MachineKind.ROUTE) { route(g, x, y, mx, my); return; }
        if (k.energy > 0) energy(g, 31, 48, 20, mx, my);
        for (int i = 0; i < k.tanks(); i++) tank(g, i, mx, my);
        float f = progress();
        if (k.processor()) arrow(g, x + k.arrowX(), y + 41, f);
        else if (k == MachineKind.COMBUSTION || k == MachineKind.FUSION) {
            int n = Math.round(11 * f);
            part(g, x + 83, y + 64 - n, 24, 14, 11 - n, n);
        }
        if (k == MachineKind.STATION) modules(g, mx, my);
        if (k == MachineKind.BATTERY) wheels(g, 130, 39, 6, v().getInt("e") / 1000);
        if (k.generator()) {
            wheels(g, 130, 39, 6, v().getInt("rate"));
            if (over(118, 38, 70, 19, mx, my)) tip = List.of(Component.translatable("gui.spacecraft.rate", v().getInt("rate")));
        }
        if (k == MachineKind.DISTRIBUTOR) room(g, mx, my);
        if (k == MachineKind.THERMAL) thermometer(g, x, y);
        status(g, 10, 82, 176, 20);
    }

    private float progress() { int max = v().getInt("m"); return max == 0 ? 0 : Math.clamp(v().getInt("p") / (float) max, 0, 1); }

    /** Ponteiro em pixels inteiros, do zero embaixo a esquerda ate o cheio embaixo a direita. */
    private void hand(GuiGraphics g, int cx, int cy, int r, float f, int color) {
        double a = Math.toRadians(-225 + 270 * f), c = Math.cos(a), s = Math.sin(a);
        for (int i = -3; i <= r - 6; i++) {
            dot(g, cx + i * c, cy + i * s, color);
            if (i < (r - 6) / 2) dot(g, cx + i * c + 0.7 * s, cy + i * s - 0.7 * c, color);
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, INK);
        g.fill(cx - 1, cy - 1, cx, cy, 0xFF7A766A);
    }

    private static void dot(GuiGraphics g, double x, double y, int c) { int a = (int) Math.round(x), b = (int) Math.round(y); g.fill(a, b, a + 1, b + 1, c); }

    private float ease(float now, float to) { return now < 0 ? to : now + (to - now) * Math.min(1, minecraft.getTimer().getRealtimeDeltaTicks() * 0.25f); }

    private void energy(GuiGraphics g, int cx, int cy, int r, int mx, int my) {
        int e = v().getInt("e");
        needle = ease(needle, e / (float) k.energy);
        hand(g, leftPos + cx, topPos + cy, r, needle, 0xFFC8321E);
        if (over(cx - r, cy - r, r * 2, r * 2, mx, my)) tip = List.of(Component.translatable("gui.spacecraft.energy", fmt(e), fmt(k.energy)));
    }

    private void tank(GuiGraphics g, int i, int mx, int my) {
        int tx = k.tankX(i), w = k.tankWidth() - 6, x = leftPos + tx + 3, y = topPos + 23, h = 50;
        FluidStack f = v().contains("f") ? m.viewFluid(i) : FluidStack.EMPTY;
        if (!f.isEmpty()) {
            var ext = IClientFluidTypeExtensions.of(f.getFluid());
            int c = ext.getTintColor(f), fill = Math.clamp(Math.round(h * f.getAmount() / (float) k.tankSize()), 1, h);
            var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(f));
            g.enableScissor(x, y + h - fill, x + w, y + h);
            for (int o = 0; o < fill; o += 16) for (int a = 0; a < w; a += 16)
                g.blit(x + a, y + h - 16 - o, 0, 16, 16, sprite, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
            g.disableScissor();
            g.fill(x, y + h - fill, x + w, y + h - fill + 1, 0x60FFFFFF);
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        part(g, x, y, 0, 3, 16, 48);
        part(g, x + w - 2, y, 12, 1, 16, 48);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        if (over(tx, 19, w + 6, 58, mx, my)) tip = List.of(f.isEmpty() ? Component.translatable("gui.spacecraft.tank_empty") : f.getHoverName(),
                Component.translatable("gui.spacecraft.tank", fmt(f.getAmount()), fmt(k.tankSize())));
    }

    private void arrow(GuiGraphics g, int x, int y, float f) { part(g, x, y, 0, Math.round(24 * f), 0, 15); }

    /** Contador mecanico: um algarismo por roda, zeros da frente apagados. */
    private void wheels(GuiGraphics g, int x, int y, int n, int value) {
        String s = Math.abs(value) + "";
        if (value < 0) s = "-" + s;
        for (int i = 0; i < n; i++) {
            int at = i - n + s.length();
            g.drawString(font, at < 0 ? "0" : s.charAt(at) + "", leftPos + x + 2 + i * 9, topPos + y + 5, at < 0 ? 0xFF5A554A : TEXT, false);
        }
    }

    private void room(GuiGraphics g, int mx, int my) {
        CompoundTag t = v();
        air = ease(air, Math.clamp(t.getInt("air") / 100f, 0, 1));
        hand(g, leftPos + 124, topPos + 48, 18, air, INK);
        if (over(106, 30, 36, 36, mx, my)) tip = List.of(Component.translatable("gui.spacecraft.air", t.getInt("air")));
        String[] now = {t.getInt("vol") + "", t.getInt("temp") + "\u00b0", t.getInt("filter") + "%"}, key = {"volume", "temp", "filter"};
        for (int i = 0; i < 3; i++) {
            g.drawString(font, now[i], leftPos + 187 - font.width(now[i]), topPos + 25 + i * 19, i == 2 && t.getInt("filter") < 15 ? BAD : TEXT, false);
            if (over(146, 20 + i * 19, 44, 17, mx, my)) tip = List.of(Component.translatable("gui.spacecraft." + key[i], t.getInt(key[i].substring(0, i == 0 ? 3 : key[i].length()))));
        }
    }

    /** De -20 a 60 graus na escala; fora dela a coluna para na ponta e o contador diz o valor. */
    private void thermometer(GuiGraphics g, int x, int y) {
        int t = v().getInt("temp"), n = Math.clamp(Math.round((t + 20) / 80f * 40), 0, 44);
        g.fill(x + 75, y + 69 - n, x + 77, y + 69, 0xFFD03A24);
        wheels(g, 108, 39, 5, t);
    }

    private List<String> installed() { return m.items.getStackInSlot(0).getOrDefault(LifeContent.MODULES, List.of()); }

    private void modules(GuiGraphics g, int mx, int my) {
        List<String> l = installed();
        for (int n = 0; n < Math.min(6, l.size()); n++) {
            int x = 148 + n % 2 * 19, y = 21 + n / 2 * 18;
            ItemStack st = new ItemStack(LifeContent.item(l.get(n)));
            g.renderItem(st, leftPos + x, topPos + y);
            if (over(x, y, 17, 17, mx, my)) tip = List.of(st.getHoverName(), Component.translatable("gui.spacecraft.remove_module"));
        }
    }

    private static boolean bad(String s) { return s.startsWith("no_") || s.startsWith("missing") || s.equals("leaking") || s.equals("full") || s.startsWith("module_") || s.equals("route_no_ship") || s.equals("route_unknown"); }
    private Component state() { String s = v().getString("s"); return Component.translatable("status.spacecraft." + (s.isEmpty() ? "idle" : s)); }
    private Component hint() {
        int[] leak = v().getIntArray("leak");
        String s = v().getString("s");
        return leak.length == 3 ? Component.translatable("gui.spacecraft.leak", leak[0], leak[1], leak[2])
                : s.isEmpty() ? Component.empty() : Component.translatableWithFallback("hint.spacecraft." + s, "");
    }

    /** Luz: verde trabalhando ou pronto, laranja esperando, vermelha com problema. */
    private void lamp(GuiGraphics g, int x, int y) {
        String s = v().getString("s");
        part(g, leftPos + x, topPos + y, bad(s) ? 56 : s.isEmpty() || s.equals("idle") || s.equals("choose") ? 48 : 40, 6, 0, 6);
    }

    private void status(GuiGraphics g, int x, int y, int w, int h) {
        lamp(g, x + 5, y + h / 2 - 3);
        Component low = h > 16 ? hint() : Component.empty();
        boolean one = low.getString().isEmpty();
        slide(g, state(), leftPos + x + 15, topPos + y + (one ? h / 2 - 4 : 2), w - 19, bad(v().getString("s")) ? BAD : TEXT);
        if (!one) slide(g, low, leftPos + x + 15, topPos + y + 11, w - 19, DIM);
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
        energy(g, 168, 40, 19, mx, my);
        AssemblyRecipe r = AssemblerEntity.project(m.getLevel(), ResourceLocation.tryParse(v().getString("project")));
        boolean started = v().getBoolean("started");
        if (!started) { side(g, 11, 20, false, mx, my); side(g, 129, 20, true, mx, my); }
        if (r != null) {
            Component n = r.result().getHoverName();
            slide(g, n, x + Math.max(28, 76 - font.width(n) / 2), y + 23, 96, TEXT);
            int stage = started ? v().getInt("stage") : 0, total = r.stages().size(), sw = 130 / total;
            for (int i = 0; i < total; i++) {
                int a = x + 11 + i * sw;
                float f = i < stage ? 1 : i > stage || !started ? 0 : progress();
                g.fill(a, y + 37, a + sw - 2, y + 42, 0xFF17120E);
                int fill = Math.round((sw - 4) * f);
                g.fill(a + 1, y + 38, a + 1 + fill, y + 41, 0xFFE07E2C);
                g.fill(a + 1, y + 38, a + 1 + fill, y + 39, 0xFFFFE49A);
            }
            AssemblyRecipe.Stage s = r.stages().get(Math.min(stage, total - 1));
            slide(g, Component.translatable("gui.spacecraft.stage", stage + 1, total, Component.translatable("assembly.spacecraft.stage." + s.name())), x + 11, y + 45, 132, TEXT);
            int[] given = v().getIntArray("given");
            for (int i = 0; i < s.items().size(); i++) {
                SizedIngredient in = s.items().get(i);
                ItemStack[] all = in.getItems();
                if (all.length == 0) continue;
                ItemStack st = all[(int) (net.minecraft.Util.getMillis() / 1200 % all.length)];
                int ix = 11 + i * 18, left = in.count() - (i < given.length && started ? given[i] : 0);
                if (left <= 0) g.fill(x + ix, y + 56, x + ix + 17, y + 71, 0xFF3E7A48);
                g.renderItem(st, x + ix, y + 55);
                g.renderItemDecorations(font, st, x + ix, y + 55, left <= 0 ? "" : left + "");
                if (over(ix, 55, 17, 17, mx, my)) tip = List.of(st.getHoverName(), Component.translatable(left <= 0 ? "gui.spacecraft.part_ok" : "gui.spacecraft.part_left", left));
            }
        }
        arrow(g, x + 128, y + 95, started ? progress() : 0);
        status(g, 10, 123, 116, 15);
        plate(g, 130, 123, 56, Component.translatable(started ? "gui.spacecraft.cancel" : "gui.spacecraft.start"), mx, my);
    }

    // ------------------------------------------------ mesa de trajetoria

    private Body body(String key) {
        Body from = RouteEntity.origin(m.getLevel(), m.getBlockPos());
        return from == null || v().getString(key).isEmpty() ? null : from.system.body(v().getString(key));
    }

    private void route(GuiGraphics g, int x, int y, int mx, int my) {
        energy(g, 221, 102, 18, mx, my);
        Body from = body("from"), to = body("to");
        int need = v().getInt("need");
        if (from != null && to != null) {
            boolean busy = v().getString("s").equals("route_plotting");
            double done = need >= 0 ? 1 : busy ? v().getInt("p") / (double) RouteEntity.TIME : 0;
            g.enableScissor(x + 12, y + 16, x + 192, y + 124);
            g.drawManaged(() -> RouteMap.draw(g, x + 12, y + 12, 180, 116, from, to, v().getBoolean("back"), done, need >= 0));
            g.disableScissor();
        }
        side(g, 200, 11, false, mx, my);
        side(g, 288, 11, true, mx, my);
        if (to != null) {
            Component n = Component.translatable("spacecraft.body." + to.id);
            slide(g, n, x + Math.max(217, 250 - font.width(n) / 2), y + 14, 66, TEXT);
        }
        boolean back = v().getBoolean("back");
        slide(g, Component.translatable(back ? "gui.spacecraft.route_back" : "gui.spacecraft.route_go"), x + 204, y + 34, 64, back ? 0xFFFFE49A : TEXT);
        g.fill(x + 272, y + 34, x + 296, y + 42, 0xFF0E0F10);
        part(g, x + (back ? 286 : 271), y + 33, 110, 10, 30, 10);
        ResourceLocation ship = ResourceLocation.tryParse(v().getString("ship"));
        if (!v().getString("ship").isEmpty() && ship != null) {
            Component n = BuiltInRegistries.ITEM.get(ship).getDescription();
            slide(g, n, x + 234, y + 55, 62, TEXT);
            int have = v().getInt("have"), tank = v().getInt("tank");
            slide(g, Component.translatable(have < 0 ? "gui.spacecraft.route_tank" : "gui.spacecraft.route_have", have < 0 ? fmt(tank) : fmt(have), fmt(tank)), x + 234, y + 66, 62, DIM);
            if (over(230, 51, 70, 26, mx, my)) tip = List.of(n, Component.translatable("fluid_type.spacecraft." + v().getString("fuel")));
        }
        boolean hot = over(259, 86, 28, 28, mx, my);
        part(g, x + 260, y + 87, hot ? 44 : 16, 27, 20, 27);
        Component plot = Component.translatable("gui.spacecraft.route_plot");
        g.drawString(font, plot, x + 274 - font.width(plot) / 2, y + 121, TEXT, false);
        wheels(g, 206, 137, 6, Math.max(0, need));
        g.drawString(font, "mB", x + 268, y + 142, TEXT, false);
        lamp(g, 195, 164);
        int yy = y + 163;
        String s = v().getString("s");
        boolean fits = need <= v().getInt("tank");
        Component a = need < 0 ? state() : Component.translatable("status.spacecraft.route_done");
        Component b = need < 0 ? hint() : fits ? Component.translatable("fluid_type.spacecraft." + v().getString("fuel")) : Component.translatable("gui.spacecraft.route_too_far");
        for (var line : font.split(a, 92)) { g.drawString(font, line, x + 204, yy, need < 0 && bad(s) ? BAD : TEXT, false); yy += 10; }
        for (var line : font.split(b, 92)) { g.drawString(font, line, x + 204, yy, need >= 0 && !fits ? BAD : DIM, false); yy += 10; }
    }

    private void side(GuiGraphics g, int x, int y, boolean right, int mx, int my) {
        part(g, leftPos + x, topPos + y, right ? 94 : 80, 12, over(x, y, 12, 14, mx, my) ? 42 : 28, 14);
    }

    private void plate(GuiGraphics g, int x, int y, int w, Component c, int mx, int my) {
        int v = over(x, y, w, 14, mx, my) ? 14 : 0;
        part(g, leftPos + x, topPos + y, 80, w - 4, v, 14);
        part(g, leftPos + x + w - 4, topPos + y, 140, 4, v, 14);
        g.drawString(font, c, leftPos + x + (w - font.width(c)) / 2, topPos + y + 3, TEXT, true);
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
            if (!started && over(11, 20, 12, 14, mx, my)) return press(AssemblerEntity.PREV);
            if (!started && over(129, 20, 12, 14, mx, my)) return press(AssemblerEntity.NEXT);
            if (over(130, 123, 56, 14, mx, my)) return press(started ? AssemblerEntity.CANCEL : AssemblerEntity.START);
        }
        if (k == MachineKind.ROUTE) {
            if (over(200, 11, 12, 14, mx, my)) return press(RouteEntity.PREV);
            if (over(288, 11, 12, 14, mx, my)) return press(RouteEntity.NEXT);
            if (over(200, 30, 100, 16, mx, my)) return press(RouteEntity.BACK);
            if (over(259, 86, 28, 28, mx, my)) return press(RouteEntity.PLOT);
        }
        if (k == MachineKind.STATION) for (int n = 0; n < installed().size(); n++)
            if (over(148 + n % 2 * 19, 21 + n / 2 * 18, 17, 17, mx, my)) return press(n);
        return super.mouseClicked(dx, dy, b);
    }

    private static String fmt(int n) { return n >= 1_000_000 ? String.format("%.1fM", n / 1e6) : n >= 10_000 ? n / 1000 + "k" : n + ""; }
}
