package dev.spacecraft.core.terrain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.WorldDef;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Relevo dos mundos sorteados: um estilo de fundo (dunas, mesas, canions...), um molde por cima e as pecas grandes do tema. */
public final class GenTerrain extends Terrain {
    private static final double TAU = Math.PI * 2;

    private final String theme, style, shaper;
    private final Noise land, ridge, detail, zone, zone2, warp, cave, caveY;
    private final double base, amp, rough, f;
    private final int[] surface, under;
    private final double[] cut;
    private final Craters craters;
    private final Map<String, Integer> ids = new HashMap<>();
    private final int deep;
    private final double windX, windZ;
    private final double lift;

    GenTerrain(Body b) {
        super(b);
        JsonObject t = b.def.json.getAsJsonObject("terrain");
        theme = b.def.json.get("theme_id").getAsString();
        style = t.get("style").getAsString();
        shaper = t.get("shaper").getAsString();
        amp = WorldDef.num(t, "amplitude", 30);
        rough = WorldDef.num(t, "roughness", 0.4);
        base = b.baseY();
        f = Math.max(0.002, WorldDef.num(t, "frequency", 0.005));
        for (JsonElement e : b.def.json.getAsJsonArray("blocks")) {
            String id = e.getAsJsonObject().get("id").getAsString();
            ids.put(id, block(id));
        }
        var list = b.def.json.getAsJsonArray("biomes");
        surface = new int[list.size()]; under = new int[list.size()]; cut = new double[list.size()];
        double sum = 0;
        for (int i = 0; i < list.size(); i++) {
            JsonObject o = list.get(i).getAsJsonObject();
            surface[i] = id(o.get("surface").getAsString());
            under[i] = id(o.get("under").getAsString());
            cut[i] = sum += WorldDef.num(o, "share", 1);
        }
        for (int i = 0; i < cut.length; i++) cut[i] /= sum;
        deep = id("gen_deep_rock");
        double w = 1 / f;
        land = new Noise(seed + 1, circ, w * 2.2, 5, 0.3 + rough * 0.4);
        ridge = new Noise(seed + 2, circ, w * 1.3, 4, 0.5);
        detail = new Noise(seed + 3, circ, 34, 2, 0.5);
        zone = new Noise(seed + 4, circ, 760, 4, 0.5);
        zone2 = new Noise(seed + 5, circ, 170, 2, 0.5);
        warp = new Noise(seed + 6, circ, 260, 2, 0.5);
        cave = new Noise(seed + 7, circ, 150, 2, 0.4);
        caveY = new Noise(seed + 8, circ, 210, 2, 0.5);
        double a = rnd(1, 2, 3) * TAU;
        windX = Math.cos(a); windZ = Math.sin(a);
        double cr = WorldDef.num(t, "craters", 0);
        craters = cr < 0.03 ? null : new Craters(seed + 9, circ, halfZ, 150, (c, r) -> {
            if (r.getAsDouble() > cr * 1.6) return false;
            c.r = 10 + 55 * Math.pow(r.getAsDouble(), 2.2);
            c.depth = c.r * 0.34;
            c.rim = c.r * 0.11;
            c.complex = c.r > 48;
            c.age = r.getAsDouble();
            return true;
        });
        // o mar cobre a parte que a ficha manda: o relevo inteiro sobe ou desce ate dar certo
        if (t.has("sea_block") && !t.get("sea_block").isJsonNull()) {
            String s = t.get("sea_block").getAsString();
            seaBlock = id(s.substring(s.indexOf(':') + 1));
            sea = t.get("sea_level").getAsInt();
            double[] h = new double[1600];
            Column c = new Column();
            for (int i = 0; i < h.length; i++) { c.clear(rnd(i, 3, 11) * circ, (rnd(i, 4, 11) - 0.5) * circ * 0.4); shape(c.x, c.z, c); h[i] = c.h; }
            java.util.Arrays.sort(h);
            lift = sea + 0.5 - h[(int) (Math.min(0.95, WorldDef.num(t, "sea_coverage", 0.3)) * h.length)];
        } else lift = 0;
    }

    private int id(String s) { Integer i = ids.get(s); return i == null ? ids.isEmpty() ? AIR : 0 : i; }
    private double rnd(int a, int b, int k) { return Noise.rand(a, b, (int) (seed ^ seed >>> 32) * 31 + k); }

    // ---------------------------------------------------------------- relevo

    private void shape(double x, double z, Column c) {
        double v = 1 / (1 + Math.exp(-6.2 * (zone.at(x, z) + zone2.at(x, z) * 0.12)));
        if (shaper.equals("climate_bands")) {
            // lado quente, faixa do crepusculo e lado gelado em volta do mundo
            double p = Math.abs(wrapDx(x)) / (circ / 2) + warp.at(x, z) * 0.02;
            v = p < 0.43 ? 0 : p < 0.57 ? cut[0] + 1e-4 : 0.9999;
        }
        int i = 0;
        while (i < cut.length - 1 && v > cut[i]) i++;
        c.biome = i;
        double l = land.at(x, z), d = detail.at(x, z), h;
        double along = x * windX + z * windZ, side = -x * windZ + z * windX;
        switch (style) {
            case "dunes" -> {
                double w = warp.at(x, z), big = wave((x / circ * Math.round(circ / (0.42 / f)) + z * windZ * f * 1.6) + w * 1.5);
                h = l * amp * 0.45 + big * amp * 0.6 * step(-0.35, 0.3, l + 0.2) + d * 0.9;
            }
            case "mesas" -> {
                double m = step(-0.02, 0.1, l + d * 0.02), n = step(0.24, 0.34, l + d * 0.02), o = step(0.5, 0.57, l);
                h = l * amp * 0.22 + (m * 0.42 + n * 0.36 + o * 0.3) * amp + d * 1.2;
            }
            case "canyons" -> {
                double r = Math.abs(ridge.at(x + warp.at(x, z) * 30, z)), k = step(0.05, 0.17, r);
                double shelf = k * 0.62 + step(0.17, 0.2, r) * 0.38;
                h = l * amp * 0.25 - (1 - shelf) * amp * 1.05 + d * 1.1;
            }
            case "mountains" -> {
                double m = ridge.massif(x, z), k = step(-0.25, 0.35, l);
                h = l * amp * 0.3 + m * m * k * amp * 1.7 + d * 1.4;
            }
            case "craters" -> h = l * amp * 0.8 + d * 1.5;
            case "ocean" -> h = l * amp * 0.75 - step(0.72, 0.9, ridge.ridge(x, z)) * amp * 0.6 + d * 1.3;
            case "islands" -> h = (l < 0 ? l * 0.7 : Math.pow(l, 0.75) * 0.85) * amp + d * 1.4;
            case "spikes" -> h = l * amp * 0.28 + d * 1.6;
            default -> h = l * amp * 0.6 + d;
        }
        h += base;
        switch (shaper) {
            case "terraces" -> {
                double s = theme.equals("salt_mirror") ? 2 : 4, q = h / s, k = q - Math.floor(q);
                h = (Math.floor(q) + step(0.82, 1, k)) * s;
            }
            case "hex_columns" -> h = hex(x, z, c, h);
            case "frozen_wave" -> {
                double w = warp.at(x, z), q = x / circ * Math.round(circ / 74) + z * windZ / 74 + w * 0.9, k = q - Math.floor(q);
                double crest = k < 0.72 ? Math.pow(k / 0.72, 2.4) : Math.pow((1 - k) / 0.28, 0.55);
                h += crest * amp * (0.55 + 0.45 * land.at(x + 900, z + 300)) * step(-0.5, 0.1, l + 0.25);
                c.sb = crest;
            }
            case "plates" -> h = plates(x, z, c, h);
            default -> { }
        }
        if (craters != null) {
            double[] o = {0};
            craters.near(x, z, (q, t, dx, dz) -> o[0] += Craters.profile(q, t) * (1 - q.age * 0.55));
            h += o[0];
        }
        c.h = h;
    }

    /** Duna: sobe devagar e cai depressa. */
    private static double wave(double q) {
        double k = q - Math.floor(q);
        return k < 0.7 ? step(0, 0.7, k) : 1 - step(0.7, 1, k);
    }

    /** Altura igual em cada hexagono, com degraus entre vizinhos. */
    private double hex(double x, double z, Column c, double h) {
        double s = theme.equals("hive_world") ? 7 : 6, w = s * Math.sqrt(3), n = Math.round(circ / w), sx = circ / n;
        double az = z / (s * 1.5);
        int best = 0, bz = 0;
        double bd = 1e9, second = 1e9;
        for (int j = Noise.floor(az) - 1; j <= Noise.floor(az) + 2; j++) {
            double off = (j & 1) * 0.5;
            int i = (int) Math.round(x / sx - off);
            for (int k = i - 1; k <= i + 1; k++) {
                double dx = x - (k + off) * sx, dz = z - j * s * 1.5, d = dx * dx + dz * dz;
                if (d < bd) { second = bd; bd = d; best = k; bz = j; } else if (d < second) second = d;
            }
        }
        c.sa = Math.sqrt(second) - Math.sqrt(bd);
        int m = Math.floorMod(best, (int) n);
        double cx = (best + (bz & 1) * 0.5) * sx, cz = bz * s * 1.5, r = rnd(m, bz, 21);
        c.ka = m; c.kb = bz;
        c.sc = r;
        double v = land.at(cx, cz) * amp * 0.5 + ridge.massif(cx, cz) * amp * 0.9 * step(-0.3, 0.3, land.at(cx, cz));
        double q = base + v;
        if (theme.equals("hive_world") && c.biome == 1) return lerp(h, q, 0.25);
        return Math.floor(q / 3) * 3 + Math.floor(r * 5);
    }

    /** Placas de Voronoi com altura propria e fenda na beirada. */
    private double plates(double x, double z, Column c, double h) {
        double s = switch (theme) { case "gear_world" -> 190; case "crushing_world" -> 110; case "drifting_crust" -> 150; default -> 95; };
        int n = (int) Math.max(3, Math.round(circ / s));
        double sx = circ / n, wx = x + warp.at(x, z) * 9, wz = z + warp.at(x + 500, z) * 9;
        int i = Noise.floor(wx / sx), j = Noise.floor(wz / sx), ba = 0, bb = 0;
        double d1 = 1e9, d2 = 1e9, ang = 0;
        for (int b = j - 1; b <= j + 1; b++) for (int a = i - 1; a <= i + 1; a++) {
            int m = Math.floorMod(a, n);
            double px = (a + 0.15 + 0.7 * rnd(m, b, 31)) * sx - wx, pz = (b + 0.15 + 0.7 * rnd(m, b, 32)) * sx - wz, d = Math.sqrt(px * px + pz * pz);
            if (d < d1) { d2 = d1; d1 = d; ba = m; bb = b; ang = Math.atan2(pz, px); } else if (d < d2) d2 = d;
        }
        double edge = d2 - d1, r = rnd(ba, bb, 33);
        c.sa = edge; c.sc = r; c.sd = d1;
        if (theme.equals("gear_world")) {
            // tampa redonda de engrenagem com dentes na volta
            double R = sx * (0.34 + 0.1 * r), tooth = R + (Math.sin(ang * 22) > 0 ? 6 : 0);
            double top = base + Math.floor((r - 0.4) * amp * 0.9), low = base - amp * 0.55;
            c.sb = d1 < tooth - 3 ? 1 : d1 < tooth ? 2 : 0;
            c.biome = c.sb == 1 ? 0 : c.sb == 2 ? 1 : Math.min(2, cut.length - 1);
            return d1 < tooth ? top + detail.at(x, z) * 0.8 + step(tooth - 8, tooth, d1) * 2 : low + detail.at(x, z) * 2;
        }
        double up = Math.floor((r - 0.5) * (theme.equals("crushing_world") ? 9 : amp * 0.55)), gap = step(1.5, 5, edge);
        double drop = theme.equals("crushing_world") ? 9 : amp * 0.7;
        return lerp(h - drop, h * 0.4 + base * 0.6 + up, gap);
    }

    @Override protected void sample(double x, double z, Column c) {
        shape(x, z, c);
        c.h += lift;
        if (shaper.equals("hollow_shell")) { hollow(x, z, c); return; }
        if (shaper.equals("floating_shards")) { shards(x, z, c); return; }
        // tuneis: faixa onde um ruido passa perto de zero, com altura que ondula devagar
        double dry = seaBlock == AIR ? 1 : step(sea + 3, sea + 12, c.h);
        double w = 0.055 * dry, n = Math.abs(cave.at(x, z));
        if (n < w) {
            double r = Math.sqrt(1 - n / w) * (4.5 + 2.5 * land.at(x + 77, z)), y = c.h - 16 - 13 * caveY.at(x, z) * 1.4;
            c.span(y - r * 0.8, y + r);
        }
        double m = Math.abs(cave.at(x + 4000, z + 900));
        if (m < 0.05) { double r = Math.sqrt(1 - m / 0.05) * 5, y = base - 62 + 22 * caveY.at(x + 2000, z); c.span(y - r * 0.7, y + r); }
        if (shaper.equals("hex_columns") && c.sc < 0.11 && c.sa > 2.2) c.span(c.h - 34, c.h + 1);
    }

    /** Casca com jardim por dentro, no chao e no teto. */
    private void hollow(double x, double z, Column c) {
        double floor = 42 + land.at(x + 700, z) * 20 + detail.at(x, z) * 1.5, roof = 205 + ridge.at(x, z + 300) * 14 + detail.at(x + 9, z) * 2;
        int n = (int) Math.max(3, Math.round(circ / 250));
        double s = circ / n, best = 1e9;
        int i = Noise.floor(x / s), j = Noise.floor(z / s);
        double r = 8;
        for (int b = j - 1; b <= j + 1; b++) for (int a = i - 1; a <= i + 1; a++) {
            int m = Math.floorMod(a, n);
            double d = Math.hypot((a + 0.2 + 0.6 * rnd(m, b, 41)) * s - x, (b + 0.2 + 0.6 * rnd(m, b, 42)) * s - z);
            if (d < best) { best = d; r = 7 + 6 * rnd(m, b, 43); }
        }
        r += detail.at(x * 1, z) * 1.5;
        c.sb = roof; c.sc = floor;
        if (best < r) { c.h = floor; c.biome = 1; c.sd = 1; return; }
        c.h += step(r + 9, r, best) * 3;
        c.span(floor + 1, roof);
        double k = Math.abs(cave.at(x, z));
        if (k < 0.09) { double q = Math.sqrt(1 - k / 0.09) * 5, y = 232 + 10 * caveY.at(x, z); c.span(y - q, y + q); }
    }

    /** Ilhas no ar sobre um fundo de brasa. */
    private void shards(double x, double z, Column c) {
        double floor = 18 + land.at(x, z) * 10, top = -1, bottom = 0;
        for (int layer = 0; layer < 2; layer++) {
            double s = layer == 0 ? 190 : 74;
            int n = (int) Math.max(3, Math.round(circ / s));
            s = circ / n;
            int i = Noise.floor(x / s), j = Noise.floor(z / s);
            for (int b = j - 1; b <= j + 1; b++) for (int a = i - 1; a <= i + 1; a++) {
                int m = Math.floorMod(a, n), q = layer * 10;
                if (rnd(m, b, 50 + q) > (layer == 0 ? 0.8 : 0.42)) continue;
                double r = layer == 0 ? 34 + 56 * rnd(m, b, 51 + q) : 5 + 15 * rnd(m, b, 51 + q);
                double dx = (a + 0.2 + 0.6 * rnd(m, b, 52 + q)) * s - x, dz = (b + 0.2 + 0.6 * rnd(m, b, 53 + q)) * s - z;
                double d = Math.hypot(dx, dz) / (r * (1 + 0.28 * warp.at(x * 1, z) + 0.12 * detail.at(x, z)));
                if (d >= 1) continue;
                double y = base - 40 + 95 * rnd(m, b, 54 + q), t = y + (land.at(x, z) * 0.3 + 0.12) * r * (1 - d * d) + detail.at(x, z) * 1.4;
                if (t < top) continue;
                top = t;
                bottom = y - Math.pow(1 - d, 0.8) * r * 0.85 - Math.max(0, ridge.at(x, z)) * 9 * (1 - d) - 2;
            }
        }
        c.sc = floor;
        if (top < 0) { c.h = floor; c.sd = 1; c.biome = Math.min(2, cut.length - 1); return; }
        c.h = top;
        c.sb = bottom;
        c.span(floor + 1, bottom);
    }

    @Override public int block(Column c, int y) {
        if (bedrock(c, y)) return BEDROCK;
        if (c.open(y)) return AIR;
        int s = surface[c.biome], u = under[c.biome];
        if (shaper.equals("hollow_shell")) {
            int in = surface[Math.min(1, surface.length - 1)], rock = under[c.biome];
            if (c.sd == 0 && y > c.sb) return y <= c.sb + 2 ? in : c.top - y < 3 ? surface[0] : rock;
            return c.sc - y < 1 ? in : c.sc - y < 4 ? id("gen_dust") : c.sc - y < 40 ? rock : deep;
        }
        if (shaper.equals("floating_shards")) {
            if (c.sd == 0 && y > c.sc + 1) return c.top - y < 3 ? s : y < c.sb + 2 ? id("gen_glow_rock") : u;
            return y > c.sc - 5 ? id("gen_glow_rock") : deep;
        }
        int d = c.top - y;
        if (shaper.equals("hex_columns") && c.biome == 0) return d == 0 ? c.sa < 1.1 ? u : s : c.sa < 1.1 && theme.equals("hive_world") ? id("gen_hex_comb") : u;
        if (shaper.equals("frozen_wave") && c.sb > 0.9 && d < 2) return id(theme.equals("glass_dunes") ? "gen_glass_rock" : "gen_snow");
        if (theme.equals("drifting_crust") && c.sa < 9 && d < 6) return id("gen_glow_rock");
        if (theme.equals("neon_lichen") && c.top < base - amp * 0.25 && c.slope > 1.5 && Math.floorMod(y, 11) < 3) return id("gen_glow_rock");
        if (d < 1 && c.slope < 2.1 || d < 4 && c.slope < 1.2) return seaBlock != AIR && c.top < sea - 1 && s == id("gen_moss_ground") ? u : s;
        return y < base - 58 + 6 * Noise.rand((int) c.x, (int) c.z, 7) ? deep : u;
    }

    // ---------------------------------------------------------------- pecas

    private interface Piece { void at(double x, double y, double z, int cx, int cz, Column c); }

    /** Uma peca por celula de lado perto de size; chance filtra. O mesmo sorteio vale para todo chunk que a alcance. */
    private void scatter(Sink out, double size, double reach, int salt, double chance, Piece p) {
        int n = (int) Math.max(3, Math.round(circ / size));
        double s = circ / n;
        int i0 = Noise.floor((out.x0() - reach) / s), i1 = Noise.floor((out.x0() + out.size() + reach) / s);
        int j0 = Noise.floor((out.z0() - reach) / s), j1 = Noise.floor((out.z0() + out.size() + reach) / s);
        for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) {
            int m = Math.floorMod(i, n);
            if (rnd(m, j, salt) > chance) continue;
            double x = (i + rnd(m, j, salt + 1)) * s, z = (j + rnd(m, j, salt + 2)) * s;
            if (x + reach < out.x0() || x - reach > out.x0() + out.size() || z + reach < out.z0() || z - reach > out.z0() + out.size()) continue;
            Column c = column(x, z);
            if (c.open(c.top) || seaBlock != AIR && c.top < sea) continue;
            p.at(x, c.top, z, m, j, c);
        }
    }

    @Override public void features(Sink out) {
        Shapes s = new Shapes(out);
        switch (theme) {
            case "singing_crystal_forest" -> scatter(out, 13, 13, 100, 0.62, (x, y, z, i, j, c) -> { if (c.biome == 0 || c.biome == 1 && rnd(i, j, 104) < 0.12) crystal(s, x, y, z, i, j); });
            case "fog_mushrooms" -> {
                scatter(out, 34, 24, 110, 0.7, (x, y, z, i, j, c) -> { if (c.biome == 0) mushroom(s, x, y, z, i, j, 16 + 38 * rnd(i, j, 114)); });
                scatter(out, 12, 6, 120, 0.4, (x, y, z, i, j, c) -> mushroom(s, x, y, z, i, j, 4 + 6 * rnd(i, j, 124)));
            }
            case "titan_bones" -> scatter(out, 640, 270, 130, 0.9, (x, y, z, i, j, c) -> skeleton(s, x, y, z, i, j));
            case "living_coral_desert" -> scatter(out, 24, 17, 140, 0.6, (x, y, z, i, j, c) -> { if (c.biome < 2) coral(s, x, y, z, i, j, c.biome == 1); });
            case "amber_wood" -> scatter(out, 15, 13, 150, 0.6, (x, y, z, i, j, c) -> { if (c.biome == 0) tree(s, x, y, z, i, j, 20 + 22 * rnd(i, j, 154), "gen_leaves"); else if (c.biome == 1) amber(s, x, y, z, i, j); });
            case "giant_vines" -> { needles(out, s, 62, 0.75, 0.5, "gen_layered_rock", true); scatter(out, 11, 9, 160, 0.4, (x, y, z, i, j, c) -> { if (c.biome != 2) tree(s, x, y, z, i, j, 7 + 7 * rnd(i, j, 164), "gen_leaves"); }); }
            case "balloon_meadow" -> scatter(out, 26, 12, 170, 0.55, (x, y, z, i, j, c) -> { if (c.biome != 1) balloon(s, x, y, z, i, j); });
            case "ship_graveyard" -> scatter(out, 150, 100, 180, 0.85, (x, y, z, i, j, c) -> hull(s, x, y, z, i, j));
            case "storm_plateau" -> scatter(out, 17, 7, 190, 0.5, (x, y, z, i, j, c) -> { if (c.biome == 0) fulgurite(s, x, y, z, i, j); });
            case "aurora_veils" -> scatter(out, 46, 6, 200, 0.7, (x, y, z, i, j, c) -> { double h = 10 + 20 * rnd(i, j, 204); s.limb(x, y - 3, z, x, y + h, z, 3.2, 1.6, id("gen_metal_plate")); s.blob(x, y + h + 1, z, 2.4, 2.4, 2.4, id("gen_glow_rock")); });
            case "magnet_hills" -> scatter(out, 170, 92, 210, 0.85, (x, y, z, i, j, c) -> arch(s, x, y, z, i, j, 34 + 46 * rnd(i, j, 214), 5, id("gen_rust_metal")));
            case "ice_cathedral" -> scatter(out, 120, 80, 220, 0.85, (x, y, z, i, j, c) -> nave(s, x, y, z, i, j));
            case "ink_sea", "giant_tide" -> needles(out, s, 90, 0.6, 0.35, theme.equals("ink_sea") ? "gen_smooth_rock" : "gen_layered_rock", false);
            case "salt_mirror" -> scatter(out, 30, 5, 230, 0.5, (x, y, z, i, j, c) -> { if (c.biome == 1) s.limb(x, y - 2, z, x + 2, y + 8 + 16 * rnd(i, j, 234), z + 1, 2.8, 0.6, id("gen_salt_crust")); });
            case "breathing_world" -> scatter(out, 40, 12, 240, 0.6, (x, y, z, i, j, c) -> { if (c.biome == 1) { double h = 8 + 10 * rnd(i, j, 244); s.limb(x, y - 2, z, x, y + h, z, 3.4, 2, id("gen_layered_rock")); s.blob(x, y + h + 1, z, 7 + h * 0.2, 3.4, 6 + h * 0.2, id("gen_layered_rock")); } });
            case "hollow_world" -> hollowInside(out, s);
            case "jelly_world" -> scatter(out, 60, 20, 250, 0.5, (x, y, z, i, j, c) -> { double r = 6 + 11 * rnd(i, j, 254); s.blob(x, y + r * 0.3, z, r, r * 0.8, r, id("gen_gel")); });
            case "mercury_rivers", "biolume_night_sea" -> scatter(out, 80, 14, 260, 0.4, (x, y, z, i, j, c) -> { double r = 4 + 7 * rnd(i, j, 264); s.blob(x, y + r * 0.2, z, r, r * 0.7, r * 1.1, id("gen_smooth_rock")); });
            case "soot_diamond", "shattered_world", "neon_lichen" -> scatter(out, 34, 6, 270, 0.4, (x, y, z, i, j, c) -> { if (c.biome > 0) shardCluster(s, x, y, z, i, j); });
            case "ash_garden" -> scatter(out, 19, 9, 280, 0.45, (x, y, z, i, j, c) -> { if (c.biome == 2) snag(s, x, y, z, i, j); });
            default -> { }
        }
        plants(out);
    }

    private void crystal(Shapes s, double x, double y, double z, int i, int j) {
        double h = 8 + 20 * Math.pow(rnd(i, j, 105), 1.6), a = rnd(i, j, 106) * TAU, r = 0.9 + h * 0.045;
        int t = id("gen_crystal_trunk");
        double tx = x + Math.cos(a) * h * 0.12, tz = z + Math.sin(a) * h * 0.12;
        s.limb(x, y - 2, z, tx, y + h, tz, r, 0.7, t);
        for (int k = 0, n = 2 + (int) (h / 6); k < n; k++) {
            double q = 0.35 + 0.55 * k / n, b = a + k * 2.4 + rnd(i, j, 107), l = h * (0.42 - 0.22 * q);
            double px = x + (tx - x) * q, py = y + h * q, pz = z + (tz - z) * q;
            s.limb(px, py, pz, px + Math.cos(b) * l * 0.86, py + l * 0.5, pz + Math.sin(b) * l * 0.86, r * 0.6, 0.6, t);
        }
    }

    private void mushroom(Shapes s, double x, double y, double z, int i, int j, double h) {
        double a = rnd(i, j, 115) * TAU, tx = x + Math.cos(a) * h * 0.1, tz = z + Math.sin(a) * h * 0.1, r = Math.max(2.4, h * (0.3 + 0.14 * rnd(i, j, 116))), sr = Math.max(0.7, h * 0.05);
        s.curve(x, y - 2, z, x + (tx - x) * 0.1, y + h * 0.5, z + (tz - z) * 0.1, tx, y + h, tz, sr * 1.5, sr, 6, (px, py, pz, d) -> id("gen_cap_stem"));
        double cy = y + h, ry = Math.max(1.6, r * 0.55);
        s.blob(tx, cy, tz, r, ry, r, (px, py, pz, d) -> py + 0.5 < cy - 0.4 ? Integer.MIN_VALUE : py + 0.5 < cy + 0.7 ? d > 0.12 ? id("gen_cap_gills") : id("gen_broad_cap") : d < 0.34 || h < 14 ? id("gen_broad_cap") : AIR);
    }

    private void tree(Shapes s, double x, double y, double z, int i, int j, double h, String leaf) {
        double a = rnd(i, j, 155) * TAU, tx = x + Math.cos(a) * h * 0.08, tz = z + Math.sin(a) * h * 0.08, r = 0.6 + h * 0.035;
        int t = id("gen_trunk_side"), f = id(leaf);
        s.limb(x, y - 2, z, tx, y + h * 0.86, tz, r * 1.3, r * 0.6, t);
        for (int k = 0; k < 5; k++) {
            double q = 0.5 + 0.1 * k, b = a + k * 2.4, l = h * (0.3 - 0.03 * k), px = x + (tx - x) * q, pz = z + (tz - z) * q, ex = px + Math.cos(b) * l, ez = pz + Math.sin(b) * l, ey = y + h * q + l * 0.45;
            s.limb(px, y + h * q, pz, ex, ey, ez, r * 0.5, 0.6, t);
            leaves(s, ex, ey + 0.6, ez, h * 0.13 + 1.2, f);
        }
        leaves(s, tx, y + h * 0.9, tz, h * 0.15 + 1.4, f);
    }

    private void leaves(Shapes s, double x, double y, double z, double r, int f) {
        s.blob(x, y, z, r * 1.25, r * 0.8, r * 1.25, (px, py, pz, d) -> d < 0.22 && Noise.rand(px * 31 + py, pz, 9) < 0.45 ? Integer.MIN_VALUE : f);
    }

    private void amber(Shapes s, double x, double y, double z, int i, int j) {
        if (rnd(i, j, 156) > 0.3) return;
        double r = 3 + 5 * rnd(i, j, 157);
        s.blob(x, y + r * 0.2, z, r, r * 0.8, r, id("gen_amber"));
        s.blob(x, y + r * 0.2, z, r * 0.3, r * 0.3, r * 0.3, id("gen_bone_side"));
    }

    private void snag(Shapes s, double x, double y, double z, int i, int j) {
        double h = 6 + 9 * rnd(i, j, 285), a = rnd(i, j, 286) * TAU;
        int t = id("gen_trunk_side");
        s.limb(x, y - 2, z, x + Math.cos(a) * 2, y + h, z + Math.sin(a) * 2, 1.4, 0.6, t);
        for (int k = 0; k < 3; k++) s.limb(x, y + h * (0.45 + k * 0.17), z, x + Math.cos(a + k * 2.2) * h * 0.35, y + h * (0.62 + k * 0.17), z + Math.sin(a + k * 2.2) * h * 0.35, 0.8, 0.55, t);
    }

    private void coral(Shapes s, double x, double y, double z, int i, int j, boolean bleached) {
        double h = 9 + 15 * rnd(i, j, 145), a = rnd(i, j, 146) * TAU;
        int b = id(bleached ? "gen_coral_ground" : "gen_coral_block"), kind = (int) (rnd(i, j, 147) * 3);
        if (kind == 0) { // chifre: galhos que se abrem
            for (int k = 0; k < 6; k++) { double q = a + k * 1.05, l = h * (0.6 + 0.4 * rnd(i + k, j, 148)); s.curve(x, y - 2, z, x + Math.cos(q) * l * 0.4, y + l * 0.3, z + Math.sin(q) * l * 0.4, x + Math.cos(q) * l * 0.5, y + l, z + Math.sin(q) * l * 0.5, 1.8, 0.7, 5, (px, py, pz, d) -> b); }
        } else if (kind == 1) { // leque: parede fina e redonda virada para a brisa
            double nx = -windZ, nz = windX;
            for (int k = -6; k <= 6; k++) { double q = k / 6.0 * 1.25; s.limb(x, y - 1, z, x + nx * Math.sin(q) * h * 0.8, y + Math.cos(q) * h, z + nz * Math.sin(q) * h * 0.8, 1.1, 0.8, b); }
        } else { // cerebro oco
            double r = h * 0.55;
            s.blob(x, y + r * 0.35, z, r, r * 0.8, r, (px, py, pz, d) -> d < 0.28 ? Math.floorMod(px + (int) (3 * Math.sin(pz * 0.7) + py), 4) == 0 && d < 0.1 ? Integer.MIN_VALUE : b : AIR);
        }
    }

    private void balloon(Shapes s, double x, double y, double z, int i, int j) {
        double h = 11 + 28 * rnd(i, j, 175), r = 3 + 5 * rnd(i, j, 176), a = rnd(i, j, 177) * TAU, tx = x + Math.cos(a) * h * 0.18, tz = z + Math.sin(a) * h * 0.18;
        s.curve(x, y - 1, z, x, y + h * 0.6, z, tx, y + h, tz, 0.8, 0.6, 8, (px, py, pz, d) -> id("gen_trunk_side"));
        s.blob(tx, y + h + r * 0.9, tz, r, r * 1.12, r, (px, py, pz, d) -> d > 1.6 / r ? AIR : id("gen_balloon_skin"));
        s.blob(tx, y + h + r * 0.5, tz, 0.9, 0.9, 0.9, id("gen_glow_bulb"));
    }

    private void fulgurite(Shapes s, double x, double y, double z, int i, int j) {
        double h = 6 + 18 * Math.pow(rnd(i, j, 195), 1.5), a = rnd(i, j, 196) * TAU, px = x, py = y - 2, pz = z;
        for (int k = 1; k <= 4; k++) {
            double q = a + (rnd(i + k, j, 197) - 0.5) * 4, nx = px + Math.cos(q) * h * 0.09, nz = pz + Math.sin(q) * h * 0.09, ny = y + h * k / 4;
            s.limb(px, py, pz, nx, ny, nz, 1.7 - k * 0.27, 1.5 - k * 0.27, id("gen_fulgurite"));
            if (k == 2 || k == 3) s.limb(nx, ny, nz, nx + Math.cos(q + 2) * h * 0.2, ny + h * 0.12, nz + Math.sin(q + 2) * h * 0.2, 0.8, 0.55, id("gen_fulgurite"));
            px = nx; py = ny; pz = nz;
        }
    }

    private void shardCluster(Shapes s, double x, double y, double z, int i, int j) {
        int b = id("gen_crystal_rock");
        for (int k = 0, n = 3 + (int) (rnd(i, j, 275) * 3); k < n; k++) {
            double a = k * 2.4 + rnd(i, j, 276) * 6, h = 3 + 6 * rnd(i + k, j, 277);
            s.limb(x, y - 1, z, x + Math.cos(a) * h * 0.55, y + h, z + Math.sin(a) * h * 0.55, 1.4, 0.55, b);
        }
    }

    /** Morro em arco, de um polo ao outro. */
    private void arch(Shapes s, double x, double y, double z, int i, int j, double r, double w, int b) {
        double a = Math.atan2(windZ, windX) + (rnd(i, j, 215) - 0.5) * 0.9, dx = Math.cos(a) * r, dz = Math.sin(a) * r;
        double y0 = floor(x - dx, z - dz) - 6, y1 = floor(x + dx, z + dz) - 6, top = Math.max(y0, y1) + r * 1.9;
        s.curve(x - dx, y0, z - dz, x, top, z, x + dx, y1, z + dz, w * 1.6, w * 1.6, 16, (px, py, pz, d) -> d < 1.2 && Noise.rand(px * 7 + py, pz, 3) < 0.3 ? id("gen_metal_scree") : b);
        for (int k = 0; k < 7; k++) { double q = rnd(i + k, j, 216) * TAU, e = 9 + 16 * rnd(i, j + k, 217); s.blob(x - dx + Math.cos(q) * e, y0 + 16 + 22 * rnd(i + k, j, 218), z - dz + Math.sin(q) * e, 1.6 + 2 * rnd(k, i, 219), 1.5, 1.6 + 2 * rnd(k, j, 219), id("gen_metal_scree")); }
    }

    /** Corredor de arcos em ponta. */
    private void nave(Shapes s, double x, double y, double z, int i, int j) {
        double a = Math.floor(rnd(i, j, 225) * 4) * Math.PI / 4, ux = Math.cos(a), uz = Math.sin(a), h = 30 + 42 * rnd(i, j, 226), w = h * 0.42;
        int n = 3 + (int) (rnd(i, j, 227) * 3), ice = id("gen_ice"), core = id("gen_deep_ice");
        for (int k = 0; k < n; k++) {
            double cx = x + ux * (k - (n - 1) / 2.0) * 19, cz = z + uz * (k - (n - 1) / 2.0) * 19, g = floor(cx, cz);
            for (int q = -1; q <= 1; q += 2) {
                double px = cx - uz * w * q, pz = cz + ux * w * q, gy = floor(px, pz) - 3;
                s.curve(px, gy, pz, px, g + h * 0.72, pz, cx, g + h, cz, 2.9, 1.5, 10, (bx, by, bz, d) -> d < 1.1 ? ice : core);
                s.limb(px, gy, pz, px, g + h * 0.62, pz, 1.5, 0.6, core);
            }
            s.blob(cx, g + h - 3, cz, 1.6, 2.6, 1.6, id("gen_glow_rock"));
        }
    }

    /** Agulhas de rocha de topo plano; com cipos, cada uma se liga a proxima. */
    private void needles(Sink out, Shapes s, double size, double chance, double slim, String rock, boolean vines) {
        int b = id(rock), moss = id("gen_moss_ground");
        int n = (int) Math.max(3, Math.round(circ / size));
        double cell = circ / n, reach = vines ? size * 1.7 : 24;
        for (int j = Noise.floor((out.z0() - reach) / cell); j <= Noise.floor((out.z0() + 16 + reach) / cell); j++)
            for (int i = Noise.floor((out.x0() - reach) / cell); i <= Noise.floor((out.x0() + 16 + reach) / cell); i++) {
                double[] p = needle(i, j, n, cell, chance, slim);
                if (p == null) continue;
                double lean = (rnd(Math.floorMod(i, n), j, 306) - 0.5) * 7;
                s.limb(p[0], p[1] - 5, p[2], p[0] + lean, p[3] - p[4] * 0.6, p[2] - lean, p[4] * 1.5, p[4], (px, py, pz, d) -> py > p[3] - p[4] * 0.6 - 0.5 ? py > p[3] - p[4] * 0.6 + 1 ? Integer.MIN_VALUE : moss : b);
                if (vines) for (int k = 0; k < 2; k++) {
                    double[] q = needle(i + (k == 0 ? 1 : 0), j + (k == 0 ? 0 : 1), n, cell, chance, slim);
                    if (q == null) continue;
                    double ya = p[3] - 8 - 20 * rnd(Math.floorMod(i, n), j, 307 + k), yb = q[3] - 8 - 20 * rnd(Math.floorMod(i, n), j, 309 + k);
                    s.curve(p[0], ya, p[2], (p[0] + q[0]) / 2, Math.min(ya, yb) - 16, (p[2] + q[2]) / 2, q[0], yb, q[2], 2.4, 2.4, 14, (px, py, pz, d) -> d < 0.9 && Noise.rand(px + py * 13, pz, 4) < 0.35 ? id("gen_leaves") : id("gen_trunk_side"));
                }
            }
    }

    private double[] needle(int i, int j, int n, double cell, double chance, double slim) {
        int m = Math.floorMod(i, n);
        if (rnd(m, j, 300) > chance) return null;
        double x = (i + 0.2 + 0.6 * rnd(m, j, 301)) * cell, z = (j + 0.2 + 0.6 * rnd(m, j, 302)) * cell, y = floor(x, z), h = amp * (0.7 + 0.75 * rnd(m, j, 303));
        return new double[] {x, y, z, Math.min(MAX_Y - 20, Math.max(y, seaBlock == AIR ? y : sea) + h), (6 + 8 * rnd(m, j, 304)) * (0.6 + slim)};
    }

    /** Esqueleto de bicho gigante: espinha em curva, costelas e cranio. */
    private void skeleton(Shapes s, double x, double y, double z, int i, int j) {
        double a = rnd(i, j, 135) * TAU, len = 150 + 220 * rnd(i, j, 136), ux = Math.cos(a), uz = Math.sin(a), bend = (rnd(i, j, 137) - 0.5) * len * 0.35, big = len / 260;
        int b = id("gen_bone_side"), n = (int) (len / 13);
        Shapes.Pick p = (px, py, pz, d) -> b;
        double ox = 0, oy = 0, oz = 0;
        for (int k = 0; k <= n; k++) {
            double t = k / (double) n, l = (t - 0.5) * len, side = bend * Math.sin(t * Math.PI), cx = x + ux * l - uz * side, cz = z + uz * l + ux * side;
            if (s.misses(cx, cz, 70 * big + 20)) { ox = cx; oz = cz; oy = Double.NaN; continue; }
            double g = floor(cx, cz), rib = Math.sin(Math.min(1, t * 1.25) * Math.PI) * 46 * big, cy = g + Math.max(1, rib * 0.95 - 3);
            if (k > 0 && !Double.isNaN(oy)) s.limb(ox, oy, oz, cx, cy, cz, 2.2 * big + 0.6, 2.2 * big + 0.6, p);
            s.blob(cx, cy, cz, 3.4 * big + 1, 3 * big + 1, 3.4 * big + 1, b);
            if (rib > 12) for (int q = -1; q <= 1; q += 2) {
                double ex = cx - uz * q * rib * 0.45, ez = cz + ux * q * rib * 0.45;
                if (rnd(i + k, j + q, 138) < 0.16) continue;
                s.curve(cx, cy, cz, cx - uz * q * rib * 1.05, cy + 2, cz + ux * q * rib * 1.05, ex, floor(ex, ez) - 3, ez, 1.9 * big + 0.4, 0.9, 9, p);
            }
            ox = cx; oy = cy; oz = cz;
        }
        double hx = x + ux * (len * 0.5 + 14 * big), hz = z + uz * (len * 0.5 + 14 * big), hy = floor(hx, hz), r = 17 * big;
        if (s.misses(hx, hz, r * 2.4)) return;
        s.blob(hx, hy + r * 0.45, hz, r * 1.15, r * 0.8, r * 1.15, (px, py, pz, d) -> d < 0.24 ? b : AIR);
        s.limb(hx, hy + r * 0.25, hz, hx + ux * r * 1.7, hy + r * 0.1, hz + uz * r * 1.7, r * 0.5, r * 0.3, p);
        for (int q = -1; q <= 1; q += 2) s.blob(hx + ux * r * 0.75 - uz * q * r * 0.6, hy + r * 0.65, hz + uz * r * 0.75 + ux * q * r * 0.6, r * 0.3, r * 0.28, r * 0.3, AIR);
    }

    /** Casco de nave meio enterrado, oco, com cavernas de porao e buracos. */
    private void hull(Shapes s, double x, double y, double z, int i, int j) {
        double a = rnd(i, j, 185) * TAU, l = 26 + 62 * rnd(i, j, 186), r = l * (0.13 + 0.07 * rnd(i, j, 187)) + 2, tilt = (rnd(i, j, 188) - 0.35) * 0.5, ux = Math.cos(a), uz = Math.sin(a);
        int skin = id("gen_hull_panel"), rust = id("gen_rust_metal"), beam = id("gen_metal_plate");
        double ax = x - ux * l / 2, az = z - uz * l / 2, bx = x + ux * l / 2, bz = z + uz * l / 2, cy = y + r * 0.35, ya = cy - tilt * l / 2, yb = cy + tilt * l / 2;
        s.limb(ax, ya, az, bx, yb, bz, r, r * 0.55, (px, py, pz, d) -> {
            double t = (px - x) * ux + (pz - z) * uz;
            if (d > 1.5) return Math.floorMod((int) Math.floor(t), 9) == 0 && d < 2.8 ? beam : d > 1.5 && Math.abs(py - (cy + tilt * t) + r * 0.25) < 0.7 ? beam : AIR;
            if (warp.at(px * 6.0 % circ, pz * 6.0 + py * 9) > 0.42) return AIR;
            return Noise.rand(px * 5 + py * 3, pz, 8) < 0.25 ? rust : skin;
        });
        for (int q = -1; q <= 1; q += 2) s.limb(x - ux * l * 0.3, cy, z - uz * l * 0.3, x - ux * l * 0.42 - uz * q * r * 2.4, cy - r * 0.2, z - uz * l * 0.42 + ux * q * r * 2.4, 1.8, 0.8, rust);
    }

    private void hollowInside(Sink out, Shapes s) {
        // nucleos de luz no meio do vao
        int n = (int) Math.max(3, Math.round(circ / 160));
        double c = circ / n;
        for (int j = Noise.floor((out.z0() - 10) / c); j <= Noise.floor((out.z0() + 26) / c); j++) for (int i = Noise.floor((out.x0() - 10) / c); i <= Noise.floor((out.x0() + 26) / c); i++) {
            int m = Math.floorMod(i, n);
            s.blob((i + 0.5) * c, 118 + 14 * rnd(m, j, 320), (j + 0.5) * c, 5, 5, 5, id("gen_glow_bulb"));
        }
        int t = (int) Math.max(3, Math.round(circ / 14));
        c = circ / t;
        for (int j = Noise.floor((out.z0() - 12) / c); j <= Noise.floor((out.z0() + 28) / c); j++) for (int i = Noise.floor((out.x0() - 12) / c); i <= Noise.floor((out.x0() + 28) / c); i++) {
            int m = Math.floorMod(i, t);
            if (rnd(m, j, 321) > 0.5) continue;
            double x = (i + rnd(m, j, 322)) * c, z = (j + rnd(m, j, 323)) * c, h = 7 + 13 * rnd(m, j, 324);
            Column q = column(x, z);
            if (rnd(m, j, 325) < 0.5) tree(s, x, Math.floor(q.sc), z, m, j, h, "gen_leaves");
            else if (q.sd == 0) { // de ponta-cabeca, pendurada no teto
                double y = q.sb;
                s.limb(x, y + 2, z, x + 1, y - h, z + 1, 1.2, 0.7, id("gen_trunk_side"));
                leaves(s, x + 1, y - h, z + 1, 2.4 + h * 0.12, id("gen_leaves"));
            }
        }
    }

    /** Plantas de um bloco, em tufos, sobre o que serve de solo para cada uma. */
    private void plants(Sink out) {
        int moss = id("gen_moss_ground"), spore = id("gen_spore_carpet"), coral = id("gen_coral_ground"), dust = id("gen_dust");
        boolean crystals = ids.containsKey("gen_crystal_cluster"), embers = ids.containsKey("gen_ember_flower");
        for (int z = out.z0(); z < out.z0() + out.size(); z++) for (int x = out.x0(); x < out.x0() + out.size(); x++) {
            double r = rnd(x, z, 400);
            if (r > 0.34) continue;
            Column c = column(x, z);
            int y = shaper.equals("hollow_shell") ? (int) Math.floor(c.sc) : c.top, on = shaper.equals("hollow_shell") ? moss : surface[c.biome];
            double tuft = zone2.at(x * 1.0, z) + detail.at(x + 50, z) * 0.6;
            String p = null;
            if (seaBlock != AIR && y < sea) {
                if (y < sea - 2 && tuft > 0.25 && r < 0.12) {
                    if (ids.containsKey("gen_kelp")) for (int k = 1, h = 2 + (int) (rnd(x, z, 401) * Math.min(18, sea - y - 1)); k < h && y + k < sea; k++) out.set(x, y + k, z, id("gen_kelp"));
                    else if (ids.containsKey("gen_coral_fan")) out.set(x, y + 1, z, id("gen_coral_fan"));
                }
                continue;
            }
            if (on == moss) p = tuft > -0.1 && r < 0.26 ? "gen_grass_tuft" : tuft > 0.35 ? "gen_tall_frond" : r < 0.012 ? "gen_flower" : null;
            else if (on == spore) p = r < 0.07 ? "gen_flower" : r < 0.14 && tuft > 0 ? "gen_tall_frond" : null;
            else if (on == coral) p = r < 0.09 ? "gen_coral_fan" : null;
            else if (crystals && r < 0.018 && tuft > 0) p = "gen_crystal_cluster";
            else if (embers && r < 0.02 && tuft > 0) p = "gen_ember_flower";
            if (p != null && ids.containsKey(p) && !c.open(c.top) && out.empty(x, y + 1, z) && !out.empty(x, y, z)) out.set(x, y + 1, z, id(p));
        }
    }
}
