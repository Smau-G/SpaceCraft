package dev.spacecraft.world;

import com.mojang.serialization.MapCodec;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Provisorio: vazio no espaco, pedra lisa nas superficies. */
public final class CosmosGenerator extends ChunkGenerator {
    public static final MapCodec<CosmosGenerator> CODEC =
            BiomeSource.CODEC.fieldOf("biome_source").xmap(CosmosGenerator::new, g -> g.biomeSource);

    public CosmosGenerator(BiomeSource source) { super(source); }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        Body body = Universe.surfaceAt(x0, z0);
        if (body == null) return CompletableFuture.completedFuture(chunk);
        return CompletableFuture.supplyAsync(() -> {
            Surface s = Surface.of(body);
            BlockState stone = Blocks.STONE.defaultBlockState();
            Heightmap a = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), b = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int h = s.height(x0 + x - body.originX(), z0 + z - body.originZ());
                for (int y = getMinY(); y <= h; y++) {
                    chunk.setBlockState(p.set(x, y, z), stone, false);
                    a.update(x, y, z, stone);
                    b.update(x, y, z, stone);
                }
            }
            return chunk;
        }, net.minecraft.Util.backgroundExecutor());
    }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Body b = Universe.surfaceAt(x, z);
        return b == null ? level.getMinBuildHeight() : Surface.of(b).height(x - b.originX(), z - b.originZ()) + 1;
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) { return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]); }
    @Override public void applyCarvers(WorldGenRegion r, long s, RandomState rs, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving st) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager m, RandomState rs, ChunkAccess c) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return 384; }
    @Override public int getSeaLevel() { return -64; }
    @Override public int getMinY() { return -64; }
    @Override public void addDebugScreenInfo(List<String> out, RandomState random, BlockPos pos) {}
}
