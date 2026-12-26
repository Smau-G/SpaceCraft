package dev.spacecraft.client.flight;

import dev.spacecraft.ship.ModShips;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Motor em laco, preso ao piloto e nao ao nivel, para nao cortar na travessia. No vacuo chega abafado, pelo casco. */
final class EngineSound extends AbstractTickableSoundInstance {
    EngineSound() {
        super(ModShips.ENGINE.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        looping = true;
        delay = 0;
        volume = 0.001F;
        relative = true;
        attenuation = Attenuation.NONE;
    }

    void end() { stop(); }
    @Override public boolean canStartSilent() { return true; }

    @Override public void tick() {
        FlightClient f = FlightClient.get();
        if (f == null) { stop(); return; }
        float power = (float) Math.max(f.main, f.vertical * 0.8), air = f.pose().air;
        float v = Math.min(1, power * (0.35F + 0.55F * air) + (float) f.heat * 0.5F), p = 0.6F + power * 0.5F - (1 - air) * 0.15F;
        volume += (v - volume) * 0.2F;
        pitch += (p - pitch) * 0.15F;
    }
}
