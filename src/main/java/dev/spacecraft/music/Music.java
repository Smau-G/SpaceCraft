package dev.spacecraft.music;

import dev.spacecraft.SpaceCraft;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Discos e sinfonias. No construtor do mod: Music.init(bus). */
public final class Music {
    /** Mundos cuja sinfonia ja existe em sounds/music/. Cada um tem um jukebox_song com o mesmo nome. */
    public static final List<String> WORLDS = List.of(/*WORLDS*/"moon", "mars", "venus", "europa"/*END*/);

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SpaceCraft.ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UnchartedSong>> SONG = COMPONENTS.register("uncharted_song",
            () -> DataComponentType.<UnchartedSong>builder().persistent(UnchartedSong.CODEC).networkSynchronized(UnchartedSong.STREAM_CODEC).cacheEncoding().build());
    public static final DeferredHolder<SoundEvent, SoundEvent> UNCHARTED_SOUND = sound("music_disc.uncharted");
    public static final DeferredItem<Item> UNCHARTED_DISC = ITEMS.registerItem("music_disc_uncharted", UnchartedDiscItem::new, disc("uncharted"));

    static {
        for (String world : WORLDS) {
            sound("music." + world);
            sound("music_disc." + world);
            ITEMS.registerSimpleItem("music_disc_" + world, disc(world));
        }
    }

    private Music() {}

    /** Os discos dos mundos fixos, para a aba do criativo. */
    public static java.util.Collection<DeferredHolder<Item, ? extends Item>> discs() {
        return ITEMS.getEntries().stream().filter(d -> d != UNCHARTED_DISC).toList();
    }

    public static void init(IEventBus bus) {
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        bus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1").playToClient(
                SongPayload.TYPE, SongPayload.STREAM_CODEC, (p, context) -> dev.spacecraft.music.client.ClientMusic.expect(p.pos(), p.song())));
    }

    /** O disco de um mundo gerado. */
    public static ItemStack disc(UnchartedSong song) {
        ItemStack stack = new ItemStack(UNCHARTED_DISC.get());
        stack.set(SONG.get(), song);
        return stack;
    }

    private static Item.Properties disc(String song) {
        return new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                .jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, SpaceCraft.id(song)));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return dev.spacecraft.ModSounds.of(name);
    }
}
