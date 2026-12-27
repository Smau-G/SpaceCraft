package dev.spacecraft.client.sky;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.spacecraft.SpaceCraft;
import java.io.IOException;
import java.util.function.Consumer;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

final class SkyShaders {
    static ShaderInstance background, star, body, sun, ring, blackHole, dissolve, paste, heat, tunnel;

    private SkyShaders() {}

    static void register(RegisterShadersEvent e) throws IOException {
        add(e, "fundo", DefaultVertexFormat.POSITION, s -> background = s);
        add(e, "estrela", DefaultVertexFormat.POSITION_TEX_COLOR, s -> star = s);
        add(e, "corpo", DefaultVertexFormat.POSITION, s -> body = s);
        add(e, "sol", DefaultVertexFormat.POSITION, s -> sun = s);
        add(e, "anel", DefaultVertexFormat.POSITION, s -> ring = s);
        add(e, "buraco_negro", DefaultVertexFormat.POSITION, s -> blackHole = s);
        add(e, "dissolver", DefaultVertexFormat.POSITION, s -> dissolve = s);
        add(e, "colar", DefaultVertexFormat.POSITION, s -> paste = s);
        add(e, "tunel", DefaultVertexFormat.POSITION, s -> tunnel = s);
        add(e, "calor", DefaultVertexFormat.POSITION, s -> heat = s);
    }

    static boolean ready() { return paste != null; }

    private static void add(RegisterShadersEvent e, String name, VertexFormat f, Consumer<ShaderInstance> set) throws IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(), SpaceCraft.id(name), f), set);
    }
}
