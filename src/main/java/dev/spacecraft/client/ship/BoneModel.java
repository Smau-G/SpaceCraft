package dev.spacecraft.client.ship;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * Modelo de ossos e cubos lido de JSON, 1 pixel = 1/16 de bloco, +Y para cima, nariz em -Z.
 * pivot e from sao absolutos no espaco do modelo; uv segue a caixa do ModelPart (topo, base, e a faixa de lados embaixo).
 */
public final class BoneModel {
    private record Quad(Vector3f[] at, float[] uv, Vector3f normal) {}
    public static final class Bone {
        public final String name;
        final Bone parent;
        final Vector3f pivot, base;
        final List<Quad> quads = new ArrayList<>();
        /** Animacao, em graus e pixels, somada a pose do arquivo. */
        public final Vector3f rot = new Vector3f(), move = new Vector3f();
        Bone(String name, Bone parent, Vector3f pivot, Vector3f base) { this.name = name; this.parent = parent; this.pivot = pivot; this.base = base; }

        void transform(PoseStack ps) {
            if (parent != null) parent.transform(ps);
            ps.translate((pivot.x + move.x) / 16, (pivot.y + move.y) / 16, (pivot.z + move.z) / 16);
            ps.mulPose(Axis.ZP.rotationDegrees(base.z + rot.z));
            ps.mulPose(Axis.YP.rotationDegrees(base.y + rot.y));
            ps.mulPose(Axis.XP.rotationDegrees(base.x + rot.x));
            ps.translate(-pivot.x / 16, -pivot.y / 16, -pivot.z / 16);
        }
    }

    public final Map<String, Bone> bones = new LinkedHashMap<>();

    public static BoneModel load(ResourceLocation id) {
        BoneModel m = new BoneModel();
        try (var r = Minecraft.getInstance().getResourceManager().openAsReader(id)) {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
            float tw = o.getAsJsonArray("texture").get(0).getAsFloat(), th = o.getAsJsonArray("texture").get(1).getAsFloat();
            for (var e : o.getAsJsonArray("bones")) {
                JsonObject b = e.getAsJsonObject();
                String parent = b.has("parent") && !b.get("parent").isJsonNull() ? b.get("parent").getAsString() : null;
                Bone bone = new Bone(b.get("name").getAsString(), m.bones.get(parent), vec(b.getAsJsonArray("pivot")),
                        b.has("rotation") ? vec(b.getAsJsonArray("rotation")) : new Vector3f());
                for (var c : b.getAsJsonArray("cubes")) {
                    JsonObject q = c.getAsJsonObject();
                    box(bone, vec(q.getAsJsonArray("from")), vec(q.getAsJsonArray("size")), q.getAsJsonArray("uv").get(0).getAsInt(), q.getAsJsonArray("uv").get(1).getAsInt(), tw, th);
                }
                m.bones.put(bone.name, bone);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Modelo de nave invalido: " + id, e);
        }
        return m;
    }

    private static Vector3f vec(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    private static void box(Bone b, Vector3f f, Vector3f s, int u, int v, float tw, float th) {
        float w = s.x, h = s.y, d = s.z, x0 = f.x, y0 = f.y, z0 = f.z, x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        // ordem: canto superior esquerdo, inferior esquerdo, inferior direito, superior direito, visto de fora
        face(b, u + d, v, w, d, tw, th, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(b, u + d + w, v, w, d, tw, th, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        face(b, u, v + d, d, h, tw, th, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        face(b, u + d, v + d, w, h, tw, th, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        face(b, u + d + w, v + d, d, h, tw, th, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face(b, u + 2 * d + w, v + d, w, h, tw, th, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
    }

    private static void face(Bone b, float u, float v, float w, float h, float tw, float th, float nx, float ny, float nz, float... p) {
        Vector3f[] at = new Vector3f[4];
        for (int i = 0; i < 4; i++) at[i] = new Vector3f(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).div(16);
        b.quads.add(new Quad(at, new float[] {u / tw, v / th, u / tw, (v + h) / th, (u + w) / tw, (v + h) / th, (u + w) / tw, v / th}, new Vector3f(nx, ny, nz)));
    }

    public Bone bone(String n) { return bones.get(n); }

    public void render(PoseStack ps, VertexConsumer vc, int light, Predicate<Bone> which) {
        for (Bone b : bones.values()) {
            if (b.quads.isEmpty() || !which.test(b)) continue;
            ps.pushPose();
            b.transform(ps);
            var pose = ps.last();
            for (Quad q : b.quads) for (int i = 0; i < 4; i++)
                vc.addVertex(pose, q.at[i]).setColor(-1).setUv(q.uv[i * 2], q.uv[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, q.normal.x, q.normal.y, q.normal.z);
            ps.popPose();
        }
    }

    /** Leva a pilha ate a origem do osso, com os eixos dele. */
    public void enter(PoseStack ps, String bone) {
        Bone b = bones.get(bone);
        b.transform(ps);
        ps.translate(b.pivot.x / 16, b.pivot.y / 16, b.pivot.z / 16);
    }
}
