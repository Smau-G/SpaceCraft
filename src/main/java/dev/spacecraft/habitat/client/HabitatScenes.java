package dev.spacecraft.habitat.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.Leg;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** -Pcena=hab:prova  monta uma nave na Lua, decola, viaja ate Marte aos saltos e pousa, com fotos de cada trecho. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HabitatScenes {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) {
        Scenes.ALL.put("hab:prova", () -> new Proof("moon", "mars"));
        Scenes.ALL.put("hab:gigante", GiantTest::new);
        Scenes.ALL.put("hab:terra", EarthTest::new);
        Scenes.ALL.put("hab:tutoriais", Tutorials::new);
        Scenes.ALL.put("hab:acoplar", DockTest::new);
        Scenes.ALL.put("hab:filme", Voyage::new);
        Scenes.ALL.put("hab:marte-lua", () -> new Proof("mars", "moon"));
    }

    static void cmd(String f, Object... a) { Scene.command(String.format(java.util.Locale.ROOT, f, a)); }

    static void onServer(java.util.function.Consumer<net.minecraft.server.level.ServerLevel> f) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> f.accept(s.getPlayerList().getPlayers().get(0).serverLevel()));
    }

    static final class Proof implements Scene {
        private final Body from;
        private final String to;
        private int at, stage, x, y, z;

        Proof(String a, String b) { from = Universe.SOL.body(a); to = b; }

        private static Habitat ship() { return HabitatClient.SHIPS.values().stream().findFirst().orElse(null); }

        private void look(double dx, double dy, double dz, float yaw, float pitch) {
            Habitat h = ship();
            cmd("tp @s %.2f %.2f %.2f %.1f %.1f", h.min.getX() + dx, h.min.getY() + dy, h.min.getZ() + dz, yaw, pitch);
        }

        private void next(int t) { stage++; at = t; }

        @Override public boolean tick(int t, Minecraft mc) {
            int age = t - at;
            Habitat h = ship();
            if (h != null && age == 0) System.out.println("CENA: etapa " + stage + " " + h.leg.kind() + " min=" + h.min + " eu=" + mc.player.position());
            switch (stage) {
                case 0 -> {
                    if (t == 3) {
                        cmd("gamemode creative");
                        cmd("time set 3000");
                        x = (int) from.originX() - 11 + 300; z = (int) from.originZ() - 25 + 40;
                        y = 0;
                        for (int i = 0; i < DemoShip.W; i++) for (int j = 0; j < DemoShip.L; j++) y = Math.max(y, Surface.of(from).height(x + i - from.originX(), z + j - from.originZ()) + 1);
                        cmd("execute in spacecraft:cosmos run tp @s %d %d %d 0 20", x + 11, y + 18, z - 12);
                    }
                    if (t == 120) { var o = new net.minecraft.core.BlockPos(x, y, z); onServer(l -> DemoShip.build(l, o)); }
                    if (t == 140) { var o = new net.minecraft.core.BlockPos(x, y, z); onServer(l -> DemoShip.fill(l, o)); }
                    if (t == 160) cmd("tp @s %d %d %d -45 22", x - 16, y + 14, z - 14);
                    if (t == 185) Scene.shot("hab_0_fora");
                    if (t == 186) cmd("tp @s %d %d %d -140 14", x - 14, y + 11, z + 66);
                    if (t == 192) Scene.shot("hab_0_tras");
                    if (t == 194) { cmd("tp @s %d %d %d -70 12", x - 9, y + 3, z + 19); var o = new net.minecraft.core.BlockPos(x + 2, y + 1, z + 24); onServer(l -> dev.spacecraft.habitat.part.RampBlock.set(l, o, true)); }
                    if (t == 215) Scene.shot("hab_0_rampa_meio");
                    if (t == 260) Scene.shot("hab_0_rampa");
                    if (t == 262) cmd("tp @s %d %d %d 180 0", x + 11, y + 1, z + 6);
                    if (t == 280) mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(new Vec3(x + 11.5, y + 2, z + 4.9), net.minecraft.core.Direction.SOUTH, new net.minecraft.core.BlockPos(x + 11, y + 1, z + 4), false));
                    if (t == 310 && h == null) { throw new IllegalStateException("casco recusado"); }
                    if (t == 300) Scene.shot("hab_1_tela");
                    if (t == 301 && mc.screen instanceof HelmScreen hs) hs.choose("mars");
                    if (t == 312) Scene.shot("hab_1_tela_marte");
                    if (t == 313) mc.setScreen(null);
                    if (t == 305) { var o = new net.minecraft.core.BlockPos(x, y, z); onServer(l -> { var b = dev.spacecraft.habitat.part.SupportBlock.battery(l, o.offset(11, 1, 46)); b.receiveEnergy(10_000_000, false); }); }
                    if (t == 340) { var o = new net.minecraft.core.BlockPos(x, y, z); onServer(l -> DemoShip.cow(l, o)); }
                    if (t == 314) { look(9.5, 1, 40, -160, 6); }
                    if (t == 335) Scene.shot("hab_1_dentro");
                    if (t == 336) look(11.5, 1, 40, 0, 8);
                    if (t == 360) Scene.shot("hab_1_tanques");
                    if (t == 361) report(mc);
                    if (t == 370) { cmd("habitat launch"); next(t + 1); }
                }
                case 1 -> {
                    if (age == 150) Scene.shot("hab_2_ignicao");
                    if (h.leg.kind() == Leg.Kind.ASCENT) next(t + 1);
                }
                case 2 -> {
                    for (int k : new int[] {0, 1, 2, 4, 8, 16, 40}) if (age == k) Scene.shot("hab_3_troca_" + k);
                    if (age == 45) report(mc);
                    if (age == 60) cmd("habitat skip 0.32");
                    if (age == 75) Scene.shot("hab_4_subida");
                    if (age == 80) cmd("habitat skip 0.6");
                    if (age == 95) Scene.shot("hab_5_subida");
                    if (age == 100) cmd("habitat skip 0.99");
                    if (h.leg.kind() == Leg.Kind.ORBIT) next(t + 1);
                }
                case 3 -> {
                    if (age == 5) look(11.5, 1, 7, 180, 4);
                    if (age == 25) Scene.shot("hab_6_orbita");
                    if (age == 27) { cmd("gamemode spectator"); look(-22, 22, 70, -145, 24); }
                    if (age == 200) Scene.shot("hab_6_orbita_fora");
                    if (age == 202) look(-24, 14, -18, -45, 14);
                    if (age == 212) Scene.shot("hab_6_orbita_frente");
                    if (age == 214) { look(11.5, 1, 7, 180, 4); cmd("gamemode creative"); }
                    if (age == 225) cmd("habitat launch " + to);
                    if (h.leg.kind() == Leg.Kind.CRUISE) next(t + 1);
                }
                case 4 -> {
                    double[] at = {0.08, 0.2, 0.49, 0.505, 0.52, 0.8, 0.9, 0.94};
                    int k = age / 25;
                    if (age % 25 == 1 && k < at.length) cmd("habitat skip " + at[k]);
                    if (age % 25 == 20 && k < at.length) Scene.shot("hab_7_viagem_" + (int) (at[k] * 1000));
                    if (age == 205) cmd("habitat skip 0.998");
                    if (h.leg.kind() == Leg.Kind.ORBIT) next(t + 1);
                }
                case 5 -> {
                    if (age == 20) Scene.shot("hab_8_orbita_" + to);
                    if (age == 25) cmd("habitat land");
                    if (h.leg.kind() == Leg.Kind.DESCENT) next(t + 1);
                }
                case 6 -> {
                    double[] at = {0.3, 0.5, 0.65, 0.78, 0.86};
                    int k = age / 30;
                    if (age % 30 == 1 && k < at.length) cmd("habitat skip " + at[k]);
                    if (age % 30 == 25 && k < at.length) Scene.shot("hab_9_descida_" + (int) (at[k] * 100));
                    if (h.leg.kind() == Leg.Kind.LANDED) next(t + 1);
                }
                case 7 -> {
                    for (int k : new int[] {0, 1, 2, 4, 8, 16, 40, 100}) if (age == k) Scene.shot("hab_a_pouso_" + k);
                    if (age == 110) report(mc);
                    if (age == 115) look(-16, 14, -14, -45, 22);
                    if (age == 150) { Scene.shot("hab_b_fora"); return true; }
                }
            }
            return t > 9000;
        }

        /** Confere no servidor o que veio junto. */
        private static void report(Minecraft mc) {
            var s = mc.getSingleplayerServer();
            s.execute(() -> {
                var p = s.getPlayerList().getPlayers().get(0);
                for (Habitat h : dev.spacecraft.habitat.Habitats.of(s).all()) {
                    var l = s.getLevel(h.dim);
                    var chest = (net.minecraft.world.Container) l.getBlockEntity(h.min.offset(5, 1, 29));
                    var fire = (net.minecraft.world.Container) l.getBlockEntity(h.min.offset(5, 1, 32));
                    System.out.println("CENA: " + h.leg.kind() + " bau=" + (chest == null ? null : chest.getItem(0)) + " fornalha=" + (fire == null ? null : fire.getItem(0) + "/" + fire.getItem(2))
                            + " trigo=" + l.getBlockState(h.min.offset(15, 2, 30)) + " vacas=" + l.getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class, new net.minecraft.world.phys.AABB(h.min).inflate(70)).size()
                            + " itens soltos=" + l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.min).inflate(60)).size()
                            + " jogador dentro=" + h.holds(p.position()) + " " + p.position() + " peso=" + h.mass + " motores=" + h.lifters + "/" + h.pushers + " combustivel=" + (int) h.fuelLift + "/" + h.tankRoom + " o2=" + h.oxygen + " fe=" + h.energy + " ar=" + h.pressure + " plantas=" + h.plants + " tick=" + s.getAverageTickTimeNanos() / 1e6);
                }
            });
        }
    }
}
