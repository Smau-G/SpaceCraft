package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * Fogo dos motores em degraus de 1/16 de bloco, somado a cena. No ar: curto, laranja, com losangos de choque.
 * No vacuo: longo, azul e aberto em sino. O tremor anda a 20 quadros por segundo, como as texturas animadas do jogo.
 */
final class Flames {
    private static final RenderType FIRE = RenderType.create("spacecraft_fire", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setCullState(RenderStateShard.NO_CULL).createCompositeState(false));
    private static final float PX = 1 / 16F;
    private static final int[] AIR = {0xFFF6D0, 0xFFD060, 0xFF9428, 0xE04A18, 0x8A2010}, VOID = {0xF0FAFF, 0xA8DCFF, 0x5AA8FF, 0x3468E8, 0x2038A0};

    /** ps nos eixos do modelo; cada lista leva do casco ate a boca do motor. */
    static void jets(PoseStack ps, MultiBufferSource buf, List<ModelPart> left, List<ModelPart> right, List<List<ModelPart>> vtol, ShipPose p) {
        VertexConsumer vc = buf.getBuffer(FIRE);
        int frame = (int) (p.seconds * 20);
        if (p.mainThrust > 0.02F) for (var path : List.of(left, right)) {
            ps.pushPose();
            for (ModelPart m : path) m.translateAndRotate(ps);
            jet(ps, vc, p.mainThrust, p.air, 4, 38, frame + (path == left ? 31 : 62));
            ps.popPose();
        }
        if (p.verticalThrust > 0.04F) for (int i = 0; i < vtol.size(); i++) {
            ps.pushPose();
            for (ModelPart m : vtol.get(i)) m.translateAndRotate(ps);
            ps.mulPose(Axis.XP.rotationDegrees(-90));
            jet(ps, vc, p.verticalThrust, p.air, 2, 18, frame + i * 17);
            ps.popPose();
        }
    }

    /** Bocais da ficha, nos eixos da nave: os principais sopram para tras, os verticais para baixo. */
    static void nozzles(PoseStack ps, MultiBufferSource buf, dev.spacecraft.ship.ShipSpec spec, ShipPose p) {
        int frame = (int) (p.seconds * 20), i = 0;
        VertexConsumer vc = buf.getBuffer(FIRE);
        if (p.mainThrust > 0.02F) for (var n : spec.main()) {
            ps.pushPose();
            ps.translate(n.x(), n.y(), n.z());
            int r = Math.max(1, Math.round(n.radius() * 16));
            jet(ps, vc, p.mainThrust, p.air, r, r * 9, frame + 31 * ++i);
            ps.popPose();
        }
        if (p.verticalThrust > 0.04F) for (var n : spec.vertical()) {
            ps.pushPose();
            ps.translate(n.x(), n.y(), n.z());
            ps.mulPose(Axis.XP.rotationDegrees(90));
            int r = Math.max(1, Math.round(n.radius() * 16));
            jet(ps, vc, p.verticalThrust, p.air, r, r * 9, frame + 17 * ++i);
            ps.popPose();
        }
    }

    /** Jato saindo para +Z; radius e length em pixels. */
    private static void jet(PoseStack ps, VertexConsumer vc, float power, float air, int radius, int length, int frame) {
        float vac = 1 - Math.min(1, air * 1.3F);
        float len = length * power * (1 + vac * 1.1F) * (0.88F + 0.24F * hash(frame));
        int step = 2, n = Math.max(2, Math.round(len / step));
        for (int layer = 0; layer < 3; layer++) {
            // 0 = miolo, 2 = franja
            float reach = layer == 0 ? 0.45F : layer == 1 ? 0.75F : 1;
            int count = Math.round(n * reach);
            for (int i = 0; i < count; i++) {
                float t = i / (float) Math.max(1, count);
                float narrow = radius * (0.45F + layer * 0.35F) * (1 - t * 0.85F), bell = radius * (0.4F + layer * 0.35F) * (1 + t * (0.25F + layer * 0.45F));
                float r = narrow + (bell - narrow) * vac * (layer == 0 ? 0.25F : 1);
                r = Math.max(1, Math.round(r * 2 + (hash(frame * 7 + i * 13 + layer * 5) - 0.5F))) / 2F;
                int tone = Math.min(4, (int) (t * 3 + layer * 0.9F));
                int c = mix(AIR[tone], VOID[tone], vac);
                float a = (layer == 0 ? 0.95F : layer == 1 ? 0.5F : 0.26F) * (1 - (vac > 0.5F ? t : t * t) * 0.95F) * Math.min(1, power * 1.6F) * (1 - vac * layer * 0.22F);
                if (air > 0.25F && layer < 2 && i % 5 == 3 && t < 0.8F) { a = Math.min(1, a * 1.7F); c = AIR[0]; r += 0.5F; }
                tube(ps, vc, r * PX, i * step * PX, (i + 1) * step * PX, c, a, i == count - 1);
            }
        }
    }

    /** Rastros de brasa que correm do nariz para tras. */
    static void plasma(PoseStack ps, MultiBufferSource buf, ShipPose p) {
        float heat = p.heat, sec = p.seconds;
        if (heat < 0.02F) return;
        VertexConsumer vc = buf.getBuffer(FIRE);
        for (int i = 0; i < 90; i++) {
            float seed = hash(i * 91), life = (sec * (2.2F + hash(i * 37)) + seed) % 1, a = (float) (hash(i * 53) * Math.PI * 2);
            float z = -3.5F + life * 9.5F, spread = 0.5F + (float) Math.sqrt(Math.max(0, life)) * 2.1F + hash(i * 71) * 0.35F;
            float x = Math.round(Math.cos(a) * spread * 16) * PX, y = Math.round(Math.sin(a) * spread * 0.7F * 16) * PX - 0.15F;
            float l = 0.5F + hash(i * 11) * 1.8F, w = i % 4 == 0 ? 2 * PX : PX;
            int c = AIR[Math.min(4, (int) (life * 4 + hash(i * 5)))];
            ps.pushPose();
            ps.translate(x, y, z);
            tube(ps, vc, w, 0, l, c, heat * (1 - life) * 0.9F, true);
            ps.popPose();
        }
        // casca incandescente em volta do nariz, em degraus
        int f = (int) (sec * 20);
        for (int i = 0; i < 7; i++) {
            float r = Math.round((5 + i * 2.6F + hash(f + i * 9)) ) * PX;
            ps.pushPose();
            ps.translate(0, -0.15F, -3.95F + i * 0.28F);
            tube(ps, vc, r, 0, 0.28F, AIR[Math.min(4, 1 + i / 2)], heat * (0.34F - i * 0.04F), i == 0);
            ps.popPose();
        }
    }

    private static void tube(PoseStack ps, VertexConsumer vc, float r, float z0, float z1, int rgb, float alpha, boolean cap) {
        int c = (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | rgb;
        var p = ps.last();
        float[][] k = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        for (int i = 0; i < 4; i++) {
            float[] a = k[i], b = k[(i + 1) % 4];
            vc.addVertex(p, a[0], a[1], z0).setColor(c);
            vc.addVertex(p, b[0], b[1], z0).setColor(c);
            vc.addVertex(p, b[0], b[1], z1).setColor(c);
            vc.addVertex(p, a[0], a[1], z1).setColor(c);
        }
        if (cap) for (float[] a : k) vc.addVertex(p, a[0], a[1], z1).setColor(c);
    }

    private static int mix(int a, int b, float t) {
        int o = 0;
        for (int s = 16; s >= 0; s -= 8) o |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return o;
    }

    private static float hash(int i) {
        i = (i ^ 61) ^ (i >>> 16); i *= 9; i ^= i >>> 4; i *= 0x27d4eb2d; i ^= i >>> 15;
        return (i & 0xFFFF) / 65535F;
    }
}
