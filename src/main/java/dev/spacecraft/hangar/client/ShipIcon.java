package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.hangar.PartItems;
import dev.spacecraft.hangar.ShipStats;
import dev.spacecraft.ship.ShipItem;
import dev.spacecraft.ship.ShipSpec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Na mochila a nave aparece como ela e, com a pintura e as pecas dela; a peca solta tambem. */
final class ShipIcon implements IClientItemExtensions {
    static final ShipIcon INSTANCE = new ShipIcon();
    private Render render;

    @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return render != null ? render : (render = new Render()); }

    private static final class Render extends BlockEntityWithoutLevelRenderer {
        private final Map<String, float[]> boxes = new HashMap<>();
        Render() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

        /** Centro e maior lado de um conjunto de malhas em repouso, em blocos. */
        private float[] box(String key, List<ShipMesh> all) { return boxes.computeIfAbsent(key, k -> ShipMesh.bounds(all)); }

        @Override public void renderByItem(ItemStack st, ItemDisplayContext c, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            ShipPose p = new ShipPose();
            p.canopy = 1;
            p.air = 1;
            String ship = null, mesh = null;
            CompoundTag parts = new CompoundTag();
            if (st.getItem() instanceof PartItems.PartItem i) { ship = i.ship; mesh = i.ship.equals("ship") ? "arm_" + i.option : PartItems.id(i.ship, i.slot, i.option); }
            else if (st.getItem() instanceof ShipItem) { ship = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath(); parts = ShipStats.parts(st); }
            if (ship == null) return;
            Livery l = Livery.of(ship, parts);
            List<String> ids = mesh != null ? List.of(mesh) : HangarShip.meshes(ship, parts);
            List<ShipMesh> all = ids.stream().map(k -> { ShipMesh m = ShipMesh.of(k).reset(); Motion.apply(m, p, Motion.Action.NONE); return m.pose(); }).toList();
            float[] b = box(String.join("+", ids), all);
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            boolean gui = c == ItemDisplayContext.GUI || c == ItemDisplayContext.FIXED;
            ps.mulPose(Axis.XP.rotationDegrees(gui ? 24 : 8));
            ps.mulPose(Axis.YP.rotationDegrees(gui ? 215 : 180));
            float k = (gui ? 1.02F : 0.9F) / b[3];
            ps.scale(k, k, k);
            ps.translate(-b[0], -b[1], -b[2]);
            HangarShip.solid(ps, buf, light, ids, all, l, 0, false);
            ps.popPose();
        }
    }
}
