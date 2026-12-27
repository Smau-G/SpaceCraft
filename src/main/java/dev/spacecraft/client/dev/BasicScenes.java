package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BasicScenes {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        Scenes.ALL.put("abrir", () -> (t, mc) -> {
            if (t == 60) Scene.shot("abrir");
            return t > 70;
        });
        // -Pcena=calor  deserto ao meio-dia, lava de perto e o Nether
        Scenes.ALL.put("calor", () -> (t, mc) -> {
            if (t == 5) {
                for (String c : new String[] {"gamemode spectator", "time set 6000", "gamerule doDaylightCycle false", "tp @s 0 151.5 -7 0 8"}) Scene.command(c);
            }
            if (t == 60) for (String c : new String[] {"fill -20 150 -20 20 150 20 sand", "fill -3 150 -3 3 150 3 lava", "fill -3 149 -3 3 149 3 stone", "fill -6 151 9 6 156 9 oak_planks",
                    "fill -6 153 9 6 153 9 blue_wool", "fillbiome -30 130 -30 30 170 30 desert"}) Scene.command(c);
            if (t == 260) Scene.shot("calor_lava_a");
            if (t == 268) Scene.shot("calor_lava_b");
            if (t == 270) Scene.command("tp @s 0 151.5 -19 180 0");
            if (t == 400) Scene.shot("calor_deserto");
            return t > 405;
        });
        // -Pcena=chao:moon  fotos do chao em varias horas do dia
        for (Body b : Universe.SOL.bodies) if (b.landable() && !b.isEarth()) Scenes.ALL.put("chao:" + b.id, () -> new Ground(b));
        // seis temas de mundo sorteado por vez: temas:0 a temas:5
        for (int i = 0; i < 6; i++) { int g = i; Scenes.ALL.put("temas:" + g, () -> new Themes(g * 6)); }
        // um tema so, de perto e do alto: tema:hollow_world
        for (var t : dev.spacecraft.core.Generated.catalog().themes) Scenes.ALL.put("tema:" + t.id(), () -> new Theme(t.id()));
    }

    /** Leva ate o mundo sorteado mais perto do Sol com aquele tema; devolve o corpo quando o cliente ja o conhece. */
    private static java.util.List<dev.spacecraft.universe.Model.StarSystem> near;
    static Body visit(Minecraft mc, String theme) {
        if (near == null) near = dev.spacecraft.core.Generated.near(new double[3], 3, 600);
        for (var s : near) for (var p : s.landable()) if (p.surface().theme().id().equals(theme)) {
            Body b = Universe.body(p.id());
            if (b == null) { var server = mc.getSingleplayerServer(); server.execute(() -> dev.spacecraft.world.Home.open(server, s.id())); }
            return b;
        }
        throw new IllegalStateException("nenhum mundo perto com o tema " + theme);
    }

    static void place(Body b, double dx, double dz, double up, int yaw, int pitch) {
        double y = Math.min(318, dev.spacecraft.core.Surface.of(b).height(dx, dz) + up);
        Scene.command("execute in spacecraft:cosmos run tp @s " + (int) (b.originX() + dx) + " " + (int) y + " " + (int) (b.originZ() + dz) + " " + yaw + " " + pitch);
    }

    static final class Themes implements Scene {
        private final java.util.List<String> ids;
        private int at, since;
        private Body body;
        Themes(int from) { ids = dev.spacecraft.core.Generated.catalog().themes.stream().map(t -> t.id()).skip(from).limit(6).toList(); }
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) Scene.command("gamemode spectator");
            if (t < 10) return false;
            if (at >= ids.size()) return true;
            if (body == null) {
                if ((body = visit(mc, ids.get(at))) == null) return false;
                System.out.println("CENA: " + ids.get(at) + " em " + body.id + " " + body.name + " g=" + body.gravity() + " raio=" + body.radius);
                since = t;
                place(body, 0, 0, 14, 35, 12);
                Scene.command("time set " + (long) (body.dayTicks() * 0.15));
            }
            if (t - since == 230) { Scene.shot("tema_" + ids.get(at)); }
            if (t - since > 236) { body = null; at++; }
            return false;
        }
    }

    static final class Theme implements Scene {
        private final String id;
        private int since;
        private Body body;
        Theme(String id) { this.id = id; }
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) Scene.command("gamemode spectator");
            if (t < 10) return false;
            if (body == null) {
                if ((body = visit(mc, id)) == null) return false;
                since = t;
                Scene.command("time set " + (long) (body.dayTicks() * 0.18));
                place(body, 200, 40, 5, 120, 4);
            }
            int a = t - since;
            if (a == 220) Scene.shot("tema_" + id + "_perto");
            if (a == 222) place(body, 200, 40, 60, 210, 24);
            if (a == 330) Scene.shot("tema_" + id + "_alto");
            if (a == 332) place(body, -300, 200, 9, 300, 6);
            if (a == 470) Scene.shot("tema_" + id + "_outro");
            return a > 476;
        }
    }

    record Ground(Body b) implements Scene {
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) {
                Scene.command("gamemode spectator");
                int y = dev.spacecraft.core.Surface.of(b).height(0, 0) + 12;
                Scene.command("execute in spacecraft:cosmos run tp @s " + (int) b.originX() + " " + y + " " + (int) b.originZ() + " 0 15");
            }
            int[] frac = {15, 45, 60};
            for (int i = 0; i < 3; i++) {
                if (t == 260 + i * 40) Scene.command("time set " + (long) (b.dayTicks() * frac[i] / 100.0));
                if (t == 295 + i * 40) Scene.shot(b.id + "_" + i);
            }
            return t > 400;
        }
    }
}
