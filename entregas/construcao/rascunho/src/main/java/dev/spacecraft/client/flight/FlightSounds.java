package dev.spacecraft.client.flight;

import dev.spacecraft.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Tudo que o piloto ouve. Presos ao jogador e nao ao nivel, para nao cortar na travessia. */
final class FlightSounds {
    private static final class Loop extends AbstractTickableSoundInstance {
        private final ToDoubleFunction<FlightClient> level;
        private final double base, range;

        Loop(String id, double base, double range, ToDoubleFunction<FlightClient> level) {
            super(ModSounds.of(id).get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.level = level; this.base = base; this.range = range;
            looping = true;
            volume = 0.0001F;
            relative = true;
            attenuation = Attenuation.NONE;
        }
        void end() { stop(); }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            FlightClient f = FlightClient.get();
            if (f == null) { stop(); return; }
            double v = Math.clamp(level.applyAsDouble(f), 0, 1);
            volume += (float) (v - volume) * (v > volume ? 0.35F : 0.2F);
            pitch += (float) (base + range * v - pitch) * 0.15F;
        }
    }

    private final Minecraft mc = Minecraft.getInstance();
    private final List<Loop> loops = new ArrayList<>();
    private double gear, creak = 4, breath = 2, air = 1;
    private boolean gearUp, silent;

    private static double air(FlightClient f) { return f.air(); }
    private static double motor(FlightClient f) { return Math.min(1, f.main); }
    /** 1 dentro da cabine, 0 vendo a nave de fora. */
    private static double in(FlightClient f) { return f.cockpit() ? 1 : 0; }

    void tick(FlightClient f) {
        if (loops.isEmpty() || loops.getFirst().isStopped()) {
            loops.clear();
            String own = f.spec.sound();
            loops.add(new Loop("ship.cabin", 1, 0, g -> 0.35 + 0.3 * in(g)));
            loops.add(new Loop(own + ".engine", 0.82, 0.3, g -> motor(g) * (1 - in(g)) * Math.sqrt(air(g)) * 0.85));
            loops.add(new Loop(own + ".engine_cabin", 0.85, 0.3, g -> motor(g) * in(g) * Math.sqrt(air(g)) * 0.9));
            // de fora, no vacuo, nao ha som no ar: fica so o que vem pelo casco, mais baixo
            loops.add(new Loop(own + ".engine_vacuum", 0.85, 0.3, g -> motor(g) * Math.sqrt(1 - air(g)) * (0.45 + 0.4 * in(g))));
            loops.add(new Loop(own + ".vtol", 0.85, 0.25, g -> g.vertical * (0.25 + 0.75 * air(g)) * (0.8 - 0.25 * in(g))));
            loops.add(new Loop("ship.wind", 0.9, 0.25, g -> Math.min(1, g.vel.length() / 110) * air(g) * (g.space() ? 0 : 0.8)));
            loops.add(new Loop("ship.reentry", 1, 0, g -> g.heat));
            loops.add(new Loop("ship.rattle", 0.95, 0.15, g -> Math.min(1, g.shake * 0.7) * (0.3 + 0.6 * in(g))));
            loops.forEach(mc.getSoundManager()::play);
        }
        double was = air;
        air = air(f);
        boolean moving = Math.abs(f.gear - gear) > 1e-4, up = f.gear < gear;
        if (moving && (up != gearUp || gear == 1 || gear == 0)) play(f.spec.sound() + (up ? ".gear_up" : ".gear_down"), 0.3 + 0.4 * air);
        gearUp = up;
        gear = f.gear;
        // o silencio logo depois que o ar acaba e a cena: nada toca por uns segundos alem da cabine
        if (was > 0.04 && air <= 0.04 && f.vel.y > 0) breath = 3;
        if ((creak -= 0.05) < 0) {
            creak = 3 + Math.random() * 3;
            if (air > 0.1 && f.vel.length() > 80 || f.heat > 0.3) play("ship.hull_creak", 0.7);
        }
        if (air < 0.04 && (breath -= 0.05) < 0) { breath = 6 + Math.random() * 3; play("suit.breath", f.cockpit() ? 0.6 : 0.35); }
    }

    void play(String id, double volume) { mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.of(id).get(), 1, (float) volume)); }
    void end() { loops.forEach(Loop::end); }
}
