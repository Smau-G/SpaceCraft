package dev.spacecraft.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.rift.Approach;
import dev.spacecraft.rift.Incursion.Phase;
import dev.spacecraft.rift.Incursion;
import dev.spacecraft.rift.Rift;
import dev.spacecraft.rift.RiftNet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3d;

/** A incursao vista de qualquer lugar: do chao da Terra, do chao de outro mundo e do espaco. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class Incursions {
    private static final RiftNet.State CALM = new RiftNet.State(Phase.NONE, 0, 1, 0, Approach.Fate.FROZEN, 0);
    private static RiftNet.State state = CALM;
    private static Body twin, scar;
    private static Approach.Fate painted;
    /** Tempo corrido no cliente, em ticks, entre um aviso do servidor e outro. */
    private static double elapsed, inPhase;
    private static double pulseAt = -1e9, pulseForce, shake;

    private Incursions() {}

    static { RiftNet.onState = Incursions::accept; RiftNet.onPulse = p -> pulse(p.force()); }

    static Approach.Fate fate() { return state.fate(); }

    private static void accept(RiftNet.State s) {
        boolean fresh = s.phase() != state.phase() || Math.abs(s.elapsed() - elapsed) > 400 || s.seed() != state.seed();
        state = s;
        if (fresh) { elapsed = s.elapsed(); inPhase = s.inPhase(); }
        else { elapsed += (s.elapsed() - elapsed) * 0.5; inPhase += (s.inPhase() - inPhase) * 0.5; }
        if (s.phase() != Phase.NONE && (twin == null || painted != s.fate())) {
            painted = s.fate();
            twin = Universe.twin(s.seed());
            BodyMaps.of(twin);
            BodyMaps.clouds(twin);
        }
    }

    private static void pulse(double force) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean here = mc.level.dimension() == Level.OVERWORLD;
        if (!here) return;
        pulseAt = seconds();
        pulseForce = force;
        shake = Math.max(shake, force);
        var p = mc.player;
        mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.AMBIENT, (float) (1.5 + 3 * force), 0.32F, false);
        mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_SONIC_BOOM, net.minecraft.sounds.SoundSource.AMBIENT, (float) (0.5 * force), 0.4F, false);
    }

    private static double seconds() { return net.minecraft.Util.getMillis() / 1000.0; }

    @SubscribeEvent static void left(ClientPlayerNetworkEvent.LoggingOut e) { state = CALM; elapsed = inPhase = shake = 0; twin = null; painted = null; Rift.clientProgress(0); }

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        if (Minecraft.getInstance().isPaused()) return;
        if (state.phase() == Phase.APPROACH) elapsed = Math.min(elapsed + 1, state.total());
        else if (state.phase() != Phase.NONE) inPhase++;
        shake = state.phase() == Phase.CONTACT ? Math.min(1.6, 0.5 + inPhase / 350) : shake * 0.955;
        Rift.clientProgress(state.phase() == Phase.APPROACH || state.phase() == Phase.CONTACT ? progress() : 0);
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == Level.OVERWORLD) Debris.tick(progress());
    }

    /** So para filmar: manda no quanto ja passou. */
    static double forced = -1;

    public static double progress() { return forced >= 0 ? forced : state.phase() == Phase.NONE ? 0 : state.phase() == Phase.APPROACH || state.phase() == Phase.REPEL ? elapsed / state.total() : 1; }

    /** 0 a 1 dentro da fase atual. */
    private static double part() { return Math.clamp(inPhase / (state.phase() == Phase.CONTACT ? Incursion.CONTACT_TICKS : Incursion.COLLAPSE_TICKS), 0, 1); }

    /** Segundos desde que os dois viraram uma coisa so. */
    private static double collapse() { return state.phase() == Phase.COLLAPSE ? inPhase / 20 : state.phase() == Phase.OVER ? 999 : -1; }

    /** Os corpos do sistema como estao agora. */
    static List<Body> bodies(SkyView v) {
        if (state.phase() == Phase.NONE || twin == null || v.system() != Universe.SOL) return v.system().bodies;
        List<Body> l = new ArrayList<>(v.system().bodies);
        double c = collapse();
        if (c < 0) {
            twin.pos.set(Approach.center(progress(), state.phase() == Phase.CONTACT ? 0.42 * part() * part() : 0));
            l.add(twin);
        } else {
            l.removeIf(Body::isEarth);
            // o buraco nasce onde os dois mundos se encontraram
            if (scar == null) scar = Universe.scar(70);
            scar.pos.set(Approach.earth().pos);
            if (c > 9) l.add(scar);
        }
        return l;
    }

    /** O disco do buraco novo e feito do que sobrou dos dois mundos e se espalha devagar. */
    static float diskGrowth(Body b) { return b != scar ? 1 : (float) Noise3.lerp(Noise3.step(9, 40, collapse()), 0.32, 1); }

    /** No ceu normal da Terra: o outro mundo e o ceu rachado, por cima do que o vanilla desenhou. */
    static void overVanilla(SkyView v, Matrix4f mat) {
        if (state.phase() == Phase.NONE || state.phase() == Phase.OVER || twin == null || !v.overworld()) return;
        double w = 1 - SkyViews.strength(v), p = progress();
        if (w >= 1) MapTexture.newFrame();
        SkyRenderer.begin();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        bodies(v);
        Vector3d d = new Vector3d(twin.pos).sub(v.cam()), up = new Vector3d(v.cam()).sub(Approach.earth().pos).normalize();
        double dist = Math.max(d.length(), twin.radius * 1.0005);
        SkyRenderer.Seen t = new SkyRenderer.Seen(twin, d.normalize(), dist);
        double rad = Math.asin(Math.min(1, twin.radius / dist)), high = Math.asin(Math.clamp(t.dir().dot(up), -1, 1));
        overlay(v, mat, t, up, p, rad, Noise3.step(-rad - 0.35, 0.05, high));
        if (w > 0) {
            Vector3d e = new Vector3d(Approach.earth().pos).sub(v.cam());
            double ed = Math.max(e.length(), Approach.earth().radius * 1.00001);
            SkyRenderer.Seen host = new SkyRenderer.Seen(Approach.earth(), e.normalize(), ed);
            if (rad > 0.0006) SkyRenderer.body(v, mat, t, host);
            if (rad < 0.006) SkyRenderer.dot(v, mat, t, host);
        }
        SkyRenderer.end();
    }

    private static void overlay(SkyView v, Matrix4f mat, SkyRenderer.Seen t, Vector3d up, double p, double rad, double here) {
        ShaderInstance s = SkyShaders.incursion;
        SkyRenderer.vec(s, "SisterC", t.dir());
        SkyRenderer.vec(s, "Up", up);
        s.safeGetUniform("SisterGeo").set((float) (t.dist() / twin.radius), (float) rad, (float) here, (float) (Math.floorMod(state.seed(), 97) * 0.37));
        s.safeGetUniform("Progress").set((float) p);
        s.safeGetUniform("Time").set((float) (v.seconds() % 7200));
        double flash = state.phase() == Phase.CONTACT ? Noise3.step(0.72, 0.97, part()) : 0;
        s.safeGetUniform("Pulse").set((float) (v.seconds() - pulseAt), (float) pulseForce, (float) flash, (float) Noise3.step(-0.15, 0.25, SkyViews.sunHeight(v)));
        SkyRenderer.cube(s, mat);
    }

    /** Visto do espaco: a costura de fogo onde os mundos se tocam, a luz, a implosao. */
    static void clash(SkyView v, Matrix4f mat) {
        if (state.phase() == Phase.NONE || state.phase() == Phase.OVER || twin == null || v.system() != Universe.SOL || v.overworld()) return;
        double c = collapse(), p = progress();
        if (c < 0 && p < 0.55 || c > 60) return;
        double r = twin.radius;
        Vector3d a = new Vector3d(Approach.earth().pos).sub(v.cam()).div(r), b = new Vector3d(c < 0 ? twin.pos : new Vector3d(Approach.earth().pos)).sub(v.cam()).div(r);
        ShaderInstance s = SkyShaders.clash;
        SkyRenderer.vec(s, "A", a);
        SkyRenderer.vec(s, "B", b);
        s.safeGetUniform("Stage").set((float) p, state.phase() == Phase.CONTACT ? (float) part() : c >= 0 ? 1F : 0F, (float) c, (float) (v.seconds() % 7200));
        SkyRenderer.cube(s, mat);
    }

    /** Vermelho no ar e na nevoa quando o ceu ja sangrou. */
    @SubscribeEvent static void fog(ViewportEvent.ComputeFogColor e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD || state.phase() == Phase.NONE) return;
        float k = (float) (Noise3.step(0.5, 0.97, progress()) * 0.8), l = Math.max(0.15F, Math.max(e.getRed(), e.getBlue()));
        e.setRed(Mth.lerp(k, e.getRed(), 0.46F * l));
        e.setGreen(Mth.lerp(k, e.getGreen(), 0.10F * l));
        e.setBlue(Mth.lerp(k, e.getBlue(), 0.08F * l));
        if (state.phase() == Phase.CONTACT) {
            float f = (float) Noise3.step(0.72, 0.97, part());
            e.setRed(Mth.lerp(f, e.getRed(), 1)); e.setGreen(Mth.lerp(f, e.getGreen(), 0.97F)); e.setBlue(Mth.lerp(f, e.getBlue(), 0.92F));
        }
    }

    /** A luz sobre o chao tambem muda de cor. */
    @SubscribeEvent static void tint(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || mc.level == null || mc.level.dimension() != Level.OVERWORLD || SkyShaders.tint == null) return;
        if (state.phase() == Phase.NONE || state.phase() == Phase.COLLAPSE || state.phase() == Phase.OVER) return;
        float k = (float) (Noise3.step(0.45, 0.95, progress()) * (1 - (state.phase() == Phase.CONTACT ? Noise3.step(0.6, 0.9, part()) : 0)));
        if (k <= 0) return;
        SkyRenderer.begin();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        SkyShaders.tint.safeGetUniform("Tint").set(Mth.lerp(k, 1, 0.98F), Mth.lerp(k, 1, 0.74F), Mth.lerp(k, 1, 0.68F));
        SkyRenderer.cube(SkyShaders.tint, new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix()));
        SkyRenderer.end();
    }

    @SubscribeEvent static void shake(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (shake < 0.01 || mc.level == null || mc.level.dimension() != Level.OVERWORLD) return;
        double t = seconds() * 9, k = shake * mc.options.screenEffectScale().get() * 1.5;
        e.setYaw((float) (e.getYaw() + (Noise3.value(t, 0.5, 0.5, 1) - 0.5) * k * 2));
        e.setPitch((float) (e.getPitch() + (Noise3.value(t, 5.5, 0.5, 2) - 0.5) * k * 2));
        e.setRoll((float) (e.getRoll() + (Noise3.value(t, 9.5, 0.5, 3) - 0.5) * k * 1.6));
    }
}
