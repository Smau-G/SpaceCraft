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
            case "ganymede" -> new GanymedeTerrain(b);
            case "callisto" -> new CallistoTerrain(b);
            case "enceladus" -> new EnceladusTerrain(b);
            case "iapetus" -> new IapetusTerrain(b);
            case "miranda" -> new MirandaTerrain(b);
            case "triton" -> new TritonTerrain(b);
            case "charon" -> new CharonTerrain(b);
            case "deimos" -> new DeimosTerrain(b);
            case "planet_nine" -> new PlanetNineTerrain(b);
            case "kepler_452b" -> new Kepler452bTerrain(b);
            case "kepler_442b" -> new Kepler442bTerrain(b);
            case "kepler_186f" -> new Kepler186fTerrain(b);
            case "toi_700d" -> new Toi700dTerrain(b);
            case "teegarden_b" -> new TeegardenBTerrain(b);
            case "kepler_62f" -> new Kepler62fTerrain(b);
            case "proxima_b" -> new ProximaBTerrain(b);
            case "trappist_1e" -> new Trappist1eTerrain(b);
            case "trappist_1f" -> new Trappist1fTerrain(b);
            case "farewell" -> new FarewellTerrain(b);
            case "twinshade" -> new TwinshadeTerrain(b);
            case "janssen" -> new JanssenTerrain(b);
            case "draugr" -> new DraugrTerrain(b);
            case "poltergeist" -> new PoltergeistTerrain(b);
            case "sirius_mirror" -> new SiriusMirrorTerrain(b);
            case "shallows" -> new ShallowsTerrain(b);
            case "hardcloud" -> new HardcloudTerrain(b);
            case "daybreak" -> new DaybreakTerrain(b);
            case "tarval" -> new TarvalTerrain(b);
            default -> new GenericTerrain(b);
        };
    }
}
