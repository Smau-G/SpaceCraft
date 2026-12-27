package dev.spacecraft.music;

import java.util.List;

/** Uma sinfonia pronta para tocar. Notas em ordem de inicio, tempos em segundos. */
public record Score(List<Note> notes, float seconds, float reverbSeconds, String summary) {
    /**
     * @param gain    volume linear
     * @param pan     -1 esquerda, 1 direita
     * @param reverse toca a amostra de tras para a frente, terminando em start + length
     */
    public record Note(String instrument, float pitch, float start, float length, float gain, float pan,
                       float attack, float release, float send, boolean reverse) {}
}
