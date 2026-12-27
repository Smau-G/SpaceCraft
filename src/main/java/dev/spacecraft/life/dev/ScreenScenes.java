package dev.spacecraft.life.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.machine.MachineMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/** ./gradlew runClient -Pcena=telas : abre a tela de cada maquina com valores de exemplo e fotografa. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ScreenScenes {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) { Scenes.ALL.put("telas", Run::new); }

    static final class Run implements Scene {
        private static final int EACH = 30;

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) for (String c : new String[] {"gamemode survival", "time set 6000", "tick freeze", "give @s minecraft:bread 12", "give @s minecraft:iron_ingot 64", "give @s minecraft:copper_ingot 33", "give @s minecraft:torch 64"}) Scene.command(c);
            int n = (t - 40) / EACH, s = (t - 40) % EACH;
            if (t < 40) return false;
            if (n >= MachineKind.values().length) return true;
            MachineKind k = MachineKind.values()[n];
            if (s == 0 || s == 8) {
                var server = mc.getSingleplayerServer();
                server.submit(() -> {
                    var p = server.getPlayerList().getPlayers().getFirst();
                    BlockPos at = p.blockPosition().offset(2, 0, 2);
                    if (s == 0) { p.serverLevel().setBlockAndUpdate(at, LifeContent.MACHINES.get(k).get().defaultBlockState()); return; }
                    MachineEntity m = (MachineEntity) p.serverLevel().getBlockEntity(at);
                    String[] items = {"iron_ingot", "copper_ingot", "redstone", "coal"};
                    for (int i = 0; i < k.slots(); i++) m.items.setStackInSlot(i, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(items[i % 4])), 3 + i * 7));
                    p.openMenu(m, at);
                });
            }
            if (s == 16 && mc.player.containerMenu instanceof MachineMenu menu) {
                CompoundTag v = menu.machine.view.copy();
                v.putInt("e", k.energy * 66 / 100); v.putInt("p", 62); v.putInt("m", 100); v.putInt("rate", 1240);
                v.putInt("air", 87); v.putInt("vol", 1236); v.putInt("temp", 21); v.putInt("filter", 64);
                v.putString("s", n % 4 == 3 ? "no_power" : k == MachineKind.ROUTE ? "route_done" : "working");
                ListTag l = new ListTag();
                for (int i = 0; i < k.tanks(); i++) l.add(new FluidStack(i % 2 == 0 ? Fluids.WATER : Fluids.LAVA, k.tankSize() * (3 - i) / 4).save(mc.level.registryAccess()));
                v.put("f", l);
                if (k == MachineKind.ROUTE) {
                    v.putString("from", "earth"); v.putString("to", "mars"); v.putBoolean("back", true); v.putInt("need", 5820);
                    v.putString("ship", "spacecraft:sparrow"); v.putInt("have", 4200); v.putInt("tank", 8000); v.putString("fuel", "kerosene");
                }
                menu.machine.view = v;
            }
            if (s == 26) Scene.shot("tela_" + k.id);
            if (s == 28) mc.player.closeContainer();
            return false;
        }
    }
}
