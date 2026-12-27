package dev.spacecraft.hangar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.spacecraft.hangar.Livery;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Colore a textura de materiais de uma malha com a pintura escolhida. Cada par malha + pintura vira uma textura guardada. */
public final class Paint {
    public record Skin(ResourceLocation solid, ResourceLocation glow) {}
    private record Key(String mesh, Livery livery, int soot) {}

    private static final Map<Key, Skin> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Key, Skin> e) {
            if (size() <= 96) return false;
            release(e.getValue());
            return true;
        }
    };
    private static final Map<String, NativeImage> SOURCE = new HashMap<>();
    private static int[][] ramps;
    private static int count;
    private static final int HULL = 1, STRIPE = 2, DETAIL = 3, LIGHT = 12, GLASS = 19;

    private static void release(Skin s) {
        var tm = Minecraft.getInstance().getTextureManager();
        tm.release(s.solid);
        tm.release(s.glow);
    }

    public static void clear() {
        CACHE.values().forEach(Paint::release);
        CACHE.clear();
        SOURCE.values().forEach(NativeImage::close);
        SOURCE.clear();
        ramps = null;
    }

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("spacecraft", path); }

    static int[][] ramps() {
        if (ramps != null) return ramps;
        try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(id("ships/materials.json"))) {
            JsonArray a = JsonParser.parseReader(r).getAsJsonArray();
            int[][] o = new int[a.size()][];
            for (int i = 0; i < o.length; i++) {
                JsonObject m = a.get(i).getAsJsonObject();
                JsonArray c = m.getAsJsonArray("ramp");
                o[i] = new int[c.size()];
                int k = 0;
                for (JsonElement e : c) o[i][k++] = Integer.parseInt(e.getAsString(), 16);
            }
            return ramps = o;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private static NativeImage source(String mesh) {
        NativeImage had = SOURCE.get(mesh);
        if (had != null) return had;
        NativeImage n = read(mesh);
        SOURCE.put(mesh, n);
        return n;
    }

    private static NativeImage read(String k) {
            var res = Minecraft.getInstance().getResourceManager().getResource(id("ships/" + k + ".png"));
            // peca sem casco pintavel nao tem arquivo de desenho
            if (res.isEmpty() && k.endsWith(".pattern")) return new NativeImage(source(k.substring(0, k.length() - 8)).getWidth(), source(k.substring(0, k.length() - 8)).getHeight(), true);
            try (InputStream in = res.orElseThrow().open()) { return NativeImage.read(in); }
            catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /** Fuligem em manchas, com miolo preto e brasa nas mais fundas. Devolve quantos tons escurecer; 99 = buraco. */
    private static int burn(int x, int y, int soot) {
        if (soot == 0) return 0;
        // duas ondas de ruido suave, em celulas de 11 e 5 pontos
        float n = noise(x / 11F, y / 11F, 7) * 0.7F + noise(x / 5F, y / 5F, 19) * 0.3F, edge = 0.80F - soot * 0.105F;
        if (n < edge) return 0;
        return n > edge + 0.17F ? 99 : n > edge + 0.08F ? 4 : 2;
    }
    private static float noise(float x, float y, int seed) {
        int a = (int) Math.floor(x), b = (int) Math.floor(y);
        float u = x - a, v = y - b;
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        return (rnd(a, b, seed) * (1 - u) + rnd(a + 1, b, seed) * u) * (1 - v) + (rnd(a, b + 1, seed) * (1 - u) + rnd(a + 1, b + 1, seed) * u) * v;
    }
    private static float rnd(int a, int b, int s) { int h = a * 374761393 + b * 668265263 + s * 1274126177; h = (h ^ h >>> 13) * 1274126177; return (h >>> 8 & 0xFFFF) / 65535F; }

    public static Skin of(String mesh, Livery l) { return of(mesh, l, 0); }
    public static Skin of(String mesh, Livery l, int soot) {
        return CACHE.computeIfAbsent(new Key(mesh, l, soot), k -> {
            NativeImage src = source(mesh);
            int w = src.getWidth(), h = src.getHeight();
            NativeImage solid = new NativeImage(w, h, true), glow = new NativeImage(w, h, true);
            int[][] r = ramps().clone();
            int bit = l.pattern().bit();
            NativeImage pat = bit == 0 ? null : source(mesh + ".pattern");
            if (l.hull() != null) r[HULL] = l.hull().hull;
            if (l.stripe() != null) r[STRIPE] = l.stripe().trim;
            if (l.detail() != null) r[DETAIL] = l.detail().trim;
            if (l.light() != null) r[LIGHT] = l.light().ramp;
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int p = src.getPixelRGBA(x, y); // ABGR
                if ((p >>> 24) == 0) continue;
                int m = p & 255, tone = p >> 8 & 255;
                // o desenho troca a cor do casco pela da faixa, mantendo luz e sombra
                if (m == HULL && pat != null && (pat.getPixelRGBA(x, y) & bit) != 0) { m = STRIPE; tone++; }
                int black = burn(x, y, soot);
                if (black == 99) {
                    boolean ember = m != GLASS && rnd(x, y, 3) > 0.94F;
                    solid.setPixelRGBA(x, y, m == GLASS ? 0xD0181414 : ember ? 0xFF2A5CE0 : rnd(x, y, 5) > 0.7F ? 0xFF2C2626 : 0xFF1A1616);
                    if (ember) glow.setPixelRGBA(x, y, 0xFF10308C);
                    continue;
                }
                tone += black;
                int[] ramp = r[m];
                int c = ramp[Math.min(ramp.length - 1, tone)];
                int abgr = 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255;
                if (m == GLASS) abgr = abgr & 0xFFFFFF | ((p >> 8 & 255) < 2 ? 0xB0000000 : 0x58000000);
                solid.setPixelRGBA(x, y, abgr);
                if ((p >> 16 & 255) > 0) {
                    // o brilho soma por cima da cor: dois tons abaixo, senao tudo vira branco
                    int g = ramp[Math.min(ramp.length - 1, tone + 2)];
                    glow.setPixelRGBA(x, y, 0xFF000000 | (g & 255) << 16 | g & 0xFF00 | g >> 16 & 255);
                }
            }
            var tm = Minecraft.getInstance().getTextureManager();
            String n = "dynamic/ship_" + count++;
            ResourceLocation a = id(n), b = id(n + "_glow");
            tm.register(a, new DynamicTexture(solid));
            tm.register(b, new DynamicTexture(glow));
            return new Skin(a, b);
        });
    }
}
