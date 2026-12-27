package dev.spacecraft.habitat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.spacecraft.habitat.Habitat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Os blocos da nave guardados na placa de video: e assim que ela aparece voando, e enquanto os chunks do lugar novo nao chegam. */
public final class HabitatMesh implements AutoCloseable {
    private final Map<RenderType, VertexBuffer> layers = new LinkedHashMap<>();
    public final int blocks;
    /** Asas solares, que se mexem e por isso ficam fora da malha; open: quanto estao abertas nesta copia. */
    record WingAt(BlockPos pos, net.minecraft.core.Direction out, boolean tracks) {}
    final java.util.List<WingAt> wings = new java.util.ArrayList<>();
    float open;

    /** Coordenadas relativas ao canto minimo da nave. */
    public HabitatMesh(net.minecraft.world.level.BlockAndTintGetter level, Habitat h) {
        BlockRenderDispatcher render = Minecraft.getInstance().getBlockRenderer();
        Map<RenderType, ByteBufferBuilder> bytes = new LinkedHashMap<>();
        Map<RenderType, BufferBuilder> building = new LinkedHashMap<>();
        RandomSource random = RandomSource.create();
        PoseStack ps = new PoseStack();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 0, sx = h.size.getX(), sz = h.size.getZ();
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            int x = i % sx, z = i / sx % sz, y = i / (sx * sz);
            p.set(h.min.getX() + x, h.min.getY() + y, h.min.getZ() + z);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            n++;
            if (s.getBlock() instanceof dev.spacecraft.habitat.part.SolarWingBlock)
                wings.add(new WingAt(new BlockPos(x, y, z), s.getValue(dev.spacecraft.habitat.part.SolarWingBlock.FACING), s.is(dev.spacecraft.habitat.HabitatContent.SOLAR_TRACKER.get())));
            var fluid = s.getFluidState();
            if (!fluid.isEmpty()) {
                RenderType t = ItemBlockRenderTypes.getRenderLayer(fluid);
                // o liquido sai em coordenadas dentro da secao de 16 blocos
                render.renderLiquid(p, level, new Moved(builder(t, bytes, building), x - (p.getX() & 15), y - (p.getY() & 15), z - (p.getZ() & 15)), s, fluid);
            }
            if (s.getRenderShape() != RenderShape.MODEL) continue;
            var model = render.getBlockModel(s);
            var data = model.getModelData(level, p, s, level.getModelData(p));
            random.setSeed(s.getSeed(p));
            for (RenderType t : model.getRenderTypes(s, random, data)) {
                ps.pushPose();
                ps.translate(x, y, z);
                render.renderBatched(s, p, level, ps, builder(t, bytes, building), true, random, data, t);
                ps.popPose();
            }
        }
        blocks = n;
        building.forEach((t, b) -> {
            MeshData m = b.build();
            if (m == null) return;
            VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
            v.bind();
            v.upload(m);
            layers.put(t, v);
        });
        VertexBuffer.unbind();
        bytes.values().forEach(ByteBufferBuilder::close);
    }

    private static BufferBuilder builder(RenderType t, Map<RenderType, ByteBufferBuilder> bytes, Map<RenderType, BufferBuilder> building) {
        return building.computeIfAbsent(t, k -> new BufferBuilder(bytes.computeIfAbsent(k, q -> new ByteBufferBuilder(1 << 18)), k.mode(), k.format()));
    }

    /** offset: canto minimo da nave em relacao a camera. */
    public void draw(Matrix4f modelView, Matrix4f projection, Vector3f offset) {
        for (RenderType t : RenderType.chunkBufferLayers()) {
            VertexBuffer v = layers.get(t);
            if (v == null) continue;
            t.setupRenderState();
            ShaderInstance s = RenderSystem.getShader();
            if (s.CHUNK_OFFSET != null) s.CHUNK_OFFSET.set(offset);
            v.bind();
            v.drawWithShader(modelView, projection, s);
            if (s.CHUNK_OFFSET != null) s.CHUNK_OFFSET.set(0F, 0F, 0F);
            VertexBuffer.unbind();
            t.clearRenderState();
        }
    }

    @Override public void close() { layers.values().forEach(VertexBuffer::close); layers.clear(); }

    private record Moved(com.mojang.blaze3d.vertex.VertexConsumer to, float x, float y, float z) implements com.mojang.blaze3d.vertex.VertexConsumer {
        @Override public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float a, float b, float c) { to.addVertex(a + x, b + y, c + z); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(r, g, b, a); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float a, float b, float c) { to.setNormal(a, b, c); return this; }
    }
}
