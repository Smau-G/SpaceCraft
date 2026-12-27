package dev.spacecraft.fuel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * spacecraft:fuel_process. `ticks` vale para 64 rpm (ou calor comum, na torre); a saida de fluido numero n vai para a boca n da maquina.
 * `air` so vale para a usina criogenica com a entrada vazia e diz de que ar ela precisa.
 */
public record FuelRecipe(String machine, int ticks, HeatCondition heat, Optional<String> air, List<SizedFluidIngredient> fluids, List<SizedIngredient> items,
                         List<FluidStack> fluidsOut, List<ItemOut> itemsOut) implements Recipe<RecipeInput> {
    public record ItemOut(ItemStack item, float chance) {
        static final Codec<ItemOut> CODEC = RecordCodecBuilder.create(i -> i.group(ItemStack.CODEC.fieldOf("item").forGetter(ItemOut::item),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(ItemOut::chance)).apply(i, ItemOut::new));
        static final StreamCodec<RegistryFriendlyByteBuf, ItemOut> STREAM = StreamCodec.composite(ItemStack.STREAM_CODEC, ItemOut::item, ByteBufCodecs.FLOAT, ItemOut::chance, ItemOut::new);
    }

    private static final MapCodec<FuelRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("machine").forGetter(FuelRecipe::machine),
            Codec.intRange(1, 72000).fieldOf("ticks").forGetter(FuelRecipe::ticks),
            HeatCondition.CODEC.optionalFieldOf("heat", HeatCondition.NONE).forGetter(FuelRecipe::heat),
            Codec.STRING.optionalFieldOf("air").forGetter(FuelRecipe::air),
            SizedFluidIngredient.FLAT_CODEC.listOf(0, 2).optionalFieldOf("fluid_inputs", List.of()).forGetter(FuelRecipe::fluids),
            SizedIngredient.FLAT_CODEC.listOf(0, 3).optionalFieldOf("item_inputs", List.of()).forGetter(FuelRecipe::items),
            FluidStack.CODEC.listOf(0, 4).optionalFieldOf("fluid_outputs", List.of()).forGetter(FuelRecipe::fluidsOut),
            ItemOut.CODEC.listOf(0, 3).optionalFieldOf("item_outputs", List.of()).forGetter(FuelRecipe::itemsOut)).apply(i, FuelRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, FuelRecipe> STREAM = StreamCodec.of((b, r) -> {
        b.writeUtf(r.machine);
        b.writeVarInt(r.ticks);
        HeatCondition.STREAM_CODEC.encode(b, r.heat);
        b.writeUtf(r.air.orElse(""));
        SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(b, r.fluids);
        SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(b, r.items);
        FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(b, r.fluidsOut);
        ItemOut.STREAM.apply(ByteBufCodecs.list()).encode(b, r.itemsOut);
    }, b -> new FuelRecipe(b.readUtf(), b.readVarInt(), HeatCondition.STREAM_CODEC.decode(b), Optional.of(b.readUtf()).filter(s -> !s.isEmpty()),
            SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(b), SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(b),
            FluidStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(b), ItemOut.STREAM.apply(ByteBufCodecs.list()).decode(b)));

    @Override public boolean matches(RecipeInput in, Level l) { return false; }
    @Override public ItemStack assemble(RecipeInput in, HolderLookup.Provider r) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return itemsOut.isEmpty() ? ItemStack.EMPTY : itemsOut.get(0).item; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return FuelContent.SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return FuelContent.RECIPE.get(); }

    public static final class Serializer implements RecipeSerializer<FuelRecipe> {
        @Override public MapCodec<FuelRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, FuelRecipe> streamCodec() { return STREAM; }
    }
}
