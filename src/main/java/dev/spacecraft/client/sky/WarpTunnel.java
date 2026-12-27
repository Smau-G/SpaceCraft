package dev.spacecraft.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** As paredes da dobra, por cima do ceu e por tras da nave. */
public final class WarpTunnel {
    private WarpTunnel() {}

    /** Comeca a pintar o mundo da chegada enquanto o tunel esconde tudo. */
    public static void prepare(dev.spacecraft.core.StarSystem s) {
        var host = dev.spacecraft.ship.Warp.host(s);
        for (var b : s.bodies) if (b != host && b.kind == dev.spacecraft.core.Body.Kind.STAR) BodyMaps.of(b);
        BodyMaps.of(host);
        BodyMaps.clouds(host);
    }

    public static void paint(Matrix4f mat, Vector3f axis, float mouth, float hole, float charge, float time, Vector3f from, Vector3f to) {
        var s = SkyShaders.tunnel;
        if (s == null) return;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        s.safeGetUniform("Axis").set(axis.x, axis.y, axis.z);
        s.safeGetUniform("Open").set(mouth, hole, charge, time);
        s.safeGetUniform("From").set(from.x, from.y, from.z);
        s.safeGetUniform("To").set(to.x, to.y, to.z);
        SkyRenderer.cube(s, mat);
    }
}
