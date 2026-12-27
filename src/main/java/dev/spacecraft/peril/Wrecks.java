package dev.spacecraft.peril;

import dev.spacecraft.SpaceCraft;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Naves perdidas: um casco de blocos feito de modulos, com uma causa de morte que se le nas paredes, nos armarios e no diario. */
public final class Wrecks {
    /** O que matou a nave. */
    public enum Fate { IMPACT, RAIDED, GNAWED, SILENT, LURE }
    private enum Room { BRIDGE, CORRIDOR, CARGO, QUARTERS, GARDEN, REACTOR }

    public static final int LEN = 9, HALF = 4;
    private static final ResourceKey<LootTable> LOOT = loot("wreck_locker"), RICH = loot("wreck_captain");
    private static final int PER_TICK = 900;

    /** Um destroco sendo montado aos poucos, para o servidor nao engasgar. */
    private record Job(ServerLevel level, BlockPos origin, Deque<Map.Entry<BlockPos, BlockState>> blocks, List<Runnable> after) {}
    private static final Deque<Job> JOBS = new ArrayDeque<>();
    private record Call(java.util.UUID who, Vec3 at, int until, boolean lie) {}
    private static final List<Call> CALLS = new ArrayList<>();

    private Wrecks() {}

    private static ResourceKey<LootTable> loot(String id) { return ResourceKey.create(Registries.LOOT_TABLE, SpaceCraft.id("chests/" + id)); }

    /** Coloca uma nave perdida a frente de quem voa, e o radio comeca a chamar. */
    static boolean launch(ServerLevel l, ServerPlayer p) {
        RandomSource r = l.random;
        Entity v = p.getRootVehicle();
        Vec3 dir = v.getDeltaMovement().lengthSqr() > 0.01 ? v.getDeltaMovement().normalize() : p.getLookAngle();
        double far = 260 + r.nextInt(120) + v.getDeltaMovement().length() * 200;
        Vec3 at = p.position().add(dir.scale(far)).add(r.nextGaussian() * 30, 0, r.nextGaussian() * 30);
        double y = Mth.clamp(at.y, 0, 270);
        // longe demais do plano onde existem blocos
        if (Math.abs(y - at.y) > 260) return false;
        BlockPos o = BlockPos.containing(at.x, y, at.z);
        Fate f = Fate.values()[r.nextInt(Fate.values().length)];
        build(l, o, f, r.nextLong());
        CALLS.add(new Call(p.getUUID(), o.getCenter(), l.getServer().getTickCount() + 6000, f == Fate.LURE));
        p.sendSystemMessage(Component.translatable("spacecraft.wreck.signal", Component.translatable("spacecraft.wreck.signal_" + (1 + r.nextInt(4)))).withStyle(net.minecraft.ChatFormatting.AQUA));
        return true;
    }

    static void tick(ServerLevel l) {
        Job j = JOBS.peek();
        if (j != null && j.level == l) {
            for (int i = 0; i < PER_TICK && !j.blocks.isEmpty(); i++) {
                var e = j.blocks.poll();
                l.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (j.blocks.isEmpty()) { JOBS.poll(); j.after.forEach(Runnable::run); }
        }
        int now = l.getServer().getTickCount();
        CALLS.removeIf(c -> {
            if (now > c.until || !(l.getPlayerByUUID(c.who) instanceof ServerPlayer p)) return true;
            Vec3 d = c.at.subtract(p.position());
            double m = d.length();
            if (m < 26) return true;
            // o bipe acelera chegando perto
            int gap = m > 200 ? 60 : m > 80 ? 40 : 20;
            if (now % gap == 0) {
                p.playNotifySound(Peril.sound("nav.beacon"), SoundSource.RECORDS, 0.5F, c.lie ? 0.94F : 1);
                Vec3 look = p.getVehicle() instanceof dev.spacecraft.ship.ShipEntity s ? forward(s) : p.getLookAngle();
                float turn = Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(d.z, d.x) - Mth.atan2(look.z, look.x)));
                String arrow = Math.abs(turn) < 12 ? "\u25B2" : turn > 0 ? "\u25B6" : "\u25C0";
                p.displayClientMessage(Component.translatable("spacecraft.wreck.range", arrow, (int) m, d.y > 12 ? "\u2191" : d.y < -12 ? "\u2193" : ""), true);
            }
            return false;
        });
    }

    private static Vec3 forward(dev.spacecraft.ship.ShipEntity s) { var f = s.rot().transform(new org.joml.Vector3f(0, 0, -1)); return new Vec3(f.x, f.y, f.z); }

    // ---------------------------------------------------------------- construcao

    /** Desenha em coordenadas da nave: u ao longo (0 = proa), v para cima, w para o lado; depois gira para o mundo. */
    private static final class Draft {
        final Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        final List<Runnable> after = new ArrayList<>();
        final BlockPos o; final boolean alongX, flip;
        Draft(BlockPos o, boolean alongX, boolean flip) { this.o = o; this.alongX = alongX; this.flip = flip; }
        BlockPos at(int u, int v, int w) { int a = flip ? -u : u, b = flip ? -w : w; return alongX ? o.offset(a, v, b) : o.offset(-b, v, a); }
        /** Direcao da nave: 0 popa, 1 proa, 2 w+, 3 w-, 4 cima, 5 baixo. */
        Direction dir(int d) {
            if (d == 4) return Direction.UP;
            if (d == 5) return Direction.DOWN;
            BlockPos z = at(0, 0, 0), q = d == 0 ? at(1, 0, 0) : d == 1 ? at(-1, 0, 0) : d == 2 ? at(0, 0, 1) : at(0, 0, -1);
            return Direction.fromDelta(q.getX() - z.getX(), 0, q.getZ() - z.getZ());
        }
        void set(int u, int v, int w, BlockState s) { cells.put(at(u, v, w), s); }
        void clear(int u, int v, int w) { cells.remove(at(u, v, w)); }
        BlockState get(int u, int v, int w) { return cells.get(at(u, v, w)); }
    }

    public static void build(ServerLevel l, BlockPos o, Fate fate, long seed) {
        RandomSource r = RandomSource.create(seed);
        build(l, o, fate, seed, r.nextBoolean(), r.nextBoolean());
    }

    public static void build(ServerLevel l, BlockPos o, Fate fate, long seed, boolean alongX, boolean flip) {
        RandomSource r = RandomSource.create(seed ^ 0x5DEECE66DL);
        Draft d = new Draft(o, alongX, flip);
        List<Room> rooms = new ArrayList<>(List.of(Room.BRIDGE, Room.CORRIDOR));
        List<Room> middle = new ArrayList<>(List.of(Room.CARGO, Room.QUARTERS, Room.GARDEN, Room.CARGO));
        int n = 2 + r.nextInt(3);
        for (int i = 0; i < n; i++) rooms.add(middle.remove(r.nextInt(middle.size())));
        rooms.add(Room.REACTOR);
        int length = rooms.size() * LEN;
        for (int i = 0; i < rooms.size(); i++) room(l, d, rooms.get(i), i, rooms.size(), fate, r);
        outside(d, length, r);
        wound(l, d, length, fate, r);
        people(l, d, rooms, fate, r);
        Job j = new Job(l, o, new ArrayDeque<>(d.cells.entrySet()), d.after);
        JOBS.add(j);
    }

    /** Secao do casco: octogono achatado, 9 de largura e 7 de altura. */
    private static int shell(int v, int w, int wide, int tall) {
        int av = Math.abs(v), aw = Math.abs(w);
        if (av > tall || aw > wide || av + aw > wide + tall - 2) return 0;
        return av == tall || aw == wide || av + aw == wide + tall - 2 ? 1 : 2;
    }

    private static BlockState block(String id, Block other) {
        return BuiltInRegistries.BLOCK.getOptional(SpaceCraft.id(id)).orElse(other).defaultBlockState();
    }

    private static void room(ServerLevel l, Draft d, Room room, int index, int count, Fate fate, RandomSource r) {
        BlockState plate = WreckBlocks.PLATING.get().defaultBlockState(), stripe = WreckBlocks.STRIPED.get().defaultBlockState(), panel = WreckBlocks.PANEL.get().defaultBlockState(),
                deck = WreckBlocks.DECK.get().defaultBlockState(), glass = block("hull_window", Blocks.LIGHT_GRAY_STAINED_GLASS);
        BlockState lamp = WreckBlocks.LAMP.get().defaultBlockState(), girder = WreckBlocks.GIRDER.get().defaultBlockState();
        int u0 = index * LEN;
        for (int u = u0; u < u0 + LEN; u++) {
            int k = u - u0;
            // a proa afina, a popa engrossa
            int wide = HALF, tall = 3;
            if (room == Room.BRIDGE && k < 2) { wide = 2 + k; tall = 2; }
            if (room == Room.CARGO && k > 0 && k < LEN - 1) wide = HALF + 1;
            if (room == Room.CORRIDOR) wide = 3;
            boolean wall = k == 0 && index > 0;
            for (int v = -tall; v <= tall; v++) for (int w = -wide; w <= wide; w++) {
                int s = shell(v, w, wide, tall);
                if (s == 0) continue;
                if (s == 1 || room == Room.BRIDGE && k == 0) {
                    BlockState b = v == 1 && Math.abs(w) == wide ? stripe : plate;
                    if (room == Room.BRIDGE && k < 4 && v >= 0 && v < tall && (k == 0 ? Math.abs(w) < 2 : Math.abs(w) == wide)) b = glass;
                    if ((room == Room.QUARTERS || room == Room.GARDEN) && v == 0 && Math.abs(w) == wide && k % 3 == 1) b = glass;
                    if (v <= -2) b = deck;
                    d.set(u, v, w, b);
                } else if (wall && !(Math.abs(w) <= 0 && v >= -tall + 1 && v <= -tall + 2) && !(Math.abs(w) == 1 && v >= -tall + 1 && v <= -tall + 2 && room == Room.CARGO)) d.set(u, v, w, panel);
                else if (wall) d.set(u, v, w, Blocks.AIR.defaultBlockState());
            }
            // forro por dentro das paredes: o casco nu so aparece onde rasgou
            if (!wall && !(room == Room.BRIDGE && k < 4)) for (int v = -tall + 1; v < tall; v++) for (int w : new int[] {-wide + 1, wide - 1})
                if (shell(v, w, wide, tall) == 2 && v == -tall + 1 && room != Room.CARGO) d.set(u, v, w, panel);
        }
        int m = u0 + LEN / 2, floor = -2;
        // instrumentos embutidos na parede, virados para dentro; por fora continuam casco
        int inner = room == Room.CORRIDOR ? 3 : room == Room.CARGO ? HALF + 1 : HALF;
        for (int k = room == Room.BRIDGE ? 4 : 1; k < LEN - 1; k++) for (int side = -1; side <= 1; side += 2) {
            int dice = r.nextInt(9);
            Direction in = d.dir(side > 0 ? 3 : 2);
            if (d.get(u0 + k, 0, side * inner) != plate) continue;
            if (dice < 2) d.set(u0 + k, 0, side * inner, WreckBlocks.CONSOLE.get().defaultBlockState().setValue(WreckBlocks.Facing.FACING, in));
            else if (dice == 2) d.set(u0 + k, -1, side * inner, WreckBlocks.VENT.get().defaultBlockState().setValue(WreckBlocks.Facing.FACING, in));
            else if (dice == 3) { d.set(u0 + k, -1, side * inner, girder); d.set(u0 + k, 0, side * inner, girder); }
        }
        // cabos e canos correndo no teto
        if (room != Room.BRIDGE) for (int k = 1; k < LEN; k++) if (r.nextInt(6) > 0) {
            if (d.get(u0 + k, 2, 2) == null) d.set(u0 + k, 2, 2, Blocks.WAXED_EXPOSED_COPPER_GRATE.defaultBlockState());
            if (k % 4 == 1 && d.get(u0 + k, 2, -1) == null) d.set(u0 + k, 2, -1, Blocks.CHAIN.defaultBlockState());
        }
        // lampada: metade ja morreu
        if (r.nextInt(3) > 0) d.set(m, 3, 0, lamp.setValue(WreckBlocks.Lamp.LIT, r.nextInt(3) > 0));
        BlockState vent = WreckBlocks.VENT.get().defaultBlockState();
        if (room != Room.BRIDGE) d.set(m + 2, 3, r.nextBoolean() ? 1 : -1, vent.setValue(WreckBlocks.Facing.FACING, Direction.DOWN));
        BlockState console = WreckBlocks.CONSOLE.get().defaultBlockState();
        switch (room) {
            case BRIDGE -> {
                for (int w = -2; w <= 2; w++) if (w != 0) d.set(u0 + 3, floor, w, console.setValue(WreckBlocks.Facing.FACING, d.dir(0)));
                d.set(u0 + 3, floor, 0, deckHalf());
                locker(l, d, u0 + 6, floor, 2, 3, RICH, fate == Fate.RAIDED ? null : r, seedBook(fate, r));
            }
            case CORRIDOR -> { if (r.nextBoolean()) for (int k = 2; k < 8; k += 3) { d.set(u0 + k, 2, 2, girder.setValue(RotatedPillarBlock.AXIS, d.dir(0).getAxis())); d.set(u0 + k, 2, -2, girder.setValue(RotatedPillarBlock.AXIS, d.dir(0).getAxis())); } }
            case CARGO -> {
                for (int k = 2; k < LEN - 1; k += 2) for (int side = -1; side <= 1; side += 2) {
                    if (r.nextInt(4) == 0) continue;
                    int h = 1 + r.nextInt(3);
                    // sem gravidade a carga nao fica no chao
                    boolean loose = r.nextInt(4) == 0;
                    for (int q = 0; q < h; q++) {
                        int v = loose ? r.nextInt(4) - 1 : floor + q, w = loose ? r.nextInt(5) - 2 : side * 3;
                        if (r.nextInt(3) == 0) locker(l, d, u0 + k, v, w, side > 0 ? 3 : 2, LOOT, fate == Fate.RAIDED && r.nextInt(3) > 0 ? null : r, null);
                        else d.set(u0 + k, v, w, crate(r));
                    }
                }
            }
            case QUARTERS -> {
                for (int side = -1; side <= 1; side += 2) for (int k = 2; k < 8; k += 3) {
                    d.set(u0 + k, floor + 1, side * 3, Blocks.ORANGE_WOOL.defaultBlockState());
                    d.set(u0 + k + 1, floor + 1, side * 3, Blocks.WHITE_WOOL.defaultBlockState());
                }
                locker(l, d, m, floor, 2, 3, LOOT, r, null);
                d.set(m - 3, floor, -1, Blocks.FLOWER_POT.defaultBlockState());
            }
            case GARDEN -> {
                for (int k = 2; k < LEN - 1; k++) for (int side = -1; side <= 1; side += 2) {
                    d.set(u0 + k, floor, side * 2, Blocks.COARSE_DIRT.defaultBlockState());
                    if (r.nextInt(3) > 0) d.set(u0 + k, floor + 1, side * 2, r.nextInt(5) == 0 ? Blocks.OAK_SAPLING.defaultBlockState() : Blocks.DEAD_BUSH.defaultBlockState());
                }
                for (int k = 1; k < LEN; k += 2) d.set(u0 + k, 2, r.nextInt(5) - 2, Blocks.CAVE_VINES_PLANT.defaultBlockState());
            }
            case REACTOR -> {
                for (int v = floor; v <= 2; v++) d.set(m, v, 0, v == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : girder);
                for (int[] c : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) for (int v = floor; v <= 2; v += 4) d.set(m + c[0], v, c[1], girder);
                locker(l, d, u0 + 2, floor, -2, 2, LOOT, r, null);
                d.set(u0 + 7, floor, 2, console.setValue(WreckBlocks.Facing.FACING, d.dir(1)));
            }
        }
    }

    private static BlockState deckHalf() { return Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState(); }
    private static BlockState crate(RandomSource r) { return switch (r.nextInt(5)) { case 0 -> Blocks.IRON_BLOCK.defaultBlockState(); case 1 -> Blocks.COPPER_BLOCK.defaultBlockState(); default -> WreckBlocks.PANEL.get().defaultBlockState(); }; }

    /** r nulo: ja levaram tudo, o armario ficou aberto. */
    private static void locker(ServerLevel l, Draft d, int u, int v, int w, int face, ResourceKey<LootTable> table, RandomSource r, ItemStack extra) {
        d.set(u, v, w, WreckBlocks.LOCKER.get().defaultBlockState().setValue(BarrelBlock.FACING, d.dir(face)).setValue(BarrelBlock.OPEN, r == null));
        BlockPos at = d.at(u, v, w);
        long seed = r == null ? 0 : r.nextLong();
        d.after.add(() -> {
            if (!(l.getBlockEntity(at) instanceof BarrelBlockEntity b)) return;
            if (r != null) { b.setLootTable(table, seed); b.unpackLootTable(null); }
            if (extra != null) for (int i = 0; i < b.getContainerSize(); i++) if (b.getItem(i).isEmpty()) { b.setItem(i, extra); break; }
        });
    }

    /** O diario conta a causa; a ultima pagina para no meio. */
    private static ItemStack seedBook(Fate f, RandomSource r) {
        String k = "spacecraft.log." + f.name().toLowerCase(java.util.Locale.ROOT) + ".";
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 1; i <= 3; i++) pages.add(Filterable.passThrough(Component.translatable(k + i)));
        ItemStack s = new ItemStack(Items.WRITTEN_BOOK);
        s.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Log"), "?", 3, pages, true));
        s.set(DataComponents.ITEM_NAME, Component.translatable("spacecraft.log.title"));
        s.set(DataComponents.CUSTOM_NAME, Component.translatable("spacecraft.log.title").withStyle(x -> x.withItalic(false)));
        return s;
    }

    /** Motores, antenas e tanques: o que da silhueta de nave a um tubo. */
    private static void outside(Draft d, int length, RandomSource r) {
        BlockState plate = WreckBlocks.PLATING.get().defaultBlockState(), burnt = WreckBlocks.SCORCHED.get().defaultBlockState(), girder = WreckBlocks.GIRDER.get().defaultBlockState(), panel = WreckBlocks.PANEL.get().defaultBlockState();
        var axis = d.dir(0).getAxis();
        for (int v = -3; v <= 3; v++) for (int w = -4; w <= 4; w++) if (shell(v, w, 4, 3) > 0) d.set(length, v, w, plate);
        // o motor grande no meio e dois menores em bracos, afastados do casco
        engine(d, length + 1, 0, 0, 3, 4);
        for (int side = -1; side <= 1; side += 2) {
            for (int w = 5; w <= 7; w++) for (int k = 0; k < 3; k++) d.set(length - 5 + k * 2, 0, side * w, girder.setValue(RotatedPillarBlock.AXIS, d.dir(2).getAxis()));
            for (int k = 0; k < 9; k++) for (int v = -2; v <= 2; v++) for (int w = -2; w <= 2; w++) {
                int q = Math.max(Math.abs(v), Math.abs(w));
                if (Math.abs(v) + Math.abs(w) > 3 || (k == 0 || k == 8) && q > 1) continue;
                d.set(length - 9 + k, v, side * 9 + w, k == 2 ? WreckBlocks.STRIPED.get().defaultBlockState() : k == 5 ? WreckBlocks.DECK.get().defaultBlockState() : plate);
            }
            engine(d, length, 0, side * 9, 2, 3);
        }
        // radiadores de cobre, um quase sempre arrancado
        int gone = r.nextInt(3), mid = length / 2 - 2;
        BlockState fin = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState(), fin2 = Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1, reach = side == gone ? 3 + r.nextInt(3) : 15;
            for (int w = 5; w <= 5 + reach; w++) {
                // sobe em diagonal: de lado ainda se ve a asa
                int v = 1 + (w - 5) / 3;
                d.set(mid, v, s * w, girder.setValue(RotatedPillarBlock.AXIS, d.dir(2).getAxis()));
                if (w < 8) continue;
                for (int k = -4; k <= 4; k++) if (k != 0 && w % 6 != 1 && !(side == gone && r.nextInt(2) == 0) && r.nextInt(14) > 0) d.set(mid + k, v, s * w, r.nextInt(4) == 0 ? fin2 : fin);
            }
        }
        // conteineres pendurados embaixo, de duas cores
        BlockState[] paint = {Blocks.ORANGE_TERRACOTTA.defaultBlockState(), Blocks.CYAN_TERRACOTTA.defaultBlockState(), Blocks.WHITE_TERRACOTTA.defaultBlockState()};
        for (int u = 9; u + 6 < length - 10; u += 7) for (int side = -1; side <= 1; side += 2) {
            if (r.nextInt(4) == 0) continue;
            BlockState c = paint[r.nextInt(3)];
            for (int k = 0; k < 6; k++) for (int v = -6; v <= -4; v++) for (int w = 1; w <= 3; w++) d.set(u + k, v, side * w, k == 0 || k == 5 ? girder.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y) : c);
        }
        // antena de prato, olhando para casa
        for (int v = 4; v <= 6; v++) d.set(length - 4, v, 0, girder);
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (Math.abs(a) + Math.abs(b) < 4) d.set(length - 4 + (Math.max(Math.abs(a), Math.abs(b)) == 2 ? -1 : 0), 8 + a, b, panel);
        d.set(length - 5, 8, 0, girder.setValue(RotatedPillarBlock.AXIS, axis)); d.set(length - 6, 8, 0, girder.setValue(RotatedPillarBlock.AXIS, axis));
        // quilha e tanques presos por fora
        for (int u = 10; u < length - 8; u++) if (u % 9 != 0) d.set(u, 4, 0, girder.setValue(RotatedPillarBlock.AXIS, axis));
        // mastro com a unica luz que ainda chama
        for (int v = 4; v <= 8; v++) d.set(5, v, 0, v == 8 ? Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true) : girder);
    }

    /** Sino de motor: abre para tras, com a garganta escura no fundo. */
    private static void engine(Draft d, int u, int v0, int w0, int size, int deep) {
        BlockState burnt = WreckBlocks.SCORCHED.get().defaultBlockState();
        for (int k = 0; k < deep; k++) {
            int s = Math.min(size, 1 + k);
            for (int v = -s; v <= s; v++) for (int w = -s; w <= s; w++) {
                int q = Math.max(Math.abs(v), Math.abs(w));
                if (Math.abs(v) + Math.abs(w) > s + (s + 1) / 2) continue;
                boolean rim = q == s || Math.abs(v) + Math.abs(w) == s + (s + 1) / 2;
                if (k == 0 || rim) d.set(u + k, v0 + v, w0 + w, k == deep - 1 ? WreckBlocks.PLATING.get().defaultBlockState() : burnt);
            }
        }
    }

    /** O estrago. Cada causa deixa um rasgo diferente. */
    private static void wound(ServerLevel l, Draft d, int length, Fate f, RandomSource r) {
        switch (f) {
            case IMPACT, LURE -> {
                // algo atravessou de um lado ao outro
                double u = 12 + r.nextInt(length - 20), a = r.nextDouble() * 0.8 - 0.4;
                for (int s = -12; s <= 12; s++) bite(d, u + s * a, s * 0.45, s, 2.6 + r.nextDouble() * 0.7, r, 9);
                for (int i = 0; i < 26; i++) d.set((int) (u + 9 * a + r.nextGaussian() * 5), (int) (5 + r.nextGaussian() * 4), 9 + r.nextInt(14), r.nextInt(3) == 0 ? WreckBlocks.PLATING.get().defaultBlockState() : WreckBlocks.SCORCHED.get().defaultBlockState());
            }
            case RAIDED -> {
                // porta cortada a macarico, bem retangular, e tiros
                int u = 12 + r.nextInt(5);
                for (int k = -1; k <= 1; k++) for (int v = -2; v <= 0; v++) for (int w = 2; w <= 5; w++) d.clear(u + k, v, w);
                for (int k = -2; k <= 2; k++) for (int v = -3; v <= 1; v++) for (int w = 3; w <= 5; w++) if (d.get(u + k, v, w) != null) d.set(u + k, v, w, WreckBlocks.SCORCHED.get().defaultBlockState());
                for (int i = 0; i < 14; i++) bite(d, r.nextInt(length), r.nextInt(7) - 3, r.nextBoolean() ? 4 : -4, 0.8, r, 1.6);
            }
            case GNAWED -> { for (int i = 0; i < 7; i++) bite(d, 4 + r.nextInt(length - 6), r.nextInt(7) - 2, r.nextBoolean() ? 4 : -4, 1.6 + r.nextDouble(), r, 3.2); }
            case SILENT -> bite(d, 14 + r.nextInt(6), 3, 1, 1.5, r, 2.4);
        }
    }

    /** Arranca uma bola de blocos e queima a borda. */
    private static void bite(Draft d, double u, double v, double w, double rad, RandomSource r, double burn) {
        int n = (int) Math.ceil(rad + 1.6);
        for (int a = -n; a <= n; a++) for (int b = -n; b <= n; b++) for (int c = -n; c <= n; c++) {
            int x = (int) Math.round(u) + a, y = (int) Math.round(v) + b, z = (int) Math.round(w) + c;
            double q = Math.sqrt((x - u) * (x - u) + (y - v) * (y - v) + (z - w) * (z - w)) + (r.nextDouble() - 0.5) * 0.9;
            BlockState s = d.get(x, y, z);
            if (s == null) continue;
            if (q < rad) d.clear(x, y, z);
            else if (q < rad + Math.min(1.5, burn * 0.4) && (s.is(WreckBlocks.PLATING) || s.is(WreckBlocks.PANEL) || s.is(WreckBlocks.STRIPED))) d.set(x, y, z, WreckBlocks.SCORCHED.get().defaultBlockState());
        }
    }

    private static void people(ServerLevel l, Draft d, List<Room> rooms, Fate f, RandomSource r) {
        int cargo = Math.max(2, rooms.size() - 2) * LEN + 4;
        switch (f) {
            case SILENT -> put(l, d, Peril.WRECK_STOWAWAY.get(), cargo, -2, 0);
            case GNAWED -> { Mob m = put(l, d, Peril.HULL_RIPPER.get(), cargo, 12, 8); }
            case RAIDED -> { if (r.nextInt(2) == 0) for (int i = 0; i < 2; i++) put(l, d, Peril.RAIDER.get(), cargo - i * 3, -2, 0); }
            case LURE -> put(l, d, Peril.CASTAWAY.get(), LEN + 4, -2, 0);
            case IMPACT -> { if (r.nextInt(2) == 0) put(l, d, Peril.CASTAWAY.get(), LEN + 4, -2, 0); }
        }
        boolean bait = f == Fate.LURE;
        if (bait) d.after.add(() -> { for (Castaway c : l.getEntitiesOfClass(Castaway.class, new net.minecraft.world.phys.AABB(d.at(LEN + 4, -2, 0)).inflate(3))) c.setBait(); });
    }

    private static Mob put(ServerLevel l, Draft d, net.minecraft.world.entity.EntityType<? extends Mob> t, int u, int v, int w) {
        Vec3 at = d.at(u, v, w).getBottomCenter();
        d.after.add(() -> {
            Mob m = t.create(l);
            if (m == null) return;
            m.moveTo(at.x, at.y + 0.05, at.z, 0, 0);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
        });
        return null;
    }
}
