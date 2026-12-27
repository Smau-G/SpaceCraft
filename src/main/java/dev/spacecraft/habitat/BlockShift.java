package dev.spacecraft.habitat;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Leva os blocos da nave, o que ha dentro deles e quem esta a bordo de um lugar para outro no mesmo tick. */
public final class BlockShift {
    /** Sem avisar vizinhos nem soltar itens: a nave chega como estava, com tocha na parede e agua no canteiro. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_MOVE_BY_PISTON;

    private record Extra(BlockPos to, CompoundTag tag) {}

    private BlockShift() {}

    public static void move(ServerLevel a, BlockPos from, ServerLevel b, BlockPos to, Vec3i size, BitSet cells) {
        Vec3i d = to.subtract(from);
        BlockState[] states = new BlockState[cells.length()];
        List<Extra> extras = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
            at(p, from, size, i);
            states[i] = a.getBlockState(p);
            BlockEntity e = states[i].hasBlockEntity() ? a.getBlockEntity(p) : null;
            if (e != null) extras.add(new Extra(p.offset(d), relocated(e.saveWithFullMetadata(a.registryAccess()), d)));
        }
        List<Entity> riders = aboard(a, from, size, cells);
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
            at(p, to, size, i);
            if (b.getBlockState(p) != states[i]) b.setBlock(p, states[i], QUIET);
        }
        for (Extra x : extras) {
            BlockEntity e = b.getBlockEntity(x.to);
            if (e == null) continue;
            e.loadWithComponents(x.tag, b.registryAccess());
            e.setChanged();
            b.sendBlockUpdated(x.to, e.getBlockState(), e.getBlockState(), Block.UPDATE_CLIENTS);
        }
        BoundingBox box = BoundingBox.fromCorners(from, from.offset(size).offset(-1, -1, -1));
        b.getBlockTicks().copyAreaFrom(a.getBlockTicks(), box, d);
        b.getFluidTicks().copyAreaFrom(a.getFluidTicks(), box, d);

        for (Entity e : riders) carry(e, a, b, Vec3.atLowerCornerOf(d));

        // primeiro o conteudo, senao o bau derrama tudo ao sumir
        for (Extra x : extras) a.removeBlockEntity(x.to.subtract(d));
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
            at(p, from, size, i);
            if (!a.getBlockState(p).isAir()) a.setBlock(p, Blocks.AIR.defaultBlockState(), QUIET);
        }
        a.getBlockTicks().clearArea(box);
        a.getFluidTicks().clearArea(box);
    }

    static void at(BlockPos.MutableBlockPos p, BlockPos min, Vec3i s, int i) {
        p.set(min.getX() + i % s.getX(), min.getY() + i / (s.getX() * s.getZ()), min.getZ() + i / s.getX() % s.getZ());
    }

    private static CompoundTag relocated(CompoundTag t, Vec3i d) {
        t.putInt("x", t.getInt("x") + d.getX());
        t.putInt("y", t.getInt("y") + d.getY());
        t.putInt("z", t.getInt("z") + d.getZ());
        // as pecas do Create guardam onde estao as vizinhas de que dependem
        for (String k : new String[] {"Controller", "LastKnownPos", "Source"}) if (t.get(k) instanceof net.minecraft.nbt.IntArrayTag a && a.size() == 3)
            t.putIntArray(k, new int[] {a.get(0).getAsInt() + d.getX(), a.get(1).getAsInt() + d.getY(), a.get(2).getAsInt() + d.getZ()});
        if (t.contains("LastKnownPosition", 4)) t.putLong("LastKnownPosition", BlockPos.of(t.getLong("LastKnownPosition")).offset(d).asLong());
        // o numero da rede de rotacao e a posicao da fonte: sem isto, duas naves iguais dividiriam a mesma rede
        if (t.getCompound("Network").contains("Id", 4)) t.getCompound("Network").putLong("Id", BlockPos.of(t.getCompound("Network").getLong("Id")).offset(d).asLong());
        return t;
    }

    /** Quem esta dentro do casco. Quem monta em alguma coisa vai junto com ela. */
    static List<Entity> aboard(ServerLevel l, BlockPos min, Vec3i size, BitSet cells) {
        return l.getEntities((Entity) null, AABB.encapsulatingFullBlocks(min, min.offset(size).offset(-1, -1, -1)), e -> !e.isPassenger() && holds(min, size, cells, e.position()));
    }

    /** O ponto esta dentro da nave (casco ou interior)? */
    public static boolean holds(BlockPos min, Vec3i s, BitSet cells, Vec3 at) {
        int x = (int) Math.floor(at.x) - min.getX(), y = (int) Math.floor(at.y + 0.2) - min.getY(), z = (int) Math.floor(at.z) - min.getZ();
        return x >= 0 && y >= 0 && z >= 0 && x < s.getX() && y < s.getY() && z < s.getZ() && cells.get(HullScan.index(s, x, y, z));
    }

    private static void carry(Entity e, ServerLevel a, ServerLevel b, Vec3 d) {
        Vec3 to = e.position().add(d);
        if (e instanceof ServerPlayer p) {
            // tudo relativo: quem esta andando continua andando, sem tranco
            if (a == b) p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot(), RelativeMovement.ALL);
            else p.teleportTo(b, to.x, to.y, to.z, p.getYRot(), p.getXRot());
            return;
        }
        if (a == b) e.teleportTo(to.x, to.y, to.z);
        else e.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(b, to, e.getDeltaMovement(), e.getYRot(), e.getXRot(),
                net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
    }
}
