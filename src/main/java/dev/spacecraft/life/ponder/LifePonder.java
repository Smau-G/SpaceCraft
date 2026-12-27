package dev.spacecraft.life.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.MachineBlock;
import dev.spacecraft.life.machine.MachineKind;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Tutoriais das nossas maquinas, no mesmo livro animado do Create (segurar W em cima do item).
 * Os cenarios (assets/spacecraft/ponder) e as traducoes saem de ferramentas/ponder.py, que le os textos deste arquivo.
 */
public final class LifePonder implements PonderPlugin {
    private static final ResourceLocation TAG = SpaceCraft.id("space_life");
    private static final MachineKind[] SHAFTED = java.util.Arrays.stream(MachineKind.values()).filter(k -> k.shaft).toArray(MachineKind[]::new);

    private static final String[] DIALS = {"barometer", "thermometer", "gravimeter", "radiometer"};

    @Override public String getModId() { return SpaceCraft.ID; }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> h) {
        h.addStoryBoard(SpaceCraft.id("dynamo"), "dynamo", LifePonder::dynamo, TAG);
        h.addStoryBoard(SpaceCraft.id("traction_motor"), "traction_motor", LifePonder::motor, TAG);
        h.addStoryBoard(SpaceCraft.id("oxygen_distributor"), "sealed_room", LifePonder::sealedRoom, TAG);
        h.addStoryBoard(SpaceCraft.id("seal_patch"), "sealed_room", LifePonder::sealedRoom);
        h.addStoryBoard(SpaceCraft.id("airlock_door"), "sealed_room", LifePonder::sealedRoom);
        for (String s : new String[]{"ice_melter", "electrolyzer", "gas_pipe"}) h.addStoryBoard(SpaceCraft.id(s), "oxygen_from_ice", LifePonder::oxygenFromIce, TAG);
        h.addStoryBoard(SpaceCraft.id("trajectory_table"), "trajectory_table", LifePonder::table, TAG);
        h.addStoryBoard(SpaceCraft.id("vehicle_assembler"), "vehicle_assembler", LifePonder::hangar, TAG);
        for (String d : DIALS) h.addStoryBoard(SpaceCraft.id(d), "instruments", LifePonder::instruments, TAG);
        h.addStoryBoard(SpaceCraft.id("planetary_analyzer"), "planetary_analyzer", LifePonder::analyzer, TAG);
        for (MachineKind k : SHAFTED) h.addStoryBoard(SpaceCraft.id(k.id), "shaft_socket", LifePonder::shaftSocket);
    }

    @Override public void registerTags(PonderTagRegistrationHelper<ResourceLocation> h) {
        h.registerTag(TAG).addToIndex().item(LifeContent.item("space_suit_helmet"), true, false).title("Living in Space").description("Air, power and ships far from home").register();
        var t = h.addToTag(TAG);
        for (String s : new String[]{"dynamo", "traction_motor", "oxygen_distributor", "ice_melter", "electrolyzer", "trajectory_table", "vehicle_assembler", "planetary_analyzer"}) t.add(SpaceCraft.id(s));
        for (String d : DIALS) t.add(SpaceCraft.id(d));
        // Aparecem tambem nas listas do proprio Create, junto das maquinas dele.
        h.addToTag(AllCreatePonderTags.KINETIC_SOURCES).add(SpaceCraft.id("traction_motor"));
        var k = h.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(SpaceCraft.id("dynamo"));
        for (MachineKind m : SHAFTED) k.add(SpaceCraft.id(m.id));
        k.add(SpaceCraft.id("planetary_analyzer"));
    }

    // ------------------------------------------------ ajudas

    private static void say(CreateSceneBuilder s, int ticks, Vec3 at, String text) {
        s.overlay().showText(ticks).attachKeyFrame().text(text).placeNearTarget().pointAt(at);
        s.idle(ticks + 15);
    }

    private static void lit(CreateSceneBuilder s, BlockPos p, boolean on) { s.world().modifyBlock(p, b -> b.setValue(MachineBlock.LIT, on), false); }
    private static ItemStack st(String id) { return new ItemStack(LifeContent.item(id)); }

    private static void line(CreateSceneBuilder s, SceneBuildingUtil u, int from, int to, int y, int z) {
        for (int x = from; x != to + Integer.signum(to - from); x += Integer.signum(to - from)) { s.world().showSection(u.select().position(x, y, z), Direction.DOWN); s.idle(4); }
    }

    // ------------------------------------------------ cenas

    /** 0..4 em z=2: roda, eixo, dinamo, cabo, bateria. */
    private static void dynamo(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("dynamo", "Turning rotation into power");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos dynamo = u.grid().at(2, 1, 2), battery = u.grid().at(0, 1, 2);
        Selection spin = u.select().fromTo(2, 1, 2, 4, 1, 2);
        s.idle(10);
        line(s, u, 4, 2, 1, 2);
        s.world().setKineticSpeed(spin, 32);
        s.effects().rotationSpeedIndicator(dynamo);
        s.idle(10);
        say(s, 70, u.vector().topOf(dynamo), "The Dynamo turns Rotational Force into electric power");
        line(s, u, 1, 0, 1, 2);
        say(s, 70, u.vector().topOf(1, 1, 2), "Cables carry it to batteries and machines");
        for (int c = 1; c <= 4; c++) {
            int n = c;
            s.world().modifyBlock(battery, x -> x.setValue(MachineBlock.CHARGE, n), false);
            s.idle(8);
        }
        s.world().setKineticSpeed(spin, 128);
        s.effects().rotationSpeedIndicator(dynamo);
        say(s, 70, u.vector().topOf(dynamo), "The faster it spins, the more power it makes and the more stress it takes");
        s.overlay().showControls(u.vector().topOf(dynamo), Pointing.DOWN, 50).withItem(AllItems.GOGGLES.asStack());
        say(s, 60, u.vector().topOf(dynamo), "Engineer's Goggles show how much it is making");
        s.markAsFinished();
    }

    /** 0..4 em z=2: ventilador, eixo, motor, cabo, bateria. */
    private static void motor(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("traction_motor", "Running Create machines on power");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos motor = u.grid().at(2, 1, 2);
        Selection spin = u.select().fromTo(2, 1, 2, 4, 1, 2);
        s.idle(10);
        line(s, u, 0, 4, 1, 2);
        s.world().setKineticSpeed(spin, 32);
        s.effects().rotationSpeedIndicator(motor);
        s.idle(10);
        say(s, 70, u.vector().topOf(motor), "There is no wind or running water in space. The Traction Motor spins on electric power instead");
        Vec3 side = u.vector().blockSurface(motor, Direction.NORTH);
        s.overlay().showFilterSlotInput(side, Direction.NORTH, 80);
        s.overlay().showControls(side, Pointing.DOWN, 60).rightClick();
        s.idle(20);
        say(s, 60, side, "Set the speed on any of its sides");
        s.world().setKineticSpeed(spin, 96);
        s.effects().rotationSpeedIndicator(motor);
        say(s, 70, u.vector().topOf(motor), "It uses more power than a Dynamo gives back for the same speed");
        s.markAsFinished();
    }

    /** Os quatro mostradores em x=3,1 e z=1,3, olhando para o norte. */
    private static void instruments(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("instruments", "Reading the conditions of a world");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos bar = u.grid().at(3, 1, 1), hot = u.grid().at(1, 1, 1), g = u.grid().at(3, 1, 3), rad = u.grid().at(1, 1, 3);
        s.idle(10);
        s.world().showSection(u.select().position(bar), Direction.DOWN);
        s.idle(10);
        turn(s, u, bar, 1);
        say(s, 70, u.vector().topOf(bar), "The Barometer shows the pressure. With no air, the needle stays down");
        s.world().showSection(u.select().position(hot), Direction.DOWN);
        s.idle(10);
        turn(s, u, hot, 120);
        say(s, 70, u.vector().topOf(hot), "The Thermometer follows day and night");
        s.world().showSection(u.select().position(g), Direction.DOWN);
        s.idle(5);
        s.world().showSection(u.select().position(rad), Direction.DOWN);
        s.idle(10);
        turn(s, u, g, 2);
        turn(s, u, rad, 2);
        say(s, 70, u.vector().topOf(g), "The Gravimeter and the Radiometer tell what your body will have to bear");
        s.overlay().showControls(u.vector().topOf(bar), Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
        say(s, 70, u.vector().topOf(bar), "Engineer's Goggles show the exact value, and a Comparator reads the needle");
        s.markAsFinished();
    }

    private static void turn(CreateSceneBuilder s, SceneBuildingUtil u, BlockPos p, double to) { s.world().modifyBlockEntityNBT(u.select().position(p), dev.spacecraft.life.probe.DialEntity.class, t -> t.putDouble("Value", to)); }

    /** Analisador em 2,1,2 olhando para o norte; eixo 2,1,3 e motor criativo 2,1,4. */
    private static void analyzer(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("planetary_analyzer", "Studying a whole world");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos at = u.grid().at(2, 1, 2);
        Selection spin = u.select().fromTo(2, 1, 2, 2, 1, 4);
        s.idle(10);
        s.world().showSection(u.select().position(at), Direction.DOWN);
        s.idle(15);
        say(s, 70, u.vector().topOf(at), "The Planetary Analyzer studies the world it stands on");
        s.world().showSection(u.select().fromTo(2, 1, 3, 2, 1, 4), Direction.DOWN);
        s.idle(10);
        s.world().setKineticSpeed(spin, 32);
        s.effects().rotationSpeedIndicator(at);
        say(s, 70, u.vector().blockSurface(at, Direction.SOUTH), "It runs on Rotational Force. The faster it spins, the sooner it is done");
        s.overlay().showControls(u.vector().topOf(at), Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
        say(s, 80, u.vector().topOf(at), "First it finds the gases, then the minerals, and at last what life there is like");
        s.overlay().showControls(u.vector().topOf(at), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(net.minecraft.world.item.Items.PAPER));
        say(s, 70, u.vector().topOf(at), "Give it Paper to get a report you can read anywhere");
        s.markAsFinished();
    }

    /** Maquina em 2,1,2 olhando para o norte; eixo 2,1,3 e motor criativo 2,1,4. */
    private static void shaftSocket(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("shaft_socket", "Machines driven by a shaft");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos m = u.grid().at(2, 1, 2);
        Selection spin = u.select().fromTo(2, 1, 2, 2, 1, 4);
        s.idle(10);
        s.world().showSection(u.select().position(m), Direction.DOWN);
        s.idle(15);
        s.rotateCameraY(-90);
        s.idle(20);
        say(s, 60, u.vector().blockSurface(m, Direction.SOUTH), "Some machines have a shaft opening on the back");
        s.world().showSection(u.select().position(2, 1, 3), Direction.NORTH);
        s.idle(5);
        s.world().showSection(u.select().position(2, 1, 4), Direction.NORTH);
        s.idle(10);
        s.world().setKineticSpeed(spin, 32);
        s.effects().rotationSpeedIndicator(u.grid().at(2, 1, 3));
        lit(s, m, true);
        say(s, 70, u.vector().topOf(m), "Connect a shaft and they run on Rotational Force, with no cables at all");
        s.world().setKineticSpeed(spin, 128);
        s.effects().rotationSpeedIndicator(u.grid().at(2, 1, 3));
        say(s, 70, u.vector().topOf(m), "At 128 RPM or more, machines that follow recipes work twice as fast");
        s.world().showSection(u.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
        s.idle(15);
        say(s, 60, u.vector().topOf(1, 1, 2), "Electric power works too. Use whichever you have");
        s.markAsFinished();
    }

    /** Sala de 5x5 por 4, com a frente (z=0) de vidro. Distribuidor em 2,1,2; furo em 1,2,0; porta em 0,1,2. */
    private static void sealedRoom(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("sealed_room", "Keeping air in a base");
        s.configureBasePlate(0, 0, 5);
        s.scaleSceneView(0.85f);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos dist = u.grid().at(2, 1, 2), hole = u.grid().at(1, 2, 0);
        Selection walls = u.select().fromTo(0, 1, 0, 4, 4, 4).substract(u.select().position(dist));
        s.idle(10);
        s.world().showSection(u.select().position(dist), Direction.DOWN);
        s.idle(10);
        say(s, 70, u.vector().topOf(dist), "The Oxygen Distributor needs oxygen, power and a sealed room around it");
        s.world().showSection(u.select().fromTo(0, 1, 4, 4, 3, 4), Direction.DOWN);
        s.idle(5);
        s.world().showSection(u.select().fromTo(4, 1, 0, 4, 3, 3), Direction.DOWN);
        s.idle(5);
        s.world().showSection(u.select().fromTo(0, 1, 0, 3, 3, 0).add(u.select().fromTo(0, 1, 1, 0, 3, 3)), Direction.DOWN);
        s.idle(15);
        lit(s, dist, true);
        s.effects().emitParticles(u.vector().topOf(dist), s.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, 0.05, 0)), 2, 60);
        say(s, 70, u.vector().centerOf(2, 2, 2), "Close walls, floor and ceiling, and the air fills the whole room. The helmet can come off");
        s.overlay().showOutline(PonderPalette.GREEN, "door", u.select().fromTo(0, 1, 2, 0, 2, 2), 70);
        say(s, 60, u.vector().centerOf(0, 2, 2), "Airlock Doors keep the air in, even while open");
        s.world().destroyBlock(hole);
        s.effects().emitParticles(u.vector().centerOf(hole), s.effects().simpleParticleEmitter(ParticleTypes.POOF, new Vec3(0, 0, -0.2)), 4, 90);
        s.overlay().showOutline(PonderPalette.RED, "hole", u.select().position(hole), 80);
        say(s, 70, u.vector().centerOf(hole), "A single hole lets all the air out. The stream of air shows where it is");
        s.overlay().showControls(u.vector().centerOf(hole), Pointing.DOWN, 40).rightClick().withItem(st("seal_patch"));
        s.idle(20);
        s.world().setBlock(hole, LifeContent.HULL.get().defaultBlockState(), true);
        say(s, 60, u.vector().centerOf(hole), "A Seal Patch used nearby closes it");
        s.markAsFinished();
    }

    /** 4..0 em z=2: derretedor, cano, eletrolisador, cano, tanque; cabo em z=3. */
    private static void oxygenFromIce(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("oxygen_from_ice", "Making oxygen from ice");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos melter = u.grid().at(4, 1, 2), split = u.grid().at(2, 1, 2), tank = u.grid().at(0, 1, 2);
        s.idle(10);
        s.world().showSection(u.select().fromTo(0, 1, 3, 4, 1, 3), Direction.DOWN);
        s.idle(5);
        s.world().showSection(u.select().position(melter), Direction.DOWN);
        s.idle(10);
        s.overlay().showControls(u.vector().topOf(melter), Pointing.DOWN, 40).withItem(new ItemStack(Blocks.ICE));
        s.idle(10);
        lit(s, melter, true);
        say(s, 60, u.vector().topOf(melter), "The Ice Melter turns any ice into water, even the ice found on other worlds");
        line(s, u, 3, 2, 1, 2);
        lit(s, split, true);
        s.effects().emitParticles(u.vector().topOf(split), s.effects().simpleParticleEmitter(ParticleTypes.BUBBLE_POP, new Vec3(0, 0.05, 0)), 1, 80);
        say(s, 70, u.vector().topOf(split), "The Electrolyzer splits water into oxygen and hydrogen");
        line(s, u, 1, 0, 1, 2);
        say(s, 60, u.vector().topOf(tank), "Pipes carry the oxygen to tanks, distributors and suit stations");
        say(s, 60, u.vector().topOf(split), "Keep the hydrogen. It is where rocket fuel begins");
        s.markAsFinished();
    }

    /** Mesa em 2,1,2 olhando para o norte. */
    private static void table(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("trajectory_table", "Planning a trip");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos t = u.grid().at(2, 1, 2);
        s.idle(10);
        s.world().showSection(u.select().position(t), Direction.DOWN);
        s.idle(15);
        say(s, 60, u.vector().topOf(t), "The Trajectory Table plots a route between worlds");
        s.overlay().showControls(u.vector().topOf(t), Pointing.DOWN, 40).withItem(st("sparrow"));
        s.idle(10);
        say(s, 70, u.vector().topOf(t), "It reads a ship parked nearby, or a ship placed in its slot");
        lit(s, t, true);
        say(s, 70, u.vector().blockSurface(t, Direction.NORTH), "Pick a destination, one way or round trip, and it recommends how much fuel to load");
        say(s, 60, u.vector().blockSurface(t, Direction.NORTH), "Far from home there may be nowhere to refuel");
        s.markAsFinished();
    }

    /** Hangar em 2,1,2, bau em 4,1,2 e funil por cima. */
    private static void hangar(SceneBuilder b, SceneBuildingUtil u) {
        CreateSceneBuilder s = new CreateSceneBuilder(b);
        s.title("vehicle_assembler", "Building ships in stages");
        s.configureBasePlate(0, 0, 5);
        s.world().showSection(u.select().layer(0), Direction.UP);
        BlockPos h = u.grid().at(2, 1, 2);
        s.idle(10);
        s.world().showSection(u.select().position(h), Direction.DOWN);
        s.idle(15);
        say(s, 60, u.vector().topOf(h), "Ships, probes and satellites are built here, one stage at a time");
        for (String part : new String[]{"steel_plate", "rocket_nozzle", "flight_computer"}) {
            s.overlay().showControls(u.vector().topOf(h), Pointing.DOWN, 18).withItem(st(part));
            s.idle(24);
        }
        lit(s, h, true);
        say(s, 70, u.vector().topOf(h), "Each stage asks for its own parts. The ship takes shape above as they go in");
        s.world().showSection(u.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
        s.world().showSection(u.select().fromTo(2, 1, 3, 2, 1, 4), Direction.NORTH);
        s.idle(15);
        s.world().setKineticSpeed(u.select().fromTo(2, 1, 2, 2, 1, 4), 64);
        say(s, 70, u.vector().topOf(h), "It needs a lot of power, from cables, from a shaft on the back, or both");
        s.markAsFinished();
    }
}
