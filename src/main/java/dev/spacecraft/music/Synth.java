package dev.spacecraft.music;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Toca um Score em blocos, do comeco ao fim, misturando amostras e um eco de sala grande. */
public final class Synth {
    public static final int RATE = 44100;
    private static final int[] DELAYS = {1687, 2053, 2539, 3089, 3643, 4211, 4861, 5557};

    private final Score score;
    private final SampleBank bank;
    private final int total;
    private int next;
    private int position;
    private final List<Voice> voices = new ArrayList<>();

    private final float[][] lines = new float[8][];
    private final int[] heads = new int[8];
    private final float[] damp = new float[8], decay = new float[8];
    private final float[] pre = new float[(int) (RATE * .035)];
    private int preHead;
    private float lowCut, limiter = 1;

    public Synth(Score score, SampleBank bank) {
        this.score = score;
        this.bank = bank;
        this.total = (int) (score.seconds() * RATE);
        for (int i = 0; i < 8; i++) {
            lines[i] = new float[DELAYS[i]];
            decay[i] = (float) Math.pow(10, -3.0 * DELAYS[i] / (score.reverbSeconds() * RATE));
        }
    }

    public boolean finished() { return position >= total; }

    /** Enche os dois canais. Devolve quantas amostras valem; 0 quando a musica acabou. */
    public int render(float[] left, float[] right) {
        int n = Math.min(left.length, total - position);
        if (n <= 0) return 0;
        java.util.Arrays.fill(left, 0);
        java.util.Arrays.fill(right, 0);
        float[] send = new float[n];
        List<Score.Note> notes = score.notes();
        while (next < notes.size() && notes.get(next).start() * RATE < position + n) voices.add(new Voice(notes.get(next++)));
        for (Iterator<Voice> it = voices.iterator(); it.hasNext(); ) if (!it.next().mix(left, right, send, position, n)) it.remove();
        for (int i = 0; i < n; i++) {
            float in = pre[preHead];
            pre[preHead] = send[i];
            preHead = (preHead + 1) % pre.length;
            lowCut += (in - lowCut) * .02f;
            in -= lowCut;
            float sum = 0;
            float[] out = new float[8];
            for (int k = 0; k < 8; k++) {
                float v = lines[k][heads[k]];
                damp[k] += (v - damp[k]) * .42f;
                out[k] = damp[k] * decay[k];
                sum += out[k];
            }
            float wetLeft = 0, wetRight = 0;
            for (int k = 0; k < 8; k++) {
                lines[k][heads[k]] = in + out[k] - sum * .25f;
                heads[k] = (heads[k] + 1) % lines[k].length;
                float s = (k & 2) == 0 ? out[k] : -out[k];
                if ((k & 1) == 0) wetLeft += s; else wetRight += s;
            }
            float l = left[i] + wetLeft * .5f, r = right[i] + wetRight * .5f;
            float peak = Math.max(Math.abs(l), Math.abs(r));
            float want = peak > .88f ? .88f / peak : 1;
            limiter = want < limiter ? want : limiter + (1 - limiter) * .00006f;
            left[i] = l * limiter;
            right[i] = r * limiter;
        }
        position += n;
        return n;
    }

    private final class Voice {
        private final Score.Note note;
        private final SampleBank.Sample sample;
        private final double step;
        private final int start, hold, attack, release, end;
        private final float gainLeft, gainRight;
        private double at;

        Voice(Score.Note note) {
            this.note = note;
            this.sample = bank.nearest(note.instrument(), note.pitch());
            this.step = Math.pow(2, (note.pitch() - sample.midi()) / 12);
            this.start = (int) (note.start() * RATE);
            this.hold = (int) (note.length() * RATE);
            this.attack = Math.max(1, (int) (note.attack() * RATE));
            this.release = Math.max(1, (int) (note.release() * RATE));
            this.end = hold + release;
            double angle = (note.pan() + 1) * Math.PI / 4;
            this.gainLeft = (float) (Math.cos(angle) * note.gain() * 1.414 / 32768);
            this.gainRight = (float) (Math.sin(angle) * note.gain() * 1.414 / 32768);
            this.at = note.reverse() ? Math.min(sample.pcm().length - 3, hold * step) : 1;
        }

        boolean mix(float[] left, float[] right, float[] send, int from, int n) {
            short[] pcm = sample.pcm();
            boolean loops = sample.loopStart() >= 0;
            int i = Math.max(0, start - from);
            for (; i < n; i++) {
                int age = from + i - start;
                if (age >= end) return false;
                if (note.reverse()) {
                    if (at < 1) return false;
                } else if (loops) {
                    if (at >= sample.loopEnd() - 2) at -= sample.loopEnd() - sample.loopStart() - 2;
                } else if (at >= pcm.length - 3) return false;
                int p = Math.max(1, Math.min((int) at, pcm.length - 3));
                float f = (float) (at - p), a = pcm[p - 1], b = pcm[p], c = pcm[p + 1], d = pcm[p + 2];
                float v = b + .5f * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)));
                float env = age < attack ? smooth((float) age / attack) : 1;
                if (age > hold) env *= smooth(1 - (float) (age - hold) / release);
                v *= env;
                left[i] += v * gainLeft;
                right[i] += v * gainRight;
                send[i] += v * (gainLeft + gainRight) * .5f * note.send();
                at += note.reverse() ? -step : step;
            }
            return true;
        }

        private static float smooth(float x) { return x * x * (3 - 2 * x); }
    }
}
