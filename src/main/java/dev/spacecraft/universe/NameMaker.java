package dev.spacecraft.universe;

import java.util.List;
import java.util.Set;

/** Nomes pronunciáveis. Cada sistema usa uma família de sons, então os mundos dele combinam entre si. */
final class NameMaker {
    private final Catalog catalog;
    private final List<String> blocked;
    private final Range length;

    NameMaker(Catalog catalog) {
        this.catalog = catalog;
        this.blocked = catalog.names.strings("blocked");
        this.length = catalog.names.range("length");
    }

    Catalog.Family family(Seed seed) {
        return Pick.any(seed.with("family"), catalog.families, Catalog.Family::id);
    }

    /** Devolve um nome que ainda não está em taken, e o põe lá. */
    String unique(Seed seed, Catalog.Family family, Set<String> taken) {
        for (int attempt = 0; attempt < 500; attempt++) {
            String name = attempt(seed.with(attempt), family);
            if (accepted(name) && taken.add(name)) return name;
        }
        throw new IllegalStateException("Família de nomes pequena demais: " + family.id());
    }

    String catalogNumber(Seed seed) {
        String prefix = Pick.any(seed.with("prefix"), catalog.names.strings("catalog_prefix"), s -> s);
        return prefix + "-" + seed.intIn("number", new Range(100, 9999));
    }

    boolean accepted(String name) {
        if (!length.contains(name.length())) return false;
        String low = name.toLowerCase(java.util.Locale.ROOT);
        for (String b : blocked) if (low.contains(b)) return false;
        for (int i = 2; i < low.length(); i++) {
            if (low.charAt(i) == low.charAt(i - 1) && low.charAt(i) == low.charAt(i - 2)) return false;
            if (consonant(low, i) && consonant(low, i - 1) && consonant(low, i - 2) && i >= 3 && consonant(low, i - 3)) return false;
        }
        return true;
    }

    private static boolean consonant(String s, int i) {
        return "aeiouy".indexOf(s.charAt(i)) < 0;
    }

    private static String attempt(Seed seed, Catalog.Family f) {
        int count = seed.intIn("syllables", f.syllables());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count - 1; i++) {
            Seed s = seed.with("syllable").with(i);
            sb.append(one(s, "onset", f.onsets())).append(one(s, "vowel", f.vowels()));
            if (i < count - 2 || seed.chance("coda", 0.3)) sb.append(one(s, "coda", f.codas()));
        }
        if (sb.length() > 0 && !consonant(sb.toString(), sb.length() - 1)) sb.append(one(seed, "link", f.onsets()));
        sb.append(one(seed, "ending", f.endings()));
        sb.setCharAt(0, Character.toUpperCase(sb.charAt(0)));
        return sb.toString();
    }

    private static String one(Seed seed, String what, List<String> options) {
        return options.get((int) (seed.unit(what) * options.size()));
    }
}
