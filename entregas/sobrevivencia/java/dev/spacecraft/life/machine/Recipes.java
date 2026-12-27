package dev.spacecraft.life.machine;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.recipe.MachineRecipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

/** Receitas separadas por maquina. No servidor o indice vale ate o proximo /reload, que troca o RecipeManager. */
public final class Recipes {
    private static final Map<RecipeManager, Map<String, List<MachineRecipe>>> CACHE = new WeakHashMap<>();

    public static List<MachineRecipe> of(Level l, MachineKind k) {
        Map<String, List<MachineRecipe>> all = l.isClientSide ? index(l.getRecipeManager()) : CACHE.computeIfAbsent(l.getRecipeManager(), Recipes::index);
        return all.getOrDefault(k.id, List.of());
    }

    private static Map<String, List<MachineRecipe>> index(RecipeManager m) {
        Map<String, List<MachineRecipe>> out = new HashMap<>();
        for (RecipeHolder<MachineRecipe> h : m.getAllRecipesFor(LifeContent.MACHINE_RECIPE.get()))
            out.computeIfAbsent(h.value().machine(), k -> new ArrayList<>()).add(h.value());
        // Quem pede mais ingredientes vem primeiro, para a liga ganhar do metal simples.
        for (List<MachineRecipe> l : out.values()) l.sort((a, b) -> b.inputs().size() - a.inputs().size());
        return out;
    }
}
