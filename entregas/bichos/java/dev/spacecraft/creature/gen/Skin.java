package dev.spacecraft.creature.gen;

/**
 * Pinta a pele pixel a pixel. Cada pixel sabe onde fica no corpo do bicho, entao faixas, placas e manchas seguem de uma
 * caixa para a outra sem emenda. As cores saem de escadas de sete tons: sombra puxa para o azul, luz puxa para o quente.
 */
public final class Skin {
    /** Cores em 0xRRGGBB. */
    public record Colors(int main, int second, int horn, int glow) {}

    public final int size;
    /** ARGB. */
    public final int[] base, glow;
    public boolean lit, sheer;

    private final int seed;
    private final String skin, pattern;
    private final int[] main, second, horn, light;
    private final Sculpt s;

    private Skin(Sculpt s, String skin, String pattern, Colors c, int seed) {
        this.s = s;
        this.skin = skin;
        this.pattern = pattern;
        this.seed = seed;
        size = s.texture;
        base = new int[size * size];
        glow = new int[size * size];
        main = ramp(c.main, skin);
        second = ramp(c.second, skin.equals("metal") || skin.equals("fur") ? skin : "skin");
        horn = ramp(c.horn, "shell");
        light = ramp(c.glow, "light");
        sheer = skin.equals("translucent") || skin.equals("glass");
    }

    public static Skin paint(Sculpt s, String skin, String pattern, Colors c, int seed) {
        Skin k = new Skin(s, skin, pattern, c, seed);
        for (Sculpt.Bone o : s.bones) for (Sculpt.Box b : o.boxes) k.box(o, b);
        return k;
    }

    private void box(Sculpt.Bone o, Sculpt.Box b) {
        for (int k = 0; k < 6; k++) {
            int fw = b.faceW(k), fh = b.faceH(k);
            // folha sem espessura: so uma das duas faces, senao elas brigam na tela
            if (fw == 0 || fh == 0 || b.d == 0 && k == 1 || b.w == 0 && k == 3 || b.h == 0 && k == 5) continue;
            boolean sheet = b.w == 0 || b.h == 0 || b.d == 0;
            int u = b.u + (k == 2 ? 0 : k == 0 || k == 4 ? b.d : k == 1 ? 2 * b.d + b.w : b.d + b.w), v = b.v + (k >= 4 ? 0 : b.d);
            char[] over = new char[fw * fh];
            for (int[] t : b.stamps) if (t[0] == k)
                for (int y = t[2]; y < t[2] + t[4] && y < fh; y++) for (int x = t[1]; x < t[1] + t[3] && x < fw; x++) if (x >= 0 && y >= 0) over[y * fw + x] = (char) t[5];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                float lx = k == 1 ? b.w - x - 0.5F : k == 2 ? 0 : k == 3 ? b.w : x + 0.5F, ly = k == 4 ? 0 : k == 5 ? b.h : y + 0.5F;
                float lz = k == 0 ? 0 : k == 1 ? b.d : k == 2 ? b.d - x - 0.5F : k == 3 ? x + 0.5F : b.d - y - 0.5F;
                double[] p = Sculpt.at(o, b.x + lx, b.y + ly, b.z + lz);
                char mark = over[y * fw + x];
                if (mark == '_' || sheet && torn(b, k, x, y, fw, fh)) continue;
                int at = (v + y) * size + u + x;
                pixel(at, b, k, x, y, fw, fh, p, mark, sheet);
            }
        }
    }

    /** Borda roida das folhas e das membranas, para nao terminarem retas. */
    private boolean torn(Sculpt.Box b, int k, int x, int y, int fw, int fh) {
        if (fw < 3 || fh < 3) return false;
        int e = hash(b.u + (k >= 4 ? x : y), b.v, 5) % 3;
        if (k >= 4) return y < Math.min(e, fh / 4) || hash(b.u + y, 3, b.v) % 3 == 0 && (x == 0 || x == fw - 1);
        int top = hash(b.u + x / 2, b.v, 9) % 3;
        return y < Math.min(top, fh / 4) || hash(b.u, y, b.v) % 4 == 0 && x == fw - 1;
    }

    private void pixel(int at, Sculpt.Box b, int k, int x, int y, int fw, int fh, double[] p, char mark, boolean sheet) {
        float X = (float) p[0], Y = (float) p[1], Z = (float) p[2];
        // 0 na frente e no alto, 1 atras e embaixo
        float along = (float) ((Z - s.minZ) / Math.max(1, s.maxZ - s.minZ)), down = (float) ((Y - s.minY) / Math.max(1, s.maxY - s.minY));
        float tone = 3.1F + (k == 4 ? 0.9F : k == 5 ? -1.4F : 0.45F - 1.0F * y / Math.max(1, fh)) - 0.5F * down;
        if (sheet) tone = 3.4F - 0.9F * y / fh;
        char tint = mark == '2' || mark == 'h' || mark == 'g' ? mark : b.tint;
        int alpha = 255;
        float shine = 0;

        if (tint == 'm' || tint == '2') {
            tone += material(k, x, y, fw, fh, X, Y, Z);
            if (tint == 'm') {
                float r = pattern(k, y, fh, X, Y, Z, along, down);
                if (r >= 10) { tint = '2'; tone += r - 10; }
                else if (r <= -10) { tint = 'g'; tone = 3.5F + (r + 10); }
                else tone += r;
            } else if (sheet) tone += (hash(b.u + x, 1, b.v) % 3 == 0 ? -1 : 0) + (y > fh * 3 / 4 ? -0.6F : 0);
            if (sheer) alpha = sheet ? 130 : k == 4 ? 190 : 165;
        } else if (tint == 'h') {
            // chifre e garra: aneis e ponta clara
            tone += (noise(X / 2, Y / 2, Z / 2) - 0.5F) * 1.6F + (Math.floorMod((int) (Y + Z), 3) == 0 ? -0.7F : 0.2F);
        } else if (tint == 'g') {
            shine = 1;
            boolean edge = x == 0 || y == 0 || x == fw - 1 || y == fh - 1;
            if (b.tint == 'g') tone = 3.2F + (edge ? 0.7F : 0) + (noise(X / 2.5F, Y / 2.5F, Z / 2.5F) - 0.5F) * 2.6F - 1.2F * y / Math.max(1, fh);
            else tone = 3.8F;
        } else tone = tone * 0.35F;

        int[] r = tint == '2' ? second : tint == 'h' ? horn : tint == 'g' ? light : main;
        int i = Math.max(0, Math.min(6, Math.round(tone)));
        int c = r[i];
        switch (mark) {
            case 'k' -> { c = 0x0E0B12; alpha = 255; shine = 0; }
            case 'w' -> { c = 0xFFFFFF; alpha = 255; }
            case 'd' -> c = r[Math.max(0, i - 2)];
            case 'l' -> c = r[Math.min(6, i + 1)];
            default -> {}
        }
        base[at] = alpha << 24 | c;
        if (shine > 0) {
            glow[at] = 0xFF000000 | dim(c, 0.55F + 0.45F * i / 6);
            lit = true;
        }
    }

    // ---------------------------------------------------------------- materia

    private float material(int k, int x, int y, int fw, int fh, float X, float Y, float Z) {
        boolean wall = k < 4;
        float n = noise(X / 4, Y / 4, Z / 4) * 0.65F + noise(X / 1.8F, Y / 1.8F, Z / 1.8F) * 0.35F;
        switch (skin) {
            case "fur": {
                // tufos: cada coluna tem o seu comprimento, ponta clara e um vao escuro
                int col = Math.round(k == 0 || k == 1 ? X : Z), a = hash(col, k == 0 || k == 1 ? 7 : 3, seed);
                if (!wall) return (n - 0.5F) * 2.4F + ((Math.round(X) + Math.round(Z)) % 3 == 0 ? 0.4F : 0);
                int len = 4 + a % 4, q = Math.floorMod(Math.round(Y) + a / 7, len);
                return (n - 0.5F) * 1.6F + (q == 0 ? 0.9F : q == len - 1 ? -0.9F : 0) + (a % 5 == 0 ? -0.4F : 0);
            }
            case "shell": {
                // placas atravessadas, curvas para tras nas laterais
                float seam = Z + Math.abs(X) * 0.12F - (wall ? 0 : 0);
                int q = Math.floorMod(Math.round(seam), 5);
                float spec = k == 4 && Math.abs(X) < 2.5F && q == 2 ? 1 : 0;
                return (q == 0 ? -1.4F : q == 1 ? 0.9F : 0) + (n - 0.5F) * 1.2F + spec;
            }
            case "stone": {
                float crack = Math.abs(noise(X / 5 + 9, Y / 5, Z / 5) - 0.5F);
                return (n > 0.62F ? 1 : n < 0.4F ? -1 : 0) + (crack < 0.022F ? -1.8F : 0) + (hash(Math.round(X), Math.round(Y), Math.round(Z)) % 23 == 0 ? 0.8F : 0);
            }
            case "metal": {
                boolean top = y == 0 || x == 0, low = y == fh - 1 || x == fw - 1;
                float brushed = (hash(Math.round(Y), Math.round(Z / 5), seed) % 3 - 1) * 0.35F;
                boolean rivet = fw > 5 && fh > 5 && (x == 1 || x == fw - 2) && (y == 1 || y == fh - 2);
                return (top ? 1.3F : low ? -1.2F : 0) + brushed + (rivet ? 1.4F : 0) + (n - 0.5F) * 0.8F;
            }
            case "crystal": case "ice": case "glass": {
                // facetas: o pixel pega o tom da pedra mais proxima; o risco claro fica na divisa
                float a = 9, b = 9;
                int who = 0, cx = (int) Math.floor(X / 5), cy = (int) Math.floor(Y / 5), cz = (int) Math.floor(Z / 5);
                for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j++) for (int l = -1; l < 2; l++) {
                    int g = hash(cx + i, cy + j, cz + l);
                    float dx = X / 5 - (cx + i + (g & 15) / 15F), dy = Y / 5 - (cy + j + (g >> 4 & 15) / 15F), dz = Z / 5 - (cz + l + (g >> 8 & 15) / 15F);
                    float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d < a) { b = a; a = d; who = g; } else if (d < b) b = d;
                }
                float edge = b - a < 0.09F ? 1.2F : 0, spread = skin.equals("crystal") ? 2.6F : 1.4F;
                return ((who >> 12 & 7) / 7F - 0.5F) * spread + edge;
            }
            case "wax": {
                int col = Math.round(k == 0 || k == 1 ? X : Z), a = hash(col / 2, 11, seed) % 5;
                return wall && y <= a ? 0.8F : wall && y == a + 1 ? -0.7F : (n - 0.5F) * 0.9F;
            }
            case "translucent":
                return (n - 0.5F) * 1.4F + (y == 0 ? 0.8F : 0);
            default: // pele lisa
                return (n > 0.63F ? 0.8F : n < 0.38F ? -0.8F : 0) + (hash(Math.round(X / 2), Math.round(Y / 2), Math.round(Z / 2)) % 17 == 0 ? -0.6F : 0);
        }
    }

    // ---------------------------------------------------------------- desenho

    /** Soma no tom; 10 ou mais = segunda cor (o resto vai para o tom); -10 ou menos = aceso. */
    private float pattern(int k, int y, int fh, float X, float Y, float Z, float along, float down) {
        float ax = Math.abs(X), wob = noise(X / 5 + 3, Y / 5, Z / 5) - 0.5F;
        switch (pattern) {
            case "bands": {
                float step = 5 + 5 * Math.max(0, along);
                return Math.floorMod(Math.round(Z + wob * 5 + Y * 0.25F), Math.round(step)) < step * 0.38F && k != 5 ? 10 : 0;
            }
            case "spots": {
                if (down > 0.72F) return 0;
                int cx = Math.floorDiv(Math.round(X), 5), cy = Math.floorDiv(Math.round(Y), 5), cz = Math.floorDiv(Math.round(Z), 5), h = hash(cx, cy, cz);
                if (h % 5 > 2) return 0;
                float dx = X - (cx * 5 + 1 + h / 5 % 3), dy = Y - (cy * 5 + 1 + h / 15 % 3), dz = Z - (cz * 5 + 1 + h / 45 % 3), r = 1.1F + (1 - down) * 1.1F;
                float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                return d < r ? 9.8F + (d > r - 0.8F ? 0 : 0.6F) : 0;
            }
            case "belly_fade": {
                float edge = 0.52F + wob * 0.3F;
                if (down > edge) return 10.6F;
                return down > edge - 0.08F && Math.floorMod(Math.round(X) + Math.round(Z), 2) == 0 ? 10.2F : 0;
            }
            case "plate_edges": {
                int q = Math.floorMod(Math.round(Z + ax * 0.12F), 5);
                return q == 1 ? 11 : q == 0 ? -0.8F : 0;
            }
            case "glow_lines": {
                float lane = Math.abs(Y - (float) (s.minY + (s.maxY - s.minY) * 0.38) - 1.6F * (float) Math.sin(Z / 6));
                if (k < 4 && lane < 0.6F) return -10;
                if (k == 4 && ax < 0.8F && Math.floorMod(Math.round(Z), 6) < 4) return -9.9F - 1;
                return 0;
            }
            case "cracks": {
                float c = Math.abs(noise(X / 6 + 20, Y / 6, Z / 6) - 0.5F);
                return c < 0.025F ? -10 : c < 0.055F ? -1.6F : 0;
            }
            case "marble": {
                float m = (float) Math.sin((X + Y * 0.7F + Z) / 3.2F + wob * 9);
                return m > 0.45F ? 10 + (m > 0.8F ? 0.5F : 0) : m < -0.92F ? -0.9F : 0;
            }
            case "false_eyes": {
                // dois olhos grandes no dorso ou no flanco
                double cz = s.minZ + (s.maxZ - s.minZ) * 0.62;
                float r = (float) Math.max(2.2, Math.min(5, s.maxX * 0.34)), d = (float) Math.hypot(k == 4 ? ax - s.maxX * 0.42 : (Y - s.minY) - (s.maxY - s.minY) * 0.3, Z - cz);
                if (k == 5 || k < 2) return down > 0.7F ? 10 : 0;
                return d < r * 0.38F ? -3 : d < r * 0.75F ? 11 : d < r ? -1.6F : 0;
            }
            case "facets": {
                int q = Math.floorMod(Math.round(X + Y), 6), w = Math.floorMod(Math.round(Z - Y), 6);
                return q + w > 7 ? 10.8F : q + w < 3 ? -0.8F : 0;
            }
            case "lichen": {
                float m = noise(X / 3.4F + 40, Y / 3.4F, Z / 3.4F) + (k == 4 ? 0.10F : -0.06F) - 0.12F * down;
                return m > 0.60F ? 10 + (m > 0.70F ? 1 : 0) : m > 0.57F ? -1 : 0;
            }
            default: return 0;
        }
    }

    // ---------------------------------------------------------------- cor e ruido

    private static final float[] VALUE = {0.34F, 0.48F, 0.64F, 0.81F, 1, 1.15F, 1.30F};

    static int[] ramp(int rgb, String skin) {
        float[] c = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        boolean light = skin.equals("light");
        // nem breu nem estourado: sobra espaco para sombra e luz
        float v = light ? Math.max(0.72F, c[2]) : Math.max(0.30F, Math.min(0.86F, c[2])), sat = c[1];
        if (skin.equals("ice")) { sat *= 0.75F; v = Math.max(v, 0.7F); }
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            float t = i - 3.6F, hue = c[0] * 360;
            float goal = t < 0 ? 245 : 52, turn = ((goal - hue + 540) % 360) - 180;
            hue += Math.signum(turn) * Math.min(Math.abs(turn), Math.abs(t) * (t < 0 ? 4.5F : 3.5F));
            float k = VALUE[i];
            if (skin.equals("metal")) k = 1 + (k - 1) * 1.25F;
            if (light) k = 0.55F + i * 0.105F;
            float vv = Math.max(0.07F, Math.min(1, v * k)), over = Math.max(0, v * k - 1);
            float ss = Math.max(0, Math.min(1, sat * (t < 0 ? 1 - t * 0.05F : 1 - t * 0.16F) - over * 0.7F - (light && i > 4 ? 0.25F * (i - 4) : 0)));
            r[i] = java.awt.Color.HSBtoRGB(((hue % 360) + 360) % 360 / 360, ss, vv) & 0xFFFFFF;
        }
        return r;
    }

    private static int dim(int c, float f) { return (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f); }

    private int hash(int x, int y, int z) {
        int h = seed * 0x27D4EB2D ^ x * 0x165667B1 ^ y * 0x9E3779B1 ^ z * 0x85EBCA77;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return (h ^ h >>> 15) & 0x7FFFFFFF;
    }

    private float noise(float x, float y, float z) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z);
        float a = x - i, b = y - j, c = z - k, sum = 0;
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        c = c * c * (3 - 2 * c);
        for (int n = 0; n < 8; n++)
            sum += (hash(i + (n & 1), j + (n >> 1 & 1), k + (n >> 2)) & 1023) / 1023F * ((n & 1) == 0 ? 1 - a : a) * ((n >> 1 & 1) == 0 ? 1 - b : b) * ((n >> 2) == 0 ? 1 - c : c);
        return sum;
    }
}
