package dev.spacecraft.hangar;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/** Pecas trocaveis. Guardadas em parts.slots: {bow:"lance", wings:"feather", ...}; ausente = a primeira da lista. */
public final class Parts {
    public record Slot(String id, List<String> options) {}

    private static final List<Slot> UIRAPURU = List.of(
            new Slot("bow", List.of("lance", "ram", "drill", "cannon")),
            new Slot("wings", List.of("feather", "delta", "cargo", "sail")),
            new Slot("engines", List.of("twin", "trio", "nuclear", "ring")),
            new Slot("tail", List.of("fan", "fork", "streamer")),
            new Slot("spine", List.of("crest", "garden", "shield", "turret")),
            new Slot("belly", List.of("none", "booster")));
    /** Vagas de arma: a primeira opcao e a que vem de fabrica. */
    private static Slot gun(String first) { return arms("gun", first, "cannon", "laser", "tesla", "rail"); }
    private static Slot pod(String first) { return arms("pod", first, "missile", "swarm", "torpedo"); }
    private static Slot arms(String id, String first, String... all) {
        List<String> o = new java.util.ArrayList<>(List.of(first));
        for (String a : all) if (!a.equals(first)) o.add(a);
        if (!first.equals("none")) o.add("none");
        return new Slot(id, List.copyOf(o));
    }
    private static List<Slot> with(List<Slot> a, Slot... more) { List<Slot> o = new java.util.ArrayList<>(a); o.addAll(List.of(more)); return List.copyOf(o); }

    private static final Map<String, List<Slot>> SLOTS = Map.of("uirapuru", with(UIRAPURU, gun("none"), pod("none")), "swallow", List.of(gun("none"), pod("none")), "hawk", List.of(gun("laser"), pod("none")),
            "macaw", List.of(gun("none"), pod("none")), "harpy", List.of(gun("none"), pod("none")), "carcara", List.of(gun("cannon"), pod("missile")), "beija_flor", List.of(gun("none")));

    public static boolean weapon(String slot) { return slot.equals("gun") || slot.equals("pod"); }

    public static java.util.Set<String> ships() { return SLOTS.keySet(); }
    public static List<Slot> slots(String ship) { return SLOTS.getOrDefault(ship, List.of()); }

    public static String chosen(String ship, Slot s, CompoundTag parts) {
        String v = parts.getCompound("slots").getString(s.id);
        return v.equals("none") || s.options.contains(v) ? v : s.options.get(0);
    }
}
