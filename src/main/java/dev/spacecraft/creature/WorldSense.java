package dev.spacecraft.creature;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O que um bicho percebe do lugar onde esta. Todos os mundos dividem uma dimensao, entao tudo depende da posicao. */
public final class WorldSense {
    private WorldSense() {}

    /** Corpo cujo chao fica neste ponto; null na Terra e no espaco. */
    @Nullable
    public static Body body(Level level, double x, double z) {
        return level.dimension() == ModWorld.COSMOS ? Universe.surfaceAt(x, z) : null;
    }

    /** Gravidade em multiplos da Terra. */
    public static double gravity(Level level, double x, double z) {
        if (level.dimension() != ModWorld.COSMOS) return 1;
        Body b = Universe.surfaceAt(x, z);
        return b == null ? 0 : b.gravity();
    }

    public static double pressure(Level level, double x, double z) {
        if (level.dimension() != ModWorld.COSMOS) return 1;
        Body b = Universe.surfaceAt(x, z);
        return b == null ? 0 : b.pressure();
    }

    /** Seno da altura do Sol no ceu: 1 a pino, 0 no horizonte, negativo de noite. Mesma conta de Frames.spin. */
    public static double sun(Level level, double x, double z) {
        Body b = body(level, x, z);
        if (b == null) return Math.cos(2 * Math.PI * level.getTimeOfDay(1));
        double lon = (x - b.originX()) / b.circumference(), lat = (z - b.originZ()) / b.surfaceRadius();
        return Math.cos(lat) * Math.cos(2 * Math.PI * (Frames.celestial(level.getDayTime(), b.dayTicks()) + lon));
    }

    /** Verdadeiro no bioma pedido (id do JSON do mundo). Enquanto o mundo so tem o bioma "space", vale qualquer lugar. */
    public static boolean inBiome(LevelReader level, BlockPos pos, String... ids) {
        if (ids.length == 0) return true;
        String here = level.getBiome(pos).unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (here.equals("space")) return true;
        for (String s : ids) if (s.equals(here)) return true;
        return false;
    }

    /** Altura exata do chao perto de y, com espaco livre em cima; NaN se nao houver ou se o chunk nao estiver pronto. */
    public static double ground(Level level, double x, double y, double z, int up, int down) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(y);
        if (!level.hasChunkAt(p.set(bx, by, bz))) return Double.NaN;
        boolean free = level.getBlockState(p.set(bx, by + up + 1, bz)).getCollisionShape(level, p).isEmpty();
        for (int i = by + up; i >= by - down && i >= level.getMinBuildHeight(); i--) {
            p.set(bx, i, bz);
            VoxelShape s = level.getBlockState(p).getCollisionShape(level, p);
            if (!s.isEmpty() && free) return level.getFluidState(p.above()).isEmpty() ? i + s.max(net.minecraft.core.Direction.Axis.Y) : Double.NaN;
            free = s.isEmpty();
        }
        return Double.NaN;
    }

    /** Face de baixo do teto acima de y, ate max blocos; NaN se for ceu aberto. */
    public static double ceiling(Level level, double x, double y, double z, int max) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(y);
        if (!level.hasChunkAt(p.set(bx, by, bz))) return Double.NaN;
        for (int i = by; i <= by + max && i < level.getMaxBuildHeight(); i++)
            if (level.getBlockState(p.set(bx, i, bz)).isCollisionShapeFullBlock(level, p)) return i;
        return Double.NaN;
    }
}
