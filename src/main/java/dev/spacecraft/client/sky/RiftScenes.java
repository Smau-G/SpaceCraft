package dev.spacecraft.client.sky;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.core.Universe;
import dev.spacecraft.rift.Approach;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector3d;

/** Fotos da incursao: -Pcena=rift:chao e -Pcena=rift:espaco. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RiftScenes {
    private record Shot(String name, int ticks, Runnable go, Runnable each) {}

    @SubscribeEvent static void setup(FMLClientSetupEvent e) {
        Scenes.ALL.put("rift:chao", () -> new Roll(ground()));
        Scenes.ALL.put("rift:filme", Movie::new);
        Scenes.ALL.put("rift:maquinas", MachineShow::new);
        Scenes.ALL.put("rift:espaco", () -> new Roll(space()));
    }

    private static final class Roll implements Scene {
        final List<Shot> list;
        int i = -1, left = 320;
        Roll(List<Shot> l) { list = l; }

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 2) {
                Scene.command("gamemode spectator");
                Scene.command("gamerule doDaylightCycle false");
                Scene.command("incursao zerar");
                Scene.command("incursao comecar");
                Scene.command("execute in minecraft:overworld run tp @s 0 130 0");
            }
            if (t == 60) Scene.command("execute in minecraft:overworld positioned over motion_blocking run tp @s ~ ~9 ~");
            if (i >= 0 && i < list.size()) list.get(i).each.run();
            if (--left > 0) return false;
            if (left == 0 && i >= 0) { Scene.shot(list.get(i).name); return false; }
            if (left > -6) return false;
            if (++i >= list.size()) return true;
            list.get(i).go.run();
            left = list.get(i).ticks;
            return false;
        }
    }

    /** 18 s no chao, com os dias correndo, e depois o choque inteiro visto do espaco. */
    private static final class Movie implements Scene {
        static final int GROUND = 360;
        final Shot orbit = orbit("", "incursao ir 1", 0, 5.4);
        int at = -1;

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 2) {
                Scene.command("gamemode spectator");
                Scene.command("gamerule doDaylightCycle false");
                Scene.command("incursao zerar");
                Scene.command("incursao comecar");
                Scene.command("execute in minecraft:overworld run tp @s 0 130 0");
            }
            if (t == 60) Scene.command("execute in minecraft:overworld positioned over motion_blocking run tp @s ~ ~9 ~");
            if (t < 400) { Incursions.forced = 0.25; return false; }
            if (t == 400) { at = 0; Scene.command("tick rate 9"); dev.spacecraft.client.dev.Film.start("incursao"); }
            at++;
            if (at <= GROUND) {
                double k = at / (double) GROUND;
                long time = (long) (7600 + 4600 * k);
                Incursions.forced = 0.25 + 0.735 * (1 - Math.pow(1 - k, 1.25));
                Scene.command("time set " + time);
                mc.level.setDayTime(time);
                aim(8 - 6 * k, 4, -42);
                if (at % 70 == 0) Scene.command("incursao tranco");
                return false;
            }
            if (at == GROUND + 1) { Incursions.forced = -1; orbit.go.run(); }
            orbit.each.run();
            if (at < GROUND + 1200) return false;
            dev.spacecraft.client.dev.Film.stop();
            Scene.command("tick rate 20");
            return true;
        }
    }

    /** As maquinas de perto, ao lado de pecas do Create, e as duas estruturas inteiras. */
    private static final class MachineShow implements Scene {
        private static final int Y = 200;
        private record View(String name, double x, double y, double z, double tx, double ty, double tz, String... cmds) {}
        private static final View[] VIEWS = {
                new View("maq_blocos", 4.5, Y + 2.6, 5.6, 4.5, Y + 0.6, 0),
                new View("maq_coracao", 5.2, Y + 2.6, 3.6, 4.4, Y + 1.2, 0),
                new View("maq_incursor", 100 + 42, Y + 4, 38, 100, Y + 4, 0),
                new View("maq_incursor_dentro", 100 + 12, Y - 11, 15, 100, Y + 0.5, 0),
                new View("maq_incursor_cheio", 100 + 3, Y - 11.5, 19, 100, Y + 1, 0, "data merge block 100 " + Y + " 0 {charge:70000,fired:1b,whole:1b,drives:8,hearts:12}"),
                new View("maq_incursor_feixe", 100 + 58, Y - 12, 52, 100, Y + 22, 0, "incursao zerar", "incursao comecar", "time set 12600", "incursao ir 0.72"),
                new View("maq_teleportador", 200 + 15, Y - 11, 26, 200, Y, 0, "time set 3000", "incursao zerar", "data merge block 200 " + (Y - 14) + " 0 {charge:23000,fired:1b,whole:1b,drives:4}"),
                new View("maq_fantasma", 300 + 24, Y + 6, 34, 300, Y - 7, 0)};
        int i = -1, left = 0;

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 2) {
                for (String c : new String[] {"gamemode spectator", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "incursao zerar", "time set 3000", "weather clear",
                        "execute in minecraft:overworld run tp @s 100 " + (Y + 5) + " 20"}) Scene.command(c);
            }
            if (t == 120) {
                String on = "execute in minecraft:overworld ";
                Scene.command("fill -3 " + (Y - 1) + " -4 13 " + (Y - 1) + " 5 create:andesite_casing");
                String[] row = {"create:brass_casing", "spacecraft:resonance_drive[facing=south]", "create:rotation_speed_controller", "spacecraft:heart_pedestal", "spacecraft:heart_pedestal", "spacecraft:resonance_coil", "create:depot", "spacecraft:world_siphon", "spacecraft:world_displacer", "spacecraft:cataclysm_incursor"};
                for (int k = 0; k < row.length; k++) Scene.command("setblock " + k + " " + Y + " 0 " + row[k]);
                Scene.command("setblock 1 " + Y + " 1 create:shaft[axis=z]");
                Scene.command("setblock 7 " + (Y + 1) + " 0 create:shaft[axis=y]");
                heart(3, Y, 0, "mars");
                heart(4, Y, 0, "earth");
                Scene.command("fill 45 " + (Y - 15) + " -65 245 " + (Y - 15) + " 65 grass_block");
                Scene.command(on + "positioned 100 " + Y + " 0 run incursao construir incursor");
                Scene.command(on + "positioned 200 " + (Y - 14) + " 0 run incursao construir teleportador");
                Scene.command(on + "positioned 300 " + Y + " 0 run incursao construir incursor");
                Scene.command("fill 274 " + (Y - 13) + " -26 326 " + (Y + 24) + " -1 air");
                Scene.command("setblock 300 " + Y + " 0 spacecraft:cataclysm_incursor");
                String[] w = {"mars", "moon", "venus", "europa", "earth", "titan", "io", "mercury", "pluto", "ceres", "phobos", "deimos"};
                int k = 0;
                for (var e : dev.spacecraft.rift.machine.Blueprint.INCURSOR.parts().entrySet())
                    if (e.getValue().is(dev.spacecraft.rift.machine.Machines.SOCKET.get())) heart(100 + e.getKey().getX(), Y + e.getKey().getY(), e.getKey().getZ(), w[k++ % 12]);
            }
            if (t < 300) return false;
            if (i >= 0 && i < VIEWS.length) {
                look(VIEWS[i]);
                if (VIEWS[i].name.equals("maq_fantasma") && mc.level.getBlockEntity(new net.minecraft.core.BlockPos(300, Y, 0)) instanceof dev.spacecraft.rift.machine.CoreEntity c) c.hintUntil = mc.level.getGameTime() + 40;
            }
            if (--left > 0) return false;
            if (left == 0 && i >= 0) { Scene.shot(VIEWS[i].name); return false; }
            if (left > -6) return false;
            if (++i >= VIEWS.length) return true;
            for (String c : VIEWS[i].cmds) Scene.command(c);
            look(VIEWS[i]);
            left = 170;
            return false;
        }

        private static void heart(int x, int y, int z, String world) {
            Scene.command("data merge block " + x + " " + y + " " + z + " {heart:{id:\"spacecraft:world_heart\",count:1,components:{\"spacecraft:world\":\"" + world + "\"}}}");
        }

        private static void look(View v) {
            var p = Minecraft.getInstance().player;
            double dx = v.tx + 0.5 - v.x, dy = v.ty + 0.5 - v.y, dz = v.tz + 0.5 - v.z;
            p.setPos(v.x, v.y - p.getEyeHeight(), v.z);
            p.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz))); p.yRotO = p.getYRot();
            p.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); p.xRotO = p.getXRot();
        }
    }

    /** Olha para o outro mundo, com ele um pouco acima do meio. */
    private static void aim(double lift, double turn, double most) {
        var mc = Minecraft.getInstance();
        SkyView v = SkyViews.current(mc.gameRenderer.getMainCamera(), 1);
        if (v == null) return;
        Vector3d d = v.toLocal().transform(new Vector3d(Approach.center(Incursions.progress(), 0)).sub(v.cam()).normalize());
        float yaw = (float) (Math.toDegrees(Math.atan2(-d.x, d.z)) + turn), pitch = (float) Math.max(most, -Math.toDegrees(Math.asin(d.y)) + lift);
        mc.player.setYRot(yaw); mc.player.yRotO = yaw;
        mc.player.setXRot(pitch); mc.player.xRotO = pitch;
    }

    private static Shot stand(String name, double p, long time, double lift, double most) {
        return new Shot(name, 60, () -> { Scene.command("time set " + time); Scene.command("incursao ir " + p); }, () -> aim(lift, 6, most));
    }

    private static List<Shot> ground() {
        List<Shot> l = new ArrayList<>();
        l.add(stand("inc_dia1", 0.10, 14200, 24, -60));
        l.add(stand("inc_dia6", 0.40, 8800, 6, -60));
        l.add(stand("inc_dia10", 0.62, 9200, 10, -60));
        l.add(stand("inc_dia13", 0.80, 8600, 14, -28));
        l.add(stand("inc_dia15", 0.90, 9200, 2, -50));
        l.add(stand("inc_noite", 0.86, 15000, 20, -30));
        l.add(stand("inc_ultimo", 0.97, 9000, 12, -38));
        return l;
    }

    private static Shot orbit(String name, String cmd, int wait, double dist) {
        return new Shot(name, wait, () -> {
            Scene.command("execute in spacecraft:cosmos run tp @s 0 160 -200000");
            Scene.command(cmd);
        }, () -> {
            Vector3d e = Approach.earth().pos, side = Approach.side(), mid = new Vector3d(e).add(Approach.center(Math.min(1, Incursions.progress()), 0)).mul(0.5);
            Vector3d out = AirLook.sunFrom(Approach.earth()).mul(0.8).add(new Vector3d(0, 0.35, 0)).add(new Vector3d(side).mul(0.25)).normalize().mul(300 * dist);
            Vector3d cam = new Vector3d(mid).add(out), d = new Vector3d(mid).sub(cam).normalize();
            var p = Minecraft.getInstance().player;
            p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); p.yRotO = p.getYRot();
            p.setXRot((float) -Math.toDegrees(Math.asin(d.y))); p.xRotO = p.getXRot();
            SkyViews.override = SkyViews.inSpace(cam, Universe.SOL, 6000, net.minecraft.Util.getMillis() / 1000.0);
        });
    }

    private static List<Shot> space() {
        List<Shot> l = new ArrayList<>();
        l.add(orbit("esp_90", "incursao ir 0.80", 60, 8));
        l.add(orbit("esp_95", "incursao ir 0.94", 40, 6));
        l.add(orbit("esp_toque", "incursao ir 1", 260, 6));
        l.add(orbit("esp_meio", "say", 280, 6));
        l.add(orbit("esp_clarao", "say", 180, 6));
        l.add(orbit("esp_implosao", "say", 70, 6));
        l.add(orbit("esp_fim", "say", 900, 6));
        return l;
    }
}
