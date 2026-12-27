package dev.spacecraft.fuel.dev;

import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.fuel.FuelBlockItem;
import dev.spacecraft.fuel.FuelContent;
import dev.spacecraft.fuel.FuelMachine;
import dev.spacecraft.fuel.FuelMachineEntity;
import dev.spacecraft.fuel.OilField;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** ./gradlew runClient -Pcena=combustivel-diagnostico : crafts, sobrevivencia, explosao e o ar de cada mundo. Sai no log como [FUEL]. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FuelChecks implements Scene {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) { Scenes.ALL.put("combustivel-diagnostico", FuelChecks::new); }

    private static final int Y = 200;
    private final Map<String, BlockPos> plants = new LinkedHashMap<>();
    private final Map<OilField.Air, int[]> seen = new java.util.EnumMap<>(OilField.Air.class);
    private ServerPlayer p;
    private ServerLevel l;
    private int step, wait = 40, ok, bad;

    private void check(String what, boolean yes, Object info) {
        if (yes) ok++; else bad++;
        log("{} {} ({})", yes ? "OK   " : "FALHA", what, info);
    }
    private static void log(String s, Object... a) { org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] " + s, a); }

    @Override public boolean tick(int t, Minecraft mc) {
        if (--wait > 0) return false;
        int now = step++;
        if (now > 3) return true;
        mc.getSingleplayerServer().submit(() -> {
            try {
                switch (now) {
                    case 0 -> { p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); l = p.server.overworld(); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, 8, Y + 6, 8, 0, 0); }
                    case 1 -> { crafts(); survival(); }
                    case 2 -> { blast(); worlds(); }
                    default -> { airs(); log("FIM {} certos, {} falhas", ok, bad); }
                }
            } catch (Throwable e) { check("passo " + now, false, e); org.slf4j.LoggerFactory.getLogger("FUEL").error("[FUEL]", e); }
        }).join();
        wait = now == 2 ? 500 : 60;
        return false;
    }

    /** Poe a receita de cada maquina na grade do fabricador mecanico do Create e pede o resultado a ele. */
    private void crafts() {
        for (FuelMachine m : FuelMachine.values()) {
            var h = l.getRecipeManager().getRecipes().stream().filter(r -> r.value() instanceof ShapedRecipe s && s.getResultItem(l.registryAccess()).is(item(m.id))).findFirst().orElse(null);
            if (h == null) { check("receita de " + m.id, false, "nao existe"); continue; }
            ShapedRecipe s = (ShapedRecipe) h.value();
            ListTag g = new ListTag();
            boolean empty = false;
            for (int i = 0; i < s.getIngredients().size(); i++) {
                Ingredient in = s.getIngredients().get(i);
                if (in == Ingredient.EMPTY || in.isEmpty() && in.getItems().length == 0) continue;
                if (in.hasNoItems()) { empty = true; continue; }
                CompoundTag c = new CompoundTag();
                c.putInt("x", i % s.getWidth());
                c.putInt("y", -(i / s.getWidth()));
                c.put("item", in.getItems()[0].copyWithCount(1).saveOptional(l.registryAccess()));
                g.add(c);
            }
            CompoundTag c = new CompoundTag();
            c.put("Grid", g);
            ItemStack out = RecipeGridHandler.tryToApplyRecipe(l, RecipeGridHandler.GroupedItems.read(c, l.registryAccess()));
            check("fabricador mecanico faz " + m.id, !empty && out != null && out.is(item(m.id)), s.getWidth() + "x" + s.getHeight() + " " + g.size() + " pecas, saiu " + out);
        }
    }

    private int left(BlockPos at) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, 8, 6))) if (BuiltInRegistries.BLOCK.getKey(l.getBlockState(q).getBlock()).getNamespace().equals(SpaceCraft.ID)) n++;
        return n;
    }
    private int drops(BlockPos at, FuelMachine m) {
        int n = 0;
        for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(16))) { if (e.getItem().is(item(m.id))) n += e.getItem().getCount(); e.discard(); }
        return n;
    }

    /** Colocar com a mao, faltar espaco, quebrar uma parte longe do controle com picareta e sem ela. */
    private void survival() {
        for (FuelMachine m : FuelMachine.values()) {
            BlockPos floor = new BlockPos(8, Y - 1, 8), at = floor.above();
            for (BlockPos q : BlockPos.betweenClosed(floor.offset(-7, 0, -7), floor.offset(7, 0, 7))) l.setBlockAndUpdate(q, Blocks.STONE.defaultBlockState());
            p.setGameMode(GameType.SURVIVAL);
            p.moveTo(8.5, Y, 5.5, 0, 45);
            var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
            l.setBlockAndUpdate(at.offset(0, m.size.getY() - 1, 1), Blocks.STONE.defaultBlockState());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(m.id), 2));
            p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            boolean refused = left(at) == 0 && p.getMainHandItem().getCount() == 2;
            l.setBlockAndUpdate(at.offset(0, m.size.getY() - 1, 1), Blocks.AIR.defaultBlockState());
            p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            int built = left(at), hand = p.getMainHandItem().getCount();
            BlockPos far = null;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, 0, -6), at.offset(6, 8, 6))) if (l.getBlockState(q).is(FuelContent.MACHINES.get(m).get())) far = q.immutable();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            if (far != null) p.gameMode.destroyBlock(far);
            int gone = left(at), got = drops(at, m);
            check(m.id + " em sobrevivencia", refused && built == m.cells.size() && hand == 1 && gone == 0 && got == 1,
                    "recusou sem espaco " + refused + ", partes " + built + "/" + m.cells.size() + ", na mao " + hand + ", sobrou " + gone + ", devolveu " + got);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(l, 8, Y + 30, 8, 0, 0);
    }

    private void blast() {
        BlockPos at = new BlockPos(8, Y, 8);
        FuelBlockItem.put(l, at, FuelContent.MACHINES.get(FuelMachine.FUEL_TOWER).get(), Direction.NORTH);
        l.explode(null, 8.5, Y + 1, 6, 4, Level.ExplosionInteraction.TNT);
        int n = left(at), got = drops(at, FuelMachine.FUEL_TOWER);
        check("explosao nao deixa pedacos nem duplica", (n == 0 || n == FuelMachine.FUEL_TOWER.cells.size()) && got <= 1, "sobrou " + n + ", caiu " + got);
    }

    /** Uma usina criogenica em cada mundo onde se pousa, girando com um motor criativo. */
    private void worlds() {
        ServerLevel c = p.server.getLevel(ModWorld.COSMOS);
        for (var s : Universe.systems()) for (Body b : s.bodies) {
            if (!b.landable() || b.isEarth()) continue;
            BlockPos at = BlockPos.containing(b.originX(), 250, b.originZ());
            if (++seen.computeIfAbsent(OilField.Air.at(c, at), k -> new int[1])[0] > 2) { log("ar de {}: {} (pressao {})", b.id, OilField.Air.at(c, at), b.pressure()); continue; }
            c.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
            FuelBlockItem.put(c, at, FuelContent.MACHINES.get(FuelMachine.CRYOGENIC_PLANT).get(), Direction.NORTH);
            c.setBlockAndUpdate(at.south(3), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.NORTH));
            if (c.getBlockEntity(at.south(3)) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity e) e.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(128);
            plants.put(b.id, at);
        }
    }

    private void airs() {
        ServerLevel c = p.server.getLevel(ModWorld.COSMOS);
        plants.forEach((id, at) -> {
            OilField.Air a = OilField.Air.at(c, at);
            var e = c.getBlockEntity(FuelMachine.CRYOGENIC_PLANT.place(at, FuelMachine.CRYOGENIC_PLANT.controller, Direction.NORTH)) instanceof FuelMachineEntity m ? m : null;
            List<String> got = new ArrayList<>();
            if (e != null) for (var k : e.tanks) if (!k.isEmpty()) got.add(BuiltInRegistries.FLUID.getKey(k.getFluid().getFluid()).getPath() + " " + k.getFluidAmount());
            check("usina em " + id, e != null && got.isEmpty() == (a == OilField.Air.NONE), a + " " + (e == null ? "sem maquina" : e.state + " " + e.getSpeed() + " rpm") + " " + got);
            c.setChunkForced(at.getX() >> 4, at.getZ() >> 4, false);
        });
    }

    private static net.minecraft.world.item.Item item(String id) { return BuiltInRegistries.ITEM.get(SpaceCraft.id(id)); }
}
