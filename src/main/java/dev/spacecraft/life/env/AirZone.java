package dev.spacecraft.life.env;

import dev.spacecraft.life.LifeTags;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Uma sala com ar. A busca anda aos poucos, um tanto de blocos por tick; enquanto ela roda, vale a ultima sala conhecida.
 * Se o ar escapa, guarda o caminho ate o furo para mostrar ao jogador.
 */
public final class AirZone {
    public enum State { SCANNING, SEALED, LEAKING }

    private static final long NONE = Long.MIN_VALUE;
    private final BlockPos source;
    private final int capacity;

    private LongOpenHashSet cells = new LongOpenHashSet();
    private int minX, minY, minZ, maxX, maxY, maxZ;

    private Long2LongOpenHashMap from;
    private LongArrayFIFOQueue queue;
    private long rescanAt;

    private State state = State.SCANNING;
    private BlockPos leak;
    private LongArrayList leakPath = new LongArrayList();
    /** 0 a 1. So acima de {@link #BREATHABLE} da para tirar o capacete. */
    public float pressure;
    public double temperature = Double.NaN;
    /** Trocado quando a sala muda, para o cliente saber que precisa redesenhar. */
    public int version;

    public static final float BREATHABLE = 0.5f;

    public AirZone(BlockPos source, int capacity) {
        this.source = source.immutable();
        this.capacity = capacity;
    }

    public State state() { return state; }
    public BlockPos leak() { return leak; }
    public LongArrayList leakPath() { return leakPath; }
    public int volume() { return cells.size(); }
    public int capacity() { return capacity; }
    public LongOpenHashSet cells() { return cells; }
    public boolean scanning() { return queue != null; }

    public boolean contains(BlockPos p) {
        return p.getX() >= minX && p.getX() <= maxX && p.getY() >= minY && p.getY() <= maxY && p.getZ() >= minZ && p.getZ() <= maxZ
                && cells.contains(p.asLong());
    }

    /** Para quem ja sabe onde o ar fica, como uma nave: troca a sala inteira, sem busca. hole null = vedada. */
    public void fill(LongOpenHashSet in, BlockPos hole) {
        if (!in.equals(cells) || !java.util.Objects.equals(hole, leak)) version++;
        cells = in;
        bounds();
        leak = hole;
        state = hole == null ? State.SEALED : State.LEAKING;
    }

    /** Um bloco mudou em p: se encosta na sala, confere de novo logo. */
    public void touched(BlockPos p, long now) {
        boolean near = p.getX() >= minX - 1 && p.getX() <= maxX + 1 && p.getY() >= minY - 1 && p.getY() <= maxY + 1
                && p.getZ() >= minZ - 1 && p.getZ() <= maxZ + 1;
        if (near || state == State.LEAKING && leakPath.contains(p.asLong()) || leak != null && leak.distManhattan(p) <= 2)
            rescanAt = Math.min(rescanAt, now + 5);
    }

    /** Anda ate budget blocos da busca. Devolve quantos gastou. */
    public int scan(Level level, long now, int budget) {
        if (queue == null) {
            if (now < rescanAt) return 0;
            from = new Long2LongOpenHashMap(Math.max(64, cells.size()));
            from.defaultReturnValue(NONE);
            queue = new LongArrayFIFOQueue();
            for (Direction d : Direction.values()) {
                BlockPos p = source.relative(d);
                if (level.isLoaded(p) && open(level, p, d.getOpposite())) push(p.asLong(), source.asLong());
            }
        }
        int used = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty() && used < budget) {
            long at = queue.dequeueLong();
            p.set(at);
            used++;
            if (level.isOutsideBuildHeight(p) || from.size() > capacity) {
                finish(level, now, at);
                return used;
            }
            for (Direction d : Direction.values()) {
                n.setWithOffset(p, d);
                long key = n.asLong();
                if (from.containsKey(key) || key == source.asLong()) continue;
                if (!level.isLoaded(n)) continue;
                if (passes(level, p, n, d)) push(key, at);
            }
        }
        if (queue.isEmpty()) finish(level, now, NONE);
        return used;
    }

    private void push(long key, long parent) {
        from.put(key, parent);
        queue.enqueue(key);
    }

    private void finish(Level level, long now, long escaped) {
        rescanAt = now + 200;
        if (escaped == NONE) {
            LongOpenHashSet found = new LongOpenHashSet(from.keySet());
            if (!found.equals(cells)) version++;
            // Sala nova maior divide o ar que ja havia.
            if (!cells.isEmpty() && found.size() > cells.size()) pressure *= (float) cells.size() / found.size();
            cells = found;
            bounds();
            state = cells.isEmpty() ? State.LEAKING : State.SEALED;
            leak = null;
            leakPath = new LongArrayList();
        } else {
            LongArrayList path = new LongArrayList();
            for (long k = escaped; k != NONE && k != source.asLong(); k = from.get(k)) path.add(0, k);
            leak = hole(level, path);
            leakPath = path;
            if (state != State.LEAKING) version++;
            state = State.LEAKING;
            rescanAt = now + 60;
        }
        queue = null;
        from = null;
    }

    /** O furo: o primeiro passo fora da sala antiga; sem sala antiga, o ponto mais apertado antes do ceu aberto. */
    private BlockPos hole(Level level, LongArrayList path) {
        if (!cells.isEmpty())
            for (int i = 0; i < path.size(); i++) if (!cells.contains(path.getLong(i))) return BlockPos.of(path.getLong(i));
        BlockPos best = path.isEmpty() ? source : BlockPos.of(path.getLong(0));
        int tight = 7;
        BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
        for (int i = 0; i < path.size(); i++) {
            BlockPos p = BlockPos.of(path.getLong(i));
            if (i > 0 && level.canSeeSky(p)) return tight <= 2 ? best : p;
            int free = 0;
            for (Direction d : Direction.values()) if (level.isLoaded(n.setWithOffset(p, d)) && passes(level, p, n, d)) free++;
            if (free <= tight) { tight = free; best = p; }
        }
        return best;
    }

    private void bounds() {
        minX = minY = minZ = Integer.MAX_VALUE;
        maxX = maxY = maxZ = Integer.MIN_VALUE;
        for (long k : cells) {
            int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k);
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
        }
    }

    /** O ar passa da celula a para a vizinha b, que fica na direcao d? */
    public static boolean passes(Level level, BlockPos a, BlockPos b, Direction d) {
        return open(level, a, d) && open(level, b, d.getOpposite());
    }

    /** A face side do bloco em p deixa passar ar? */
    private static boolean open(Level level, BlockPos p, Direction side) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) return true;
        if (s.is(LifeTags.AIRTIGHT)) return false;
        if (s.is(LifeTags.LEAKY)) return true;
        if (s.isCollisionShapeFullBlock(level, p)) return false;
        return !Block.isFaceFull(s.getCollisionShape(level, p), side);
    }
}
