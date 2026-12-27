package dev.spacecraft.life.machine;

import dev.spacecraft.core.Body;
import dev.spacecraft.life.env.Climate;
import dev.spacecraft.life.recipe.MachineRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Maquinas que seguem receitas. */
public class ProcessorEntity extends MachineEntity {
    private MachineRecipe now;

    public ProcessorEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    @Override protected boolean accepts(int slot, ItemStack st) {
        for (MachineRecipe r : Recipes.of(level, kind)) if (r.uses(st)) return true;
        return false;
    }

    @Override protected boolean acceptsFluid(FluidStack f) {
        if (level == null) return true;
        for (MachineRecipe r : Recipes.of(level, kind)) if (r.fluidIn().isPresent() && FluidStack.isSameFluid(r.fluidIn().get(), f)) return true;
        return false;
    }

    private List<ItemStack> inputs() {
        List<ItemStack> l = new ArrayList<>(kind.in);
        for (int i = 0; i < kind.in; i++) l.add(items.getStackInSlot(i));
        return l;
    }

    @Override protected void work(ServerLevel level) { for (int i = pace(); i > 0; i--) step(level); }

    private void step(ServerLevel level) {
        if (dirty || now == null && level.getGameTime() % 40 == 0) {
            dirty = false;
            MachineRecipe r = find(level);
            if (r != now) { if (now != null || progressMax != 0) progress = 0; now = r; progressMax = r == null ? 0 : r.ticks(); }
        }
        if (now == null) { progress = 0; lit(false); return; }
        if (!energy.use(now.energy())) {
            status = "no_power";
            // Sem energia o trabalho esfria devagar, nao some.
            if (progress > 0 && level.getGameTime() % 4 == 0) progress--;
            lit(false);
            return;
        }
        status = "working";
        lit(true);
        // A batida da prensa cai aos 16 ticks do som.
        if (kind == MachineKind.PRESS && progress % 50 == 0) level.playSound(null, worldPosition, dev.spacecraft.life.Sfx.of("machine.press"), net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1);
        if (++progress >= now.ticks()) { progress = 0; finish(); dirty = true; }
        setChanged();
    }

    private MachineRecipe find(ServerLevel level) {
        status = "idle";
        List<ItemStack> in = inputs();
        for (MachineRecipe r : Recipes.of(level, kind)) {
            if (r.take(in) == null) continue;
            if (r.body().isPresent() && !here(level, r.body().get())) continue;
            if (r.fluidIn().isPresent() && !has(r.fluidIn().get())) { status = "no_fluid"; continue; }
            if (!room(r)) { status = "full"; continue; }
            return r;
        }
        if (kind == MachineKind.COLLECTOR && status.equals("idle")) status = "no_atmosphere";
        return null;
    }

    private boolean here(ServerLevel level, String body) {
        Climate c = Climate.at(level, worldPosition);
        Body b = c.body();
        if (body.equals("air")) return c.pressure() >= 0.005 && level.canSeeSky(worldPosition.above());
        return b != null && b.id.equals(body) && c.pressure() > 0 && level.canSeeSky(worldPosition.above());
    }

    private boolean has(FluidStack f) {
        return kind.tanksIn > 0 && FluidStack.isSameFluidSameComponents(tanks[0].getFluid(), f) && tanks[0].getFluidAmount() >= f.getAmount();
    }

    private boolean room(MachineRecipe r) {
        // Cada resultado tem o proprio espaco; a sobra (segundo resultado) nao trava a maquina.
        if (!r.outputs().isEmpty() && !items.getStackInSlot(kind.in).isEmpty()) {
            ItemStack a = items.getStackInSlot(kind.in), b = r.outputs().get(0);
            if (!ItemStack.isSameItemSameComponents(a, b) || a.getCount() + b.getCount() > a.getMaxStackSize()) return false;
        }
        boolean any = r.fluidOut().isEmpty() || !r.outputs().isEmpty();
        for (int i = 0; i < r.fluidOut().size(); i++) {
            FluidStack f = r.fluidOut().get(i);
            if (tanks[kind.tanksIn + i].fill(f, FluidAction.SIMULATE) == f.getAmount()) any = true;
        }
        return any;
    }

    private void finish() {
        int[] take = now.take(inputs());
        if (take == null) return;
        for (int i = 0; i < take.length; i++) if (take[i] > 0) {
            ItemStack st = items.getStackInSlot(i), rest = st.getCraftingRemainingItem();
            items.extractItem(i, take[i], false);
            if (!rest.isEmpty()) {
                rest = rest.copyWithCount(take[i]);
                if (items.getStackInSlot(i).isEmpty()) items.setStackInSlot(i, rest); else net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), rest);
            }
        }
        now.fluidIn().ifPresent(f -> tanks[0].drain(f.getAmount(), FluidAction.EXECUTE));
        for (int i = 0; i < now.outputs().size(); i++) {
            int slot = kind.in + i;
            if (slot >= items.getSlots()) break;
            ItemStack a = items.getStackInSlot(slot), b = now.outputs().get(i);
            if (a.isEmpty()) items.setStackInSlot(slot, b.copy());
            else if (ItemStack.isSameItemSameComponents(a, b)) items.setStackInSlot(slot, a.copyWithCount(Math.min(a.getMaxStackSize(), a.getCount() + b.getCount())));
        }
        for (int i = 0; i < now.fluidOut().size(); i++) tanks[kind.tanksIn + i].fill(now.fluidOut().get(i).copy(), FluidAction.EXECUTE);
    }
}
