package dev.spacecraft.life.env;

import com.google.gson.JsonObject;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.core.WorldDef;
import dev.spacecraft.life.LifeTags;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Vector3d;

/**
 * O ambiente natural de um ponto, sem contar salas com ar (isso e {@link Air}).
 *
 * @param pressure    0 vacuo, 1 Terra, 90 Venus
 * @param temperature graus Celsius
 * @param radiation   0 a 3, ja descontado o teto por cima
 * @param breathable  da para respirar sem traje
 * @param gravity     multiplo da Terra
 * @param sun         luz da estrela para paineis: 1 = Terra ao meio-dia
 * @param body        corpo em cujo chao ou ceu estamos; null no espaco aberto e fora do cosmos
 */
public record Climate(double pressure, double temperature, double radiation, boolean breathable, double gravity, double sun, Body body) {
    /** Uma unidade astronomica: a orbita da Terra em unidades espaciais. */
    private static final double AU = 8500;
    public static final double COMFORT = 21;

    public boolean vacuum() { return pressure < 0.05; }

    public static Climate at(Level level, BlockPos pos) {
        if (level.dimension() == ModWorld.COSMOS) {
            Body b = Universe.surfaceAt(pos.getX(), pos.getZ());
            return b == null ? space(level, pos) : ground(level, pos, b);
        }
        if (level.dimension() != Level.OVERWORLD) return new Climate(1, COMFORT, 0, true, 1, 0, null);
        // O ar da Terra fica fino acima da altura de construcao e some perto da troca para o espaco.
        double thin = Math.clamp(1 - (pos.getY() - 384) / 700.0, 0, 1);
        double day = Math.max(0, Math.cos(2 * Math.PI * level.getTimeOfDay(1)));
        double sun = (level.canSeeSky(pos) ? day : 0) * (level.isRaining() ? 0.4 : 1) * (1 + 0.4 * (1 - thin));
        return new Climate(thin, COMFORT - 80 * (1 - thin), thin < 0.2 ? 1 : 0, thin > 0.45, 1, sun, Universe.SOL.body("earth"));
    }

    private static Climate space(Level level, BlockPos pos) {
        Vector3d p = new Vector3d(pos.getX(), pos.getY(), pos.getZ());
        var system = Universe.systemAt(pos.getX(), pos.getZ());
        double sun = sunAt(p, system.star());
        boolean lit = level.canSeeSky(pos);
        double hot = 393 * Math.pow(sun, 0.25) - 273;
        double rad = p.distance(system.star().pos) - system.star().radius < 2200 ? 3 : 1;
        Body jupiter = system.body("jupiter");
        if (jupiter != null && p.distance(jupiter.pos) < 3200) rad = 3;
        return new Climate(0, lit ? hot : Math.min(hot, -110), shielded(level, pos, rad), false, 0, lit ? sun : 0, null);
    }

    private static Climate ground(Level level, BlockPos pos, Body b) {
        WorldDef def = b.def;
        double high = Math.clamp((pos.getY() - 320) / (Frames.SWAP_ALTITUDE + b.baseY() - 320), 0, 1);
        double pressure = def.pressure * (1 - high);
        double day = 40, night = -60;
        if (def.json.has("temperature") && def.json.get("temperature").isJsonObject()) {
            JsonObject t = def.json.getAsJsonObject("temperature");
            day = WorldDef.num(t, "day", day);
            night = WorldDef.num(t, "night", night);
        }
        double[] own = region(level, pos, def);
        if (own != null) { day = own[0]; night = own[1]; }
        double up = sunHeight(level, pos, b, 0);
        // Com ar, o calor do meio-dia so chega no comeco da tarde, e a noite esfria devagar.
        double felt = pressure > 0.004 ? sunHeight(level, pos, b, -b.dayTicks() / 24) : up;
        boolean sky = level.canSeeSky(pos);
        double t = night + (day - night) * smooth((felt + 0.25) / 0.9);
        if (!sky) {
            // Sem ar, sombra esfria na hora. Fundo no chao a temperatura para no meio.
            if (pressure < 0.05) t = Math.min(t, night + (day - night) * 0.35);
            int depth = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) - pos.getY();
            t += ((day + night) / 2 - t) * Math.clamp((depth - 6) / 24.0, 0, 1);
        }
        double haze = pressure > 5 ? 0.15 : pressure > 0.5 ? 0.7 : 1;
        double sun = sky ? Math.max(0, up) * sunAt(b.pos, b.system.star()) * haze : 0;
        double rad = shielded(level, pos, WorldDef.num(def.json, "radiation", 0));
        return new Climate(pressure, t, rad, def.breathable && pressure > 0.45, def.gravity, sun, b);
    }

    private static final java.util.Map<JsonObject, java.util.Map<String, double[]>> REGIONS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Dia e noite da regiao, quando ela tem a sua propria temperatura: a cratera de sombra da Lua nunca esquenta. */
    private static double[] region(Level level, BlockPos pos, WorldDef def) {
        var all = REGIONS.computeIfAbsent(def.json, j -> {
            java.util.Map<String, double[]> m = new java.util.HashMap<>();
            if (j.has("biomes") && j.get("biomes").isJsonArray()) for (var e : j.getAsJsonArray("biomes")) {
                if (!e.isJsonObject() || !e.getAsJsonObject().has("id") || !e.getAsJsonObject().has("temperature") || !e.getAsJsonObject().get("temperature").isJsonObject()) continue;
                JsonObject t = e.getAsJsonObject().getAsJsonObject("temperature");
                String id = e.getAsJsonObject().get("id").getAsString();
                m.put(id.substring(id.indexOf(':') + 1), new double[]{WorldDef.num(t, "day", 0), WorldDef.num(t, "night", 0)});
            }
            return m;
        });
        return all.isEmpty() ? null : level.getBiome(pos).unwrapKey().map(k -> all.get(k.location().getPath())).orElse(null);
    }

    private static double sunAt(Vector3d p, Body star) {
        double d = Math.max(star.radius, p.distance(star.pos));
        return Math.clamp(AU * AU / (d * d), 0.0005, 6);
    }

    /** Seno da altura da estrela neste ponto: 1 a pino, 0 no horizonte, negativo de noite. */
    public static double sunHeight(Level level, BlockPos pos, Body b) { return sunHeight(level, pos, b, 0); }

    /** Quanto a temperatura muda entre o dia e a noite deste mundo; 0 onde o sol nao anda. */
    public static double swing(Body b) {
        if (b == null || b.def == null || b.dayTicks() <= 0 || !b.def.json.has("temperature")) return 0;
        JsonObject t = b.def.json.getAsJsonObject("temperature");
        return WorldDef.num(t, "day", 0) - WorldDef.num(t, "night", 0);
    }

    /** Segundos para andar metade do caminho ate a temperatura nova: rapido sem ar, devagar com ar pesado. */
    public static double halfLife(Body b) {
        if (b == null || b.def == null || !b.def.json.has("temperature") || !b.def.json.get("temperature").isJsonObject()) return 20;
        return Math.max(1, WorldDef.num(b.def.json.getAsJsonObject("temperature"), "swing_s", 60));
    }

    /** O mesmo, daqui a ahead ticks. */
    public static double sunHeight(Level level, BlockPos pos, Body b, int ahead) {
        double r = b.surfaceRadius();
        double hour = 2 * Math.PI * Frames.celestial(level.getDayTime() + ahead, b.dayTicks()) + (pos.getX() - b.originX()) / r;
        return Math.cos(hour) * Math.cos((pos.getZ() - b.originZ()) / r);
    }

    /** Tres blocos macicos por cima seguram a radiacao; a chapa de casco sozinha basta. */
    private static double shielded(Level level, BlockPos pos, double radiation) {
        if (radiation <= 0 || level.canSeeSky(pos)) return radiation;
        int solid = 0;
        BlockPos.MutableBlockPos p = pos.mutable();
        for (int i = 0; i < 24 && solid < 3; i++) {
            p.move(0, 1, 0);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (s.is(LifeTags.RADIATION_SHIELD)) solid += 3;
            else if (s.canOcclude() && s.isSolidRender(level, p)) solid++;
        }
        return Math.max(0, radiation * (1 - Math.min(3, solid) / 3.0));
    }

    private static double smooth(double x) {
        x = Math.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
