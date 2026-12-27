package dev.spacecraft.life.jei;

import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.machine.MachineBlock;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.client.Spin;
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

    /** A maquina girando, no mesmo angulo e na mesma luz das telas do Create. */
    private static final class Turning extends AnimatedKinetics {
        private final MachineKind kind;
        Turning(MachineKind k) { kind = k; }

        @Override public void draw(GuiGraphics g, int x, int y) {
            var ps = g.pose();
            ps.pushPose();
            ps.translate(x, y, 200);
            ps.mulPose(Axis.XP.rotationDegrees(-15.5f));
            ps.mulPose(Axis.YP.rotationDegrees(kind.shaft ? 38 : 22.5f));
            if (kind.shaft) blockElement(shaft(Direction.Axis.Z)).rotateBlock(0, 0, getCurrentAngle()).atLocal(0, 0, -1).scale(22).render(g);
            var in = Spin.inside(kind);
            if (in != null) blockElement(in.model()).rotateBlock(0, in.axis() == Direction.Axis.Y ? getCurrentAngle() : 180, in.axis() == Direction.Axis.Z ? getCurrentAngle() : 0).scale(22).render(g);
            blockElement(LifeContent.MACHINES.get(kind).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH).setValue(MachineBlock.LIT, true)).scale(22).render(g);
            ps.popPose();
        }
    }

    private static final class Machine extends Category<MachineRecipe> {
        private final Turning block;
        Machine(MachineKind k, RecipeType<MachineRecipe> t, IGuiHelper g) { super(t, k, g); block = new Turning(k); }
        @Override public int getWidth() { return 177; }
        @Override public int getHeight() { return 78; }

        /** Posicao na grade de duas colunas, centrada na altura da seta. */
        private static int[] cell(int i, int n, int x) {
            int rows = (n + 1) / 2, w = n == 1 || i == n - 1 && n % 2 == 1 ? 1 : 2;
            return new int[]{x + (w == 1 ? 10 : i % 2 * 19), 34 - rows * 19 / 2 + i / 2 * 19};
        }
        private static IRecipeSlotBuilder slot(IRecipeLayoutBuilder b, RecipeIngredientRole role, int[] at) { return b.addSlot(role, at[0], at[1]).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1); }
        private static void fluid(IRecipeSlotBuilder s, FluidStack f) { s.setFluidRenderer(f.getAmount(), false, 16, 16).addIngredient(NeoForgeTypes.FLUID_STACK, f); }

        @Override public void setRecipe(IRecipeLayoutBuilder b, MachineRecipe r, IFocusGroup f) {
            int n = r.inputs().size() + (r.fluidIn().isPresent() ? 1 : 0), i = 0;
            for (var in : r.inputs()) slot(b, RecipeIngredientRole.INPUT, cell(i++, n, 4)).addItemStacks(stacks(in));
            if (r.fluidIn().isPresent()) fluid(slot(b, RecipeIngredientRole.INPUT, cell(i, n, 4)), r.fluidIn().get());
            n = r.outputs().size() + r.fluidOut().size();
            i = 0;
            for (var o : r.outputs()) slot(b, RecipeIngredientRole.OUTPUT, cell(i++, n, 134)).addItemStack(o);
            for (var o : r.fluidOut()) fluid(slot(b, RecipeIngredientRole.OUTPUT, cell(i++, n, 134)), o);
        }

        @Override public void draw(MachineRecipe r, IRecipeSlotsView v, GuiGraphics g, double mx, double my) {
            AllGuiTextures.JEI_SHADOW.render(g, 62, 41);
            AllGuiTextures.JEI_LONG_ARROW.render(g, 53, 54);
            block.draw(g, 74, 40);
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, MachineRecipe r, IFocusGroup f) {
            Component text = Component.translatable("gui.spacecraft.jei_cost", seconds(r.ticks()), r.energy());
            if (r.body().isPresent()) text = Component.translatable("gui.spacecraft.jei_body." + (r.body().get().equals("air") ? "air" : "world"), Component.translatable("body.spacecraft." + r.body().get())).append("  ").append(text);
            b.addText(text, 175, 10).setPosition(1, 68).setColor(GRAY).setTextAlignment(HorizontalAlignment.CENTER);
        }
    }

    private static final class Assembly extends Category<AssemblyRecipe> {
        private final Turning block = new Turning(MachineKind.ASSEMBLER);
        Assembly(IGuiHelper g) { super(ASSEMBLY, MachineKind.ASSEMBLER, g); }
        @Override public int getWidth() { return 177; }
        @Override public int getHeight() { return 6 * STEP; }

        @Override public void draw(AssemblyRecipe r, IRecipeSlotsView v, GuiGraphics g, double mx, double my) {
            AllGuiTextures.JEI_DOWN_ARROW.render(g, 150, 78);
            block.draw(g, 146, 62);
        }

        private static final int STEP = 26;

        @Override public void setRecipe(IRecipeLayoutBuilder b, AssemblyRecipe r, IFocusGroup f) {
            for (int s = 0; s < r.stages().size(); s++) {
                var items = r.stages().get(s).items();
                for (int i = 0; i < items.size(); i++) b.addSlot(RecipeIngredientRole.INPUT, 3 + i * 18, s * STEP + 9).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemStacks(stacks(items.get(i)));
            }
            b.addSlot(RecipeIngredientRole.OUTPUT, 151, 98).setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemStack(r.result());
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, AssemblyRecipe r, IFocusGroup f) {
            for (int s = 0; s < r.stages().size(); s++) {
                var st = r.stages().get(s);
                b.addText(Component.translatable("gui.spacecraft.jei_stage", s + 1, Component.translatable("assembly.spacecraft.stage." + st.name()), seconds(st.ticks()), st.energy()), 166, 10).setPosition(2, s * STEP).setColor(GRAY);
            }
        }
    }
}
