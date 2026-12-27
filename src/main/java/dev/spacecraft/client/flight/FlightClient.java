package dev.spacecraft.client.flight;

import com.mojang.logging.LogUtils;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.client.sky.SkyView;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.ship.ShipSpec;
import dev.spacecraft.ship.ShipEntity.Phase;
import dev.spacecraft.world.ModWorld;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * Voo da nave que o jogador local pilota. Vive fora do nivel e da entidade de proposito: na travessia o jogo joga fora os
 * dois e cria outros, e a nave, a camera e o som continuam daqui sem perceber. A fisica anda por quadro, nao por tick.
 * Posicoes em coordenadas do nivel atual; velocidades em blocos por segundo do nivel atual.
 */
public final class FlightClient {
    private static final Logger LOG = LogUtils.getLogger();
    /** Velocidade de cruzeiro no espaco, em u/s, e o equivalente no alto da atmosfera, em blocos/s. */
    private static final double CEILING = 345;

    private static FlightClient instance;
    private static Net.Arm arm;
    private static long armExpires;

    public static FlightClient get() { return instance; }
    /** Ha uma travessia combinada com o servidor; vence em 10 s para uma falha nao prender o jogo sem telas. */
    public static boolean armed() { return dev.spacecraft.habitat.client.HabitatClient.armed() || arm != null && instance != null && Util.getMillis() < armExpires; }
    static void arm(Net.Arm a) { arm = a; armExpires = Util.getMillis() + 10_000; }
    static void correct(Net.Correct c) {
        if (instance == null) return;
        instance.pos.set(c.pos().x, c.pos().y, c.pos().z);
        instance.vel.zero();
    }

    /** Comandos do piloto. As cenas de teste trocam por um roteiro. */
    public static class Controls {
        public double throttle, roll;
        public boolean up, down;

        public void read(Minecraft mc) {
            boolean open = mc.screen != null;
            var o = mc.options;
            throttle = open ? 0 : (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
            roll = open ? 0 : (o.keyRight.isDown() ? 1 : 0) - (o.keyLeft.isDown() ? 1 : 0);
            // um toque mais curto que um quadro nao aparece em isDown, so na fila de cliques
            boolean tap = false;
            while (o.keyJump.consumeClick()) tap = true;
            up = !open && (tap || o.keyJump.isDown());
            down = !open && o.keySprint.isDown();
        }
    }

    private final Minecraft mc = Minecraft.getInstance();
    public Controls controls = new Controls();
    int shipId;
    private double lostFor;
    private final CameraType cameraBefore;

    public final Vector3d pos = new Vector3d(), vel = new Vector3d();
    public final Quaterniond rot = new Quaterniond(), aim = new Quaterniond();
    private final Vector3d spin = new Vector3d(), slowVel = new Vector3d();
    private final Quaterniond camRot = new Quaterniond();
    public double throttle, boost;
    public Phase phase = Phase.PARKED;
    private double phaseTime, holdUp;
    private boolean upReleased = true;
    public double heat, gear = 1, squash, squashVel, main, vertical, shake, lookYaw, lookPitch, camDist = 11, bank, fov;
    /** Combate levanta a camera para a propria nave nao tapar o alvo. */
    public double lift;
    public boolean waitingGround;
    private double clock = Double.NaN, clockHold;
    public double seconds;
    /** Deslocamento em relacao a longitude 0 da Terra enquanto a nave esta no Overworld; some aos poucos na descida. */
    private double earthDx, earthDz, earthFade = 1;
    private boolean jumped, crossed;
    private int swapAsk;
    private double enter;
    private final Vector3d enterPos = new Vector3d();
    private final Quaterniond enterRot = new Quaterniond();
    private final Vector3d camPos = new Vector3d(), camOffset = new Vector3d();
    private final FlightSounds sound = new FlightSounds();

    /** Ficha e pecas da ultima vez que a entidade existiu: na travessia ela some por alguns quadros. */
    ShipSpec spec;
    CompoundTag parts;
    public double fuel;

    private FlightClient(ShipEntity s) {
        know(s);
        shipId = s.getId();
        pos.set(s.getX(), s.getY(), s.getZ());
        rot.set(s.rot());
        phase = s.phase();
        gear = s.engine().z;
        main = s.engine().x;
        vertical = s.engine().y;
        throttle = phase == Phase.FLIGHT ? Math.min(1, main) : 0;
        aim.set(phase == Phase.FLIGHT ? rot : level(rot));
        camRot.set(aim);
        vel.set(s.getDeltaMovement().x, s.getDeltaMovement().y, s.getDeltaMovement().z).mul(20);
        slowVel.set(vel);
        var c = mc.gameRenderer.getMainCamera();
        enterPos.set(c.getPosition().x, c.getPosition().y, c.getPosition().z);
        enterRot.set(c.rotation());
        cameraBefore = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        while (mc.options.keyJump.consumeClick()) { } // pulos de antes de embarcar
        if (overworld()) { earthDx = 0; earthDz = 0; }
    }

    private void know(ShipEntity s) { spec = s.spec(); parts = s.parts(); fuel = s.fuel(); }

    // ---------------------------------------------------------------- ciclo de vida

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { stop(); return; }
        ShipEntity ship = p.getVehicle() instanceof ShipEntity s ? s : null;
        if (instance == null) {
            if (ship == null) return;
            instance = new FlightClient(ship);
        }
        FlightClient f = instance;
        if (ship != null) {
            if (f.lostFor > 0) LOG.debug("nave de volta depois de {} s", f.lostFor);
            f.shipId = ship.getId();
            f.know(ship);
            f.lostFor = 0;
            if (f.crossed) { arm = null; f.crossed = false; }
        } else {
            f.lostFor += 0.05;
            if (!armed() && f.phase == Phase.PARKED || f.lostFor > 4) { stop(); return; }
        }
        f.tickShip(ship);
    }

    static void stop() {
        if (instance == null) return;
        FlightClient f = instance;
        instance = null;
        f.sound.end();
        WarpClient.stop();
        f.mc.options.setCameraType(f.cameraBefore);
        if (f.mc.player != null) {
            Vector3d d = f.aim.transform(new Vector3d(0, 0, -1));
            f.mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            f.mc.player.setXRot(0);
            f.mc.player.yRotO = f.mc.player.getYRot();
            f.mc.player.xRotO = 0;
        }
    }

    private void tickShip(ShipEntity s) {
        sound.tick(this);
        LocalPlayer p = mc.player;
        // o corpo do piloto e desenhado no referencial da nave, onde -Z e a frente
        p.setYRot(180); p.yRotO = 180; p.yBodyRot = 180; p.yBodyRotO = 180; p.yHeadRot = 180; p.yHeadRotO = 180;
        p.setXRot(0); p.xRotO = 0;
        if (s == null) return;
        if (rider) { s.positionRider(p); return; }
        while (Keys.STAR_CHART.consumeClick()) if (mc.screen == null && !WarpClient.busy()) mc.setScreen(new StarChart());
        apply(s);
        s.positionRider(p);
        PacketDistributor.sendToServer(new Net.State(shipId, new Vec3(pos.x, pos.y, pos.z), new Quaternionf(rot), new Vec3(vel.x, vel.y, vel.z),
                (byte) phase.ordinal(), (float) main, (float) vertical, (float) gear, (float) heat, jumped));
        jumped = false;
        askSwap();
    }

    private void apply(ShipEntity s) {
        s.setPos(pos.x, pos.y, pos.z);
        s.setRot(new Quaternionf(rot));
        s.setEngine((float) main, (float) vertical, (float) gear);
        s.setHeat((float) heat);
        s.setPhase(phase);
    }

    boolean isLocal(ShipEntity s) { return s.getId() == shipId; }
    /** So quem pilota ignora a posicao que vem do servidor. */
    boolean steers(ShipEntity s) { return isLocal(s) && !rider; }

    // ---------------------------------------------------------------- onde estamos

    public boolean overworld() { return mc.level != null && mc.level.dimension() == Level.OVERWORLD; }
    public boolean space() { return mc.level != null && mc.level.dimension() == ModWorld.COSMOS && Universe.isSpace(pos.z); }
    /** Corpo cujo chao esta embaixo da nave; null no espaco. */
    public Body ground() { return overworld() ? earth() : mc.level.dimension() == ModWorld.COSMOS ? Universe.surfaceAt(pos.x, pos.z) : null; }
    private static Body earth() { return Universe.SOL.body("earth"); }
    public double altitude() {
        Body b = ground();
        return b == null ? Double.POSITIVE_INFINITY : pos.y - b.baseY();
    }
    /** Ponto atras dos motores principais, em blocos do mundo. */
    public Vector3d nozzle(double behind) { return rot.transform(new Vector3d(0, 0, spec.height() * 0.8 + behind)).add(pivot()); }
    /** 1 = ar da Terra ao nivel do mar, 0 = vacuo. */
    public double air() {
        Body b = ground();
        return b == null ? 0 : Math.min(1, b.pressure()) * Math.exp(-Math.max(0, altitude()) / 420);
    }
    public double clock() { return clock; }
    private Vector3d pivot() { return new Vector3d(pos.x, pos.y + spec.pivot(), pos.z); }
    private double dx(Body b) { return b.isEarth() ? earthDx * earthFade : pos.x - b.originX(); }
    private double dz(Body b) { return b.isEarth() ? earthDz * earthFade : pos.z - b.originZ(); }
    /** Pivo da nave no espaco, dos dois lados. */
    public Frames.Placed placed() {
        Body b = ground();
        return b == null ? new Frames.Placed(pivot(), new Quaterniond()) : Frames.toSpace(b, dx(b), pos.y + spec.pivot(), dz(b), clock);
    }

    private boolean chunksReady(double x, double z) {
        int cx = Mth.floor(x) >> 4, cz = Mth.floor(z) >> 4;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!mc.level.getChunkSource().hasChunk(cx + i, cz + j)) return false;
        return true;
    }

    /** Altura livre sob a nave; quando o chunk ainda nao veio, conta a partir de um teto seguro. */
    public double agl() {
        if (space()) return Double.POSITIVE_INFINITY;
        if (!chunksReady(pos.x, pos.z)) return pos.y - CEILING;
        double h = -1000;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++)
            h = Math.max(h, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(pos.x + i * spec.width() * 0.34), Mth.floor(pos.z + j * spec.width() * 0.34)));
        return pos.y - h;
    }

    // ---------------------------------------------------------------- um quadro

    void frame(double dt) {
        dt = Math.min(dt, 0.12);
        seconds += dt;
        tickClock(dt);
        WarpClient.frame(dt);
        ShipEntity s = shipEntity();
        rider = s != null ? s.pilot() != mc.player : rider;
        if (rider) follow(s, dt);
        else if (WarpClient.holds()) glide(dt);
        else {
            controls.read(mc);
            int n = Math.max(1, (int) Math.ceil(dt / 0.034));
            for (int i = 0; i < n; i++) step(dt / n);
        }
        fadeEarth();
        camera(dt);
        choreography(dt);
    }

    /** Na dobra a nave vai em frente sozinha; quem corre e o tunel. */
    private void glide(double dt) {
        while (Keys.STAR_CHART.consumeClick()) { }
        vel.mul(Math.exp(-dt * (WarpClient.inside() ? 3 : 0.4)));
        slowVel.set(vel);
        aim.set(rot);
        main += (1 - main) * Math.min(1, dt * 3);
        camRot.slerp(rot, 1 - Math.exp(-dt * 3));
        move(dt);
    }

    /** Chegada da dobra, com o tunel ainda fechado. */
    void arrive(Vector3d p, Vector3d look) {
        pos.set(p).sub(0, spec.pivot(), 0);
        Quaterniond q = new Quaterniond().lookAlong(look, new Vector3d(0, 1, 0)).conjugate();
        Quaterniond d = new Quaterniond(q).mul(rot.conjugate(new Quaterniond()));
        camRot.premul(d); enterRot.premul(d);
        rot.set(q); aim.set(q);
        rot.transform(vel.set(0, 0, -16));
        slowVel.set(vel);
        throttle = 0.35;
        jumped = true;
    }

    /** Passageiro: a nave vem do servidor e aqui so se assiste. */
    private boolean rider;

    private void follow(ShipEntity s, double dt) {
        if (s == null) return;
        Vector3d to = new Vector3d(s.at().x, s.at().y, s.at().z);
        vel.set(s.getDeltaMovement().x, s.getDeltaMovement().y, s.getDeltaMovement().z).mul(20);
        double k = 1 - Math.exp(-dt * 12);
        if (pos.distance(to) > 60) { pos.set(to); rot.set(s.rot()); }
        else { pos.fma(dt, vel); pos.lerp(to, k); rot.slerp(new Quaterniond(s.rot()), k).normalize(); }
        aim.set(rot);
        if (phase != s.phase()) go(s.phase());
        phaseTime += dt;
        main = s.engine().x; vertical = s.engine().y; gear = s.engine().z; heat = s.heat();
        if (phase == Phase.PARKED) leave(mc.screen == null && mc.options.keyShift.isDown());
    }

    private void tickClock(double dt) {
        double target = mc.level.getDayTime();
        if (Double.isNaN(clock)) clock = target;
        clock += dt * 20;
        clockHold = Math.max(0, clockHold - dt);
        double e = target - clock;
        if (Math.abs(e) > 100) { if (clockHold == 0) clock = target; }
        else clock += e * Math.min(1, dt * 0.5);
    }

    private void step(double dt) {
        phaseTime += dt;
        Body body = ground();
        boolean space = space();
        double alt = altitude(), agl = agl();
        // 1 perto do chao, 0 no alto: quanto o horizonte puxa a nave para nivelar
        double grip = body == null ? 0 : 1 - smooth(500, 1050, alt);

        // tanque seco: os motores calam, no espaco a nave segue no embalo e no ar ela cai
        ShipEntity me = shipEntity();
        boolean dry = fuel <= 0 && !mc.player.getAbilities().instabuild || me != null && dev.spacecraft.ship.ShipHooks.broken.test(me);
        holdUp = controls.up && !dry ? holdUp + dt : 0;
        if (!controls.up) upReleased = true;
        switch (phase) {
            case PARKED -> {
                // largada no espaco nao tem do que decolar: basta sentar
                if (space) { go(Phase.FLIGHT); break; }
                // parada sem chao embaixo: com motor ela paira, apagada ela cai
                if (agl > 3 && phaseTime > 0.5 && chunksReady(pos.x, pos.z)) { go(Phase.FLIGHT); break; }
                throttle = 0;
                vel.zero();
                if (leave(mc.screen == null && mc.options.keyShift.isDown())) break;
                if (controls.up && !dry && upReleased && mc.player.getVehicle() instanceof ShipEntity) {
                    go(Phase.IGNITION);
                    upReleased = false;
                    sound.play(spec.sound() + ".canopy_close", 0.7);
                    sound.play(spec.sound() + ".startup", 0.8);
                }
            }
            case IGNITION -> {
                vel.zero();
                if (phaseTime >= spec.ignite() && phaseTime - dt < spec.ignite()) sound.play(spec.sound() + ".ignition", 1);
                if (phaseTime > spec.ignite() + 1.6) go(Phase.LIFTOFF);
            }
            case LIFTOFF -> { if (agl > 13 && phaseTime > 1.5) go(Phase.FLIGHT); }
            case FLIGHT -> { }
        }

        // ---- subida orbital: segurar o botao de subir
        boolean climb = phase == Phase.FLIGHT && !space && holdUp > 0.45 && !spec.aircraft();
        boost = approach(boost, climb ? 1 : 0, dt * (climb ? 0.6 : 1.2));
        if (climb) {
            throttle = approach(throttle, 1, dt * 0.8);
            Vector3d f = aim.transform(new Vector3d(0, 0, -1));
            double want = Math.toRadians(68), pitch = Math.asin(Math.clamp(f.y, -1, 1));
            aim.rotateX(Math.clamp(want - pitch, -1, 1) * Math.min(1, dt * 1.1 * boost));
        } else if (phase == Phase.FLIGHT) throttle = Math.clamp(throttle + controls.throttle * dt * 0.55, 0, 1);

        if (dry) throttle = 0;

        // ---- mira: nivela perto do chao, A e D giram
        if (space) aim.rotateZ(-controls.roll * dt * 1.4);
        else aim.rotateY(-controls.roll * dt * 1.1 * Math.max(grip, 0.3));
        if (grip > 0) {
            Vector3d right = aim.transform(new Vector3d(1, 0, 0)), f = aim.transform(new Vector3d(0, 0, -1));
            double flat = Math.sqrt(Math.max(0, 1 - f.y * f.y));
            Vector3d up = aim.transform(new Vector3d(0, 1, 0));
            aim.rotateZ(-Math.atan2(right.y, Math.max(up.y, -0.2)) * Math.min(1, dt * 5 * grip * flat));
        }
        boolean settle = phase == Phase.FLIGHT && !space && controls.down && agl < 70;
        if (settle) {
            throttle = approach(throttle, 0, dt * 0.9);
            Vector3d f = aim.transform(new Vector3d(0, 0, -1));
            aim.rotateX(-Math.asin(Math.clamp(f.y, -1, 1)) * Math.min(1, dt * 1.6));
        }
        aim.normalize();

        // ---- a nave persegue a mira com inercia e inclina nas curvas
        if (phase == Phase.FLIGHT || phase == Phase.LIFTOFF && agl > 4) {
            Quaterniond inv = rot.conjugate(new Quaterniond());
            // o desvio e medido no referencial da mira: medido na nave ja inclinada, a inclinacao realimentava a si mesma e ela balancava
            Vector3d local = aim.conjugate(new Quaterniond()).transform(rot.transform(new Vector3d(0, 0, -1)));
            local.x = -local.x;
            double speed = vel.length() / (space ? spec.cruise() : spec.highSpeed());
            double bankTo = Math.clamp(Math.atan2(local.x, -local.z) * 1.5, -1, 1) * (0.25 + (space ? 0.75 : 0.65) * Math.min(1, speed * 3));
            bank += (bankTo - bank) * (1 - Math.exp(-dt * 2.6));
            Vector3d t = toAxis(inv.mul(new Quaterniond(aim).rotateZ(-bank)));
            // 2,2 e 9 dao amortecimento critico: a nave chega na mira e para, sem passar do ponto e voltar
            double authority = phase == Phase.LIFTOFF ? 0.6 : 2.2;
            t.mul(authority * spec.turn());
            if (t.length() > 1.9 * spec.turn()) t.normalize(1.9 * spec.turn());
            spin.lerp(t, 1 - Math.exp(-dt * 9 * spec.turn()));
        } else spin.mul(Math.max(0, 1 - dt * 6));
        double w = spin.length() * dt;
        if (w > 1e-9) rot.rotateAxis(w, new Vector3d(spin).normalize()).normalize();

        // ---- velocidade
        Vector3d fwd = rot.transform(new Vector3d(0, 0, -1)), target = new Vector3d();
        double rate = 0.9;
        waitingGround = false;
        if (space) {
            fwd.mul(throttle * spec.cruise(), target);
            target.add(rot.transform(new Vector3d(0, 1, 0)).mul(5 * ((controls.up ? 1 : 0) - (controls.down ? 1 : 0))));
            rate = 0.8;
        } else if (phase == Phase.LIFTOFF) {
            target.set(0, 1.5 + 8.5 * smooth(0, 1.8, phaseTime), 0);
            rate = 2;
        } else if (phase == Phase.FLIGHT) {
            double top = spec.lowSpeed() + (spec.highSpeed() - spec.lowSpeed()) * Math.max(smooth(200, 1100, alt), boost * 0.22 + boost * 0.78 * smooth(250, 1150, alt));
            fwd.mul(throttle * top, target);
            if (controls.up && boost < 0.3) target.y += 12 * (1 - boost / 0.3);
            if (controls.down) target.y -= settle || agl < 70 ? Math.clamp(agl * 0.42, 1.6, 22) : Math.min(70, 22 + (agl - 70) * 0.12);
            if (grip > 0.5 && agl < 1.5 && !controls.down) target.y = Math.max(target.y, 1.5);
        }
        if (dry && (phase == Phase.FLIGHT || phase == Phase.LIFTOFF)) {
            if (space) avoidBodies(dt);
            else {
                vel.y -= 9.8 * body.gravity() * dt;
                double drag = Math.exp(-dt * 0.08 * air());
                vel.x *= drag; vel.z *= drag; vel.y = Math.max(vel.y, -90);
                if (!chunksReady(pos.x, pos.z)) guardGround(dt, agl);
            }
            move(dt);
        } else if (phase == Phase.FLIGHT || phase == Phase.LIFTOFF) {
            if (spec.aircraft() && !space) target.y = Math.min(target.y, (spec.ceiling() - alt) * 0.5);
            // frear nao depende de empuxo: os motores verticais e o ar ajudam
            vel.lerp(target, 1 - Math.exp(-dt * rate * (target.lengthSquared() > vel.lengthSquared() ? spec.agility() : Math.max(1, spec.agility()))));
            if (space) avoidBodies(dt); else guardGround(dt, agl);
            move(dt);
        }
        if (!space && body != null) fence(body);

        if (space && phase == Phase.FLIGHT) FlightForces.apply(pivot(), vel, dt);

        // ---- aparencia
        double air = air();
        double speed = vel.length(), want;
        want = phase == Phase.FLIGHT && !dry ? throttle + boost * 0.35 : 0;
        main += (want - main) * Math.min(1, dt * 2.5);
        want = dry ? 0 : switch (phase) {
            case PARKED -> 0;
            case IGNITION -> 0.12 * smooth(2.5, 4.5, phaseTime) + 0.88 * smooth(spec.ignite() - 0.1, spec.ignite() + 1, phaseTime);
            case LIFTOFF -> 1.1;
            case FLIGHT -> space ? (controls.up ? 0.5 : 0)
                    : Math.clamp((0.35 + 0.35 * body.gravity()) * (1 - speed / 60) + (controls.up ? 0.35 : 0) + (settle ? 0.25 : 0), 0, 1.1) * (1 - boost);
        };
        vertical += (want - vertical) * Math.min(1, dt * (phase == Phase.PARKED ? 1.8 : 3.5));
        boolean gearDown = phase != Phase.FLIGHT && !(phase == Phase.LIFTOFF && agl > 6) || !space && phase == Phase.FLIGHT && agl < 40 && speed < 26 && boost < 0.1 && chunksReady(pos.x, pos.z);
        gear = approach(gear, gearDown ? 1 : 0, dt / 1.3);
        squashVel += (-squash * 130 - squashVel * 23) * dt;
        squash = Math.clamp(squash + squashVel * dt, -0.3, 1);
        double entry = body == null || vel.y > -20 ? 0 : Math.min(1, body.pressure() * 3) * smooth(60, 140, speed) * smooth(200, 420, alt) * (1 - smooth(900, 1180, alt));
        heat += (entry - heat) * Math.min(1, dt * 1.4);
        // voando, a nave fica firme: so tremem a partida dos motores, a subida orbital dentro do ar e a reentrada
        double rumble = ((phase == Phase.IGNITION ? vertical * 0.5 : phase == Phase.LIFTOFF ? 0.2 : 0) + boost * 0.18) * Math.min(1, air * 1.5) + heat * 0.6;
        shake += (rumble - shake) * Math.min(1, dt * 5);

        // ---- travessia dentro do cosmos: so contas, no mesmo quadro
        if (phase != Phase.FLIGHT) return;
        if (!space && body != null && !body.isEarth() && alt >= Frames.SWAP_ALTITUDE && vel.y > 0) { cross(body, true, body.originX(), body.originZ()); jumped = true; }
        else if (space) {
            Body b = Universe.nearest(pivot());
            if (b != null && b.landable() && !b.isEarth() && (pivot().distance(b.pos) - b.radius) * Frames.SCALE <= Frames.SWAP_DOWN) {
                cross(b, false, b.originX(), b.originZ());
                jumped = true;
            }
        }
    }

    private void go(Phase p) { phase = p; phaseTime = 0; }

    /** Overworld e cosmos sao niveis diferentes: quem troca e o servidor, a nave segue voando ate ele responder. */
    private void askSwap() {
        if (phase != Phase.FLIGHT || ++swapAsk % 4 != 0 || armed()) return;
        if (overworld() && altitude() >= Frames.SWAP_ALTITUDE && vel.y > 0)
            PacketDistributor.sendToServer(new Net.SwapRequest(shipId, true, (int) Math.round(pos.x - dx(earth())), (int) Math.round(pos.z - dz(earth()))));
        else if (space()) {
            Body b = Universe.nearest(pivot());
            if (b != null && b.isEarth() && (pivot().distance(b.pos) - b.radius) * Frames.SCALE <= Frames.SWAP_DOWN)
                PacketDistributor.sendToServer(new Net.SwapRequest(shipId, false, 0, 0));
        }
    }

    /** O nivel novo acabou de nascer, ainda sem nenhum quadro desenhado. */
    void levelChanged(LocalPlayer old, LocalPlayer now) {
        if (!armed()) { stop(); return; }
        clockHold = 2;
        crossed = true;
        // na subida a nave andou desde o pedido, entao a longitude 0 e recalculada para o ponto de agora
        if (arm.toSpace()) cross(earth(), true, pos.x - dx(earth()), pos.z - dz(earth()));
        else cross(earth(), false, arm.anchorX(), arm.anchorZ());
        now.setNoGravity(true);
        now.moveTo(pos.x, pos.y, pos.z, 180, 0);
        now.setOldPosAndRot();
        now.yBob = old.yBob; now.yBobO = old.yBobO; now.xBob = old.xBob; now.xBobO = old.xBobO;
        now.setNoGravity(false);
        now.getAbilities().flying = old.getAbilities().flying;
    }

    /** Leva posicao, orientacao e velocidade para o outro lado, em volta do pivo, sem mudar nada na imagem. */
    private void cross(Body b, boolean toSpace, double ox, double oz) {
        double ddt = 0.05;
        if (toSpace) {
            double x = pos.x - ox, z = pos.z - oz, y = pos.y + spec.pivot();
            Frames.Placed p = Frames.toSpace(b, x, y, z, clock);
            Vector3d carried = Frames.toSpace(b, x, y, z, clock + ddt * 20).pos().sub(p.pos()).div(ddt);
            pos.set(p.pos()).sub(0, spec.pivot(), 0);
            turn(p.rot(), 1 / Frames.SCALE);
            vel.add(carried);
            slowVel.add(carried);
        } else {
            Vector3d s = Frames.toSurface(b, pivot(), clock);
            Frames.Placed p = Frames.toSpace(b, s.x, s.y, s.z, clock);
            Vector3d carried = Frames.toSpace(b, s.x, s.y, s.z, clock + ddt * 20).pos().sub(p.pos()).div(ddt);
            carried.mul(1 - towed(b));
            vel.sub(carried);
            slowVel.sub(carried);
            pos.set(ox + s.x, s.y - spec.pivot(), oz + s.z);
            turn(p.rot().conjugate(new Quaterniond()), Frames.SCALE);
            if (b.isEarth()) { earthDx = s.x; earthDz = s.z; earthFade = 1; }
        }
        LOG.debug("travessia {} {}", b.id, toSpace ? "para o espaco" : "para o chao");
    }

    private void turn(Quaterniond q, double scale) {
        rot.premul(q); aim.premul(q); camRot.premul(q); enterRot.premul(q);
        q.transform(vel).mul(scale);
        q.transform(slowVel).mul(scale);
    }

    // ---------------------------------------------------------------- limites do mundo

    /** Enquanto espera o servidor abrir o ceu da Terra a nave gira junto com ela, senao o ponto de chegada foge e os chunks nunca ficam prontos. */
    private double towed(Body b) {
        return b.isEarth() ? 1 - smooth(800, 1080, (pivot().distance(b.pos) - b.radius) * Frames.SCALE) : 0;
    }

    /** Nunca encostar em chao que ainda nao chegou: a descida freia sozinha e continua quando ele aparece. */
    private void guardGround(double dt, double agl) {
        double look = Math.min(1.2, 20 / Math.max(1, vel.length()));
        boolean here = chunksReady(pos.x, pos.z), ahead = here && chunksReady(pos.x + vel.x * look, pos.z + vel.z * look);
        if (!here || !ahead) {
            double room = pos.y - CEILING, max = Math.max(0, room * 0.55);
            if (vel.y < -max) { vel.y += (-max - vel.y) * Math.min(1, dt * 8); waitingGround = room < 60; }
            if (room < 0 && !ahead) { vel.x *= Math.max(0, 1 - dt * 4); vel.z *= Math.max(0, 1 - dt * 4); waitingGround = true; }
        } else if (vel.y < 0) {
            double max = 8 + Math.max(0, agl) * 0.75;
            if (vel.y < -max) vel.y += (-max - vel.y) * Math.min(1, dt * 6);
        }
    }

    /** Nos polos o mapa plano acaba; a leste e a oeste ele da a volta. */
    private void fence(Body b) {
        if (b.isEarth()) return;
        double half = b.circumference() / 2, zEnd = half / 2 - 48, dz = pos.z - b.originZ(), dx = pos.x - b.originX();
        if (Math.abs(dz) > zEnd) { pos.z = b.originZ() + Math.signum(dz) * zEnd; if (vel.z * dz > 0) vel.z = 0; }
        if (Math.abs(dx) > half) { pos.x -= Math.signum(dx) * 2 * half; jumped = true; }
    }

    private void avoidBodies(double dt) {
        Vector3d p = pivot();
        Body b = Universe.nearest(p);
        if (b == null) return;
        double tow = towed(b);
        if (tow > 0) {
            Vector3d s = Frames.toSurface(b, p, clock);
            pos.add(Frames.toSpace(b, s.x, s.y, s.z, clock + dt * 20).pos().sub(p).mul(tow));
            p = pivot();
        }
        Vector3d out = p.sub(b.pos, new Vector3d());
        double dist = out.length(), room;
        out.div(dist);
        // a Terra espera o servidor; os corpos sem chao tem uma casca que segura a nave
        if (b.landable()) room = dist - b.radius - 650 / Frames.SCALE;
        else room = dist - b.radius * 1.06 - 6;
        double in = -vel.dot(out), max = Math.max(0, room * 0.5);
        if (in > max) vel.add(out.mul((in - max) * Math.min(1, dt * 8)));
        if (room < 0) pos.add(p.sub(b.pos, new Vector3d()).normalize().mul(-room * Math.min(1, dt * 4)));
    }

    private void move(double dt) {
        Vec3 d = new Vec3(vel.x * dt, vel.y * dt, vel.z * dt);
        double w = spec.width() / 2, h = spec.height();
        AABB box = new AABB(pos.x - w, pos.y, pos.z - w, pos.x + w, pos.y + h, pos.z + w);
        ClientLevel l = mc.level;
        Vec3 r = d;
        if (pos.y + d.y < l.getMaxBuildHeight() + 2 && pos.y > l.getMinBuildHeight() - 8) r = Entity.collideBoundingBox(shipEntity(), d, box, l, List.of());
        double swim = space() ? -1e9 : waterline(l);
        if (pos.y >= swim - 1e-6 && pos.y + r.y < swim) r = new Vec3(r.x, swim - pos.y, r.z);
        pos.add(r.x, r.y, r.z);
        boolean hitX = Math.abs(r.x - d.x) > 1e-7, hitY = Math.abs(r.y - d.y) > 1e-7, hitZ = Math.abs(r.z - d.z) > 1e-7;
        if (!hitX && !hitY && !hitZ) return;
        double impact = vel.length();
        if (hitY && d.y < 0 && !space() && (phase == Phase.FLIGHT || phaseTime > 1)) { touchDown(-vel.y, impact); return; }
        // raspa e escorrega em vez de quicar
        if (hitX) vel.x = 0;
        if (hitZ) vel.z = 0;
        if (hitY) vel.y = 0;
        if (impact > 8) PacketDistributor.sendToServer(new Net.Impact(shipId, impact, new Vec3(hitX ? -Math.signum(d.x) : 0, hitY ? -Math.signum(d.y) : 0, hitZ ? -Math.signum(d.z) : 0)));
        if (impact > 8 && !hitY) { shake = Math.min(3, shake + impact * 0.05); sound.play("ship.damage", 0.6); }
    }

    /** Altura em que a nave boia sobre agua ou lava, ou bem baixo se embaixo dela ha chao seco. */
    private double waterline(ClientLevel l) {
        int x = Mth.floor(pos.x), z = Mth.floor(pos.z);
        if (!l.hasChunk(x >> 4, z >> 4)) return -1e9;
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        return l.getFluidState(new BlockPos(x, y, z)).isEmpty() ? -1e9 : y + 1 - spec.draft();
    }

    private double scraped = -9;

    private void touchDown(double down, double speed) {
        boolean fresh = seconds - scraped > 0.6;
        if (gear < 0.5 && speed > 6) scraped = seconds;
        if (down > 14 || fresh && gear < 0.5 && speed > 6) PacketDistributor.sendToServer(new Net.Impact(shipId, Math.max(down, gear < 0.5 ? speed : 0), new Vec3(0, 1, 0)));
        if (gear < 0.5 && speed > 6) {
            // barrigada: arrasta no chao e perde velocidade em vez de estacionar sem trem
            vel.mul(fresh ? 0.7 : 0.97);
            vel.y = 0;
            if (fresh) shake = Math.min(2, shake + speed * 0.04);
            return;
        }
        if (Math.hypot(vel.x, vel.z) > 5) { vel.x *= 0.9; vel.z *= 0.9; vel.y = 0; return; }
        squashVel = Math.min(9, 2.5 + down * 1.6);
        shake = Math.min(2, 0.4 + down * 0.15);
        vel.zero();
        throttle = 0;
        boost = 0;
        upReleased = !controls.up;
        aim.set(level(rot));
        go(Phase.PARKED);
        sound.play(spec.sound() + ".touchdown", 0.5 + 0.4 * air());
        sound.play(spec.sound() + ".shutdown", 0.7);
    }

    private ShipEntity shipEntity() { return mc.level.getEntity(shipId) instanceof ShipEntity s ? s : null; }

    // ---------------------------------------------------------------- camera

    public void mouse(double dx, double dy) {
        double k = Math.toRadians(0.15);
        if (Keys.FREE_LOOK.isDown()) {
            lookYaw = Math.clamp(lookYaw - dx * k, -2.6, 2.6);
            lookPitch = Math.clamp(lookPitch - dy * k, -1.2, 1.2);
            return;
        }
        double pitch = -dy * k * 0.8;
        if (!space()) {
            double now = Math.asin(Math.clamp(aim.transform(new Vector3d(0, 0, -1)).y, -1, 1));
            pitch = Math.clamp(now + pitch, Math.min(now, -1.35), Math.max(now, 1.35)) - now;
        }
        aim.rotateY(-dx * k * 0.8).rotateX(pitch).normalize();
    }

    private void camera(double dt) {
        if (!Keys.FREE_LOOK.isDown()) { lookYaw *= Math.exp(-dt * 6); lookPitch *= Math.exp(-dt * 6); }
        camRot.slerp(aim, 1 - Math.exp(-dt * 9)).normalize();
        boolean space = space();
        double unit = space ? Frames.SCALE : 1;
        slowVel.lerp(vel, 1 - Math.exp(-dt * 1.7));
        fov += ((vel.length() * unit / spec.highSpeed()) * 11 + boost * 7 - fov) * Math.min(1, dt * 2.5);

        double s = shake * 0.035, t = seconds;
        double sx = (Math.sin(t * 47) + Math.sin(t * 31.7 + 1)) * s, sy = (Math.sin(t * 53 + 2) + Math.sin(t * 28.3)) * s;
        Vector3d pivot = pivot();
        cameraRot.set(cockpit() ? rot : camRot);
        if (!cockpit()) panorama(dt);
        cameraRot.rotateY(lookYaw).rotateX(lookPitch);
        if (cockpit()) {
            rot.transform(new Vector3d(spec.eyeX() + sx * 0.3, spec.eyeY() + sy * 0.3, spec.eyeZ()), camOffset);
        } else {
            // a camera fica para tras quando a nave arranca e passa do ponto quando ela freia
            Vector3d lag = new Vector3d(slowVel).sub(vel).mul(unit * 0.07);
            lag.y *= 0.35;
            if (lag.length() > 5) lag.normalize(5);
            double want = spec.camera() * (phase == Phase.PARKED ? 0.86 : 1) + boost * 2.5;
            cameraRot.transform(new Vector3d(sx, spec.camera() * (0.245 + lift) + sy, want), camOffset).add(lag);
            double len = camOffset.length();
            Vec3 a = new Vec3(pivot.x, pivot.y + 0.6, pivot.z);
            HitResult hit = mc.level.clip(new ClipContext(a, new Vec3(pivot.x + camOffset.x, pivot.y + camOffset.y, pivot.z + camOffset.z),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
            double free = hit.getType() == HitResult.Type.MISS ? len : Math.max(2.5, hit.getLocation().distanceTo(a) - 0.4);
            camDist = free < camDist ? free : camDist + (Math.min(free, 160) - camDist) * Math.min(1, dt * 3);
            if (camDist < len) camOffset.mul(camDist / len);
        }
        cameraRot.rotateZ(sx * 0.12);
        pivot.add(camOffset, camPos);
        if (enter < 1) {
            enter = Math.min(1, enter + dt / 0.8);
            double k = smooth(0, 1, enter);
            enterPos.lerp(camPos, k, camPos);
            Quaterniond q = new Quaterniond(enterRot).slerp(cameraRot, k);
            cameraRot.set(q);
            camPos.sub(pivot(), camOffset);
        }
    }

    private double tilt;
    private final Quaterniond cameraRot = new Quaterniond();

    /** Na subida e na descida a camera olha a nave por cima, com o horizonte no quadro: e ai que se ve o mundo virar esfera. */
    private void panorama(double dt) {
        Body b = ground();
        double alt = altitude(), want = 0;
        boolean climb = boost > 0.25 && alt > 40, sink = b != null && vel.y < -6 && alt > 60;
        if (b != null && (climb || sink)) {
            double pitch = Math.asin(Math.clamp(camRot.transform(new Vector3d(0, 0, -1)).y, -1, 1));
            // quanto mais alto, mais baixo fica o horizonte visto da nave
            double r = b.surfaceRadius(), horizon = -Math.acos(r / (r + Math.max(1, alt)));
            want = Math.min(0, (climb ? horizon - 0.12 : Math.max(-1.0, horizon - 0.3)) - pitch);
        }
        double k = 1 - Math.exp(-dt * (want == 0 ? 0.55 : 1.2));
        tilt += (want - tilt) * k;
        cameraRot.rotateX(tilt);
    }
    public boolean cockpit() { return mc.options.getCameraType().isFirstPerson(); }
    public Quaternionf cameraRotation() { return new Quaternionf(cameraRot); }
    public Vec3 cameraPosition() { return new Vec3(camPos.x, camPos.y, camPos.z); }

    /**
     * O que o ceu desenha. A distancia da camera ate a nave conta como blocos de chao dos dois lados; senao, ao trocar,
     * o planeta daria um pulo do tamanho dessa distancia vezes a escala.
     */
    public SkyView skyView() {
        Body b = ground();
        Frames.Placed p = placed();
        Vector3d off = new Vector3d(camOffset).div(Frames.SCALE);
        if (b != null) p.rot().transform(off);
        double alt = b == null ? Double.POSITIVE_INFINITY : camPos.y - b.baseY();
        return new SkyView(off.add(p.pos()), p.rot().conjugate(new Quaterniond()), Universe.systemAt(p.pos().x, p.pos().z), b, alt, clock, seconds, overworld());
    }

    // ---------------------------------------------------------------- entrar e sair

    private double boarding, leaving = -1;
    private Boarding.Shot shot;
    private ShipPose posed;

    /** Verdadeiro enquanto a saida esta acontecendo. */
    private boolean leave(boolean asked) {
        if (leaving < 0 && asked) leaving = 0;
        return leaving >= 0;
    }

    private void choreography(double dt) {
        Boarding b = Boarding.script[0];
        ShipEntity s = shipEntity();
        shot = null;
        posed = null;
        if (leaving >= 0) {
            ShipPose p = still();
            shot = b == null || s == null ? null : b.exit(s, mc.player, leaving, p);
            if (shot != null) posed = p;
            // sem resposta em 2 s pede de novo
            else if (left < 0 || leaving - left > 2) { left = leaving; PacketDistributor.sendToServer(new Net.Leave(shipId)); }
            leaving += dt;
        } else if (b != null && s != null && boarding >= 0) {
            ShipPose p = still();
            shot = phase == Phase.PARKED ? b.enter(s, mc.player, boarding, p) : null;
            if (shot != null) { posed = p; boarding += dt; } else boarding = -1;
        }
        if (shot != null) {
            cameraRot.set(shot.rotation());
            camPos.set(shot.camera());
            camPos.sub(pivot(), camOffset);
            enter = 1;
        }
    }
    private double left = -1;
    /** Falso enquanto o corpo do jogador e desenhado pela animacao, fora do assento. */
    boolean seated() { return shot == null || shot.pilot(); }

    public ShipPose pose() { return posed != null ? posed : still(); }

    private ShipPose still() {
        ShipPose o = new ShipPose();
        Body b = ground();
        o.mainThrust = (float) main;
        o.verticalThrust = (float) vertical;
        o.gear = (float) gear;
        o.gearSquash = (float) Math.max(0, squash);
        o.pitch = (float) Math.clamp(spin.x, -1, 1);
        o.yaw = (float) Math.clamp(-spin.y, -1, 1);
        o.roll = (float) Math.clamp(-spin.z, -1, 1);
        o.canopy = 1;
        o.heat = (float) heat;
        o.air = b == null ? 0 : (float) (Math.min(1, b.pressure()) * Math.exp(-Math.max(0, altitude()) / 420));
        o.seconds = (float) (seconds % 3600);
        o.lights = phase != Phase.PARKED || vertical > 0.02;
        return o;
    }

    private void fadeEarth() {
        // na descida, a longitude de chegada vira aos poucos a longitude 0, que e onde o relogio do Overworld manda no Sol
        if (overworld()) earthFade = Math.min(earthFade, smooth(250, Frames.SWAP_DOWN - 60, altitude()));
    }

    // ---------------------------------------------------------------- contas

    static double smooth(double a, double b, double x) {
        double t = Math.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double approach(double v, double to, double step) { return v < to ? Math.min(to, v + step) : Math.max(to, v - step); }

    /** Mesma proa, sem inclinacao. */
    private static Quaterniond level(Quaterniond q) {
        Vector3d f = q.transform(new Vector3d(0, 0, -1));
        return new Quaterniond().rotationY(Math.atan2(-f.x, -f.z));
    }

    /** Rotacao como eixo vezes angulo, pelo caminho curto. */
    private static Vector3d toAxis(Quaterniond q) {
        double s = q.w < 0 ? -1 : 1, v = Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z);
        if (v < 1e-9) return new Vector3d();
        double a = 2 * Math.atan2(v, q.w * s);
        return new Vector3d(q.x, q.y, q.z).mul(s * a / v);
    }
}
