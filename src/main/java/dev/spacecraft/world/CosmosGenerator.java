package dev.spacecraft.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.MapCodec;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.WorldDef;
import dev.spacecraft.core.terrain.Terrain;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Levanta o chao de cada mundo a partir do {@link Terrain} dele; o espaco fica vazio. */
public final class CosmosGenerator extends ChunkGenerator {
    public static final MapCodec<CosmosGenerator> CODEC =
            BiomeSource.CODEC.fieldOf("biome_source").xmap(CosmosGenerator::new, g -> g.biomeSource);
    /** Tempo gasto em fillFromNoise e chunks feitos, para medir. */
    public static final AtomicLong NANOS = new AtomicLong(), CHUNKS = new AtomicLong();
    private static final int MIN = Terrain.MIN_Y, H = 384;
    private static final ConcurrentHashMap<Body, Palette> PALETTES = new ConcurrentHashMap<>();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), BEDROCK = Blocks.BEDROCK.defaultBlockState();

    private record Ore(BlockState state, BlockState host, int lo, int hi, int vein, int count, int biome) {}

    /** Estados de bloco de um mundo, na ordem dos indices do Terrain, e os minerios da ficha. */
    private record Palette(BlockState[] states, Ore[] ores) {
        static Palette of(Terrain t) {
            BlockState[] s = t.blocks.stream().map(Palette::parse).toArray(BlockState[]::new);
            List<Ore> ores = new ArrayList<>();
            for (JsonElement e : t.body.def.json.getAsJsonArray("ores")) {
                JsonObject o = e.getAsJsonObject();
                var y = o.getAsJsonArray("y");
                String on = "spacecraft:" + o.get("host").getAsString();
                if (!t.body.def.json.getAsJsonArray("blocks").asList().stream().anyMatch(x -> on.endsWith(":" + x.getAsJsonObject().get("id").getAsString()))) continue;
                BlockState host = parse("spacecraft:" + o.get("host").getAsString());
                ores.add(new Ore(parse("spacecraft:" + o.get("block").getAsString()), host, y.get(0).getAsInt(), y.get(1).getAsInt(),
                        (int) WorldDef.num(o, "vein", 6), (int) WorldDef.num(o, "per_chunk", 4),
                        o.has("only_biome") ? t.biomes.indexOf(o.get("only_biome").getAsString()) : -1));
            }
            // nos sorteados o minerio pode nascer em qualquer rocha do mundo
            return new Palette(s, ores.toArray(Ore[]::new));
        }
        static BlockState parse(String s) {
            try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState(); }
            catch (CommandSyntaxException e) { throw new IllegalStateException("bloco desconhecido no relevo: " + s, e); }
        }
    }

    public CosmosGenerator(BiomeSource source) { super(source); }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        Body body = Universe.surfaceAt(chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ());
        if (body == null) return CompletableFuture.completedFuture(chunk);
        return CompletableFuture.supplyAsync(() -> {
            // criar o relevo pela primeira vez leva alguns milissegundos e nao entra na media
            if (!(Surface.of(body) instanceof Terrain t)) return chunk;
            Palette p = PALETTES.computeIfAbsent(body, b -> Palette.of(t));
            long start = System.nanoTime();
            fill(chunk, t, p);
            NANOS.addAndGet(System.nanoTime() - start);
            CHUNKS.incrementAndGet();
            return chunk;
        }, net.minecraft.Util.backgroundExecutor());
    }

    private static void fill(ChunkAccess chunk, Terrain t, Palette p) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), ox = (int) Math.floor(t.body.originX()), oz = (int) Math.floor(t.body.originZ());
        int dx0 = x0 - ox, dz0 = z0 - oz;
        Terrain.Column[] cols = t.chunk(dx0, dz0);
        BlockState[] g = new BlockState[H * 256];
        int max = 0;
        for (int i = 0; i < 256; i++) {
            Terrain.Column c = cols[i];
            max = Math.max(max, c.top - MIN);
            for (int y = MIN; y <= c.top; y++) {
                int b = t.block(c, y);
                if (b != Terrain.AIR) g[(y - MIN) << 8 | i] = b == Terrain.BEDROCK ? BEDROCK : p.states[b];
            }
        }
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) ores(g, cols, p, x0 >> 4, z0 >> 4, i, j, t.body.seed);

        if (t.seaBlock() != Terrain.AIR) {
            BlockState w = p.states[t.seaBlock()];
            for (int i = 0; i < 256; i++) for (int y = cols[i].top + 1; y <= t.sea(); y++) g[(y - MIN) << 8 | i] = w;
            max = Math.max(max, t.sea() - MIN);
        }
        Grid sink = new Grid(dx0, dz0, g, p.states);
        t.features(sink);
        max = Math.max(max, sink.max);

        List<Terrain.Boulder> rocks = new ArrayList<>();
        t.boulders(dx0 - 5, dz0 - 5, dx0 + 20, dz0 + 20, rocks);
        for (var b : rocks) max = Math.max(max, boulder(g, b, dx0, dz0, p.states[b.block()]));
        List<int[]> singles = new ArrayList<>();
        t.singles(dx0, dz0, dx0 + 15, dz0 + 15, singles);
        for (int[] s : singles) if (s[1] > MIN && s[0] >= dx0 && s[0] < dx0 + 16 && s[2] >= dz0 && s[2] < dz0 + 16)
            g[(s[1] - MIN) << 8 | (s[2] - dz0) << 4 | s[0] - dx0] = p.states[s[3]];

        // direto nas secoes: evita o caminho lento de setBlockState do chunk
        for (int s = 0; s <= max >> 4; s++) {
            LevelChunkSection sec = chunk.getSection(s);
            sec.acquire();
            try {
                for (int y = 0; y < 16; y++) for (int i = 0; i < 256; i++) {
                    BlockState b = g[(s << 4 | y) << 8 | i];
                    if (b != null) sec.setBlockState(i & 15, y, i >> 4, b, false);
                }
            } finally { sec.release(); }
        }
        Heightmap a = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), b = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        for (int i = 0; i < 256; i++) {
            int y = max;
            while (y > 0 && g[y << 8 | i] == null) y--;
            a.update(i & 15, y + MIN, i >> 4, g[y << 8 | i]);
            b.update(i & 15, y + MIN, i >> 4, g[y << 8 | i]);
        }
    }

    private static final class Grid implements dev.spacecraft.core.terrain.Sink {
        private final int x0, z0;
        private final BlockState[] g, states;
        int max;
        Grid(int x0, int z0, BlockState[] g, BlockState[] states) { this.x0 = x0; this.z0 = z0; this.g = g; this.states = states; }
        @Override public int x0() { return x0; }
        @Override public int z0() { return z0; }
        @Override public int size() { return 16; }
        private int at(int x, int y, int z) { return x < x0 || z < z0 || x > x0 + 15 || z > z0 + 15 || y <= MIN || y >= MIN + H ? -1 : (y - MIN) << 8 | (z - z0) << 4 | x - x0; }
        @Override public void set(int x, int y, int z, int b) {
            int i = at(x, y, z);
            if (i < 0) return;
            g[i] = b == Terrain.AIR ? null : states[b];
            if (b != Terrain.AIR) max = Math.max(max, y - MIN);
        }
        @Override public boolean empty(int x, int y, int z) { int i = at(x, y, z); return i >= 0 && g[i] == null; }
    }

    /** Veios que nascem no chunk vizinho (i, j) e alcancam este; cada chunk sorteia sempre os mesmos. */
    private static void ores(BlockState[] g, Terrain.Column[] cols, Palette p, int cx, int cz, int i, int j, long seed) {
        long r = mix(seed ^ (cx + i) * 341873128712L ^ (cz + j) * 132897987541L);
        for (Ore o : p.ores) for (int n = 0; n < o.count; n++) {
            r = mix(r);
            double x = i * 16 + (r & 15), z = j * 16 + (r >> 4 & 15), y = o.lo + (r >>> 8 & 0xFFFF) / 65536.0 * (o.hi - o.lo), a = (r >>> 24 & 0xFFF) / 4096.0 * 6.283;
            // fio curto de bolinhas: volume total perto de "vein" blocos
            double len = Math.cbrt(o.vein) * 1.15, rad = Math.sqrt(o.vein / (Math.PI * (len * 0.8 + 0.6))) + 0.12, dx = Math.cos(a), dz = Math.sin(a), dy = ((r >>> 36 & 255) / 255.0 - 0.5) * 0.9;
            double reach = len / 2 + rad + 1;
            if (x + reach < 0 || x - reach > 16 || z + reach < 0 || z - reach > 16) continue;
            int left = o.vein + 2;
            for (int by = (int) Math.floor(y - reach); by <= y + reach; by++) for (int bz = Math.max(0, (int) (z - reach)); bz <= Math.min(15, z + reach); bz++)
                for (int bx = Math.max(0, (int) (x - reach)); bx <= Math.min(15, x + reach); bx++) {
                    if (by <= MIN || by >= MIN + H) continue;
                    double ux = bx - x, uy = by - y, uz = bz - z, f = Math.max(-len / 2, Math.min(len / 2, (ux * dx + uy * dy + uz * dz) / (1 + dy * dy)));
                    ux -= dx * f; uy -= dy * f; uz -= dz * f;
                    if (ux * ux + uy * uy + uz * uz > rad * rad || left == 0) continue;
                    int k = (by - MIN) << 8 | bz << 4 | bx;
                    if (g[k] != o.host || o.biome >= 0 && cols[bz << 4 | bx].biome != o.biome) continue;
                    g[k] = o.state;
                    left--;
                }
        }
    }

    private static int boulder(BlockState[] g, Terrain.Boulder b, int dx0, int dz0, BlockState s) {
        double r = b.r();
        int top = 0, n = (int) Math.ceil(r);
        double sx = 1 + (b.seed() & 7) * 0.05, sz = 1 + (b.seed() >> 3 & 7) * 0.05, cy = b.y() + r * 0.35;
        for (int y = b.y() - n; y <= b.y() + n + 1; y++) for (int z = b.z() - n; z <= b.z() + n; z++) for (int x = b.x() - n; x <= b.x() + n; x++) {
            int i = x - dx0, j = z - dz0;
            if (i < 0 || j < 0 || i > 15 || j > 15 || y <= MIN || y >= MIN + H - 1) continue;
            double ux = (x - b.x()) * sx, uy = (y - cy) * 1.15, uz = (z - b.z()) * sz;
            double lump = ((mix(x * 734287L ^ y * 912271L ^ z * 438289L ^ b.seed()) & 255) / 255.0 - 0.5) * 0.5;
            if (ux * ux + uy * uy + uz * uz > (r + lump) * (r + lump)) continue;
            g[(y - MIN) << 8 | j << 4 | i] = s;
            top = Math.max(top, y - MIN);
        }
        return top;
    }

    private static long mix(long v) {
        v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
        v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
        return (v ^ v >>> 31) + 0x9E3779B97F4A7C15L;
    }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Body b = Universe.surfaceAt(x, z);
        return b == null ? level.getMinBuildHeight() : Surface.of(b).height(x - b.originX(), z - b.originZ()) + 1;
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        Body b = Universe.surfaceAt(x, z);
        if (b == null || !(Surface.of(b) instanceof Terrain t)) return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]);
        Palette p = PALETTES.computeIfAbsent(b, q -> Palette.of(t));
        int dx = (int) Math.floor(x - b.originX()), dz = (int) Math.floor(z - b.originZ());
        Terrain.Column c = t.chunk(dx & ~15, dz & ~15)[(dz & 15) << 4 | dx & 15];
        BlockState[] s = new BlockState[c.top - MIN + 1];
        for (int y = 0; y < s.length; y++) { int k = t.block(c, y + MIN); s[y] = k == Terrain.AIR ? AIR : k == Terrain.BEDROCK ? BEDROCK : p.states[k]; }
        return new NoiseColumn(MIN, s);
    }

    @Override public void applyCarvers(WorldGenRegion r, long s, RandomState rs, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving st) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager m, RandomState rs, ChunkAccess c) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return H; }
    @Override public int getSeaLevel() { return MIN; }
    @Override public int getMinY() { return MIN; }

    @Override public void addDebugScreenInfo(List<String> out, RandomState random, BlockPos pos) {
        Body b = Universe.surfaceAt(pos.getX(), pos.getZ());
        if (b != null && Surface.of(b) instanceof Terrain t) out.add(b.id + " dx " + (int) (pos.getX() - b.originX()) + " dz " + (int) (pos.getZ() - b.originZ())
                + " " + t.biomes.get(t.biome(pos.getX() - b.originX(), pos.getZ() - b.originZ())) + " g " + b.gravity());
    }
}
