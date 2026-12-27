package dev.spacecraft.life.env;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Onde da para respirar. As salas existem so no servidor; o cliente recebe o resultado pronto em {@link Vitals}. */
public final class Air {
    /** Teto de blocos conferidos por tick no servidor inteiro, por mundo. */
    private static final int BUDGET = 2048;
    private static final Map<Level, Zones> ZONES = new WeakHashMap<>();

    private static final class Zones {
        final List<AirZone> list = new ArrayList<>();
        long tick;
        int left;
    }

    private Air() {}

    private static Zones zones(Level level) { return ZONES.computeIfAbsent(level, l -> new Zones()); }

    public static void add(Level level, AirZone z) { zones(level).list.add(z); }
    public static void remove(Level level, AirZone z) { zones(level).list.remove(z); }

    /** Quanto a sala ainda pode conferir neste tick. */
    public static int takeBudget(Level level, int want) {
        Zones z = zones(level);
        if (z.tick != level.getGameTime()) { z.tick = level.getGameTime(); z.left = BUDGET; }
        int n = Math.min(want, z.left);
        z.left -= n;
        return n;
    }

    public static void touched(Level level, BlockPos pos) {
        Zones z = ZONES.get(level);
        if (z == null) return;
        for (AirZone a : z.list) a.touched(pos, level.getGameTime());
    }

    /** A sala com mais ar neste ponto, ou null. */
    public static AirZone zoneAt(Level level, BlockPos pos) {
        Zones z = ZONES.get(level);
        if (z == null) return null;
        AirZone best = null;
        for (AirZone a : z.list) if (a.contains(pos) && (best == null || a.pressure > best.pressure)) best = a;
        return best;
    }

    /** Todas as salas deste ponto: dois distribuidores podem dividir a mesma. */
    public static List<AirZone> zonesAt(Level level, BlockPos pos) {
        Zones z = ZONES.get(level);
        if (z == null) return List.of();
        List<AirZone> out = new ArrayList<>(1);
        for (AirZone a : z.list) if (a.contains(pos)) out.add(a);
        return out;
    }

    /** A sala vazando cujo furo esta mais perto, ate range blocos; null se nao houver. */
    public static AirZone leakNear(Level level, BlockPos pos, double range) {
        Zones z = ZONES.get(level);
        if (z == null) return null;
        AirZone best = null;
        double bd = range * range;
        for (AirZone a : z.list) {
            if (a.leak() == null || a.leak().distSqr(pos) > bd) continue;
            bd = a.leak().distSqr(pos);
            best = a;
        }
        return best;
    }

    /** Da para respirar neste ponto sem traje: ar do planeta ou sala vedada. */
    public static boolean breathable(Level level, BlockPos pos) {
        AirZone z = zoneAt(level, pos);
        if (z != null && z.pressure >= AirZone.BREATHABLE) return true;
        // Fora do cosmos so o ceu muito alto da Terra e rarefeito.
        if (level.dimension() != ModWorld.COSMOS && pos.getY() < 384) return true;
        return Climate.at(level, pos).breathable();
    }

    /**
     * Quem esta dentro de uma nave, sonda tripulada etc. tem ar e temperatura boa.
     * Vale por 40 ticks: a nave chama de novo enquanto a pessoa estiver nela.
     */
    public static void addShelter(Entity e) { e.setData(LifeContent.SHELTER, e.level().getGameTime() + 40); }

    public static boolean sheltered(Entity e) {
        return e.hasData(LifeContent.SHELTER) && e.getData(LifeContent.SHELTER) > e.level().getGameTime();
    }
}
