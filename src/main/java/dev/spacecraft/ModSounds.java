package dev.spacecraft;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registra todos os eventos de sounds.json: som novo no arquivo ja vale sem mexer aqui. */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> REG = DeferredRegister.create(Registries.SOUND_EVENT, SpaceCraft.ID);
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ALL = new HashMap<>();

    static {
        try (var in = new InputStreamReader(ModSounds.class.getResourceAsStream("/assets/spacecraft/sounds.json"), StandardCharsets.UTF_8)) {
            for (String id : JsonParser.parseReader(in).getAsJsonObject().keySet())
                ALL.put(id, REG.register(id, () -> SoundEvent.createVariableRangeEvent(SpaceCraft.id(id))));
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void init(IEventBus bus) { REG.register(bus); }

    public static DeferredHolder<SoundEvent, SoundEvent> of(String id) {
        var s = ALL.get(id);
        if (s == null) throw new IllegalArgumentException("som sem registro: " + id);
        return s;
    }

    /** Conjunto de passos de um material: block.&lt;nome&gt;.break, step, place, hit, fall. */
    public static DeferredSoundType block(String name) {
        String b = "block." + name + ".";
        return new DeferredSoundType(1, 1, of(b + "break"), of(b + "step"), of(b + "place"), of(b + "hit"), of(b + "fall"));
    }
}
