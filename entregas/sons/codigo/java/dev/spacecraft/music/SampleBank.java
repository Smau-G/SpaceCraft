package dev.spacecraft.music;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Amostras de instrumentos reais. Cada uma so e lida quando a musica precisa dela. */
public final class SampleBank {
    /** loopStart menor que 0 = som que apaga sozinho (piano, harpa). */
    public record Zone(int midi, int loopStart, int loopEnd) {}
    public record Sample(short[] pcm, int midi, int loopStart, int loopEnd) {}
    public interface Loader { short[] load(String instrument, int midi); }

    private final Map<String, List<Zone>> zones;
    private final Loader loader;
    private final Map<String, Sample> loaded = new ConcurrentHashMap<>();

    public SampleBank(Map<String, List<Zone>> zones, Loader loader) {
        this.zones = zones;
        this.loader = loader;
    }

    public Sample nearest(String instrument, float pitch) {
        List<Zone> list = zones.get(instrument);
        if (list == null) throw new IllegalArgumentException("Instrumento sem amostra: " + instrument);
        Zone best = list.get(0);
        for (Zone z : list) if (Math.abs(z.midi - pitch) < Math.abs(best.midi - pitch)) best = z;
        Zone zone = best;
        return loaded.computeIfAbsent(instrument + zone.midi,
                k -> new Sample(loader.load(instrument, zone.midi), zone.midi, zone.loopStart, zone.loopEnd));
    }
}
