package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.peril.Castaway;
import dev.spacecraft.peril.VoidCreature;
import dev.spacecraft.peril.Wrecks;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Fotografa e mede os perigos do espaco: ./gradlew runClient -Pcena=perigos:retratos,ripper,piratas */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PerilScenes implements Scene {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) {
        String n = System.getProperty("spacecraft.cena", "");
        if (n.startsWith("perigos:")) Scenes.ALL.put(n, () -> new PerilScenes(n.substring(8).split(",")));
    }

    private record Take(String name, int length, Runnable build, IntConsumer act) {}

    private static ArmorStand stand;
    private final Deque<String> names = new ArrayDeque<>();
    private final FlightScenes.Script in = new FlightScenes.Script();
    private Take now;
    private int t, index;
    private Vec3 at = Vec3.ZERO;

    private PerilScenes(String[] n) { for (String s : n) names.add(s); }

    private static void c(String s) { Scene.command(s); }
    private String p(double x, double y, double z) { return String.format(Locale.ROOT, "%.2f %.2f %.2f", at.x + x, at.y + y, at.z + z); }
    private String b(int x, int y, int z) { return (int) Math.floor(at.x + x) + " " + (int) (at.y + y) + " " + (int) Math.floor(at.z + z); }
    private void mob(String id, double x, double y, double z, String nbt) { c("summon spacecraft:" + id + " " + p(x, y, z) + " " + nbt); }
    private void shot(String s) { Scene.shot("p_" + s); }

    private void look(Vec3 from, Vec3 to) {
        Minecraft mc = Minecraft.getInstance();
        if (stand == null) { stand = new ArmorStand(mc.level, from.x, from.y - 1.62, from.z); stand.setInvisible(true); }
        Vec3 d = to.subtract(from);
        stand.setPos(from.x, from.y - stand.getEyeHeight(), from.z);
        stand.setYRot((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        stand.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        stand.setYHeadRot(stand.getYRot()); stand.setYBodyRot(stand.getYRot());
        stand.xo = stand.xOld = stand.getX(); stand.yo = stand.yOld = stand.getY(); stand.zo = stand.zOld = stand.getZ();
        stand.yRotO = stand.getYRot(); stand.xRotO = stand.getXRot(); stand.yHeadRotO = stand.getYRot();
    }
    private void look(double x, double y, double z, double tx, double ty, double tz) { look(at.add(x, y, z), at.add(tx, ty, tz)); }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Eye {
        @SubscribeEvent static void pre(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) {
            FlightClient f = FlightClient.get();
            if (f != null && Scenes.ALL.keySet().stream().anyMatch(k -> k.startsWith("perigos:"))) {
                eyeYaw += (wantYaw - eyeYaw) * 0.05; eyePitch += (wantPitch - eyePitch) * 0.05;
                f.lookYaw = eyeYaw; f.lookPitch = eyePitch;
            }
            if (stand != null) Minecraft.getInstance().cameraEntity = stand; }
        @SubscribeEvent static void post(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) { if (stand != null) Minecraft.getInstance().cameraEntity = Minecraft.getInstance().player; }
    }

    private static Entity first(String type) {
        Entity best = null;
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering())
            if (EntityType.getKey(e.getType()).getPath().equals(type) && (best == null || e.getId() < best.getId())) best = e;
        return best;
    }
    private static void server(java.util.function.Consumer<ServerPlayer> f) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> f.accept(s.getPlayerList().getPlayers().get(0)));
    }

    private static final String[][] PORTRAITS = {
            // bicho, estado, distancia, altura do olhar, nome
            {"hull_ripper", "0", "3.4", "0.8", "rasga"}, {"hull_ripper", "2", "3.4", "0.8", "rasga_bote"}, {"star_eater", "0", "11", "1.8", "apaga"}, {"star_eater", "2", "9", "1.8", "apaga_boca"},
            {"wreck_stowaway", "0", "2.3", "0.9", "clandestino_dobrado"}, {"wreck_stowaway", "3", "2.6", "1.1", "clandestino"}, {"raider", "0", "2.2", "1.1", "saqueador"}, {"raider_captain", "0", "2.2", "1.1", "capitao"},
            {"castaway", "0", "2.2", "1.0", "naufrago"}, {"raider_skiff", "0", "5.6", "1.1", "gralha"}};

    private Take portraits() {
        return new Take("retratos", PORTRAITS.length * 60, () -> c("gamemode spectator"), i -> {
            int k = i / 60, a = i % 60;
            if (k >= PORTRAITS.length) return;
            String[] q = PORTRAITS[k];
            double d = Double.parseDouble(q[2]), h = Double.parseDouble(q[3]);
            if (a == 0) server(p -> p.serverLevel().getAllEntities().forEach(x -> { if (x instanceof VoidCreature) x.discard(); }));
            if (a == 5) mob(q[0], 0, 0, 0, "{NoAI:1b,PersistenceRequired:1b,State:" + q[1] + "b,Rotation:[0f,0f]}");
            Entity e = first(q[0]);
            if (e != null) { Vec3 m = e.position().add(0, h, 0); double y = a < 45 ? 0.6 : 2.5; look(m.add(Math.sin(y) * d, d * 0.22, Math.cos(y) * d), m); }
            if (a == 42) shot(q[4]);
            if (a == 57) shot(q[4] + "_tras");
        });
    }

    private void fly() {
        stand = null;
        c("gamemode creative");
        c("summon spacecraft:sparrow " + p(0, 0, 0) + " {Phase:3b,Main:1f}");
    }

    /** Uma perseguicao: a nave voa sozinha e a camera olha em volta. */
    private Take chase(String name, String peril, int length, IntConsumer pilot) {
        return new Take(name, length, this::fly, i -> {
            FlightClient f = FlightClient.get();
            if (i == 10) FlightScenes.mount();
            if (f == null) { if (i > 40) System.out.println("PERIGO sem nave t=" + i); return; }
            f.controls = in;
            if (i == 40) c("perigo " + peril);
            pilot.accept(i);
            if (!Film.on() && i >= 40 && i % 10 == 0) shot(String.format("%s_%04d", name, i));
        });
    }

    /** Mira da camera: anda um pouco a cada quadro, para o filme sair liso. */
    private static double wantYaw, wantPitch, eyeYaw, eyePitch;

    /** Vira a camera para o primeiro bicho desse tipo. */
    private static void watch(String type) {
        FlightClient f = FlightClient.get();
        Entity e = first(type);
        if (f == null || e == null) return;
        Vector3d d = new Vector3d(e.getX() - f.pos.x, e.getY() + 1 - f.pos.y, e.getZ() - f.pos.z);
        new Quaterniond(f.aim).conjugate().transform(d);
        wantYaw = Math.clamp(Math.atan2(-d.x, -d.z), -2.6, 2.6);
        wantPitch = Math.clamp(Math.atan2(d.y, Math.hypot(d.x, d.z)), -0.7, 0.7);
    }

    private Take wreck(String fate) {
        BlockPos[] o = new BlockPos[1];
        return new Take("nave_" + fate, 260, () -> {
            c("gamemode spectator");
            c("effect clear @s");
            server(p -> { o[0] = BlockPos.containing(at); Wrecks.build(p.serverLevel(), o[0], Wrecks.Fate.valueOf(fate.toUpperCase(Locale.ROOT)), 7 + fate.hashCode(), true, false); });
        }, i -> {
            // proa em x=0, popa em x+: a planta sempre no mesmo eixo nas fotos
            if (i < 150) look(-6, 14, 27, 23, 0, 0);
            if (i == 140) shot("nave_" + fate + "_fora");
            if (i == 151) look(66, 10, -22, 34, 0, 0);
            if (i == 165) shot("nave_" + fate + "_popa");
            int[] cam = {8, 12, 21, 30, 39};
            if (i >= 170) { int k = Math.min(4, (i - 170) / 18); look(cam[k] + 0.5, 0.2, 0.5, cam[k] + 6, -0.6, k % 2 == 0 ? 1.4 : -0.6); if ((i - 170) % 18 == 15) shot("nave_" + fate + "_dentro" + k); }
        });
    }

    /** filme-ripper-150-330: grava so esse trecho da cena. */
    private Take filmed(String n) {
        String[] a = n.split("-");
        Take k = take(a[1]);
        int from = Integer.parseInt(a[2]), to = Integer.parseInt(a[3]);
        return new Take(n, to + 5, k.build, i -> {
            k.act.accept(i);
            Minecraft.getInstance().options.hideGui = !a[1].equals("chamado");
            if (i == from - 5) c("tick rate 5");
            if (i == from) Film.start("p_" + a[1]);
            if (i == to) { Film.stop(); c("tick rate 20"); }
        });
    }

    private Take take(String n) {
        if (n.startsWith("filme-")) return filmed(n);
        if (n.startsWith("nave-")) return wreck(n.substring(5));
        return switch (n) {
            case "retratos" -> portraits();
            // voa reto; aos 400 gira forte para soltar
            case "ripper" -> chase(n, "rasga_casco", 760, i -> { in.throttle = i > 45 && i < 130 ? 1 : 0; in.roll = i > 480 && i < 620 ? 1 : 0; if (i > 40) watch("hull_ripper"); });
            case "eater" -> chase(n, "apaga_estrelas", 900, i -> { in.throttle = i > 45 && i < 160 ? 1 : 0; if (i > 40) watch("star_eater"); });
            // motor desligado o tempo todo: deve perder a nave de vista
            case "escuro" -> chase(n, "apaga_estrelas", 700, i -> { in.throttle = 0; if (i > 40) watch("star_eater"); });
            case "piratas" -> chase(n, "piratas", 1500, i -> { if (i == 20) { c("give @s diamond 12"); c("give @s dirt 64"); c("give @s iron_ingot 5"); c("give @s gold_ingot 9"); c("give @s emerald 9"); }
                in.throttle = i > 45 && i < 90 ? 1 : 0; Minecraft.getInstance().options.hideGui = i > 520; if (i > 40) watch("raider_skiff"); });
            case "pagar" -> chase(n, "capitao", 700, i -> {
                if (i == 20) { c("give @s diamond 12"); c("give @s dirt 64"); c("give @s iron_ingot 5"); c("give @s gold_ingot 9"); }
                if (i == 420) c("gralha pagar");
                Minecraft.getInstance().options.hideGui = false;
                if (i > 40) watch("raider_skiff");
                if (i % 100 == 0) server(p -> System.out.println("PERIGO bolsa " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList()));
            });
            // nave ja quebrada e a deriva: a tripulacao corta o casco, rouba e volta
            case "abordagem" -> chase(n, "capitao", 1100, i -> {
                if (i == 20) for (String x : new String[] {"diamond 12", "dirt 64", "iron_ingot 5", "gold_ingot 9", "emerald 9", "netherite_ingot 1", "cobblestone 64"}) c("give @s " + x);
                in.throttle = i > 40 && i < 60 ? 1 : 0;
                if (i > 40) watch(first("raider") != null ? "raider" : "raider_skiff");
                if (i == 300) server(p -> { p.serverLevel().getEntitiesOfClass(dev.spacecraft.peril.RaiderSkiff.class, p.getBoundingBox().inflate(80)).forEach(k -> k.hurt(p.damageSources().playerAttack(p), 1)); });
                if (i == 340) server(p -> dev.spacecraft.hangar.ShipDamage.hit(p.getVehicle(), p.position(), 80, dev.spacecraft.hangar.ShipDamage.Kind.IMPACT, null));
                if (i % 100 == 0) server(p -> System.out.println("PERIGO bolsa " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList()));
            });
            // chamado de radio de verdade, com destroco montado a frente
            case "chamado" -> chase(n, "nave_perdida", 500, i -> { in.throttle = i > 45 && i < 120 ? 1 : 0; Minecraft.getInstance().options.hideGui = false; });
            // nave que era isca: ajudar quem esta la dentro chama os outros
            case "isca" -> new Take(n, 460, () -> {
                c("gamemode survival"); c("effect give @s regeneration 1000 6 true"); c("effect give @s night_vision 1000 0 true");
                server(p -> Wrecks.build(p.serverLevel(), BlockPos.containing(at), Wrecks.Fate.LURE, 99, true, false));
                c("tp @s " + p(11, -2, 0) + " -90 0");
            }, i -> {
                look(9.5, 0.3, 0, 16, -1, 0);
                if (i == 20) c("tp @s " + p(11, -2, 0) + " -90 0");
                if (i == 60) server(p -> {
                    int full = 0, all = 0; String book = "";
                    for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(at).offset(-2, -8, -12), BlockPos.containing(at).offset(70, 9, 12)))
                        if (p.serverLevel().getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity k) {
                            all++; if (!k.isEmpty()) full++;
                            for (int j = 0; j < k.getContainerSize(); j++) if (k.getItem(j).is(Items.WRITTEN_BOOK)) book = k.getItem(j).getHoverName().getString() + " " + k.getItem(j).get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT).getPages(false).stream().map(x -> x.getString()).toList();
                        }
                    System.out.println("PERIGO armarios " + full + "/" + all + " diario " + book.replace('\n', ' '));
                });
                if (i == 70 || i == 90 || i == 110) server(p -> {
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
                    for (Castaway k : p.serverLevel().getEntitiesOfClass(Castaway.class, p.getBoundingBox().inflate(8))) System.out.println("PERIGO presente " + p.interactOn(k, InteractionHand.MAIN_HAND));
                });
                if (i == 160) c("item replace entity @s weapon.mainhand with spacecraft:motion_tracker");
                if (i > 160) Minecraft.getInstance().options.hideGui = false;
                if (i % 20 == 0) shot(String.format("%s_%04d", n, i));
            });
            // o clandestino parado na luz, solto no escuro
            case "clandestino" -> new Take(n, 420, () -> {
                c("fill " + b(-8, -1, -4) + " " + b(12, 4, 4) + " spacecraft:wreck_panel hollow");
                c("fill " + b(-7, -1, -3) + " " + b(11, -1, 3) + " spacecraft:wreck_deck");
                c("gamemode survival"); c("effect give @s regeneration 1000 6 true"); c("effect give @s night_vision 1000 0 true");
                c("tp @s " + p(-5, 0, 0) + " -90 0");
                mob("wreck_stowaway", 8, 0, 0, "{PersistenceRequired:1b}");
            }, i -> {
                look(-1, 2.6, 2.6, 3, 0.6, -0.5);
                if (i == 60) c("tp @s " + p(1, 0, 0) + " 90 0");
                if (i == 200) c("setblock " + b(0, 3, 0) + " light[level=15]");
                if (i == 320) c("setblock " + b(0, 3, 0) + " air");
                if (!Film.on() && i % 10 == 0) shot(String.format("%s_%04d", n, i));
            });
            case "naufrago" -> new Take(n, 200, () -> {
                c("fill " + b(-6, -1, -4) + " " + b(6, -1, 4) + " spacecraft:wreck_deck");
                c("fill " + b(-6, 0, -4) + " " + b(6, 4, -4) + " spacecraft:wreck_panel");
                c("gamemode survival"); c("effect give @s regeneration 1000 6 true"); c("clear @s"); c("tp @s " + p(-2, 0, 0) + " -90 0");
                mob("castaway", 1, 0, 0, "{PersistenceRequired:1b}");
                stand = null;
            }, i -> {
                look(-0.5, 1.6, 3.6, -0.3, 1, 0);
                if (i == 40 || i == 70 || i == 100) server(p -> {
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
                    for (Castaway k : p.serverLevel().getEntitiesOfClass(Castaway.class, p.getBoundingBox().inflate(8))) System.out.println("PERIGO presente " + p.interactOn(k, InteractionHand.MAIN_HAND));
                });
                if (i == 150) server(p -> System.out.println("PERIGO ganhou " + p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(12)).stream().map(x -> x.getItem().toString()).toList() + " bolsa " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList()));
                if (i % 20 == 0) shot(String.format("%s_%04d", n, i));
            });
            // tripulacao contra alguem solto no espaco
            case "tripulacao" -> new Take(n, 360, () -> {
                c("fill " + b(-12, -1, -6) + " " + b(12, -1, 6) + " spacecraft:wreck_deck");
                c("gamemode survival"); c("effect give @s regeneration 1000 6 true"); c("tp @s " + p(-6, 0, 0) + " -90 0");
                mob("raider", 7, 0, 2, "{PersistenceRequired:1b}"); mob("raider_captain", 8, 0, -2, "{PersistenceRequired:1b}");
            }, i -> { look(-3, 2.4, 6.5, 1, 0.8, 0); if (!Film.on() && i % 10 == 0) shot(String.format("%s_%04d", n, i)); });
            // le e sorteia todas as tabelas
            case "tabelas" -> new Take(n, 20, () -> server(p -> {
                ServerLevel l = p.serverLevel();
                for (String s : new String[] {"chests/wreck_locker", "chests/wreck_captain", "gameplay/castaway_gift"}) {
                    var table = l.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, SpaceCraft.id(s)));
                    java.util.Map<String, Integer> sum = new java.util.TreeMap<>();
                    var ps = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position())
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, p);
                    for (int i = 0; i < 200; i++) table.getRandomItems(ps.create(s.startsWith("chests") ? net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST : net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.GIFT)).forEach(x -> sum.merge(BuiltInRegistries.ITEM.getKey(x.getItem()).getPath(), x.getCount(), Integer::sum));
                    System.out.println("PERIGO tabela " + s + " x200 " + sum);
                }
            }), i -> {});
            default -> throw new IllegalArgumentException(n);
        };
    }

    @Override public boolean tick(int tick, Minecraft mc) {
        if (tick < 20) return false;
        if (now == null) {
            String n = names.poll();
            if (n == null) return true;
            Body b = Universe.SOL.body("mars");
            Vector3d sun = new Vector3d(b.system.star().pos).sub(b.pos).normalize().rotateY(0.7).mul(b.radius + 900).add(b.pos);
            at = new Vec3(Math.floor(sun.x) + 0.5, 160, Math.floor(sun.z) + 0.5 + 400 * index++);
            now = take(n);
            t = -80;
            stand = null;
            in.throttle = in.roll = 0;
            wantYaw = wantPitch = eyeYaw = eyePitch = 0;
            c("ride @s dismount");
            c("gamerule doMobSpawning false"); c("gamerule doDaylightCycle false"); c("gamerule sendCommandFeedback false"); c("gamerule doImmediateRespawn true"); c("gamerule keepInventory true");
            c("difficulty normal");
            c("effect clear @s"); c("clear @s");
            c("gamemode spectator");
            c("execute in spacecraft:cosmos run tp @s " + p(0, 6, 12) + " 180 20");
        }
        t++;
        if (t == -40) c("kill @e[type=!player]");
        if (t == -20) now.build.run();
        if (t >= 0) {
            now.act.accept(t);
            if (t % 10 == 0) log(now.name, t);
            if (t >= now.length) now = null;
        }
        return false;
    }

    private void log(String name, int t) {
        server(p -> {
            StringBuilder b = new StringBuilder();
            var v = p.getRootVehicle();
            for (VoidCreature e : p.serverLevel().getEntitiesOfClass(VoidCreature.class, new AABB(p.blockPosition()).inflate(300)))
                b.append(String.format(Locale.ROOT, " ; %s#%d s%d (%.1f %.1f %.1f) hp%.0f%s", EntityType.getKey(e.getType()).getPath(), e.getId() % 1000, e.state(), e.getX() - v.getX(), e.getY() - v.getY(), e.getZ() - v.getZ(), e.getHealth(), e.isInWall() ? " NA_PAREDE" : ""));
            System.out.printf(Locale.ROOT, "PERIGO %s t=%d vel%.2f hp%.1f%s%s%n", name, t, v instanceof ShipEntity s ? s.getDeltaMovement().length() : -1.0, p.getHealth(), v instanceof ShipEntity ? " nave" : "", b);
        });
    }
}
