package dev.spacecraft.ship;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Frames;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.ModList;

/**
 * Ficha de uma nave, lida de spacecraft/ships/&lt;id&gt;.json. O voo so conhece isto: medidas em blocos, velocidade de cruzeiro em
 * unidades do espaco, e massa, empuxo e giro em relacao a Pardal, que vale 1.
 */
public record ShipSpec(String id, String kind, double width, double height, double pivot, double eyeX, double eyeY, double eyeZ, double draft, int seats, int cargo,
                       double mass, double thrust, double turn, double cruise, double lowSpeed, double camera, double ignite, double ceiling, double fuel, String sound,
                       List<Nozzle> main, List<Nozzle> vertical, JsonObject json) {
    /** Boca de motor a partir do pivo, em blocos. */
    public record Nozzle(float x, float y, float z, float radius) {}

    public static final Map<String, ShipSpec> ALL = load();
    /** Ficha crua e pecas montadas para ficha final, igual nos dois lados. Quem cria pecas troca esta funcao. */
    public static BiFunction<ShipSpec, CompoundTag, ShipSpec> stats = (s, parts) -> s;

    public static ShipSpec of(String id) {
        ShipSpec s = ALL.get(id);
        if (s == null) throw new IllegalArgumentException("nave sem ficha: " + id);
        return s;
    }

    /** Quanto a nave acelera em relacao a Pardal. */
    public double agility() { return thrust / Math.max(0.05, mass); }
    /** Velocidade maxima no ceu, em blocos por segundo. */
    public double highSpeed() { return Math.max(lowSpeed, cruise * Frames.SCALE); }
    /** Aviao: nao passa do teto nem vai ao espaco. */
    public boolean aircraft() { return ceiling > 0; }

    /** Copia com o voo mudado por pecas ou avarias. */
    public ShipSpec with(double mass, double thrust, double turn, double cruise, double lowSpeed, double fuel, int cargo) {
        return new ShipSpec(id, kind, width, height, pivot, eyeX, eyeY, eyeZ, draft, seats, cargo, mass, thrust, turn, cruise, lowSpeed, camera, ignite, ceiling, fuel, sound, main, vertical, json);
    }

    /** Copia com outras medidas, para naves montadas bloco a bloco. */
    public ShipSpec sized(double width, double height, double pivot, double eyeX, double eyeY, double eyeZ, double draft, double camera, int seats) {
        return new ShipSpec(id, kind, width, height, pivot, eyeX, eyeY, eyeZ, draft, seats, cargo, mass, thrust, turn, cruise, lowSpeed, camera, ignite, ceiling, fuel, sound, main, vertical, json);
    }

    private static Map<String, ShipSpec> load() {
        Map<String, ShipSpec> all = new LinkedHashMap<>();
        Path dir = ModList.get().getModFileById(SpaceCraft.ID).getFile().findResource("spacecraft", "ships");
        try (var files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String id = f.getFileName().toString().replace(".json", "");
                all.put(id, read(id, JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return Collections.unmodifiableMap(all);
    }

    private static ShipSpec read(String id, JsonObject o) {
        double pivot = num(o, "pivot", 1.6), cruise = num(o, "cruise", 20);
        JsonArray eye = o.has("eye") ? o.getAsJsonArray("eye") : null;
        List<Nozzle> main = new ArrayList<>(), vertical = new ArrayList<>();
        if (o.has("nozzles")) {
            JsonObject n = o.getAsJsonObject("nozzles");
            nozzles(n, "main", main);
            nozzles(n, "vertical", vertical);
        }
        String kind = o.has("kind") ? o.get("kind").getAsString() : "spaceship";
        return new ShipSpec(id, kind, num(o, "width", 4), num(o, "height", 3), pivot,
                eye == null ? 0 : eye.get(0).getAsDouble(), eye == null ? 1 : eye.get(1).getAsDouble(), eye == null ? 0 : eye.get(2).getAsDouble(),
                num(o, "draft", 0.7), (int) num(o, "seats", 1), (int) num(o, "cargo", 0), num(o, "mass", 1), num(o, "thrust", 1), num(o, "turn", 1), cruise,
                num(o, "low_speed", 42), num(o, "camera", 11), num(o, "ignite", 5), num(o, "ceiling", kind.equals("aircraft") ? 400 : 0), num(o, "fuel", 8000),
                o.has("sound") ? o.get("sound").getAsString() : "ship.sparrow", List.copyOf(main), List.copyOf(vertical), o);
    }

    private static void nozzles(JsonObject o, String key, List<Nozzle> to) {
        if (o.has(key)) for (var e : o.getAsJsonArray(key)) {
            JsonArray a = e.getAsJsonArray();
            to.add(new Nozzle(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()));
        }
    }

    private static double num(JsonObject o, String key, double or) { return o.has(key) ? o.get(key).getAsDouble() : or; }
}
