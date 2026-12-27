package dev.spacecraft.habitat.client;

import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.HabitatContent;
import dev.spacecraft.habitat.Habitats;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.part.EngineBlock;
import dev.spacecraft.habitat.part.SupportBlock;
import dev.spacecraft.life.LifeContent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** -Pcena=hab:gigante  um caixote enorme com andares, para medir quanto tempo cada passo prende o jogo. */
final class GiantTest implements Scene {
    private static final int W = 96, H = 40, L = 200, DECK = 8;
    private BlockPos o;
    private int stage, from;
    private long last, worst;

    private static MinecraftServer server() { return Minecraft.getInstance().getSingleplayerServer(); }
    private static Habitat first() { return HabitatClient.SHIPS.values().stream().findFirst().orElse(null); }
    private void next(int t) { stage++; from = t + 1; worst = 0; }

    private static BlockState at(BlockPos p, int x, int y, int z) {
        boolean side = x == 0 || x == W - 1 || z == 0 || z == L - 1;
        if (y == 0 && x > 8 && x < W - 9 && z % 6 < 3 && z > 8 && z < L - 9) return HabitatContent.ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.DOWN);
        if (z == L - 1 && y > 4 && y < 30 && x > 10 && x < W - 11) return HabitatContent.ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.SOUTH);
        if (side && y % DECK == 3 && (x + z) % 4 != 0) return LifeContent.WINDOW.get().defaultBlockState();
        if (side || y == 0) return HabitatContent.ARMOR.get().at(p);
        if (y == H - 1) return HabitatContent.ARMOR_WHITE.get().at(p);
        if (y % DECK == 0 && !(x > 40 && x < 50 && z > 90 && z < 100)) return HabitatContent.FLOOR.get().defaultBlockState();
        if (y % DECK == DECK - 1 && x % 12 == 6 && z % 12 == 6) return HabitatContent.LIGHTS.get().defaultBlockState();
        return Blocks.AIR.defaultBlockState();
    }

    @Override public boolean tick(int t, Minecraft mc) {
        int age = t - from;
        long now = System.nanoTime();
        if (last != 0) worst = Math.max(worst, (now - last) / 1_000_000);
        last = now;
        Leg.Kind k = first() == null ? null : first().leg.kind();
        switch (stage) {
            case 0 -> {
                Body moon = Universe.SOL.body("moon");
                if (t == 3) {
                    HabitatScenes.cmd("gamemode creative"); HabitatScenes.cmd("time set 3000");
                    int x = (int) moon.originX() + 289, z = (int) moon.originZ() + 15, y = 0;
                    for (int i = 0; i < W; i += 2) for (int j = 0; j < L; j += 2) y = Math.max(y, Surface.of(moon).height(x + i - moon.originX(), z + j - moon.originZ()) + 1);
                    o = new BlockPos(x, y, z);
                    HabitatScenes.cmd("execute in spacecraft:cosmos run tp @s %d %d %d 0 0", x + 45, y + 1, z + 5);
                }
                if (t == 100) HabitatScenes.onServer(l -> {
                    long a = System.nanoTime();
                    int n = 0;
                    BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                    for (int y = 0; y < H; y++) for (int z = 0; z < L; z++) for (int x = 0; x < W; x++) { p.setWithOffset(o, x, y, z); BlockState s = at(p, x, y, z); if (!s.isAir()) n++; if (l.getBlockState(p) != s) l.setBlock(p, s, 2 | 16); }
                    l.setBlockAndUpdate(o.offset(45, 1, 3), HabitatContent.HELM.get().defaultBlockState());
                    l.setBlockAndUpdate(o.offset(50, 1, 3), HabitatContent.SUPPORT.get().defaultBlockState());
                    var tank = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:fluid_tank")).defaultBlockState();
                    for (int y = 1; y <= 7; y++) for (int x = 0; x < 3; x++) for (int z = 0; z < 24; z++) l.setBlockAndUpdate(o.offset(56 + x, y, 10 + z), tank);
                    System.out.println("CENA: montada " + n + " blocos em " + (System.nanoTime() - a) / 1_000_000 + " ms");
                });
                if (t == 160) HabitatScenes.onServer(l -> {
                    for (int z = 0; z < 24; z += 3) {
                        IFluidHandler f = l.getCapability(Capabilities.FluidHandler.BLOCK, o.offset(56, 1, 10 + z), null);
                        f.fill(new FluidStack(z == 0 ? LifeContent.OXYGEN_FLUID.get() : LifeContent.ROCKET_FUEL.get(), 100_000_000), IFluidHandler.FluidAction.EXECUTE);
                    }
                    long a = System.nanoTime();
                    Habitat h = Habitats.of(l.getServer()).refresh(l, o.offset(45, 1, 3), Direction.NORTH, null);
                    System.out.println("CENA: vistoria " + (System.nanoTime() - a) / 1_000_000 + " ms, " + (h == null ? "recusada" : h.cells.cardinality() + " celulas, peso " + h.mass + ", motores " + h.lifters + "/" + h.pushers + ", combustivel " + (int) h.fuelLift));
                    if (h != null) SupportBlock.battery(l, o.offset(50, 1, 3)).receiveEnergy(10_000_000, false);
                });
                if (t == 200) { Scene.shot("gig_0_dentro"); server().execute(() -> { var h = Habitats.of(server()).all().iterator().next(); System.out.println("CENA: decolar " + Habitats.of(server()).launch(server(), h, null)); Habitats.of(server()).skip(server(), h, 0.95); }); next(t); }
            }
            case 1 -> { if (k == Leg.Kind.ASCENT) { System.out.println("CENA: maior parada na decolagem " + worst + " ms"); next(t); } }
            case 2 -> {
                if (age == 1 || age == 10 || age == 60) Scene.shot("gig_1_troca_" + age);
                if (age == 200) { System.out.println("CENA: maior parada depois da troca " + worst + " ms, tick medio " + server().getAverageTickTimeNanos() / 1e6); server().execute(() -> Habitats.of(server()).skip(server(), Habitats.of(server()).all().iterator().next(), 0.99)); }
                if (k == Leg.Kind.ORBIT) next(t);
            }
            case 3 -> {
                Habitat h = first();
                if (age == 5) { HabitatScenes.cmd("gamemode spectator"); HabitatScenes.cmd("tp @s %d %d %d -50 22", h.min.getX() - 70, h.min.getY() + 90, h.min.getZ() - 60); }
                if (age == 300) { Scene.shot("gig_2_fora"); System.out.println("CENA: em orbita, maior parada " + worst + " ms, tick medio " + server().getAverageTickTimeNanos() / 1e6); return true; }
            }
        }
        return t > 5000;
    }
}
