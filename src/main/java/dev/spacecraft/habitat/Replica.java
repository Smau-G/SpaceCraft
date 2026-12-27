package dev.spacecraft.habitat;

import io.netty.buffer.Unpooled;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

/** Copia dos blocos de uma nave longe dos chunks do jogador; so para desenhar. */
public final class Replica implements BlockAndTintGetter {
    private final Habitat ship;
    private final BlockState[] blocks;

    private Replica(Habitat h, BlockState[] b) { ship = h; blocks = b; }

    static byte[] pack(ServerLevel l, Habitat h) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // estados iguais em sequencia viram um numero so
        int last = -1, run = 0;
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            BlockShift.at(p, h.min, h.size, i);
            int id = Block.getId(l.getBlockState(p));
            if (id == last) { run++; continue; }
            if (run > 0) { b.writeVarInt(run); b.writeVarInt(last); }
            last = id; run = 1;
        }
        if (run > 0) { b.writeVarInt(run); b.writeVarInt(last); }
        byte[] raw = new byte[b.readableBytes()];
        b.readBytes(raw);
        b.release();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (var z = new DeflaterOutputStream(out)) { z.write(raw); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        return out.toByteArray();
    }

    /** null se a planta mudou desde que a copia saiu do servidor. */
    public static Replica unpack(Habitat h, byte[] zip) {
        byte[] raw;
        try (var z = new InflaterInputStream(new java.io.ByteArrayInputStream(zip))) { raw = z.readNBytes(64 << 20); } catch (IOException e) { return null; }
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(raw));
        BlockState[] all = new BlockState[h.size.getX() * h.size.getY() * h.size.getZ()];
        int i = h.cells.nextSetBit(0);
        while (b.isReadable()) {
            int run = b.readVarInt();
            BlockState s = Block.stateById(b.readVarInt());
            for (; run > 0; run--) { if (i < 0 || i >= all.length) return null; all[i] = s; i = h.cells.nextSetBit(i + 1); }
        }
        return i < 0 ? new Replica(h, all) : null;
    }

    @Override public BlockState getBlockState(BlockPos p) {
        int x = p.getX() - ship.min.getX(), y = p.getY() - ship.min.getY(), z = p.getZ() - ship.min.getZ();
        if (x < 0 || y < 0 || z < 0 || x >= ship.size.getX() || y >= ship.size.getY() || z >= ship.size.getZ()) return Blocks.AIR.defaultBlockState();
        BlockState s = blocks[HullScan.index(ship.size, x, y, z)];
        return s == null ? Blocks.AIR.defaultBlockState() : s;
    }
    @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
    @Override public BlockEntity getBlockEntity(BlockPos p) { return null; }
    @Override public int getHeight() { return 4064; }
    @Override public int getMinBuildHeight() { return -2032; }
    @Override public float getShade(Direction d, boolean shade) { return !shade ? 1 : switch (d) { case DOWN -> 0.5F; case UP -> 1; case NORTH, SOUTH -> 0.8F; default -> 0.6F; }; }
    @Override public LevelLightEngine getLightEngine() { return null; }
    @Override public int getBrightness(LightLayer t, BlockPos p) { return t == LightLayer.SKY ? 15 : getBlockState(p).getLightEmission(this, p); }
    @Override public int getRawBrightness(BlockPos p, int dark) { return 15 - dark; }
    @Override public int getBlockTint(BlockPos p, ColorResolver c) { return 0x79C05A; }
}
