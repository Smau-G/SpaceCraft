package dev.spacecraft.creature;

import net.minecraft.util.Mth;

/** Corpo comprido: cada gomo passa pela direcao que o da frente tinha quando estava ali. Vale para lacraia, cobra e enguia. */
public final class Trail {
    private final float[] yaw, old;
    private final float gap;
    private boolean fresh = true;

    /** gap: comprimento de um gomo, em blocos. */
    public Trail(int parts, float gap) { yaw = new float[parts]; old = new float[parts]; this.gap = gap; }

    public void tick(float heading, double moved) {
        if (fresh) { java.util.Arrays.fill(yaw, heading); fresh = false; }
        System.arraycopy(yaw, 0, old, 0, yaw.length);
        yaw[0] = heading;
        float k = Math.min(1, (float) moved / gap);
        for (int i = yaw.length - 1; i > 0; i--) yaw[i] += Mth.wrapDegrees(yaw[i - 1] - yaw[i]) * k;
        // virando seco, ninguem dobra mais do que a junta deixa
        for (int i = 1; i < yaw.length; i++) {
            float bend = Mth.wrapDegrees(yaw[i] - yaw[i - 1]);
            if (Math.abs(bend) > 32) yaw[i] = yaw[i - 1] + Math.signum(bend) * 32;
        }
    }

    /** Dobra do gomo i em relacao ao da frente, em radianos. */
    public float bend(int i, float partial) {
        return Mth.wrapDegrees(Mth.rotLerp(partial, old[i], yaw[i]) - Mth.rotLerp(partial, old[i - 1], yaw[i - 1])) * Mth.DEG_TO_RAD;
    }
}
