package dev.spacecraft.creature.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.model.*;
import dev.spacecraft.creature.entity.GenCreature;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;

/** Bichos com modelo desenhado so para eles, que usam o mesmo cerebro dos montados por pecas. */
final class OwnArt {
    record Art(Supplier<LayerDefinition> model, boolean glow, boolean sheer) {}

    static final Map<String, Art> ALL = Map.ofEntries(
            Map.entry("own_ore_tick", new Art(OreTickModel::createBodyLayer, true, false)),
            Map.entry("own_void_jelly", new Art(VoidJellyModel::createBodyLayer, true, true)),
            Map.entry("own_rock_mimic", new Art(RockMimicModel::createBodyLayer, true, false)),
            Map.entry("own_lantern_shoal", new Art(LanternShoalModel::createBodyLayer, true, true)),
            Map.entry("own_choir_ray", new Art(ChoirRayModel::createBodyLayer, true, false)),
            Map.entry("own_under_ice_hunter", new Art(UnderIceHunterModel::createBodyLayer, false, false)),
            Map.entry("own_sulfur_drake", new Art(SulfurDrakeModel::createBodyLayer, true, false)),
            Map.entry("own_acid_petal", new Art(AcidPetalModel::createBodyLayer, true, true)),
            Map.entry("own_galena_yak", new Art(GalenaYakModel::createBodyLayer, true, false)),
            Map.entry("own_vent_crab", new Art(VentCrabModel::createBodyLayer, true, false)),
            Map.entry("own_ribbon_eel", new Art(RibbonEelModel::createBodyLayer, true, true)),
            Map.entry("own_ice_skater", new Art(IceSkaterModel::createBodyLayer, true, false)),
            Map.entry("own_tumble_crab", new Art(TumbleCrabModel::createBodyLayer, true, false)),
            Map.entry("own_hull_barnacle", new Art(HullBarnacleModel::createBodyLayer, true, false)),
            Map.entry("own_lode_whale", new Art(LodeWhaleModel::createBodyLayer, true, false)));

    private static final String[] ORES = {"", "", "_nickel", "_nickel", "_gold", "_platinum", "_iridium"};

    private OwnArt() {}

    /** O carrapato mostra na barriga o minerio que comeu; os outros tem uma pele so. */
    static ResourceLocation skin(String shape, GenCreature e, boolean glow) {
        String id = shape.substring(4), more = id.equals("ore_tick") ? ORES[Math.floorMod(e.getUUID().hashCode(), ORES.length)] : "";
        return SpaceCraft.id("textures/entity/" + id + more + (glow ? "_glow" : "") + ".png");
    }
}
