package dev.spacecraft.client.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** Lugar para outros pacotes desenharem no ceu, depois das estrelas e dos planetas e antes do terreno e da nave. */
public final class SkyExtras {
    public interface Painter {
        /** mat leva direcoes nos eixos do espaco, saindo da camera, para a tela. Mistura ligada, sem profundidade. */
        void paint(SkyView view, Matrix4f mat);
    }

    private static final List<Painter> ALL = new CopyOnWriteArrayList<>();
    private static RenderTarget copy;

    private SkyExtras() {}

    public static void add(Painter p) { ALL.add(p); }

    static void paint(SkyView v, Matrix4f mat) { for (Painter p : ALL) p.paint(v, mat); }

    /** Copia do que foi pintado ate agora, para quem entorta o ceu. Vale ate a proxima chamada. */
    public static RenderTarget copy() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        copy = SkyRenderer.fit(copy, main);
        // o ceu pode estar sendo pintado numa camada a parte, entao vale o alvo ligado agora
        int from = GL11.glGetInteger(36006);
        GlStateManager._glBindFramebuffer(36008, from);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384, 9728);
        GlStateManager._glBindFramebuffer(36160, from);
        return copy;
    }
}
