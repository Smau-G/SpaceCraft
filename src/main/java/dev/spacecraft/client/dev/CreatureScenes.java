package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.GenKinds;
import dev.spacecraft.creature.entity.SpaceCreature;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Filma e mede os bichos: ./gradlew runClient -Pcena=bichos:hopper,stalker */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CreatureScenes implements Scene {
    /** Altura do palco: uma clareira aberta no chao de verdade, na origem do mundo. */
    private int Y;
    private static final String M = "spacecraft:";

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        String n = System.getProperty("spacecraft.cena", "");
        if (n.startsWith("bichos:")) Scenes.ALL.put(n, () -> new CreatureScenes(n.substring(7).split(",")));
    }

    private record Take(String name, String world, double hour, int warm, int film, Runnable build, IntConsumer act) {}

    private final Deque<Take> takes = new ArrayDeque<>();
    private static ArmorStand stand;
    private Take now;
    private int t;
    private double ox, oz;
    private Vec3 cam, look;
    private String follow;
    private int shots;

    private CreatureScenes(String[] names) { for (String s : names) takes.add(take(s)); }

    private static void c(String s) { Scene.command(s); }
    private String at(double x, double y, double z) { return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", ox + x, Y + y, oz + z); }
    private String b(int x, int y, int z) { return (int) (ox + x) + " " + (Y + y) + " " + (int) (oz + z); }
    /** O regolito e a areia caem, entao o palco tem uma laje firme embaixo. */
    private void floor(String block, int r) { c("fill " + b(-r, -5, -r) + " " + b(r, -5, r) + " bedrock"); c("fill " + b(-r, -4, -r) + " " + b(r, -1, r) + " " + M + block); }
    private void mob(String id, double x, double y, double z, String nbt) { c("summon " + M + id + " " + at(x, y, z) + " " + nbt); }
    private void camera(double x, double y, double z, double lx, double ly, double lz) { cam = new Vec3(ox + x, Y + y, oz + z); look = new Vec3(ox + lx, Y + ly, oz + lz); }
    private void player(double x, double y, double z, float yaw, String mode) { c("gamemode " + mode); c("tp @s " + at(x, y, z) + " " + yaw + " 0"); }
    private void walk(boolean on, boolean sprint) { var o = Minecraft.getInstance().options; o.keyUp.setDown(on); o.keySprint.setDown(sprint); }

    private int g(String[] a) {
        Body w = body(a[1]);
        return dev.spacecraft.core.Surface.of(w).height(ox + 26 - w.originX(), oz - w.originZ()) + 1;
    }

    /** real-mundo-lugar-hora[-bicho]: o que nasce sozinho no terreno de verdade. A camera espera o bicho pedido, ou o primeiro que aparecer, e vai atras. */
    private Take real(String n) {
        String[] a = n.split("-");
        return new Take(n, a[1], Integer.parseInt(a[3]) / 100.0, 60, 900, () -> {
            Body w = body(a[1]);
            var g = (dev.spacecraft.core.terrain.Terrain) dev.spacecraft.core.Surface.of(w);
            double[] l = g.landmarks().getOrDefault(a[2], new double[] {0, 0});
            // o lugar tambem pode ser um bioma: vale o miolo do primeiro trecho largo dele
            int want = g.biomes.indexOf(a[2]);
            if (want >= 0) search: for (double z = 0; z < 1500; z += 90) for (double x = 0; x < w.circumference(); x += 90)
                if (g.biome(x, z) == want && g.biome(x + 45, z) == want && g.biome(x - 45, z) == want && g.biome(x, z + 45) == want && g.biome(x, z - 45) == want) { l = new double[] {x, z}; break search; }
            ox += Math.floor(l[0]) + 0.5; oz += Math.floor(l[1]) + 0.5;
            c("gamemode creative");
            if (!n.endsWith("-fundo")) c("effect give @s night_vision 1000 0 true"); else c("effect clear @s");
            c("tp @s " + at(0, g.height(l[0], l[1]) + 2 - Y - (n.endsWith("-fundo") ? 60 : 0), 0));
            System.out.println("BICHO lugar " + n + " bioma " + g.biomes.get(g.biome(l[0], l[1])) + " y " + g.height(l[0], l[1]) + " lugares " + g.landmarks().keySet());
        }, i -> {
            if (i == 1) {
                if (a[2].startsWith("tubo")) Minecraft.getInstance().getSingleplayerServer().execute(() -> {
                    var p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    var at = p.blockPosition().mutable().move(0, -6, 0);
                    while (at.getY() > -60 && !(p.serverLevel().getBlockState(at).isAir() && !p.serverLevel().getBlockState(at.below()).isAir() && p.serverLevel().getBlockState(at.above(3)).isAir())) at.move(0, -1, 0);
                    p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    System.out.println("BICHO tubo y " + at.getY());
                });
                c("gamerule doMobSpawning true");
            }
            Minecraft mc = Minecraft.getInstance();
            // a Boca da Duna e rara: para o teste nao depender de sorte, uma vem de qualquer jeito
            if (i == 60 && a.length > 4 && a[4].equals("dune_maw") && follow == null) c("summon " + M + "dune_maw " + at(26, g(a) - Y, 0) + " {PersistenceRequired:1b}");
            // isca: anda na direcao do bicho; a Boca da Duna so ouve passo seguido
            boolean go = follow != null && !mc.player.isCreative() && (shots % 120 < 45 || follow.equals("dune_maw"));
            Entity prey = go ? first(mc, follow) : null;
            if (prey != null && (follow.equals("dune_maw") ? shots < 6 : prey.distanceTo(mc.player) > 6)) mc.player.setYRot((float) Math.toDegrees(Math.atan2(prey.getZ() - mc.player.getZ(), prey.getX() - mc.player.getX())) - 90 + (follow.equals("dune_maw") ? 25 : 0));
            walk(go, false);
            if (follow == null) for (Entity e : mc.level.entitiesForRendering()) if (e instanceof SpaceCreature && (a.length < 5 || a[4].equals("fundo") || a[4].equals("montado") && e instanceof dev.spacecraft.creature.entity.GenCreature || net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath().equals(a[4]))) {
                follow = net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath();
                look = e.position(); cam = look.add(3, 2, 6);
                stage(mc);
                shots = 0;
                if (e instanceof net.minecraft.world.entity.monster.Enemy) {
                    mc.options.autoJump().set(true);
                    if (follow.equals("dune_maw")) {
                        double px = e.getX() + 20, pz = e.getZ();
                        c(String.format(java.util.Locale.ROOT, "tp @s %.2f %d %.2f", px, mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(px), (int) Math.floor(pz)), pz));
                    }
                    c("gamemode survival");
                    c("effect give @s resistance 1000 4 true");
                }
                break;
            }
        });
    }

    /** real-canto: no mar de Europa, responde ao Cantor com cinco blocos musicais e segue ate a concha da Perola. */
    private Take choir() {
        int[] song = {8, 15, 22, 18, 13};
        return new Take("real-canto", "europa", 0.25, 60, 3200, () -> {
            var g = (dev.spacecraft.core.terrain.Terrain) dev.spacecraft.core.Surface.of(body("europa"));
            Y = g.height(0, 0) - 62;
            c("gamemode survival");
            c("effect give @s water_breathing 1000 0 true");
            c("effect give @s resistance 1000 4 true");
            c("fill " + b(-3, -1, -3) + " " + b(3, -1, 3) + " glass");
            for (int i = 0; i < 5; i++) c("setblock " + b(i - 2, 0, -2) + " note_block[note=" + song[i] + "]");
            c("tp @s " + at(0.5, 0, 0.5) + " 180 30");
            cam = new Vec3(ox + 4, Y + 4, oz + 9);
            look = new Vec3(ox, Y + 2, oz - 6);
            c("gamerule doMobSpawning true");
        }, i -> {
            Minecraft mc = Minecraft.getInstance();
            if (i == 5) { mob("gen_leviathan", 0, 4, -9, "{Kind:\"choir_ray\",PersistenceRequired:1b}"); follow = "gen_leviathan"; }
            if (i >= 300 && i < 400 && i % 20 < 2) {
                var at = net.minecraft.core.BlockPos.containing(ox + (i - 300) / 20 - 2, Y, oz - 2);
                if (i % 20 == 0) mc.gameMode.startDestroyBlock(at, net.minecraft.core.Direction.UP); else mc.gameMode.stopDestroyBlock();
            }
            Entity ray = first(mc, "gen_leviathan"), shell = first(mc, "gen_sessile");
            boolean open = shell instanceof dev.spacecraft.creature.entity.GenCreature g && g.state() == dev.spacecraft.creature.entity.GenCreature.SHOW;
            if (i == 480) c("gamemode creative");
            if (i > 480 && i % 25 == 0 && !open && ray != null) c(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", ray.getX() + 4, ray.getY() + 2, ray.getZ() + 4));
            if (open && !follow.equals("gen_sessile")) { follow = "gen_sessile"; c(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", shell.getX() + 2, shell.getY() + 2, shell.getZ() + 2)); shots = Math.min(shots, 200); opened = i; }
            if (open && i == opened + 160) mc.gameMode.interact(mc.player, shell, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (opened > 0 && i == opened + 260) { System.out.println("BICHO perola na mao: " + mc.player.getInventory().items.stream().filter(x -> !x.isEmpty()).toList()); shots = 300; }
        });
    }
    private int opened;

    /** dorso: em pe na Baleia-Filao que anda, tirando minerio com a picareta; ao lado, a Flor-Balao enche um balde e um caldeirao. */
    private Take back() {
        return new Take("dorso", "moon", 0.25, 60, 420, () -> {
            floor("moon_basalt", 30);
            gen(GenKinds.get("lode_whale"), 0, 6, 0, ",PersistenceRequired:1b");
            gen(GenKinds.get("acid_petal"), 12, 5, 12, ",NoAI:0b,PersistenceRequired:1b");
            c("fill " + b(4, 0, 4) + " " + b(20, 0, 20) + " cauldron");
            player(0, 11, 0, 0, "survival");
            c("item replace entity @s weapon.mainhand with iron_pickaxe");
            c("item replace entity @s hotbar.1 with bucket");
            follow = "gen_leviathan";
            camera(8, 10, 12, 0, 8, 0);
        }, i -> {
            Minecraft mc = Minecraft.getInstance();
            Entity whale = first(mc, "gen_leviathan"), petal = first(mc, "gen_floater");
            if (whale == null) return;
            mc.player.setXRot(80);
            if (i >= 40 && i <= 240 && i % 20 == 0) { mc.gameMode.attack(mc.player, whale); mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND); }
            if (i % 40 == 0) System.out.printf(java.util.Locale.ROOT, "BICHO dorso t=%d no dorso %b, longe do centro %.2f, bolsa %s%n", i, mc.player.getY() > whale.getY() + 3, mc.player.position().subtract(whale.position()).horizontalDistance(),
                    mc.player.getInventory().items.stream().filter(x -> !x.isEmpty()).toList());
            if (i == 300 && petal != null) { mc.player.getInventory().selected = 1; c(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", petal.getX() + 1, petal.getY(), petal.getZ())); }
            if (i == 320 && petal != null) mc.gameMode.interact(mc.player, petal, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (i == 419) {
                int n = 0;
                for (int x = 4; x <= 20; x++) for (int z = 4; z <= 20; z++) if (mc.level.getBlockState(net.minecraft.core.BlockPos.containing(ox + x, Y, oz + z)).is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) n++;
                System.out.println("BICHO dorso caldeiroes com agua " + n);
            }
        });
    }

    private void gen(GenKind k, double x, double y, double z, String more) { mob("gen_" + k.body(), x, y, z, "{Kind:\"" + k.id() + "\"" + more + "}"); }

    /** Palco com cara de mundo: chao dele quando ja existe, senao basalto; tanque quando o bicho nada. */
    private void ground(GenKind k, int r) {
        String w = body(k.world()) == null ? "moon" : k.world(), f = "moon_basalt";
        for (var b : net.minecraft.core.registries.BuiltInRegistries.BLOCK.keySet()) if (b.getNamespace().equals("spacecraft") && b.getPath().matches(w + "_(rock|sand|regolith|cracked_rock|ice)")) f = b.getPath();
        floor(f, r);
        if (k.medium().equals("water")) { c("fill " + b(-r, 0, -r) + " " + b(r, 9, r) + " glass hollow"); c("fill " + b(-r + 1, 0, -r + 1) + " " + b(r - 1, 8, r - 1) + " water"); }
    }

    /** g.especie.especie...: as especies lado a lado, vivendo sossegadas. */
    private Take parade(String n) {
        List<GenKind> l = new ArrayList<>();
        for (String i : n.substring(2).split("\\.")) l.add(java.util.Objects.requireNonNull(GenKinds.get(i), i));
        String w = Universe.body(l.get(0).world()) == null ? "moon" : l.get(0).world();
        double total = l.stream().mapToDouble(k -> k.width() + 1.6).sum(), tall = l.stream().mapToDouble(GenKind::height).max().orElse(1);
        return new Take(n, w, 0.25, 40, l.size() > 4 ? 12 : 160, () -> {
            boolean wet = l.get(0).medium().equals("water");
            ground(l.get(0), wet ? 14 : 30);
            player(0, wet ? 10 : 0, wet ? 20 : 26, 180, "creative");
            c("effect give @s night_vision 1000 0 true");
            double x = -total / 2, far = Math.max(total * 0.62, tall * 1.25) + 1.5;
            for (GenKind k : l) {
                gen(k, x + k.width() / 2 + 0.8, wet ? 3 : k.medium().equals("air") ? 1.2 : 0, 0, ",Rotation:[" + (20 + (int) (x * 7) % 25) + "f,0f],PersistenceRequired:1b");
                x += k.width() + 1.6;
            }
            camera(-far * 0.25, (wet ? 3 : 0) + tall * 0.6 + 0.8, wet ? Math.min(12, far) : far, 0, (wet ? 3 : 0) + tall * 0.42, 0);
        }, i -> {});
    }

    /** v.especie: um so, andando a vontade com a camera perto. */
    private Take alone(String n) {
        GenKind k = java.util.Objects.requireNonNull(GenKinds.get(n.substring(2)), n);
        return new Take(n, body(k.world()) == null ? "moon" : k.world(), 0.25, 24, 120, () -> {
            boolean wet = k.medium().equals("water");
            ground(k, wet ? 22 : 40);
            player(0, wet ? 12 : 0, 34, 180, "creative");
            c("effect give @s night_vision 1000 0 true");
            gen(k, 0, wet ? 3 : k.medium().equals("air") ? 2 : 0, 0, ",Rotation:[-60f,0f],PersistenceRequired:1b");
            camera(1, 2 + k.height(), 3 + k.width() * 2, 0, k.height() / 2, 0);
            follow = "gen_" + k.body();
        }, i -> {});
    }

    /** f.especie: o jogador no caminho dela, para ver aviso, golpe e descanso. */
    private Take fight(String n) {
        GenKind k = java.util.Objects.requireNonNull(GenKinds.get(n.substring(2)), n);
        return new Take(n, body(k.world()) == null ? "moon" : k.world(), 0.25, 20, 280, () -> {
            ground(k, 30);
            player(-5 - k.width(), 0, 0, -90, "survival");
            c("effect give @s resistance 1000 4 true");
            c("effect give @s night_vision 1000 0 true");
            if (k.medium().equals("water")) c("effect give @s water_breathing 1000 0 true");
            gen(k, 3, k.medium().equals("air") ? 3 : 0, 0, ",Tags:[\"m\"],PersistenceRequired:1b");
            camera(0, 2, 7 + k.width(), 0, 1, 0);
            follow = "gen_" + k.body();
        }, i -> { if (i == 40) c("damage @e[tag=m,limit=1] 1 minecraft:player_attack by @s"); });
    }

    private Take take(String n) {
        if (n.equals("real-canto")) return choir();
        if (n.equals("dorso")) return back();
        if (n.startsWith("real-")) return real(n);
        if (n.startsWith("g.")) return parade(n);
        if (n.startsWith("v.")) return alone(n);
        if (n.startsWith("f.")) return fight(n);
        return switch (n) {
            case "hopper" -> new Take(n, "moon", 0.25, 60, 240, () -> {
                floor("moon_regolith", 24);
                player(-20, 0, 0, -90, "creative");
                for (int i = 0; i < 4; i++) mob("dust_hopper", 1 + i * 1.3, 0, (i % 2) * 1.6 - 1, "{}");
                camera(3, 1.5, 7, 3, 1.1, 0);
            }, i -> { if (i == 30) { player(-3.5, 0, 0, -90, "survival"); } if (i == 120) follow = "dust_hopper"; });
            case "lure" -> new Take(n, "moon", 0.25, 20, 160, () -> {
                floor("moon_regolith", 24);
                player(-9, 0, 0, -90, "survival");
                c("item replace entity @s weapon.mainhand with " + M + "lunar_glass");
                for (int i = 0; i < 3; i++) mob("dust_hopper", 5 + i * 1.5, 0, i * 1.5 - 1.5, "{}");
                camera(-2, 2.5, 11, -2, 1, 0);
            }, i -> {});
            case "stalker" -> new Take(n, "moon", 0.25, 8, 440, () -> {
                floor("moon_basalt", 24);
                c("fill " + b(-24, 9, -7) + " " + b(24, 12, 7) + " " + M + "moon_basalt");
                c("fill " + b(-24, 0, -7) + " " + b(24, 8, -6) + " " + M + "moon_basalt");
                c("fill " + b(2, 7, -7) + " " + b(4, 8, 7) + " " + M + "moon_basalt");
                player(-2, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 4 true");
                mob("tube_stalker", 9, 8.05, 0, "{State:1b,NoGravity:1b}");
                camera(3, 2.2, 9, 5, 4.5, 0);
                c("effect give @s night_vision 1000 0 true");
            }, i -> { if (i == 10) walk(true, false); if (i == 50) walk(false, false); if (i == 90) follow = "tube_stalker"; });
            case "wisp" -> new Take(n, "moon", 0.75, 40, 200, () -> {
                floor("moon_frosted_regolith", 24);
                player(0, 0, 0, -90, "survival");
                mob("shade_wisp", 6, 0.6, 0, "{}");
                mob("shade_wisp", 7, 0.6, 3, "{}");
                camera(1, 2, 7, 1, 1, 0);
                c("effect give @s night_vision 1000 0 true");
            }, i -> { if (i == 130) c("setblock " + b(1, 0, 1) + " torch"); });
            case "strider" -> new Take(n, "mars", 0.25, 60, 260, () -> {
                floor("mars_sand", 40);
                player(-30, 0, 20, -90, "creative");
                for (int i = 0; i < 5; i++) mob("rust_strider", i * 3 - 8, 0, i % 2 * 4 - 2, "{}");
                camera(0, 2.2, 9, 0, 1.6, 0);
            }, i -> { if (i == 60) follow = "rust_strider"; });
            case "ride" -> new Take(n, "mars", 0.25, 30, 260, () -> {
                floor("mars_sand", 60);
                c("fill " + b(-50, 0, -3) + " " + b(-20, 9, 3) + " " + M + "mars_rock");
                player(-46, 10, 0, -90, "survival");
                mob("rust_strider", -45, 10, 0, "{Tame:1b,Saddle:1b,Tags:[\"m\"]}");
                camera(-20, 8, 18, -30, 8, 0);
                follow = "rust_strider";
            }, i -> { if (i == 5) c("ride @s mount @e[tag=m,limit=1]"); if (i == 15) walk(true, false); });
            case "ray" -> new Take(n, "mars", 0.25, 60, 220, () -> {
                floor("mars_sand", 40);
                player(0, 0, 0, 0, "creative");
                for (int i = 0; i < 3; i++) mob("canyon_ray", i * 2, 12 + i, -3, "{}");
                camera(0, 13, 0, 0, 13, -10);
                follow = "canyon_ray";
            }, i -> {});
            case "raynight" -> new Take(n, "mars", 0.75, 200, 160, () -> {
                floor("mars_sand", 30);
                c("fill " + b(-20, 0, -14) + " " + b(20, 30, -12) + " " + M + "mars_layered_rock");
                player(0, 0, 25, 0, "creative");
                c("effect give @s night_vision 1000 0 true");
                for (int i = 0; i < 3; i++) mob("canyon_ray", i * 3 - 3, 12, 0, "{}");
                camera(0, 12, 6, 0, 13, -10);
            }, i -> {});
            case "maw" -> new Take(n, "mars", 0.75, 30, 330, () -> {
                floor("mars_sand", 40);
                player(-22, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 4 true");
                c("effect give @s night_vision 1000 0 true");
                mob("dune_maw", -2, 0, -14, "{PersistenceRequired:1b}");
                camera(6, 2.6, 8, 0, 0.5, -1);
            }, i -> { if (i == 85) follow = "dune_maw"; if (i == 1) walk(true, false); if (i == 170) walk(false, false); });
            case "crab" -> new Take(n, "venus", 0.25, 60, 300, () -> {
                floor("venus_cracked_rock", 30);
                player(-3, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 4 true");
                for (int i = 0; i < 3; i++) mob("ember_crab", 2 + i * 2.5, 0, i % 2 * 3 - 1, i == 0 ? "{Tags:[\"m\"]}" : "{}");
                camera(1, 1.6, 7, 2, 0.5, 0);
                c("give @s spacecraft:sulfur 4");
            }, i -> { if (i == 40) follow = "ember_crab"; if (i == 100) c("damage @e[tag=m,limit=1] 3 minecraft:player_attack by @s"); });
            case "golem" -> new Take(n, "venus", 0.25, 30, 300, () -> {
                floor("venus_tessera_rock", 30);
                player(-6, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 3 true");
                c("effect give @s regeneration 1000 4 true");
                mob("pressure_golem", 4, 0, 0, "{}");
                camera(-1, 2.2, 9, -1, 1, 0);
            }, i -> { if (i == 170) follow = "pressure_golem"; if (i == 200) c("setblock " + b(3, 0, 3) + " packed_ice"); });
            case "whale" -> new Take(n, "venus", 0.25, 40, 300, () -> {
                c("fill " + b(-40, 60, -40) + " " + b(40, 60, 40) + " barrier");
                player(0, 61, 0, -90, "creative");
                mob("cloud_whale", 0, 66, 0, "{Tags:[\"m\"]}");
                camera(-14, 72, 24, 0, 68, 0);
                follow = "cloud_whale";
            }, i -> { if (i == 5) c("execute at @e[tag=m,limit=1] run tp @s ~ ~4.6 ~"); });
            case "lark" -> new Take(n, "moon", 0.25, 60, 300, () -> {
                floor("moon_regolith", 30);
                player(-14, 0, 0, -90, "creative");
                for (int i = 0; i < 6; i++) mob("glass_lark", i * 1.5 - 4, 0, i % 3 - 1, i == 0 ? "{Tags:[\"m\"]}" : "{}");
                camera(0, 1.6, 7, 0, 0.6, 0);
            }, i -> { if (i == 60) c("damage @e[tag=m,limit=1] 1 minecraft:player_attack by @s"); if (i == 100) follow = "glass_lark"; if (i == 150) Minecraft.getInstance().getSingleplayerServer().execute(() -> {
                var p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                dev.spacecraft.creature.Omens.announce(p.serverLevel(), dev.spacecraft.creature.Omens.Kind.METEORS, p.position(), 200, 1200, 200);
            }); });
            case "grazer" -> new Take(n, "moon", 0.25, 60, 300, () -> {
                floor("moon_regolith", 30);
                player(-12, 0, 0, -90, "creative");
                for (int i = 0; i < 2; i++) mob("crater_grazer", i * 4, 0, i * 3 - 1, i == 0 ? "{Tags:[\"m\"]}" : "{}");
                camera(1, 1.8, 7, 1, 0.5, 0);
                follow = "crater_grazer";
            }, i -> { if (i == 110) c("damage @e[tag=m,limit=1] 2 minecraft:player_attack by @s"); });
            case "mole" -> new Take(n, "moon", 0.25, 30, 300, () -> {
                floor("moon_regolith", 30);
                player(-12, 0, 0, -90, "creative");
                for (int i = 0; i < 3; i++) mob("regolith_mole", i * 2.5 - 2, 0, i % 2 * 2 - 1, i == 0 ? "{Tags:[\"m\"]}" : "{}");
                camera(0, 1.3, 5, 0, 0.3, 0);
            }, i -> { if (i == 50) follow = "regolith_mole"; });
            case "mimic" -> new Take(n, "moon", 0.25, 30, 300, () -> {
                floor("moon_regolith", 30);
                player(-12, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 3 true");
                c("effect give @s regeneration 1000 4 true");
                mob("tide_mimic", 0, 0, 0, "{}");
                camera(-2, 2.2, 9, -1, 1.2, 0);
            }, i -> { if (i == 20) walk(true, false); if (i == 62) walk(false, false); if (i == 120) follow = "tide_mimic"; });
            case "moth" -> new Take(n, "moon", 0.75, 60, 300, () -> {
                floor("moon_highland_regolith", 30);
                player(-8, 0, 0, -90, "creative");
                c("effect give @s night_vision 1000 0 true");
                for (int i = 0; i < 8; i++) mob("earthshine_moth", i % 4 * 1.6 - 2, 0, i / 4 * 1.8 - 1, "{}");
                camera(0.5, 2.4, 5, 0.5, 0.2, 0);
            }, i -> { if (i == 130) c("setblock " + b(1, 0, 1) + " lantern"); });
            case "vault" -> new Take(n, "moon", 0.25, 30, 300, () -> {
                floor("moon_basalt", 24);
                c("fill " + b(-24, 5, -9) + " " + b(24, 8, 9) + " " + M + "moon_basalt");
                c("fill " + b(-24, 0, -9) + " " + b(24, 5, -8) + " " + M + "moon_basalt");
                player(-14, 0, 0, -90, "creative");
                c("effect give @s night_vision 1000 0 true");
                for (int i = 0; i < 2; i++) mob("vault_crawler", i * 5 - 2, 4.55, i * 2 - 2, "{State:1b,NoGravity:1b}");
                camera(1, 1.4, 6, 0, 4.4, 0);
            }, i -> { if (i == 60) follow = "vault_crawler"; if (i == 200) mob("tube_stalker", 9, 4.05, 0, "{State:1b,NoGravity:1b}"); });
            case "scarab" -> new Take(n, "moon", 0.25, 60, 300, () -> {
                floor("moon_frosted_regolith", 30);
                player(-6, 0, 5, -90, "survival");
                c("effect give @s resistance 1000 4 true");
                c("effect give @s night_vision 1000 0 true");
                c("fill " + b(12, -1, -3) + " " + b(16, -1, 1) + " packed_ice");
                for (int i = 0; i < 3; i++) mob("ice_scarab", i * 2.5 - 3, 0, i % 2 * 2 - 1, "{Ball:0.4f,State:1b}");
                camera(0, 1.4, 5, 0, 0.4, 0);
            }, i -> { if (i == 40) follow = "ice_scarab"; if (i == 200) Minecraft.getInstance().getSingleplayerServer().execute(() -> {
                var p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                for (var s : p.serverLevel().getEntitiesOfClass(dev.spacecraft.creature.entity.IceScarab.class, p.getBoundingBox().inflate(40))) if (s.ballSize() > 0.2F) { s.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND); System.out.println("BICHO roubo " + p.getInventory().getItem(0)); break; }
            }); });
            case "sail" -> new Take(n, "mars", 0.25, 60, 300, () -> {
                floor("mars_sand", 45);
                player(-20, 0, 0, -90, "creative");
                for (int i = 0; i < 14; i++) mob("sail_crab", i % 5 * 1.7 - 4, 0, i / 5 * 2 - 2, "{}");
                camera(0, 1.8, 7, 0, 0.4, 0);
                follow = "sail_crab";
            }, i -> { if (i == 200) omen(dev.spacecraft.creature.Omens.Kind.STORM, 2400); });
            case "fox" -> new Take(n, "mars", 0.25, 40, 320, () -> {
                floor("mars_sand", 40);
                player(-9, 0, 0, -90, "survival");
                mob("dust_fox", 1, 0, 0, "{}");
                mob("dust_fox", 4, 0, 2, "{}");
                camera(1, 1.6, 6, 1, 0.5, 0);
                follow = "dust_fox";
            }, i -> { if (i == 150) c("give @s bread 3"); });
            case "goat" -> new Take(n, "mars", 0.25, 40, 320, () -> {
                floor("mars_layered_rock", 40);
                c("fill " + b(6, 0, -14) + " " + b(9, 11, 14) + " " + M + "mars_layered_rock");
                c("fill " + b(9, 11, -14) + " " + b(16, 16, 14) + " " + M + "mars_layered_rock");
                player(-14, 0, 0, -90, "creative");
                for (int i = 0; i < 4; i++) mob("cliff_goat", 1 + i * 0.6, 0, i * 2.4 - 4, i == 3 ? "{Kid:1b}" : "{}");
                camera(0, 2, 8, 3, 1, 0);
                follow = "cliff_goat";
            }, i -> { if (i == 210) { c("gamemode survival"); c("effect give @s resistance 1000 3 true"); c("execute at @e[type=spacecraft:cliff_goat,limit=1,sort=random] run tp @s ~-2 ~ ~"); } });
            case "shrimp" -> new Take(n, "mars", 0.25, 60, 260, () -> {
                floor("mars_dry_ice", 30);
                player(-6, 0, 0, -90, "survival");
                for (int i = 0; i < 12; i++) mob("frost_shrimp", i % 4 * 0.9 - 1, 0, i / 4 * 0.9 - 1, "{}");
                camera(0, 1.3, 4, 0, 0.2, 0);
            }, i -> { if (i == 60) follow = "frost_shrimp"; if (i == 120) walk(true, false); if (i == 150) walk(false, false); });
            case "tusker" -> new Take(n, "mars", 0.25, 40, 330, () -> {
                floor("mars_basalt", 45);
                c("fill " + b(-26, 0, -8) + " " + b(-24, 6, 8) + " " + M + "mars_basalt");
                player(-14, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 4 true");
                mob("olympus_tusker", 2, 0, 0, "{Tags:[\"m\"]}");
                camera(-3, 3, 13, -3, 1.6, 0);
            }, i -> { if (i == 70) c("damage @e[tag=m,limit=1] 2 minecraft:player_attack by @s"); if (i == 150) follow = "olympus_tusker"; });
            case "ghost" -> new Take(n, "mars", 0.02, 60, 260, () -> {
                floor("mars_clay", 30);
                player(-6, 0, 0, -90, "creative");
                for (int i = 0; i < 7; i++) mob("lake_ghost", i % 3 * 1.6 - 1, 1.4 + i % 4 * 0.5, i / 3 * 1.8 - 1, "{}");
                camera(0, 2, 6, 0, 2, 0);
            }, i -> { if (i == 90) follow = "lake_ghost"; if (i == 190) { c("gamemode survival"); walk(true, true); } if (i == 215) walk(false, false); });
            case "viper" -> new Take(n, "mars", 0.25, 40, 300, () -> {
                floor("mars_clay", 30);
                player(-9, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 3 true");
                mob("opal_viper", 1, 0, 0, "{}");
                camera(-1, 1.6, 5, -0.5, 0.4, 0);
            }, i -> { if (i == 20) walk(true, false); if (i == 50) walk(false, false); if (i == 70) follow = "opal_viper"; if (i == 230) Minecraft.getInstance().options.keyJump.setDown(true); if (i == 250) Minecraft.getInstance().options.keyJump.setDown(false); });
            case "crow" -> new Take(n, "mars", 0.25, 20, 320, () -> {
                floor("mars_sand", 30);
                player(0, 0, 0, -90, "survival");
                c("effect give @s resistance 1000 3 true");
                omen(dev.spacecraft.creature.Omens.Kind.STORM, 0);
                for (int i = 0; i < 4; i++) mob("storm_crow", i * 3 - 4, 6, i % 2 * 4 - 2, "{}");
                c("setblock " + b(4, 0, 2) + " lantern");
                camera(0, 3, 11, 0, 4, 0);
            }, i -> { if (i == 120) follow = "storm_crow"; });
            // conta o que nasce sozinho em um minuto
            case "spawnmoon", "spawnmars", "spawnmarsnight" -> new Take(n, n.contains("mars") ? "mars" : "moon", n.endsWith("night") ? 0.75 : 0.25, 60, 1100, () -> {
                c("gamemode creative");
                c("gamerule doMobSpawning true");
                double h = dev.spacecraft.core.Surface.of(body(n.contains("mars") ? "mars" : "moon")).height(0, 0) + 1;
                c("tp @s " + at(0, h - Y, 0));
                cam = null;
            }, i -> {});
            // solta o que promete: mata dez de cada e conta; doma com sal
            case "drops" -> new Take(n, "mars", 0.75, 20, 120, () -> {
                floor("mars_sand", 20);
                player(0, 0, 0, -90, "creative");
                cam = null;
            }, i -> {
                String[] all = {"dust_hopper", "tube_stalker", "shade_wisp", "rust_strider", "canyon_ray", "dune_maw"};
                if (i < 60 && i % 10 == 0) for (int k = 0; k < 10; k++) c("loot spawn " + at(i / 10 * 2 - 6, 1, 5) + " loot " + M + "entities/" + all[i / 10]);
                if (i == 70) Minecraft.getInstance().getSingleplayerServer().execute(() -> {
                    var p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    java.util.Map<String, Integer> sum = new java.util.TreeMap<>();
                    for (var it : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(60)))
                        sum.merge(it.getItem().getItem().toString(), it.getItem().getCount(), Integer::sum);
                    System.out.println("BICHO drops " + sum);
                    var m = dev.spacecraft.creature.ModCreatures.RUST_STRIDER.get().create(p.serverLevel());
                    m.setPos(p.position().add(2, 0, 0));
                    p.serverLevel().addFreshEntity(m);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(SpaceCraft.id("sodium_salt")), 64));
                    int tries = 0;
                    while (!m.isTame() && tries < 60) { m.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND); tries++; }
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE));
                    m.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                    m.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                    System.out.println("BICHO doma tentativas=" + tries + " domado=" + m.isTame() + " selado=" + m.isSaddled() + " montado=" + (p.getVehicle() == m));
                });
            });
            default -> throw new IllegalArgumentException(n);
        };
    }

    private static void omen(dev.spacecraft.creature.Omens.Kind k, int in) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> { var p = s.getPlayerList().getPlayers().get(0); dev.spacecraft.creature.Omens.announce(p.serverLevel(), k, p.position(), 300, in, 4000); });
    }

    /** Mundo pelo id; "sorteado3" e o terceiro mundo com chao dos sistemas gerados mais perto da Terra. */
    private static Body body(String id) {
        if (!id.startsWith("sorteado")) return Universe.body(id);
        int left = Integer.parseInt(id.substring(8));
        for (var s : dev.spacecraft.core.Generated.near(new double[] {0, 0, 0}, 3, 30)) for (var p : s.planets()) if (p.surface() != null && --left == 0) {
            var server = Minecraft.getInstance().getSingleplayerServer();
            server.submit(() -> dev.spacecraft.world.Home.open(server, s.id())).join();
            return Universe.body(p.id());
        }
        throw new IllegalArgumentException(id);
    }

    @Override
    public boolean tick(int tick, Minecraft mc) {
        if (now == null) {
            now = takes.poll();
            if (now == null) return true;
            t = -now.warm - (now.name.startsWith("real") ? 110 : 240);
            Body w = body(now.world);
            ox = w.originX(); oz = w.originZ();
            Y = now.name.startsWith("real") ? 200 : (int) dev.spacecraft.core.Surface.of(w).height(0, 0) + 5;
            follow = null; cam = null; shots = 0;
            stand = null;
            walk(false, false);
            c("gamerule doImmediateRespawn true");
            c("gamerule doMobSpawning false");
            c("gamerule commandModificationBlockLimit 2000000");
            c("gamerule sendCommandFeedback false");
            c("gamemode spectator");
            c("effect clear @s");
            c("clear @s");
            c("execute in spacecraft:cosmos run tp @s " + at(0, 5, 0));
            c("time set " + (long) (w.dayTicks() * now.hour));
            c("gamerule doDaylightCycle false");
        }
        // o palco nao tem ar: abrigo o tempo todo, e quem morreu numa cena volta para a seguinte
        if (mc.player.isDeadOrDying()) mc.player.respawn();
        var air = mc.getSingleplayerServer();
        air.execute(() -> air.getPlayerList().getPlayers().forEach(dev.spacecraft.life.env.Air::addShelter));
        t++;
        if (t == -now.warm - 60 && !now.name.startsWith("real")) {
            c("kill @e[type=!player]");
            c("fill " + b(-60, -5, -60) + " " + b(60, 34, 60) + " air");
        }
        if (t == -now.warm - 55 && !now.name.startsWith("real")) c("kill @e[type=!player]");
        if (t == -now.warm - 50) now.build.run();
        if (t == -now.warm) stage(mc);
        if (stand != null) {
            ArmorStand s = stand;
            Entity f = follow == null ? null : first(mc, follow);
            if (f != null) {
                Vec3 to = f.position().add(0, f.getBbHeight() * 0.5, 0);
                look = look.lerp(to, 0.3);
                double far = f instanceof dev.spacecraft.creature.entity.GenCreature g0 ? 1.2 + Math.max(f.getBbWidth(), f.getBbHeight() * 0.8) * (g0.kind() != null && g0.kind().body().matches("serpent|long_fish|leviathan") ? 3.6 : 1.7) : 3.5 + f.getBbWidth() * 2 + (f instanceof dev.spacecraft.creature.entity.CloudWhale ? 6 : 0);
                Vec3 want = to.add(far * 0.35, far * 0.22 + 0.2, far);
                if (f instanceof dev.spacecraft.creature.entity.GenCreature g) {
                    // tres quartos de frente: e pela cara que se julga um bicho
                    double a = Math.toRadians(g.yBodyRot + 130);
                    want = to.add(Math.cos(a) * far, far * 0.22 + 0.2, Math.sin(a) * far);
                }
                var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(to, want, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, f));
                cam = cam.lerp(to.lerp(hit.getLocation(), 0.92), 0.2);
            }
            Vec3 d = look.subtract(cam);
            s.xo = s.xOld = s.getX(); s.yo = s.yOld = s.getY(); s.zo = s.zOld = s.getZ();
            s.yRotO = s.getYRot(); s.xRotO = s.getXRot();
            s.setPos(cam.x, cam.y - s.getEyeHeight(), cam.z);
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
            s.setYRot(s.yRotO + net.minecraft.util.Mth.wrapDegrees(yaw - s.yRotO));
            s.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
            s.yHeadRotO = s.yHeadRot; s.yHeadRot = s.getYRot();
        }
        if (t >= 0) {
            now.act.accept(t);
            if (cam != null && (!now.name.equals("real-canto") || t % 6 == 0) && ++shots <= 330) Scene.shot(String.format("%s_%04d", now.name, t));
            if (t % 5 == 0) log(mc);
            if (t >= now.film || now.name.startsWith("real") && shots >= 300) now = null;
        }
        return false;
    }

    private static Entity first(Minecraft mc, String type) {
        Entity best = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath().equals(type) && (best == null || e.getId() < best.getId())) best = e;
        return best;
    }

    /** A camera e um suporte invisivel so do cliente, para o jogador poder aparecer e servir de isca. */
    private void stage(Minecraft mc) {
        if (cam == null) return;
        ArmorStand s = new ArmorStand(mc.level, cam.x, cam.y - 1.7, cam.z);
        s.setInvisible(true);
        stand = s;
    }

    /** So durante o desenho: se o suporte ficasse de camera no tick, o jogador nao andaria. */
    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Eye {
        @SubscribeEvent static void pre(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) { if (stand != null) Minecraft.getInstance().cameraEntity = stand; }
        @SubscribeEvent static void post(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) { if (stand != null) Minecraft.getInstance().cameraEntity = Minecraft.getInstance().player; }
    }

    private void log(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            List<String> l = new ArrayList<>();
            for (SpaceCreature e : p.serverLevel().getEntitiesOfClass(SpaceCreature.class, new AABB(p.blockPosition()).inflate(100, 200, 100)))
                l.add(String.format(java.util.Locale.ROOT, "%s#%d s%d (%.2f %.2f %.2f) hp%.0f%s", net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath(), e.getId() % 1000,
                        e.state(), e.getX() - ox, e.getY() - Y, e.getZ() - oz, e.getHealth(), e.isInWall() ? " NA_PEDRA" : ""));
            var all = p.serverLevel().getEntitiesOfClass(dev.spacecraft.creature.entity.CanyonRay.class, new AABB(p.blockPosition()).inflate(150, 200, 150));
            double near = 99;
            for (var a : all) for (var o : all) if (a != o) near = Math.min(near, a.distanceTo(o));
            if (all.size() > 1) System.out.printf(java.util.Locale.ROOT, "BICHO arraias=%d mais_perto=%.2f%n", all.size(), near);
            System.out.printf(java.util.Locale.ROOT, "BICHO %s t=%d jogador(%.2f %.2f %.2f) hp%.1f gelo%d ritmo%.0f ruido%.0f | %s%n", now == null ? "-" : now.name, t,
                    p.getX() - ox, p.getY() - Y, p.getZ() - oz, p.getHealth(), p.getTicksFrozen(), Steps.of(p).rhythm, Steps.of(p).noise, String.join(" ; ", l));
        });
    }
}
