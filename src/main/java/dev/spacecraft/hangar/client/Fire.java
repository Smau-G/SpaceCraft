package dev.spacecraft.hangar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.Color;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** Fogo dos motores em degraus de 1/16 de bloco. No ar, laranja com losangos de choque; no vacuo, um sino na cor das luzes da nave. */
final class Fire {
    static final RenderType FIRE = RenderType.create("spacecraft_hangar_fire", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setCullState(RenderStateShard.NO_CULL).createCompositeState(false));
    static final RenderType SOLID = RenderType.create("spacecraft_hangar_tracer", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(RenderStateShard.POSITION_COLOR_SHADER).setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY).setCullState(RenderStateShard.NO_CULL).createCompositeState(false));
    private static final float PX = 1 / 16F;
    private static final int[] AIR = {0xFFF6D0, 0xFFD060, 0xFF9428, 0xE04A18, 0x8A2010}, ION = {0xF0FAFF, 0xA8DCFF, 0x5AA8FF, 0x3468E8, 0x2038A0};

    /** meta.jets: [x, y, z da boca, raio, "tipo"?]; meta.lift: jatos para baixo, no mesmo formato. */
    static void draw(PoseStack ps, MultiBufferSource buf, ShipMesh m, ShipPose p, Color.Light tint, boolean charged) {
        if (m.meta == null) return;
        int[] cold = ION;
        if (tint != null) cold = new int[] {tint.ramp[1], tint.ramp[2], tint.ramp[3], tint.ramp[4], tint.ramp[5]};
        int frame = (int) (p.seconds * 20);
        // motor de ion queima frio ate dentro do ar
        float air = m.meta.has("ion") ? 0 : p.air;
        if (p.mainThrust > 0.02F && m.meta.has("jets")) for (JsonElement e : m.meta.getAsJsonArray("jets")) {
            JsonArray j = e.getAsJsonArray();
            if (j.size() > 4 && !m.shows(j.get(4).getAsString())) continue;
            ps.pushPose();
            if (j.size() > 4) m.follow(ps, j.get(4).getAsString());
            jet(ps, buf.getBuffer(FIRE), j, p.mainThrust, air, 3.4F, false, frame += 31, cold);
            ps.popPose();
        }
        // foguetes auxiliares: so na subida para o espaco
        float push = !charged ? 0 : Math.clamp((p.mainThrust - 1) / 0.35F, 0, 1.2F);
        if (push > 0.03F && m.meta.has("boost")) for (JsonElement e : m.meta.getAsJsonArray("boost")) {
            JsonArray j = e.getAsJsonArray();
            if (j.size() > 4 && !m.shows(j.get(4).getAsString())) continue;
            ps.pushPose();
            if (j.size() > 4) m.follow(ps, j.get(4).getAsString());
            jet(ps, buf.getBuffer(FIRE), j, push, p.air, 5.5F, false, frame += 23, AIR);
            ps.popPose();
        }
        if (p.verticalThrust > 0.04F && m.meta.has("lift")) for (JsonElement e : m.meta.getAsJsonArray("lift")) jet(ps, buf.getBuffer(FIRE), e.getAsJsonArray(), p.verticalThrust, p.air, 4.5F, true, frame += 17, cold);
    }

    private static void jet(PoseStack ps, VertexConsumer vc, JsonArray j, float power, float air, float reach, boolean down, int frame, int[] cold) {
        ps.pushPose();
        ps.translate(j.get(0).getAsFloat() * PX, j.get(1).getAsFloat() * PX, j.get(2).getAsFloat() * PX);
        if (down) ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        float radius = j.get(3).getAsFloat(), vac = 1 - Math.min(1, air * 1.3F);
        float len = radius * reach * 2.2F * power * (1 + vac * 0.8F) * (0.9F + 0.2F * hash(frame));
        int step = Math.max(2, Math.round(radius / 4)), n = Math.max(2, Math.round(len / step));
        for (int layer = 0; layer < 3; layer++) {
            int count = Math.round(n * (layer == 0 ? 0.45F : layer == 1 ? 0.75F : 1));
            for (int i = 0; i < count; i++) {
                float t = i / (float) Math.max(1, count);
                float narrow = radius * (0.45F + layer * 0.25F) * (1 - t * 0.85F), bell = radius * (0.4F + layer * 0.3F) * (1 + t * (0.15F + layer * 0.3F));
                float r = narrow + (bell - narrow) * vac * (layer == 0 ? 0.25F : 1);
                r = Math.max(1, Math.round(r * 2 + (hash(frame * 7 + i * 13 + layer * 5) - 0.5F))) / 2F;
                int tone = Math.min(4, (int) (t * 3 + layer * 0.9F)), c = mix(AIR[tone], cold[tone], vac);
                float a = (layer == 0 ? 0.95F : layer == 1 ? 0.5F : 0.26F) * (1 - (vac > 0.5F ? t : t * t) * 0.95F) * Math.min(1, power * 1.6F) * (1 - vac * layer * 0.22F);
                if (air > 0.25F && layer < 2 && i % 5 == 3 && t < 0.8F) { a = Math.min(1, a * 1.7F); c = AIR[0]; r += 0.5F; }
                tube(ps, vc, r * PX, i * step * PX, (i + 1) * step * PX, c, a, i == count - 1);
            }
        }
        ps.popPose();
    }

    private static void tube(PoseStack ps, VertexConsumer vc, float r, float z0, float z1, int rgb, float alpha, boolean cap) {
        int c = (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | rgb;
        var p = ps.last();
        // oito lados: redondo o bastante sem perder o jeito de pixel
        float k = r * 0.5F;
        float[][] v = {{-k, -r}, {k, -r}, {r, -k}, {r, k}, {k, r}, {-k, r}, {-r, k}, {-r, -k}};
        for (int i = 0; i < 8; i++) {
            float[] a = v[i], b = v[(i + 1) % 8];
            vc.addVertex(p, a[0], a[1], z0).setColor(c);
            vc.addVertex(p, b[0], b[1], z0).setColor(c);
            vc.addVertex(p, b[0], b[1], z1).setColor(c);
            vc.addVertex(p, a[0], a[1], z1).setColor(c);
        }
        if (cap) for (int[] q : new int[][] {{0, 1, 2, 7}, {7, 2, 3, 6}, {6, 3, 4, 5}}) for (int i : q) vc.addVertex(p, v[i][0], v[i][1], z1).setColor(c);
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
