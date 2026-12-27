package dev.spacecraft.habitat;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.part.EngineBlock;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.Sfx;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import dev.spacecraft.life.env.Climate;
import dev.spacecraft.life.ship.Fuel;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Contas da nave no servidor: peso, empuxo, tanques, energia e ar. Tudo sai dos blocos que o jogador colocou. */
public final class Works {
    /** Blocos cujo liquido a nave pode usar. */
    private static final TagKey<Block> TANKS = TagKey.create(Registries.BLOCK, SpaceCraft.id("ship_tanks"));
    /** Toneladas que cada motor levanta com a gravidade da Terra. */
    static final int THRUST = 200;
    /** Motores de tras precisam de pelo menos esta parte do peso para a viagem. */
    private static final double PUSH = 0.1;
    /** Tantas plantas dao o ar de uma pessoa. */
    static final int PLANTS_PER_PERSON = 20;
    static final int CELL = 1_000_000, WING_CELL = 40_000;

    private Works() {}

    // ---------------------------------------------------------------- vistoria

    /** Passa por todos os blocos uma vez. So quando o casco muda ou de tempos em tempos. */
    static void survey(ServerLevel l, Habitat h) {
        double mass = 0;
        int lift = 0, main = 0, wings = 0, plants = 0, support = 0, open = 0;
        List<BlockPos> tanks = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            BlockShift.at(p, h.min, h.size, i);
            BlockState s = l.getBlockState(p);
            if (s.isAir()) continue;
            mass += weight(l, p, s);
            if (s.is(HabitatContent.ENGINE.get())) {
                Direction d = s.getValue(EngineBlock.FACING);
                if (d == Direction.DOWN) lift++;
                else if (d == h.front.getOpposite()) main++;
            } else if (s.is(HabitatContent.SOLAR_WING.get())) wings++;
            else if (s.is(HabitatContent.SUPPORT.get())) support++;
            else if (s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS)) plants++;
            else if (s.is(HabitatContent.RAMP.get()) && s.getValue(dev.spacecraft.habitat.part.RampBlock.MOVE).down()) open++;
            else if (s.is(TANKS)) tanks.add(p.immutable());
        }
        h.mass = (int) Math.ceil(mass);
        h.lifters = lift; h.pushers = main; h.wings = wings; h.plants = plants; h.supports = support; h.rampsOpen = open;
        h.tanks = tanks;
        h.energy = Math.min(h.energy, energyMax(h));
        measure(l, h);
        rezone(l, h);
    }

    /** Pesado e o que e duro de quebrar: la pesa pouco, ferro pesa muito, e obsidiana nao vira um planeta. */
    private static double weight(ServerLevel l, BlockPos p, BlockState s) {
        float hard = s.getDestroySpeed(l, p);
        return 0.3 + 0.35 * Math.clamp(hard < 0 ? 10 : hard, 0, 10);
    }

    public static int energyMax(Habitat h) { return h.supports * CELL + h.wings * WING_CELL; }

    /** O mesmo tanque do Create aparece em varios blocos: conta uma vez so. */
    private static Iterable<IFluidHandler> handlers(ServerLevel l, Habitat h) {
        Map<IFluidHandler, Boolean> all = new IdentityHashMap<>();
        for (BlockPos p : h.tanks) {
            IFluidHandler f = l.getCapability(Capabilities.FluidHandler.BLOCK, p, null);
            if (f != null) all.put(f, true);
        }
        return all.keySet();
    }

    private static Fuel.Yield gain(FluidStack f) {
        if (f.isEmpty()) return null;
        var id = BuiltInRegistries.FLUID.getKey(f.getFluid());
        return id.getNamespace().equals(SpaceCraft.ID) ? Fuel.YIELD.get(id.getPath()) : null;
    }

    /** Le os tanques. O combustivel e guardado ja em rendimento: quanto vale para subir e quanto vale para viajar. */
    static void measure(ServerLevel l, Habitat h) {
        double lift = 0, cruise = 0;
        long oxygen = 0, room = 0;
        for (IFluidHandler f : handlers(l, h)) for (int i = 0; i < f.getTanks(); i++) {
            FluidStack st = f.getFluidInTank(i);
            Fuel.Yield y = gain(st);
            if (st.isEmpty() || y != null) room += f.getTankCapacity(i);
            if (y != null) { lift += st.getAmount() * y.lift(); cruise += st.getAmount() * y.cruise(); }
            else if (st.is(LifeContent.OXYGEN_FLUID.get())) oxygen += st.getAmount();
        }
        h.fuelLift = lift; h.fuelCruise = cruise;
        h.oxygen = (int) Math.min(Integer.MAX_VALUE, oxygen);
        h.tankRoom = (int) Math.min(Integer.MAX_VALUE, room);
    }

    // ---------------------------------------------------------------- combustivel

    /** Peso total em toneladas: um balde de liquido pesa uma. */
    public static double heavy(Habitat h) { return h.mass + (h.fuelLift + h.oxygen) / 1000.0; }

    public static double liftCost(Habitat h, Body b) { return heavy(h) * (6 * b.gravity() + 1.5 * Math.min(1, b.pressure())); }
    public static double landCost(Habitat h, Body b) { return 0.4 * liftCost(h, b); }
    public static double tripCost(Habitat h, Body a, Body b) { return heavy(h) * Course.tripTicks(a, b) / 1200.0; }

    /** Quantos motores de baixo faltam para sair deste mundo. */
    public static int liftersMissing(Habitat h, Body b) { return Math.max(0, (int) Math.ceil(heavy(h) * b.gravity() / THRUST) - h.lifters); }
    public static int pushersMissing(Habitat h) { return Math.max(0, (int) Math.ceil(heavy(h) * PUSH / THRUST) - h.pushers); }

    /** Tira dos tanques o que rende tanto; devolve o que faltou. */
    private static double draw(ServerLevel l, Habitat h, double want, boolean cruise) {
        for (IFluidHandler f : handlers(l, h)) for (int i = 0; i < f.getTanks() && want > 0.001; i++) {
            FluidStack st = f.getFluidInTank(i);
            Fuel.Yield y = gain(st);
            if (y == null) continue;
            double each = cruise ? y.cruise() : y.lift();
            want -= f.drain(st.copyWithAmount((int) Math.min(st.getAmount(), Math.ceil(want / each))), IFluidHandler.FluidAction.EXECUTE).getAmount() * each;
        }
        return Math.max(0, want);
    }

    private static boolean breathe(ServerLevel l, Habitat h, int amount) {
        FluidStack need = new FluidStack(LifeContent.OXYGEN_FLUID.get(), amount);
        for (IFluidHandler f : handlers(l, h)) {
            need.shrink(f.drain(need.copy(), IFluidHandler.FluidAction.EXECUTE).getAmount());
            if (need.isEmpty()) break;
        }
        h.oxygen = Math.max(0, h.oxygen - amount + need.getAmount());
        return need.isEmpty();
    }

    /** Gasta aos poucos o que o trecho custa. */
    static void burn(ServerLevel l, Habitat h, long now) {
        if (h.owed <= 0 || !l.hasChunkAt(h.min)) return;
        long left = Math.max(0, h.leg.start() + h.leg.length() - now);
        double part = left <= 20 ? h.owed : h.owed * 20 / left;
        h.spare += part;
        h.owed -= part;
        // os tanques contam em mB inteiros
        if (h.spare >= 1) h.spare = draw(l, h, h.spare, h.leg.kind() == Leg.Kind.CRUISE);
    }

    // ---------------------------------------------------------------- energia e ar

    static void rezone(ServerLevel l, Habitat h) {
        if (h.zoneLevel != l && h.zoneLevel != null) Air.remove(h.zoneLevel, h.zone);
        if (h.zone == null || h.zoneLevel != l) {
            float air = h.zone == null ? h.pressure : h.zone.pressure;
            double temp = h.zone == null ? Climate.COMFORT : h.zone.temperature;
            h.zone = new AirZone(h.min.offset(h.helm), 0);
            h.zone.pressure = air;
            h.zone.temperature = temp;
            h.zoneLevel = l;
            Air.add(l, h.zone);
        }
        LongOpenHashSet in = new LongOpenHashSet(h.inner.cardinality());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = h.inner.nextSetBit(0); i >= 0; i = h.inner.nextSetBit(i + 1)) { BlockShift.at(p, h.min, h.size, i); in.add(p.asLong()); }
        h.zone.fill(in, h.leak);
    }

    /** A cada meio segundo. */
    static void air(ServerLevel l, Habitat h, long now) {
        if (h.zone == null || h.zoneLevel != l) rezone(l, h);
        AirZone z = h.zone;
        int size = Math.max(1, h.inner.cardinality());
        Climate out = Climate.at(l, h.min.offset(h.helm));
        boolean powered = h.supports > 0 && h.energy >= 40 + size / 100;
        if (powered) h.energy -= 40 + size / 100;
        double rest = powered ? Climate.COMFORT : out.temperature();
        z.temperature += (rest - z.temperature) * (powered ? 0.05 : 0.004);
        if (h.leak != null) {
            BlockPos hole = h.min.offset(h.leak);
            if (out.breathable()) { z.pressure = 1; h.pressure = 1; return; }
            z.pressure = Math.max(0, z.pressure - Math.clamp(100F / size, 0.004F, 1 / 30F));
            if (z.pressure > 0.05F) {
                l.sendParticles(ParticleTypes.CLOUD, hole.getX() + 0.5, hole.getY() + 0.5, hole.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.12);
                if (now % 40 == 0) for (ServerPlayer p : l.players()) if (h.holds(p.position())) l.playSound(null, p.blockPosition(), Sfx.of("alarm.pressure"), SoundSource.BLOCKS, 0.8F, 1);
            }
        } else if (out.breathable()) z.pressure = Math.min(1, z.pressure + 0.05F);
        else if (!powered) z.pressure = Math.max(0, z.pressure - 0.002F);
        else {
            boolean fed = true;
            if (z.pressure < 1) {
                float add = Math.min(1 - z.pressure, Math.clamp(400F / size, 0.01F, 0.1F));
                fed = breathe(l, h, Math.max(1, Math.round(add * size / 8)));
                if (fed) z.pressure += add;
            }
            if (now % 20 == 0) {
                int people = 0;
                for (ServerPlayer p : l.players()) if (h.holds(p.position())) people++;
                h.airDebt += Math.max(0, people - (double) h.plants / PLANTS_PER_PERSON);
                if (h.airDebt >= 1) { int n = (int) h.airDebt; h.airDebt -= n; fed &= breathe(l, h, n); }
            }
            if (!fed) z.pressure = Math.max(0, z.pressure - 0.004F);
        }
        h.pressure = z.pressure;
    }

    /** Uma asa manda o que gerou; a nave guarda no que tem de bateria. */
    static void charge(Habitat h, int fe) { h.energy = Math.min(energyMax(h), h.energy + fe); }

    static Body here(Habitat h) { return Universe.SOL.body(h.leg.from()); }
}
