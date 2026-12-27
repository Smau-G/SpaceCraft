package dev.spacecraft.hangar.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.client.flight.Boarding;
import dev.spacecraft.client.ship.ShipDraw;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.life.Sfx;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Entrar e sair. A pessoa anda ate a nave, sobe pela escada, pela rampa ou pelo elevador, senta e a cabine fecha; a camera assiste de lado
 * e termina atras da nave, no mesmo ponto de onde o voo continua. Sair e a mesma cena de tras para a frente. Correr (Ctrl) pula a cena.
 */
final class BoardingScene implements Boarding {
    private enum Way { LADDER, RAMP, LIFT }
    private static final double OPEN = 0.45, WALK = 0.75, SIT = 0.55, CLOSE = 0.5, FLY = 0.8;

    /** Quem aparece subindo: um boneco com a roupa do jogador, porque o jogador de verdade ja esta sentado. */
    private static RemotePlayer actor;
    private static long drawnAt;
    private double last = -1;
    private int steps;

    private static double ease(double t) { t = Math.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    private static final class Path {
        Way way = Way.LADDER;
        final Vec3 far, foot, top, rim, seat;
        final double climb, total;
        Path(ShipEntity s) {
            var k = s.spec();
            double sx = k.eyeX(), sy = k.eyeY() + k.pivot() - 1.62, sz = k.eyeZ();
            seat = new Vec3(sx, sy, sz);
            JsonObject b = k.json().has("board") ? k.json().getAsJsonObject("board") : null;
            if (b == null) {
                foot = new Vec3(-k.width() / 2 - 0.2, 0, sz); top = new Vec3(foot.x, Math.max(0.3, sy), sz); rim = new Vec3(-0.6, sy + 0.5, sz); far = foot.add(-1.6, 0, 0);
            } else {
                double x = b.get("x").getAsDouble() / 16, y = b.get("y").getAsDouble() / 16, z = b.get("z").getAsDouble() / 16;
                way = Way.valueOf(b.get("type").getAsString().toUpperCase(java.util.Locale.ROOT));
                switch (way) {
                    case LADDER -> { foot = new Vec3(x - 0.42, 0, z); top = new Vec3(x - 0.32, y - 0.25, z); rim = new Vec3(x * 0.45, Math.max(y, sy + 0.35), (z + sz) / 2); far = foot.add(-1.7, 0, 0.5); }
                    case RAMP -> { foot = new Vec3(x, 0, z + 3.7); top = new Vec3(x, y + 0.06, z - 0.1); rim = new Vec3(x, y + 0.06, z - 2.6); far = foot.add(0, 0, 1.6); }
                    default -> { foot = new Vec3(x, 0.32, z); top = new Vec3(x, y + 0.05, z); rim = new Vec3(x, y + 1.2, z); far = new Vec3(x - 3.2, 0, z); }
                }
            }
            climb = way == Way.LADDER ? 0.35 + (top.y - foot.y) / 2.6 : way == Way.RAMP ? 1.5 : 0.5 + top.y / 2.2;
            total = OPEN + WALK + climb + SIT + CLOSE + FLY;
        }

        Vec3 at(double t) {
            t -= OPEN;
            if (t < WALK) return far.lerp(foot, Math.clamp(t / WALK, 0, 1));
            t -= WALK;
            if (t < climb) return foot.lerp(top, way == Way.LIFT ? ease(t / climb) : t / climb);
            t -= climb;
            double k = Math.clamp(t / SIT, 0, 1);
            if (way != Way.LADDER) return top.lerp(rim, k);
            return k < 0.5 ? top.lerp(rim, ease(k * 2)) : rim.lerp(seat, ease(k * 2 - 1));
        }
        boolean climbing(double t) { return way == Way.LADDER && t > OPEN + WALK && t < OPEN + WALK + climb; }
        boolean walking(double t) { return t > OPEN && t < OPEN + WALK || way == Way.RAMP && t < OPEN + WALK + climb + SIT; }
        double sat() { return OPEN + WALK + climb + SIT; }
    }

    @Override public Shot enter(ShipEntity s, LocalPlayer p, double seconds, ShipPose pose) { return play(s, p, seconds, pose, false); }
    @Override public Shot exit(ShipEntity s, LocalPlayer p, double seconds, ShipPose pose) { return play(s, p, seconds, pose, true); }

    private Shot play(ShipEntity s, LocalPlayer p, double seconds, ShipPose pose, boolean out) {
        Minecraft mc = Minecraft.getInstance();
        Path k = new Path(s);
        if (s.inSpace() || seconds >= k.total || seconds > 0.3 && mc.options.keySprint.isDown()) { actor = null; last = -1; return null; }
        double t = out ? k.total - seconds : seconds, was = last < 0 || last > seconds ? seconds : last;
        last = seconds;

        shownAt = net.minecraft.Util.getMillis();
        // cabine, escada e rampa
        double shut = k.sat();
        pose.canopy = (float) (t < OPEN ? 1 - ease(t / OPEN) : t < shut ? 0 : ease((t - shut) / CLOSE));
        // elevador: a placa sobe junto com a pessoa
        if (k.way == Way.LIFT) pose.canopy = (float) (t < OPEN ? 1 - ease(t / OPEN) : ease((t - OPEN - WALK) / k.climb));
        cue(s, was, seconds, out ? k.total - shut - CLOSE : 0.02, Sfx.of(s.spec().sound() + ".canopy_open"), 0.7F);
        cue(s, was, seconds, out ? k.total - OPEN : shut, Sfx.of(s.spec().sound() + ".canopy_close"), 0.7F);
        cue(s, was, seconds, out ? k.total - shut : shut - 0.1, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F);

        boolean seated = t >= shut;
        Vec3 at = k.at(t);
        Vector3d chest = world(s, at.add(0, 1.1, 0));
        if (seated && k.way == Way.LADDER || k.way != Way.LADDER && t > shut - 0.1) actor = null;
        else act(s, p, k, t, at, out, seconds, was);

        // camera de lado, a tres quartos, que recua ate o lugar da camera de voo
        double d = Math.max(5.2, at.y + 4.5) + (k.way == Way.LIFT ? 3 : 0);
        Vec3 side = k.way == Way.RAMP ? new Vec3(-d * 0.8, 2.2, k.foot.z + d * 0.55) : new Vec3(k.foot.x - d * 0.75, k.foot.y + 1.4 + k.top.y * 0.45, k.foot.z - d * 0.75);
        // um passo lento de lado, para a imagem nunca ficar parada
        side = side.add(0, seconds * 0.12, seconds * 0.35);
        Vector3d cam = world(s, side), look = chest.lerp(world(s, new Vec3(0, s.spec().pivot(), k.foot.z * 0.6)), 0.25, new Vector3d());
        Quaterniond rot = lookAt(cam, look);
        double fly = ease((t - shut - CLOSE * 0.5) / (FLY + CLOSE * 0.5));
        if (fly > 0) {
            Vector3d f = new Quaterniond(s.rot()).transform(new Vector3d(0, 0, -1));
            Quaterniond level = new Quaterniond().rotationY(Math.atan2(-f.x, -f.z));
            Vector3d end = level.transform(new Vector3d(0, s.spec().camera() * 0.245, s.spec().camera() * 0.86)).add(s.getX(), s.getY() + s.spec().pivot(), s.getZ());
            // contorna a nave por fora em vez de atravessar o casco
            Vector3d round = new Quaterniond(s.rot()).transform(new Vector3d(k.way == Way.RAMP ? -0.6 : -1, 0.25, 0)).mul(Math.sin(Math.PI * fly) * (s.spec().width() * 1.1 + 3));
            cam.lerp(end, fly).add(round);
            look.lerp(new Vector3d(s.getX(), s.getY() + s.spec().pivot() + 0.6, s.getZ()), fly);
            rot = lookAt(cam, look).slerp(level, ease(fly * 1.6 - 0.6));
        }
        // parede ou morro no caminho: a camera chega mais perto
        HitResult hit = s.level().clip(new ClipContext(new Vec3(look.x, look.y, look.z), new Vec3(cam.x, cam.y, cam.z), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.MISS) { Vec3 h = hit.getLocation(); cam.set(h.x, h.y, h.z).lerp(look, 0.08); }
        return new Shot(cam, rot, seated && k.way == Way.LADDER);
    }

    private static void act(ShipEntity s, LocalPlayer p, Path k, double t, Vec3 at, boolean out, double seconds, double was) {
        if (actor == null || actor.level() != p.level()) {
            actor = new RemotePlayer(p.clientLevel, p.getGameProfile());
            for (EquipmentSlot q : EquipmentSlot.values()) actor.setItemSlot(q, q.getType() == EquipmentSlot.Type.HAND ? net.minecraft.world.item.ItemStack.EMPTY : p.getItemBySlot(q));
        }
        Vector3d w = world(s, at);
        // para onde olha: escada de frente para o casco, andando para onde vai
        Vec3 dir = k.climbing(t) || k.way == Way.LADDER ? new Vec3(1, 0, 0) : k.way == Way.RAMP ? new Vec3(0, 0, -1) : t < OPEN + WALK ? new Vec3(1, 0, 0) : new Vec3(0, 0, -1);
        if (k.way == Way.LADDER && t > OPEN + WALK + k.climb + SIT * 0.5) dir = new Vec3(0, 0, -1);
        if (out && k.walking(t)) dir = dir.scale(-1);
        Vector3d f = new Quaterniond(s.rot()).transform(new Vector3d(dir.x, dir.y, dir.z));
        float yaw = (float) Math.toDegrees(Math.atan2(-f.x, f.z));
        boolean fresh = actor.getX() == 0 && actor.getZ() == 0;
        yaw = fresh ? yaw : Mth.rotLerp((float) Math.min(1, (seconds - was) * 11), actor.yBodyRot, yaw);
        actor.setPos(w.x, w.y, w.z);
        actor.setOldPosAndRot();
        actor.xo = w.x; actor.yo = w.y; actor.zo = w.z;
        actor.yBodyRot = actor.yBodyRotO = actor.yHeadRot = actor.yHeadRotO = yaw;
        actor.setYRot(yaw); actor.yRotO = yaw;
        float pitch = k.climbing(t) ? -28 : 4;
        actor.setXRot(pitch); actor.xRotO = pitch;
        // pernas e bracos seguem a distancia: um passo a cada degrau
        boolean moving = k.climbing(t) || k.walking(t);
        double stride = seconds * (k.climbing(t) ? 6.2 : 7.5);
        BoardingScene self = (BoardingScene) Boarding.script[0];
        limb(actor, moving ? (k.climbing(t) ? 0.75F : 0.9F) : 0, (float) stride);
        int n = (int) (stride / Math.PI);
        if (moving && n != self.steps) {
            self.steps = n;
            SoundEvent e = k.climbing(t) ? SoundEvents.LADDER_STEP : k.way == Way.RAMP && t > OPEN + WALK ? SoundEvents.COPPER_STEP : p.level().getBlockState(BlockPos.containing(w.x, w.y - 0.2, w.z)).getSoundType().getStepSound();
            p.level().playLocalSound(w.x, w.y, w.z, e, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 0.95F + p.getRandom().nextFloat() * 0.1F, false);
        }
        drawnAt = net.minecraft.Util.getMillis();
    }

    /** O ciclo de andar do jogo so anda por tick: leva-se ate o ponto certo de uma vez. */
    private static void limb(RemotePlayer a, float speed, float position) {
        a.walkAnimation.setSpeed(0);
        a.walkAnimation.update(0, 1);
        a.walkAnimation.setSpeed(speed);
        float gap = position / 0.6662F - a.walkAnimation.position();
        // update soma a velocidade a posicao, entao um passo grande acerta a posicao e outro devolve a velocidade
        a.walkAnimation.setSpeed(gap);
        a.walkAnimation.update(gap, 1);
        a.walkAnimation.setSpeed(speed);
    }

    private static void cue(ShipEntity s, double was, double now, double at, SoundEvent e, float volume) {
        if (was < at && now >= at) s.level().playLocalSound(s.getX(), s.getY() + s.spec().pivot(), s.getZ(), e, net.minecraft.sounds.SoundSource.NEUTRAL, volume, 1, false);
    }

    private static Vector3d world(ShipEntity s, Vec3 v) {
        return new Quaterniond(s.rot()).transform(new Vector3d(v.x, v.y - s.spec().pivot(), v.z)).add(s.getX(), s.getY() + s.spec().pivot(), s.getZ());
    }

    private static Quaterniond lookAt(Vector3d from, Vector3d to) {
        return new Quaterniond().lookAlong(to.sub(from, new Vector3d()).normalize(), new Vector3d(0, 1, 0)).conjugate();
    }

    static boolean isActor(net.minecraft.world.entity.Entity e) { return e == actor; }
    /** A cena esta passando agora. */
    static boolean playing() { return net.minecraft.Util.getMillis() - shownAt < 200; }
    private static long shownAt;

    static void draw(PoseStack ps, MultiBufferSource buf, float pt) {
        RemotePlayer a = actor;
        if (a == null || net.minecraft.Util.getMillis() - drawnAt > 300) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || a.level() != mc.level) { actor = null; return; }
        ps.pushPose();
        ps.translate(a.getX(), a.getY(), a.getZ());
        ShipDraw.drawingPilot = true;
        mc.getEntityRenderDispatcher().getRenderer(a).render(a, a.yBodyRot, 1, ps, buf, LevelRenderer.getLightColor(mc.level, BlockPos.containing(a.getX(), a.getY() + 1, a.getZ())));
        ShipDraw.drawingPilot = false;
        ps.popPose();
    }
}
