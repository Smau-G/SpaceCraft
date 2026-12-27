package dev.spacecraft.music.client;

import dev.spacecraft.music.Music;
import dev.spacecraft.music.UnchartedSong;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class ComposedSound extends AbstractTickableSoundInstance {
    enum Mode { JUKEBOX, CALLING, BACKGROUND }

    private final UnchartedSong song;
    private final Mode mode;
    @Nullable private final BlockPos pos;
    private int age;
    private boolean leaving;

    ComposedSound(UnchartedSong song, @Nullable BlockPos pos, Mode mode) {
        super(Music.UNCHARTED_SOUND.get(), mode == Mode.BACKGROUND ? SoundSource.MUSIC : SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.song = song;
        this.mode = mode;
        this.pos = pos;
        // Volume 4 = alcance de 64 blocos, igual ao dos discos do jogo.
        this.volume = mode == Mode.BACKGROUND ? 1 : 4;
        if (pos == null) {
            this.relative = true;
            this.attenuation = Attenuation.NONE;
        } else {
            this.x = pos.getX() + .5;
            this.y = pos.getY() + .5;
            this.z = pos.getZ() + .5;
        }
    }

    public void stopCalling() { leaving = true; }

    @Override
    public void tick() {
        age++;
        Minecraft game = Minecraft.getInstance();
        if (mode == Mode.JUKEBOX) {
            if (age == 1) game.gui.setNowPlaying(Component.translatable("jukebox_song.spacecraft.uncharted.of", song.name()));
            // O jogo guarda o som original, nao este: por isso quem manda parar e o proprio bloco.
            if (age > 20 && game.level != null && game.level.isLoaded(pos)) {
                BlockState state = game.level.getBlockState(pos);
                if (!state.hasProperty(JukeboxBlock.HAS_RECORD) || !state.getValue(JukeboxBlock.HAS_RECORD)) stop();
            }
        } else if (leaving) {
            volume -= .05f * (mode == Mode.BACKGROUND ? 1 : 4);
            if (volume <= 0) stop();
        }
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        return ClientMusic.open(song.traits(), pos != null);
    }
}
