package dev.spacecraft.fuel.client;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.fuel.FuelContent;
import dev.spacecraft.fuel.FuelMachine;
import dev.spacecraft.fuel.FuelRecipe;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Paginas do JEI com as mesmas molduras, setas e barra de calor das paginas do Create. */
@JeiPlugin
public final class FuelJei implements IModPlugin {
    private static final Map<FuelMachine, RecipeType<FuelRecipe>> TYPES = new EnumMap<>(FuelMachine.class);
    static {
        for (FuelMachine m : new FuelMachine[]{FuelMachine.DISTILLATION_TOWER, FuelMachine.CHEMICAL_REACTOR, FuelMachine.CRYOGENIC_PLANT, FuelMachine.FUEL_TOWER})
            TYPES.put(m, RecipeType.create(SpaceCraft.ID, m.id, FuelRecipe.class));
    }
    private static IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return SpaceCraft.id("fuel"); }
    @Override public void onRuntimeAvailable(IJeiRuntime r) { runtime = r; }
    /** Abre as receitas do reator; so as cenas de teste usam. */
    public static void show() { runtime.getRecipesGui().showTypes(List.of(TYPES.get(FuelMachine.CHEMICAL_REACTOR))); }

    public static String count() {
        StringBuilder s = new StringBuilder();
        TYPES.forEach((m, t) -> s.append(m.id).append(' ').append(runtime.getRecipeManager().createRecipeLookup(t).get().count()).append(' '));
        return s.toString();
    }

    @Override public void registerCategories(IRecipeCategoryRegistration r) { TYPES.forEach((m, t) -> r.addRecipeCategories(new Page(m, t, r.getJeiHelpers().getGuiHelper()))); }

    @Override public void registerRecipes(IRecipeRegistration r) {
        var all = Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(FuelContent.RECIPE.get()).stream().map(RecipeHolder::value).toList();
        TYPES.forEach((m, t) -> r.addRecipes(t, all.stream().filter(x -> x.machine().equals(m.id)).toList()));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) { TYPES.forEach((m, t) -> r.addRecipeCatalyst(new ItemStack(FuelContent.MACHINES.get(m).get()), t)); }

    private static final class Page implements IRecipeCategory<FuelRecipe> {
        private final FuelMachine machine;
        private final RecipeType<FuelRecipe> type;
        private final IDrawable icon;
        private final ItemStack item;

        Page(FuelMachine m, RecipeType<FuelRecipe> t, IGuiHelper g) {
            machine = m;
            type = t;
            item = new ItemStack(FuelContent.MACHINES.get(m).get());
            icon = g.createDrawableItemStack(item);
        }

        @Override public RecipeType<FuelRecipe> getRecipeType() { return type; }
        @Override public Component getTitle() { return FuelContent.MACHINES.get(machine).get().getName(); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 177; }
        @Override public int getHeight() { return 103; }

        /** Ate 2 por fileira, centradas na altura da maquina. */
        private static int[] spot(int i, int n, int left) {
            int cols = n > 2 ? 2 : 1, rows = (n + cols - 1) / cols;
            return new int[]{left + (i % cols) * 19 + (cols == 1 ? 9 : 0), 38 - rows * 19 / 2 + (i / cols) * 19};
        }

        @Override public void setRecipe(IRecipeLayoutBuilder b, FuelRecipe r, IFocusGroup f) {
            int n = r.items().size() + r.fluids().size(), i = 0;
            for (var x : r.items()) {
                int[] s = spot(i++, n, 6);
                b.addSlot(RecipeIngredientRole.INPUT, s[0], s[1]).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemStacks(Arrays.asList(x.getItems()));
            }
            for (var x : r.fluids()) {
                int[] s = spot(i++, n, 6);
                CreateRecipeCategory.addFluidSlot(b, s[0], s[1], x);
            }
            n = r.itemsOut().size() + r.fluidsOut().size();
            i = 0;
            for (var x : r.fluidsOut()) {
                int[] s = spot(i++, n, 134);
                CreateRecipeCategory.addFluidSlot(b, s[0], s[1], x);
            }
            for (var x : r.itemsOut()) {
                int[] s = spot(i++, n, 134);
                b.addSlot(RecipeIngredientRole.OUTPUT, s[0], s[1]).setBackground(CreateRecipeCategory.getRenderedSlot(x.chance()), -1, -1).addItemStack(x.item())
                        .addRichTooltipCallback((v, tip) -> { if (x.chance() < 1) tip.add(CreateLang.translateDirect("recipe.processing.chance", (int) (x.chance() * 100)).withStyle(net.minecraft.ChatFormatting.GOLD)); });
            }
            if (r.heat() != HeatCondition.NONE) b.addSlot(RecipeIngredientRole.RENDER_ONLY, 134, 81).addItemStack(com.simibubi.create.AllBlocks.BLAZE_BURNER.asStack());
            if (r.heat() == HeatCondition.SUPERHEATED) b.addSlot(RecipeIngredientRole.CATALYST, 153, 81).addItemStack(com.simibubi.create.AllItems.BLAZE_CAKE.asStack());
        }

        @Override public void draw(FuelRecipe r, IRecipeSlotsView v, GuiGraphics g, double mx, double my) {
            boolean hot = r.heat() != HeatCondition.NONE;
            AllGuiTextures.JEI_SHADOW.render(g, 62, hot ? 62 : 58);
            GuiGameElement.of(item).scale(3.4).at(61, 6, 0).render(g);
            AllGuiTextures bar = hot ? AllGuiTextures.JEI_HEAT_BAR : AllGuiTextures.JEI_NO_HEAT_BAR;
            if (machine == FuelMachine.DISTILLATION_TOWER || machine == FuelMachine.CHEMICAL_REACTOR) {
                bar.render(g, 4, 80);
                g.drawString(Minecraft.getInstance().font, CreateLang.translateDirect(r.heat().getTranslationKey()), 9, 86, r.heat().getColor(), false);
            }
            r.air().ifPresent(a -> {
                Component t = Component.translatable("spacecraft.fuel.air", Component.translatable("spacecraft.fuel.air." + a));
                g.drawString(Minecraft.getInstance().font, t, (177 - Minecraft.getInstance().font.width(t)) / 2, 86, 0x5A5040, false);
            });
        }
    }
}
