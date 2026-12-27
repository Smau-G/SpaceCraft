package dev.spacecraft.life.jei;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.recipe.AssemblyRecipe;
import dev.spacecraft.life.recipe.MachineRecipe;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/** Receitas das maquinas e do hangar no JEI. So carrega se o jogador tiver o JEI. */
@JeiPlugin
public final class LifeJei implements IModPlugin {
    private static final int GRAY = 0xFF555555;
    private static final Map<MachineKind, RecipeType<MachineRecipe>> MACHINE = new EnumMap<>(MachineKind.class);
    private static final RecipeType<AssemblyRecipe> ASSEMBLY = RecipeType.create(SpaceCraft.ID, "assembly", AssemblyRecipe.class);

    static {
        for (MachineKind k : MachineKind.values()) if (k.processor()) MACHINE.put(k, RecipeType.create(SpaceCraft.ID, k.id, MachineRecipe.class));
    }

    @Override public ResourceLocation getPluginUid() { return SpaceCraft.id("life"); }

    private static List<MachineRecipe> recipes(MachineKind k) {
        return Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(LifeContent.MACHINE_RECIPE.get()).stream()
                .map(h -> h.value()).filter(r -> r.machine().equals(k.id)).toList();
    }

    @Override public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper g = r.getJeiHelpers().getGuiHelper();
        MACHINE.forEach((k, t) -> r.addRecipeCategories(new Machine(k, t, g)));
        r.addRecipeCategories(new Assembly(g));
    }

    @Override public void registerRecipes(IRecipeRegistration r) {
        MACHINE.forEach((k, t) -> r.addRecipes(t, recipes(k)));
        r.addRecipes(ASSEMBLY, Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(LifeContent.ASSEMBLY_RECIPE.get()).stream()
                .map(h -> h.value()).sorted(Comparator.comparingInt(AssemblyRecipe::tier)).toList());
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        MACHINE.forEach((k, t) -> { if (!recipes(k).isEmpty()) r.addRecipeCatalysts(t, LifeContent.MACHINES.get(k).get()); });
        r.addRecipeCatalysts(ASSEMBLY, LifeContent.MACHINES.get(MachineKind.ASSEMBLER).get());
    }

    private static mezz.jei.api.runtime.IJeiRuntime runtime;
    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime r) { runtime = r; }
    /** Abre as receitas que fazem este item. */
    public static void show(ItemStack st) {
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, st));
    }

    private static List<ItemStack> stacks(SizedIngredient i) { return Arrays.asList(i.getItems()); }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        private final RecipeType<T> type;
        private final IDrawable icon;
        private final Component title;

        Category(RecipeType<T> type, MachineKind k, IGuiHelper g) {
            this.type = type;
            ItemStack st = new ItemStack(LifeContent.MACHINES.get(k).get());
            icon = g.createDrawableIngredient(VanillaTypes.ITEM_STACK, st);
            title = st.getHoverName();
        }

        @Override public RecipeType<T> getRecipeType() { return type; }
        @Override public Component getTitle() { return title; }
        @Override public IDrawable getIcon() { return icon; }
        static String seconds(int ticks) { return ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.format(java.util.Locale.ROOT, "%.1f", ticks / 20f); }
    }

    private static final class Machine extends Category<MachineRecipe> {
        Machine(MachineKind k, RecipeType<MachineRecipe> t, IGuiHelper g) { super(t, k, g); }
        @Override public int getWidth() { return 150; }
        @Override public int getHeight() { return 56; }

        private static void tank(IRecipeSlotBuilder s, FluidStack f) { s.setFluidRenderer(Math.max(1000, f.getAmount()), false, 16, 34).setStandardSlotBackground().addIngredient(NeoForgeTypes.FLUID_STACK, f); }

        @Override public void setRecipe(IRecipeLayoutBuilder b, MachineRecipe r, IFocusGroup f) {
            r.fluidIn().ifPresent(x -> tank(b.addInputSlot(2, 2), x));
            int n = r.inputs().size();
            for (int i = 0; i < n; i++) b.addInputSlot(24 + i % 2 * 18, (n > 2 ? 2 : 11) + i / 2 * 18).setStandardSlotBackground().addItemStacks(stacks(r.inputs().get(i)));
            for (int i = 0; i < r.outputs().size(); i++) b.addOutputSlot(92, (r.outputs().size() > 1 ? 2 : 11) + i * 18).setStandardSlotBackground().addItemStack(r.outputs().get(i));
            for (int i = 0; i < r.fluidOut().size(); i++) tank(b.addOutputSlot(114 + i * 18, 2), r.fluidOut().get(i));
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, MachineRecipe r, IFocusGroup f) {
            b.addAnimatedRecipeArrow(r.ticks()).setPosition(64, 11);
            Component text = Component.translatable("gui.spacecraft.jei_cost", seconds(r.ticks()), r.energy());
            if (r.body().isPresent()) text = Component.translatable("gui.spacecraft.jei_body." + (r.body().get().equals("air") ? "air" : "world"), Component.translatable("body.spacecraft." + r.body().get())).append("  ").append(text);
            b.addText(text, 148, 10).setPosition(1, 45).setColor(GRAY);
        }
    }

    private static final class Assembly extends Category<AssemblyRecipe> {
        Assembly(IGuiHelper g) { super(ASSEMBLY, MachineKind.ASSEMBLER, g); }
        @Override public int getWidth() { return 168; }
        @Override public int getHeight() { return 6 * STEP; }

        private static final int STEP = 26;

        @Override public void setRecipe(IRecipeLayoutBuilder b, AssemblyRecipe r, IFocusGroup f) {
            for (int s = 0; s < r.stages().size(); s++) {
                var items = r.stages().get(s).items();
                for (int i = 0; i < items.size(); i++) b.addInputSlot(2 + i * 17, s * STEP + 9).addItemStacks(stacks(items.get(i)));
            }
            b.addSlot(RecipeIngredientRole.OUTPUT, 148, 69).setOutputSlotBackground().addItemStack(r.result());
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, AssemblyRecipe r, IFocusGroup f) {
            for (int s = 0; s < r.stages().size(); s++) {
                var st = r.stages().get(s);
                b.addText(Component.translatable("gui.spacecraft.jei_stage", s + 1, Component.translatable("assembly.spacecraft.stage." + st.name()), seconds(st.ticks()), st.energy()), 166, 10).setPosition(2, s * STEP).setColor(GRAY);
            }
        }
    }
}
