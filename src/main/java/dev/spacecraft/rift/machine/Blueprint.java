package dev.spacecraft.rift.machine;

import com.simibubi.create.AllBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A planta das duas estruturas gigantes, em blocos do proprio Create. Posicoes relativas ao nucleo. */
public enum Blueprint {
    INCURSOR(Blueprint::incursor), GATE(Blueprint::gate);

    public static final int SOCKETS = 12, INCURSOR_DRIVES = 8, GATE_DRIVES = 4;
    /** Quantos blocos o nucleo do incursor flutua acima da bobina do altar. */
    public static final int ALTAR = 13;

    private final Supplier<Map<BlockPos, BlockState>> maker;
    private Map<BlockPos, BlockState> parts;

    Blueprint(Supplier<Map<BlockPos, BlockState>> m) { maker = m; }

    /** De baixo para cima, para a planta fantasma mostrar primeiro o que se constroi primeiro. */
    public Map<BlockPos, BlockState> parts() {
        if (parts == null) {
            Map<BlockPos, BlockState> sorted = new LinkedHashMap<>();
            maker.get().entrySet().stream().sorted(java.util.Comparator.comparingInt((Map.Entry<BlockPos, BlockState> e) -> e.getKey().getY())
                    .thenComparingInt(e -> e.getKey().getX() * e.getKey().getX() + e.getKey().getZ() * e.getKey().getZ())).forEach(e -> sorted.put(e.getKey(), e.getValue()));
            parts = sorted;
        }
        return parts;
    }

    /** O bloco certo no lugar certo; so os acionadores precisam olhar para fora. */
    public static boolean fits(BlockState want, BlockState have) {
        return have.is(want.getBlock()) && (!want.hasProperty(DriveBlock.FACING) || !(want.getBlock() instanceof DriveBlock) || have.getValue(DriveBlock.FACING) == want.getValue(DriveBlock.FACING));
    }

    /** Quantos blocos faltam, por tipo. Vazio = pronta. */
    public Map<Block, Integer> missing(Level l, BlockPos core) {
        Map<Block, Integer> out = new LinkedHashMap<>();
        for (var e : parts().entrySet()) if (!fits(e.getValue(), l.getBlockState(core.offset(e.getKey())))) out.merge(e.getValue().getBlock(), 1, Integer::sum);
        return out;
    }

    private static BlockState iron() { return AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState(); }
    private static BlockState brass() { return AllBlocks.BRASS_CASING.getDefaultState(); }
    private static BlockState shadow() { return AllBlocks.SHADOW_STEEL_CASING.getDefaultState(); }
    private static BlockState radiance() { return AllBlocks.REFINED_RADIANCE_CASING.getDefaultState(); }
    private static BlockState rail() { return AllBlocks.RAILWAY_CASING.getDefaultState(); }
    private static BlockState copper() { return AllBlocks.COPPER_CASING.getDefaultState(); }
    private static BlockState coil() { return Machines.COIL.get().defaultBlockState(); }
    private static BlockState drive(Direction out) { return Machines.DRIVE.get().defaultBlockState().setValue(DriveBlock.FACING, out); }

    private static void disc(Map<BlockPos, BlockState> m, int y, double in, double out, BlockState s) {
        int r = (int) Math.ceil(out);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d >= in && d <= out) m.put(new BlockPos(x, y, z), s);
        }
    }

    /** Uma ameia de garra: posicao no arco (0 no chao, 1 na ponta) e distancia ate o miolo dela. */
    private record Claw(double t, double d, double out) {}

    private static Map<BlockPos, BlockState> incursor() {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        int floor = -ALTAR - 2;
        disc(m, floor, 0, 25.4, iron());
        disc(m, floor, 23.6, 25.4, shadow());
        disc(m, floor, 15.6, 16.6, rail());
        for (int i = -23; i <= 23; i++) for (int w = -1; w <= 1; w++) if (Math.abs(i) > 7) {
            m.put(new BlockPos(i, floor, w), w == 0 ? rail() : brass());
            m.put(new BlockPos(w, floor, i), w == 0 ? rail() : brass());
        }
        // altar embaixo do nucleo
        disc(m, floor + 1, 0, 7.3, shadow());
        disc(m, floor + 1, 0, 3.3, radiance());
        m.put(new BlockPos(0, -ALTAR, 0), coil());
        // doze pedestais, um para cada coracao de mundo
        for (int k = 0; k < SOCKETS; k++) {
            double a = Math.PI * 2 * k / SOCKETS + Math.PI / SOCKETS;
            int x = (int) Math.round(Math.cos(a) * 12.6), z = (int) Math.round(Math.sin(a) * 12.6);
            m.put(new BlockPos(x, floor + 1, z), brass());
            m.put(new BlockPos(x, floor + 2, z), Machines.SOCKET.get().defaultBlockState());
        }
        // oito garras que se fecham sobre o nucleo
        for (int k = 0; k < 8; k++) claw(m, Math.PI / 4 * k + Math.PI / 8, floor + 1);
        // oito entradas de eixo, duas por lado
        for (int s = -4; s <= 4; s += 8) {
            m.put(new BlockPos(25, floor + 1, s), drive(Direction.EAST)); m.put(new BlockPos(-25, floor + 1, s), drive(Direction.WEST));
            m.put(new BlockPos(s, floor + 1, 25), drive(Direction.SOUTH)); m.put(new BlockPos(s, floor + 1, -25), drive(Direction.NORTH));
            for (int i = 18; i <= 24; i++) {
                m.put(new BlockPos(i, floor + 1, s), copper()); m.put(new BlockPos(-i, floor + 1, s), copper());
                m.put(new BlockPos(s, floor + 1, i), copper()); m.put(new BlockPos(s, floor + 1, -i), copper());
            }
        }
        m.remove(BlockPos.ZERO);
        return m;
    }

    private static void claw(Map<BlockPos, BlockState> m, double a, int floor) {
        double ca = Math.cos(a), sa = Math.sin(a);
        Map<BlockPos, Claw> cells = new LinkedHashMap<>();
        for (int i = 0; i <= 240; i++) {
            double t = i / 240.0, y = floor + 38 * Math.sin(t * 2.25), r = 19.5 + 9 * Math.sin(t * Math.PI) - 16.3 * Math.pow(t, 2.4), thick = 3.1 - 2.6 * Math.pow(t, 0.85);
            int n = (int) Math.ceil(thick) + 1;
            BlockPos c = BlockPos.containing(ca * r + 0.5, y + 0.5, sa * r + 0.5);
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
                if (q.getY() < floor) continue;
                double dx = q.getX() - ca * r, dy = q.getY() - y, dz = q.getZ() - sa * r, d = Math.sqrt(dx * dx + dy * dy + dz * dz) / thick;
                Claw old = cells.get(q);
                if (d <= 1.02 && (old == null || d < old.d)) cells.put(q.immutable(), new Claw(t, d, (dx * ca + dz * sa) / thick));
            }
        }
        cells.forEach((p, c) -> {
            double in = c.t * 7 % 1;
            boolean vein = c.out < -0.45 && Math.abs(-p.getX() * sa + p.getZ() * ca) < 0.6 && c.t > 0.12;
            m.put(p, vein ? p.getY() % 3 == 0 ? coil() : copper() : in < 0.17 && c.t < 0.9 ? brass() : c.d < 0.45 || c.out > 0.62 ? iron() : shadow());
        });
        // espinhos para fora em cada cinta
        for (int k = 1; k <= 5; k++) {
            double t = k / 7.0 + 0.012, y = floor + 38 * Math.sin(t * 2.25), r = 19.5 + 9 * Math.sin(t * Math.PI) - 16.3 * Math.pow(t, 2.4), thick = 3.1 - 2.6 * Math.pow(t, 0.85);
            for (int i = 0; i < 16; i++) {
                double u = i / 4.0, q = r + thick + u;
                m.putIfAbsent(BlockPos.containing(ca * q + 0.5, y + 0.5 + u * u * 0.22, sa * q + 0.5), u > 2.4 ? iron() : shadow());
            }
        }
        double r = 19.5 - 16.3;
        m.put(BlockPos.containing(ca * r + 0.5, floor + 38 * Math.sin(2.25) - 0.5, sa * r + 0.5), coil());
    }

    private static Map<BlockPos, BlockState> gate() {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        disc(m, -1, 0, 12.4, iron());
        disc(m, -1, 11.2, 12.4, brass());
        disc(m, -1, 5.6, 6.6, rail());
        for (int x = -11; x <= 11; x++) for (int z = -2; z <= 2; z++) m.put(new BlockPos(x, -1, z), Math.abs(z) == 2 ? brass() : rail());
        // o anel em pe, no plano norte-sul da base, com o centro 15 blocos acima do nucleo
        for (int x = -14; x <= 14; x++) for (int y = -14; y <= 14; y++) {
            double d = Math.sqrt(x * x + y * y);
            if (d < 10.6 || d > 13.4 || y + 15 < 0) continue;
            double a = Math.atan2(y, x), k = a / (Math.PI / 4), off = Math.abs(k - Math.rint(k)) * (Math.PI / 4) * 12;
            boolean node = off < 1.7, edge = d < 11.5 || d > 12.5;
            for (int z = -1; z <= 1; z++) {
                BlockPos p = new BlockPos(x, y + 15, z);
                if (z != 0 && edge && !node) { if (d < 11.5) continue; m.put(p, brass()); continue; }
                m.put(p, node ? radiance() : z == 0 ? edge ? copper() : rail() : iron());
            }
            if (node && off < 0.6 && d < 11.2) m.put(new BlockPos(x, y + 15, 0), coil());
        }
        // escoras
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 8; i++) for (int w = 0; w < 2; w++) {
            m.put(new BlockPos(s * (12 - i / 4), i, 6 - i / 2 - w), iron()); m.put(new BlockPos(s * (12 - i / 4), i, -6 + i / 2 + w), iron());
        }
        for (int s = -1; s <= 1; s += 2) {
            m.put(new BlockPos(3 * s, 0, 11), drive(Direction.SOUTH)); m.put(new BlockPos(3 * s, 0, -11), drive(Direction.NORTH));
            for (int i = 7; i <= 10; i++) { m.put(new BlockPos(3 * s, 0, i), copper()); m.put(new BlockPos(3 * s, 0, -i), copper()); }
        }
        m.remove(BlockPos.ZERO);
        return m;
    }

    /** Monta tudo de uma vez: comando de teste e criativo. */
    public void build(Level l, BlockPos core) {
        parts().forEach((p, s) -> l.setBlock(core.offset(p), s, 2));
        l.setBlock(core, (this == INCURSOR ? Machines.INCURSOR : Machines.GATE).get().defaultBlockState(), 3);
    }
}
