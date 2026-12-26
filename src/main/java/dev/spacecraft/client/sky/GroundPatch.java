package dev.spacecraft.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * Recorte fino do chao em volta da camera, 4 blocos por pixel, colado sobre o globo. No Overworld e uma lembranca dos chunks que o jogador
 * ja viu, entao a floresta de onde se decolou continua la embaixo; nos outros mundos vem de {@link Surface}.
 */
final class GroundPatch {
    static final int SIZE = 256, CELL = 4;
    private static final int[] PIXELS = new int[SIZE * SIZE];
    private static final ArrayDeque<Long> QUEUE = new ArrayDeque<>();
    private static ClientLevel seen;
    private static int texture = -1, cx, cz, frame;
    private static boolean dirty;

    private static Body body, wantedBody;
    private static double bodyX, bodyZ, wantedX, wantedZ;
    private static int bodyTexture = -1;
    private record Done(Body body, double x, double z, NativeImage image) {}
    private static volatile Done done;

    /** Textura e canto (dx, dz) do recorte, ou null. */
    record Ready(int texture, double dx, double dz) {}

    private GroundPatch() {}

    static void chunkLoaded(ClientLevel level, ChunkPos p) {
        if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD) synchronized (QUEUE) { QUEUE.add(p.toLong()); }
    }

    /** Uma vez por quadro no Overworld: anota poucos chunks por vez. */
    static void learn(ClientLevel level, double camX, double camZ) {
        if (seen != level) {
            seen = level;
            java.util.Arrays.fill(PIXELS, 0);
            cx = Math.floorDiv((int) camX, CELL); cz = Math.floorDiv((int) camZ, CELL);
        }
        int nx = Math.floorDiv((int) Math.floor(camX), CELL), nz = Math.floorDiv((int) Math.floor(camZ), CELL);
        if (Math.abs(nx - cx) > 24 || Math.abs(nz - cz) > 24) move(nx, nz);
        for (int i = 0; i < 6; i++) {
            Long k;
            synchronized (QUEUE) { k = QUEUE.poll(); }
            if (k == null) break;
            ChunkPos p = new ChunkPos(k);
            LevelChunk c = level.getChunkSource().getChunk(p.x, p.z, false);
            if (c != null) read(level, c);
        }
        if (dirty && ++frame % 8 == 0 || texture == -1) {
            dirty = false;
            NativeImage n = new NativeImage(SIZE, SIZE, false);
            for (int i = 0; i < PIXELS.length; i++) n.setPixelRGBA(i % SIZE, i / SIZE, PIXELS[i]);
            texture = send(texture, n);
        }
    }

    private static void move(int nx, int nz) {
        int[] old = PIXELS.clone();
        int sx = nx - cx, sz = nz - cz;
        for (int j = 0; j < SIZE; j++) for (int i = 0; i < SIZE; i++) {
            int a = i + sx, b = j + sz;
            PIXELS[j * SIZE + i] = a >= 0 && a < SIZE && b >= 0 && b < SIZE ? old[b * SIZE + a] : 0;
        }
        cx = nx; cz = nz;
        dirty = true;
    }

    private static void read(ClientLevel level, LevelChunk c) {
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            int px = Math.floorDiv(x0, CELL) + i - cx + SIZE / 2, pz = Math.floorDiv(z0, CELL) + j - cz + SIZE / 2;
            if (px < 0 || pz < 0 || px >= SIZE || pz >= SIZE) continue;
            int lx = i * 4 + 2, lz = j * 4 + 2, y = c.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
            p.set(x0 + lx, y, z0 + lz);
            BlockState s = c.getBlockState(p);
            for (int k = 0; k < 3 && s.getMapColor(level, p) == MapColor.NONE; k++) s = c.getBlockState(p.move(0, -1, 0));
            MapColor m = s.getMapColor(level, p);
            if (m == MapColor.NONE) continue;
            int rgb;
            if (m == MapColor.GRASS) rgb = Noise3.scale(BiomeColors.getAverageGrassColor(level, p), 0.66);
            else if (m == MapColor.PLANT) rgb = Noise3.scale(BiomeColors.getAverageFoliageColor(level, p), 0.50);
            else if (m == MapColor.WATER) rgb = Noise3.scale(BiomeColors.getAverageWaterColor(level, p), 0.78);
            else rgb = Noise3.scale(m.col, 0.86);
            int dy = y - c.getHeight(Heightmap.Types.WORLD_SURFACE, lx, Math.max(0, lz - 3));
            rgb = Noise3.scale(rgb, dy > 0 ? 1.07 : dy < 0 ? 0.9 : 1);
            PIXELS[pz * SIZE + px] = 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255;
            dirty = true;
        }
    }

    static Ready earth() {
        if (texture == -1 || seen == null) return null;
        return new Ready(texture, (cx - SIZE / 2.0) * CELL - SkyViews.anchorX, (cz - SIZE / 2.0) * CELL - SkyViews.anchorZ);
    }

    /** Recorte de outro mundo em volta de (dx, dz); refeito fora da thread de desenho quando se anda. */
    static Ready of(Body b, double dx, double dz) {
        Done d = done;
        if (d != null) {
            done = null;
            bodyTexture = send(bodyTexture, d.image);
            body = d.body; bodyX = d.x; bodyZ = d.z;
        }
        double len = b.circumference(), off = dx - wantedX;
        off -= len * Math.rint(off / len);
        if (wantedBody != b || Math.abs(off) > 96 || Math.abs(dz - wantedZ) > 96) {
            wantedBody = b; wantedX = Math.rint(dx / CELL) * CELL; wantedZ = Math.rint(dz / CELL) * CELL;
            double x0 = wantedX - SIZE / 2.0 * CELL, z0 = wantedZ - SIZE / 2.0 * CELL;
            MapTexture.run(() -> {
                Surface s = Surface.of(b);
                NativeImage n = new NativeImage(SIZE, SIZE, false);
                for (int j = 0; j < SIZE; j++) for (int i = 0; i < SIZE; i++) {
                    int c = s.color(x0 + (i + 0.5) * CELL, z0 + (j + 0.5) * CELL);
                    n.setPixelRGBA(i, j, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                }
                done = new Done(b, x0, z0, n);
            });
        }
        return body == b ? new Ready(bodyTexture, bodyX, bodyZ) : null;
    }

    private static int send(int id, NativeImage n) {
        if (id == -1) {
            id = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(id, 0, SIZE, SIZE);
        }
        GlStateManager._bindTexture(id);
        n.upload(0, 0, 0, true);
        return id;
    }
}
