package dev.spacecraft.core;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

public final class StarSystem {
    public final int index;
    public final String id;
    public final Vector3d center;
    public final List<Body> bodies = new ArrayList<>();

    StarSystem(int index, String id, Vector3d center) {
        this.index = index; this.id = id; this.center = center;
    }

    public Body star() { return bodies.get(0); }

    public Body body(String id) {
        for (Body b : bodies) if (b.id.equals(id)) return b;
        return null;
    }
}
