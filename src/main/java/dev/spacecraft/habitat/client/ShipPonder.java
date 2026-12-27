package dev.spacecraft.habitat.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.habitat.HabitatContent;
import dev.spacecraft.habitat.part.SolarWingBlock;
import dev.spacecraft.life.LifeContent;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Tutoriais animados da nave, no Ponder do Create. As estruturas saem de ponder.py; a nave ocupa x 2-6, y 2-6, z 1-7. */
final class ShipPonder implements PonderPlugin {
    @Override public String getModId() { return SpaceCraft.ID; }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> to) {
        var hull = to.forComponents(HabitatContent.HELM.getId(), HabitatContent.ARMOR.getId(), HabitatContent.ARMOR_WHITE.getId(), HabitatContent.SLOPE.getId(), HabitatContent.SLOPE_WHITE.getId(),
                HabitatContent.PANEL.getId(), HabitatContent.FLOOR.getId(), HabitatContent.RAMP.getId());
        hull.addStoryBoard("habitat/hull", ShipPonder::hull);
        to.forComponents(HabitatContent.HELM.getId(), HabitatContent.SUPPORT.getId(), HabitatContent.SOLAR_WING.getId()).addStoryBoard("habitat/systems", ShipPonder::systems);
        to.forComponents(HabitatContent.HELM.getId(), HabitatContent.ENGINE.getId()).addStoryBoard("habitat/hull", ShipPonder::flight);
    }

    private static void start(SceneBuilder s, String id, String title) {
        s.title(id, title);
        s.configureBasePlate(0, 0, 9);
        s.scaleSceneView(0.8F);
        s.showBasePlate();
        s.idle(10);
    }

    private static void say(SceneBuilder s, int ticks, String text, Vec3 at) {
        s.overlay().showText(ticks).text(text).pointAt(at).placeNearTarget().attachKeyFrame();
        s.idle(ticks + 10);
    }

    static void hull(SceneBuilder s, SceneBuildingUtil u) {
        start(s, "habitat_hull", "Building a Habitable Ship");
        var floor = u.select().fromTo(2, 2, 1, 6, 2, 7);
        s.world().showSection(floor, Direction.DOWN);
        s.idle(15);
        say(s, 60, "The ship is made of blocks: its shape and size are up to you", u.vector().topOf(4, 2, 4));
        s.overlay().showOutline(PonderPalette.GREEN, "piso", floor, 60);
        say(s, 60, "Start with the floor, using any hull part", u.vector().topOf(3, 2, 5));
        s.world().showSection(u.select().position(4, 3, 2), Direction.DOWN);
        s.idle(10);
        s.overlay().showBigLine(PonderPalette.OUTPUT, u.vector().centerOf(4, 3, 2), u.vector().centerOf(4, 3, -1), 60);
        say(s, 70, "Place the Helm facing the front of the ship", u.vector().topOf(4, 3, 2));
        for (int y = 3; y <= 5; y++) { s.world().showSection(u.select().fromTo(2, y, 1, 6, y, 7).substract(u.select().position(4, 3, 2)), Direction.DOWN); s.idle(8); }
        s.world().showSection(u.select().fromTo(2, 6, 1, 6, 6, 7), Direction.DOWN);
        s.idle(10);
        say(s, 70, "Close the walls and roof. Windows count as hull too", u.vector().blockSurface(new BlockPos(2, 4, 3), Direction.WEST));
        BlockPos hole = new BlockPos(2, 5, 5);
        s.world().destroyBlock(hole);
        s.effects().emitParticles(u.vector().blockSurface(hole, Direction.WEST), s.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(-0.25, 0, 0)), 2, 70);
        s.overlay().showOutline(PonderPalette.RED, "furo", u.select().position(hole), 70);
        say(s, 60, "A single hole is enough to let the air out", u.vector().blockSurface(hole, Direction.WEST));
        s.world().hideSection(u.select().fromTo(2, 6, 1, 6, 6, 7), Direction.UP);
        s.idle(15);
        s.overlay().showControls(u.vector().topOf(4, 3, 2), Pointing.DOWN, 60).rightClick();
        s.idle(5);
        say(s, 70, "Use the Helm: it tells you where the hull is open", u.vector().centerOf(4, 3, 2));
        s.world().restoreBlocks(u.select().position(hole));
        s.effects().indicateSuccess(hole);
        s.world().showSection(u.select().fromTo(2, 6, 1, 6, 6, 7), Direction.DOWN);
        s.idle(20);
        s.markAsFinished();
    }

    static void systems(SceneBuilder s, SceneBuildingUtil u) {
        start(s, "habitat_systems", "Fuel, Air and Power");
        s.scaleSceneView(0.6F);
        var tanks = u.select().fromTo(3, 3, 5, 3, 4, 6);
        BlockPos support = new BlockPos(5, 3, 6);
        var farm = u.select().fromTo(5, 3, 4, 5, 4, 5);
        s.world().showSection(u.select().fromTo(2, 2, 1, 6, 2, 7), Direction.DOWN);
        s.world().showSection(u.select().fromTo(2, 3, 1, 6, 3, 1).add(u.select().fromTo(6, 3, 2, 6, 5, 7)).add(u.select().fromTo(3, 3, 7, 5, 5, 7)), Direction.DOWN);
        s.idle(15);
        s.world().showSection(tanks, Direction.DOWN);
        s.idle(15);
        s.overlay().showOutline(PonderPalette.INPUT, "tanques", tanks, 70);
        say(s, 70, "Create Fluid Tanks aboard store the fuel and the oxygen", u.vector().topOf(3, 4, 5));
        s.world().showSection(u.select().position(support), Direction.DOWN);
        s.idle(10);
        say(s, 70, "Life Support fills the ship with air and stores its power", u.vector().topOf(support));
        s.world().showSection(u.select().position(7, 5, 5), Direction.WEST);
        s.idle(15);
        for (int i = 0; i < 40; i++) { float o = (i + 1) / 40F; s.world().modifyBlockEntity(new BlockPos(7, 5, 5), SolarWingBlock.Entity.class, w -> { w.openO = w.open; w.open = o; }); s.idle(1); }
        s.world().modifyBlockEntity(new BlockPos(7, 5, 5), SolarWingBlock.Entity.class, w -> w.openO = 1);
        say(s, 80, "Solar Wings unfold by themselves in space and charge the battery", u.vector().topOf(7, 5, 5));
        say(s, 80, "The Sun-Tracking Wing turns to face the sun and makes much more", u.vector().topOf(7, 5, 5));
        // a estrutura perde a plantacao ao carregar, por falta de luz
        s.world().setBlock(new BlockPos(5, 4, 4), Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), false);
        s.world().setBlock(new BlockPos(5, 4, 5), Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), false);
        s.world().showSection(farm, Direction.DOWN);
        s.idle(15);
        say(s, 70, "Plants give air back: 20 of them keep one person breathing", u.vector().topOf(5, 4, 4));
        s.overlay().showOutline(PonderPalette.GREEN, "bateria", u.select().position(support), 70);
        say(s, 70, "Cables attached to Life Support share the same battery", u.vector().centerOf(support));
        s.markAsFinished();
    }

    static void flight(SceneBuilder s, SceneBuildingUtil u) {
        start(s, "habitat_flight", "Taking Off");
        var ship = s.world().showIndependentSection(u.select().fromTo(2, 2, 1, 6, 6, 7), Direction.DOWN);
        s.idle(20);
        var below = u.select().position(3, 2, 2).add(u.select().position(5, 2, 2)).add(u.select().position(3, 2, 6)).add(u.select().position(5, 2, 6));
        s.overlay().showOutline(PonderPalette.OUTPUT, "baixo", below, 140);
        say(s, 60, "Engines facing down lift the ship off the ground", u.vector().blockSurface(new BlockPos(3, 2, 2), Direction.DOWN));
        say(s, 70, "Each one lifts 200 tonnes on Earth. Everything aboard has weight", u.vector().blockSurface(new BlockPos(2, 3, 3), Direction.WEST));
        s.rotateCameraY(180);
        s.idle(40);
        say(s, 70, "Engines facing back carry the ship to other worlds", u.vector().blockSurface(new BlockPos(4, 4, 7), Direction.SOUTH));
        s.rotateCameraY(-180);
        s.idle(40);
        say(s, 70, "At the Helm, pick a destination on the map and press the button", u.vector().blockSurface(new BlockPos(4, 5, 1), Direction.NORTH));
        s.world().modifyBlocks(below, b -> b.setValue(BlockStateProperties.LIT, true), false);
        for (int[] e : new int[][] {{3, 2}, {5, 2}, {3, 6}, {5, 6}}) {
            Vec3 at = u.vector().blockSurface(new BlockPos(e[0], 2, e[1]), Direction.DOWN);
            s.effects().emitParticles(at, s.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(0, -0.3, 0)), 4, 45);
            s.effects().emitParticles(at.add(0, -0.8, 0), s.effects().simpleParticleEmitter(ParticleTypes.CAMPFIRE_COSY_SMOKE, new Vec3((e[0] - 4) * 0.06, 0.01, (e[1] - 4) * 0.03)), 1, 60);
        }
        s.idle(30);
        s.world().moveSection(ship, new Vec3(0, 2.5, 0), 60);
        s.idle(50);
        say(s, 80, "During the trip you can walk, build and farm aboard", u.vector().centerOf(4, 7, 3));
        s.markAsFinished();
    }
}
