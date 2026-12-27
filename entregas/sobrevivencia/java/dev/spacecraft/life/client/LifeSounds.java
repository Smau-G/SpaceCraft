package dev.spacecraft.life.client;

import dev.spacecraft.life.Sfx;
import dev.spacecraft.life.VitalsPayload;
import dev.spacecraft.life.machine.MachineBlock;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.suit.Suit;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Laco das maquinas ligadas e os sons de dentro do capacete. */
public final class LifeSounds {
    private static final int MAX = 12;
    private static final Map<BlockPos, Loop> LOOPS = new HashMap<>();
    private static JetLoop jet;
    private static int breathIn = 60, alarmIn, tempIn;
    private static float geiger;
    private static boolean helmet;

    private static String loop(MachineKind k) {
        return switch (k) {
            case COMBUSTION -> "machine.generator";
            case CRUSHER -> "machine.crusher";
            case ARC_FURNACE -> "machine.arc_furnace";
            case CIRCUITS -> "machine.fabricator";
            case REFINERY -> "machine.refinery";
            case ELECTROLYZER -> "machine.electrolyzer";
            case DISTRIBUTOR -> "machine.oxygen";
            case FUSION -> "machine.fusion";
            case SOLAR, BATTERY, TANK, PRESS -> null;
            default -> "machine.hum";
        };
    }

    /** Chamado pelo animateTick do bloco, que so roda perto do jogador. */
    public static void machine(BlockState s, BlockPos p, MachineKind k) {
        String id = loop(k);
        if (id == null || !s.getValue(MachineBlock.LIT) || LOOPS.containsKey(p) || LOOPS.size() >= MAX) return;
        Loop l = new Loop(id, p.immutable(), k);
        LOOPS.put(l.at, l);
        Minecraft.getInstance().getSoundManager().play(l);
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        final BlockPos at;
        final MachineKind kind;

        Loop(String id, BlockPos p, MachineKind k) {
            super(Sfx.of(id), SoundSource.BLOCKS, RandomSource.create());
            at = p; kind = k;
            x = p.getX() + 0.5; y = p.getY() + 0.5; z = p.getZ() + 0.5;
            looping = true;
            volume = 0.01f;
        }

        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            Minecraft mc = Minecraft.getInstance();
            boolean on = mc.level != null && mc.player != null && mc.player.distanceToSqr(x, y, z) < 400
                    && mc.level.getBlockState(at).getBlock() instanceof MachineBlock b && b.kind == kind && mc.level.getBlockState(at).getValue(MachineBlock.LIT);
            // Sem ar em volta, a maquina so se ouve pelo chao: baixo e grave.
            boolean air = LifeClient.vitals.pressure() > 0.05f;
            pitch = air ? 1 : 0.6f;
            volume += ((on ? air ? 0.45f : 0.12f : 0) - volume) * 0.15f;
            if (!on && volume < 0.01f) { stop(); LOOPS.remove(at); }
        }
    }

    private static final class JetLoop extends AbstractTickableSoundInstance {
        boolean on = true;
        JetLoop() {
            super(Sfx.of("suit.jet"), SoundSource.PLAYERS, RandomSource.create());
            looping = true; relative = true; attenuation = Attenuation.NONE; volume = 0.01f;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            volume += ((on ? 0.5f : 0) - volume) * 0.35f;
            if (!on && volume < 0.01f) { stop(); if (jet == this) jet = null; }
        }
    }

    static void jet(boolean on) {
        if (jet != null) jet.on = on;
        else if (on) Minecraft.getInstance().getSoundManager().play(jet = new JetLoop());
    }

    private static void inside(String id, float vol, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(Sfx.of(id).getLocation(), SoundSource.PLAYERS, vol, pitch,
                RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    static void tick(LocalPlayer p) {
        VitalsPayload v = LifeClient.vitals;
        boolean now = Suit.helmet(p);
        if (now != helmet) { helmet = now; inside(now ? "suit.helmet_on" : "suit.helmet_off", 0.6f, 1); }
        Suit s = Suit.of(p);
        if (s == null || p.isSpectator()) return;
        double air = s.oxygen() / (double) s.maxOxygen();
        if (!v.air() && --breathIn <= 0) {
            boolean heavy = air < 0.2 || p.isSprinting();
            inside(heavy ? "suit.breath_heavy" : "suit.breath", heavy ? 0.6f : 0.4f, 1);
            breathIn = heavy ? 105 : 120 + p.getRandom().nextInt(60);
        }
        if (!v.air() && air < 0.25 && --alarmIn <= 0) {
            inside(air <= 0 ? "alarm.no_oxygen" : "alarm.low_oxygen", 0.5f, 1);
            alarmIn = air < 0.1 ? 40 : 80;
        }
        if (Math.abs(v.heat()) > 50 && --tempIn <= 0) { inside("alarm.temperature", 0.5f, 1); tempIn = 60; }
        // Contador Geiger: estalos ao acaso, mais juntos quando a radiacao passa do traje.
        geiger = v.radiation() <= 0 ? 0 : 0.03f + v.danger() * 0.3f;
        if (p.getRandom().nextFloat() < geiger) inside("alarm.geiger", 0.35f, 0.9f + p.getRandom().nextFloat() * 0.2f);
    }

    static void reset() { LOOPS.clear(); jet = null; helmet = false; }
}
