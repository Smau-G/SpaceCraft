package dev.spacecraft.life;

import dev.spacecraft.SpaceCraft;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.sounds.SoundEvent;

/** Sons da frente de som, pelo id do GUIA.md dela. Se outra parte do mod registrou o evento, usa o registrado. */
public final class Sfx {
    private static final Map<String, SoundEvent> ALL = new ConcurrentHashMap<>();

    public static SoundEvent of(String id) { return ALL.computeIfAbsent(id, k -> SoundEvent.createVariableRangeEvent(SpaceCraft.id(k))); }
}
