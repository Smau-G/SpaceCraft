package dev.spacecraft.peril;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Vector3d;

/**
 * Quem aparece, onde e quantas vezes. Taxas por hora de voo, da secao 8 de 01-NAVEGACAO-E-PERDIDO.md.
 * Um encontro por vez, com 15 minutos de sossego depois de cada um e 10 minutos ao chegar no espaco pela primeira vez.
 */
public final class Encounters {
    /** pirates, wrecks, monsters: por hora. */
    record Zone(double pirates, double wrecks, double monsters) {}
    private static final Zone QUIET = new Zone(0, 0, 0);
    private static final int REST = 15 * 60 * 20, FIRST_REST = 10 * 60 * 20, STEP = 100;
    private static final Map<Player, Long> QUIET_UNTIL = new WeakHashMap<>();

    private Encounters() {}

    static List<String> names() { return List.of("piratas", "capitao", "rasga_casco", "apaga_estrelas", "nave_perdida"); }

    static Zone zone(double x, double y, double z) {
        Vector3d at = new Vector3d(x, y, z);
        Body star = Universe.systemAt(x, z).star();
        double sun = star.pos.distance(at);
        Body near = Universe.nearest(at);
        // colado num mundo, subindo ou descendo: ninguem incomoda
        if (near != null && near.pos.distance(at) - near.radius < 180) return QUIET;
        if (!star.system.id.equals("sol")) return new Zone(0.5, 1, 0.4);
        for (Body b : star.system.bodies) {
            double d = b.pos.distance(at);
            if (b.isEarth() && d < 3000) return QUIET;
            if (b.id.equals("saturn") && d > 8000 && d < 10000) return new Zone(0.5, 2, 0.3);
            if ((b.id.equals("jupiter") || b.id.equals("saturn")) && d < 9000) return new Zone(0.7, 1, 0.2);
        }
        if (sun < 2500) return QUIET;
        if (sun < 15000) return new Zone(0.3, 0.5, 0);
        if (sun < 17000) return new Zone(0.6, 0.8, 0.1);
        if (sun < 23000) return new Zone(1.5, 1.5, 0.2);
        if (sun < 85000) return new Zone(0.2, 0.5, 0.2);
        if (sun < 165000) return new Zone(0.2, 0.7, 0.5);
        return new Zone(0.1, 1, 1);
    }

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != ModWorld.COSMOS) return;
        Wrecks.tick(l);
        if (l.getGameTime() % STEP != 0 || !l.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || Peril.TESTING) return;
        long now = l.getGameTime();
        for (ServerPlayer p : l.players()) {
            if (!Universe.isSpace(p.getZ()) || !p.isAlive() || p.isCreative() || p.isSpectator()) continue;
            if (now < QUIET_UNTIL.computeIfAbsent(p, q -> now + FIRST_REST)) continue;
            Zone z = zone(p.getX(), p.getY(), p.getZ());
            double hour = 72000.0 / STEP, r = l.random.nextDouble() * hour;
            boolean calm = l.getDifficulty() == Difficulty.PEACEFUL;
            String what = r < z.wrecks ? "nave_perdida" : calm ? null
                    : r < z.wrecks + z.pirates ? l.random.nextInt(6) == 0 ? "capitao" : "piratas"
                    : r < z.wrecks + z.pirates + z.monsters ? l.random.nextInt(4) == 0 ? "apaga_estrelas" : "rasga_casco" : null;
            // so a nave perdida serve para quem esta fora da nave
            if (what == null || !what.equals("nave_perdida") && !(p.getVehicle() instanceof ShipEntity)) continue;
            if (start(p, what)) for (ServerPlayer q : l.players()) if (q.distanceToSqr(p) < 400 * 400) QUIET_UNTIL.put(q, now + REST);
        }
    }

    /** Comeca um encontro na frente do jogador. */
    static boolean start(ServerPlayer p, String what) {
        ServerLevel l = p.serverLevel();
        if (l.dimension() != ModWorld.COSMOS || !Universe.isSpace(p.getZ())) return false;
        RandomSource r = l.random;
        return switch (what) {
            case "nave_perdida" -> Wrecks.launch(l, p);
            case "piratas" -> { int n = 1 + r.nextInt(2); for (int i = 0; i < n; i++) spawn(l, p, Peril.RAIDER_SKIFF.get(), 110); yield true; }
            case "capitao" -> {
                if (spawn(l, p, Peril.RAIDER_SKIFF.get(), 120) instanceof RaiderSkiff s) s.setCaptain();
                yield spawn(l, p, Peril.RAIDER_SKIFF.get(), 120) != null;
            }
            case "rasga_casco" -> { for (int i = 0, n = 1 + r.nextInt(3) / 2; i < n; i++) spawn(l, p, Peril.HULL_RIPPER.get(), 90); yield true; }
            case "apaga_estrelas" -> spawn(l, p, Peril.STAR_EATER.get(), 120) != null;
            default -> false;
        };
    }

    /** De lado ou atras, dentro da parte do mundo que esta carregada. */
    private static Mob spawn(ServerLevel l, Player p, EntityType<? extends Mob> t, double far) {
        RandomSource r = l.random;
        far = Math.min(far, l.getServer().getPlayerList().getSimulationDistance() * 16 - 20);
        double a = r.nextDouble() * Math.PI * 2;
        Vec3 at = p.position().add(Math.cos(a) * far, (r.nextDouble() - 0.5) * 30, Math.sin(a) * far);
        Mob m = t.create(l);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, r.nextFloat() * 360, 0);
        if (p.getVehicle() != null) m.setDeltaMovement(p.getVehicle().getDeltaMovement());
        return l.addFreshEntity(m) ? m : null;
    }

    /** O naufrago era isca: gente armada aparece em volta. */
    static void ambush(ServerLevel l, Vec3 at) {
        RandomSource r = l.random;
        int n = 0;
        for (int i = 0; i < 40 && n < 3; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 12 + r.nextInt(10);
            Vec3 q = at.add(Math.cos(a) * d, (r.nextDouble() - 0.5) * 8, Math.sin(a) * d);
            Raider m = Peril.RAIDER.get().create(l);
            if (m == null) return;
            m.moveTo(q.x, q.y, q.z, r.nextFloat() * 360, 0);
            if (!l.noCollision(m)) { m.discard(); continue; }
            l.addFreshEntity(m);
            n++;
        }
    }
}
