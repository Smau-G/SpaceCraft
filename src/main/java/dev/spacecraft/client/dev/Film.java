package dev.spacecraft.client.dev;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.lwjgl.system.MemoryUtil;

/** Grava a cena em video, com passo fixo por quadro: o filme sai liso mesmo numa maquina lenta. */
public final class Film {
    public static final double STEP = 1 / 30.0;
    private static Process ffmpeg;
    private static OutputStream out;
    private static ExecutorService writer;

    /** Pausa entre tomadas: nada e gravado e o tempo volta a correr normal. */
    public static boolean paused;

    public static boolean on() { return out != null && !paused; }

    public static void start(String name) {
        var w = Minecraft.getInstance().getMainRenderTarget();
        try {
            new File("filmes").mkdirs();
            ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", w.width + "x" + w.height, "-r", "30", "-i", "-",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart", "filmes/" + name + ".mp4").inheritIO()
                    .redirectInput(ProcessBuilder.Redirect.PIPE).start();
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        writer = Executors.newSingleThreadExecutor();
        out = ffmpeg.getOutputStream();
    }

    static void frame() {
        if (!on()) return;
        OutputStream o = out;
        NativeImage im = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
        byte[] b = new byte[im.getWidth() * im.getHeight() * 4];
        ByteBuffer src = MemoryUtil.memByteBuffer(pointer(im), b.length);
        src.get(b);
        im.close();
        writer.execute(() -> { try { o.write(b); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } });
    }

    private static long pointer(NativeImage im) {
        try {
            var f = NativeImage.class.getDeclaredField("pixels");
            f.setAccessible(true);
            return f.getLong(im);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    public static void stop() {
        if (out == null) return;
        OutputStream o = out;
        out = null;
        writer.shutdown();
        try {
            writer.awaitTermination(60, TimeUnit.SECONDS);
            o.close();
            ffmpeg.waitFor(120, TimeUnit.SECONDS);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
