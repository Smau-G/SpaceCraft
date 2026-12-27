package dev.spacecraft.hangar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Nave feita pelo vox.py: ossos com retangulos de pixels. Eixos da nave: +X direita, +Y teto, -Z nariz, em pixels.
 * Uma malha serve a todas as naves do mesmo tipo; quem anima chama {@link #reset()} e mexe nos ossos antes de desenhar.
 */
public final class ShipMesh {
    private static final float PX = 1 / 16F, RAD = (float) (Math.PI / 180);
    /** Cada retangulo cresce um fio para os lados: sem isso aparecem furinhos de luz entre vizinhos. */
    private static final float GROW = 0.012F;
    // normal, para a direita, para baixo; mesma ordem do vox.py
    private static final float[][] FACE = {{0, 1, 0, 1, 0, 0, 0, 0, 1}, {0, -1, 0, 1, 0, 0, 0, 0, -1}, {1, 0, 0, 0, 0, -1, 0, -1, 0},
            {-1, 0, 0, 0, 0, 1, 0, -1, 0}, {0, 0, -1, -1, 0, 0, 0, -1, 0}, {0, 0, 1, 1, 0, 0, 0, -1, 0}};

    public static final class Bone {
        public final String name, group;
        final Bone parent;
        final float px, py, pz, rx, ry, rz;
        /** Animacao: soma ao repouso. Graus e pixels. */
        public float xRot, yRot, zRot, x, y, z, scale = 1;
        public boolean visible = true;
        final short[] solid, glass;
        private final Matrix4f at = new Matrix4f(), rest = new Matrix4f();
        private boolean shown;

        Bone(JsonObject o, Bone parent) {
            name = o.get("name").getAsString();
            group = o.get("group").getAsString();
            this.parent = parent;
            JsonArray p = o.getAsJsonArray("pivot"), r = o.getAsJsonArray("rot"), q = o.getAsJsonArray("q");
            px = p.get(0).getAsFloat(); py = p.get(1).getAsFloat(); pz = p.get(2).getAsFloat();
            rx = r.get(0).getAsFloat(); ry = r.get(1).getAsFloat(); rz = r.get(2).getAsFloat();
            if (parent != null) rest.set(parent.rest);
            // pontos dos jatos sao dados como no vox.py, antes de girar os ossos
            rest.translate(px, py, pz);
            int g = 0;
            for (int i = 0; i < q.size(); i += 8) if ((q.get(i).getAsInt() & 8) != 0) g++;
            glass = new short[g * 8];
            solid = new short[q.size() - g * 8];
            int a = 0, b = 0;
            for (int i = 0; i < q.size(); i += 8) {
                boolean gl = (q.get(i).getAsInt() & 8) != 0;
                for (int k = 0; k < 8; k++) {
                    short v = (short) (q.get(i + k).getAsInt() - (k == 0 && gl ? 8 : 0));
                    if (gl) glass[a++] = v; else solid[b++] = v;
                }
            }
        }

        private void pose() {
            if (parent == null) at.identity(); else at.set(parent.at);
            shown = visible && (parent == null || parent.shown);
            at.translate(px + x, py + y, pz + z);
            if (rx + xRot != 0 || ry + yRot != 0 || rz + zRot != 0) at.rotateZYX((rz + zRot) * RAD, (ry + yRot) * RAD, (rx + xRot) * RAD);
            if (scale != 1) at.scale(scale);
        }
    }

    public final Map<String, Bone> bones = new LinkedHashMap<>();
    public final int width, height;
    public final JsonObject meta;

    private ShipMesh(JsonObject o) {
        width = o.getAsJsonArray("texture").get(0).getAsInt();
        height = o.getAsJsonArray("texture").get(1).getAsInt();
        meta = o.getAsJsonObject("meta");
        for (JsonElement e : o.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            Bone n = new Bone(b, b.get("parent").isJsonNull() ? null : bones.get(b.get("parent").getAsString()));
            bones.put(n.name, n);
        }
    }

    private static final Map<String, ShipMesh> CACHE = new HashMap<>();
    public static void clear() { CACHE.clear(); }
    public static ShipMesh of(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(ResourceLocation.fromNamespaceAndPath("spacecraft", "ships/" + k + ".mesh.json"))) {
                return new ShipMesh(JsonParser.parseReader(r).getAsJsonObject());
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    /** Centro x, y, z e maior lado, em blocos, na pose atual. */
    static float[] bounds(java.util.List<ShipMesh> all) {
        float[] lo = {1e9F, 1e9F, 1e9F}, hi = {-1e9F, -1e9F, -1e9F};
        Vector3f v = new Vector3f();
        for (ShipMesh m : all) for (Bone b : m.bones.values()) if (b.shown) for (short[] f : new short[][] {b.solid, b.glass}) for (int i = 0; i < f.length; i += 8) {
            float[] d = FACE[f[i] & 7];
            for (int c = 0; c < 2; c++) {
                b.at.transformPosition(v.set(f[i + 1] / 4F + c * (d[3] * f[i + 4] + d[6] * f[i + 5]), f[i + 2] / 4F + c * (d[4] * f[i + 4] + d[7] * f[i + 5]), f[i + 3] / 4F + c * (d[5] * f[i + 4] + d[8] * f[i + 5])));
                for (int a = 0; a < 3; a++) { lo[a] = Math.min(lo[a], v.get(a)); hi[a] = Math.max(hi[a], v.get(a)); }
            }
        }
        float x = hi[0] - lo[0], y = hi[1] - lo[1], z = hi[2] - lo[2];
        return new float[] {(lo[0] + hi[0]) / 2 * PX, (lo[1] + hi[1]) / 2 * PX, (lo[2] + hi[2]) / 2 * PX, Math.max(y, (float) Math.hypot(x, z) * 0.9F) * PX};
    }

    /** Osso pelo nome, ou null: naves sem aquela parte simplesmente nao a animam. */
    public Bone bone(String name) { return bones.get(name); }

    public ShipMesh reset() {
        for (Bone b : bones.values()) { b.xRot = b.yRot = b.zRot = b.x = b.y = b.z = 0; b.scale = 1; b.visible = true; }
        return this;
    }

    /** Fecha a pose do quadro. Chamar depois de animar e antes de desenhar. */
    public ShipMesh pose() { bones.values().forEach(Bone::pose); return this; }

    /** Esconde estes ossos e tudo o que pende deles. Chamar depois de pose(). */
    void drop(java.util.Collection<String> roots) { for (Bone b : bones.values()) if (roots.contains(b.name) || b.parent != null && !b.parent.shown) b.shown = false; }
    /** Deixa so estes ossos com o que pende deles, menos o que comeca em "others". */
    void keep(java.util.Collection<String> roots, java.util.Collection<String> others) {
        java.util.Set<Bone> in = new java.util.HashSet<>();
        for (Bone b : bones.values()) {
            if (roots.contains(b.name) || b.parent != null && in.contains(b.parent) && !others.contains(b.name)) in.add(b);
            b.shown &= in.contains(b);
        }
    }
    boolean shows(String bone) { Bone b = bones.get(bone); return b == null || b.shown; }

    /** Leva a pilha ate um osso, em blocos, para prender fogo, luz ou outra malha nele. */
    public boolean to(PoseStack ps, String name) {
        Bone b = bones.get(name);
        if (b == null || !b.shown) return false;
        Matrix4f m = new Matrix4f(b.at);
        m.m30(m.m30() * PX).m31(m.m31() * PX).m32(m.m32() * PX);
        ps.mulPose(m);
        return true;
    }

    /** Aplica so o quanto o osso saiu do repouso: um ponto dado em coordenadas da nave passa a seguir o osso. */
    public void follow(PoseStack ps, String name) {
        Bone b = bones.get(name);
        if (b == null) return;
        Matrix4f m = new Matrix4f(b.at).mul(new Matrix4f(b.rest).invert());
        m.m30(m.m30() * PX).m31(m.m31() * PX).m32(m.m32() * PX);
        ps.mulPose(m);
    }

    public void draw(PoseStack ps, VertexConsumer vc, int light, int argb, boolean glass) {
        PoseStack.Pose base = ps.last();
        Matrix4f m = new Matrix4f();
        Quaternionf q = new Quaternionf();
        Vector3f n = new Vector3f(), v = new Vector3f();
        for (Bone b : bones.values()) {
            short[] f = glass ? b.glass : b.solid;
            if (!b.shown || f.length == 0) continue;
            m.set(base.pose()).scale(PX).mul(b.at);
            b.at.getNormalizedRotation(q);
            // 0 a 5: as faces; de 6 em diante: curvas do casco, onde a luz segue a forma e nao o degrau do pixel
            float[] nx = new float[6 + 125], ny = new float[nx.length], nz = new float[nx.length];
            for (int i = 0; i < nx.length; i++) {
                if (i < 6) n.set(FACE[i][0], FACE[i][1], FACE[i][2]);
                else if (i == 6 + 62) continue;
                else n.set((i - 6) / 25 - 2, (i - 6) / 5 % 5 - 2, (i - 6) % 5 - 2).normalize();
                q.transform(n);
                base.transformNormal(n, n);
                nx[i] = n.x; ny[i] = n.y; nz[i] = n.z;
            }
            for (int i = 0; i < f.length; i += 8) {
                float[] d = FACE[f[i] & 7];
                float x = f[i + 1] / 4F, y = f[i + 2] / 4F, z = f[i + 3] / 4F;
                int w = f[i + 4], h = f[i + 5], u = f[i + 6], t = f[i + 7], k = f[i] >= 16 ? (f[i] >> 4) + 5 : f[i];
                // baixo-esquerda, baixo-direita, cima-direita, cima-esquerda: anti-horario visto de fora
                for (int c = 0; c < 4; c++) {
                    boolean right = c == 1 || c == 2, down = c < 2;
                    float a = right ? w + GROW : -GROW, e = down ? h + GROW : -GROW;
                    m.transformPosition(v.set(x + d[3] * a + d[6] * e, y + d[4] * a + d[7] * e, z + d[5] * a + d[8] * e));
                    vc.addVertex(v.x, v.y, v.z, argb, (u + (right ? w - 0.01F : 0.01F)) / width, (t + (down ? h - 0.01F : 0.01F)) / height,
                            OverlayTexture.NO_OVERLAY, light, nx[k], ny[k], nz[k]);
                }
            }
        }
    }
}
