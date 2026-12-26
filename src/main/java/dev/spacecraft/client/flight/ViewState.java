package dev.spacecraft.client.flight;

import dev.spacecraft.client.sky.SkyView;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** De onde o ceu e visto neste quadro. Pilotando, quem manda e a nave, para a imagem nao mudar na travessia. */
public final class ViewState {
    /** null em dimensoes que nao sao nossas nem o Overworld. */
    public static SkyView current(Camera camera, float partialTick) {
        FlightClient f = FlightClient.get();
        if (f != null) return f.skyView();
        var level = Minecraft.getInstance().level;
        var c = camera.getPosition();
        double time = level.getDayTime() + partialTick, sec = Util.getMillis() / 1000.0;
        boolean over = level.dimension() == Level.OVERWORLD;
        if (!over && level.dimension() != ModWorld.COSMOS) return null;
        Body b = over ? Universe.SOL.body("earth") : Universe.surfaceAt(c.x, c.z);
        if (b == null) {
            Vector3d p = new Vector3d(c.x, c.y, c.z);
            return new SkyView(p, new Quaterniond(), Universe.systemAt(p.x, p.z), null, Double.POSITIVE_INFINITY, time, sec, false);
        }
        var p = Frames.toSpace(b, over ? 0 : c.x - b.originX(), c.y, over ? 0 : c.z - b.originZ(), time);
        return new SkyView(p.pos(), p.rot().conjugate(new Quaterniond()), Universe.systemAt(p.pos().x, p.pos().z), b, c.y - b.baseY(), time, sec, over);
    }
}
