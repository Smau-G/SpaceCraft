package dev.spacecraft.habitat.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Course;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.HabitatNet;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.Works;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Mesa do painel de comando: mapa em papel azul, mostradores de ponteiro e um botao grande. */
final class HelmScreen extends Screen {
    private static final int W = 324, H = 212, MAP_X = 10, MAP_Y = 10, MAP_W = 200, MAP_H = 192, CX = 110, CY = 106;
    private static final int INK = 0xFFDCE8EC, ORBIT = 0xFF5F8AA8, ROUTE = 0xFFFFB060, CREAM = 0xFFF2EDDA, GREY = 0xFFA8B2B0, BAD = 0xFFFF9A6A, GOOD = 0xFF8CE88A;

    private record Spot(Body body, float x, float y, int size) {}

    private final UUID id;
    private final ResourceLocation art;
    private final Map<String, Spot> spots = new LinkedHashMap<>();
    private final List<Float> rings = new ArrayList<>();
    private final float[] needles = {0, 0, 0};
    private String target;
    private int left, top;

    HelmScreen(UUID id) {
        super(Component.translatable("block.spacecraft.ship_helm"));
        this.id = id;
        art = SpaceCraft.id("textures/gui/ship_helm" + (Minecraft.getInstance().getLanguageManager().getSelected().startsWith("pt") ? "" : "_en") + ".png");
        List<Body> planets = new ArrayList<>();
        for (Body b : Universe.SOL.bodies) if (b.parent == null || b.parent == Universe.SOL.star()) if (b != Universe.SOL.star() && b.kind != Body.Kind.BELT) planets.add(b);
        planets.sort(Comparator.comparingDouble(b -> b.pos.distance(Universe.SOL.star().pos)));
        // as distancias de verdade nao cabem: cada orbita fica a um passo igual da outra
        for (int i = 0; i < planets.size(); i++) {
            Body b = planets.get(i);
            float r = 15 + (i + 1) * 78F / planets.size();
            rings.add(r);
            double a = Math.atan2(b.pos.z - Universe.SOL.star().pos.z, b.pos.x - Universe.SOL.star().pos.x);
            spots.put(b.id, new Spot(b, CX + r * (float) Math.cos(a), CY + r * 0.92F * (float) Math.sin(a), b.kind == Body.Kind.GAS_GIANT ? 2 : 1));
        }
        for (Body b : Universe.SOL.bodies) if (b.parent != null && spots.containsKey(b.parent.id)) {
            Spot p = spots.get(b.parent.id);
            double a = Math.atan2(b.pos.z - b.parent.pos.z, b.pos.x - b.parent.pos.x);
            spots.put(b.id, new Spot(b, p.x + 11 * (float) Math.cos(a), p.y + 11 * (float) Math.sin(a), 0));
        }
    }

    private Habitat ship() { return HabitatClient.SHIPS.get(id); }

    static Component name(Body b) { return b.name != null ? Component.literal(b.name) : Component.translatable("spacecraft.body." + b.id); }

    @Override protected void init() { left = (width - W) / 2; top = (height - H) / 2; }
    @Override public boolean isPauseScreen() { return false; }

    // ---------------------------------------------------------------- o que da para fazer agora

    private enum Act { LAUNCH, GO, LAND, WAIT }

    private Act act(Habitat h) {
        return switch (h.leg.kind()) {
            case LANDED -> Act.LAUNCH;
            case ORBIT -> target == null || target.equals(h.leg.from()) ? Act.LAND : Act.GO;
            default -> Act.WAIT;
        };
    }

    /** Combustivel que o proximo passo pede. */
    private double cost(Habitat h, Act a) {
        Body here = Universe.SOL.body(h.leg.from()), to = target == null ? null : Universe.SOL.body(target);
        return switch (a) {
            case LAUNCH -> Works.liftCost(h, here) + (to == null || to == here ? 0 : Works.tripCost(h, here, to));
            case GO -> Works.tripCost(h, here, to);
            case LAND -> here.landable() ? Works.landCost(h, here) : 0;
            case WAIT -> 0;
        };
    }

    /** A viagem escolhida, ou null se ainda nao ha para onde. */
    private Works.Plan plan(Habitat h) {
        Body here = Universe.SOL.body(h.leg.from()), to = target == null ? null : Universe.SOL.body(target);
        return to == null || to == here ? null : Works.plan(h, here, to);
    }

    /** O que falta e nao impede de ir: quem vai assim corre o risco. */
    private Component warning(Habitat h, Act a) {
        Works.Plan p = plan(h);
        if (p != null && p.oxygen() > h.oxygen) return Component.translatable("spacecraft.helm.low_air");
        if (p != null && p.energy() > h.energy) return Component.translatable("spacecraft.helm.low_power");
        if (h.weak > 0 && (p != null ? Universe.SOL.body(target).pressure() > 0 : a == Act.LAND && Universe.SOL.body(h.leg.from()).pressure() > 0)) return Component.translatable("spacecraft.helm.thin_hull");
        return null;
    }

    /** Por que o botao nao funciona; null se funciona. */
    private Component problem(Habitat h, Act a) {
        Body here = Universe.SOL.body(h.leg.from());
        if (a == Act.WAIT) return null;
        if (h.leak != null && a == Act.LAUNCH) return Component.translatable("spacecraft.helm.leak");
        int up = Works.liftersMissing(h, here), push = Works.pushersMissing(h);
        if (a == Act.LAUNCH && up > 0) return Component.translatable("spacecraft.helm.weak", up);
        if (push > 0 && (a == Act.GO || a == Act.LAUNCH && target != null && !target.equals(here.id))) return Component.translatable("spacecraft.helm.slow", push);
        if (a == Act.LAND && !here.landable()) return Component.translatable("spacecraft.helm.no_ground");
        if ((a == Act.GO ? h.fuelCruise : h.fuelLift) < cost(h, a)) return Component.translatable("spacecraft.helm.no_fuel");
        return null;
    }

    // ---------------------------------------------------------------- desenho

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x50000000); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Habitat h = ship();
        if (h == null) { onClose(); return; }
        Act a = act(h);
        Component bad = problem(h, a);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.blit(art, 0, 0, 0, 0, W, H, 512, 320);
        map(g, h, mx - left, my - top);
        needle(g, 0, 240, 35, 15, h.tankRoom == 0 ? 0 : (float) Math.min(1, h.fuelLift / h.tankRoom));
        needle(g, 1, 290, 35, 15, h.pressure);
        needle(g, 2, 236, 79, 11, Works.energyMax(h) == 0 ? 0 : (float) h.energy / Works.energyMax(h));
        lamp(g, 0, h.leak != null ? 1 : h.weak > 0 ? 2 : 0);
        lamp(g, 1, a == Act.LAUNCH && Works.liftersMissing(h, Universe.SOL.body(h.leg.from())) > 0 ? 1 : 0);
        lamp(g, 2, a != Act.WAIT && (a == Act.GO ? h.fuelCruise : h.fuelLift) < cost(h, a) ? 1 : 0);
        lamp(g, 3, h.rampsOpen > 0 ? 2 : 0);
        note(g, h, a, bad);
        boolean on = a != Act.WAIT && bad == null, over = on && hit(mx - left, my - top);
        g.blit(art, 226, 173, 332, on ? over ? 38 : 12 : 64, 80, 24, 512, 320);
        Component text = Component.translatable("spacecraft.helm." + a.name().toLowerCase(java.util.Locale.ROOT));
        g.drawString(font, text, 266 - font.width(text) / 2, 181, on ? 0xFFFFF4E0 : 0xFFA89A8A, true);
        g.pose().popPose();
    }

    private static boolean hit(double x, double y) { return x >= 226 && x < 306 && y >= 173 && y < 197; }

    private void map(GuiGraphics g, Habitat h, int mx, int my) {
        g.enableScissor(left + MAP_X, top + MAP_Y, left + MAP_X + MAP_W, top + MAP_Y + MAP_H);
        for (float r : rings) for (int i = 0, n = (int) (r * 7); i < n; i++) dot(g, CX + r * Math.cos(i * Mth.TWO_PI / n), CY + r * 0.92 * Math.sin(i * Mth.TWO_PI / n), ORBIT);
        g.blit(art, CX - 8, CY - 8, 386, 92, 16, 16, 512, 320);
        Spot from = spots.get(h.leg.from()), to = spots.get(h.leg.kind() == Leg.Kind.CRUISE ? h.leg.to() : target == null ? h.leg.from() : target);
        double[] ship = {from.x, from.y - 9, 0};
        if (to != from) {
            double bx = (from.x + to.x) / 2 - (to.y - from.y) * 0.25, by = (from.y + to.y) / 2 + (to.x - from.x) * 0.25;
            int n = (int) Math.max(12, Math.hypot(to.x - from.x, to.y - from.y) * 1.2);
            int shift = (int) (net.minecraft.Util.getMillis() / 120 % 6);
            for (int i = 0; i <= n; i++) if (Math.floorMod(i - shift, 6) < 4) { double t = (double) i / n; dot(g, bez(from.x, bx, to.x, t), bez(from.y, by, to.y, t), ROUTE); }
            if (h.leg.kind() == Leg.Kind.CRUISE) {
                double t = Course.travelled(h.leg.progress(HabitatClient.now())), t2 = Math.min(1, t + 0.02);
                ship[0] = bez(from.x, bx, to.x, t); ship[1] = bez(from.y, by, to.y, t);
                ship[2] = Math.atan2(bez(from.y, by, to.y, t2) - ship[1], bez(from.x, bx, to.x, t2) - ship[0]) + Math.PI / 2;
            }
        }
        Spot over = at(mx, my);
        for (Spot s : spots.values()) g.blit(art, Math.round(s.x) - 8, Math.round(s.y) - 8, 332 + s.size * 18, s.body.id.equals(target) || s == over ? 110 : 92, 16, 16, 512, 320);
        g.pose().pushPose();
        g.pose().translate(Math.round(ship[0]) + 0.5, Math.round(ship[1]) + 0.5, 0);
        // em passos de 45 graus, para o desenho nao entortar
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Math.round(Math.toDegrees(ship[2]) / 90) * 90));
        g.pose().translate(-4.5, -4.5, 0);
        g.blit(art, 0, 0, 410, 92, 9, 9, 512, 320);
        g.pose().popPose();
        for (Spot s : over != null ? List.of(over) : target != null ? List.of(spots.get(target)) : List.of(from)) {
            Component n = name(s.body);
            int w = font.width(n), x = Mth.clamp(Math.round(s.x) - w / 2, MAP_X + 5, MAP_X + MAP_W - w - 5), y = Math.round(s.y) + (s.y > 170 ? -21 : 10);
            g.fill(x - 3, y - 2, x + w + 2, y + 10, 0xFF17120E);
            g.fill(x - 2, y - 1, x + w + 1, y + 9, 0xFF1D4062);
            g.drawString(font, n, x, y, INK, false);
        }
        g.disableScissor();
    }

    private static double bez(double a, double b, double c, double t) { return (1 - t) * (1 - t) * a + 2 * t * (1 - t) * b + t * t * c; }
    private static void dot(GuiGraphics g, double x, double y, int c) { int i = (int) Math.round(x), j = (int) Math.round(y); g.fill(i, j, i + 1, j + 1, c); }

    private Spot at(double x, double y) {
        Spot best = null;
        double bd = 49;
        for (Spot s : spots.values()) { double d = (s.x - x) * (s.x - x) + (s.y - y) * (s.y - y); if (d < bd) { bd = d; best = s; } }
        return best;
    }

    private void needle(GuiGraphics g, int i, int cx, int cy, int len, float want) {
        needles[i] += (want - needles[i]) * 0.12F;
        double a = Math.toRadians(-225 + 270 * Math.clamp(needles[i], 0, 1) + (want > 0.02 ? 0.8 * Math.sin(net.minecraft.Util.getMillis() / 90.0 + i) : 0));
        for (int k = -3; k <= len; k++) {
            dot(g, cx + k * Math.cos(a), cy + k * Math.sin(a), 0xFFC8321E);
            if (k < len / 2) dot(g, cx + k * Math.cos(a) + 0.7 * Math.sin(a), cy + k * Math.sin(a) - 0.7 * Math.cos(a), 0xFFC8321E);
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF26221C);
        g.fill(cx - 1, cy - 1, cx, cy, 0xFF7A766A);
    }

    private void lamp(GuiGraphics g, int row, int kind) { g.blit(art, 263, 65 + row * 8, 332 + kind * 8, 2, 6, 6, 512, 320); }

    /** Precisa / tem, com o que falta em vermelho. */
    private void pair(GuiGraphics g, String what, int need, int have, String unit, int y) {
        g.drawString(font, Component.translatable("spacecraft.helm." + what), 222, y, GREY, false);
        String t = need + "/" + have + unit;
        g.drawString(font, t, 311 - font.width(t), y, need > have ? BAD : GREY, false);
    }

    private void note(GuiGraphics g, Habitat h, Act a, Component bad) {
        int x = 222, y = 108;
        if (a == Act.WAIT) {
            long s = Math.max(0, (long) (h.leg.start() + h.leg.length() - HabitatClient.now()) / 20);
            line(g, Component.translatable("spacecraft.helm.leg." + h.leg.kind().name().toLowerCase(java.util.Locale.ROOT)), x, y, CREAM);
            if (h.leg.kind() == Leg.Kind.CRUISE) line(g, name(Universe.SOL.body(h.leg.to())), x, y + 10, ROUTE);
            line(g, Component.translatable("spacecraft.helm.left", String.format("%d:%02d", s / 60, s % 60)), x, y + 22, GREY);
            line(g, Component.translatable("spacecraft.helm.have", (int) h.fuelLift / 1000), x, y + 32, GREY);
            return;
        }
        Body here = Universe.SOL.body(h.leg.from()), to = target == null ? here : Universe.SOL.body(target);
        line(g, a == Act.LAUNCH && to == here ? Component.translatable("spacecraft.helm.to_orbit") : name(to), x, y, CREAM);
        Works.Plan p = plan(h);
        if (p != null) { String m = p.minutes() + " min"; g.drawString(font, m, 311 - font.width(m), y, GREY, false); }
        double burn = cost(h, a);
        pair(g, "fuel", (int) Math.ceil(burn / 1000), (int) (a == Act.GO ? h.fuelCruise : h.fuelLift) / 1000, " B", y + 11);
        if (p != null) {
            pair(g, "air", (p.oxygen() + 999) / 1000, h.oxygen / 1000, " B", y + 21);
            pair(g, "power", (int) ((p.energy() + 999) / 1000), h.energy / 1000, "k", y + 31);
        } else {
            line(g, Component.translatable("spacecraft.helm.weight", (int) Works.heavy(h)), x, y + 21, GREY);
            line(g, Component.translatable("spacecraft.helm.walls", h.strength), x, y + 31, GREY);
        }
        Component warn = bad == null ? warning(h, a) : null;
        var last = font.split(bad != null ? bad : warn != null ? warn : Component.translatable("spacecraft.helm.ready"), 90);
        g.drawString(font, last.get(0), x, y + 42, bad != null ? BAD : warn != null ? ROUTE : GOOD, false);
    }

    private void line(GuiGraphics g, Component c, int x, int y, int color) { g.drawString(font, c, x, y, color, false); }

    // ---------------------------------------------------------------- mouse

    @Override public boolean mouseClicked(double mx, double my, int button) {
        Habitat h = ship();
        double x = mx - left, y = my - top;
        if (button != 0 || h == null) return super.mouseClicked(mx, my, button);
        Act a = act(h);
        if (hit(x, y) && a != Act.WAIT) {
            boolean ok = problem(h, a) == null;
            click(ok ? 0.8F : 0.5F);
            if (ok) { PacketDistributor.sendToServer(new HabitatNet.Order(id, a == Act.LAND, target == null || target.equals(h.leg.from()) ? "" : target)); if (a != Act.LAND) target = null; }
            return true;
        }
        Spot s = at(x, y);
        if (s != null && a != Act.WAIT) { target = s.body.id.equals(target) ? null : s.body.id; click(1.4F); return true; }
        return super.mouseClicked(mx, my, button);
    }

    private static void click(float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, pitch)); }

    /** Para as cenas de teste. */
    void choose(String body) { target = body; }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.options.keyInventory.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
