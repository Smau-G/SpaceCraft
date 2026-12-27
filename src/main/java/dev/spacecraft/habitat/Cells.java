package dev.spacecraft.habitat;

import dev.spacecraft.world.ModWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** A faixa do cosmos onde ficam os blocos das naves em voo: uma celula por nave, longe de qualquer planeta. */
public final class Cells {
    public static final int SIZE = 2048, X0 = 28_000_000, COLUMNS = 900, MIDDLE_Y = 128;

    private Cells() {}

    public static boolean inside(Level l, double x, double z) { return l.dimension() == ModWorld.COSMOS && x >= X0 && x < X0 + (double) SIZE * COLUMNS && z >= 0; }

    /** Celula de um ponto, ou -1 fora da faixa. */
    public static int at(double x, double z) {
        if (x < X0 || x >= X0 + (double) SIZE * COLUMNS || z < 0) return -1;
        return (int) ((x - X0) / SIZE) + (int) (z / SIZE) * COLUMNS;
    }

    /** Canto minimo da nave dentro da celula. Mantem o lugar dela dentro do chunk para a luz e os chunks baterem dos dois lados. */
    public static BlockPos corner(int cell, BlockPos from, int height) {
        int cx = X0 + (cell % COLUMNS) * SIZE + SIZE / 2, cz = (cell / COLUMNS) * SIZE + SIZE / 2;
        return new BlockPos(cx + (from.getX() & 15), MIDDLE_Y - height / 2, cz + (from.getZ() & 15));
    }
}
