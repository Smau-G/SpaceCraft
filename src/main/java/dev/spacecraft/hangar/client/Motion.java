package dev.spacecraft.hangar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.client.ship.ShipPose;
import net.minecraft.util.Mth;

/**
 * Animacao por regras escritas na propria malha (meta.anim): cada regra soma "por" vezes uma medida do voo a um eixo de um osso.
 * {"b":"asa_d","a":"zRot","s":"fold","k":-40}. Assim cada nave se mexe do seu jeito sem codigo proprio.
 */
public final class Motion {
    /** O que a nave faz e o voo nao sabe: tiro, mira e broca. Vale so durante um desenho. */
    public record Action(float fireRight, float fireLeft, float aimYaw, float aimPitch, float drill, boolean empty) {
        public static final Action NONE = new Action(0, 0, 0, 0, 0, false);
    }

    static void apply(ShipMesh m, ShipPose p, Action act) {
        if (m.meta == null || !m.meta.has("anim")) return;
        for (JsonElement e : m.meta.getAsJsonArray("anim")) {
            JsonObject o = e.getAsJsonObject();
            ShipMesh.Bone b = m.bone(o.get("b").getAsString());
            if (b == null) continue;
            float v = signal(o.get("s").getAsString(), p, o, act);
            float k = o.get("k").getAsFloat() * v;
            switch (o.get("a").getAsString()) {
                case "xRot" -> b.xRot += k;
                case "yRot" -> b.yRot += k;
                case "zRot" -> b.zRot += k;
                case "x" -> b.x += k;
                case "y" -> b.y += k;
                case "z" -> b.z += k;
                // some quando a medida passa do limite
                case "hide" -> { if (v > o.get("k").getAsFloat()) b.visible = false; }
                default -> { }
            }
        }
    }

    private static float signal(String s, ShipPose p, JsonObject o, Action act) {
        float t = p.seconds;
        float v = switch (s) {
            case "gear" -> p.gear;
            case "up" -> 1 - p.gear;
            case "squash" -> p.gearSquash;
            case "open" -> 1 - p.canopy;
            case "main" -> p.mainThrust;
            case "vertical" -> p.verticalThrust;
            case "boost" -> Math.max(0, p.mainThrust - 1) / 0.35F;
            case "pitch" -> p.pitch;
            case "yaw" -> p.yaw;
            case "roll" -> p.roll;
            case "heat" -> p.heat;
            case "vacuum" -> 1 - Math.min(1, p.air * 1.3F);
            case "spin" -> t * 0.2F % 1;
            case "time" -> t % (360 / Math.abs(o.get("k").getAsFloat()));
            // beija-flor: bate depressa sempre que ha forca nos motores
            case "flap" -> Mth.sin(t * 38) * Math.min(1, p.verticalThrust * 1.4F + p.mainThrust);
            case "flap2" -> Mth.cos(t * 38) * Math.min(1, p.verticalThrust * 1.4F + p.mainThrust);
            case "fire_r" -> act.fireRight;
            case "fire_l" -> act.fireLeft;
            case "aim_yaw" -> act.aimYaw;
            case "aim_pitch" -> act.aimPitch;
            case "drill" -> act.drill;
            // balanco lento, para nada ficar parado como pedra
            case "sway" -> Mth.sin(t * (o.has("f") ? o.get("f").getAsFloat() : 1) * Mth.TWO_PI + (o.has("d") ? o.get("d").getAsFloat() : 0));
            default -> 0;
        };
        // "de" e "ate": usa so um pedaco do curso, para as pecas entrarem em sequencia
        if (o.has("de")) {
            float a = o.get("de").getAsFloat(), b = o.get("ate").getAsFloat();
            v = Mth.clamp((v - a) / (b - a), 0, 1);
            v = v * v * (3 - 2 * v);
        }
        return v;
    }
}
