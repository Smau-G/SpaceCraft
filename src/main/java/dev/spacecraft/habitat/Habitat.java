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

    // o que a vistoria encontrou e o que ha guardado; ver Works
    public int mass, lifters, pushers, wings, plants, supports, energy, oxygen, tankRoom, rampsOpen;
    /** Asas que seguem o sol, gente a bordo, paredes que o fogo da descida atravessa, resistencia media das paredes. */
    public int trackers, people = 1, weak, strength;
    /** Calor que passa pelas paredes, por grau de diferenca; quanto menor, melhor o isolamento. */
    public float heatLeak;
    /** Combustivel a bordo ja em rendimento, em mB de querosene: subindo e viajando. */
    public double fuelLift, fuelCruise;
    public float pressure;
    /** Furo no casco, a partir de min; null se vedado. */
    public BlockPos leak;
    /** Combustivel que o trecho atual ainda vai gastar. */
    double owed, spare, airDebt;
    /** Toneladas de outras naves presas nesta. */
    public int towed;
    /** Escotilhas no casco, o que esta preso em cada uma, e a nave em que esta se prendeu. */
    public java.util.List<Docking.Hatch> hatches = java.util.List.of();
    public final java.util.Map<BlockPos, CompoundTag> guests = new java.util.HashMap<>();
    public Docking.Link link;
    /** A nave de link; ligada de novo sempre que as fichas chegam. */
    public Habitat host;
    java.util.List<BlockPos> tanks = java.util.List.of();
    dev.spacecraft.life.env.AirZone zone;
    net.minecraft.server.level.ServerLevel zoneLevel;
    /** Quando conferir o casco de novo. */
    long checkAt;

    /** Bocas acesas agora: 1 = de tras, 2 = de baixo; -1 = ainda nao conferido. So no servidor. */
    int burning = -1;

    public Habitat(UUID id, int cell) { this.id = id; this.cell = cell; }

    public Vector3d frontVector() { return new Vector3d(front.getStepX(), 0, front.getStepZ()); }

    /** Centro da base, em torno do qual a nave gira. */
    public Vec3 pivot() { return new Vec3(min.getX() + size.getX() / 2.0, min.getY(), min.getZ() + size.getZ() / 2.0); }

    public Course.Fix fix(double now, double dayTime) {
        Course.Fix own = Course.at(leg, frontVector(), now, dayTime);
        return link == null || host == null || host == this || host.link != null ? own : Docking.fix(this, own, host.fix(now, dayTime), now);
    }

    /** Liga de novo cada visitante a sua anfitria. */
    public static void relink(java.util.Map<UUID, Habitat> all) { for (Habitat h : all.values()) h.host = h.link == null ? null : all.get(h.link.host()); }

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

    /** So o que os mostradores usam, sem a planta da nave. */
    public CompoundTag gauges(CompoundTag t) {
        t.putIntArray("Works", new int[] {mass, lifters, pushers, wings, plants, supports, energy, oxygen, tankRoom, rampsOpen, trackers, people, weak, strength});
        t.putFloat("HeatLeak", heatLeak);
        t.putDouble("FuelLift", fuelLift);
        t.putDouble("FuelCruise", fuelCruise);
        t.putFloat("Pressure", pressure);
        if (leak != null) t.put("Leak", NbtUtils.writeBlockPos(leak));
        return t;
    }

    public void readGauges(CompoundTag t) {
        int[] w = t.getIntArray("Works");
        if (w.length >= 10) { mass = w[0]; lifters = w[1]; pushers = w[2]; wings = w[3]; plants = w[4]; supports = w[5]; energy = w[6]; oxygen = w[7]; tankRoom = w[8]; rampsOpen = w[9]; }
        if (w.length >= 14) { trackers = w[10]; people = w[11]; weak = w[12]; strength = w[13]; }
        heatLeak = t.getFloat("HeatLeak");
        fuelLift = t.getDouble("FuelLift");
        fuelCruise = t.getDouble("FuelCruise");
        pressure = t.getFloat("Pressure");
        leak = t.contains("Leak") ? pos(t, "Leak") : null;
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
        gauges(t);
        t.putDouble("Owed", owed);
        t.putInt("Towed", towed);
        var k = new net.minecraft.nbt.ListTag();
        for (Docking.Hatch d : hatches) k.add(Docking.hatch(d));
        t.put("Hatches", k);
        var g = new net.minecraft.nbt.ListTag();
        guests.forEach((p, e) -> { CompoundTag x = new CompoundTag(); x.put("At", NbtUtils.writeBlockPos(p)); x.put("Ship", e); g.add(x); });
        t.put("Guests", g);
        if (link != null) t.put("Link", link.save());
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
        h.readGauges(t);
        h.owed = t.getDouble("Owed");
        h.towed = t.getInt("Towed");
        java.util.List<Docking.Hatch> k = new java.util.ArrayList<>();
        for (var e : t.getList("Hatches", 10)) k.add(Docking.hatch((CompoundTag) e));
        h.hatches = k;
        for (var e : t.getList("Guests", 10)) h.guests.put(pos((CompoundTag) e, "At"), ((CompoundTag) e).getCompound("Ship"));
        if (t.contains("Link")) h.link = Docking.Link.load(t.getCompound("Link"));

        if (t.contains("Site")) h.site = pos(t, "Site");
        if (t.contains("Bound")) h.bound = t.getString("Bound");
        return h;
    }

    private static BlockPos pos(CompoundTag t, String k) { return NbtUtils.readBlockPos(t, k).orElse(BlockPos.ZERO); }

    public static final StreamCodec<RegistryFriendlyByteBuf, Habitat> CODEC = StreamCodec.of((b, h) -> b.writeNbt(h.save()),
            b -> load((CompoundTag) b.readNbt(net.minecraft.nbt.NbtAccounter.create(8L << 20))));
}
