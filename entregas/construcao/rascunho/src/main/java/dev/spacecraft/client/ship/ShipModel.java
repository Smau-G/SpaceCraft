package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;

/** Desenho de uma nave. ps chega no pivo, nos eixos da nave: -Z proa, +Y teto, +X direita, em blocos. */
public interface ShipModel {
    void draw(PoseStack ps, MultiBufferSource buf, int light, ShipPose pose, CompoundTag parts);

    Map<String, Supplier<ShipModel>> KINDS = new HashMap<>();
    Map<String, ShipModel> MADE = new HashMap<>();

    /** Chamar na preparacao do cliente. */
    static void register(String id, Supplier<ShipModel> model) { KINDS.put(id, model); }
    static ShipModel of(String id) { return MADE.computeIfAbsent(id, k -> KINDS.getOrDefault(k, SparrowShip::new).get()); }
}
