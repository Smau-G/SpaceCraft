package dev.spacecraft.alien;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Tarv;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

/** O ouvido dos Tarv: todo som do jogo chega aqui. Agachar nao faz som; jogar algo longe serve de isca. */
public final class Hearing {
    /** Tarv vivos no servidor. Sem nenhum, nada e calculado. */
    public static final Set<Tarv> EARS = Collections.newSetFromMap(new WeakHashMap<>());

    private Hearing() {}

    @SubscribeEvent
    static void event(VanillaGameEvent e) {
        if (EARS.isEmpty() || e.getLevel().isClientSide()) return;
        Entity who = e.getCause();
        if (who instanceof Alien || who != null && who.isSteppingCarefully() && quietable(e.getVanillaEvent())) return;
        if (who instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        double reach = reach(e.getVanillaEvent(), who);
        if (reach > 0) sound(e.getLevel(), e.getEventPosition(), reach, who);
    }

    /** Conta um barulho a quem estiver ao alcance. */
    public static void sound(net.minecraft.world.level.Level level, Vec3 at, double reach, Entity who) {
        for (Tarv t : EARS.toArray(new Tarv[0]))
            if (t.level() == level && t.isAlive() && t.position().closerThan(at, reach * t.keenness())) t.hear(at, who);
    }

    private static boolean quietable(Holder<GameEvent> g) { return g.is(GameEvent.STEP) || g.is(GameEvent.HIT_GROUND) || g.is(GameEvent.SWIM); }

    private static double reach(Holder<GameEvent> g, Entity who) {
        if (g.is(GameEvent.STEP) || g.is(GameEvent.SWIM)) return who != null && who.isSprinting() ? 22 : who instanceof Player ? 12 : 0;
        if (g.is(GameEvent.HIT_GROUND)) return who instanceof Player ? 16 : 0;
        if (g.is(GameEvent.EXPLODE)) return 72;
        if (g.is(GameEvent.PROJECTILE_LAND) || g.is(GameEvent.NOTE_BLOCK_PLAY)) return 26;
        if (g.is(GameEvent.BLOCK_DESTROY) || g.is(GameEvent.BLOCK_PLACE) || g.is(GameEvent.PROJECTILE_SHOOT)) return 20;
        if (g.is(GameEvent.BLOCK_OPEN) || g.is(GameEvent.CONTAINER_OPEN) || g.is(GameEvent.BLOCK_ACTIVATE) || g.is(GameEvent.EAT)) return 12;
        return 0;
    }
}
