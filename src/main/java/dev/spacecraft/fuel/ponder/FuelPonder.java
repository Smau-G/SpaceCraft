package dev.spacecraft.fuel.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.fuel.FuelContent;
import dev.spacecraft.fuel.FuelMachine;
import dev.spacecraft.fuel.FuelMachineEntity;
import dev.spacecraft.fuel.FuelMachineEntity.State;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tutoriais das maquinas de combustivel no livro animado do Create. Em todos os cenarios (assets/spacecraft/ponder) a maquina tem o meio
 * da frente em 3,1,2, e quem os escreve e ferramentas/ponder.py, que tambem le os textos deste arquivo.
 */
public final class FuelPonder implements PonderPlugin {
    private static final ResourceLocation TAG = SpaceCraft.id("fuel");
    private static final BlockPos FRONT = new BlockPos(3, 1, 2);

    @Override public String getModId() { return SpaceCraft.ID; }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> h) {
        h.addStoryBoard(SpaceCraft.id("pumpjack"), "pumpjack", FuelPonder::pumpjack, TAG);
        h.addStoryBoard(SpaceCraft.id("seismograph"), "pumpjack", FuelPonder::pumpjack);
        h.addStoryBoard(SpaceCraft.id("distillation_tower"), "distillation_tower", FuelPonder::distillation, TAG);
        h.addStoryBoard(SpaceCraft.id("chemical_reactor"), "chemical_reactor", FuelPonder::reactor, TAG);
        h.addStoryBoard(SpaceCraft.id("cryogenic_plant"), "cryogenic_plant", FuelPonder::cryogenics, TAG);
        h.addStoryBoard(SpaceCraft.id("cryogenic_sphere"), "cryogenic_plant", FuelPonder::cryogenics);
        h.addStoryBoard(SpaceCraft.id("fuel_tower"), "fuel_tower", FuelPonder::fueling, TAG);
        h.addStoryBoard(SpaceCraft.id("combustion_engine"), "combustion_engine", FuelPonder::engine, TAG);
    }

    @Override public void registerTags(PonderTagRegistrationHelper<ResourceLocation> h) {
        h.registerTag(TAG).addToIndex().item(item("pumpjack"), true, false).title("Rocket Fuel").description("From crude oil to a ship ready for launch").register();
        var t = h.addToTag(TAG);
        for (FuelMachine m : FuelMachine.values()) t.add(SpaceCraft.id(m.id));
    }

    // ------------------------------------------------ ajudas

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(SpaceCraft.id(id)); }

    private static void say(CreateSceneBuilder s, int ticks, Vec3 at, String text) {
        s.overlay().showText(ticks).attachKeyFrame().text(text).placeNearTarget().pointAt(at);
        s.idle(ticks + 15);
    }

    private static BlockPos main(FuelMachine m) { return m.place(FRONT, m.controller, Direction.NORTH); }
    /** Um ponto da maquina, em pixels da estrutura. */
    private static Vec3 px(double x, double y, double z) { return new Vec3(FRONT.getX() - 1 + x / 16, FRONT.getY() + y / 16, FRONT.getZ() + z / 16); }

    private static Selection body(SceneBuildingUtil u, FuelMachine m) {
        Selection s = u.select().position(main(m));
        for (int i = 0; i < m.cells.size(); i++) s = s.add(u.select().position(m.place(FRONT, i, Direction.NORTH)));
        return s;
    }

    private static CreateSceneBuilder open(SceneBuilder b, SceneBuildingUtil u, FuelMachine m, String id, String title, float scale) { return open(b, u, m, id, title, scale, 8); }
    private static CreateSceneBuilder open(SceneBuilder b, SceneBuildingUtil u, FuelMachine m, String id, String title, float scale, int plate) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title(id, title);
        s.configureBasePlate(0, 0, plate);
        s.scaleSceneView(scale);
        s.world().showSection(u.select().layer(0), Direction.UP);
        s.idle(10);
        if (m == FuelMachine.DISTILLATION_TOWER) return s;
        s.world().showSection(body(u, m), Direction.DOWN);
        s.idle(20);
        return s;
    }

    /** Muda o que a maquina mostra: estado e tanques, como id, quantidade, id, quantidade... */
    private static void set(CreateSceneBuilder s, SceneBuildingUtil u, FuelMachine m, State state, Object... tanks) {
        s.world().modifyBlockEntityNBT(u.select().position(main(m)), FuelMachineEntity.class, t -> {
            t.putString("State", state.name());
            t.putBoolean("Burning", state == State.RUN);
            ListTag l = new ListTag();
            for (int i = 0; i < tanks.length; i += 2) {
                CompoundTag k = new CompoundTag();
                if ((int) tanks[i + 1] > 0) {
                    CompoundTag f = new CompoundTag();
                    f.putString("id", "spacecraft:" + tanks[i]);
                    f.putInt("amount", (int) tanks[i + 1]);
                    k.put("Fluid", f);
                }
                l.add(k);
            }
            t.put("Tanks", l);
        });
    }

    private static void show(CreateSceneBuilder s, SceneBuildingUtil u, Direction from, int x0, int y0, int z0, int x1, int y1, int z1) {
        s.world().showSection(u.select().fromTo(x0, y0, z0, x1, y1, z1), from);
        s.idle(6);
    }
    private static void spin(CreateSceneBuilder s, SceneBuildingUtil u, FuelMachine m, Selection shaft, float rpm) {
        s.world().setKineticSpeed(shaft.add(u.select().position(main(m))), rpm);
        s.effects().rotationSpeedIndicator(main(m));
    }
    private static void burner(CreateSceneBuilder s, HeatLevel h) { s.world().modifyBlock(new BlockPos(3, 1, 3), b -> b.setValue(BlazeBurnerBlock.HEAT_LEVEL, h), false); }

    private static void place(net.minecraft.world.entity.Entity e, double y) {
        e.xo = e.xOld = 7.6; e.zo = e.zOld = 4.25; e.yo = e.yOld = e.getY() == 0 ? y : e.getY();
        e.setPos(7.6, y, 4.25);
    }

    // ------------------------------------------------ cenas

    /** Eixo e motor em 3,1,7; canos nas duas bocas do poco. */
    private static void pumpjack(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.PUMPJACK;
        CreateSceneBuilder s = open(b, u, m, "pumpjack", "Pumping oil", 0.95f);
        s.overlay().showControls(u.vector().topOf(1, 0, 1), Pointing.DOWN, 60).rightClick().withItem(new ItemStack(item("seismograph")));
        s.idle(10);
        say(s, 70, u.vector().topOf(1, 0, 1), "Oil hides in fields underground. The Seismograph tells how far the nearest one is, and in which direction");
        say(s, 60, px(24, 14, 8), "The Pumpjack only works with its well over a field. Near the middle it yields more");
        s.rotateCameraY(-90);
        s.idle(15);
        show(s, u, Direction.NORTH, 3, 1, 7, 3, 1, 7);
        spin(s, u, m, u.select().position(3, 1, 7), 64);
        set(s, u, m, State.RUN, "crude_oil", 4000, "methane", 1000);
        say(s, 70, px(24, 28, 62), "Give it Rotational Force from behind. The faster it turns, the more it pumps");
        s.rotateCameraY(90);
        s.idle(15);
        show(s, u, Direction.EAST, 1, 1, 2, 1, 1, 2);
        say(s, 60, px(0, 8, 8), "Crude oil comes out on one side of the well");
        show(s, u, Direction.WEST, 5, 1, 2, 5, 1, 2);
        say(s, 60, px(48, 8, 8), "Natural gas comes out on the other. It is a good fuel too");
        s.markAsFinished();
    }

    /** Queimador em 3,1,3; canos nas cinco bocas. */
    private static void distillation(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.DISTILLATION_TOWER;
        CreateSceneBuilder s = open(b, u, m, "distillation_tower", "Splitting crude oil", 0.66f);
        s.rotateCameraY(25);
        show(s, u, Direction.UP, 3, 1, 3, 3, 1, 3);
        s.idle(5);
        burner(s, HeatLevel.KINDLED);
        say(s, 70, u.vector().topOf(3, 1, 3), "The Distillation Tower boils crude oil. Place a Blaze Burner below its centre");
        s.world().showSection(body(u, m), Direction.DOWN);
        s.idle(20);
        show(s, u, Direction.SOUTH, 3, 2, 1, 3, 2, 1);
        set(s, u, m, State.RUN, "crude_oil", 6000, "diesel", 2000, "heavy_oil", 1500, "kerosene", 1500, "naphtha", 900);
        say(s, 60, px(24, 24, 0), "Crude oil goes in at the front");
        set(s, u, m, State.RUN, "crude_oil", 6000, "diesel", 5600, "heavy_oil", 4000, "kerosene", 4000, "naphtha", 2400);
        show(s, u, Direction.EAST, 1, 2, 3, 1, 2, 3);
        show(s, u, Direction.WEST, 5, 2, 3, 5, 2, 3);
        say(s, 60, px(0, 24, 24), "The heavy parts stay low. Diesel leaves on one side and heavy oil on the other");
        show(s, u, Direction.EAST, 1, 4, 3, 1, 4, 3);
        show(s, u, Direction.NORTH, 3, 4, 5, 3, 4, 5);
        say(s, 60, px(0, 56, 24), "The light parts rise. Kerosene and naphtha leave higher up");
        s.overlay().showControls(u.vector().centerOf(3, 1, 3), Pointing.UP, 50).rightClick().withItem(AllItems.BLAZE_CAKE.asStack());
        burner(s, HeatLevel.SEETHING);
        s.idle(10);
        say(s, 60, u.vector().centerOf(3, 1, 3), "With a Blaze Cake it works twice as fast");
        s.markAsFinished();
    }

    /** Motor em cima, 3,5,3; queimador em 3,1,3. */
    private static void reactor(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.CHEMICAL_REACTOR;
        CreateSceneBuilder s = open(b, u, m, "chemical_reactor", "Making better fuels", 0.85f);
        show(s, u, Direction.DOWN, 3, 5, 3, 3, 5, 3);
        spin(s, u, m, u.select().position(3, 5, 3), 64);
        say(s, 60, px(24, 64, 24), "The Chemical Reactor is stirred from above");
        show(s, u, Direction.UP, 3, 1, 3, 3, 1, 3);
        burner(s, HeatLevel.KINDLED);
        say(s, 60, u.vector().centerOf(3, 1, 3), "Many reactions also need a Blaze Burner below");
        show(s, u, Direction.EAST, 1, 2, 3, 1, 2, 3);
        show(s, u, Direction.WEST, 5, 2, 3, 5, 2, 3);
        set(s, u, m, State.RUN, "kerosene", 6500, "hydrogen", 5000, "rp1", 0, "water", 0);
        say(s, 70, px(0, 24, 24), "Fluids go in at the sides. Either side takes any ingredient");
        show(s, u, Direction.SOUTH, 3, 2, 1, 3, 2, 1);
        set(s, u, m, State.RUN, "kerosene", 4500, "hydrogen", 4500, "rp1", 4000, "water", 0);
        say(s, 70, px(24, 24, 0), "Products come out at the front and at the back. Hydrogen turns kerosene into clean rocket kerosene");
        s.overlay().showControls(px(30, 40, 4), Pointing.RIGHT, 50).rightClick().withItem(new ItemStack(item("deuterium_ice")));
        s.idle(10);
        say(s, 70, px(24, 40, 4), "Solid ingredients go in by hand or by funnel, on any side");
        s.markAsFinished();
    }

    /** Eixo em 3,1,5; canos na entrada e nas saidas. */
    private static void cryogenics(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.CRYOGENIC_PLANT;
        CreateSceneBuilder s = open(b, u, m, "cryogenic_plant", "Making cold liquids", 1);
        s.rotateCameraY(-90);
        s.idle(15);
        show(s, u, Direction.NORTH, 3, 1, 5, 3, 1, 5);
        spin(s, u, m, u.select().position(3, 1, 5), 64);
        s.idle(25);
        s.rotateCameraY(90);
        s.idle(20);
        set(s, u, m, State.RUN, "oxygen", 0, "liquid_oxygen", 3000, "liquid_nitrogen", 6000);
        say(s, 70, px(38, 24, 2), "With nothing at its inlet, the Cryogenic Plant takes in the air around it");
        show(s, u, Direction.WEST, 5, 2, 3, 5, 2, 3);
        show(s, u, Direction.SOUTH, 3, 1, 1, 3, 1, 1);
        say(s, 70, px(48, 24, 24), "On Earth it makes liquid oxygen and liquid nitrogen. Most rocket fuels need that oxygen");
        say(s, 60, px(24, 36, 24), "Other worlds have other air, so they give other fluids");
        show(s, u, Direction.EAST, 1, 2, 3, 1, 2, 3);
        set(s, u, m, State.RUN, "hydrogen", 6000, "liquid_hydrogen", 3000, "liquid_nitrogen", 0);
        say(s, 70, px(0, 24, 24), "Pipe a gas in and it becomes a cold liquid, which takes far less room");
        s.markAsFinished();
    }

    /** Eixo em 3,1,5; canos dos dois lados da base. */
    private static void fueling(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.FUEL_TOWER;
        CreateSceneBuilder s = open(b, u, m, "fuel_tower", "Fueling a ship", 0.7f, 10);
        show(s, u, Direction.EAST, 1, 1, 3, 1, 1, 3);
        show(s, u, Direction.WEST, 5, 1, 3, 5, 1, 3);
        say(s, 70, px(0, 8, 24), "Pipe a fuel into one side and liquid oxygen into the other");
        show(s, u, Direction.NORTH, 3, 1, 5, 3, 1, 5);
        spin(s, u, m, u.select().position(3, 1, 5), 64);
        set(s, u, m, State.RUN, "rp1", 5000, "liquid_oxygen", 9000, "rocket_fuel", 12000);
        say(s, 60, px(24, 34, 2), "Turned from behind, the Fueling Tower blends them in the small tank");
        var ship = s.world().createEntity(w -> {
            var e = java.util.Objects.requireNonNull(BuiltInRegistries.ENTITY_TYPE.get(SpaceCraft.id("sparrow")).create(w));
            place(e, 7);
            return e;
        });
        for (int i = 1; i <= 40; i++) {
            double k = 1 - i / 40.0, y = 1 + 6 * k * k;
            s.world().modifyEntity(ship, e -> place(e, y));
            s.idle(1);
        }
        s.idle(10);
        s.world().modifyBlockEntityNBT(u.select().position(main(m)), FuelMachineEntity.class, t -> {
            t.putString("State", State.SHIP.name());
            t.putFloat("Aim", 90);
            t.putDouble("Slide", 0.6);
            t.putDouble("Drop", 0.95);
        });
        s.idle(20);
        say(s, 80, new Vec3(7.6, 3.5, 4.25), "Land within 12 blocks and leave the ship. The arm finds it and fills the tank");
        say(s, 70, px(24, 34, 2), "Better fuels take you farther with the same tank. Do not mix them: empty the ship before changing");
        s.markAsFinished();
    }

    /** Eixo e volante atras, 3,1,5 e 3,1,6. */
    private static void engine(SceneBuilder b, SceneBuildingUtil u) {
        FuelMachine m = FuelMachine.COMBUSTION_ENGINE;
        CreateSceneBuilder s = open(b, u, m, "combustion_engine", "Rotation from fuel", 1);
        show(s, u, Direction.EAST, 1, 1, 3, 1, 1, 3);
        say(s, 60, px(0, 8, 24), "The Combustion Engine takes fuel on either side");
        show(s, u, Direction.NORTH, 3, 1, 5, 3, 1, 6);
        set(s, u, m, State.RUN, "diesel", 3500);
        spin(s, u, m, u.select().fromTo(3, 1, 5, 3, 1, 6), 128);
        s.rotateCameraY(-60);
        s.idle(20);
        say(s, 60, px(24, 8, 48), "It turns the shaft behind it at 128 RPM");
        say(s, 70, px(24, 30, 24), "Rocket kerosene and diesel give the most stress capacity. Gases and heavy oil give the least");
        s.effects().indicateRedstone(main(m));
        set(s, u, m, State.IDLE, "diesel", 3500);
        s.world().setKineticSpeed(u.select().position(main(m)).add(u.select().fromTo(3, 1, 5, 3, 1, 6)), 0);
        say(s, 60, px(24, 30, 24), "A redstone signal shuts it down and saves fuel");
        s.markAsFinished();
    }
}
