package dev.spacecraft.habitat;

import java.util.ArrayDeque;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Descobre a nave a partir do painel de comando. Casco e tudo que tem a etiqueta ship_hull e se toca; o que o casco fecha por
 * dentro vai junto, seja qual for o bloco. Nao ha forma nem tamanho certo.
 */
public final class HullScan {
    public static final int MAX_X = 256, MAX_Y = 128, MAX_Z = 256, MAX_HULL = 250_000;

    public enum Problem { NO_HULL, TOO_BIG, OPEN }

    /** cells: indice (y * sz + z) * sx + x; inner: so o que esta fechado por dentro. leak: por onde o casco esta aberto. */
    public record Result(Problem problem, BlockPos min, Vec3i size, BitSet cells, BitSet inner, BlockPos leak) {
        public boolean ok() { return problem == null; }
    }

    private HullScan() {}

    public static int index(Vec3i s, int x, int y, int z) { return (y * s.getZ() + z) * s.getX() + x; }

    private static Result fail(Problem p, BlockPos at) { return new Result(p, BlockPos.ZERO, Vec3i.ZERO, null, null, at); }

    public static Result run(Level level, BlockPos helm) {
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        var hull = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // o painel pode estar numa mesa no meio da sala: desce ate achar casco
        BlockPos seed = null;
        for (int d = 1; d <= 24 && seed == null; d++) if (part(level, helm.below(d))) seed = helm.below(d);
        if (seed == null) return fail(Problem.NO_HULL, helm);
        open.add(seed);
        hull.add(seed.asLong());
        int x0 = seed.getX(), y0 = seed.getY(), z0 = seed.getZ(), x1 = x0, y1 = y0, z1 = z0;
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            x0 = Math.min(x0, p.getX()); y0 = Math.min(y0, p.getY()); z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX()); y1 = Math.max(y1, p.getY()); z1 = Math.max(z1, p.getZ());
            if (hull.size() > MAX_HULL || x1 - x0 >= MAX_X || y1 - y0 >= MAX_Y || z1 - z0 >= MAX_Z) return fail(Problem.TOO_BIG, p);
            for (int i = 0; i < 27; i++) {
                if (i == 13) continue;
                m.setWithOffset(p, i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1);
                if (!hull.contains(m.asLong()) && part(level, m)) { hull.add(m.asLong()); open.add(m.immutable()); }
            }
        }
        // o lado de fora entra a partir de uma casca de um bloco em volta de tudo
        Vec3i s = new Vec3i(x1 - x0 + 3, y1 - y0 + 3, z1 - z0 + 3);
        int n = s.getX() * s.getY() * s.getZ(), row = s.getX(), layer = row * s.getZ();
        BitSet solid = new BitSet(n), outside = new BitSet(n);
        for (long k : hull) solid.set(index(s, BlockPos.getX(k) - x0 + 1, BlockPos.getY(k) - y0 + 1, BlockPos.getZ(k) - z0 + 1));
        int[] queue = new int[n], from = new int[n];
        int head = 0, tail = 0;
        outside.set(0);
        queue[tail++] = 0;
        from[0] = -1;
        while (head < tail) {
            int i = queue[head++], x = i % row, z = i / row % s.getZ(), y = i / layer;
            for (int d = 0; d < 6; d++) {
                int j;
                if (d == 0) { if (x == 0) continue; j = i - 1; }
                else if (d == 1) { if (x == row - 1) continue; j = i + 1; }
                else if (d == 2) { if (z == 0) continue; j = i - row; }
                else if (d == 3) { if (z == s.getZ() - 1) continue; j = i + row; }
                else if (d == 4) { if (y == 0) continue; j = i - layer; }
                else { if (y == s.getY() - 1) continue; j = i + layer; }
                if (solid.get(j) || outside.get(j)) continue;
                outside.set(j);
                from[j] = i;
                queue[tail++] = j;
            }
        }
        BlockPos corner = new BlockPos(x0 - 1, y0 - 1, z0 - 1);
        int at = index(s, helm.getX() - corner.getX(), helm.getY() - corner.getY(), helm.getZ() - corner.getZ());
        if (!solid.get(at) && outside.get(at)) {
            // caminho do painel ate o lado de fora: o furo e o ponto mais apertado, onde ha mais casco em volta
            int best = at, tight = -1;
            for (int i = at; i > 0; i = from[i]) {
                int x = i % row, z = i / row % s.getZ(), y = i / layer;
                if (x == 0 || y == 0 || z == 0 || x == row - 1 || y == s.getY() - 1 || z == s.getZ() - 1) break;
                int walls = 0;
                for (int j : new int[] {i - 1, i + 1, i - row, i + row, i - layer, i + layer}) if (solid.get(j)) walls++;
                if (walls >= tight && i != at) { tight = walls; best = i; }
            }
            return fail(Problem.OPEN, corner.offset(best % row, best / layer, best / row % s.getZ()));
        }
        Vec3i size = new Vec3i(s.getX() - 2, s.getY() - 2, s.getZ() - 2);
        BitSet cells = new BitSet(), inner = new BitSet();
        for (int y = 0; y < size.getY(); y++) for (int z = 0; z < size.getZ(); z++) for (int x = 0; x < size.getX(); x++) {
            int i = index(s, x + 1, y + 1, z + 1), j = index(size, x, y, z);
            if (outside.get(i)) continue;
            cells.set(j);
            if (!solid.get(i)) inner.set(j);
        }
        return new Result(null, new BlockPos(x0, y0, z0), size, cells, inner, null);
    }

    private static boolean part(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.is(HabitatContent.HULL);
    }
}
