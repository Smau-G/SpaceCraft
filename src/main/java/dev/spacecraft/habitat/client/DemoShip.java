package dev.spacecraft.habitat.client;

import dev.spacecraft.habitat.HabitatContent;
import dev.spacecraft.habitat.part.ArmorBlock;
import dev.spacecraft.habitat.part.EngineBlock;
import dev.spacecraft.habitat.part.RampBlock;
import dev.spacecraft.habitat.part.SolarWingBlock;
import dev.spacecraft.life.LifeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Nave de exemplo das cenas de teste: proa para o norte, 23 de largura, 11 de altura e 50 de comprimento. */
final class DemoShip {
    static final int W = 23, H = 11, L = 50, MID = 11;

    private DemoShip() {}

    /** Meia largura do casco nesta altura e distancia da proa; negativa fora da nave. */
    private static int half(int y, int z) {
        if (z < 0 || z >= L) return -1;
        int w = z < 12 ? 3 + z / 2 : z < 34 ? 9 : 9 + (z - 34) / 7;
        w = Math.min(w, 11);
        if (y >= 0 && z >= 21 && z <= 27 && y <= 6) return y == 0 ? 8 : 9;
        return switch (y) {
            case 0 -> z < 3 ? -1 : w - 2;
            case 1 -> w - 1;
            case 2, 3, 4 -> w;
            case 5 -> w - 1;
            case 6 -> z < 2 ? -1 : w - 2;
            case 7 -> z < 6 ? -1 : w - 4;
            case 8 -> z >= 28 && z <= 42 ? 3 : -1;
            case 9 -> z >= 30 && z <= 41 ? 3 : -1;
            case 10 -> z >= 32 && z <= 40 ? 2 : -1;
            default -> -1;
        };
    }

    private static boolean in(int x, int y, int z) { return Math.abs(x) <= half(y, z); }

    private static boolean shell(int x, int y, int z) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) if (!in(x + i, y + j, z + k)) return true;
        return false;
    }

    static void build(ServerLevel l, BlockPos o) {
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-18, 0, -8), o.offset(W + 18, H + 8, L + 8))) if (!l.getBlockState(p).isAir()) l.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        for (int z = 0; z < L; z++) for (int y = 0; y < H; y++) for (int x = -MID; x <= MID; x++) {
            if (!in(x, y, z)) continue;
            BlockPos p = o.offset(x + MID, y, z);
            l.setBlock(p, shell(x, y, z) ? skin(p, x, y, z) : Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        // forro: parede clara, piso de chapa; so onde o casco de tras e chapa cega
        for (int z = 1; z < L - 1; z++) for (int y = 0; y < H; y++) for (int x = -MID; x <= MID; x++) {
            if (!in(x, y, z) || !shell(x, y, z)) continue;
            BlockPos p = o.offset(x + MID, y, z);
            var s = l.getBlockState(p).getBlock();
            if (y == 0 && Math.abs(x) <= half(0, z) - 1 && s == HabitatContent.ARMOR.get()) { if (z > 2 && z < 43) l.setBlock(p, HabitatContent.FLOOR.get().defaultBlockState(), 2 | 16); continue; }
        }
        for (int z = 5; z < L - 2; z++) for (int y = 1; y <= 5; y++) for (int s = -1; s <= 1; s += 2) {
            int x = half(y, z) - 1;
            while (x > 0 && shell(x, y, z)) x--;
            Block back = l.getBlockState(o.offset(s * (x + 1) + MID, y, z)).getBlock();
            if (z >= 22 && z <= 26 && s < 0 || back == LifeContent.WINDOW.get() || back == HabitatContent.RAMP.get()) continue;
            BlockPos p = o.offset(s * x + MID, y, z);
            l.setBlock(p, HabitatContent.PANEL.get().at(p), 2 | 16);
        }
        inside(l, o);
    }

    private static BlockState armor(BlockPos p, boolean white) { return (white ? HabitatContent.ARMOR_WHITE : HabitatContent.ARMOR).get().at(p); }

    private static BlockState skin(BlockPos p, int x, int y, int z) {
        boolean white = y >= 6 && (z >= 26 || z < 12 && y >= 6) || y >= 8;
        int side = Integer.signum(x), ax = Math.abs(x), h = half(y, z);
        // motores principais: duas baterias na popa, e de pouso embaixo
        if (z == L - 1) {
            if ((ax >= 3 && ax <= 8) && y >= 2 && y <= 5) return HabitatContent.ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.SOUTH);
            if (ax <= 11 && (y == 1 || y == 6)) return HabitatContent.HAZARD.get().defaultBlockState();
        }
        if (y == 0 && ax >= 3 && ax <= 5 && (z >= 7 && z <= 10 || z >= 38 && z <= 42)) return HabitatContent.ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.DOWN);
        if (x == 0 && y == 2 && z == 0) return HabitatContent.DOCK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        // janelas: ponte de comando na proa, vigias nos lados, torre em cima
        if (z <= 11 && y >= 3 && y <= 4 && (z == 0 ? ax <= 2 : ax == h || !in(x, y, z - 1) && ax < h)) return LifeContent.WINDOW.get().defaultBlockState();
        if (y == 7 && z >= 12 && z <= 20 && ax <= 3) return LifeContent.WINDOW.get().defaultBlockState();
        if (ax == h && y >= 3 && y <= 4 && (z >= 14 && z <= 19 || z >= 29 && z <= 33 || z >= 37 && z <= 41)) return LifeContent.WINDOW.get().defaultBlockState();
        if (y == 9 && (z == 30 && ax <= 2 || ax == 3 && z >= 31 && z <= 36)) return LifeContent.WINDOW.get().defaultBlockState();
        // rampa a bombordo
        if (x == -h && z >= 22 && z <= 26 && y >= 1 && y <= 4 && z != 22 && z != 26) return HabitatContent.RAMP.get().defaultBlockState().setValue(RampBlock.FACING, Direction.WEST);
        if (x == -h && z >= 22 && z <= 26 && y >= 1 && y <= 5) return HabitatContent.HAZARD.get().defaultBlockState();
        // cinta de tubos, luzes e faixas
        if (ax == h && y == 2) return z % 5 == 2 ? HabitatContent.LIGHTS.get().defaultBlockState() : HabitatContent.RIBS.get().defaultBlockState();
        if (ax == h && y == 5 && z % 6 == 1) return HabitatContent.LIGHTS.get().defaultBlockState();
        if (y == 6 && ax == h - 1 && (z >= 35 && z <= 37 || z >= 9 && z <= 10)) return HabitatContent.HAZARD.get().defaultBlockState();
        if (y == 7 && ax <= 1 && z >= 21 && z <= 27) return HabitatContent.RIBS.get().defaultBlockState();
        // quinas chanfradas
        var slope = (white ? HabitatContent.SLOPE_WHITE : HabitatContent.SLOPE).get().defaultBlockState();
        boolean up = !in(x, y + 1, z), down = !in(x, y - 1, z);
        if (up != down) {
            Direction in = null;
            if (side != 0 && !in(x + side, y, z)) in = side > 0 ? Direction.WEST : Direction.EAST;
            else if (!in(x, y, z - 1)) in = Direction.SOUTH;
            else if (!in(x, y, z + 1) && y >= 7) in = Direction.NORTH;
            if (in != null) return slope.setValue(StairBlock.FACING, in).setValue(StairBlock.HALF, up ? Half.BOTTOM : Half.TOP);
        }
        return armor(p, white);
    }

    private static void inside(ServerLevel l, BlockPos o) {
        BlockState lamp = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BLOCK).get(dev.spacecraft.SpaceCraft.id("led_lamp")).defaultBlockState();
        for (int z = 3; z <= 46; z += z < 9 ? 3 : 4) for (int x : z < 5 ? new int[] {-1, 1} : new int[] {-3, 0, 3}) {
            int y = 6;
            while (y > 1 && shell(x, y, z)) y--;
            if (y > 3) put(l, o, x, y, z, lamp);
        }
        put(l, o, 0, 1, 4, HabitatContent.HELM.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        // horta
        for (int z = 29; z <= 34; z++) for (int x = 4; x <= 6; x++) {
            put(l, o, x, 1, z, x == 5 && z % 3 == 0 ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
            if (!(x == 5 && z % 3 == 0)) put(l, o, x, 2, z, (z < 32 ? Blocks.WHEAT : Blocks.CARROTS).defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
        }
        for (int z = 28; z <= 35; z++) put(l, o, 3, 1, z, HabitatContent.SLAB_WHITE.get().defaultBlockState());
        for (int x = 3; x <= 6; x++) { put(l, o, x, 1, 28, HabitatContent.SLAB_WHITE.get().defaultBlockState()); put(l, o, x, 1, 35, HabitatContent.SLAB_WHITE.get().defaultBlockState()); }
        // oficina e dormitorio
        for (int z = 29; z <= 31; z++) put(l, o, -6, 1, z, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST));
        put(l, o, -6, 1, 32, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.EAST));
        put(l, o, -6, 1, 33, Blocks.CRAFTING_TABLE.defaultBlockState());
        for (int z : new int[] {38, 41}) {
            put(l, o, -5, 1, z, Blocks.BLUE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
            put(l, o, -6, 1, z, Blocks.BLUE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }
        put(l, o, 6, 1, 38, Blocks.BOOKSHELF.defaultBlockState());
        put(l, o, 6, 2, 38, Blocks.BOOKSHELF.defaultBlockState());
        put(l, o, 6, 1, 39, Blocks.POTTED_FERN.defaultBlockState());
        // tanques do Create: um de combustivel, um de oxigenio
        var tank = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_tank")).defaultBlockState();
        for (int y = 1; y <= 4; y++) for (int z = 0; z < 3; z++) for (int x = 0; x < 3; x++) { put(l, o, 2 + x, y, 43 + z, tank); if (x < 2 && z < 2) put(l, o, -4 + x, y, 43 + z, tank); }
        put(l, o, 0, 1, 46, HabitatContent.SUPPORT.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        // asas solares
        for (int z : new int[] {15, 19, 31, 39}) for (int s = -1; s <= 1; s += 2)
            put(l, o, s * (half(5, z) + 1), 5, z, (z == 19 || z == 31 ? HabitatContent.SOLAR_TRACKER : HabitatContent.SOLAR_WING).get().defaultBlockState().setValue(SolarWingBlock.FACING, s > 0 ? Direction.EAST : Direction.WEST));
        if (l.getBlockEntity(o.offset(MID - 6, 1, 29)) instanceof net.minecraft.world.Container c) c.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
        if (l.getBlockEntity(o.offset(MID - 6, 1, 32)) instanceof net.minecraft.world.Container c) {
            c.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF, 32));
            c.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 16));
        }
    }

    /** Bateria cheia e um bicho a bordo; so depois de a nave existir. */
    static void cow(ServerLevel l, BlockPos o) {
        var cow = net.minecraft.world.entity.EntityType.COW.create(l);
        cow.moveTo(o.getX() + MID + 0.5, o.getY() + 1, o.getZ() + 40.5, 90, 0);
        l.addFreshEntity(cow);
    }

    /** Os tanques do Create so se juntam no tick seguinte. */
    static void fill(ServerLevel l, BlockPos o) {
        tank(l, o.offset(MID + 2, 1, 43), LifeContent.ROCKET_FUEL.get());
        tank(l, o.offset(MID - 4, 1, 43), LifeContent.OXYGEN_FLUID.get());
    }

    private static void tank(ServerLevel l, BlockPos p, net.minecraft.world.level.material.Fluid f) {
        l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, p, null)
                .fill(new net.neoforged.neoforge.fluids.FluidStack(f, 10_000_000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    }

    private static void put(ServerLevel l, BlockPos o, int x, int y, int z, BlockState s) {
        if (in(x, y, z) && shell(x, y, z)) throw new IllegalArgumentException("fura o casco: " + x + " " + y + " " + z + " " + s);
        l.setBlock(o.offset(x + MID, y, z), s, 2 | 16); }
}
