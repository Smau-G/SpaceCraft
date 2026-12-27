package dev.spacecraft.habitat;

import java.util.BitSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Uma nave habitavel. A mesma ficha existe no servidor e nos clientes; so muda quando a nave troca de trecho ou de lugar. */
public final class Habitat {
    public final UUID id;
    public final int cell;
    public String name = "";
    /** Onde os blocos estao agora. */
    public ResourceKey<Level> dim;
    public BlockPos min;
    public Vec3i size;
    /** Casco e interior, e so o interior. */
    public BitSet cells, inner;
    public BlockPos helm;
    public Direction front;
    public Leg leg;
    /** Bloco do Overworld que e a longitude 0 da Terra para esta nave: de onde ela decolou. */
    public BlockPos anchor = BlockPos.ZERO;
    /** Local do proximo pouso, canto minimo da nave; null enquanto nao foi escolhido. */
    public BlockPos site;
    /** Destino pedido para depois da subida; null = ficar em orbita. */
    public String bound;

    /** Bocas acesas agora: 1 = de tras, 2 = de baixo; -1 = ainda nao conferido. So no servidor. */
    int burning = -1;

    public Habitat(UUID id, int cell) { this.id = id; this.cell = cell; }

    public Vector3d frontVector() { return new Vector3d(front.getStepX(), 0, front.getStepZ()); }

    /** Centro da base, em torno do qual a nave gira. */
    public Vec3 pivot() { return new Vec3(min.getX() + size.getX() / 2.0, min.getY(), min.getZ() + size.getZ() / 2.0); }

    public Course.Fix fix(double now, double dayTime) { return Course.at(leg, frontVector(), now, dayTime); }

    /** O ponto esta na nave, com folga em volta? */
    public boolean near(Vec3 p, double margin) {
        return p.x > min.getX() - margin && p.y > min.getY() - margin && p.z > min.getZ() - margin
                && p.x < min.getX() + size.getX() + margin && p.y < min.getY() + size.getY() + margin && p.z < min.getZ() + size.getZ() + margin;
    }

    public boolean holds(Vec3 p) { return BlockShift.holds(min, size, cells, p); }

    /** Ponto do nivel atual visto no espaco. */
    public static Vector3d toSpace(Course.Fix f, Vec3 pivot, Vec3 p) {
        return new Quaterniond(f.rot()).transform(new Vector3d(p.x - pivot.x, p.y - pivot.y, p.z - pivot.z)).div(dev.spacecraft.core.Frames.SCALE).add(f.pos());
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id);
        t.putInt("Cell", cell);
        t.putString("Name", name);
        t.putString("Dim", dim.location().toString());
        t.put("Min", NbtUtils.writeBlockPos(min));
        t.put("Size", NbtUtils.writeBlockPos(new BlockPos(size)));
        t.putLongArray("Cells", cells.toLongArray());
        t.putLongArray("Inner", inner.toLongArray());
        t.put("Helm", NbtUtils.writeBlockPos(helm));
        t.putString("Front", front.getSerializedName());
        t.put("Leg", leg.save());
        t.put("Anchor", NbtUtils.writeBlockPos(anchor));
        if (site != null) t.put("Site", NbtUtils.writeBlockPos(site));
        if (bound != null) t.putString("Bound", bound);
        return t;
    }

    public static Habitat load(CompoundTag t) {
        Habitat h = new Habitat(t.getUUID("Id"), t.getInt("Cell"));
        h.name = t.getString("Name");
        h.dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dim")));
        h.min = pos(t, "Min");
        h.size = pos(t, "Size");
        h.cells = BitSet.valueOf(t.getLongArray("Cells"));
        h.inner = BitSet.valueOf(t.getLongArray("Inner"));
        h.helm = pos(t, "Helm");
        h.front = Direction.byName(t.getString("Front"));
        h.leg = Leg.load(t.getCompound("Leg"));
        h.anchor = pos(t, "Anchor");
        if (t.contains("Site")) h.site = pos(t, "Site");
        if (t.contains("Bound")) h.bound = t.getString("Bound");
        return h;
    }

    private static BlockPos pos(CompoundTag t, String k) { return NbtUtils.readBlockPos(t, k).orElse(BlockPos.ZERO); }

    public static final StreamCodec<RegistryFriendlyByteBuf, Habitat> CODEC = StreamCodec.of((b, h) -> b.writeNbt(h.save()),
            b -> load((CompoundTag) b.readNbt(net.minecraft.nbt.NbtAccounter.create(8L << 20))));
}
