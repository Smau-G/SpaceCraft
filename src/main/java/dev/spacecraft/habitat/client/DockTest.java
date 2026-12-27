package dev.spacecraft.habitat.client;

import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Docking;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.Habitats;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.part.SupportBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** -Pcena=hab:acoplar  duas naves sobem da Lua, uma encosta na outra, a pessoa atravessa, as duas viajam juntas e se soltam. */
final class DockTest implements Scene {
    private final BlockPos[] at = new BlockPos[2];
    private int stage, from;

    private static MinecraftServer server() { return Minecraft.getInstance().getSingleplayerServer(); }
    private static void both(BiConsumer<Habitats, List<Habitat>> f) {
        MinecraftServer s = server();
        s.execute(() -> { List<Habitat> l = new ArrayList<>(); Habitats.of(s).all().forEach(l::add); f.accept(Habitats.of(s), l); });
    }
    private static Habitat seen(int i) { return HabitatClient.SHIPS.values().stream().sorted(java.util.Comparator.comparingInt(h -> h.cell)).skip(i).findFirst().orElse(null); }
    private static void stand(int i, double x, double y, double z, float yaw, float pitch) {
        Habitat h = seen(i);
        HabitatScenes.cmd("execute in spacecraft:cosmos run tp @s %.2f %.2f %.2f %.1f %.1f", h.min.getX() + x, h.min.getY() + y, h.min.getZ() + z, yaw, pitch);
    }
    /** Usa a escotilha como a pessoa usaria. */
    private static void hatch(boolean sneak) {
        both((a, l) -> {
            ServerPlayer p = server().getPlayerList().getPlayers().get(0);
            Habitat h = l.stream().filter(x -> x.holds(p.position())).findFirst().orElseThrow();
            p.setShiftKeyDown(sneak);
            Docking.use(server().getLevel(h.dim), h.min.offset(h.hatches.get(0).at()), p);
            p.setShiftKeyDown(false);
        });
    }
    private static void tell(String what) {
        both((a, l) -> {
            ServerPlayer p = server().getPlayerList().getPlayers().get(0);
            long now = p.level().getGameTime(), day = p.level().getDayTime();
            var f = l.get(0).fix(now, day); var g = l.get(1).fix(now, day);
            System.out.printf("CENA: %s trechos=%s/%s distancia=%.2f escotilhas=%.3f presa=%s peso=%d+%d pessoa na nave %d%n", what, l.get(0).leg.kind(), l.get(1).leg.kind(), f.pos().distance(g.pos()),
                    Docking.where(l.get(0), f, l.get(0).hatches.get(0)).distance(Docking.where(l.get(1), g, l.get(1).hatches.get(0))), l.get(0).link != null || l.get(1).link != null, l.get(1).mass, l.get(1).towed, l.get(0).holds(p.position()) ? 0 : l.get(1).holds(p.position()) ? 1 : -1);
        });
    }
    private void next(int t) { stage++; from = t + 1; }

    @Override public boolean tick(int t, Minecraft mc) {
        int age = t - from;
        switch (stage) {
            case 0 -> {
                Body moon = Universe.SOL.body("moon");
                if (t == 3) {
                    HabitatScenes.cmd("gamemode creative");
                    HabitatScenes.cmd("time set 3000");
                    for (int k = 0; k < 2; k++) {
                        int x = (int) moon.originX() + 289 + 64 * k, z = (int) moon.originZ() + 15, y = 0;
                        for (int i = 0; i < DemoShip.W; i++) for (int j = 0; j < DemoShip.L; j++) y = Math.max(y, Surface.of(moon).height(x + i - moon.originX(), z + j - moon.originZ()) + 1);
                        at[k] = new BlockPos(x, y, z);
                    }
                    HabitatScenes.cmd("execute in spacecraft:cosmos run tp @s %d %d %d 0 20", at[0].getX() + 43, at[0].getY() + 20, at[0].getZ() - 12);
                }
                if (t == 140) HabitatScenes.onServer(l -> { for (BlockPos o : at) DemoShip.build(l, o); });
                if (t == 160) HabitatScenes.onServer(l -> { for (BlockPos o : at) DemoShip.fill(l, o); });
                if (t == 200) HabitatScenes.onServer(l -> { for (BlockPos o : at) { var h = Habitats.of(l.getServer()).refresh(l, o.offset(11, 1, 4), Direction.NORTH, null); System.out.println("CENA: nave " + (h == null ? "recusada" : h.hatches)); } });
                if (t == 205) HabitatScenes.onServer(l -> { for (BlockPos o : at) SupportBlock.battery(l, o.offset(11, 1, 46)).receiveEnergy(10_000_000, false); });
                if (t == 206) { int y = Math.max(at[0].getY(), at[1].getY()); HabitatScenes.cmd("tp @s %d %d %d 0 24", at[0].getX() + 43, y + 24, at[0].getZ() - 40); }
                if (t == 235) Scene.shot("dock_0_chao");
                if (t == 240) { both((a, l) -> { for (Habitat h : l) { System.out.println("CENA: decolar " + a.launch(server(), h, null)); a.skip(server(), h, 0.97); } }); next(t); }
            }
            case 1 -> {
                if (age > 20 && seen(0).leg.kind() == Leg.Kind.ASCENT && seen(1).leg.kind() == Leg.Kind.ASCENT) { both((a, l) -> { for (int i = 0; i < 2; i++) a.skip(server(), l.get(i), 0.985 - 0.004 * i); }); next(t); }
            }
            case 2 -> { if (seen(0).leg.kind() == Leg.Kind.ORBIT && seen(1).leg.kind() == Leg.Kind.ORBIT) { stand(0, 11.5, 2, 1.6, 180, 0); next(t); } }
            case 3 -> {
                if (age == 100) { tell("em orbita"); hatch(true); }
                if (age == 105) tell("pedido");
                Habitat g = seen(0).link != null ? seen(0) : seen(1);
                if (age > 110 && g.link != null) {
                    long gone = mc.level.getGameTime() - g.link.start();
                    for (int k : new int[] {40, 55, 65, 75, 85, 99}) if (gone == g.link.length() * k / 100) { Scene.shot("dock_1_janela_" + k); tell(k + "%"); }
                    if (gone == g.link.length() * 70 / 100 + 1) { HabitatScenes.cmd("gamemode spectator"); stand(0, -24, 14, 26, -140, 12); }
                    if (gone == g.link.length() * 80 / 100) { Scene.shot("dock_2_fora_80"); stand(0, 11.5, 2, 1.6, 180, 0); HabitatScenes.cmd("gamemode creative"); }
                    if (gone == g.link.length() + 10) { tell("acoplada"); HabitatScenes.cmd("gamemode spectator"); stand(0, -24, 14, 26, -140, 12); }
                    if (gone == g.link.length() + 40) { Scene.shot("dock_3_acoplada"); HabitatScenes.cmd("gamemode creative"); stand(0, 11.5, 2, 1.6, 180, 0); }
                    if (gone == g.link.length() + 60) hatch(false);
                    if (gone == g.link.length() + 110) { tell("atravessou"); Scene.shot("dock_4_outra_nave"); }
                    if (gone == g.link.length() + 115) both((a, l) -> { Habitat host = l.get(0).link == null ? l.get(0) : l.get(1); System.out.println("CENA: visitante tenta sair: " + a.launch(server(), host == l.get(0) ? l.get(1) : l.get(0), "mars")
                            + ", anfitria tenta pousar: " + a.land(server(), host) + ", anfitria viaja: " + a.launch(server(), host, "mars")); });
                    if (gone == g.link.length() + 125) both((a, l) -> { Habitat host = l.get(0).link == null ? l.get(0) : l.get(1); a.skip(server(), host, 0.5); });
                    if (gone == g.link.length() + 145) { tell("viajando"); Scene.shot("dock_5_viagem"); }
                    if (gone == g.link.length() + 150) both((a, l) -> { Habitat host = l.get(0).link == null ? l.get(0) : l.get(1); a.skip(server(), host, 0.999); });
                    if (gone == g.link.length() + 230) { tell("chegou"); hatch(true); }
                    if (gone == g.link.length() + 430) { Scene.shot("dock_6_soltando"); tell("soltando"); next(t); }
                }
            }
            case 4 -> { if (age == 300) { tell("solta"); return true; } }
        }
        return t > 6000;
    }
}
