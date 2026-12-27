package dev.spacecraft.music.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.music.Composer;
import dev.spacecraft.music.SampleBank;
import dev.spacecraft.music.Synth;
import dev.spacecraft.music.Traits;
import dev.spacecraft.music.UnchartedSong;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Lado do cliente: monta a sinfonia de um mundo gerado e a toca. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class ClientMusic {
    private static final ResourceLocation DISC = SpaceCraft.id("music_disc.uncharted");
    private static final Map<BlockPos, UnchartedSong> EXPECTED = new HashMap<>();

    private ClientMusic() {}

    public static void expect(BlockPos pos, UnchartedSong song) { EXPECTED.put(pos.immutable(), song); }

    /** Musica de fundo do mundo gerado em que o jogador esta. */
    public static SoundInstance background(UnchartedSong song) { return new ComposedSound(song, null, ComposedSound.Mode.BACKGROUND); }

    /** A melodia que chama de longe quem passa a 64 blocos do disco. Para quando o ponto fica longe ou stopCalling e chamado. */
    public static ComposedSound calling(UnchartedSong song, BlockPos pos) { return new ComposedSound(song, pos, ComposedSound.Mode.CALLING); }

    @SubscribeEvent
    static void replaceDisc(PlaySoundEvent event) {
        SoundInstance original = event.getOriginalSound();
        if (!original.getLocation().equals(DISC) || original instanceof ComposedSound) return;
        BlockPos pos = BlockPos.containing(original.getX(), original.getY(), original.getZ());
        UnchartedSong song = EXPECTED.remove(pos);
        if (song != null) event.setSound(new ComposedSound(song, pos, ComposedSound.Mode.JUKEBOX));
    }

    static CompletableFuture<AudioStream> open(Traits traits, boolean mono) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        return CompletableFuture.supplyAsync(() -> {
            Synth synth = new Synth(Composer.compose(traits), bank(resources));
            return new ComposedStream(synth, mono);
        }, Util.backgroundExecutor());
    }

    private static SampleBank bank(ResourceManager resources) {
        Map<String, List<SampleBank.Zone>> zones = new HashMap<>();
        try (Reader reader = resources.openAsReader(SpaceCraft.id("sounds/composer/bank.json"))) {
            JsonObject json = GsonHelper.parse(reader);
            for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                List<SampleBank.Zone> list = new ArrayList<>();
                for (JsonElement z : e.getValue().getAsJsonArray()) {
                    JsonArray a = z.getAsJsonArray();
                    list.add(new SampleBank.Zone(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()));
                }
                zones.put(e.getKey(), list);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new SampleBank(zones, (instrument, midi) -> read(resources, instrument, midi));
    }

    private static short[] read(ResourceManager resources, String instrument, int midi) {
        try (InputStream in = resources.open(SpaceCraft.id("sounds/composer/" + instrument + "/" + midi + ".ogg"));
             JOrbisAudioStream ogg = new JOrbisAudioStream(in)) {
            ShortBuffer pcm = ogg.readAll().asShortBuffer();
            short[] out = new short[pcm.remaining()];
            pcm.get(out);
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
