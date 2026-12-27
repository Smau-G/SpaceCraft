package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import java.util.concurrent.ConcurrentHashMap;

/** Um relevo por corpo, criado na primeira consulta. */
public final class Surfaces {
    private static final ConcurrentHashMap<Body, Surface> CACHE = new ConcurrentHashMap<>();

    public static Surface get(Body b) {
        Surface s = CACHE.get(b);
        return s != null ? s : CACHE.computeIfAbsent(b, Surfaces::make);
    }

    private static Surface make(Body b) {
        if (!b.landable() || b.isEarth()) return new GlobePaint(b);
        if (b.def.json.has("theme_id")) return new GenTerrain(b);
        return switch (b.id) {
            case "moon" -> new MoonTerrain(b);
            case "mars" -> new MarsTerrain(b);
            case "venus" -> new VenusTerrain(b);
            case "europa" -> new EuropaTerrain(b);
            case "mercury" -> new MercuryTerrain(b);
            case "io" -> new IoTerrain(b);
            case "titan" -> new TitanTerrain(b);
            case "pluto" -> new PlutoTerrain(b);
            case "ceres" -> new CeresTerrain(b);
            case "phobos" -> new PhobosTerrain(b);
            default -> new GenericTerrain(b);
        };
    }
}
