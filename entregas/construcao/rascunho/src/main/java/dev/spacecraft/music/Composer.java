package dev.spacecraft.music;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Escreve a sinfonia de um planeta gerado. A mesma ficha da sempre a mesma musica.
 *
 * Como ela e feita: a musica nasce do som do lugar, uma voz sozinha diz um motivo curto, o motivo volta
 * em sequencia sobre acordes que mudam pouco, entram camadas, a parte do meio vai para outro tom, o motivo
 * volta aberto em oitavas, e no fim tudo se recolhe ate sobrar o lugar.
 */
public final class Composer {
    private static final int[][] MODES = {
            {0, 2, 4, 6, 7, 9, 11},   // lidio: assombro
            {0, 2, 4, 5, 7, 9, 11},   // maior: calma
            {0, 2, 3, 5, 7, 9, 10},   // dorico: estrada
            {0, 2, 3, 5, 7, 8, 10},   // menor: saudade
            {0, 1, 3, 5, 7, 8, 10}};  // frigio: ameaca
    private static final String[] MODE_NAMES = {"lidio", "maior", "dorico", "menor", "frigio"};
    /** Caminhos de acordes por modo, em graus da escala. So acordes com quinta justa. */
    private static final int[][][] PATHS = {
            {{0, 0, 1, 1, 5, 5, 4, 1}, {0, 4, 1, 5, 0, 4, 2, 1}, {0, 1, 0, 1, 5, 2, 4, 4}, {5, 5, 1, 1, 0, 0, 4, 4}},
            {{0, 0, 3, 3, 5, 5, 3, 4}, {3, 0, 4, 5, 3, 0, 1, 4}, {0, 2, 3, 3, 5, 4, 3, 3}, {0, 4, 1, 3, 0, 4, 5, 3}},
            {{0, 0, 3, 3, 0, 6, 3, 4}, {0, 2, 3, 6, 0, 2, 1, 4}, {0, 6, 3, 3, 2, 6, 3, 0}, {0, 0, 1, 3, 6, 6, 3, 3}},
            {{0, 0, 5, 5, 2, 2, 6, 6}, {0, 5, 2, 6, 0, 5, 3, 4}, {5, 6, 0, 0, 5, 6, 2, 4}, {0, 2, 6, 3, 5, 2, 3, 4}},
            {{0, 0, 1, 1, 0, 6, 1, 0}, {0, 5, 1, 1, 0, 2, 5, 1}, {0, 1, 6, 0, 5, 5, 1, 1}, {0, 0, 5, 6, 1, 1, 0, 0}}};
    /** Ritmos de motivo em fracoes de compasso; negativo = silencio. Cada um dura dois compassos. */
    private static final double[][] RHYTHM_4 = {
            {1.5, .5, 2, 3, -1}, {1, 1, 2, 2.5, .5, -1}, {2, 1, 1, 3, -1}, {-1, 1, 1, 1, 3, -1}, {3, 1, 1.5, .5, 1, -1}, {.5, .5, 3, 1, 2, -1}, {2, 2, 1, 3}, {1.5, 1.5, 1, 3, -1}};
    private static final double[][] RHYTHM_3 = {
            {2, 1, 2.5, -.5}, {1, 1, 1, 2, -1}, {1.5, .5, 1, 2, -1}, {3, 1, 1, -1}, {-1, 1, 1, 2, -1}, {2, .5, .5, 3}, {1, 2, 2.5, -.5}};

    private enum Palette {
        ICE("bed_ice", new String[]{"bowed_vibes", "violin", "flute"}, new String[]{"chime", "harp", "kalimba"}, "chime", false),
        DUST("bed_wind", new String[]{"cello", "clarinet", "viola"}, new String[]{"strum", "harp"}, "psaltery", false),
        SEA("bed_sea", new String[]{"horn", "flute", "cello"}, new String[]{"harp", "piano"}, "bowed_vibes", false),
        FIRE("bed_fire", new String[]{"horn", "cello"}, new String[]{"strum", "pizz"}, "psaltery", true),
        LIFE("bed_wind", new String[]{"flute", "clarinet", "violin"}, new String[]{"harp", "kalimba"}, "chime", false),
        VOID("bed_deep", new String[]{"piano", "cello", "clarinet"}, new String[]{"piano", "kalimba"}, "bowed_vibes", true),
        STORM("bed_wind", new String[]{"violin", "horn"}, new String[]{"harp", "strum"}, "psaltery", false);

        final String bed, color;
        final String[] leads, plucks;
        final boolean organ;

        Palette(String bed, String[] leads, String[] plucks, String color, boolean organ) {
            this.bed = bed;
            this.leads = leads;
            this.plucks = plucks;
            this.color = color;
            this.organ = organ;
        }
    }

    private enum Part { BIRTH, ALONE, LAYERS, ELSEWHERE, OPEN, RETURN }
    private record Section(Part part, int bars, int shift, int mode, int[] path) {}

    private final Traits traits;
    private final Random random;
    private final List<Score.Note> notes = new ArrayList<>();
    private final Palette palette;
    private final int beats, key;
    private final double beat;
    private final String lead, second, pluck;
    private double wanderPhase;

    private Composer(Traits traits) {
        this.traits = traits;
        this.random = new Random(traits.seed() * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL);
        random.nextInt();
        this.palette = choosePalette();
        this.beats = random.nextDouble() < .45 ? 3 : 4;
        double slow = 60 + 14 * random.nextDouble() + 14 * traits.wind() - 12 * Math.max(0, 1 - traits.gravity());
        this.beat = 60 / Math.max(46, Math.min(92, slow + (beats == 3 ? 14 : 0)));
        this.key = 48 + random.nextInt(12);
        this.lead = pick(palette.leads);
        String other = pick(palette.leads);
        this.second = other.equals(lead) ? (lead.equals("horn") ? "violin" : lead.equals("violin") ? "horn" : "violin") : other;
        this.pluck = pick(palette.plucks);
        this.wanderPhase = random.nextDouble() * 6;
    }

    public static Score compose(Traits traits) { return new Composer(traits).write(); }

    private Palette choosePalette() {
        double[] w = new double[Palette.values().length];
        w[Palette.ICE.ordinal()] = traits.celsius() < -40 ? 4 : .15;
        w[Palette.DUST.ordinal()] = traits.wind() > .2 && !traits.sea() && traits.celsius() > -60 ? 3 : .4;
        w[Palette.SEA.ordinal()] = traits.sea() ? 5 : .1;
        w[Palette.FIRE.ordinal()] = traits.celsius() > 140 ? 5 : .1;
        w[Palette.LIFE.ordinal()] = traits.pressure() > .3 && traits.celsius() > -20 && traits.celsius() < 60 ? 4 : .2;
        w[Palette.VOID.ordinal()] = traits.pressure() < .02 ? 4 : .3;
        w[Palette.STORM.ordinal()] = traits.wind() > .65 ? 4 : .1;
        double sum = 0;
        for (double v : w) sum += v;
        double at = random.nextDouble() * sum;
        for (Palette p : Palette.values()) if ((at -= w[p.ordinal()]) < 0) return p;
        return Palette.VOID;
    }

    private int chooseMode() {
        double d = traits.danger(), r = random.nextDouble();
        if (d > .7) return r < .4 ? 4 : r < .8 ? 3 : 2;
        if (d > .35) return r < .4 ? 2 : r < .75 ? 3 : 0;
        return r < .4 ? 0 : r < .65 ? 1 : 2;
    }

    private Score write() {
        int mode = chooseMode();
        int[] path = PATHS[mode][random.nextInt(4)];
        // A parte do meio muda de cor: terca acima, terca abaixo ou tom inteiro.
        int[] away = {3, 4, -4, -3, 2, -2};
        int shift = away[random.nextInt(away.length)];
        int farMode = mode >= 2 ? random.nextInt(2) : random.nextBoolean() ? 2 : 3;
        int[] farPath = PATHS[farMode][random.nextInt(4)];
        List<Section> form = new ArrayList<>();
        form.add(new Section(Part.BIRTH, 4, 0, mode, path));
        form.add(new Section(Part.ALONE, 8, 0, mode, path));
        form.add(new Section(Part.LAYERS, 8, 0, mode, path));
        form.add(new Section(Part.ELSEWHERE, 8, shift, farMode, farPath));
        form.add(new Section(Part.OPEN, beat * beats > 3.6 ? 8 : 16, 0, mode, path));
        form.add(new Section(Part.RETURN, 6, 0, mode, path));

        Motif first = motif(), other = first.answer(random);
        double start = 6;
        int bar = 0;
        int[] voicing = null;
        for (Section s : form) {
            Motif m = s.part == Part.ELSEWHERE ? other : first;
            int center = switch (s.part) { case OPEN -> 7; case ELSEWHERE -> 3; default -> 0; };
            double[] state = {center};
            for (int b = 0; b < s.bars; b++, bar++) {
                double t = start + bar * beats * beat;
                int degree = s.path[b % 8];
                boolean last = s.part == Part.RETURN && b >= s.bars - 2;
                if (last) degree = 0;
                double push = (double) b / s.bars;
                voicing = voiceLead(chord(s, degree), voicing);
                bass(s, degree, t, b, push);
                pad(s, voicing, t, push);
                pattern(s, degree, voicing, t, b, push);
                if (s.part != Part.BIRTH && b % 2 == 0 && !(s.part == Part.RETURN && b >= 4)) melody(s, m, b, t, state, center, push);
                if (s.part == Part.OPEN && b % 2 == 0) counter(s, voicing, t);
                if (b % 4 == 2 || s.part == Part.BIRTH && b % 2 == 0) sparkle(s, degree, t, push);
                if (s.part == Part.OPEN && traits.danger() + traits.gravity() * .4 > .55) drum(t, b);
            }
            if (s.part != Part.RETURN) pull(s, start + bar * beats * beat);
        }
        float seconds = (float) (start + bar * beats * beat + 11);
        beds(seconds, (float) (start + 12 * beats * beat), (float) (start + (bar - 5) * beats * beat));
        notes.sort(Comparator.comparingDouble(Score.Note::start));
        float reverb = palette == Palette.VOID || palette == Palette.ICE ? 6.5f : traits.pressure() > .3 ? 4f : 5.2f;
        return new Score(List.copyOf(notes), seconds, reverb, palette + ", " + MODE_NAMES[mode] + ", " + beats + " tempos, "
                + Math.round(60 / beat) + " bpm, voz " + lead + " e " + second + ", dedilhado " + pluck);
    }

    // ---- harmonia ----

    private int tone(Section s, int degree) {
        int[] scale = MODES[s.mode];
        return key + s.shift + scale[Math.floorMod(degree, 7)] + 12 * Math.floorDiv(degree, 7);
    }

    /** Notas do acorde em classes de altura: raiz, terca, quinta e as cores que nao arranham. */
    private int[] chord(Section s, int degree) {
        int root = tone(s, degree);
        List<Integer> out = new ArrayList<>(List.of(root, tone(s, degree + 2), tone(s, degree + 4)));
        if (tone(s, degree + 8) - 12 - root == 2) out.add(tone(s, degree + 8));
        else out.add(tone(s, degree + 6));
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Escolhe quatro vozes entre 50 e 74 que contem o acorde e andam o minimo possivel. */
    private int[] voiceLead(int[] tones, int[] previous) {
        int[] best = null;
        double bestCost = 1e9;
        List<List<Integer>> options = new ArrayList<>();
        for (int t : tones) {
            List<Integer> o = new ArrayList<>();
            for (int p = Math.floorMod(t, 12) + 48; p <= 74; p += 12) if (p >= 50) o.add(p);
            options.add(o);
        }
        for (int a : options.get(0)) for (int b : options.get(1)) for (int c : options.get(2)) for (int d : options.get(3)) {
            int[] v = {a, b, c, d};
            java.util.Arrays.sort(v);
            double cost = 0;
            for (int i = 1; i < 4; i++) {
                int gap = v[i] - v[i - 1];
                if (gap < 2) cost += 14;
                if (gap < 5 && v[i] < 58) cost += 5;
                if (gap > 11) cost += 5;
            }
            if (previous == null) cost += Math.abs((v[0] + v[3]) / 2.0 - 61);
            else for (int i = 0; i < 4; i++) cost += Math.abs(v[i] - previous[i]);
            cost += Math.abs((v[0] + v[3]) / 2.0 - 62) * .35;
            if (cost < bestCost) { bestCost = cost; best = v; }
        }
        return best;
    }

    // ---- melodia ----

    /** Motivo de dois compassos: duracoes e passos na escala. */
    private record Motif(double[] rhythm, int[] steps) {
        /** Mesma ideia virada de cabeca para baixo, com o mesmo ritmo ou o ritmo ao contrario. */
        Motif answer(Random r) {
            int[] s = new int[steps.length];
            for (int i = 0; i < s.length; i++) s[i] = -steps[i];
            double[] d = rhythm.clone();
            if (r.nextBoolean() && d[d.length - 1] > 0) for (int i = 0; i < d.length; i++) d[i] = rhythm[d.length - 1 - i];
            return new Motif(d, s);
        }
    }

    private Motif motif() {
        double[] rhythm = (beats == 4 ? RHYTHM_4 : RHYTHM_3)[random.nextInt(beats == 4 ? RHYTHM_4.length : RHYTHM_3.length)];
        int[] steps = new int[rhythm.length];
        int before = 0;
        boolean leapt = false;
        for (int i = 1; i < steps.length; i++) {
            double r = random.nextDouble();
            int s = r < .62 ? 1 : r < .8 ? 2 : r < .95 && !leapt ? (random.nextBoolean() ? 4 : 3) : 1;
            int sign = Math.abs(before) >= 3 ? -Integer.signum(before) : random.nextDouble() < .58 ? 1 : -1;
            if (Math.abs(before) >= 3) s = 1;
            leapt |= s >= 3;
            steps[i] = before = s * sign;
        }
        return new Motif(rhythm, steps);
    }

    private void melody(Section s, Motif m, int bar, double t, double[] state, int center, double push) {
        int phrase = bar / 2 % 4;
        boolean cadence = phrase == 3;
        int degree = (int) Math.round(state[0]);
        double at = 0;
        // segunda frase sobe um degrau, terceira vai mais longe, quarta volta para casa
        degree += phrase == 1 ? 1 : phrase == 2 ? 2 : phrase == 3 ? -1 : 0;
        int lastStep = 0;
        for (int i = 0; i < m.rhythm.length; i++) {
            double d = Math.abs(m.rhythm[i]);
            if (cadence && at >= beats) break;
            if (m.rhythm[i] > 0) {
                int step = m.steps[i] * (phrase == 2 && i > m.rhythm.length / 2 ? -1 : 1);
                degree += step;
                if (degree > center + 9) degree -= 2 * Math.abs(step) + 2;
                if (degree < center - 4) degree += 2 * Math.abs(step) + 2;
                int chordDegree = s.path[(bar + (at >= beats ? 1 : 0)) % 8];
                boolean strong = at % beats < .01 || d >= 2;
                if (strong) degree = nearestChordTone(degree, chordDegree, lastStep);
                lastStep = step;
                double length = d;
                if (cadence && at + d >= beats - .01) length = Math.max(d, 2 * beats - at - 1);
                sing(s, tone(s, degree) + 12, t + at * beat, length * beat, push, strong, at);
            }
            at += d;
        }
        state[0] = degree + (center - degree) * .55;
    }

    private static int nearestChordTone(int degree, int root, int direction) {
        for (int d = 0; d < 4; d++) for (int sign : direction >= 0 ? new int[]{1, -1} : new int[]{-1, 1}) {
            int c = Math.floorMod(degree + d * sign - root, 7);
            if (c == 0 || c == 2 || c == 4) return degree + d * sign;
        }
        return degree;
    }

    private void sing(Section s, int pitch, double t, double length, double push, boolean strong, double at) {
        float accent = (float) ((strong ? 1 : .86) * (.9 + .18 * Math.sin(push * Math.PI)));
        switch (s.part) {
            case ALONE -> voice(lead, pitch, t, length, .50f * accent, -.12f);
            case LAYERS -> {
                voice(lead, pitch, t, length, .52f * accent, -.12f);
                if (strong) voice("piano", pitch + 12, t, length + 2, .20f * accent, .3f);
            }
            case ELSEWHERE -> voice(second, pitch, t, length, .48f * accent, .18f);
            case OPEN -> {
                voice(lead, pitch, t, length, .46f * accent, -.2f);
                voice(second, pitch - 12, t, length, .40f * accent, .22f);
                voice("violin", pitch, t, length, .30f * accent, -.45f);
            }
            case RETURN -> voice(random.nextInt(3) == 0 ? "piano" : lead, pitch, t, length, .30f * accent, 0);
            default -> {}
        }
    }

    /** Toca no registro em que o instrumento soa bem. */
    private void voice(String instrument, int pitch, double t, double length, float gain, float pan) {
        int[] range = range(instrument);
        while (pitch > range[1]) pitch -= 12;
        while (pitch < range[0]) pitch += 12;
        boolean plucked = plucked(instrument);
        float g = gain * (instrument.equals("psaltery") ? .35f : instrument.equals("bowed_vibes") ? .75f : instrument.equals("flute") ? .8f : 1);
        note(instrument, pitch, t, plucked ? length + 2.5 : length * .97, g, pan, plucked ? .002 : .11, plucked ? 1.8 : .55, .5);
    }

    private static int[] range(String i) {
        return switch (i) {
            case "cello" -> new int[]{40, 69};
            case "viola" -> new int[]{53, 77};
            case "violin" -> new int[]{60, 86};
            case "horn" -> new int[]{43, 65};
            case "flute" -> new int[]{64, 88};
            case "clarinet" -> new int[]{52, 80};
            case "bowed_vibes" -> new int[]{60, 88};
            case "psaltery" -> new int[]{70, 92};
            case "piano" -> new int[]{40, 92};
            case "strum" -> new int[]{40, 76};
            case "kalimba" -> new int[]{52, 88};
            case "chime" -> new int[]{60, 93};
            case "pizz" -> new int[]{30, 57};
            default -> new int[]{36, 92};
        };
    }

    private static boolean plucked(String i) {
        return switch (i) { case "piano", "harp", "strum", "chime", "kalimba", "pizz", "drum" -> true; default -> false; };
    }

    // ---- camadas ----

    private void bass(Section s, int degree, double t, int bar, double push) {
        int root = Math.floorMod(tone(s, degree) - 28, 12) + 28;
        if (root < 31) root += 12;
        double whole = beats * beat;
        switch (s.part) {
            case LAYERS -> note("pizz", root, t, 2, .42f, 0, .002, .5, .25);
            case ELSEWHERE -> { if (bar % 2 == 0) note("cello", root + 12, t, whole * 2, .22f, -.1f, .9, 1.4, .4); }
            case OPEN -> {
                note("bass", root, t, whole, .40f, 0, .25, .8, .3);
                note("pizz", root, t, 2, .40f, 0, .002, .5, .25);
                if (push > .3) note("pizz", root + 7 > 55 ? root : root + 7, t + (beats - 1) * beat, 1, .24f, 0, .002, .4, .25);
            }
            case RETURN -> { if (bar % 2 == 0) note("cello", root + 12, t, whole * 2, .17f, -.1f, 1.2, 2, .5); }
            default -> {}
        }
    }

    private void pad(Section s, int[] v, double t, double push) {
        float g = switch (s.part) {
            case BIRTH -> 0;
            case ALONE -> push < .45 ? 0 : .07f;
            case LAYERS -> .10f + .05f * (float) push;
            case ELSEWHERE -> .16f;
            case OPEN -> .19f + .05f * (float) Math.sin(push * Math.PI);
            case RETURN -> .10f * (1 - (float) push * .7f);
        };
        if (g == 0) return;
        float[] pans = {-.4f, .35f, -.1f, .5f};
        double whole = beats * beat;
        for (int i = 0; i < 4; i++) {
            String who = v[i] < 57 ? "cello" : v[i] < 67 ? "viola" : "violin";
            note(who, v[i], t, whole * 1.02, g, pans[i], Math.min(1.1, whole * .35), 1.6, .6);
            if (palette.organ && s.part != Part.ALONE) note("organ", v[i], t, whole, g * .4f, -pans[i], 1.2, 2, .6);
        }
        if (s.part == Part.OPEN) note("horn", Math.min(65, v[1]), t, whole, g * .8f, .1f, .5, 1.2, .6);
    }

    /** Dedilhado: sobe e desce pelo acorde em ondas, sempre no mesmo desenho dentro da parte. */
    private void pattern(Section s, int degree, int[] v, double t, int bar, double push) {
        int per = switch (s.part) { case BIRTH -> 1; case ALONE -> traits.wind() > .3 ? 2 : 1; case LAYERS -> 2; case ELSEWHERE -> 1; case OPEN -> pluck.equals("harp") ? 4 : 2; case RETURN -> 1; };
        float g = switch (s.part) { case BIRTH -> .22f; case ALONE -> .22f; case LAYERS -> .27f; case ELSEWHERE -> .20f; case OPEN -> .25f; case RETURN -> .22f * (1 - (float) push * .6f); };
        if (s.part == Part.BIRTH && bar < 1) return;
        int root = tone(s, degree);
        int[] pool = {root - (pluck.equals("chime") || pluck.equals("kalimba") ? 0 : 12), v[0], v[1], v[2], v[3], v[1] + 12, v[2] + 12};
        int[] wave = beats == 3 ? new int[]{0, 2, 3, 4, 3, 1, 0, 2, 4, 5, 4, 2} : new int[]{0, 2, 3, 4, 1, 3, 4, 2, 0, 2, 4, 5, 6, 4, 3, 2};
        int count = beats * per;
        int[] range = range(pluck);
        for (int i = 0; i < count; i++) {
            if (s.part == Part.RETURN && random.nextDouble() < push * .7) continue;
            if (per == 1 && i % beats == beats - 1 && random.nextDouble() < .5) continue;
            int p = pool[wave[(i * (per == 1 ? 2 : 1)) % wave.length]];
            while (p > range[1]) p -= 12;
            while (p < range[0]) p += 12;
            float a = i == 0 ? 1 : i % per == 0 ? .74f : .56f;
            note(pluck, p, t + i * beat / per, 2.6, g * a, (float) (.35 * Math.sin(i * .9)), .002, 1.6, .4);
        }
    }

    /** Linha interna que so aparece na parte aberta: notas longas em movimento contrario. */
    private void counter(Section s, int[] v, double t) {
        String who = lead.equals("cello") || second.equals("cello") ? "clarinet" : "cello";
        voice(who, v[2], t + beat, (beats - 1) * beat, .24f, .3f);
        voice(who, v[1], t + beats * beat, beats * beat, .22f, .3f);
    }

    private void sparkle(Section s, int degree, double t, double push) {
        int d = degree + (random.nextBoolean() ? 4 : 2) + 14;
        voice(palette.color, tone(s, d), t + beat * random.nextInt(2), plucked(palette.color) ? 3 : beats * beat * 1.4, s.part == Part.OPEN ? .18f : .22f, random.nextBoolean() ? .55f : -.55f);
    }

    private void drum(double t, int bar) {
        note("drum", 36 - traits.gravity(), t, 1.5, .5f, 0, .001, .3, .35);
        if (bar % 2 == 1) note("drum", 38, t + (beats - 1) * beat, 1.2, .24f, 0, .001, .3, .35);
    }

    /** Piano ao contrario que puxa a proxima parte. */
    private void pull(Section s, double when) {
        int p = tone(s, s.path[0] + 4) + 12;
        for (int i = 0; i < 2; i++) notes.add(new Score.Note("piano", p + i * 7 > 90 ? p : p + (i == 0 ? 0 : 12), (float) (when - 3.6), 3.55f, .30f, i == 0 ? -.4f : .4f, 1.6f, .05f, .7f, true));
    }

    private void beds(float seconds, float thin, float back) {
        float full = palette == Palette.VOID ? .5f : .34f + .22f * traits.wind();
        for (int i = 0; i < 2; i++) {
            float pan = i == 0 ? -.7f : .7f, detune = i == 0 ? 60 : 59.3f;
            notes.add(new Score.Note(palette.bed, detune, .01f, thin - 6, full, pan, 5, 14, .2f, false));
            notes.add(new Score.Note(palette.bed, detune - .4f, Math.max(8, thin - 10), back - thin + 14, full * .22f, pan, 8, 10, .2f, false));
            notes.add(new Score.Note(palette.bed, detune, back, seconds - back - 6.5f, full * .9f, pan, 9, 6, .2f, false));
            if (traits.pressure() < .1f || palette.organ) notes.add(new Score.Note("bed_deep", detune - 2, 1, seconds - 8, .16f, pan, 6, 6, .2f, false));
        }
    }

    private void note(String instrument, double pitch, double t, double length, float gain, float pan, double attack, double release, double send) {
        double wander = .06 * Math.sin(t * .31 + wanderPhase);
        double human = random.nextGaussian() * (plucked(instrument) ? .008 : .016);
        float g = gain * (float) (1 + random.nextGaussian() * .06);
        notes.add(new Score.Note(instrument, (float) pitch, (float) Math.max(.02, t + wander + human), (float) length, g, pan, (float) attack, (float) release, (float) send, false));
    }

    private String pick(String[] options) { return options[random.nextInt(options.length)]; }
}
