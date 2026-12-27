package dev.spacecraft.creature;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Escuta os passos de cada jogador no servidor: barulho (Espreitador) e ritmo na areia (Boca da Duna). */
public final class Steps {
    private static final Map<Player, Steps> ALL = new WeakHashMap<>();
    private static final Steps SILENT = new Steps();
    public static final float RHYTHM_MAX = 120;

    private Vec3 last, drift = Vec3.ZERO;
    private boolean wasGround = true;
    private float fast, slow;
    private int climb, air;
    /** Ticks que ainda dura o susto de um pulo que acabou de bater no chao. */
    public int stomp;
    /** Raio, em blocos, em que a vibracao e sentida agora. */
    public float noise;
    /** 0 a RHYTHM_MAX. Sobe com passo constante sobre areia, cai com pausa, mudanca de passo ou chao firme. */
    public float rhythm;

    static void tick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level() instanceof ServerLevel) ALL.computeIfAbsent(p, k -> new Steps()).update(p);
    }

    public static Steps of(Player p) { return ALL.getOrDefault(p, SILENT); }

    public static boolean prey(Player p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    /** Onde o jogador estara daqui a alguns ticks se mantiver o passo. */
    public Vec3 ahead(Player p, int ticks) { return p.position().add(drift.scale(ticks)); }

    private void update(Player p) {
        Entity walker = p.getRootVehicle();
        Vec3 now = walker.position();
        double d = last == null ? 0 : now.subtract(last).horizontalDistance();
        Vec3 step = last == null || d > 3 ? Vec3.ZERO : now.subtract(last).multiply(1, 0, 1);
        // subir e descer degrau quebra a velocidade, mas nao o ritmo de quem anda em frente
        climb = last != null && Math.abs(now.y - last.y) > 0.08 ? 14 : climb - 1;
        last = now;
        if (d > 3) d = 0;
        drift = drift.lerp(step, 0.3);
        // media curta segue o passo, media longa e o ritmo esperado
        fast += ((float) d - fast) * 0.35F;
        slow += ((float) d - slow) * 0.06F;
        boolean ground = walker.onGround(), quiet = p.isShiftKeyDown() && walker == p;

        float loud = 0;
        if (ground && !quiet && fast > 0.05F) loud = fast > 0.24F ? 20 : 7;
        if (ground != wasGround && !quiet) loud = Math.max(loud, 14);
        if (p.swinging) loud = Math.max(loud, 12);
        noise = Math.max(loud, noise * 0.9F - 0.05F);
        // batida de pe: so conta quem saiu mesmo do chao
        stomp = ground && !wasGround && air > 5 && !quiet ? 6 : Math.max(0, stomp - 1);
        air = ground ? 0 : air + 1;
        wasGround = ground;

        boolean sand = p.level().getBlockState(walker.getOnPos()).is(ModCreatures.MAW_SWIM);
        if (ground && !sand) rhythm -= 6;
        else if (climb > 0 && slow > 0.05F && !quiet) rhythm += 1;
        else if (fast < 0.05F || quiet) rhythm -= 2;
        else if (Math.abs(fast - slow) < slow * 0.22F) rhythm += fast > 0.24F ? 2 : 1;
        else if (ground) rhythm -= 1.5F;
        rhythm = Math.max(0, Math.min(RHYTHM_MAX, rhythm));
    }
}
