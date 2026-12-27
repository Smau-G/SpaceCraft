package dev.spacecraft.habitat.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.Habitats;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.part.SupportBlock;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** -Pcena=hab:terra  decola da Terra (outra dimensao) com maquina do Create girando e trigo novo, fura o fundo com vidro e desce. */
final class EarthTest implements Scene {
    private static final BlockPos MOTOR = new BlockPos(17, 1, 24);
    private BlockPos o;
    private int stage, from;
    private boolean sent;

    private static MinecraftServer server() { return Minecraft.getInstance().getSingleplayerServer(); }
    private static void ship(BiConsumer<ServerLevel, Habitat> f) {
        MinecraftServer s = server();
        s.execute(() -> { Habitat h = Habitats.of(s).all().iterator().next(); f.accept(s.getLevel(h.dim), h); });
    }
    private static Block block(String id) { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)); }
    private static void stand(double x, double y, double z, float yaw, float pitch) {
        Habitat h = HabitatClient.SHIPS.values().iterator().next();
        HabitatScenes.cmd("tp @s %.2f %.2f %.2f %.1f %.1f", h.min.getX() + x, h.min.getY() + y, h.min.getZ() + z, yaw, pitch);
    }
    private static void tell(String what) {
        ship((l, h) -> {
            float spin = l.getBlockEntity(h.min.offset(MOTOR).south()) instanceof KineticBlockEntity k ? k.getSpeed() : -1;
            int age = l.getBlockState(h.min.offset(15, 2, 29)).getOptionalValue(CropBlock.AGE).orElse(-1);
            System.out.println("CENA: " + what + " " + h.leg.kind() + " " + h.dim.location() + " min=" + h.min + " eixo=" + spin + " rpm, trigo=" + age + ", ar=" + h.pressure + ", furo=" + h.leak + ", fracas=" + h.weak
                    + ", resistencia=" + h.strength + ", calor=" + h.heatLeak + ", energia=" + h.energy + ", dentro=" + h.holds(server().getPlayerList().getPlayers().get(0).position()));
        });
    }
    private void next(int t) { stage++; from = t + 1; sent = false; }

    @Override public boolean tick(int t, Minecraft mc) {
        int age = t - from;
        Leg.Kind k = HabitatClient.SHIPS.isEmpty() ? null : HabitatClient.SHIPS.values().iterator().next().leg.kind();
        switch (stage) {
            case 0 -> {
                if (t == 3) { HabitatScenes.cmd("gamemode creative"); HabitatScenes.cmd("time set 2000"); HabitatScenes.cmd("gamerule randomTickSpeed 60"); }
                if (t == 60) HabitatScenes.onServer(l -> {
                    var p = server().getPlayerList().getPlayers().get(0).blockPosition();
                    int y = 0;
                    for (int x = 0; x < DemoShip.W; x++) for (int z = 0; z < DemoShip.L; z++) y = Math.max(y, l.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() + x, p.getZ() + z));
                    o = new BlockPos(p.getX(), y, p.getZ());
                    DemoShip.build(l, o);
                });
                if (t == 80) HabitatScenes.onServer(l -> {
                    DemoShip.fill(l, o);
                    l.setBlockAndUpdate(o.offset(MOTOR), block("create:creative_motor").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.SOUTH));
                    l.setBlockAndUpdate(o.offset(MOTOR).south(), block("create:shaft").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z));
                    l.setBlockAndUpdate(o.offset(15, 2, 29), Blocks.WHEAT.defaultBlockState());
                    System.out.println("CENA: casco " + Habitats.of(l.getServer()).refresh(l, o.offset(11, 1, 4), Direction.NORTH, null));
                    SupportBlock.battery(l, o.offset(11, 1, 46)).receiveEnergy(10_000_000, false);
                });
                if (t == 100) { HabitatScenes.cmd("gamemode spectator"); stand(-26, 22, -14, -50, 24); }
                if (t == 140) Scene.shot("terra_0_chao");
                if (t == 142) { HabitatScenes.cmd("gamemode creative"); stand(11.5, 1, 7, 180, 2); tell("no chao"); }
                if (t == 160) { ship((l, h) -> { System.out.println("CENA: decolar " + Habitats.of(server()).launch(server(), h, null)); Habitats.of(server()).skip(server(), h, 0.97); }); next(t); }
            }
            case 1 -> {
                if (k == Leg.Kind.ASCENT && !sent) { sent = true; from = t; }
                if (sent) for (int a : new int[] {1, 4, 10, 40}) if (t - from == a) Scene.shot("terra_1_troca_" + a);
                if (sent && t - from == 45) { tell("subindo"); ship((l, h) -> Habitats.of(server()).skip(server(), h, 0.45)); }
                if (sent && t - from == 65) { Scene.shot("terra_2_subida"); ship((l, h) -> Habitats.of(server()).skip(server(), h, 0.99)); }
                if (k == Leg.Kind.ORBIT) next(t);
            }
            case 2 -> {
                if (age == 30) Scene.shot("terra_3_orbita");
                if (age == 35) { tell("em orbita"); ship((l, h) -> { for (int z = 19; z <= 21; z++) l.setBlockAndUpdate(h.min.offset(11, 0, z), Blocks.GLASS.defaultBlockState()); }); }
                if (age == 100) { tell("vidro no fundo"); ship((l, h) -> System.out.println("CENA: pousar " + Habitats.of(server()).land(server(), h))); }
                if (age == 110) ship((l, h) -> Habitats.of(server()).skip(server(), h, 0.4));
                if (k == Leg.Kind.DESCENT && age > 120) next(t);
            }
            case 3 -> {
                double[] at = {0.45, 0.52, 0.58, 0.64, 0.7, 0.76, 0.82};
                int i = age / 60;
                if (age % 60 == 1 && i < at.length) ship((l, h) -> { Habitats.of(server()).skip(server(), h, at[i]); System.out.printf("CENA: descida %.2f fogo=%.2f furo=%s ar=%.2f%n", at[i], h.fix(l.getGameTime(), l.getDayTime()).heat(), h.leak, h.pressure); });
                if (age % 60 == 40 && i < at.length) Scene.shot("terra_4_descida_" + (int) (at[i] * 100));
                if (age == 425) { tell("depois do fogo"); ship((l, h) -> Habitats.of(server()).skip(server(), h, 0.93)); }
                if (k == Leg.Kind.LANDED) next(t);
            }
            case 4 -> {
                for (int a : new int[] {1, 10, 60}) if (age == a) Scene.shot("terra_5_pouso_" + a);
                if (age == 70) { tell("pousada"); HabitatScenes.cmd("gamemode spectator"); stand(-26, 22, -14, -50, 24); }
                if (age == 200) { Scene.shot("terra_6_fora"); return true; }
            }
        }
        return t > 8000;
    }
}
