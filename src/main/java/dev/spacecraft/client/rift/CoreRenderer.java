package dev.spacecraft.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.spacecraft.rift.Rift;
import dev.spacecraft.rift.machine.Blueprint;
import dev.spacecraft.rift.machine.CoreEntity;
import dev.spacecraft.rift.machine.Machines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Aneis, esfera e feixe do incursor; membrana do teleportador. */
final class CoreRenderer implements BlockEntityRenderer<CoreEntity> {
    private static final float BEAM_TOP = 320;

    /** Raio do meio, largura, espessura, faces de fora e dos lados, quantas bobinas presas nele. */
    private record Ring(float radius, float width, float depth, String out, String side, int coils, float speed) {}
    private static final Ring[] RINGS = {
            new Ring(5.6F, 1, 0.8F, "brass_casing", "brass_casing", 0, 1.9F),
            new Ring(8.1F, 1.4F, 1, "shadow_steel_casing", "industrial_iron_block", 4, -1.25F),
            new Ring(10.7F, 1.7F, 1.2F, "shadow_steel_casing", "railway_casing_side", 6, 0.8F)};

    CoreRenderer(BlockEntityRendererProvider.Context c) {}

    @Override public void render(CoreEntity e, float pt, PoseStack ms, MultiBufferSource buf, int light, int overlay) {
        if (e.getLevel() == null) return;
        float open = Mth.lerp(pt, e.lastOpen, e.open);
        if (open < 0.02F) return;
        float spin = Mth.lerp(pt, e.lastSpin, e.spin), part = e.fired ? 1 : e.part();
        open = open * open * (3 - 2 * open);
        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        if (e.plan() == Blueprint.INCURSOR) incursor(e, ms, buf, open, spin, part);
        else membrane(e, ms, buf, open, part);
        ms.popPose();
    }

    private void incursor(CoreEntity e, PoseStack ms, MultiBufferSource buf, float open, float spin, float part) {
        int light = LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos().above(2));
        for (int i = 0; i < RINGS.length; i++) {
            Ring r = RINGS[i];
            ms.pushPose();
            float s = 0.12F + 0.88F * open;
            ms.scale(s, s, s);
            ms.mulPose(Axis.YP.rotationDegrees(i * 60 + spin * r.speed * 0.41F));
            ms.mulPose(Axis.XP.rotationDegrees(24 + i * 38 + spin * r.speed));
            ms.mulPose(Axis.ZP.rotationDegrees(spin * r.speed * 0.63F));
            ring(ms, buf, r, light);
            ms.popPose();
        }
        VertexConsumer v = buf.getBuffer(RiftMachines.ENERGY);
        int on = e.working() || e.fired ? 255 : 0;
        Matrix4f m = ms.last().pose();
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 c = Vec3.atCenterOf(e.getBlockPos());
        Vector3f side = new Vector3f((float) (c.z - cam.z), 0, (float) (cam.x - c.x)).normalize();
        if (on > 0) beam(v, m, side, 1.8F, 1 - Blueprint.ALTAR - 0.5F, 0, 90 + (int) (165 * part));
        if (e.fired && Rift.coming()) beam(v, m, side, 7, 0, BEAM_TOP, 255);
        var q = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        float h = 13 * open * (0.7F + 0.3F * part);
        for (int k = 0; k < 4; k++) {
            float x = k == 0 || k == 3 ? -1 : 1, y = k < 2 ? -1 : 1;
            Vector3f p = q.transform(new Vector3f(x * h, y * h, 0));
            v.addVertex(m, p.x, p.y, p.z).setUv(x * 0.5F + 0.5F, y * 0.5F + 0.5F).setColor(0, (int) (255 * part), on, 255);
        }
    }

    private static void beam(VertexConsumer v, Matrix4f m, Vector3f side, float half, float y0, float y1, int power) {
        for (int k = 0; k < 4; k++) {
            float x = k == 0 || k == 3 ? -1 : 1, y = k < 2 ? y0 : y1;
            v.addVertex(m, side.x * x * half, y, side.z * x * half).setUv(x * 0.5F + 0.5F, y).setColor(128, power, 255, 255);
        }
    }

    private void membrane(CoreEntity e, PoseStack ms, MultiBufferSource buf, float open, float part) {
        VertexConsumer v = buf.getBuffer(RiftMachines.ENERGY);
        Matrix4f m = ms.last().pose();
        float h = 10.9F * open;
        for (int k = 0; k < 4; k++) {
            float x = k == 0 || k == 3 ? -1 : 1, y = k < 2 ? -1 : 1;
            v.addVertex(m, x * h, 15 + y * h, 0).setUv(x * 0.5F + 0.5F, y * 0.5F + 0.5F).setColor(255, (int) (255 * part), e.working() || e.fired ? 255 : 0, 255);
        }
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath("create", "block/" + name));
    }

    /** Anel em pe no plano XY, um azulejo do Create por gomo. */
    private static void ring(PoseStack ms, MultiBufferSource buf, Ring r, int light) {
        int n = Math.round(Mth.TWO_PI * r.radius / r.width / 4) * 4;
        float in = r.radius - r.depth / 2, out = r.radius + r.depth / 2, w = r.width / 2;
        TextureAtlasSprite face = sprite(r.out), flat = sprite(r.side);
        VertexConsumer v = buf.getBuffer(RenderType.solid());
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n, c = (a + b) / 2;
            float ax = Mth.cos(a), ay = Mth.sin(a), bx = Mth.cos(b), by = Mth.sin(b), nx = Mth.cos(c), ny = Mth.sin(c);
            quad(v, ms, face, light, nx, ny, 0, ax * out, ay * out, w, ax * out, ay * out, -w, bx * out, by * out, -w, bx * out, by * out, w);
            quad(v, ms, face, light, -nx, -ny, 0, ax * in, ay * in, -w, ax * in, ay * in, w, bx * in, by * in, w, bx * in, by * in, -w);
            quad(v, ms, flat, light, 0, 0, 1, ax * in, ay * in, w, ax * out, ay * out, w, bx * out, by * out, w, bx * in, by * in, w);
            quad(v, ms, flat, light, 0, 0, -1, ax * out, ay * out, -w, ax * in, ay * in, -w, bx * in, by * in, -w, bx * out, by * out, -w);
        }
        var blocks = Minecraft.getInstance().getBlockRenderer();
        for (int i = 0; i < r.coils; i++) {
            ms.pushPose();
            ms.mulPose(Axis.ZP.rotation(Mth.TWO_PI * i / r.coils));
            ms.translate(r.radius, 0, 0);
            float s = r.width * 1.3F;
            ms.scale(s, s, s);
            ms.mulPose(Axis.ZP.rotationDegrees(90));
            ms.translate(-0.5, -0.5, -0.5);
            blocks.renderSingleBlock(Machines.COIL.get().defaultBlockState(), ms, buf, light, OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
            ms.popPose();
        }
    }

    private static void quad(VertexConsumer v, PoseStack ms, TextureAtlasSprite t, int light, float nx, float ny, float nz, float... p) {
        var pose = ms.last();
        Vector3f n = pose.transformNormal(nx, ny, nz, new Vector3f());
        // a mesma sombra por direcao que o jogo da aos blocos
        float shade = Math.min(1, n.x * n.x * 0.6F + n.y * n.y * (3 + n.y) / 4 + n.z * n.z * 0.8F);
        for (int k = 0; k < 4; k++) {
            float u = k == 0 || k == 3 ? 0 : 1, w = k < 2 ? 1 : 0;
            v.addVertex(pose.pose(), p[k * 3], p[k * 3 + 1], p[k * 3 + 2]).setColor(shade, shade, shade, 1).setUv(t.getU(u), t.getV(w)).setLight(light).setNormal(n.x, n.y, n.z);
        }
    }

    @Override public boolean shouldRenderOffScreen(CoreEntity e) { return true; }
    @Override public int getViewDistance() { return 256; }
    @Override public AABB getRenderBoundingBox(CoreEntity e) {
        AABB b = new AABB(e.getBlockPos());
        return e.plan() == Blueprint.GATE ? b.inflate(14, 28, 14) : e.fired ? b.inflate(14).expandTowards(0, BEAM_TOP, 0) : b.inflate(14);
    }
}
