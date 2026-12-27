package dev.spacecraft.ship;

import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pinta o globo da Terra com os biomas de verdade em volta de onde a nave decolou. So consulta ruido, nao gera chunk. */
public final class EarthPainter {
    private static final int W = 512, H = 256, QUART_Y = 16;
    private record Key(ServerLevel level, int x, int z) {}
    private static Key lastKey;
    private static CompletableFuture<Net.Earth> last;

    public static void send(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Key k = new Key(l, p.getBlockX(), p.getBlockZ());
        if (lastKey == null || lastKey.level != l || Math.hypot(lastKey.x - k.x, lastKey.z - k.z) > 32) {
            lastKey = k;
            last = CompletableFuture.supplyAsync(() -> Net.Earth.of(paint(l, k.x, k.z)), Util.backgroundExecutor());
        }
        last.thenAcceptAsync(m -> { if (!p.hasDisconnected()) PacketDistributor.sendToPlayer(p, m); }, l.getServer());
    }

    private static int[] paint(ServerLevel l, int ax, int az) {
        double around = Universe.SOL.body("earth").circumference(), px = around / W;
        var source = l.getChunkSource().getGenerator().getBiomeSource();
        Climate.Sampler s = l.getChunkSource().randomState().sampler();
        int[] rgb = new int[W * H];
        double[] relief = new double[W * H];
        // a borda leste do mapa plano nao emenda com a oeste: as ultimas colunas misturam os dois lados
        for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
            double x = ax + (i + 0.5 - W / 2.0) * px;
            double seam = Math.max(0, (i - (W - 40)) / 40.0);
            if (seam > 0 && hash(i, j) < seam * seam * (3 - 2 * seam)) x -= around;
            int qx = (int) Math.floor(x) >> 2, qz = (int) Math.floor(az + (j + 0.5 - H / 2.0) * px) >> 2;
            Holder<Biome> b = source.getNoiseBiome(qx, QUART_Y, qz, s);
            var at = new DensityFunction.SinglePointContext(qx << 2, 64, qz << 2);
            // depth do clima cresce onde o terreno e alto
            relief[j * W + i] = s.depth().compute(at);
            rgb[j * W + i] = color(b, relief[j * W + i], qx, qz);
        }
        int[] out = new int[rgb.length];
        for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
            int k = j * W + i;
            double slope = relief[k] - relief[Math.max(0, j - 1) * W + Math.max(0, i - 1)];
            int c = rgb[k];
            boolean water = (c & 255) > (c >> 16 & 255) * 1.4 && (c & 255) > (c >> 8 & 255);
            out[k] = scale(c, water ? 1 + (hash(i, j) - 0.5) * 0.04 : 1 + Math.clamp(slope * 1.6, -0.2, 0.2) + (hash(i, j) - 0.5) * 0.1);
        }
        return out;
    }

    private static final Map<String, Integer> KNOWN = Map.ofEntries(Map.entry("desert", 0xDCCF9E), Map.entry("mushroom_fields", 0x8A7480), Map.entry("mangrove_swamp", 0x5C6E38),
            Map.entry("swamp", 0x55693C), Map.entry("cherry_grove", 0xE2A8C4), Map.entry("dark_forest", 0x39612A), Map.entry("beach", 0xDCD19C), Map.entry("stony_shore", 0x80827E),
            Map.entry("stony_peaks", 0x92948F), Map.entry("windswept_hills", 0x788A66), Map.entry("windswept_gravelly_hills", 0x85857C), Map.entry("sunflower_plains", 0x93B84A));

    private static int color(Holder<Biome> b, double relief, int x, int z) {
        String id = b.unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (b.is(BiomeTags.IS_DEEP_OCEAN)) return id.contains("frozen") ? 0xA8C4DC : id.contains("cold") ? 0x24449A : id.contains("lukewarm") ? 0x2A62BE : 0x2750AC;
        if (b.is(BiomeTags.IS_OCEAN)) return id.contains("frozen") ? 0xD8E6F2 : id.contains("cold") ? 0x3460BC : id.contains("warm") ? 0x3FA6D2 : 0x3B70D8;
        if (b.is(BiomeTags.IS_RIVER)) return id.contains("frozen") ? 0xC8DCF0 : 0x3F76E4;
        Integer k = KNOWN.get(id);
        if (k != null) return k;
        if (b.is(BiomeTags.IS_BADLANDS)) return (z + (int) (relief * 40) & 3) == 0 ? 0xD9A066 : 0xBF6A34;
        if (b.is(Tags.Biomes.IS_SNOWY) || b.value().getBaseTemperature() < 0.15F) return b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_FOREST) ? 0xB4C6BE : 0xEEF3F8;
        if (b.is(BiomeTags.IS_JUNGLE)) return 0x3B8A22;
        if (b.is(BiomeTags.IS_SAVANNA)) return 0xB0AA52;
        int grass = b.value().getGrassColor(x * 4.0, z * 4.0);
        // arvores escurecem o verde do capim
        return scale(grass, b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) ? 0.66 : 0.86);
    }

    private static int scale(int c, double k) {
        int r = (int) Math.clamp((c >> 16 & 255) * k, 0, 255), g = (int) Math.clamp((c >> 8 & 255) * k, 0, 255), b = (int) Math.clamp((c & 255) * k, 0, 255);
        return r << 16 | g << 8 | b;
    }

    private static double hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535.0;
    }
}
