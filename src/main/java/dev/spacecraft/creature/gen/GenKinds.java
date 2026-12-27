package dev.spacecraft.creature.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;

/** Todas as especies montadas. As dos mundos fixos vem de creatures.json; as dos sorteados, de quem souber ler o id. */
public final class GenKinds {
    public static final List<String> BODIES = List.of("hopper", "strider", "plated_crawler", "serpent", "floater", "glider", "shoal_fish", "leviathan", "golem", "stalker",
            "tripod", "burrower", "sessile", "roller", "wisp", "swarm_mite", "quadruped", "bird", "squat", "crab", "snail", "long_fish");

    private static final Map<String, GenKind> FIXED = load();
    private static final Map<String, List<GenKind>> BY_WORLD = new LinkedHashMap<>();
    /** Sabe criar as especies de um mundo gerado; devolve lista vazia quando nao conhece o mundo. */
    public static volatile Function<String, List<GenKind>> maker = w -> List.of();

    static { for (GenKind k : FIXED.values()) BY_WORLD.computeIfAbsent(k.world(), w -> new ArrayList<>()).add(k); }

    private GenKinds() {}

    public static Iterable<GenKind> fixed() { return FIXED.values(); }

    public static List<GenKind> of(String world) {
        List<GenKind> l = BY_WORLD.get(world);
        return l != null ? l : maker.apply(world);
    }

    /** Id fixo ("brick_ox") ou, nos mundos gerados, "mundo/corpo". */
    @Nullable
    public static GenKind get(String id) {
        GenKind k = FIXED.get(id);
        int cut = id.lastIndexOf('/');
        // "mundo/corpo/2": o segundo bicho do mesmo corpo
        if (cut > 0 && cut == id.length() - 2 && Character.isDigit(id.charAt(cut + 1))) cut = id.lastIndexOf('/', cut - 1);
        if (k == null && cut > 0) for (GenKind g : of(id.substring(0, cut))) if (g.id().equals(id)) return g;
        return k;
    }

    private static Map<String, GenKind> load() {
        Map<String, GenKind> all = new LinkedHashMap<>();
        try (Reader in = new InputStreamReader(GenKinds.class.getResourceAsStream("/spacecraft/creatures.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                List<GenKind.Loot> loot = new ArrayList<>();
                for (JsonElement d : o.getAsJsonArray("drops")) {
                    JsonArray a = d.getAsJsonArray();
                    loot.add(new GenKind.Loot(a.get(0).getAsString(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsFloat()));
                }
                List<String> biomes = new ArrayList<>();
                if (o.has("biomes")) for (JsonElement b : o.getAsJsonArray("biomes")) biomes.add(b.getAsString());
                String body = text(o, "body");
                double g = o.get("gravity").getAsDouble();
                GenKind k = new GenKind(text(o, "id"), null, text(o, "world"), body, o.has("shape") ? text(o, "shape") : body, face(body, text(o, "head")), text(o, "back"),
                        text(o, "skin"), text(o, "pattern"), text(o, "niche"), text(o, "medium"), text(o, "behavior"), text(o, "attack"),
                        girth(body, o.get("width").getAsDouble(), o.get("height").getAsDouble()), stature(body, o.get("width").getAsDouble(), o.get("height").getAsDouble()), o.get("hp").getAsInt(), o.get("damage").getAsInt(),
                        o.has("speed") ? o.get("speed").getAsDouble() : GenKind.pace(body) * Math.pow(Math.max(0.15, Math.min(2, g)), -0.1), o.get("min").getAsInt(), o.get("max").getAsInt(), g,
                        colors(o.getAsJsonArray("colors")), o.has("night"), biomes, loot);
                all.put(k.id(), k);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all;
    }

    /** Nas fichas a largura das cobras e o comprimento delas; aqui vale a grossura. */
    static double girth(String body, double w, double h) { return body.equals("serpent") ? Math.min(w, h * 1.3) : w; }

    /** Caranguejo e sempre mais largo do que alto. */
    static double stature(String body, double w, double h) { return body.equals("crab") ? Math.min(h, w * 0.72) : h; }

    /** Agua-viva nao tem focinho: o pente de filtrar dela ja sao os tentaculos. */
    static String face(String body, String head) {
        if (body.equals("floater") && head.equals("filter_comb")) return "bare";
        // sem cabeca, uma cobra vira um cano
        return body.equals("serpent") && head.equals("bare") ? "soft_muzzle" : head;
    }

    private static Skin.Colors colors(JsonArray a) { return new Skin.Colors(hex(a, 0), hex(a, 1), hex(a, 2), hex(a, 3)); }
    private static int hex(JsonArray a, int i) { return Integer.parseInt(a.get(i).getAsString(), 16); }
    private static String text(JsonObject o, String k) { return o.get(k).getAsString(); }
}
