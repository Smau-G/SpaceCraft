package dev.spacecraft.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class Keys {
    public static final KeyMapping STAR_CHART = new KeyMapping("key.spacecraft.star_chart", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.spacecraft");
    public static final KeyMapping FREE_LOOK = new KeyMapping("key.spacecraft.free_look", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.spacecraft");
}
