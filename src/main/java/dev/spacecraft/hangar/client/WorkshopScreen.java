package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.Color;
import dev.spacecraft.hangar.HangarNet;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.hangar.PartItems;
import dev.spacecraft.hangar.Parts;
import dev.spacecraft.hangar.ShipStats;
import dev.spacecraft.hangar.Voice;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Oficina: a nave gira de verdade na tela enquanto se troca peca, tinta, desenho, nome e genio. Nada muda na nave ate confirmar. */
public final class WorkshopScreen extends Screen {
    private static final int PANEL = 152, FACE = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, SHADE = 0xFF555555, INK = 0xFF404040, SLOT = 0xFF8B8B8B;
    private enum Tab { PARTS, PAINT, SOUL }

    private final ShipEntity ship;
    private final String id;
    private final CompoundTag parts;
    private final float[] box;
    private Tab tab;
    private int channel;
    private float yaw = 215, tilt = 16, zoom = 1, spin = 1;
    private EditBox name;
    private Component hint;

    public WorkshopScreen(ShipEntity s) {
        super(Component.translatable("spacecraft.workshop"));
        ship = s;
        id = s.shipId();
        parts = s.parts().copy();
        tab = Parts.slots(id).isEmpty() ? Tab.PAINT : Tab.PARTS;
        List<ShipMesh> all = HangarShip.meshes(id, parts).stream().map(k -> { ShipMesh m = ShipMesh.of(k).reset(); Motion.apply(m, still(), Motion.Action.NONE); return m.pose(); }).toList();
        box = ShipMesh.bounds(all);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static ShipPose still() {
        ShipPose p = new ShipPose();
        p.gear = 1; p.canopy = 1; p.air = 1; p.lights = true;
        p.seconds = net.minecraft.Util.getMillis() % 3600000 / 1000F;
        return p;
    }

    // ---------------------------------------------------------------- controles

    @Override protected void init() {
        int x = 8, w = PANEL - 16, y = 22;
        List<Tab> tabs = new ArrayList<>(List.of(Tab.values()));
        if (Parts.slots(id).isEmpty()) tabs.remove(Tab.PARTS);
        int tw = w / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            Button b = Button.builder(Component.translatable("spacecraft.workshop." + t.name().toLowerCase(java.util.Locale.ROOT)), q -> { tab = t; rebuildWidgets(); }).bounds(x + i * tw, y, tw, 16).build();
            b.active = t != tab;
            addRenderableWidget(b);
        }
        y += 24;
        name = null;
        switch (tab) {
            case PARTS -> {
                for (Parts.Slot s : Parts.slots(id)) {
                    arrows(x, y + gap(), w, d -> {
                        CompoundTag t = parts.getCompound("slots");
                        String v = s.options().get(Math.floorMod(s.options().indexOf(Parts.chosen(id, s, parts)) + d, s.options().size()));
                        if (v.equals(s.options().get(0))) t.remove(s.id()); else t.putString(s.id(), v);
                        parts.put("slots", t);
                    });
                    y += step();
                }
            }
            case PAINT -> {
                String[] c = {"hull", "stripe", "detail"};
                for (int i = 0; i < 3; i++) {
                    int k = i;
                    Button b = Button.builder(Component.translatable("spacecraft.workshop." + c[i]), q -> { channel = k; rebuildWidgets(); }).bounds(x + i * (w / 3), y, w / 3, 16).build();
                    b.active = channel != i;
                    addRenderableWidget(b);
                }
                arrows(x, height - 66, w, d -> {
                    var all = Livery.Pattern.values();
                    Livery l = Livery.of(id, parts);
                    paint(new Livery(l.hull(), l.stripe(), l.detail(), l.light(), all[Math.floorMod(l.pattern().ordinal() + d, all.length)]));
                });
            }
            case SOUL -> {
                name = new EditBox(font, x + 1, y + 10, w - 2, 16, Component.translatable("spacecraft.workshop.name"));
                name.setMaxLength(16);
                name.setValue(parts.getString("name"));
                name.setResponder(v -> { if (v.isBlank()) parts.remove("name"); else parts.putString("name", v); });
                addRenderableWidget(name);
                if (Voice.speaks(id)) arrows(x, y + 44, w, d -> parts.putString("voice", Voice.MOODS.get(Math.floorMod(Voice.MOODS.indexOf(Voice.mood(parts)) + d, Voice.MOODS.size()))));
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("spacecraft.workshop.done"), b -> { PacketDistributor.sendToServer(new HangarNet.Edit(ship.getId(), parts)); onClose(); }).bounds(x, height - 26, w / 2 - 1, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose()).bounds(x + w / 2 + 1, height - 26, w / 2 - 1, 18).build());
    }

    /** Tela baixa aperta as vagas para caberem todas acima dos botoes. */
    private int step() { return Math.clamp((height - 46 - 30) / Math.max(1, Parts.slots(id).size()), 21, 27); }
    private int gap() { return Math.min(9, step() - 14); }
    private void arrows(int x, int y, int w, java.util.function.IntConsumer go) {
        addRenderableWidget(Button.builder(Component.literal("<"), b -> go.accept(-1)).bounds(x, y, 14, 14).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> go.accept(1)).bounds(x + w - 14, y, 14, 14).build());
    }

    private void paint(Livery l) { parts.remove("paint"); l.save(parts); }

    private int swatchY() { return 68; }
    /** Quadradinhos de tinta: 18 cores em 6 por fila, depois as 7 luzes. */
    private int swatch(double mx, double my) {
        int n = Color.values().length, s = (PANEL - 16) / 6;
        for (int i = 0; i < n + Color.Light.values().length; i++) {
            int[] p = place(i, n, s);
            if (mx >= p[0] && mx < p[0] + p[2] && my >= p[1] && my < p[1] + p[3]) return i;
        }
        return -1;
    }
    private int[] place(int i, int n, int s) {
        if (i < n) return new int[] {8 + i % 6 * s, swatchY() + i / 6 * 16, s - 1, 15};
        int k = (PANEL - 16) / Color.Light.values().length;
        return new int[] {8 + (i - n) * k, swatchY() + (n + 5) / 6 * 16 + 14, k - 1, 13};
    }

    @Override public boolean mouseClicked(double mx, double my, int b) {
        if (super.mouseClicked(mx, my, b)) return true;
        int i = tab == Tab.PAINT ? swatch(mx, my) : -1, n = Color.values().length;
        if (i < 0) return false;
        Livery l = Livery.of(id, parts);
        Color c = i < n ? Color.values()[i] : null;
        paint(c == null ? new Livery(l.hull(), l.stripe(), l.detail(), Color.Light.values()[i - n], l.pattern())
                : new Livery(channel == 0 ? c : l.hull(), channel == 1 ? c : l.stripe(), channel == 2 ? c : l.detail(), l.light(), l.pattern()));
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.DYE_USE, 1));
        return true;
    }

    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (mx > PANEL) { yaw += (float) dx * 0.9F; tilt = Mth.clamp(tilt + (float) dy * 0.6F, -35, 80); spin = 0; return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) { zoom = Mth.clamp(zoom * (1 + (float) sy * 0.1F), 0.6F, 3); return true; }

    // ---------------------------------------------------------------- desenho

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        hint = null;
        super.render(g, mx, my, pt);
        g.drawString(font, title, 8, 8, INK, false);
        switch (tab) { case PARTS -> parts(g, mx, my); case PAINT -> paint(g, mx, my); case SOUL -> soul(g); }
        stats(g);
        if (hint != null) g.renderTooltip(font, font.split(hint, 190), mx, my);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // galpao: fundo escuro em faixas de chapa, com o chao mais claro
        g.fillGradient(PANEL, 0, width, height, 0xF0262A33, 0xF04A505C);
        for (int x = PANEL + 24; x < width; x += 48) g.fill(x, 0, x + 1, height * 3 / 4, 0x30000000);
        g.fill(PANEL, height * 3 / 4, width, height, 0x70101216);
        for (int x = PANEL; x < width; x += 12) g.fill(x, height * 3 / 4, x + 6, height * 3 / 4 + 3, 0xFFD9A137);
        ship3d(g, pt);
        g.fill(0, 0, PANEL, height, FACE);
        g.fill(0, 0, PANEL, 1, LIGHT); g.fill(0, 0, 1, height, LIGHT);
        g.fill(PANEL - 2, 0, PANEL, height, SHADE); g.fill(0, height - 1, PANEL, height, SHADE);
    }

    private void ship3d(GuiGraphics g, float pt) {
        yaw += spin * minecraft.getTimer().getRealtimeDeltaTicks() * 0.55F;
        float room = Math.min(width - PANEL, (height - 50) * 1.7F), k = room / box[3] * 0.80F * zoom;
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate((PANEL + width) / 2F, height / 2F - 14, 400);
        ps.scale(k, -k, k);
        ps.mulPose(Axis.XP.rotationDegrees(tilt));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(-box[0], -box[1], -box[2]);
        g.enableScissor(PANEL, 0, width, height);
        Lighting.setupForEntityInInventory();
        RenderSystem.enableDepthTest();
        CompoundTag clean = parts.copy();
        HangarShip.drawAtGround(ps, g.bufferSource(), LightTexture.FULL_BRIGHT, still(), id, clean, Motion.Action.NONE);
        g.flush();
        g.disableScissor();
        Lighting.setupFor3DItems();
        ps.popPose();
        RenderSystem.clear(256, Minecraft.ON_OSX);
    }

    private void parts(GuiGraphics g, int mx, int my) {
        int y = 46;
        boolean free = minecraft.player.getAbilities().instabuild;
        for (Parts.Slot s : Parts.slots(id)) {
            String v = Parts.chosen(id, s, parts), had = Parts.chosen(id, s, ship.parts());
            boolean have = free || v.equals(had) || v.equals("none") || minecraft.player.getInventory().findSlotMatchingItem(new ItemStack(PartItems.get(id, s.id(), v))) >= 0;
            g.drawString(font, Component.translatable("spacecraft.slot." + s.id()), 8, y, INK, false);
            sunk(g, 23, y + gap(), PANEL - 46, 14);
            Component c = Component.translatable("item.spacecraft." + PartItems.id(id, s.id(), v));
            g.drawCenteredString(font, font.plainSubstrByWidth(c.getString(), PANEL - 50), PANEL / 2, y + gap() + 3, have ? 0xFFFFFFFF : 0xFFFF7A66);
            if (mx > 22 && mx < PANEL - 22 && my > y + gap() && my < y + gap() + 15) {
                hint = v.equals("none") ? c : c.copy().append("\n").append(Component.translatable("spacecraft.part." + (Parts.weapon(s.id()) ? "ship" : id) + "." + s.id() + "." + v + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
                if (!have) hint = hint.copy().append("\n").append(Component.translatable("spacecraft.workshop.need").withStyle(net.minecraft.ChatFormatting.RED));
            }
            y += step();
        }
    }

    private void paint(GuiGraphics g, int mx, int my) {
        Livery l = Livery.of(id, parts);
        int n = Color.values().length, s = (PANEL - 16) / 6, over = swatch(mx, my);
        Color now = channel == 0 ? l.hull() : channel == 1 ? l.stripe() : l.detail();
        for (int i = 0; i < n + Color.Light.values().length; i++) {
            int[] p = place(i, n, s);
            boolean light = i >= n, on = light ? Color.Light.values()[i - n] == l.light() : Color.values()[i] == now;
            int[] ramp = light ? Color.Light.values()[i - n].ramp : channel == 0 ? Color.values()[i].hull : Color.values()[i].trim;
            g.fill(p[0], p[1], p[0] + p[2], p[1] + p[3], on ? 0xFFFFFFFF : i == over ? 0xFFE8E8E8 : 0xFF373737);
            g.fill(p[0] + 1, p[1] + 1, p[0] + p[2] - 1, p[1] + p[3] - 1, 0xFF000000 | ramp[light ? 2 : 4]);
            g.fill(p[0] + 1, p[1] + 1, p[0] + p[2] - 1, p[1] + 3, 0xFF000000 | ramp[light ? 1 : 2]);
            g.fill(p[0] + 1, p[1] + p[3] - 3, p[0] + p[2] - 1, p[1] + p[3] - 1, 0xFF000000 | ramp[light ? 3 : 7]);
            if (i == over) hint = Component.translatable("spacecraft." + (light ? "light." : "paint.") + (light ? Color.Light.values()[i - n].name() : Color.values()[i].name()).toLowerCase(java.util.Locale.ROOT));
        }
        g.drawString(font, Component.translatable("spacecraft.workshop.light"), 8, place(n, n, s)[1] - 10, INK, false);
        g.drawString(font, Component.translatable("spacecraft.workshop.pattern"), 8, height - 76, INK, false);
        sunk(g, 23, height - 66, PANEL - 46, 14);
        g.drawCenteredString(font, Component.translatable("spacecraft.pattern." + l.pattern().id()), PANEL / 2, height - 63, 0xFFFFFFFF);
    }

    private void soul(GuiGraphics g) {
        g.drawString(font, Component.translatable("spacecraft.workshop.name"), 8, 46, INK, false);
        if (!Voice.speaks(id)) return;
        String m = Voice.mood(parts);
        g.drawString(font, Component.translatable("spacecraft.workshop.voice"), 8, 80, INK, false);
        sunk(g, 23, 90, PANEL - 46, 14);
        g.drawCenteredString(font, Component.translatable("spacecraft.voice." + m), PANEL / 2, 93, 0xFFFFFFFF);
        if (!m.equals("mute")) g.drawWordWrap(font, Component.translatable("voice.spacecraft." + m + ".hello.0").withStyle(net.minecraft.ChatFormatting.ITALIC), 8, 112, PANEL - 18, INK);
    }

    /** Barras comparadas com a nave como ela esta agora: verde ganha, vermelho perde. */
    private void stats(GuiGraphics g) {
        List<String> all = ShipStats.SHOWN.stream().filter(k -> ShipStats.value(id, parts, k, 0) > 0 || ShipStats.value(id, ship.parts(), k, 0) > 0).toList();
        int cols = 3, w = (width - PANEL - 20) / cols, y0 = height - 14 - (all.size() + 2) / 3 * 13 + 6;
        for (int i = 0; i < all.size(); i++) {
            String k = all.get(i);
            double now = value(k, parts), was = value(k, ship.parts());
            int x = PANEL + 10 + i % cols * w, y = y0 + i / cols * 13, c = Math.abs(now - was) < 1e-6 ? 0xFFE4E4E0 : now > was == !k.equals("burn") ? 0xFF7BE07A : 0xFFFF7A66;
            Component n = Component.translatable("spacecraft.stat." + k);
            g.drawString(font, n, x, y, 0xFFB6BCC6);
            String v = now >= 100 ? String.valueOf(Math.round(now)) : String.format(java.util.Locale.ROOT, now >= 10 ? "%.0f" : "%.2f", now);
            g.drawString(font, v, x + w - 12 - font.width(v), y, c);
        }
    }
    private double value(String k, CompoundTag p) {
        double v = ShipStats.value(id, p, k, 0);
        return k.equals("thrust") ? v / ShipStats.value(id, p, "weight", 1) : k.equals("fuel") ? v / 1000 : v;
    }

    private static void sunk(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, SLOT);
        g.fill(x, y, x + w, y + 1, 0xFF373737); g.fill(x, y, x + 1, y + h, 0xFF373737);
        g.fill(x, y + h - 1, x + w, y + h, LIGHT); g.fill(x + w - 1, y, x + w, y + h, LIGHT);
    }
}
