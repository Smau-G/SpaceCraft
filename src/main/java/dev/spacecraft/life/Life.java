package dev.spacecraft.life;

import dev.spacecraft.life.client.LifeClient;
import dev.spacecraft.life.env.Survival;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.suit.SuitItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sobrevivencia no espaco: ar, temperatura, radiacao, trajes, energia, maquinas e montagem. */
public final class Life {
    public static void init(IEventBus bus) {
        LifeContent.register(bus);
        bus.addListener(Life::capabilities);
        bus.addListener(Life::network);
    }

    private static void capabilities(RegisterCapabilitiesEvent e) {
        for (MachineKind k : MachineKind.values()) {
            var type = LifeContent.MACHINE_ENTITIES.get(k).get();
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (m, side) -> m.itemsFor(side));
            e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (m, side) -> m.energyFor(side));
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (m, side) -> m.fluidsFor(side));
        }
        for (var t : dev.spacecraft.life.suit.SuitTier.values()) {
            var chest = (SuitItem) LifeContent.item(t.id + "_" + ArmorItem.Type.CHESTPLATE.getName());
            e.registerItem(Capabilities.EnergyStorage.ITEM, (st, c) -> new ComponentEnergyStorage(st, LifeContent.ENERGY.get(), t.energy, 20_000, 0), chest);
        }
    }

    private static void network(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("life1");
        r.playToClient(VitalsPayload.TYPE, VitalsPayload.CODEC, (p, c) -> LifeClient.vitals(p));
        r.playToClient(MachineViewPayload.TYPE, MachineViewPayload.CODEC, (p, c) -> LifeClient.machine(p));
        r.playToServer(JetPayload.TYPE, JetPayload.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer s) Survival.jetInput(s, p); });
    }
}
