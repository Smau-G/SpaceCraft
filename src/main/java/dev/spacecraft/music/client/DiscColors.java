package dev.spacecraft.music.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.music.Music;
import dev.spacecraft.music.UnchartedSong;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Pinta o rotulo do disco de um mundo gerado com a cor do chao desse mundo. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class DiscColors {
    private static final int LABEL = 1;

    private DiscColors() {}

    @SubscribeEvent
    static void register(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            UnchartedSong song = stack.get(Music.SONG.get());
            return layer == LABEL && song != null ? 0xFF000000 | song.ground() : 0xFFFFFFFF;
        }, Music.UNCHARTED_DISC.get());
    }
}
