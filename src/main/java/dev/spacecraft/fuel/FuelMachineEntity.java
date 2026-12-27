package dev.spacecraft.fuel;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.life.ship.Vessel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** O controlador de qualquer maquina de combustivel: tanques, itens, calor e o trabalho de cada uma. */
public class FuelMachineEntity extends GeneratingKineticBlockEntity {
    /** O que o motor faz com cada combustivel: esforco por rpm e gasto em mB por tick. */
    public record Burn(int stress, int rate) {}
    public static final Map<String, Burn> BURNS = Map.of("ethanol", new Burn(80, 2), "naphtha", new Burn(96, 2), "kerosene", new Burn(112, 2), "diesel", new Burn(128, 2),
            "rp1", new Burn(144, 2), "heavy_oil", new Burn(64, 2), "methane", new Burn(72, 3), "hydrogen", new Burn(56, 3));
    private static final int ENGINE_RPM = 128;
    /** Alcance do braco da torre de abastecimento, em blocos. */
    private static final double REACH = 12;

    public enum State { IDLE, FULL, COLD, COLD_SUPER, SLOW, RUN, DRY, NO_SHIP, WRONG, SHIP }

    public final FuelMachine machine;
    public final FluidTank[] tanks;
    public final ItemStackHandler itemsIn, itemsOut;
    public State state = State.IDLE;
    /** Riqueza do poco, ou quanto a nave ja tem, 0 a 100. */
    public int value;
    private float progress;
    private FuelRecipe recipe;
    private boolean search = true, dirty;
    private Burn burning;
    /** Para onde a torre aponta, em graus a partir da frente dela, quanto a lanca sai e quanto a mangueira desce, em blocos. */
    public float aim;
    public double drop, slide;

    // so no cliente, para os movimentos
    public float phase, phaseOld, arm, armOld, hose, hoseOld, boom, boomOld;
    public final float[] level, levelOld;

    public FuelMachineEntity(BlockEntityType<?> t, BlockPos p, BlockState s) {
        super(t, p, s);
        machine = ((FuelBlock) s.getBlock()).machine;
        tanks = new FluidTank[machine.inputs + machine.outputs];
        for (int i = 0; i < tanks.length; i++) tanks[i] = new FluidTank(machine.capacity) { @Override protected void onContentsChanged() { changed(); } };
        itemsIn = new ItemStackHandler(machine.slots) {
            @Override protected void onContentsChanged(int slot) { changed(); }
            @Override public boolean isItemValid(int slot, ItemStack st) {
                for (int i = 0; i < getSlots(); i++) if (i != slot && ItemStack.isSameItemSameComponents(getStackInSlot(i), st)) return false;
                return wants(st);
            }
        };
        itemsOut = new ItemStackHandler(machine.slots) { @Override protected void onContentsChanged(int slot) { changed(); } };
        level = new float[tanks.length];
        levelOld = new float[tanks.length];
        setLazyTickRate(10);
    }

    private void changed() {
        search = dirty = true;
        setChanged();
    }

    public Direction facing() { return getBlockState().getValue(FuelBlock.FACING); }
    /** Posicao no mundo de um ponto da estrutura, em pixels. */
    public Vec3 point(double x, double y, double z) {
        var c = machine.cells.get(machine.controller);
        double dx = x / 16 - c.getX() - 0.5, dy = y / 16 - c.getY(), dz = z / 16 - c.getZ() - 0.5;
        return Vec3.atBottomCenterOf(worldPosition).add(switch (facing()) {
            case EAST -> new Vec3(-dz, dy, dx);
            case SOUTH -> new Vec3(-dx, dy, -dz);
            case WEST -> new Vec3(dz, dy, -dx);
            default -> new Vec3(dx, dy, dz);
        });
    }

    // ------------------------------------------------ trabalho

    @Override public void tick() {
        super.tick();
        if (level() == null) return;
        if (level().isClientSide) { animate(); return; }
        State was = state;
        int old = value;
        switch (machine) {
            case PUMPJACK -> pump((ServerLevel) level());
            case COMBUSTION_ENGINE -> burn();
            case CRYOGENIC_SPHERE -> state = State.IDLE;
            case FUEL_TOWER -> { process(); if (level().getGameTime() % 5 == 0) refuel(); }
            default -> process();
        }
        if (was != state || Math.abs(old - value) > 0) dirty = true;
        if (dirty && (level().getGameTime() + worldPosition.hashCode()) % 5 == 0) {
            dirty = false;
            sendData();
            level().updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private net.minecraft.world.level.Level level() { return getLevel(); }
    private float power() { return Math.abs(getSpeed()) / 64; }

    private void pump(ServerLevel l) {
        String f = OilField.fluid(l, worldPosition);
        BlockPos well = machine.at(worldPosition, machine.controller, machine.in.isEmpty() ? machine.out.get(0).part() : 0, facing());
        value = (int) Math.round(100 * OilField.richness(l, well));
        if (f == null || value == 0) { state = State.DRY; return; }
        if (getSpeed() == 0) { state = State.SLOW; return; }
        progress += power() * 5 * value / 100;
        int n = (int) progress;
        if (n < 1) return;
        FluidStack oil = new FluidStack(FuelContent.fluid(f), n);
        if (tanks[0].fill(oil, IFluidHandler.FluidAction.SIMULATE) < n) { state = State.FULL; progress = 0; return; }
        progress -= n;
        tanks[0].fill(oil, IFluidHandler.FluidAction.EXECUTE);
        // o gas que vem junto; se ninguem usar, a sobra se perde
        if (f.equals("crude_oil") && l.getGameTime() % 4 == 0) tanks[1].fill(new FluidStack(FuelContent.fluid("methane"), n), IFluidHandler.FluidAction.EXECUTE);
        state = State.RUN;
    }

    private void burn() {
        String f = tanks[0].isEmpty() ? "" : path(tanks[0].getFluid());
        Burn b = BURNS.get(f);
        boolean go = b != null && tanks[0].getFluidAmount() >= b.rate && !level().hasNeighborSignal(worldPosition);
        if (go) tanks[0].drain(b.rate, IFluidHandler.FluidAction.EXECUTE);
        state = go ? State.RUN : State.IDLE;
        Burn now = go ? b : null;
        if (now != burning) {
            burning = now;
            updateGeneratedRotation();
            if (hasNetwork()) getOrCreateNetwork().updateCapacityFor(this, calculateAddedStressCapacity());
        }
    }

    @Override public float getGeneratedSpeed() { return machine == FuelMachine.COMBUSTION_ENGINE && burning != null ? convertToDirection(ENGINE_RPM, facing().getOpposite()) : 0; }
    @Override public float calculateAddedStressCapacity() {
        if (machine != FuelMachine.COMBUSTION_ENGINE) return super.calculateAddedStressCapacity();
        lastCapacityProvided = burning == null ? 0 : burning.stress;
        return lastCapacityProvided;
    }

    private HeatLevel heat() {
        BlockPos p = machine.at(worldPosition, machine.controller, 0, facing()).offset(new BlockPos(new BlockPos(1, 0, 1).subtract(machine.cells.get(0))).rotate(FuelMachine.turn(facing())));
        return BlazeBurnerBlock.getHeatLevelOf(level().getBlockState(p));
    }

    private void process() {
        if (search || level().getGameTime() % 40 == 0) {
            search = false;
            FuelRecipe r = find();
            if (r != recipe) { recipe = r; progress = 0; }
        }
        if (recipe == null) { state = State.IDLE; return; }
        float speed = machine.impact > 0 ? power() : 1;
        if (speed == 0) { state = State.SLOW; return; }
        if (recipe.heat() != HeatCondition.NONE) {
            HeatLevel h = heat();
            if (!recipe.heat().testBlazeBurner(h)) { state = recipe.heat() == HeatCondition.SUPERHEATED ? State.COLD_SUPER : State.COLD; return; }
            if (h == HeatLevel.SEETHING && recipe.heat() == HeatCondition.HEATED) speed *= 2;
        }
        if (!fits(recipe)) { state = State.FULL; return; }
        state = State.RUN;
        progress += speed;
        for (int i = 0; i < 16 && progress >= recipe.ticks() && has(recipe) && fits(recipe); i++) {
            progress -= recipe.ticks();
            craft(recipe);
        }
        progress = Math.min(progress, recipe.ticks());
    }

    private List<FuelRecipe> recipes() {
        List<FuelRecipe> out = new ArrayList<>();
        for (RecipeHolder<FuelRecipe> h : level().getRecipeManager().getAllRecipesFor(FuelContent.RECIPE.get())) if (h.value().machine().equals(machine.id)) out.add(h.value());
        return out;
    }

    /** A receita com mais ingredientes ganha, para o deuterio puro nao roubar a vez do helio-3. */
    private FuelRecipe find() {
        FuelRecipe best = null;
        for (FuelRecipe r : recipes()) if (has(r) && (best == null || r.fluids().size() + r.items().size() > best.fluids().size() + best.items().size())) best = r;
        return best;
    }

    private boolean has(FuelRecipe r) {
        if (r.air().isPresent()) return tanks[0].isEmpty() && OilField.Air.at(level(), worldPosition).id.equals(r.air().get());
        for (var f : r.fluids()) if (tankWith(f) < 0) return false;
        for (var i : r.items()) if (slotWith(i) < 0) return false;
        return true;
    }

    private int tankWith(net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient f) {
        for (int i = 0; i < machine.inputs; i++) if (f.test(tanks[i].getFluid())) return i;
        return -1;
    }
    private int slotWith(net.neoforged.neoforge.common.crafting.SizedIngredient f) {
        for (int i = 0; i < itemsIn.getSlots(); i++) if (f.test(itemsIn.getStackInSlot(i))) return i;
        return -1;
    }

    private boolean fits(FuelRecipe r) {
        for (int i = 0; i < r.fluidsOut().size(); i++) if (tanks[machine.inputs + i].fill(r.fluidsOut().get(i), IFluidHandler.FluidAction.SIMULATE) < r.fluidsOut().get(i).getAmount()) return false;
        for (var o : r.itemsOut()) if (!ItemHandlerHelper.insertItem(itemsOut, o.item().copy(), true).isEmpty()) return false;
        return true;
    }

    private void craft(FuelRecipe r) {
        for (var f : r.fluids()) tanks[tankWith(f)].drain(f.amount(), IFluidHandler.FluidAction.EXECUTE);
        for (var i : r.items()) itemsIn.extractItem(slotWith(i), i.count(), false);
        for (int i = 0; i < r.fluidsOut().size(); i++) tanks[machine.inputs + i].fill(r.fluidsOut().get(i).copy(), IFluidHandler.FluidAction.EXECUTE);
        for (var o : r.itemsOut()) if (level().random.nextFloat() < o.chance()) ItemHandlerHelper.insertItem(itemsOut, o.item().copy(), false);
    }

    // ------------------------------------------------ abastecer naves

    private void refuel() {
        Vec3 pivot = point(24, 0, 36);
        FluidTank t = tanks[2];
        Entity best = null;
        double near = REACH * REACH;
        for (Entity e : level().getEntities((Entity) null, new AABB(pivot, pivot).inflate(REACH, 8, REACH), e -> e instanceof Vessel v && v.sheet() != null && !e.isVehicle())) {
            double d = e.distanceToSqr(pivot.x, e.getY(), pivot.z);
            if (d < near) { near = d; best = e; }
        }
        if (best == null) {
            if (drop != 0 || slide != 0) dirty = true;
            drop = slide = 0;
            value = 0;
            if (state == State.IDLE) state = State.NO_SHIP;
            return;
        }
        Vessel v = (Vessel) best;
        Vec3 d = best.position().subtract(pivot);
        float to = (float) Math.toDegrees(Math.atan2(d.x, -d.z)) - facing().toYRot() - 180;
        if (Math.abs(net.minecraft.util.Mth.wrapDegrees(to - aim)) > 0.5f) { aim = net.minecraft.util.Mth.wrapDegrees(to); dirty = true; }
        double down = Math.clamp(point(24, 62, 0).y - best.getBoundingBox().maxY, 0, 3.4);
        if (Math.abs(down - drop) > 0.05) { drop = down; dirty = true; }
        double out = Math.clamp(Math.hypot(d.x, d.z) - 3.5, 0, 2.6);
        if (Math.abs(out - slide) > 0.05) { slide = out; dirty = true; }
        Fuel.Ship s = v.sheet();
        value = Math.min(100, v.fuel() * 100 / Math.max(1, s.tank()));
        if (t.isEmpty() || getSpeed() == 0) return;
        String id = path(t.getFluid());
        if (!s.accepts(id) || v.fuel() > 0 && !s.fluid().equals(id)) { state = State.WRONG; return; }
        int n = Math.min(Math.min(s.tank() - v.fuel(), t.getFluidAmount()), Math.max(1, (int) (power() * 100)));
        state = State.SHIP;
        if (n <= 0) return;
        if (v.fuel() == 0) v.setFuelId(id);
        t.drain(n, IFluidHandler.FluidAction.EXECUTE);
        v.setFuel(v.fuel() + n);
        if (level().getGameTime() % 40 == 0) AllSoundEvents.SPOUTING.playOnServer(level(), best.blockPosition(), 0.6f, 0.8f);
    }

    private static String path(FluidStack f) { return BuiltInRegistries.FLUID.getKey(f.getFluid()).getPath(); }

    // ------------------------------------------------ canos, funis e mao

    private boolean usable(FluidStack f) {
        if (machine == FuelMachine.CRYOGENIC_SPHERE) return true;
        if (machine == FuelMachine.COMBUSTION_ENGINE) return BURNS.containsKey(path(f)) && BuiltInRegistries.FLUID.getKey(f.getFluid()).getNamespace().equals(dev.spacecraft.SpaceCraft.ID);
        for (FuelRecipe r : recipes()) for (var i : r.fluids()) if (i.ingredient().test(f)) return true;
        return false;
    }

    private int fillInput(FluidStack f, IFluidHandler.FluidAction a) {
        if (f.isEmpty()) return 0;
        for (int i = 0; i < machine.inputs; i++) if (!tanks[i].isEmpty() && FluidStack.isSameFluidSameComponents(tanks[i].getFluid(), f)) return tanks[i].fill(f, a);
        if (!usable(f)) return 0;
        for (int i = 0; i < machine.inputs; i++) if (tanks[i].isEmpty()) return tanks[i].fill(f, a);
        return 0;
    }

    /** Junta de alguns tanques: enche pelas entradas e esvazia pelos listados, na ordem. */
    private final class Mouth implements IFluidHandler {
        final int[] ids;
        final boolean fill, drain;

        Mouth(boolean fill, boolean drain, int... ids) { this.fill = fill; this.drain = drain; this.ids = ids; }

        @Override public int getTanks() { return ids.length; }
        @Override public FluidStack getFluidInTank(int i) { return tanks[ids[i]].getFluid(); }
        @Override public int getTankCapacity(int i) { return machine.capacity; }
        @Override public boolean isFluidValid(int i, FluidStack f) { return fill && usable(f); }
        @Override public int fill(FluidStack f, FluidAction a) { return fill ? fillInput(f, a) : 0; }
        @Override public FluidStack drain(FluidStack f, FluidAction a) {
            if (drain) for (int i : ids) if (FluidStack.isSameFluidSameComponents(tanks[i].getFluid(), f)) return tanks[i].drain(f, a);
            return FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int n, FluidAction a) {
            if (drain) for (int i : ids) if (!tanks[i].isEmpty()) return tanks[i].drain(n, a);
            return FluidStack.EMPTY;
        }
    }

    /** O que um cano encontra nesta face desta parte; null se ali nao ha boca. */
    public IFluidHandler port(int part, Direction side) {
        if (side == null) return hand();
        int p = machine.portAt(part, side, facing());
        if (p < 0) return null;
        if (machine == FuelMachine.CRYOGENIC_SPHERE) return new Mouth(true, true, 0);
        if (p >= 100) return new Mouth(false, true, machine.inputs + p - 100);
        int[] in = new int[machine.inputs];
        for (int i = 0; i < in.length; i++) in[i] = i;
        return new Mouth(true, false, in);
    }

    /** Balde na mao: enche entradas e tira primeiro das saidas. */
    public IFluidHandler hand() {
        int[] all = new int[tanks.length];
        for (int i = 0; i < all.length; i++) all[i] = (i + machine.inputs) % all.length;
        return new Mouth(true, true, all);
    }

    /** Funil e calha: qualquer lado poe ingrediente e tira produto. */
    public final IItemHandler hopper = new IItemHandler() {
        @Override public int getSlots() { return machine.slots * 2; }
        @Override public ItemStack getStackInSlot(int i) { return i < machine.slots ? itemsIn.getStackInSlot(i) : itemsOut.getStackInSlot(i - machine.slots); }
        @Override public ItemStack insertItem(int i, ItemStack st, boolean sim) { return i < machine.slots && itemsIn.isItemValid(i, st) ? itemsIn.insertItem(i, st, sim) : st; }
        @Override public ItemStack extractItem(int i, int n, boolean sim) { return i < machine.slots ? ItemStack.EMPTY : itemsOut.extractItem(i - machine.slots, n, sim); }
        @Override public int getSlotLimit(int i) { return 64; }
        @Override public boolean isItemValid(int i, ItemStack st) { return i < machine.slots && itemsIn.isItemValid(i, st); }
    };

    public boolean wants(ItemStack st) {
        if (level() == null) return true;
        for (FuelRecipe r : recipes()) for (var i : r.items()) if (i.ingredient().test(st)) return true;
        return false;
    }
    public ItemStack insert(ItemStack st) {
        for (int i = 0; i < machine.slots && !st.isEmpty(); i++) if (itemsIn.isItemValid(i, st)) st = itemsIn.insertItem(i, st, false);
        return st;
    }
    public boolean holds() {
        for (int i = 0; i < machine.slots * 2; i++) if (!hopper.getStackInSlot(i).isEmpty()) return true;
        return false;
    }
    /** Mao vazia: leva o produto pronto; se nao houver, devolve os ingredientes. */
    public void take(Player who) {
        boolean any = false;
        for (ItemStackHandler h : new ItemStackHandler[]{itemsOut, itemsIn}) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack st = h.extractItem(i, 64, false);
                if (!st.isEmpty()) { ItemHandlerHelper.giveItemToPlayer(who, st); any = true; }
            }
            if (any) return;
        }
    }

    public int signal() {
        long a = 0, c = 0;
        for (int i = machine.outputs > 0 ? machine.inputs : 0; i < tanks.length; i++) { a += tanks[i].getFluidAmount(); c += machine.capacity; }
        return a == 0 ? 0 : (int) (1 + a * 14 / c);
    }

    @Override public void destroy() {
        super.destroy();
        for (ItemStackHandler h : new ItemStackHandler[]{itemsIn, itemsOut}) for (int i = 0; i < h.getSlots(); i++) Block.popResource(level(), worldPosition, h.getStackInSlot(i));
    }

    // ------------------------------------------------ dados

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client);
        ListTag l = new ListTag();
        for (FluidTank k : tanks) l.add(k.writeToNBT(r, new CompoundTag()));
        t.put("Tanks", l);
        t.put("In", itemsIn.serializeNBT(r));
        t.put("Out", itemsOut.serializeNBT(r));
        t.putFloat("Progress", progress);
        t.putBoolean("Burning", burning != null);
        t.putString("State", state.name());
        t.putInt("Value", value);
        t.putFloat("Aim", aim);
        t.putDouble("Drop", drop);
        t.putDouble("Slide", slide);
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        ListTag l = t.getList("Tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(l.size(), tanks.length); i++) tanks[i].readFromNBT(r, l.getCompound(i));
        if (machine.slots > 0) {
            itemsIn.deserializeNBT(r, t.getCompound("In"));
            itemsOut.deserializeNBT(r, t.getCompound("Out"));
        }
        progress = t.getFloat("Progress");
        burning = t.getBoolean("Burning") && !tanks[0].isEmpty() ? BURNS.get(path(tanks[0].getFluid())) : null;
        try { state = State.valueOf(t.getString("State")); } catch (IllegalArgumentException e) { state = State.IDLE; }
        value = t.getInt("Value");
        aim = t.getFloat("Aim");
        drop = t.getDouble("Drop");
        slide = t.getDouble("Slide");
        super.read(t, r, client);
    }

    @Override protected AABB createRenderBoundingBox() { return new AABB(worldPosition).inflate(10, 9, 10); }

    // ------------------------------------------------ oculos do Create

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneak) {
        CreateLang.builder().add(getBlockState().getBlock().getName()).forGoggles(out);
        if (machine != FuelMachine.CRYOGENIC_SPHERE) {
            Component c = switch (state) {
                case RUN -> tr("run").withStyle(ChatFormatting.GREEN);
                case DRY -> tr("dry").withStyle(ChatFormatting.RED);
                case SHIP -> Component.translatable("spacecraft.fuel.ship", value).withStyle(ChatFormatting.GREEN);
                case IDLE, NO_SHIP -> tr(state.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY);
                default -> tr(state.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GOLD);
            };
            CreateLang.builder().add(c).forGoggles(out, 1);
        }
        if (machine == FuelMachine.PUMPJACK && value > 0) CreateLang.builder().add(Component.translatable("spacecraft.fuel.oil", value).withStyle(ChatFormatting.AQUA)).forGoggles(out, 1);
        for (int i = 0; i < tanks.length; i++) {
            String k = machine == FuelMachine.CRYOGENIC_SPHERE ? "stored" : i < machine.inputs ? "in" : machine == FuelMachine.FUEL_TOWER ? "mixed" : "out";
            if (i == 0 || i == machine.inputs) CreateLang.builder().add(tr(k).withStyle(ChatFormatting.GRAY)).forGoggles(out);
            FluidStack f = tanks[i].getFluid();
            if (f.isEmpty()) CreateLang.builder().add(tr("empty").withStyle(ChatFormatting.DARK_GRAY)).forGoggles(out, 1);
            else CreateLang.builder().add(f.getHoverName().copy().withStyle(ChatFormatting.GRAY)).text(" ").add(CreateLang.number(f.getAmount()).add(CreateLang.translate("generic.unit.millibuckets")).style(ChatFormatting.GOLD))
                    .text(ChatFormatting.DARK_GRAY, " / ").add(CreateLang.number(machine.capacity).add(CreateLang.translate("generic.unit.millibuckets")).style(ChatFormatting.DARK_GRAY)).forGoggles(out, 1);
        }
        for (int i = 0; i < machine.slots * 2; i++) {
            ItemStack st = hopper.getStackInSlot(i);
            if (!st.isEmpty()) CreateLang.builder().add(st.getHoverName().copy().withStyle(i < machine.slots ? ChatFormatting.GRAY : ChatFormatting.GREEN)).text(ChatFormatting.GRAY, " x" + st.getCount()).forGoggles(out, 1);
        }
        super.addToGoggleTooltip(out, sneak);
        return true;
    }

    private static net.minecraft.network.chat.MutableComponent tr(String k) { return Component.translatable("spacecraft.fuel." + k); }

    // ------------------------------------------------ movimento e vapor

    private void animate() {
        phaseOld = phase;
        armOld = arm;
        hoseOld = hose;
        boomOld = boom;
        phase += switch (machine) {
            case PUMPJACK -> getSpeed() * 0.075f;
            case COMBUSTION_ENGINE -> getSpeed() * 0.3f;
            default -> 0;
        };
        float d = net.minecraft.util.Mth.wrapDegrees(aim - arm);
        arm += Math.clamp(d, -1.5f, 1.5f);
        // gira, estica e so entao desce a mangueira
        boom += (float) Math.clamp((Math.abs(d) < 8 ? slide : 0) - boom, -0.05, 0.05);
        hose += (float) Math.clamp((Math.abs(d) < 2 && Math.abs(slide - boom) < 0.1 ? drop : 0) - hose, -0.06, 0.06);
        for (int i = 0; i < tanks.length; i++) {
            levelOld[i] = level[i];
            level[i] += (tanks[i].getFluidAmount() / (float) machine.capacity - level[i]) * 0.15f;
        }
        if (state != State.RUN && state != State.SHIP) return;
        var r = level().random;
        switch (machine) {
            case DISTILLATION_TOWER -> { if (r.nextInt(3) == 0) puff(24, 121, 24, 0.05, true); }
            case CHEMICAL_REACTOR -> { if (r.nextInt(12) == 0) puff(41, 67, 24, 0.03, true); }
            case COMBUSTION_ENGINE -> { if (r.nextInt(2) == 0) smoke(r.nextBoolean() ? 3 : 45, 47, 39); }
            case CRYOGENIC_PLANT -> { if (r.nextInt(3) == 0) frost(36 + r.nextInt(21) - 10, 48, 36 + r.nextInt(21) - 10); }
            case FUEL_TOWER -> { if (state == State.SHIP && hose > drop - 0.3) { Vec3 n = nozzle(1); level().addParticle(ParticleTypes.CLOUD, n.x, n.y, n.z, (r.nextDouble() - .5) * .06, -0.02, (r.nextDouble() - .5) * .06); } }
            default -> {}
        }
    }

    /** Ponta da mangueira no mundo. */
    public Vec3 nozzle(float pt) {
        double a = Math.toRadians(armOld + (arm - armOld) * pt), h = hoseOld + (hose - hoseOld) * pt, r = 56 + 16 * (boomOld + (boom - boomOld) * pt);
        return point(24 + Math.sin(a) * r, 62 - h * 16, 36 - Math.cos(a) * r);
    }
    private void puff(double x, double y, double z, double up, boolean big) {
        Vec3 p = point(x, y, z);
        level().addParticle(big ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE, p.x, p.y, p.z, 0.01, up, 0.01);
    }
    private void smoke(double x, double y, double z) {
        Vec3 p = point(x, y, z);
        level().addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0.06, 0);
    }
    private void frost(double x, double y, double z) {
        Vec3 p = point(x, y, z);
        level().addParticle(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 0, -0.01, 0);
    }
}
