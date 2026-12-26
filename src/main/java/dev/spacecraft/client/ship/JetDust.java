package dev.spacecraft.client.ship;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Rolo de poeira: nasce pequeno e rapido, incha ate uns 3 blocos, freia no ar e se desfaz. */
public final class JetDust extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float size;

    private JetDust(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, ColorParticleOption c, SpriteSet sprites) {
        super(l, x, y, z);
        this.sprites = sprites;
        xd = vx; yd = vy; zd = vz;
        friction = 0.9F;
        hasPhysics = true;
        lifetime = 34 + random.nextInt(34);
        size = 0.9F + random.nextFloat() * 1.1F;
        float k = 0.82F + random.nextFloat() * 0.18F;
        setColor(c.getRed() * k, c.getGreen() * k, c.getBlue() * k);
        roll = oRoll = random.nextInt(4) * Mth.HALF_PI;
        setSpriteFromAge(sprites);
    }

    private static final java.util.Map<BlockState, Integer> SOIL = new java.util.IdentityHashMap<>();

    public static int soil(BlockState b) {
        return SOIL.computeIfAbsent(b, k -> {
            var t = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(k);
            int w = t.contents().width(), h = t.contents().height(), n = w * h;
            long red = 0, green = 0, blue = 0;
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int c = t.getPixelRGBA(0, x, y);
                red += c & 255; green += c >> 8 & 255; blue += c >> 16 & 255;
            }
            return (int) (red / n) << 16 | (int) (green / n) << 8 | (int) (blue / n);
        });
    }

    @Override public void tick() {
        super.tick();
        if (removed) return;
        setSpriteFromAge(sprites);
        float t = age / (float) lifetime;
        alpha = t < 0.45F ? 0.85F : 0.85F * (1 - (t - 0.45F) / 0.55F);
    }

    @Override public float getQuadSize(float p) {
        float t = (age + p) / lifetime;
        return size * (0.3F + 0.7F * (1 - (1 - t) * (1 - t)));
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override public Particle createParticle(ColorParticleOption c, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new JetDust(l, x, y, z, vx, vy, vz, c, sprites);
        }
    }
}
