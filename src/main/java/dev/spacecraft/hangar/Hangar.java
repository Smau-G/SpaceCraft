package dev.spacecraft.hangar;

import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.ship.ShipHooks;
import dev.spacecraft.ship.ShipSpec;
import java.util.Map;
import java.util.WeakHashMap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Naves: pecas, pintura, avarias, armas e voz. Chamar init no construtor do mod, depois de ModShips. */
public final class Hangar {
    /** O que so importa enquanto a nave esta carregada. */
    static final class State {
        long crashed = -100, shot = -100, missile = -1000, turret = -100, spoke = -1000, drilled = -100;
        final long[] fired = new long[Arm.values().length];
        float heat;
        long hot = -100, flares = -1000, dodged = -100, charging = -1;
        net.minecraft.world.phys.Vec3 aim;
        int target, salvo;
        double y = Double.NaN, climbed;
        int tank;
        ShipEntity.Phase phase;
        boolean manned;
    }
    private static final Map<ShipEntity, State> STATES = new WeakHashMap<>();
    static State state(ShipEntity s) { return STATES.computeIfAbsent(s, k -> new State()); }

    public static void init(IEventBus bus) {
        ShipSpec.stats = ShipStats::apply;
        ShipHooks.impact = ShipDamage::crash;
        ShipHooks.hurt = ShipDamage::hurt;
        ShipHooks.broken = ShipDamage::grounded;
        ShipHooks.airtight = ShipDamage::airtight;
        Fuel.custom = ShipStats::fuel;
        Fuel.YIELD.putIfAbsent(ShipStats.HYDROGEN, new Fuel.Yield(0.8, 2.6, ShipStats.HYDROGEN));
        PartItems.init(bus);
        // estudio de fotos e provas em tools/naves/estudio, so com -Pestudio
        if (System.getProperty("spacecraft.estudio") != null) try { Class.forName("dev.spacecraft.studio.Studio").getMethod("init", IEventBus.class).invoke(null, bus); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        bus.addListener(HangarNet::register);
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> { if (e.getEntity() instanceof ShipEntity s && !s.level().isClientSide && !s.isRemoved()) tick(s); });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> { Workshop.interact(e); Booster.interact(e); });
    }

    private static void tick(ShipEntity s) {
        State st = state(s);
        ShipEntity.Phase now = s.phase();
        boolean manned = s.isVehicle();
        if (manned && !st.manned && st.phase != null) Voice.say(s, ShipDamage.disabled(s) ? "dead" : s.hull() < s.maxHull() * 0.5F ? "hello_hurt" : "hello");
        if (st.phase != null && st.phase != now) {
            if (now == ShipEntity.Phase.IGNITION) Voice.say(s, "ignition");
            if (now == ShipEntity.Phase.PARKED && manned && st.crashed < s.level().getGameTime() - 40) Voice.say(s, "landed");
        }
        st.phase = now;
        st.manned = manned;
        if (s.tickCount % 20 == 0) ShipDamage.second(s);
        ShipArms.tick(s, st);
        Booster.tick(s, st);
    }
}
