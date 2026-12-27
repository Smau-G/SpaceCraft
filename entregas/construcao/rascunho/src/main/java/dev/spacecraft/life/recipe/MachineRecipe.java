package dev.spacecraft.life.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spacecraft.life.LifeContent;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/** Receita de qualquer maquina. body limita a um corpo celeste (coletor atmosferico). */
public record MachineRecipe(String machine, List<SizedIngredient> inputs, Optional<FluidStack> fluidIn, List<ItemStack> outputs,
                            List<FluidStack> fluidOut, int ticks, int energy, Optional<String> body) implements Recipe<MachineRecipe.Input> {

    public record Input(List<ItemStack> stacks) implements RecipeInput {
        @Override public ItemStack getItem(int i) { return stacks.get(i); }
        @Override public int size() { return stacks.size(); }
    }

    public static final MapCodec<MachineRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("machine").forGetter(MachineRecipe::machine),
            SizedIngredient.FLAT_CODEC.listOf(0, 4).optionalFieldOf("inputs", List.of()).forGetter(MachineRecipe::inputs),
            FluidStack.CODEC.optionalFieldOf("fluid_in").forGetter(MachineRecipe::fluidIn),
            ItemStack.CODEC.listOf(0, 2).optionalFieldOf("outputs", List.of()).forGetter(MachineRecipe::outputs),
            FluidStack.CODEC.listOf(0, 2).optionalFieldOf("fluid_out", List.of()).forGetter(MachineRecipe::fluidOut),
            Codec.intRange(1, 72000).fieldOf("ticks").forGetter(MachineRecipe::ticks),
            Codec.intRange(0, 100000).fieldOf("energy").forGetter(MachineRecipe::energy),
            Codec.STRING.optionalFieldOf("body").forGetter(MachineRecipe::body)).apply(i, MachineRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> STREAM = net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    /** Quanto tirar de cada espaco, ou null se nao da. */
    public int[] take(List<ItemStack> slots) {
        int[] take = new int[slots.size()];
        for (SizedIngredient in : inputs) {
            int need = in.count();
            for (int s = 0; s < slots.size() && need > 0; s++) {
                ItemStack st = slots.get(s);
                if (st.isEmpty() || !in.ingredient().test(st)) continue;
                int n = Math.min(need, st.getCount() - take[s]);
                take[s] += n;
                need -= n;
            }
            if (need > 0) return null;
        }
        return take;
    }

    public boolean uses(ItemStack st) {
        for (SizedIngredient in : inputs) if (in.ingredient().test(st)) return true;
        return false;
    }

    @Override public boolean matches(Input in, Level level) { return take(in.stacks) != null; }
    @Override public ItemStack assemble(Input in, HolderLookup.Provider r) { return getResultItem(r).copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0); }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return LifeContent.MACHINE_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return LifeContent.MACHINE_RECIPE.get(); }

    public static final class Serializer implements RecipeSerializer<MachineRecipe> {
        @Override public MapCodec<MachineRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() { return STREAM; }
    }
}
