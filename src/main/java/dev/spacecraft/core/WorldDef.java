package dev.spacecraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Ficha de um mundo, lida de spacecraft/worlds/&lt;id&gt;.json. O JSON inteiro fica em {@link #json}. */
public final class WorldDef {
    private static final Map<String, WorldDef> CACHE = new ConcurrentHashMap<>();

    public final String id;
    public final JsonObject json;
    public final String namePt, nameEn;
    public final double gravity, pressure;
    public final boolean breathable, starsByDay;
    public final int dayTicks, baseY;
    public final int skyTop, skyHorizon, fog;
    /** Cores do poente perto do Sol; igual ao horizonte quando o mundo nao define. */
    public final int sunsetNear, sunsetFar;
    public final double fogEndBlocks;
    /** Do escuro ao claro. */
    public final int[] palette;

    private WorldDef(String id, JsonObject o) {
        this.id = id;
        this.json = o;
        JsonObject name = o.getAsJsonObject("name");
        namePt = name.get("pt").getAsString();
        nameEn = name.get("en").getAsString();
        gravity = num(o, "gravity", 1);
        dayTicks = (int) num(o, "day_ticks", 24000);
        JsonObject atm = o.has("atmosphere") ? o.getAsJsonObject("atmosphere") : new JsonObject();
        pressure = num(atm, "pressure", 0);
        breathable = atm.has("breathable") && atm.get("breathable").getAsBoolean();
        JsonObject terrain = o.has("terrain") ? o.getAsJsonObject("terrain") : new JsonObject();
        baseY = (int) num(terrain, "base_y", 70);
        JsonObject sky = o.has("sky") ? o.getAsJsonObject("sky") : new JsonObject();
        skyTop = color(sky, "top", 0x05060A);
        skyHorizon = color(sky, "horizon", skyTop);
        fog = color(sky, "fog", skyHorizon);
        fogEndBlocks = num(sky, "fog_end_chunks", 32) * 16;
        starsByDay = sky.has("stars_by_day") && sky.get("stars_by_day").getAsBoolean();
        int near = skyHorizon, far = skyHorizon;
        if (sky.has("sunset") && sky.get("sunset").isJsonArray() && sky.getAsJsonArray("sunset").size() > 0) {
            JsonArray s = sky.getAsJsonArray("sunset");
            near = hex(s.get(0).getAsString());
            far = hex(s.get(s.size() - 1).getAsString());
        }
        sunsetNear = near;
        sunsetFar = far;
        JsonArray p = o.has("palette") ? o.getAsJsonArray("palette") : new JsonArray();
        palette = new int[Math.max(1, p.size())];
        palette[0] = 0x808080;
        for (int i = 0; i < p.size(); i++) palette[i] = hex(p.get(i).getAsString());
    }

    /** Ficha feita na hora, para mundos sorteados. */
    static WorldDef of(String id, JsonObject o) { return new WorldDef(id, o); }

    /** Devolve null se nao houver ficha para o corpo (ele aparece no ceu, mas ainda nao tem chao). */
    public static WorldDef get(String id) {
        WorldDef d = CACHE.get(id);
        if (d != null) return d;
        try (var in = WorldDef.class.getResourceAsStream("/spacecraft/worlds/" + id + ".json")) {
            if (in == null) return null;
            d = new WorldDef(id, JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        CACHE.put(id, d);
        return d;
    }

    public static double num(JsonObject o, String k, double def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : def;
    }

    static int color(JsonObject o, String k, int def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? hex(o.get(k).getAsString()) : def;
    }

    public static int hex(String s) {
        return Integer.parseInt(s.replace("#", ""), 16);
    }
}
