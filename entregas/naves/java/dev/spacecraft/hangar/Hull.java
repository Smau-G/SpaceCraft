package dev.spacecraft.hangar;

import dev.spacecraft.ship.ShipEntity;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Forma da nave para os tiros: um corpo comprido e uma laje de asas, girados junto com ela. A caixa do jogo nao gira e deixa as asas de fora. */
public final class Hull {
    private Hull() {}

    static double num(ShipEntity s, String k, double or) { var j = s.spec().json(); return j.has(k) ? j.get(k).getAsDouble() : or; }
    public static double length(ShipEntity s) { return num(s, "length", s.spec().width()); }
    public static double span(ShipEntity s) { return num(s, "span", s.spec().width()); }

    /** Do mundo para os eixos da nave, a partir do pivo. */
    public static Vec3 local(ShipEntity s, Vec3 p) { return new Vec3(new Quaternionf(s.rot()).conjugate().transform(p.subtract(s.getX(), s.getY() + s.spec().pivot(), s.getZ()).toVector3f())); }
    public static Vec3 world(ShipEntity s, Vec3 v) {
        Vector3f q = s.rot().transform(v.toVector3f());
        return new Vec3(s.getX() + q.x, s.getY() + s.spec().pivot() + q.y, s.getZ() + q.z);
    }
    public static Vec3 forward(ShipEntity s) { return new Vec3(s.rot().transform(new Vector3f(0, 0, -1))); }

    /** Onde uma reta fura a nave, no mundo. */
    public static Optional<Vec3> clip(ShipEntity s, Vec3 from, Vec3 to, double grow) {
        double w = s.spec().width() / 2, l = length(s) / 2, h = s.spec().height(), b = span(s) / 2, low = -s.spec().pivot() * 0.7;
        Vec3 a = local(s, from), c = local(s, to);
        AABB body = new AABB(-w * 0.8, low, -l, w * 0.8, h - s.spec().pivot(), l).inflate(grow), wings = new AABB(-b, -h * 0.2, -l * 0.35, b, h * 0.25, l * 0.6).inflate(grow);
        Vec3 best = null;
        for (AABB x : new AABB[] {body, wings}) {
            Vec3 p = x.contains(a) ? a : x.clip(a, c).orElse(null);
            // a asa e fina: ricochetar na borda da caixa conta como pele da asa
            if (p != null && (best == null || p.distanceToSqr(a) < best.distanceToSqr(a))) best = p;
        }
        return best == null || s.isRemoved() || c.distanceToSqr(a) < 1e-9 ? Optional.empty() : Optional.of(world(s, best));
    }

    static Optional<Vec3> clip(Entity e, Vec3 from, Vec3 to, double grow) {
        if (e instanceof ShipEntity s) return clip(s, from, to, grow);
        AABB b = e.getBoundingBox().inflate(grow);
        return b.contains(from) ? Optional.of(from) : b.clip(from, to);
    }
}
