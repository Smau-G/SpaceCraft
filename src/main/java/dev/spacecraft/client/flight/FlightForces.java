package dev.spacecraft.client.flight;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.joml.Vector3d;

/** Forcas de fora sobre a nave pilotada, so no espaco: puxao de buraco negro, mare, vento de estrela. */
public final class FlightForces {
    public interface Force {
        /** Soma em out a aceleracao, em u/s². pos e vel sao so para leitura. */
        void add(Vector3d pos, Vector3d vel, double dt, Vector3d out);
    }

    private static final List<Force> ALL = new CopyOnWriteArrayList<>();

    private FlightForces() {}

    public static void add(Force f) { ALL.add(f); }

    static void apply(Vector3d pos, Vector3d vel, double dt) {
        if (ALL.isEmpty()) return;
        Vector3d a = new Vector3d();
        for (Force f : ALL) f.add(pos, vel, dt, a);
        vel.fma(dt, a);
    }
}
