package dev.spacecraft.client.sky;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector3d;

/** Fotos do ceu: -Pcena=ceu:tudo, ceu:espaco, ceu:chao, ceu:terra ou nomes de fotos separados por virgula em ceu:=. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SkyScenes {
    private record Shot(String name, int ticks, Runnable go, Supplier<SkyView> view) {}

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        Scenes.ALL.put("ceu:espaco", () -> new Roll(space()));
        Scenes.ALL.put("ceu:chao", () -> new Roll(ground()));
        Scenes.ALL.put("ceu:terra", () -> new Roll(earth()));
        Scenes.ALL.put("ceu:tudo", () -> { List<Shot> l = space(); l.addAll(earth()); l.addAll(ground()); return new Roll(l); });
        // -Dspacecraft.fotos nao passa pelo gradle; SPACECRAFT_FOTOS=marte_perto,sol passa
        Scenes.ALL.put("ceu:algumas", () -> {
            List<Shot> l = space();
            l.addAll(earth());
            l.addAll(ground());
            List<String> want = List.of(System.getenv("SPACECRAFT_FOTOS").split(","));
            l.removeIf(s -> !want.contains(s.name));
            return new Roll(l);
        });
    }

    private static final class Roll implements Scene {
        private final List<Shot> list;
        private int i = -1, left = 260;

        Roll(List<Shot> l) { list = l; }

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 2) {
                Scene.command("gamemode spectator");
                Scene.command("gamerule doDaylightCycle false");
                Scene.command("gamerule spectatorsGenerateChunks true");
                BodyMaps.sky();
                for (Body b : Universe.SOL.bodies) if (b.kind != Body.Kind.BELT && b.kind != Body.Kind.STAR) { BodyMaps.of(b); BodyMaps.clouds(b); }
            }
            if (i >= 0 && i < list.size() && list.get(i).view != null) SkyViews.override = list.get(i).view.get();
            if (--left > 0) return false;
            if (i >= 0 && left == 0) { Scene.shot(list.get(i).name); return false; }
            if (left > -14) return false;
            if (++i >= list.size()) return true;
            SkyViews.override = null;
            list.get(i).go.run();
            left = list.get(i).ticks;
            return false;
        }
    }

    private static void look(Vector3d d, double lift, double turn) {
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z)) + turn, pitch = -Math.toDegrees(Math.asin(d.y / d.length())) - lift;
        aim(yaw, pitch);
    }

    private static void aim(double yaw, double pitch) {
        LocalPlayer p = Minecraft.getInstance().player;
        p.setYRot((float) yaw); p.yRotO = (float) yaw;
        p.setXRot((float) pitch); p.xRotO = (float) pitch;
    }

    private static double now() { return Util.getMillis() / 1000.0; }

    /** Vista do espaco: camera em pos olhando para target. */
    private static Shot from(String name, StarSystem s, Vector3d pos, Vector3d target, double lift, double turn, long time) {
        return new Shot(name, 25, () -> {
            Scene.command("time set " + time);
            Scene.command("execute in spacecraft:cosmos run tp @s 0 160 -200000");
            look(new Vector3d(target).sub(pos), lift, turn);
        }, () -> { look(new Vector3d(target).sub(pos), lift, turn); return SkyViews.inSpace(pos, s, time, now()); });
    }

    /** Ponto a k raios do corpo; angulo a partir do lado iluminado, para leste, e para cima. */
    private static Vector3d near(Body b, double k, double side, double up) {
        Vector3d s = b.kind == Body.Kind.STAR ? new Vector3d(0.6, 0, 0.8) : AirLook.sunFrom(b), e = new Vector3d(0, 1, 0).cross(s).normalize();
        double a = Math.toRadians(side), u = Math.toRadians(up);
        return new Vector3d(s).mul(Math.cos(a)).add(e.mul(Math.sin(a))).normalize().mul(Math.cos(u)).add(0, Math.sin(u), 0).normalize().mul(b.radius * k).add(b.pos);
    }

    private static Body b(String id) { return Universe.SOL.body(id); }

    private static List<Shot> space() {
        List<Shot> l = new ArrayList<>();
        StarSystem s = Universe.SOL;
        l.add(from("terra_perto", s, near(b("earth"), 2.1, 40, 18), b("earth").pos, 0, 12, 6000));
        l.add(from("terra_noite", s, near(b("earth"), 2.0, 128, 12), b("earth").pos, 4, -10, 6000));
        Vector3d em = new Vector3d(b("moon").pos).sub(b("earth").pos).normalize();
        l.add(from("terra_lua", s, new Vector3d(b("moon").pos).add(new Vector3d(em).mul(330)).add(new Vector3d(0, 1, 0).cross(em).mul(210)).add(0, 60, 0), b("earth").pos, 0, 8, 6000));
        l.add(from("lua_perto", s, near(b("moon"), 2.4, 55, 10), b("moon").pos, 0, 0, 6000));
        l.add(from("marte_perto", s, near(b("mars"), 1.55, 62, 14), b("mars").pos, 14, 18, 6000));
        l.add(from("saturno", s, near(b("saturn"), 4.4, 38, 9), b("saturn").pos, 0, 0, 6000));
        l.add(from("saturno_contra", s, near(b("saturn"), 3.2, 140, 16), b("saturn").pos, 0, 16, 6000));
        l.add(from("jupiter", s, near(b("jupiter"), 2.6, 30, 8), b("jupiter").pos, 0, 0, 6000));
        l.add(from("urano", s, near(b("uranus"), 3.4, 30, 20), b("uranus").pos, 0, 0, 6000));
        l.add(from("netuno", s, near(b("neptune"), 2.6, 35, 5), b("neptune").pos, 0, 0, 6000));
        l.add(from("venus", s, near(b("venus"), 2.5, 45, 5), b("venus").pos, 0, 0, 6000));
        l.add(from("mercurio", s, near(b("mercury"), 2.5, 45, 5), b("mercury").pos, 0, 0, 6000));
        l.add(from("sol", s, near(b("sun"), 4.0, 0, 6), b("sun").pos, 0, 0, 6000));
        l.add(from("sol_da_terra", s, near(b("earth"), 6, 20, 5), b("sun").pos, 0, 10, 6000));
        l.add(from("via_lactea", s, near(b("mars"), 30, 90, 5), new Vector3d(near(b("mars"), 30, 90, 5)).add(Galaxy.CORE[0], Galaxy.CORE[1], Galaxy.CORE[2]), 0, 12, 6000));
        StarSystem h = Universe.lone("gargantua", Body.Kind.BLACK_HOLE, 400, 0x5A1C08, 0xFFB454, 0xFFF3DC);
        Vector3d hp = h.star().pos;
        l.add(from("buraco_negro", h, new Vector3d(hp).add(0, 520, 7800), hp, 0, 0, 6000));
        l.add(from("buraco_negro_longe", h, new Vector3d(hp).add(9000, 4200, 16000), hp, 0, 8, 6000));
        return l;
    }

    private static double ox, oz;

    private static Shot over(String name, double y, double yaw, double pitch, long time, int wait) {
        return new Shot(name, wait, () -> {
            Scene.command("time set " + time);
            Scene.command("execute in minecraft:overworld run tp @s 0.5 " + y + " 0.5 " + yaw + " " + pitch);
            SkyViews.anchorLocked = true;
            SkyViews.anchorX = SkyViews.anchorZ = 0.5;
        }, null);
    }

    private static List<Shot> earth() {
        List<Shot> l = new ArrayList<>();
        double eye = 1.62;
        l.add(over("ow_120", 183 - eye, -60, 12, 2500, 300));
        l.add(over("ow_200", 200 - eye, -60, 20, 2500, 60));
        l.add(over("ow_300", 300 - eye, -60, 25, 2500, 60));
        l.add(over("ow_400", 400 - eye, -60, 30, 2500, 60));
        l.add(over("ow_400_poente", 400 - eye, 90, 5, 12300, 60));
        l.add(over("ow_600", 600 - eye, -60, 40, 2500, 60));
        l.add(over("ow_800", 800 - eye, -60, 40, 2500, 60));
        l.add(over("ow_1200", 1263 - eye, -60, 40, 2500, 60));
        l.add(new Shot("cosmos_1200", 60, () -> {
            Scene.command("execute in spacecraft:cosmos run tp @s 0 160 -200000 -60 40");
        }, () -> {
            aim(-60, 40);
            // mesma camera, do outro lado da troca: passa pelo ponto do espaco e volta
            SkyView g = SkyViews.onGround(b("earth"), 0, 1263, 0, 2500, now(), false);
            return new SkyView(g.cam(), g.toLocal(), g.system(), null, Double.POSITIVE_INFINITY, 2500, now(), false);
        }));
        l.add(over("ow_1300", 1363 - eye, 100, 22, 2500, 40));
        l.add(over("ow_1200_poente", 1263 - eye, 90, 25, 12300, 40));
        l.add(over("ow_noite_800", 863 - eye, 200, 20, 18000, 40));
        return l;
    }

    private static Shot stand(String name, Body b, double dx, double dz, long time, String target, double lift, double turn, double height) {
        return new Shot(name, 260, () -> {
            Scene.command("time set " + time);
            int y = Surface.of(b).height(dx, dz) + 1;
            Scene.command("execute in spacecraft:cosmos run tp @s " + (b.originX() + dx) + " " + (y + height) + " " + (b.originZ() + dz));
            SkyView v = SkyViews.onGround(b, dx, y, dz, time, 0, false);
            Vector3d d = v.toLocal().transform(new Vector3d(b(target).pos).sub(v.cam()));
            look(new Vector3d(d.x, 0, d.z).normalize(), lift, turn);
        }, null);
    }

    private static List<Shot> ground() {
        List<Shot> l = new ArrayList<>();
        Body moon = b("moon"), mars = b("mars");
        // procura a hora em que a Terra esta baixa no ceu da Lua e o Sol alto
        long best = 0;
        double score = 9;
        for (long t = 0; t < moon.dayTicks(); t += 500) {
            SkyView v = SkyViews.onGround(moon, 0, 72, 0, t, 0, false);
            double e = v.toLocal().transform(new Vector3d(b("earth").pos).sub(v.cam()).normalize()).y, s = SkyViews.sunHeight(v);
            double k = Math.abs(e - 0.30) + (s < 0.3 ? 1 : 0);
            if (k < score) { score = k; best = t; }
        }
        l.add(stand("lua_chao", moon, 0, 0, best, "earth", 12, 8, 2));
        l.add(stand("marte_meio_dia", mars, 0, 0, 1500, "sun", 14, 60, 3));
        l.add(stand("marte_poente", mars, 0, 0, (long) (mars.dayTicks() * 0.498), "sun", 8, 6, 3));
        l.add(stand("marte_400", mars, 0, 0, 3000, "sun", -14, 90, 400));
        l.add(stand("lua_500", moon, 0, 0, best, "earth", -6, 20, 500));
        l.add(stand("marte_noite", mars, 0, 0, (long) (mars.dayTicks() * 0.7), "sun", 25, 150, 3));
        l.add(stand("venus_chao", b("venus"), 0, 0, 3000, "sun", 8, 60, 3));
        return l;
    }
}
