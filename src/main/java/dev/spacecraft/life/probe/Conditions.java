package dev.spacecraft.life.probe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.WorldDef;
import dev.spacecraft.life.env.Climate;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** O que se sabe de um mundo: ar, clima, minerais, formacoes e o que isso faz com a vida. Vem da ficha do mundo. */
public record Conditions(String id, JsonObject json) {
    private static final Map<String, JsonObject> SHEETS = new ConcurrentHashMap<>();
    private static final JsonObject NONE = new JsonObject();

    /** Mundo sob os pes, ou null no espaco aberto. */
    public static Conditions at(Level l, BlockPos p) {
        Body b = Climate.at(l, p).body();
        return b == null ? null : of(b.id);
    }

    public static Conditions of(String id) {
        // Mundo gerado depende da semente do mapa: a ficha vem do proprio corpo, e nao fica guardada aqui.
        if (id.startsWith("gen/")) { Body b = Universe.body(id); return b == null || b.def == null ? null : new Conditions(id, b.def.json); }
        JsonObject o = SHEETS.computeIfAbsent(id, i -> {
            try (var in = Conditions.class.getResourceAsStream("/spacecraft/conditions/" + i + ".json")) {
                if (in != null) return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            WorldDef d = WorldDef.get(i);
            return d == null ? NONE : d.json;
        });
        return o == NONE ? null : new Conditions(id, o);
    }

    private JsonObject part(String k) { return json.has(k) && json.get(k).isJsonObject() ? json.getAsJsonObject(k) : new JsonObject(); }
    private List<String> list(String k) {
        JsonElement at = part("conditions").has(k) ? part("conditions").get(k) : json.get(k.equals("minerals") ? "ores" : k);
        if (!(at instanceof JsonArray a)) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonElement e : a) {
            JsonElement v = e instanceof JsonObject o ? o.get(o.has("drops") ? "drops" : "id") : e;
            if (v != null && v.isJsonPrimitive() && !out.contains(v.getAsString())) out.add(v.getAsString());
        }
        return out;
    }

    public double number(String part, String k) { return WorldDef.num(part == null ? json : part(part), k, 0); }
    public boolean breathable() { return part("atmosphere").has("breathable") && part("atmosphere").get("breathable").getAsBoolean(); }

    public MutableComponent name() {
        String k = "body.spacecraft." + id;
        if (Language.getInstance().has(k)) return Component.translatable(k);
        JsonObject n = part("name");
        String lang = Component.translatable("gui.spacecraft.lang").getString();
        return Component.literal(n.has(lang) ? n.get(lang).getAsString() : id);
    }

    /** Gas e porcentagem, do maior para o menor. */
    public List<Component> gases() {
        List<Component> out = new ArrayList<>();
        part(part("atmosphere").has("gases") ? "atmosphere" : "conditions").entrySet().stream().filter(e -> e.getKey().equals("gases")).flatMap(e -> e.getValue().getAsJsonObject().entrySet().stream())
                .sorted((a, b) -> Double.compare(b.getValue().getAsDouble(), a.getValue().getAsDouble()))
                .forEach(e -> out.add(name("gas", e.getKey()).append(" " + Dial.number(e.getValue().getAsDouble()).getString() + "%")));
        return out;
    }

    public List<Component> minerals() {
        List<Component> out = new ArrayList<>();
        for (String m : list("minerals")) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(m.contains(":") ? m : "spacecraft:" + m));
            if (item != Items.AIR) out.add(item.getDescription());
        }
        return out;
    }

    public List<Component> formations() { return list("formations").stream().map(f -> (Component) name("formation", f)).toList(); }
    public List<Component> life() { return list("life").stream().map(f -> (Component) name("life", f)).toList(); }

    private static MutableComponent name(String kind, String id) { return Component.translatableWithFallback("conditions.spacecraft." + kind + "." + id, id); }
}
