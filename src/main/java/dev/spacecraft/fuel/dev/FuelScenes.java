package dev.spacecraft.fuel.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Film;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.fuel.FuelBlock;
import dev.spacecraft.fuel.FuelBlockItem;
import dev.spacecraft.fuel.FuelContent;
import dev.spacecraft.fuel.FuelMachine;
import dev.spacecraft.fuel.FuelMachineEntity;
import dev.spacecraft.fuel.FuelMachineEntity.State;
import dev.spacecraft.fuel.OilField;
import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.life.ship.Vessel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** ./gradlew runClient -Pcena=combustivel : monta as sete maquinas ao lado das do Create, confere cada uma e fotografa. Sai no log como [FUEL]. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FuelScenes {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) { Scenes.ALL.put("combustivel", () -> new Run(false)); Scenes.ALL.put("combustivel-filme", () -> new Run(true)); Scenes.ALL.put("combustivel-tutoriais", Tutorials::new); }

    /** Abre cada tutorial do Ponder e fotografa do comeco ao fim. */
    private static final class Tutorials implements Scene {
        private static final String[] IDS = {"pumpjack", "distillation_tower", "chemical_reactor", "cryogenic_plant", "fuel_tower", "combustion_engine"};
        private static final int EVERY = 50, SHOTS = 11;
        private int n, age;

        @Override public boolean tick(int t, Minecraft mc) {
            if (t < 40) return false;
            if (n >= IDS.length) { mc.setScreen(null); org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] FIM tutoriais"); return true; }
            if (age == 0) net.createmod.catnip.gui.ScreenOpener.open(net.createmod.ponder.foundation.ui.PonderUI.of(SpaceCraft.id(IDS[n])));
            age++;
            if (age % EVERY == 0) Scene.shot("ponder_" + IDS[n] + "_" + String.format("%02d", age / EVERY));
            if (age > EVERY * SHOTS) { age = 0; n++; }
            return false;
        }
    }

    private record Step(int delay, Runnable act) {}

    /** Uma tomada do filme: gira de um angulo a outro em volta de um alvo, em blocos a partir da bomba de petroleo. */
    private record Cut(int ticks, double from, double to, double radius, double height, double tx, double ty, double tz) {}
    private static final Cut[] CUTS = {
            new Cut(110, 205, 165, 9.5, 2.2, 0, 1.9, 2), new Cut(90, 160, 200, 13, 4, 9, 3, 1), new Cut(70, 195, 165, 8, 2, 19, 1.4, 1), new Cut(70, 150, 185, 7.5, 2, -9, 0.8, 1),
            new Cut(60, 190, 165, 10, 2, -19, 1.8, 1), new Cut(190, 170, 215, 13, 3.4, -32, 2.6, -2), new Cut(90, 215, 330, 7, 2.4, 29, 1.1, 2)};

    private static final class Run implements Scene {
        private final boolean film;
        private int cut, age;
        private static final int Y = 200;
        private final List<Step> steps = new ArrayList<>();
        private final Map<FuelMachine, BlockPos> at = new EnumMap<>(FuelMachine.class);
        private int i, next = 5, ok, bad, x, z;
        private ServerLevel l;
        private ServerPlayer p;

        private void then(int wait, Runnable r) { steps.add(new Step(wait, r)); }
        private void srv(int wait, Runnable r) { then(wait, () -> Minecraft.getInstance().getSingleplayerServer().submit(r).join()); }
        private void check(String what, boolean yes, Object info) {
            if (yes) ok++; else bad++;
            org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] {} {} ({})", yes ? "OK   " : "FALHA", what, info);
        }
        private void cmd(String c) {
            CommandSourceStack s = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            p.server.getCommands().performPrefixedCommand(s, c);
        }
        private void set(int dx, int dy, int dz, String b) { cmd("setblock " + (x + dx) + " " + (Y + dy) + " " + (z + dz) + " " + b); }
        private FuelMachineEntity m(FuelMachine m) { return (FuelMachineEntity) l.getBlockEntity(m.place(at.get(m), m.controller, Direction.NORTH)); }
        private void put(FuelMachine m, int dx, int dz) {
            BlockPos b = new BlockPos(x + dx, Y, z + dz);
            at.put(m, b);
            FuelBlockItem.put(l, b, FuelContent.MACHINES.get(m).get(), Direction.NORTH);
        }
        private void fill(FuelMachine m, int tank, String f, int n) {
            var fl = f.contains(":") ? BuiltInRegistries.FLUID.get(ResourceLocation.parse(f)) : FuelContent.fluid(f);
            m(m).tanks[tank].setFluid(new FluidStack(fl, n));
        }
        private void look(int wait, double dx, double dy, double dz, double tx, double ty, double tz, String shot) {
            srv(wait, () -> {
                double a = tx - dx, b = ty - dy - 1.62, c = tz - dz;
                p.teleportTo(l, x + dx, Y + dy, z + dz, (float) Math.toDegrees(Math.atan2(-a, c)), (float) -Math.toDegrees(Math.atan2(b, Math.hypot(a, c))));
            });
            if (shot != null) then(16, () -> Scene.shot("fuel_" + shot));
        }
        private String tanks(FuelMachine m) {
            StringBuilder s = new StringBuilder(m(m).state + " " + m(m).getSpeed() + " rpm");
            for (var t : m(m).tanks) s.append(" | ").append(t.isEmpty() ? "-" : t.getFluid().getHoverName().getString() + " " + t.getFluidAmount());
            return s.toString();
        }

        Run(boolean film) {
            this.film = film;
            srv(1, () -> {
                p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                l = p.server.overworld();
                BlockPos f = OilField.nearest(l, p.blockPosition());
                check("ha petroleo a menos de 400 blocos do comeco", f != null, f);
                x = f.getX();
                z = f.getZ();
                cmd("gamemode creative");
                cmd("time set 4000");
                Minecraft.getInstance().options.fov().set(45);
                cmd("gamerule doDaylightCycle false");
                cmd("gamerule doMobSpawning false");
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(l, x, Y + 3, z - 14, 0, 10);
            });
            srv(80, () -> {
                for (int k = -48; k < 48; k += 24) cmd("fill " + (x + k) + " " + (Y - 1) + " " + (z - 20) + " " + (x + k + 23) + " " + (Y - 1) + " " + (z + 16) + " minecraft:grass_block");
                put(FuelMachine.PUMPJACK, 0, 0);
                put(FuelMachine.DISTILLATION_TOWER, 9, 0);
                put(FuelMachine.CHEMICAL_REACTOR, 19, 0);
                put(FuelMachine.CRYOGENIC_PLANT, -9, 0);
                put(FuelMachine.CRYOGENIC_SPHERE, -19, 0);
                put(FuelMachine.FUEL_TOWER, -30, 0);
                put(FuelMachine.COMBUSTION_ENGINE, 29, 0);
                String motor = "create:creative_motor[facing=north]{ScrollValue:64}";
                set(0, 0, 5, motor);
                set(-9, 0, 3, motor);
                set(-30, 0, 3, motor);
                set(19, 4, 1, "create:creative_motor[facing=down]{ScrollValue:64}");
                for (int d : new int[]{9, 19}) set(d, 0, 1, "create:blaze_burner[blaze=kindled]{fuelLevel:1,burnTimeRemaining:9000,isCreative:0b}");
                set(29, 0, 3, "create:shaft[axis=z]");
                set(29, 0, 4, "create:flywheel[axis=z]");
                // vizinhos do Create, para comparar
                for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int c = 0; c < 4; c++) set(13 + a, c, b, "create:fluid_tank");
                set(23, 0, 0, "create:basin");
                set(23, 2, 0, "create:mechanical_mixer");
                set(23, 0, 2, "create:item_vault[axis=z]");
                set(-14, 0, 0, "create:steam_engine[face=floor,facing=north]");
                set(-14, 0, 1, "create:encased_fan[facing=north]");
                set(-5, 0, 0, "create:mechanical_press[facing=north]");
                set(-5, 0, 2, "create:gearbox[axis=y]");
                set(-24, 0, 0, "create:hose_pulley[facing=north]");
                set(-24, 0, 1, "create:spout");
                // petroleo da torre vem por uma bomba do Create, de um tanque ao lado
                set(9, 1, -1, "create:mechanical_pump[facing=south]");
                set(10, 1, -1, "create:cogwheel[axis=z]");
                set(10, 1, -2, "create:creative_motor[facing=south]{ScrollValue:64}");
                set(9, 1, -2, "create:fluid_tank");
            });
            srv(20, () -> {
                IFluidHandler t = l.getCapability(Capabilities.FluidHandler.BLOCK, new BlockPos(x + 9, Y + 1, z - 2), Direction.UP);
                check("tanque do Create recebe petroleo", t != null && t.fill(new FluidStack(FuelContent.fluid("crude_oil"), 8000), FluidAction.EXECUTE) == 8000, t);
                fill(FuelMachine.CHEMICAL_REACTOR, 0, "kerosene", 6000);
                fill(FuelMachine.CHEMICAL_REACTOR, 1, "hydrogen", 6000);
                fill(FuelMachine.CRYOGENIC_SPHERE, 0, "liquid_hydrogen", 170_000);
                fill(FuelMachine.FUEL_TOWER, 0, "rp1", 5000);
                fill(FuelMachine.FUEL_TOWER, 1, "liquid_oxygen", 9000);
                fill(FuelMachine.COMBUSTION_ENGINE, 0, "diesel", 4000);
                check("o motor nao aceita agua", m(FuelMachine.COMBUSTION_ENGINE).hand().fill(new FluidStack(Fluids.WATER, 100), FluidAction.SIMULATE) == 0, "");
                check("lado sem boca nao abre", l.getCapability(Capabilities.FluidHandler.BLOCK, at.get(FuelMachine.FUEL_TOWER), Direction.UP) == null, "");
            });
            srv(160, () -> {
                for (FuelMachine k : FuelMachine.values()) org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] {} {}", k.id, tanks(k));
                check("bomba de petroleo tira oleo e gas", m(FuelMachine.PUMPJACK).tanks[0].getFluidAmount() > 100 && m(FuelMachine.PUMPJACK).tanks[1].getFluidAmount() > 10, tanks(FuelMachine.PUMPJACK));
                boolean four = true;
                for (int k = 1; k < 5; k++) four &= !m(FuelMachine.DISTILLATION_TOWER).tanks[k].isEmpty();
                check("torre recebe da bomba do Create e separa em quatro", four, tanks(FuelMachine.DISTILLATION_TOWER));
                check("reator faz RP-1", m(FuelMachine.CHEMICAL_REACTOR).tanks[2].getFluid().is(FuelContent.fluid("rp1")), tanks(FuelMachine.CHEMICAL_REACTOR));
                check("usina separa o ar da Terra", m(FuelMachine.CRYOGENIC_PLANT).tanks[1].getFluid().is(FuelContent.fluid("liquid_oxygen")), tanks(FuelMachine.CRYOGENIC_PLANT));
                check("torre mistura RP-1 com oxigenio", m(FuelMachine.FUEL_TOWER).tanks[2].getFluid().is(FuelContent.fluid("rocket_fuel")), tanks(FuelMachine.FUEL_TOWER));
                check("motor gira a 128 rpm e move o volante", Math.abs(m(FuelMachine.COMBUSTION_ENGINE).getSpeed()) == 128
                        && l.getBlockEntity(new BlockPos(x + 29, Y, z + 4)) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k && Math.abs(k.getSpeed()) == 128, tanks(FuelMachine.COMBUSTION_ENGINE));
            });
            if (film) return;
            look(10, 0, 5, -21, 0, 2, 2, "00_todas");
            look(5, -5, 2.5, -5.5, 0, 1.8, 2, "01_bomba");
            look(5, 4.5, 2, 9, 0, 1.8, 2, "02_bomba_atras");
            look(5, 14, 4.2, -6.5, 10.5, 2.8, 1, "03_torre");
            look(5, 4, 5, 7, 9, 3.2, 1, "04_torre_atras");
            look(5, 23.5, 2.6, -4.6, 20.5, 1.5, 1, "05_reator");
            look(5, -5.2, 2.4, -4.6, -9.5, 1, 1, "06_usina");
            look(5, -13.5, 2.4, 7, -9, 1, 1, "07_usina_atras");
            look(5, -14.5, 2.4, -5, -19, 1.8, 1, "08_esfera");
            look(5, -24.5, 5, -9, -30, 3.2, 1, "09_abastecimento");
            look(5, 33, 2.2, -4.4, 29, 1, 1.5, "10_motor");
            look(5, 25, 2.4, 6.6, 29, 1, 2, "11_motor_atras");
            // nave
            srv(5, () -> {
                cmd("summon spacecraft:sparrow " + (x - 33) + " " + Y + " " + (z - 4));
                m(FuelMachine.FUEL_TOWER).tanks[2].setFluid(new FluidStack(FuelContent.fluid("rocket_fuel"), 16000));
            });
            srv(30, () -> {
                Vessel v = ship();
                check("nave apareceu", v != null, v);
                if (v != null) v.setFuel(0);
            });
            look(1, -24, 5, -12, -31, 3, -1, null);
            then(90, () -> Scene.shot("fuel_12_abastecendo"));
            srv(120, () -> {
                Vessel v = ship();
                check("torre enche a nave", v != null && v.fuel() > 2000, v == null ? "" : v.fuel() + " de " + v.sheet().tank() + " " + tanks(FuelMachine.FUEL_TOWER));
                if (v != null) {
                    check("hidrolox rende mais que querosene na viagem", v.sheet().with("hydrolox").gain().cruise() > v.sheet().with("rocket_fuel").gain().cruise(), Fuel.YIELD);
                }
            });
            look(5, -26.5, 4, -10.5, -33, 2.2, -4, "13_abastecendo_perto");
            srv(1, () -> {
                m(FuelMachine.DISTILLATION_TOWER);
                set(8 - 1, 1, 1, "create:fluid_pipe");
                set(23, 0, 1, "air");
            });
            // funil do Create poe ingrediente no reator
            srv(5, () -> {
                fill(FuelMachine.CHEMICAL_REACTOR, 0, "minecraft:water", 0);
                fill(FuelMachine.CHEMICAL_REACTOR, 1, "minecraft:water", 0);
                m(FuelMachine.CHEMICAL_REACTOR).itemsOut.setStackInSlot(0, ItemStack.EMPTY);
                set(17, 2, 1, "create:andesite_funnel[facing=west,extracting=false]");
                var h = l.getCapability(Capabilities.ItemHandler.BLOCK, new BlockPos(x + 18, Y + 2, z + 1), Direction.WEST);
                int k = 0;
                for (String s : new String[]{"perchlorate", "aluminum_dust", "polymer"}) h.insertItem(k++, new ItemStack(BuiltInRegistries.ITEM.get(SpaceCraft.id(s)), 8), false);
            });
            srv(100, () -> check("reator faz propelente solido com itens", m(FuelMachine.CHEMICAL_REACTOR).itemsOut.getStackInSlot(0).is(BuiltInRegistries.ITEM.get(SpaceCraft.id("solid_propellant"))), tanks(FuelMachine.CHEMICAL_REACTOR)));
            // desmontar: some inteira e larga um item
            srv(5, () -> {
                BlockPos b = at.get(FuelMachine.CRYOGENIC_PLANT);
                l.destroyBlock(b.offset(1, 1, 1), true);
                int left = 0;
                for (int k = 0; k < 27; k++) if (l.getBlockState(FuelMachine.CRYOGENIC_PLANT.place(b, k, Direction.NORTH)).getBlock() instanceof FuelBlock) left++;
                long drops = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(b).inflate(5), e -> e.getItem().getItem() instanceof FuelBlockItem).stream().mapToInt(e -> e.getItem().getCount()).sum();
                check("quebrar uma parte leva todas e larga uma so", left == 0 && drops == 1, left + " sobraram, " + drops + " itens");
            });
            // girada para os quatro lados
            srv(5, () -> {
                int k = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    FuelBlockItem.put(l, new BlockPos(x - 14 + 9 * k, Y, z - 14), FuelContent.MACHINES.get(FuelMachine.CRYOGENIC_PLANT).get(), d);
                    FuelBlockItem.put(l, new BlockPos(x - 14 + 9 * k, Y, z - 6), FuelContent.MACHINES.get(FuelMachine.PUMPJACK).get(), d);
                    k++;
                }
            });
            look(5, 0, 12, -26, 0, 0, -10, "14_viradas");
            srv(5, () -> {
                int k = 0;
                for (var b : FuelContent.MACHINES.values()) p.getInventory().setItem(k++, new ItemStack(b.get()));
                p.getInventory().setItem(7, new ItemStack(BuiltInRegistries.ITEM.get(SpaceCraft.id("crude_oil_bucket"))));
                p.getInventory().setItem(8, new ItemStack(BuiltInRegistries.ITEM.get(SpaceCraft.id("seismograph"))));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:goggles"))));
            });
            then(2, () -> Minecraft.getInstance().options.hideGui = false);
            look(5, 12.4, 1, -3, 10, 2, 0.5, "15_oculos_torre");
            look(5, 0, 1, -4.5, 0, 1.2, 0, "16_oculos_bomba");
            then(5, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
            then(5, () -> { if (mezz()) dev.spacecraft.fuel.client.FuelJei.show(); });
            then(20, () -> { org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] tela {} {}", Minecraft.getInstance().screen, dev.spacecraft.fuel.client.FuelJei.count()); Scene.shot("fuel_18_jei"); });
            then(5, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
            then(10, () -> Scene.shot("fuel_17_itens"));
            then(5, () -> { Minecraft.getInstance().setScreen(null); org.slf4j.LoggerFactory.getLogger("FUEL").info("[FUEL] FIM {} certos, {} falhas", ok, bad); });
        }

        /** Anda uma tomada por vez; a camera e o proprio jogador voando, movido no cliente para o filme sair liso. */
        private boolean shoot(Minecraft mc) {
            if (cut >= CUTS.length) { Film.stop(); return true; }
            Cut c = CUTS[cut];
            if (age == 0) mc.getSingleplayerServer().submit(() -> {
                cmd("effect give @s minecraft:night_vision infinite 0 true");
                fill(FuelMachine.CHEMICAL_REACTOR, 0, "kerosene", 6000);
                fill(FuelMachine.CHEMICAL_REACTOR, 2, "rp1", 100);
                fill(FuelMachine.COMBUSTION_ENGINE, 0, "diesel", 4000);
                if (c.tx == -32) {
                    cmd("summon spacecraft:sparrow " + (x - 34) + " " + Y + " " + (z - 4));
                    m(FuelMachine.FUEL_TOWER).tanks[2].setFluid(new FluidStack(FuelContent.fluid("rocket_fuel"), 16000));
                }
            }).join();
            if (cut == 0 && age == 0) { cmdClient("tick rate 10"); Film.start("combustivel"); }
            double k = age / (double) c.ticks;
            place(mc.player, c, (age - 1) / (double) c.ticks, true);
            place(mc.player, c, k, false);
            if (++age > c.ticks) { age = 0; cut++; }
            return false;
        }
        private static void cmdClient(String c) { Scene.command(c); }
        private void place(net.minecraft.client.player.LocalPlayer q, Cut c, double k, boolean old) {
            double a = Math.toRadians(c.from + (c.to - c.from) * k);
            double px = x + 0.5 + c.tx + Math.sin(a) * c.radius, py = Y + c.height, pz = z + 0.5 + c.tz + Math.cos(a) * c.radius;
            double dx = x + 0.5 + c.tx - px, dy = Y + c.ty - py - 1.62, dz = z + 0.5 + c.tz - pz;
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
            if (old) { q.xo = q.xOld = px; q.yo = q.yOld = py; q.zo = q.zOld = pz; q.yRotO = yaw; q.xRotO = pitch; }
            else { q.setPos(px, py, pz); q.setYRot(yaw); q.setXRot(pitch); q.setDeltaMovement(0, 0, 0); q.getAbilities().flying = true; }
        }
        private static boolean mezz() { return net.neoforged.fml.ModList.get().isLoaded("jei"); }
        private Vessel ship() {
            for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(new BlockPos(x - 32, Y, z - 4)).inflate(10), e -> e instanceof Vessel)) return (Vessel) e;
            return null;
        }

        @Override public boolean tick(int t, Minecraft mc) {
            if (--next > 0) return false;
            if (i >= steps.size()) return !film || shoot(mc);
            try { steps.get(i).act.run(); } catch (Throwable e) { check("passo " + i, false, e); org.slf4j.LoggerFactory.getLogger("FUEL").error("[FUEL]", e); }
            i++;
            if (i < steps.size()) next = steps.get(i).delay;
            return false;
        }
    }
}
