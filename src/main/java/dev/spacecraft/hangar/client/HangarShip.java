package dev.spacecraft.hangar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.client.ship.ShipModel;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.Arm;
import dev.spacecraft.hangar.Livery;
import dev.spacecraft.hangar.Parts;
import dev.spacecraft.hangar.ShipStats;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;

/** Desenha qualquer nave do vox.py: corpo, pecas trocaveis, luzes, nome no casco, vidro e fogo. */
public final class HangarShip implements ShipModel {
    private final String ship;
    private final double pivot;

    HangarShip(String ship, double pivot) { this.ship = ship; this.pivot = pivot; }

    /** Naves desenhadas aqui; a Pardal e a habitavel tem desenho proprio. */
    public static boolean mine(String id) { return !Livery.factory(id).equals(Livery.NONE); }

    @Override public void draw(PoseStack ps, MultiBufferSource buf, int light, ShipPose p, CompoundTag parts) {
        ps.pushPose();
        ps.translate(0, -pivot, 0);
        drawAtGround(ps, buf, light, p, ship, parts, HangarClient.action(ship, parts, p));
        ps.popPose();
    }

    /** Malhas que formam a nave com estas pecas, corpo primeiro. */
    static List<String> meshes(String ship, CompoundTag parts) {
        List<String> o = new ArrayList<>();
        o.add(ship);
        for (Parts.Slot s : Parts.slots(ship)) {
            String p = Parts.chosen(ship, s, parts);
            if (!p.equals("none") && !Parts.weapon(s.id())) o.add(ship + "_" + s.id() + "_" + p);
        }
        return o;
    }

    /** Quanto de fuligem: 0 nova, 4 destruida. */
    static int soot(String ship, CompoundTag parts) {
        if (!parts.contains("Hull")) return 0;
        double lost = 1 - parts.getFloat("Hull") / ShipStats.value(ship, parts, "hull", 100);
        return lost < 0.08 ? 0 : (int) Math.min(4, 1 + lost * 3.4);
    }

    /** ps no chao, no meio da nave, eixos da nave: +X direita, -Z nariz. */
    public static void drawAtGround(PoseStack ps, MultiBufferSource buf, int light, ShipPose p, String ship, CompoundTag parts, Motion.Action act) {
        Livery l = Livery.of(ship, parts);
        List<String> ids = meshes(ship, parts);
        List<ShipMesh> m = new ArrayList<>();
        for (String id : ids) {
            ShipMesh s = ShipMesh.of(id).reset();
            Motion.apply(s, p, act);
            m.add(s.pose());
            List<String> gone = Pieces.torn(id, parts);
            if (!gone.isEmpty()) s.drop(gone);
            if (id.equals("carcara") && (act.empty() || Arm.on(ship, parts, "pod") != Arm.MISSILE)) s.drop(List.of("mis0_r", "mis0_l", "mis1_r", "mis1_l"));
        }
        solid(ps, buf, light, ids, m, l, soot(ship, parts), p.lights);
        mounts(ps, buf, light, m, ship, l, parts, soot(ship, parts), act);
        String name = parts.getString("name");
        if (!name.isEmpty()) plate(ps, buf, light, m.get(0), l, name);
        for (ShipMesh s : m) Fire.draw(ps, buf, s, p, l.light(), !parts.getCompound("slots").getString("belly").equals("booster") || dev.spacecraft.hangar.Booster.loaded(parts));
    }

    /** Armas penduradas nos pontos da nave, uma de cada lado, presas ao osso da asa: se a asa cai, a arma vai junto. */
    static void mounts(PoseStack ps, MultiBufferSource buf, int light, List<ShipMesh> all, String ship, Livery l, CompoundTag parts, int soot, Motion.Action act) {
        ShipMesh body = all.get(0);
        if (body.meta == null || !body.meta.has("mounts")) return;
        for (String slot : new String[] {"gun", "pod"}) {
            Arm a = Arm.on(ship, parts, slot);
            // os misseis de fabrica do Carcara e o canhao do bico ja fazem parte da malha
            boolean stock = ship.equals("carcara") && a == Arm.MISSILE || ship.equals("uirapuru") && Parts.chosen(ship, slot(ship, slot), parts).equals("none");
            if (a == null || stock || !body.meta.getAsJsonObject("mounts").has(slot)) continue;
            String id = "arm_" + a.id();
            ShipMesh m = ShipMesh.of(id).reset();
            Motion.apply(m, STILL, act);
            m.pose();
            if (act.empty()) m.drop(List.of("m0", "m1"));
            for (var e : body.meta.getAsJsonObject("mounts").getAsJsonArray(slot)) for (int side = 1; side >= -1; side -= 2) {
                var j = e.getAsJsonArray();
                String bone = j.get(3).getAsString();
                if (side < 0) bone = bone.replace("_r", "_l");
                if (!body.shows(bone)) continue;
                ps.pushPose();
                body.follow(ps, bone);
                ps.translate(side * j.get(0).getAsFloat() / 16, j.get(1).getAsFloat() / 16, j.get(2).getAsFloat() / 16);
                solid(ps, buf, light, List.of(id), List.of(m), l, soot, true);
                ps.popPose();
            }
        }
    }
    static Parts.Slot slot(String ship, String id) { for (Parts.Slot s : Parts.slots(ship)) if (s.id().equals(id)) return s; return null; }
    private static final ShipPose STILL = new ShipPose();

    static void solid(PoseStack ps, MultiBufferSource buf, int light, List<String> ids, List<ShipMesh> m, Livery l, int soot, boolean lights) {
        for (int i = 0; i < m.size(); i++) m.get(i).draw(ps, buf.getBuffer(RenderType.entityCutout(Paint.of(ids.get(i), l, soot).solid())), light, -1, false);
        if (lights && soot < 4) for (int i = 0; i < m.size(); i++) m.get(i).draw(ps, buf.getBuffer(RenderType.eyes(Paint.of(ids.get(i), l, soot).glow())), LightTexture.FULL_BRIGHT, -1, false);
        for (int i = 0; i < m.size(); i++) m.get(i).draw(ps, buf.getBuffer(RenderType.entityTranslucentCull(Paint.of(ids.get(i), l, soot).solid())), light, -1, true);
    }

    /** Nome pintado nos dois costados, com a letra do jogo: 1 ponto da letra = 1 pixel do casco. */
    private static void plate(PoseStack ps, MultiBufferSource buf, int light, ShipMesh body, Livery l, String name) {
        if (body.meta == null || !body.meta.has("plate")) return;
        var a = body.meta.getAsJsonArray("plate");
        float x = a.get(0).getAsFloat() + 0.35F, y = a.get(1).getAsFloat() + 8, z0 = a.get(2).getAsFloat(), z1 = a.get(3).getAsFloat();
        Font f = Minecraft.getInstance().font;
        int w = f.width(name);
        // nome comprido encolhe; nome curto em nave grande cresce em dobro inteiro
        float k = Math.min((z1 - z0) / w, Math.max(1, (float) Math.floor((z1 - z0) / 70)));
        boolean dark = l.hull() != null && (l.hull().hull[4] >> 8 & 255) > 140;
        int c = dark ? 0xFF20222C : 0xFFF2F0E8;
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.scale(1 / 16F, 1 / 16F, 1 / 16F);
            ps.translate(side * x, y, (z0 + z1) / 2);
            ps.mulPose(Axis.YP.rotationDegrees(side * 90));
            ps.scale(k, -k, k);
            f.drawInBatch(name, -w / 2F, 0, c, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            ps.popPose();
        }
    }
}
