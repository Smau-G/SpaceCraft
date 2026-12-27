package dev.spacecraft.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.WorldDef;
import dev.spacecraft.core.terrain.Terrain;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Bioma do cosmos: vazio fora dos mundos, e em cada mundo o que o relevo dele disser. Nao varia com a altura. */
public final class CosmosBiomes extends BiomeSource {
    public static final MapCodec<CosmosBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(RegistryOps.<Biome, CosmosBiomes>retrieveGetter(Registries.BIOME))
            .apply(i, i.stable(CosmosBiomes::new)));

    private final Holder<Biome> space;
    private final Map<String, Holder<Biome>> biomes = new HashMap<>();
    /** Ultimo bloco de 4x4 colunas consultado por este processo: o jogo pede o mesmo x,z para cada altura. */
    private record Memo(long[] key, Holder<Biome>[] value) {}
    @SuppressWarnings("unchecked")
    private final ThreadLocal<Memo> memo = ThreadLocal.withInitial(() -> new Memo(new long[256], new Holder[256]));

    CosmosBiomes(HolderGetter<Biome> lookup) {
        space = lookup.getOrThrow(ResourceKey.create(Registries.BIOME, SpaceCraft.id("space")));
        for (String w : ModBlocks.WORLDS) for (var e : WorldDef.get(w).json.getAsJsonArray("biomes")) {
            String id = e.getAsJsonObject().get("id").getAsString();
            biomes.put(id, lookup.getOrThrow(ResourceKey.create(Registries.BIOME, SpaceCraft.id(id))));
        }
        try (var in = new java.io.InputStreamReader(CosmosBiomes.class.getResourceAsStream("/spacecraft/generated_biomes.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (var e : com.google.gson.JsonParser.parseReader(in).getAsJsonArray()) biomes.put(e.getAsString(), lookup.getOrThrow(ResourceKey.create(Registries.BIOME, SpaceCraft.id(e.getAsString()))));
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return Stream.concat(Stream.of(space), biomes.values().stream()); }

    @Override public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler s) {
        if (qz < 0) return space;
        Memo m = memo.get();
        int i = (qx & 15) << 4 | qz & 15;
        long k = (long) qx << 32 ^ qz & 0xFFFFFFFFL;
        if (m.value[i] != null && m.key[i] == k) return m.value[i];
        m.key[i] = k;
        return m.value[i] = find(qx * 4 + 2, qz * 4 + 2);
    }

    private Holder<Biome> find(int x, int z) {
        Body b = Universe.surfaceAt(x, z);
        if (b == null || !(Surface.of(b) instanceof Terrain t)) return space;
        return biomes.getOrDefault(t.biomes.get(t.biome(x - b.originX(), z - b.originZ())), space);
    }
}
