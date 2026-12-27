package art.harness;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import java.io.*;
import java.util.*;

/** Model file: assets/spacecraft/art_models/ID.json
 * {"texture":[w,h],"bones":[{"name","parent","pivot":[x,y,z],"rotation":[degX,degY,degZ],"cubes":[{"from":[x,y,z],"size":[w,h,d],"uv":[u,v],"mirror":false,"inflate":0}]}]}
 * Same axis rules as vanilla ModelPart: y goes DOWN, front is -z, y=24 is the ground. cube "from" is relative to the bone pivot. */
public class PropRenderer extends EntityRenderer<Prop> {
  static final Map<String, ModelPart> CACHE = new HashMap<>();
  final String id;
  PropRenderer(EntityRendererProvider.Context c, String id) { super(c); this.id = id; }
  static float f(JsonArray a, int i) { return a == null ? 0 : a.get(i).getAsFloat(); }
  static ModelPart load(String id) {
    try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(ResourceLocation.fromNamespaceAndPath("spacecraft", "art_models/" + id + ".json"))) {
      JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
      MeshDefinition mesh = new MeshDefinition();
      Map<String, PartDefinition> parts = new HashMap<>();
      for (JsonElement be : o.getAsJsonArray("bones")) {
        JsonObject b = be.getAsJsonObject();
        CubeListBuilder cl = CubeListBuilder.create();
        if (b.has("cubes")) for (JsonElement ce : b.getAsJsonArray("cubes")) {
          JsonObject c = ce.getAsJsonObject();
          JsonArray fr = c.getAsJsonArray("from"), sz = c.getAsJsonArray("size"), uv = c.getAsJsonArray("uv");
          cl.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(c.has("mirror") && c.get("mirror").getAsBoolean())
            .addBox(f(fr,0), f(fr,1), f(fr,2), f(sz,0), f(sz,1), f(sz,2), new CubeDeformation(c.has("inflate") ? c.get("inflate").getAsFloat() : 0));
        }
        JsonArray p = b.getAsJsonArray("pivot"), ro = b.getAsJsonArray("rotation");
        float d = (float) Math.PI / 180;
        PartDefinition parent = b.has("parent") ? parts.get(b.get("parent").getAsString()) : mesh.getRoot();
        parts.put(b.get("name").getAsString(), parent.addOrReplaceChild(b.get("name").getAsString(), cl,
          PartPose.offsetAndRotation(f(p,0), f(p,1), f(p,2), f(ro,0)*d, f(ro,1)*d, f(ro,2)*d)));
      }
      JsonArray t = o.getAsJsonArray("texture");
      return LayerDefinition.create(mesh, t.get(0).getAsInt(), t.get(1).getAsInt()).bakeRoot();
    } catch (Exception e) { throw new RuntimeException("model " + id, e); }
  }
  @Override public ResourceLocation getTextureLocation(Prop e) { return ResourceLocation.fromNamespaceAndPath("spacecraft", "textures/entity/" + id + ".png"); }
  @Override public void render(Prop e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
    ModelPart m = CACHE.computeIfAbsent(id, PropRenderer::load);
    ps.pushPose();
    ps.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot()));
    ps.mulPose(Axis.XP.rotationDegrees(-e.getXRot()));
    ps.scale(-1, -1, 1); ps.translate(0, -1.501f, 0);
    m.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e))), light, OverlayTexture.NO_OVERLAY);
    ResourceLocation glow = ResourceLocation.fromNamespaceAndPath("spacecraft", "textures/entity/" + id + "_glow.png");
    if (Minecraft.getInstance().getResourceManager().getResource(glow).isPresent())
      m.render(ps, buf.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    ps.popPose();
  }
}
