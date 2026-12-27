package dev.spacecraft.creature;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Avisos do que vem ai. Quem cria chuva de meteoros ou tempestade chama aqui antes, e os bichos que pressentem reagem:
 * a Cotovia de Vidro sobe em bando, o Caranguejo-Vela se enterra e o Corvo da Tempestade aparece com ela.
 */
public final class Omens {
    public enum Kind { METEORS, STORM }

    private record Omen(Kind kind, Vec3 at, double radius, long starts, long ends) {}
    private static final Map<Level, java.util.List<Omen>> ALL = new WeakHashMap<>();

    private Omens() {}

    /** in: ticks ate comecar; lasts: quanto dura. Chame com antecedencia: 1200 ticks para meteoros, 2400 para tempestade. */
    public static void announce(ServerLevel level, Kind kind, Vec3 at, double radius, int in, int lasts) {
        long now = level.getGameTime();
        ALL.computeIfAbsent(level, k -> new java.util.ArrayList<>()).add(new Omen(kind, at, radius, now + in, now + in + lasts));
    }

    /** Ja anunciado aqui e ainda nao terminou. */
    public static boolean coming(Level level, Kind kind, Vec3 at) { return find(level, kind, at, false); }
    /** Acontecendo agora aqui. */
    public static boolean now(Level level, Kind kind, Vec3 at) { return find(level, kind, at, true); }

    private static boolean find(Level level, Kind kind, Vec3 at, boolean started) {
        var l = ALL.get(level);
        if (l == null || l.isEmpty()) return false;
        long now = level.getGameTime();
        l.removeIf(o -> o.ends < now);
        for (Omen o : l) if (o.kind == kind && (!started || o.starts <= now) && o.at.subtract(at).horizontalDistance() < o.radius) return true;
        return false;
    }
}
