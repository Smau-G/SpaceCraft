package dev.spacecraft.alien.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Le a forma dos alienigenas de assets/spacecraft/alien_models/tipo.json (ossos e cubos, o formato das ferramentas de arte). */
final class Shapes {
    private Shapes() {}

    static LayerDefinition load(String id) {
        try (var in = Shapes.class.getResourceAsStream("/assets/spacecraft/alien_models/" + id + ".json")) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(java.util.Objects.requireNonNull(in, id), StandardCharsets.UTF_8)).getAsJsonObject();
            MeshDefinition mesh = new MeshDefinition();
            Map<String, PartDefinition> parts = new HashMap<>();
            for (JsonElement e : o.getAsJsonArray("bones")) {
                JsonObject b = e.getAsJsonObject();
                CubeListBuilder l = CubeListBuilder.create();
                for (JsonElement ce : b.getAsJsonArray("cubes")) {
                    JsonObject c = ce.getAsJsonObject();
                    JsonArray f = c.getAsJsonArray("from"), s = c.getAsJsonArray("size"), uv = c.getAsJsonArray("uv");
                    l.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(c.has("mirror"))
                            .addBox(at(f, 0), at(f, 1), at(f, 2), at(s, 0), at(s, 1), at(s, 2), new CubeDeformation(c.has("inflate") ? c.get("inflate").getAsFloat() : 0));
                }
                JsonArray p = b.getAsJsonArray("pivot"), r = b.getAsJsonArray("rotation");
                PartDefinition parent = b.has("parent") ? parts.get(b.get("parent").getAsString()) : mesh.getRoot();
                parts.put(b.get("name").getAsString(), parent.addOrReplaceChild(b.get("name").getAsString(), l,
                        PartPose.offsetAndRotation(at(p, 0), at(p, 1), at(p, 2), at(r, 0) * Mth.DEG_TO_RAD, at(r, 1) * Mth.DEG_TO_RAD, at(r, 2) * Mth.DEG_TO_RAD)));
            }
            JsonArray t = o.getAsJsonArray("texture");
            return LayerDefinition.create(mesh, t.get(0).getAsInt(), t.get(1).getAsInt());
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static float at(JsonArray a, int i) { return a.get(i).getAsFloat(); }
}
