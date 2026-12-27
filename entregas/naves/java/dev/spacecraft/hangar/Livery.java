package dev.spacecraft.hangar;

import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/** Pintura de uma nave. Campo null = a cor de fabrica daquela nave. */
public record Livery(Color hull, Color stripe, Color detail, Color.Light light, Pattern pattern) {
    /** Desenhos do casco; a ordem casa com PATTERNS do vox.py, um bit para cada, depois de PLAIN. */
    public enum Pattern {
        PLAIN, RACING, FEATHERS, JAGUAR, CHEVRON, DAZZLE, STARS, MARAJOARA, FADE;
        public int bit() { return this == PLAIN ? 0 : 1 << ordinal() - 1; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    private static <E extends Enum<E>> E get(CompoundTag t, String k, E[] all) {
        String s = t.getString(k);
        for (E e : all) if (e.name().equalsIgnoreCase(s)) return e;
        return null;
    }

    private static final Map<String, Livery> FACTORY = Map.of(
            "swallow", new Livery(Color.WHITE, Color.NAVY, Color.BLUE, Color.Light.CYAN, Pattern.PLAIN),
            "hawk", new Livery(Color.GRAY, Color.NAVY, Color.GOLD, Color.Light.CYAN, Pattern.PLAIN),
            "macaw", new Livery(Color.WHITE, Color.RED, Color.BLUE, Color.Light.AMBER, Pattern.PLAIN),
            "harpy", new Livery(Color.BLACK, Color.GRAY, Color.GOLD, Color.Light.WHITE, Pattern.PLAIN),
            "carcara", new Livery(Color.BROWN, Color.WHITE, Color.ORANGE, Color.Light.RED, Pattern.PLAIN),
            "beija_flor", new Livery(Color.GREEN, Color.PURPLE, Color.GOLD, Color.Light.PINK, Pattern.PLAIN),
            "uirapuru", new Livery(Color.BLACK, Color.RED, Color.GOLD, Color.Light.AMBER, Pattern.PLAIN));
    public static final Livery NONE = new Livery(null, null, null, null, Pattern.PLAIN);
    public static Livery factory(String ship) { return FACTORY.getOrDefault(ship, NONE); }

    public static Livery of(String ship, CompoundTag parts) {
        CompoundTag t = parts.getCompound("paint");
        Livery f = factory(ship);
        if (t.isEmpty()) return f;
        Pattern p = get(t, "pattern", Pattern.values());
        return new Livery(or(get(t, "hull", Color.values()), f.hull), or(get(t, "stripe", Color.values()), f.stripe), or(get(t, "detail", Color.values()), f.detail),
                or(get(t, "light", Color.Light.values()), f.light), p == null ? f.pattern : p);
    }

    private static <T> T or(T a, T b) { return a == null ? b : a; }

    private static void put(CompoundTag t, String k, Enum<?> e) { if (e != null) t.putString(k, e.name().toLowerCase(Locale.ROOT)); }

    /** Guarda so o que difere da fabrica. */
    void saveOver(String ship, CompoundTag parts) {
        Livery f = factory(ship);
        new Livery(hull == f.hull ? null : hull, stripe == f.stripe ? null : stripe, detail == f.detail ? null : detail, light == f.light ? null : light, pattern).save(parts);
    }

    public void save(CompoundTag parts) {
        CompoundTag t = new CompoundTag();
        put(t, "hull", hull);
        put(t, "stripe", stripe);
        put(t, "detail", detail);
        put(t, "light", light);
        if (pattern != Pattern.PLAIN) put(t, "pattern", pattern);
        if (t.isEmpty()) parts.remove("paint"); else parts.put("paint", t);
    }
}
