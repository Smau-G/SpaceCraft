package dev.spacecraft.life.machine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Quem recebe energia ou fluido desta maquina, encostado ou pela rede de cabos.
 * Os cabos nao tem tick nem bloco ativo: a rede so e percorrida quando algum cabo muda, ou a cada 5 segundos.
 */
public final class Links {
    private static final int MAX_CABLES = 2048;
    private static final Map<Level, int[]> VERSION = new WeakHashMap<>();

    public record End(BlockPos pos, Direction side) {}

    private final boolean energy;
    private List<End> ends = List.of();
    private int seen = -1, turn;
    private long until;

    public Links(boolean energy) { this.energy = energy; }

    private static int[] version(Level l) { return VERSION.computeIfAbsent(l, k -> new int[1]); }
    public static void bump(Level l) { if (!l.isClientSide) version(l)[0]++; }

    private List<End> ends(Level level, BlockPos from) {
        int v = version(level)[0];
        if (v == seen && level.getGameTime() < until) return ends;
        seen = v;
        until = level.getGameTime() + 100;
        List<End> out = new ArrayList<>();
        Set<BlockPos> cables = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(from);
        Set<BlockPos> machines = new HashSet<>();
        machines.add(from);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (cables.contains(n) || !level.isLoaded(n)) continue;
                if (level.getBlockState(n).getBlock() instanceof CableBlock c && c.energy == energy) {
                    if (cables.size() < MAX_CABLES) { cables.add(n); todo.add(n); }
                } else if (!machines.contains(n) && has(level, n, d.getOpposite())) {
                    machines.add(n);
                    out.add(new End(n, d.getOpposite()));
                }
            }
        }
        return ends = out;
    }

    private boolean has(Level l, BlockPos p, Direction side) {
        return energy ? l.getCapability(Capabilities.EnergyStorage.BLOCK, p, side) != null : l.getCapability(Capabilities.FluidHandler.BLOCK, p, side) != null;
    }

    private static boolean storage(Level l, BlockPos p) { return l.getBlockEntity(p) instanceof MachineEntity m && m.kind.storage; }

    /** Divide a energia entre quem aceita. Bateria nao enche bateria. */
    public void pushEnergy(BlockEntity me, IEnergyStorage from, int rate, boolean meStorage) {
        Level l = me.getLevel();
        int left = Math.min(rate, from.extractEnergy(rate, true));
        if (left <= 0) return;
        List<End> list = ends(l, me.getBlockPos());
        int n = list.size();
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (int i = 0; i < n && left > 0; i++) {
                End e = list.get((i + turn) % n);
                boolean st = storage(l, e.pos);
                // Primeiro quem trabalha, depois as baterias.
                if (st != (pass == 1) || st && meStorage) continue;
                IEnergyStorage to = l.getCapability(Capabilities.EnergyStorage.BLOCK, e.pos, e.side);
                if (to == null || !to.canReceive()) continue;
                int share = pass == 0 ? Math.max(1, left / (n - i)) : left;
                left -= from.extractEnergy(to.receiveEnergy(share, false), false);
            }
        }
        turn++;
    }

    public void pushFluid(BlockEntity me, FluidTank from, int rate, boolean meStorage) {
        if (from.isEmpty()) return;
        Level l = me.getLevel();
        List<End> list = ends(l, me.getBlockPos());
        int n = list.size();
        for (int pass = 0; pass < 2 && rate > 0 && !from.isEmpty(); pass++) {
            for (int i = 0; i < n && rate > 0; i++) {
                End e = list.get((i + turn) % n);
                boolean st = storage(l, e.pos);
                if (st != (pass == 1) || st && meStorage) continue;
                IFluidHandler to = l.getCapability(Capabilities.FluidHandler.BLOCK, e.pos, e.side);
                if (to == null) continue;
                FluidStack some = from.drain(rate, IFluidHandler.FluidAction.SIMULATE);
                if (some.isEmpty()) return;
                int took = to.fill(some, IFluidHandler.FluidAction.EXECUTE);
                if (took > 0) { from.drain(took, IFluidHandler.FluidAction.EXECUTE); rate -= took; }
            }
        }
        turn++;
    }
}
