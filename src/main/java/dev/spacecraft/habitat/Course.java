package dev.spacecraft.habitat;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.WorldDef;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Onde a nave esta e para onde aponta em cada instante. So contas, iguais no servidor e no cliente. */
public final class Course {
    /** Raio da orbita, em raios do corpo, quando a ficha do mundo nao traz orbit.parking_u. */
    private static final double ORBIT = 1.75;
    /** Uma volta em torno do corpo, em ticks. */
    public static final double LAP = 20 * 60 * 10;
    public static final double RATE = 2 * Math.PI / LAP;
    public static final int IGNITION_TICKS = 20 * 12, ASCENT_TICKS = 20 * 110, SWEEP_TICKS = 20 * 100;
    /** Volta que a nave da em torno do corpo enquanto sobe. */
    private static final double ASCENT_ARC = 1.1;
    /** Em orbita o nariz fica apontado para baixo, para o planeta encher as janelas da frente. */
    private static final double NOSE = Math.toRadians(-30);
    /** Trechos da viagem, em fracao do tempo: vira de costas para frear e desvira para entrar em orbita. */
    public static final double FLIP = 0.50, FLIP_LEN = 0.05, UNFLIP = 0.90, UNFLIP_LEN = 0.05;

    /**
     * @param pos      ponto da nave no espaco, em unidades espaciais
     * @param rot      leva os eixos da nave (os do mundo onde os blocos estao) para o espaco
     * @param body     corpo mais perto, para o ceu saber em que ar ela esta; null longe de tudo
     * @param altitude blocos acima do nivel base do corpo
     * @param main     empuxo dos motores principais, 0 a 1
     * @param lift     empuxo dos motores de pouso, 0 a 1
     * @param heat     fogo da reentrada, 0 a 1
     * @param dust     quanto a poeira tapa as janelas, 0 a 1
     */
    public record Fix(Vector3d pos, Quaterniond rot, Body body, double altitude, double main, double lift, double heat, double dust) {}

    private Course() {}

    public static double orbitAltitude(Body b) {
        double r = b.radius * ORBIT;
        if (b.def != null && b.def.json.has("orbit")) r = WorldDef.num(b.def.json.getAsJsonObject("orbit"), "parking_u", r);
        return (r - b.radius) * Frames.SCALE + b.baseY();
    }

    /** Tempo de viagem em ticks: 8 minutos ate a Lua, uns 20 ate Marte, 40 ate Plutao. */
    public static int tripTicks(Body a, Body b) {
        double d = Math.max(1400, a.pos.distance(b.pos));
        return (int) (20 * 60 * Math.min(40, 8 + 32 * Math.log(d / 1400) / Math.log(100_000 / 1400.0)));
    }

    /** Plano de quem esta parado em cima do ponto (dx, dz) do chao, em blocos a partir da origem do mundo. */
    public static Quaterniond site(Body b, double dx, double dz) {
        // Frames ja inclui a rotacao diaria; aqui ela sai, para o plano nao depender da hora
        double t = 0;
        return new Quaterniond().rotateY(-Frames.spin(b, t)).mul(Frames.toSpace(b, dx, b.baseY(), dz, t).rot());
    }

    /** Ponto do chao (dx, dz) embaixo de um plano. */
    public static Vector3d under(Body b, Quaterniond plane) {
        Vector3d u = plane.transform(new Vector3d(0, 1, 0));
        double r = b.surfaceRadius();
        return new Vector3d(Math.atan2(-u.z, u.x) * r, 0, -Math.asin(Math.clamp(u.y, -1, 1)) * r);
    }

    private static Quaterniond along(Quaterniond plane, Vector3d front, double phase) {
        return new Quaterniond(plane).rotateAxis(phase, new Vector3d(0, 1, 0).cross(front));
    }

    private static Vector3d place(Body b, Quaterniond fixed, double alt, double dayTime) {
        return new Quaterniond().rotateY(Frames.spin(b, dayTime)).mul(fixed).transform(new Vector3d(0, b.radius + (alt - b.baseY()) / Frames.SCALE, 0)).add(b.pos);
    }

    public static Fix at(Leg l, Vector3d front, double now, double dayTime) {
        double t = l.progress(now), age = now - l.start();
        Body a = Universe.SOL.body(l.from());
        return switch (l.kind()) {
            // acabou de pousar: a poeira ainda esta no ar
            case LANDED -> still(a, l, dayTime, 0, l.sweep() > 0 ? 1 - smooth(50, 160, age) : 0);
            case IGNITION -> still(a, l, dayTime, smooth(0.35, 0.95, t), smooth(0.5, 0.85, t));
            case ASCENT -> {
                double alt = climb(l.altA(), l.altB(), t);
                // so comeca a andar para a frente quando ja esta alta
                double arc = hermite(Math.clamp((t - 0.25) / 0.75, 0, 1), 0, l.phaseB(), 0, RATE * l.length() * 0.75);
                double pitch = Math.toRadians(24) * smooth(0.16, 0.45, t) * (1 - smooth(0.62, 0.8, t)) + NOSE * smooth(0.78, 1, t);
                double low = alt - l.altA();
                yield body(a, along(l.planeA(), front, arc), front, pitch, alt, dayTime, smooth(0.14, 0.4, t) * (1 - smooth(0.85, 1, t)), 1 - smooth(0.25, 0.5, t), 0,
                        1 - smooth(25, 90, low));
            }
            case ORBIT -> body(a, along(l.planeA(), front, l.phaseA() + age * RATE), front, NOSE, l.altA(), dayTime, 0, 0, 0, 0);
            case CRUISE -> cruise(l, front, now, dayTime);
            case DESCENT -> {
                double alt = climb(l.altB(), l.altA(), 1 - t);
                double left = hermite(Math.clamp(t / 0.72, 0, 1), l.phaseB(), 0, -RATE * l.length() * 0.72, 0);
                Quaterniond end = along(l.planeB(), front, -left), begin = along(l.planeA(), front, l.phaseA() + age * RATE);
                Quaterniond q = begin.slerp(near(end, begin), smooth(0, 0.4, t));
                double low = alt - l.altB(), hot = a.pressure() <= 0 ? 0 : Math.min(1, a.pressure() * 3) * smooth(150, 420, low) * (1 - smooth(900, 1300, low));
                double pitch = NOSE * (1 - smooth(0.05, 0.25, t)) + Math.toRadians(16) * smooth(0.3, 0.5, t) * (1 - smooth(0.6, 0.85, t));
                yield body(a, q, front, pitch, alt, dayTime, 0, smooth(0.55, 0.75, t) * (1 - 0.35 * smooth(0.95, 1, t)), hot, 1 - smooth(15, 70, low));
            }
        };
    }

    private static Quaterniond near(Quaterniond q, Quaterniond ref) { return q.dot(ref) < 0 ? new Quaterniond(-q.x, -q.y, -q.z, -q.w) : q; }

    private static Fix still(Body b, Leg l, double dayTime, double lift, double dust) { return body(b, l.planeA(), new Vector3d(0, 0, -1), 0, l.altA(), dayTime, 0, lift, 0, dust); }

    private static Fix body(Body b, Quaterniond fixed, Vector3d front, double pitch, double alt, double dayTime, double main, double lift, double heat, double dust) {
        Quaterniond rot = new Quaterniond().rotateY(Frames.spin(b, dayTime)).mul(fixed);
        rot.rotateAxis(pitch, new Vector3d(front).cross(0, 1, 0));
        return new Fix(place(b, fixed, alt, dayTime), rot, b, alt - b.baseY(), main, lift, heat, dust);
    }

    // ---------------------------------------------------------------- viagem

    /** Os dois pontos de orbita continuam andando durante a viagem; ir de um ao outro ja sai e chega com a velocidade certa. */
    private static Vector3d path(Leg l, Vector3d front, double now, double dayTime) {
        Body a = Universe.SOL.body(l.from()), b = Universe.SOL.body(l.to());
        double age = now - l.start(), w = travelled(l.progress(now));
        Vector3d s = place(a, along(l.planeA(), front, l.phaseA() + age * RATE + l.sweep() * smooth(0, SWEEP_TICKS, age)), l.altA(), dayTime);
        Vector3d e = place(b, along(l.planeB(), front, l.phaseB() - (l.length() - age) * RATE), l.altB(), dayTime);
        return s.lerp(e, w);
    }

    /** Fracao do caminho: espera a volta de saida, acelera ate o meio e freia ate o fim. */
    public static double travelled(double t) {
        double x = Math.clamp((t - 0.03) / 0.94, 0, 1);
        return x * x * x * (x * (6 * x - 15) + 10);
    }

    private static Fix cruise(Leg l, Vector3d front, double now, double dayTime) {
        Body a = Universe.SOL.body(l.from()), b = Universe.SOL.body(l.to());
        double t = l.progress(now), h = 2;
        Vector3d p = path(l, front, now, dayTime);
        Vector3d f = path(l, front, now + h, dayTime + h).sub(path(l, front, now - h, dayTime - h)).normalize();
        double da = p.distance(a.pos) / a.radius, db = p.distance(b.pos) / b.radius;
        Vector3d up = new Vector3d(p).sub(a.pos).normalize().mul(1 - smooth(1.9, 6, da)).add(new Vector3d(p).sub(b.pos).normalize().mul(1 - smooth(1.9, 6, db)));
        up.add(0, smooth(1.9, 6, Math.min(da, db)), 0);
        Quaterniond rot = facing(front, f, up);
        double turned = Math.PI * (smooth(FLIP - FLIP_LEN / 2, FLIP + FLIP_LEN / 2, t) + smooth(UNFLIP, UNFLIP + UNFLIP_LEN, t));
        rot.rotateY(turned);
        rot.rotateAxis(NOSE * (1 - smooth(0, 0.03, t) + smooth(UNFLIP + UNFLIP_LEN, 1, t)), new Vector3d(front).cross(0, 1, 0));
        double main = smooth(0.03, 0.07, t) * (1 - smooth(FLIP - FLIP_LEN, FLIP - FLIP_LEN / 2, t)) + smooth(FLIP + FLIP_LEN / 2, FLIP + FLIP_LEN, t) * (1 - smooth(UNFLIP - 0.03, UNFLIP, t));
        Body close = Math.min(da, db) > 4 ? null : da < db ? a : b;
        return new Fix(p, rot, close, close == null ? Double.POSITIVE_INFINITY : (p.distance(close.pos) - close.radius) * Frames.SCALE, main, 0, 0, 0);
    }

    /** Giro que leva a frente da nave para f e o teto para perto de up. */
    private static Quaterniond facing(Vector3d front, Vector3d f, Vector3d up) {
        Vector3d side = new Vector3d(f).cross(up).normalize(), top = new Vector3d(side).cross(f);
        Vector3d s0 = new Vector3d(front).cross(0, 1, 0);
        Matrix3d to = new Matrix3d(side, top, f), from = new Matrix3d(s0, new Vector3d(0, 1, 0), front);
        return to.mul(from.transpose()).getNormalizedRotation(new Quaterniond());
    }

    /** Monta a viagem procurando a volta de saida e o lado de chegada que nao raspam em corpo nenhum. */
    public static Leg plan(Body a, Body b, Quaterniond planeA, double phaseA, Quaterniond planeB, Vector3d front, long now, double dayTime, int length) {
        Leg best = null;
        double score = -1e9;
        for (int i = 0; i < 24; i++) for (int j = 0; j < 24; j++) {
            Leg l = new Leg(Leg.Kind.CRUISE, now, length, a.id, b.id, planeA, phaseA, planeB, j * Math.PI / 12, orbitAltitude(a), orbitAltitude(b), i * Math.PI / 12);
            double clear = 1e9;
            Vector3d last = null;
            double turn = 0;
            Vector3d dir = null;
            for (int k = 0; k <= 48; k++) {
                double at = now + length * (double) k / 48;
                Vector3d p = path(l, front, at, dayTime + at - now);
                for (Body o : Universe.SOL.bodies) if (o.kind != Body.Kind.BELT) clear = Math.min(clear, p.distance(o.pos) / o.radius);
                if (last != null) {
                    Vector3d d = new Vector3d(p).sub(last);
                    if (dir != null && d.length() > 1e-6) turn = Math.max(turn, dir.angle(d));
                    dir = d;
                }
                last = p;
            }
            // longe dos corpos primeiro; depois a curva mais suave e a volta de saida mais curta
            double v = Math.min(clear, 1.6) * 10 - turn * 0.8 - i * 0.03;
            if (v > score) { score = v; best = l; }
        }
        return best;
    }

    // ---------------------------------------------------------------- curvas

    /** Altura em escala de logaritmo: devagar perto do chao, depressa no alto. */
    private static double climb(double low, double high, double t) {
        // sai do chao devagar, ganha altura logo e chega em cima sem tranco
        double k = 50, u = t * t / (t + 0.08) * 1.08, s = 1 - (1 - u) * (1 - u);
        return low + k * (Math.exp(Math.log((high - low) / k + 1) * s) - 1);
    }

    static double hermite(double t, double a, double b, double da, double db) {
        double t2 = t * t, t3 = t2 * t;
        return a * (2 * t3 - 3 * t2 + 1) + da * (t3 - 2 * t2 + t) + b * (3 * t2 - 2 * t3) + db * (t3 - t2);
    }

    public static double smooth(double a, double b, double x) {
        double t = Math.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Fim da subida: a fase em que a orbita comeca. */
    public static double ascentArc() { return ASCENT_ARC; }

    /** Duracao da descida para quem ainda tem left radianos ate o pouso. */
    public static int descentTicks(double left) { return (int) (20 * (100 + 55 * left / Math.PI)); }
}
