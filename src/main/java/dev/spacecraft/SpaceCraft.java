package dev.spacecraft;

import dev.spacecraft.ship.ModShips;
import dev.spacecraft.world.ModWorld;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(SpaceCraft.ID)
public final class SpaceCraft {
    public static final String ID = "spacecraft";

    public SpaceCraft(IEventBus bus) {
        ModSounds.init(bus);
        ModWorld.init(bus);
        ModShips.init(bus);
        dev.spacecraft.music.Music.init(bus);
        dev.spacecraft.creature.ModCreatures.init(bus);
        dev.spacecraft.creature.gen.GenKinds.maker = id -> {
            var b = dev.spacecraft.core.Universe.body(id);
            return b == null || b.planet == null ? java.util.List.of() : dev.spacecraft.creature.gen.GenMaker.of(b.planet);
        };
        dev.spacecraft.peril.Peril.init(bus);
        dev.spacecraft.life.Life.init(bus);
        dev.spacecraft.alien.ModAliens.init(bus);
        dev.spacecraft.fuel.FuelContent.init(bus);
        NeoForge.EVENT_BUS.addListener(dev.spacecraft.ship.ShipServer::loggedOut);
        // o Vulto rouba calor do traje em vez de ferir direto
        NeoForge.EVENT_BUS.addListener((dev.spacecraft.creature.HeatStealEvent e) -> {
            dev.spacecraft.life.env.Survival.stealHeat(e.getPlayer(), e.getDegrees());
            e.setCanceled(true);
        });
    }

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
}
