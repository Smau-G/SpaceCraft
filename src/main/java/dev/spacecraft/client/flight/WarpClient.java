package dev.spacecraft.client.flight;

import dev.spacecraft.ModSounds;
import dev.spacecraft.client.sky.SkyExtras;
import dev.spacecraft.client.sky.WarpTunnel;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Generated;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import dev.spacecraft.ship.Warp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** O salto visto da cabine. A troca de lugar acontece com o tunel fechado em volta da nave, entao nao aparece. */
public final class WarpClient {
    private static final double OPENING = 1.1, LEAVING = 2.2;
    private static int stage = -1;
    private static double time, tunnel;
    private static Vector3f from = new Vector3f(1), to = new Vector3f(1);

    private WarpClient() {}

    static void register() {
        Net.onWarp = WarpClient::message;
        SkyExtras.add((view, mat) -> { if (stage >= 0) WarpTunnel.paint(mat, axis(), mouth(), hole(), charge(), (float) tunnel, from, to); });
    }

    public static boolean busy() { return stage >= 0; }
    /** Nada do lugar de fora aparece. */
    public static boolean inside() { return stage == 1 && time > OPENING || stage == 2 && time < 0.2; }
    /** O piloto nao comanda: a dobra leva a nave. */
    static boolean holds() { return stage == 1 || stage == 2 && time < LEAVING * 0.6; }

    private static void message(Net.Warp m) {
        FlightClient f = FlightClient.get();
        if (f == null) { stage = -1; return; }
        switch (m.stage()) {
            case 0 -> {
                from = color(Universe.systemAt(f.pos.x, f.pos.z).star().palette);
                StarSystem s = Universe.system(m.system());
                var g = s == null ? Generated.find(m.system()) : null;
                if (s != null) WarpTunnel.prepare(s);
                to = s != null ? color(s.star().palette) : g != null ? rgb(g.star().type().color()) : from;
                sound("ship.warp_charge");
            }
            case 1 -> { if (Universe.system(m.system()) != null) WarpTunnel.prepare(Universe.system(m.system())); sound("ship.warp_jump"); sound("ship.warp_tunnel"); f.shake = 3; }
            case 2 -> { arrive(f, m); sound("ship.warp_jump"); f.shake = 2.5; }
            default -> { stage = -1; return; }
        }
        stage = m.stage();
        time = 0;
    }

    private static void arrive(FlightClient f, Net.Warp m) {
        Vector3d p = new Vector3d(m.pos().x, m.pos().y, m.pos().z);
        Body b = Warp.host(Universe.systemAt(p.x, p.z));
        f.arrive(p, b == null ? new Vector3d(0, 0, -1) : new Vector3d(b.pos).sub(p).normalize());
    }

    static void frame(double dt) {
        if (stage < 0) return;
        time += dt;
        tunnel += dt * (stage == 0 ? 0.25 + time * 0.12 : 1);
        FlightClient f = FlightClient.get();
        if (stage == 0) f.shake = Math.max(f.shake, time / (Warp.CHARGE / 20.0) * 0.5);
        if (stage == 1) f.shake = Math.max(f.shake, 0.22);
        if (stage == 2 && time > LEAVING || stage == 0 && time > 12) stage = -1;
        if (stage < 0) tunnel = 0;
    }

    static void stop() { stage = -1; tunnel = 0; }

    /** Quanto a dobra abre o campo de visao, em graus. */
    static double fov() {
        return switch (stage) { case 0 -> -6 * ease(time / 4.5); case 1 -> -6 + 24 * ease(time / 0.8); case 2 -> 18 * (1 - ease(time / 1.4)); default -> 0; };
    }

    private static float charge() { return (float) switch (stage) { case 0 -> ease(time / 4.0); case 1 -> 1; default -> 0; }; }
    private static float mouth() { return (float) switch (stage) { case 0 -> 0.015 + 0.075 * ease(time / 4.5); case 1 -> 0.09 + 3.6 * Math.pow(Math.min(1, time / OPENING), 2.6); default -> 4; }; }
    private static float hole() { return stage != 2 || time < 0.35 ? 0 : (float) (4.2 * Math.pow((time - 0.35) / (LEAVING - 0.35), 2.4)); }

    private static Vector3f axis() { FlightClient f = FlightClient.get(); return f == null ? new Vector3f(0, 0, -1) : f.rot.transform(new Vector3d(0, 0, -1)).get(new Vector3f()); }

    private static double ease(double x) { x = Math.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    static Vector3f color(int[] palette) { return rgb(palette[palette.length / 2]); }
    private static Vector3f rgb(int c) { return new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F); }
    private static void sound(String id) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.of(id).get(), 1, 0.9F)); }
}
