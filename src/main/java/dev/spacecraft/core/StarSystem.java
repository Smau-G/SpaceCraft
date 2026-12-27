package dev.spacecraft.core;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

public final class StarSystem {
    public final int index;
    public final String id;
    public final Vector3d center;
    public final List<Body> bodies = new ArrayList<>();
    /** So nos sorteados: nome proprio, lugar na galaxia e tudo que o gerador disse. Nos outros o nome vem do idioma. */
    public String name, nameEn;
    public double[] positionLy = {0, 0, 0};
    public dev.spacecraft.universe.Model.StarSystem model;

    StarSystem(int index, String id, Vector3d center) {
        this.index = index; this.id = id; this.center = center;
    }

    public Body star() { return bodies.get(0); }

    public Body body(String id) {
        for (Body b : bodies) if (b.id.equals(id)) return b;
        return null;
    }
}
