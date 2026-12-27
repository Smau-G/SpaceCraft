package dev.spacecraft.alien.client;

import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.creature.client.CreatureRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

final class AlienRenderer extends CreatureRenderer<Alien> {
    private final boolean folds;

    AlienRenderer(EntityRendererProvider.Context c, AlienModel m, float shadow, String id) {
        super(c, m, shadow, id, AlienRenderer::glow);
        folds = m instanceof TarvModel || m instanceof IxelModel;
    }

    private static float glow(Alien e, float p) {
        float t = e.tickCount + p + e.getId() * 7;
        if (e.deathTime > 0) return Math.max(0, 1 - e.deathTime / 14F) * (e.deathTime % 4 < 2 ? 1 : 0.4F);
        if (e instanceof dev.spacecraft.alien.entity.Okrun) return Mth.clamp(e.open.get(p) / 0.6F, 0, 1) * (0.86F + 0.14F * Mth.sin(t * 0.13F));   // estatua: apaga de todo
        if (e instanceof dev.spacecraft.alien.entity.Sarn s && s.cloaked()) return 0.10F + 0.08F * Mth.sin(t * 0.09F);   // so um resto de brilho no ar
        if (!e.kind().people().equals("tarv")) return 0.88F + 0.08F * Mth.sin(t * 0.21F) + 0.04F * Mth.sin(t * 0.53F);
        float base = 0.55F + 0.12F * Mth.sin(t * 0.08F) + 0.35F * Mth.clamp(e.open.get(p), 0, 1);
        if (e.state() == Alien.SHOOT) base = Math.max(base, 0.5F + 0.5F * Mth.sin(e.stateAge(p) * (0.6F + e.stateAge(p) * 0.03F)));
        return Mth.clamp(base, 0, 1);
    }

    /** Os Tarv caem dobrando os joelhos, no proprio modelo; os outros tombam de lado. */
    @Override protected float getFlipDegrees(Alien e) { return folds ? 0 : 90; }

    /** Sarn camuflado: vidro no ar, visto so de perto ou em movimento. */
    @Override
    protected net.minecraft.client.renderer.RenderType getRenderType(Alien e, boolean body, boolean ghost, boolean glowing) {
        return e instanceof dev.spacecraft.alien.entity.Sarn s && s.cloaked() ? net.minecraft.client.renderer.RenderType.itemEntityTranslucentCull(getTextureLocation(e)) : super.getRenderType(e, body, ghost, glowing);
    }

    /** O vanilla desenha com 15% de opacidade quando isBodyVisible e falso. */
    @Override protected boolean isBodyVisible(Alien e) { return !(e instanceof dev.spacecraft.alien.entity.Sarn s && s.cloaked()) && super.isBodyVisible(e); }
}
