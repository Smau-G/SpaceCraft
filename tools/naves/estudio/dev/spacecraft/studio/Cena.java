package dev.spacecraft.studio;

import com.google.gson.*;
import dev.spacecraft.hangar.*;
import dev.spacecraft.ship.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;

/** Cena de voo para filmar: cada nave vira com peso, como caca de verdade, e a camera anda junto. Lida de cenas/NOME.json. */
public class Cena {
    static final class Ator {
        JsonObject o; ShipEntity s; int cid, way; double yaw, pitch, ry, rp, bank, rb, speed; Vec3 pos;
    }
    static List<Ator> atores = List.of();
    static JsonArray cams;
    static volatile int t = -1, fim;
    static Vec3 cam, alvo;
    static double roll;
    static String filme;

    static Vec3 v(JsonElement e) { JsonArray a = e.getAsJsonArray(); return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()); }
    static double d(JsonObject o, String k, double or) { return o.has(k) ? o.get(k).getAsDouble() : or; }

    /** No servidor. */
    static void start(ServerLevel l, String name) throws Exception {
        JsonObject j = JsonParser.parseString(Files.readString(Path.of("/home/user/ship/cenas/" + name + ".json"))).getAsJsonObject();
        List<Ator> n = new ArrayList<>();
        for (JsonElement e : j.getAsJsonArray("naves")) {
            Ator a = new Ator(); a.o = e.getAsJsonObject(); a.s = ModShips.TYPES.get(a.o.get("nave").getAsString()).get().create(l);
            if (a.o.has("partes")) a.s.setParts(TagParser.parseTag(a.o.get("partes").getAsString()));
            a.pos = v(a.o.get("pos")); a.yaw = Math.toRadians(d(a.o, "rumo", 0)); a.speed = d(a.o, "vel", 60); a.s.setPos(a.pos); a.s.setPhase(ShipEntity.Phase.FLIGHT); a.s.setEngine(1, 0, 0); l.addFreshEntity(a.s); a.cid = a.s.getId();
            var p = EntityType.PILLAGER.create(l); p.setNoAi(true); p.setSilent(true); p.setPersistenceRequired(); p.setPos(a.pos); l.addFreshEntity(p); p.startRiding(a.s, true); n.add(a);
        }
        cams = j.getAsJsonArray("cameras"); fim = (int) (j.get("segundos").getAsDouble() * 20); cam = null; filme = name; atores = n; t = 0;
    }

    static double wrap(double a) { return Math.atan2(Math.sin(a), Math.cos(a)); }

    static void server() {
        if (t < 0) return;
        Vec3 eye = cam;
        if (eye != null) for (var sp : atores.get(0).s.level().getServer().getPlayerList().getPlayers()) { sp.getAbilities().flying = true; sp.setPos(eye.x, eye.y - sp.getEyeHeight(), eye.z); sp.serverLevel().getChunkSource().move(sp); }
        for (Ator a : atores) {
            var s = a.s;
            if (s.isRemoved()) continue;
            if (ShipDamage.grounded(s)) { s.setEngine(0, 0, 0); var m = s.getDeltaMovement().scale(0.996).add(0, -0.035, 0); s.setDeltaMovement(m); s.setPos(s.position().add(m)); a.ry += (0.004 - a.ry) * .02; a.bank += 0.05; a.pitch -= 0.008; a.yaw += a.ry; }
            else {
                Vec3 to; double top = d(a.o, "giro", 1.0) / 20, speed = a.speed / 20;
                if (a.o.has("segue")) { Ator b = atores.get(a.o.get("segue").getAsInt()); Vec3 bf = new Vec3(-Math.sin(b.yaw), 0, -Math.cos(b.yaw)); to = b.s.position().subtract(bf.scale(d(a.o, "atras", 45))).add(0, d(a.o, "acima", 3), 0); double gap = b.s.position().distanceTo(a.pos) - d(a.o, "atras", 45); speed *= Math.clamp(1 + gap / 160, 0.75, 1.3); if (gap < 25) to = b.s.position().add(b.s.getDeltaMovement().scale(8)); }
                else { JsonArray w = a.o.getAsJsonArray("rota"); to = v(w.get(a.way)); if (to.subtract(a.pos).horizontalDistance() < d(a.o, "perto", 60) && a.way < w.size() - 1) a.way++; }
                if (a.o.has("solo")) { // rente ao terreno: olha a frente e sobe antes do morro
                    double hi = -99; Vec3 fw = new Vec3(-Math.sin(a.yaw), 0, -Math.cos(a.yaw)); for (double q = 0; q <= 2.4; q += .3) { Vec3 g = a.pos.add(fw.scale(a.speed * q)); hi = Math.max(hi, s.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) g.x, (int) g.z) - q * 6); }
                    double dist = 70; to = new Vec3(to.x, 0, to.z); Vec3 h = to.subtract(a.pos.x, 0, a.pos.z).normalize(); to = new Vec3(a.pos.x + h.x * dist, hi + d(a.o, "solo", 20), a.pos.z + h.z * dist); }
                Vec3 k = to.subtract(a.pos); double wy = Math.atan2(-k.x, -k.z), wp = Math.clamp(Math.atan2(k.y, k.horizontalDistance()), -.6, .6);
                double want = Math.clamp(wrap(wy - a.yaw) * 0.09, -top, top), wantP = Math.clamp((wp - a.pitch) * 0.07, -top * .6, top * .6), acc = top * 0.07;
                a.ry += Math.clamp(want - a.ry, -acc, acc); a.rp += Math.clamp(wantP - a.rp, -acc, acc); a.yaw += a.ry; a.pitch += a.rp;
                // asa inclina com a forca da curva, e demora a chegar: massa
                double bw = Math.clamp(Math.atan(a.ry * 20 * a.speed / 38), -1.35, 1.35); a.rb += Math.clamp((bw - a.bank) * 0.06 - a.rb, -0.012, 0.012); a.bank += a.rb;
                Vec3 f = new Vec3(-Math.sin(a.yaw) * Math.cos(a.pitch), Math.sin(a.pitch), -Math.cos(a.yaw) * Math.cos(a.pitch));
                s.setDeltaMovement(f.scale(speed)); a.pos = a.pos.add(f.scale(speed)); s.setPos(a.pos); s.setPhase(ShipEntity.Phase.FLIGHT); s.setEngine((float) d(a.o, "motor", 1), 0, 0);
            }
            s.setRot(new Quaternionf().rotateY((float) a.yaw).rotateX((float) a.pitch).rotateZ((float) a.bank));
            if (a.o.has("tiros") && !ShipDamage.grounded(s)) for (JsonElement e : a.o.getAsJsonArray("tiros")) {
                JsonObject q = e.getAsJsonObject(); if (t < q.get("de").getAsDouble() * 20 || t > q.get("ate").getAsDouble() * 20) continue;
                Ator b = atores.get(q.get("em").getAsInt()); if (b.s.isRemoved()) continue;
                Vec3 c = b.s.position().add(0, b.s.spec().pivot(), 0), me = s.position().add(0, s.spec().pivot(), 0), dir = c.add(b.s.getDeltaMovement().scale(d(q, "avanco", 1))).subtract(me).normalize(); double er = d(q, "erro", 0.01); dir = dir.add(Math.sin(t * 1.7) * er, Math.cos(t * 2.3) * er, Math.sin(t * 1.1) * er).normalize();
                ShipArms.fire(s, s.getFirstPassenger(), Arm.valueOf(q.get("arma").getAsString().toUpperCase()), dir, b.s);
            }
            if (a.o.has("isca") && t == (int) (a.o.get("isca").getAsDouble() * 20)) try { var m = ShipArms.class.getDeclaredMethod("flares", ShipEntity.class); m.setAccessible(true); m.invoke(null, s); } catch (ReflectiveOperationException x) { x.printStackTrace(); }
        }
        if (++t > fim) t = -2;
    }

    /** No cliente, antes de cada quadro. */
    static void camera(float pt) {
        Minecraft mc = Minecraft.getInstance();
        long nn = System.nanoTime(); if (lastN > 0 && t >= 0) { ema = ema == 0 ? (nn - lastN) / 1e9 : ema * .92 + (nn - lastN) / 1e9 * .08; if (++fr % 15 == 5) rate(1 / ema / 6); } lastN = nn;
        if (t == -2) { t = -1; ema = 0; lastN = 0; rate(20); Minecraft.getInstance().execute(() -> { try { Studio.act("cut"); } catch (Exception e) { e.printStackTrace(); } }); return; }
        if (t < 0 || mc.player == null) return;
        mc.options.hideGui = true; mc.getToasts().clear();
        double now = (t + pt) / 20; JsonObject c = null; boolean cut = false;
        for (JsonElement e : cams) { JsonObject o = e.getAsJsonObject(); if (o.get("t").getAsDouble() <= now) c = o; }
        if (c == null) c = cams.get(0).getAsJsonObject();
        if (last != c) { cut = true; last = c; }
        Entity a = mc.level.getEntity(atores.get((int) d(c, "de", 0)).cid), b = mc.level.getEntity(atores.get((int) d(c, "olha", d(c, "de", 0))).cid);
        if (a == null) a = b; if (b == null) b = a;
        Vec3 want, look;
        if (a == null) { want = cam; look = alvo; if (cam == null) return; }
        else {
            Vec3 pa = a.getPosition(pt).add(0, 2, 0), pb = b.getPosition(pt).add(0, 2, 0), m = a.getDeltaMovement();
            if (c.has("fixa")) want = v(c.get("fixa"));
            else { Vec3 off = v(c.get("lugar")); Vector3f f = ((ShipEntity) a).rot().transform(new Vector3f(0, 0, -1)); Vec3 fw = new Vec3(f.x, f.y * .5, f.z).normalize(), rt = fw.cross(new Vec3(0, 1, 0)).normalize(); want = pa.add(rt.scale(off.x)).add(0, off.y, 0).subtract(fw.scale(off.z)); }
            look = pa.lerp(pb, d(c, "mistura", 1));
        }
        // seguir o erro, nao a posicao: a camera acompanha sem ficar para tras nem tremer
        double k = 1 - Math.exp(-d(c, "rigida", 4) * dev.spacecraft.client.dev.Film.STEP);
        if (cut || cam == null || c.has("fixa")) { rel = Vec3.ZERO; if (a != null) base = want; }
        if (!c.has("fixa") && a != null) { Vec3 p = a.getPosition(pt), wr = want.subtract(p); rel = cut || cam == null ? wr : rel.lerp(wr, k); cam = p.add(rel); } else cam = want;
        alvo = cut || alvo == null ? look : alvo.add(look.subtract(alvo).scale(c.has("fixa") ? 1 : 1 - Math.exp(-9 * dev.spacecraft.client.dev.Film.STEP)));
        if (!c.has("fixa")) alvo = look;
        var pl = mc.player; Vec3 e = cam.subtract(0, pl.getEyeHeight(), 0); pl.getAbilities().flying = true; pl.setPos(e); pl.xo = pl.xOld = e.x; pl.yo = pl.yOld = e.y; pl.zo = pl.zOld = e.z; pl.setDeltaMovement(Vec3.ZERO);
        Vec3 g = alvo.subtract(cam); yw = (float) Math.toDegrees(Math.atan2(-g.x, g.z)); pi = (float) -Math.toDegrees(Math.atan2(g.y, g.horizontalDistance())); pl.setYRot(yw); pl.yRotO = yw; pl.setXRot(pi); pl.xRotO = pi;
        roll += (d(c, "rola", 0) * (a instanceof ShipEntity s ? Math.toDegrees(bank(s)) : 0) - roll) * (cut ? 1 : 0.05);
        mc.options.fov().set((int) d(c, "fov", 60));
    }
    static long lastN; static double ema; static int fr;
    /** 30 quadros de filme por segundo de jogo: o passo do jogo segue a velocidade em que esta maquina desenha. */
    static void rate(double r) { var sv = Minecraft.getInstance().getSingleplayerServer(); sv.execute(() -> sv.getCommands().performPrefixedCommand(sv.createCommandSourceStack().withPermission(4), String.format(Locale.ROOT, "tick rate %.2f", Math.clamp(r, 1.5, 60)))); }
    static double bank(ShipEntity s) { Vector3f r = s.rot().transform(new Vector3f(1, 0, 0)); return Math.asin(Math.clamp(r.y, -1, 1)); }
    static JsonObject last; static Vec3 rel = Vec3.ZERO, base; static float yw, pi;
}
