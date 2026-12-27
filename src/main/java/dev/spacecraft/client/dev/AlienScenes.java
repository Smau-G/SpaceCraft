package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.invasion.Invasions;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Filma e mede os alienigenas: ./gradlew runClient -Pcena=alien:andar,escuta,caravana */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AlienScenes implements Scene {
    

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        String n = System.getProperty("spacecraft.cena", "");
        if (n.startsWith("alien:")) Scenes.ALL.put(n, () -> new AlienScenes(n.substring(6).split(",")));
    }

    private record Take(String name, String world, double hour, int warm, int film, Runnable build, IntConsumer act) {}
    private final Deque<Take> takes = new ArrayDeque<>();
    private static ArmorStand stand;
    private Take now;
    private int t;
    private double ox, oz, oy;
    private Vec3 cam, look;
    private String follow;
    private double far = 1;

    private AlienScenes(String[] names) { for (String s : names) takes.add(take(s)); }

    private static void c(String s) { Scene.command(s); }
    private String at(double x, double y, double z) { return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", ox + x, oy + y, oz + z); }
    private String b(int x, int y, int z) { return (int) (ox + x) + " " + (int) (oy + y) + " " + (int) (oz + z); }
    /** Procura perto da origem o lugar mais plano, para o palco nao cair no pe de um paredao. */
    private void site() {
        var g = (dev.spacecraft.core.terrain.Terrain) dev.spacecraft.core.Surface.of(body(now.world));
        double best = 1e9; int bx = 0, bz = 0;
        for (int x = -1200; x <= 1200; x += 48) for (int z = -1200; z <= 1200; z += 48) {
            double lo = 1e9, hi = -1e9;
            for (int a = 0; a < 8; a++) for (int r = 12; r <= 72; r += 20) { double h = g.height(x + Math.cos(a * 0.785) * r, z + Math.sin(a * 0.785) * r); lo = Math.min(lo, h); hi = Math.max(hi, h); }
            if (hi - lo < best) { best = hi - lo; bx = x; bz = z; }
        }
        lx = bx; lz = bz; ox += bx; oz += bz; oy = Math.floor(g.height(bx, bz)) + 1;
        System.out.println("ALIEN palco " + bx + " " + bz + " desnivel " + best);
    }
    private int lx, lz;

    /** Palco no chao de verdade: aplaina um disco no terreno do planeta, para a areia nao cair e a paisagem aparecer atras. */
    private void floor(String block, int r) {
        var g = (dev.spacecraft.core.terrain.Terrain) dev.spacecraft.core.Surface.of(body(now.world));
        oy = Math.floor(g.height(lx, lz)) + 1;
        for (int z = -r; z <= r; z++) {
            int w = (int) Math.sqrt(r * r - z * z);
            c("fill " + b(-w, 0, z) + " " + b(w, 14, z) + " air");
            c("fill " + b(-w, -3, z) + " " + b(w, -1, z) + " " + block);
        }
    }
    private void mob(String id, double x, double z, double yaw) { mob(id, x, z, yaw, ""); }
    private void mob(String id, double x, double z, double yaw, String nbt) { c("summon spacecraft:" + id + " " + at(x, 0, z) + " {PersistenceRequired:1b,Rotation:[" + yaw + "f,0f]" + nbt + "}"); }
    private void camera(double x, double y, double z, double lx, double ly, double lz) { cam = new Vec3(ox + x, oy + y, oz + z); look = new Vec3(ox + lx, oy + ly, oz + lz); }
    private void player(double x, double z, float yaw, String mode) { c("gamemode " + mode); c("tp @s " + at(x, 0, z) + " " + yaw + " 0"); if (mode.equals("survival")) { suit(); c("effect give @s resistance 1000 4 true"); c("effect give @s regeneration 1000 4 true"); c("effect give @s fire_resistance 1000 0 true"); } }
    private static void suit() {
        server(p -> {
            for (var e : java.util.Map.of("helmet", net.minecraft.world.entity.EquipmentSlot.HEAD, "chestplate", net.minecraft.world.entity.EquipmentSlot.CHEST, "leggings", net.minecraft.world.entity.EquipmentSlot.LEGS, "boots", net.minecraft.world.entity.EquipmentSlot.FEET).entrySet()) {
                var i = dev.spacecraft.life.LifeContent.item("space_suit_" + e.getKey());
                p.setItemSlot(e.getValue(), i instanceof dev.spacecraft.life.suit.SuitItem x ? dev.spacecraft.life.LifeContent.charged(x) : new net.minecraft.world.item.ItemStack(i));
            }
        });
    }
    private void walk(boolean on, boolean sprint) { var o = Minecraft.getInstance().options; o.keyUp.setDown(on); o.keySprint.setDown(sprint); }
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f) { var s = Minecraft.getInstance().getSingleplayerServer(); s.execute(() -> f.accept(s.getPlayerList().getPlayers().get(0))); }
    /** Manda todos os alienigenas andarem dx blocos para o lado. */
    private static void go(double dx, double speed) { server(p -> { for (Alien a : p.serverLevel().getEntitiesOfClass(Alien.class, p.getBoundingBox().inflate(60))) a.getNavigation().moveTo(a.getX() + dx, a.getY(), a.getZ(), speed); }); }

    private Take duel(String id, String ground) {
        return new Take(id, "mars", 0.25, 20, 260, () -> {
            floor(ground, 24);
            player(-9, 0, -90, "survival");
            mob(id, 3, 0, 90);
            camera(-2, 2.2, 9, -2, 1.3, 0);
        }, i -> { if (i == 30) walk(true, true); if (i == 38) walk(false, false); if (i == 60) walk(true, true); if (i == 66) walk(false, false); if (i > 80 && i % 40 == 0) walk(true, false); if (i > 80 && i % 40 == 6) walk(false, false); if (i == 60) { follow = id; far = 0.75; } });
    }

    private Take take(String n) {
        return switch (n) {
            case "andar" -> new Take(n, "mars", 0.25, 20, 130, () -> {
                floor("spacecraft:mars_sand", 24);
                player(-20, 20, -90, "spectator");
                String[] k = {"tarv_scout", "tarv_soldier", "tarv_shieldbearer", "tarv_breaker", "tarv_commander"};
                for (int i = 0; i < k.length; i++) mob(k[i], -12 + i * 3.2, 0, -90);
                camera(1, 2.4, 11, -2, 1.3, 0);
            }, i -> { if (i % 10 == 5) go(8, 1); });
            case "numiandar" -> new Take(n, "mars", 0.25, 20, 130, () -> {
                floor("spacecraft:mars_sand", 24);
                player(-20, 20, -90, "spectator");
                String[] k = {"numi_porter", "numi_cook", "numi_trader", "numi_guide"};
                for (int i = 0; i < k.length; i++) mob(k[i], -11 + i * 3.1, 0, -90);
                camera(1, 2.2, 9, -2, 1.3, 0);
            }, i -> { if (i % 10 == 5) go(8, 0.9); });
            case "caravana" -> new Take(n, "mars", 0.25, 40, 260, () -> {
                floor("spacecraft:mars_sand", 24);
                player(9, 3, 90, "survival");
                String[] k = {"numi_porter", "numi_cook", "numi_trader", "numi_guide"};
                for (int i = 0; i < k.length; i++) mob(k[i], -12 + i * 3, 0, -90);
                camera(4, 2.0, 9, 2, 1.2, 0);
            }, i -> { if (i < 90 && i % 10 == 0) go(9, 0.9); });
            case "acampar" -> new Take(n, "mars", 0.75, 60, 420, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 25, 180, "spectator");
                mob("numi_guide", 0, 0, 0); mob("numi_trader", -5, -3, 0); mob("numi_cook", -8, -5, 0); mob("numi_porter", -12, -6, 0);
                camera(1.5, 3, 9, 0, 1, 0);
            }, i -> {});
            case "capsula" -> new Take(n, "mars", 0.46, 20, 200, () -> {
                floor("spacecraft:mars_sand", 24);
                player(-20, 20, -90, "spectator");
                camera(3, 2.2, 11, 0, 5, 0);
            }, i -> {
                if (i == 8) server(p -> {
                    var pod = new dev.spacecraft.alien.entity.TarvPod(dev.spacecraft.alien.ModAliens.TARV_POD.get(), p.serverLevel());
                    pod.load(null, p.blockPosition(), "tarv_soldier", "tarv_scout", "tarv_shieldbearer");
                    pod.setPos(ox, oy + 90, oz);
                    p.serverLevel().addFreshEntity(pod);
                });
                look = look.lerp(new Vec3(ox, oy + (i < 34 ? 5 : 1.8), oz), 0.1);
            });
            case "nave" -> new Take(n, "mars", 0.46, 20, 560, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 0, -90, "creative");
                camera(0, 2, 0, 20, 40, 0);
                }, i -> { if (i == 5) server(p -> { var m = dev.spacecraft.alien.entity.Mothership.over(p, null); m.mode(1); }); Entity m = first(Minecraft.getInstance(), "tarv_mothership"); if (m != null) look = look.lerp(m.position(), 0.2); });
            case "base", "invasao" -> new Take(n, "mars", 0.44, 60, n.equals("base") ? 700 : 2400, () -> {
                Body w = body("mars");
                var g = (dev.spacecraft.core.terrain.Terrain) dev.spacecraft.core.Surface.of(w);
                oy = Math.floor(g.height(lx, lz)) + 1;
                c("fill " + b(-16, -3, -16) + " " + b(16, -1, 16) + " spacecraft:mars_sand");
                c("fill " + b(-16, 0, -16) + " " + b(16, 12, 16) + " air");
                c("fill " + b(-4, 0, -4) + " " + b(4, 4, 4) + " minecraft:white_concrete hollow");
                c("fill " + b(-4, 1, -1) + " " + b(4, 2, 1) + " glass"); c("fill " + b(-3, 0, -3) + " " + b(3, 3, 3) + " air");
                c("setblock " + b(0, 0, -4) + " oak_door[half=lower]"); c("setblock " + b(0, 1, -4) + " oak_door[half=upper]"); c("setblock " + b(2, 2, 3) + " wall_torch[facing=north]");
                c("setblock " + b(2, 0, 2) + " beacon"); c("setblock " + b(-2, 0, 2) + " chest");
                player(0, 0, 0, "survival");
                camera(11, 5, 13, 0, 1.8, 0);
            }, i -> {
                if (i == 5) server(p -> Invasions.get(p.server).start(p));
                if (i == 100 || i == 140) c("invasion next");
                if (n.equals("base") && i > 400) { if (i == 401) { c("kill @e[type=spacecraft:tarv_soldier]"); } }
                if (n.equals("invasao")) { if (i == 700 || i == 1100) c("kill @e[type=#spacecraft:tarv]"); if (i > 1700 && i % 40 == 0) c("kill @e[type=#spacecraft:tarv]"); }
                double an = 0.86 + i * 0.0016; cam = new Vec3(ox + Math.cos(an) * 16, oy + 5.5, oz + Math.sin(an) * 16);
                if (i % 60 == 0) server(p -> { var v = Invasions.get(p.server).of(p); System.out.println("ALIEN invasao " + (v == null ? "-" : v.stage + " onda " + v.wave + " vivos " + v.alive.size() + " caindo " + v.falling + " feridas " + v.wounds.size()) + " sinal " + Invasions.signal(p)); });
            });
            case "morte" -> new Take(n, "mars", 0.25, 20, 70, () -> {
                floor("spacecraft:mars_sand", 24);
                player(-20, 20, -90, "spectator");
                String[] k = {"tarv_scout", "tarv_soldier", "tarv_shieldbearer", "tarv_breaker", "tarv_commander", "numi_trader"};
                for (int i = 0; i < k.length; i++) mob(k[i], -7 + i * 2.9, 0, 0);
                camera(1, 2.4, 10, 0, 1.3, 0);
            }, i -> { if (i == 15) c("kill @e[type=!player]"); });
            case "fila-tchip" -> parade(n, 0.8, "tchip_scavenger", "tchip_mechanic", "tchip_thief", "tchip_boss");
            case "fila-pauru" -> parade(n, 0.8, "pauru_sprout", "pauru_healer", "pauru_walker");
            case "fila-okrun" -> parade(n, 1, "okrun_spark", "okrun_smith", "okrun_guardian");
            case "fila-drenn" -> parade(n, 1, "drenn_harpooner", "drenn_tamer", "drenn_rider", "drenn_hurr");
            case "fila-ixel" -> parade(n, 1, "ixel_swarm", "ixel_walker", "ixel_claw", "ixel_tower");
            case "fila-bolm" -> parade(n, 1, "bolm_fry", "bolm_diver", "bolm_glassmaker", "bolm_engineer");
            case "fila-sarn" -> parade(n, 0.8, "sarn_apprentice", "sarn_tracker", "sarn_hunter", "sarn_elder");
            case "galope" -> new Take(n, "mars", 0.25, 20, 220, () -> {
                floor("spacecraft:mars_sand", 24);
                player(8, 0, 90, "survival");
                mob("drenn_hurr", -9, 1, -90); mob("drenn_rider", -11, 1, -90); mob("drenn_tamer", -13, -4, -90);
                camera(0, 2.2, 10, 0, 1.4, 0);
            }, i -> { if (i > 20) { follow = "drenn_rider"; far = 1.3; } });
            case "arpao" -> duel("drenn_harpooner", "spacecraft:mars_sand");
            case "juntar" -> new Take(n, "mars", 0.25, 10, 260, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 24, 180, "spectator");
                camera(0, 2.6, 8, 0, 1.4, 0);
            }, i -> { if (i == 2) for (int k = 0; k < 14; k++) mob("ixel_swarm", Math.cos(k * 0.7) * (2 + k % 3), Math.sin(k * 0.7) * (2 + k % 3), k * 40); if (i == 170) c("damage @e[type=spacecraft:ixel_claw,limit=1] 34"); if (i == 200) c("kill @e[type=spacecraft:ixel_claw]"); });
            case "oficio" -> new Take(n, "mars", 0.25, 10, 150, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 24, 180, "spectator");
                mob("bolm_glassmaker", -2.2, 0, 10); mob("bolm_engineer", 1.6, 0, -10); mob("bolm_fry", 0, 0.5, 0);
                camera(0, 1.7, 4.6, -0.3, 1.1, 0);
            }, i -> { if (i == 5) server(p -> { for (Alien a : p.serverLevel().getEntitiesOfClass(Alien.class, p.getBoundingBox().inflate(60))) if (!a.is("fry")) a.show(Alien.CALL); }); });
            case "duelo" -> new Take(n, "mars", 0.25, 20, 520, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 0, -90, "survival");
                c("attribute @s minecraft:generic.armor base set 14");
                camera(-3, 2.4, 9, 1, 1.4, 0);
            }, i -> { if (i == 2) mob("sarn_hunter", 6, 0, 90); if (i == 60) { follow = "sarn_hunter"; far = 0.95; } if (i == 430) server(p -> { for (Alien a : p.serverLevel().getEntitiesOfClass(Alien.class, p.getBoundingBox().inflate(40))) a.hurt(p.damageSources().playerAttack(p), 200); }); });
            case "furto" -> new Take(n, "mars", 0.25, 20, 200, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 0, -90, "survival");
                c("item replace entity @s inventory.5 with diamond 12");
                camera(-3, 1.8, 6, -3, 0.8, 0);
                follow = "tchip_thief"; far = 1.1;
            }, i -> { if (i == 2) mob("tchip_thief", -8, 1, -90, ",Cool:0"); });
            case "curar" -> new Take(n, "mars", 0.25, 20, 160, () -> {
                floor("spacecraft:mars_sand", 24);
                player(2, 0, 90, "survival");
                camera(0, 1.8, 6, 0, 1.2, 0);
            }, i -> { if (i == 1) { c("effect clear @s"); c("damage @s 11"); } if (i == 3) { mob("pauru_healer", -2, 0, -90); mob("pauru_sprout", -3, -2, -90); mob("pauru_sprout", 0, -2.5, 0); } });
            case "raiz" -> new Take(n, "mars", 0.25, 20, 200, () -> {
                floor("spacecraft:mars_sand", 24);
                player(6, 0, 90, "survival");
                mob("pauru_rootmother", 0, 0, -20); mob("pauru_sprout", 3, 2, -90); mob("pauru_walker", -5, -4, 0);
                camera(1, 3.4, 13, 1, 2.4, 0);
            }, i -> { if (i == 90) server(p -> { for (Alien a : p.serverLevel().getEntitiesOfClass(Alien.class, p.getBoundingBox().inflate(20))) if (a.is("rootmother")) a.hurt(p.damageSources().playerAttack(p), 1); }); });
            case "estatua" -> new Take(n, "mars", 0.25, 20, 200, () -> {
                floor("spacecraft:mars_sand", 24);
                player(0, 25, 180, "spectator");
                mob("okrun_smith", -2, 0, 0); mob("okrun_guardian", 1.5, 0, 0);
                camera(0, 2, 7, 0, 1.4, 0);
            }, i -> { if (i == 40) c("time set " + (long) (body("mars").dayTicks() * 0.75)); if (i == 130) c("time set " + (long) (body("mars").dayTicks() * 0.25)); });
            default -> duel(n, "spacecraft:mars_sand");
        };
    }

    private Take parade(String n, double speed, String... k) {
        return new Take(n, "mars", 0.25, 20, 150, () -> {
            floor("spacecraft:mars_sand", 24);
            player(-20, 20, -90, "spectator");
            for (int i = 0; i < k.length; i++) mob(k[i], -9 + i * 2.6, 0, -90);
            camera(-2, 1.9, 7, -3.5, 1.1, 0);
        }, i -> { if (i % 10 == 5) go(8, speed); look = look.add(0.02, 0, 0); cam = cam.add(0.02, 0, 0); });
    }

    private static Body body(String id) { return Universe.SOL.body(id); }

    @Override
    public boolean tick(int tick, Minecraft mc) {
        if (now == null) {
            now = takes.poll();
            if (now == null) return true;
            t = -now.warm - 170;
            Body w = body(now.world);
            ox = w.originX(); oz = w.originZ(); site();
            follow = null; cam = null; stand = null; far = 1;
            walk(false, false);
            c("gamerule doMobSpawning false"); c("gamerule commandModificationBlockLimit 2000000"); c("gamerule sendCommandFeedback false"); c("gamerule doDaylightCycle false");
            c("gamemode spectator"); c("effect clear @s"); c("invasion stop");
            c("execute in spacecraft:cosmos run tp @s " + at(0, 20, 0));
            c("time set " + (long) (w.dayTicks() * now.hour));
        }
        t++;
        if (t == -now.warm - 120) { c("kill @e[type=!player]"); }
        if (t == -now.warm - 90) now.build.run();
        if (t == -now.warm - 40) mc.levelRenderer.allChanged();   // camera parada nao refaz os pedacos que mudaram longe do jogador
        if (t == -now.warm && cam != null) { ArmorStand s = new ArmorStand(mc.level, cam.x, cam.y - 1.7, cam.z); s.setInvisible(true); stand = s; }
        if (stand != null) eye(mc);
        if (t >= 0) {
            now.act.accept(t);
            Scene.shot(String.format("%s_%04d", now.name, t));
            if (t % 10 == 0) log();
            if (t >= now.film) now = null;
        }
        return false;
    }

    private void eye(Minecraft mc) {
        ArmorStand s = stand;
        Entity f = follow == null ? null : first(mc, follow);
        if (f != null) {
            Vec3 to = f.position().add(0, f.getBbHeight() * 0.55, 0);
            look = look.lerp(to, 0.2);
            double r = (3.4 + f.getBbWidth() * 2.2) * far;
            cam = cam.lerp(to.add(-r * 0.4, 0.7, r), 0.1);
        }
        Vec3 d = look.subtract(cam);
        s.xo = s.xOld = s.getX(); s.yo = s.yOld = s.getY(); s.zo = s.zOld = s.getZ(); s.yRotO = s.getYRot(); s.xRotO = s.getXRot();
        s.setPos(cam.x, cam.y - s.getEyeHeight(), cam.z);
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
        s.setYRot(s.yRotO + Mth.wrapDegrees(yaw - s.yRotO));
        s.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        s.yHeadRotO = s.yHeadRot; s.yHeadRot = s.getYRot();
    }

    private static Entity first(Minecraft mc, String type) {
        for (Entity e : mc.level.entitiesForRendering()) if (EntityType.getKey(e.getType()).getPath().equals(type)) return e;
        return null;
    }

    /** O jogador aparece como isca; a camera e um suporte que so existe durante o desenho. */
    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Eye {
        @SubscribeEvent static void pre(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) { if (stand != null) Minecraft.getInstance().cameraEntity = stand; }
        @SubscribeEvent static void post(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) { if (stand != null) Minecraft.getInstance().cameraEntity = Minecraft.getInstance().player; }
    }

    private void log() {
        String name = now.name; int at = t; double x = ox, y = oy, z = oz;
        server(p -> {
            List<String> l = new ArrayList<>();
            for (Alien e : p.serverLevel().getEntitiesOfClass(Alien.class, new AABB(p.blockPosition()).inflate(100, 200, 100)))
                l.add(String.format(java.util.Locale.ROOT, "%s s%d (%.1f %.1f %.1f) hp%.0f%s", e.kind().id(), e.state(), e.getX() - x, e.getY() - y, e.getZ() - z, e.getHealth(), (e.getTarget() != null ? " ALVO" : "") + (e instanceof dev.spacecraft.alien.entity.Tchip h ? " " + h.debug() : "")));
            System.out.printf(java.util.Locale.ROOT, "ALIEN %s t=%d jogador(%.1f %.1f %.1f) hp%.1f | %s%n", name, at, p.getX() - x, p.getY() - y, p.getZ() - z, p.getHealth(), String.join(" ; ", l));
        });
    }
}
