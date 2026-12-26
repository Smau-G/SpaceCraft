package dev.spacecraft;

import dev.spacecraft.ship.ModShips;
import dev.spacecraft.world.ModWorld;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(SpaceCraft.ID)
public final class SpaceCraft {
    public static final String ID = "spacecraft";

    public SpaceCraft(IEventBus bus) {
        ModSounds.init(bus);
        ModWorld.init(bus);
        ModShips.init(bus);
        dev.spacecraft.music.Music.init(bus);
        dev.spacecraft.creature.ModCreatures.init(bus);
    }

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
}
