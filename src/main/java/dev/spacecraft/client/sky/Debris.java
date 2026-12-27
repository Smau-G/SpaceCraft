package dev.spacecraft.client.sky;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Terra e folhas que se soltam do chao e sobem quando o outro mundo comeca a puxar. So imagem: nenhum bloco sai do lugar. */
final class Debris extends TerrainParticle {
    private final float spin;

    private Debris(ClientLevel l, double x, double y, double z, BlockState s, BlockPos at, double pull, RandomSource r) {
        super(l, x, y, z, 0, 0, 0, s, at);
        xd = (r.nextDouble() - 0.5) * 0.03;
        zd = (r.nextDouble() - 0.5) * 0.03;
        yd = 0.01 + 0.05 * pull * r.nextDouble();
        gravity = (float) (-0.03 - 0.10 * pull * r.nextDouble());
        friction = 0.99F;
        quadSize = (float) (0.04 + 0.13 * r.nextDouble() * r.nextDouble());
        lifetime = 90 + r.nextInt(140);
        hasPhysics = false;
        spin = (float) ((r.nextDouble() - 0.5) * 0.12);
    }

    @Override public void tick() {
        super.tick();
        oRoll = roll;
        roll += spin;
    }

    static void tick(double p) {
        double pull = Noise3.step(0.68, 1, p);
        Minecraft mc = Minecraft.getInstance();
        if (pull <= 0 || mc.level == null || mc.isPaused()) return;
        RandomSource r = mc.level.random;
        Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
        for (int i = (int) (pull * 14 + r.nextDouble()); i > 0; i--) {
            int x = (int) Math.floor(c.x + (r.nextGaussian()) * 16), z = (int) Math.floor(c.z + (r.nextGaussian()) * 16);
            BlockPos at = new BlockPos(x, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            BlockState s = mc.level.getBlockState(at);
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            mc.particleEngine.add(new Debris(mc.level, x + r.nextDouble(), at.getY() + 1.02, z + r.nextDouble(), s, at, pull, r));
        }
    }
}
