package dev.spacecraft.life.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spacecraft.life.LifeContent;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Montagem por etapas de nave, sonda ou satelite no Hangar. */
public record AssemblyRecipe(int tier, ItemStack result, List<Stage> stages) implements Recipe<MachineRecipe.Input> {
    /** @param name chave de lingua assembly.spacecraft.stage.nome */
    public record Stage(String name, int ticks, int energy, List<SizedIngredient> items) {
        static final Codec<Stage> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Stage::name),
                Codec.intRange(1, 72000).fieldOf("ticks").forGetter(Stage::ticks),
                Codec.intRange(0, 100000).fieldOf("energy").forGetter(Stage::energy),
                SizedIngredient.FLAT_CODEC.listOf(1, 8).fieldOf("items").forGetter(Stage::items)).apply(i, Stage::new));
    }

    public static final MapCodec<AssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 9).fieldOf("tier").forGetter(AssemblyRecipe::tier),
            ItemStack.CODEC.fieldOf("result").forGetter(AssemblyRecipe::result),
            Stage.CODEC.listOf(1, 8).fieldOf("stages").forGetter(AssemblyRecipe::stages)).apply(i, AssemblyRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> STREAM = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    @Override public boolean matches(MachineRecipe.Input in, Level l) { return false; }
    @Override public ItemStack assemble(MachineRecipe.Input in, HolderLookup.Provider r) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return result; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return LifeContent.ASSEMBLY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return LifeContent.ASSEMBLY_RECIPE.get(); }

    public static final class Serializer implements RecipeSerializer<AssemblyRecipe> {
        @Override public MapCodec<AssemblyRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> streamCodec() { return STREAM; }
    }
}
