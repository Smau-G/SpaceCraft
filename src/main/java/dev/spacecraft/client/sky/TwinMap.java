package dev.spacecraft.client.sky;

import dev.spacecraft.rift.Approach;

/** Pinta a outra Terra a partir do mapa da Terra do jogador: os mesmos continentes, com outro destino. */
final class TwinMap {
    private static final int S = 7717;

    private TwinMap() {}

    static MapTexture.Painter painter(Approach.Fate fate, MapTexture.Painter earth) {
        return (x, y, z) -> {
            int c = earth.argb(x, y, z), rgb = c & 0xFFFFFF, r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            boolean water = b > r * 1.25 && b > g * 1.05;
            double light = (r * 0.3 + g * 0.55 + b * 0.15) / 255, fine = Noise3.fbm(x * 22, y * 22, z * 22, 4, S), wide = Noise3.fbm(x * 4, y * 4, z * 4, 4, S + 1);
            double vein = 1 - Math.abs(Noise3.fbm(x * 9 + wide * 2, y * 9, z * 9, 4, S + 2) - 0.5) * 16;
            int lamp = 0, o;
            switch (fate) {
                case FROZEN -> {
                    if (water) o = vein > 0.35 ? 0x4F7FA8 : Noise3.mix(0xA9C8DE, 0xE6F1F8, step(wide * 0.6 + fine * 0.5));
                    else o = Noise3.mix(0xB9C7D6, 0xFAFCFF, step(light * 0.8 + fine * 0.4));
                    if (!water && fine > 0.66) o = 0x71808E;
                }
                case DRY -> {
                    if (water) o = vein > 0.5 ? 0xF1E9D6 : Noise3.mix(0x8C6B4C, 0xCDB493, step(light * 1.1 + fine * 0.5));
                    else o = Noise3.mix(0x9A5B30, 0xE3B473, step(light * 0.7 + fine * 0.6));
                }
                case BURNT -> {
                    o = water ? Noise3.mix(0x15181D, 0x2B2F36, step(fine)) : Noise3.mix(0x2A211E, 0x5C4B43, step(light * 0.5 + fine * 0.6));
                    if (vein > 0.45 && !water) { lamp = (int) (110 + 145 * Noise3.clamp(vein)); o = Noise3.mix(0xA8330C, 0xFFB03A, Noise3.clamp(vein)); }
                }
                case CITY -> {
                    // o mundo inteiro virou uma cidade: quarteiroes ate no mar raso
                    int cell = Noise3.hash((int) Math.floor(x * 70), (int) Math.floor(y * 70), (int) Math.floor(z * 70), S + 5) >>> 28;
                    if (water && light < 0.33) o = 0x18304E;
                    else { o = Noise3.mix(0x4B4F5A, 0xA9A79F, step(cell / 15.0 * 0.7 + fine * 0.35)); lamp = cell > 4 ? 120 + cell * 9 : 40; }
                }
                default -> {
                    if (water) o = Noise3.mix(0x0F3B3E, 0x2E8A83, step(light * 1.5));
                    else if (g > r && g > b) o = Noise3.mix(0x5C1230, 0xD8486A, step(light * 1.2 + (fine - 0.5) * 0.6));
                    else o = Noise3.mix(rgb, 0xF0C9C0, 0.35);
                }
            }
            double j = Noise3.rnd((int) Math.floor(x * 163), (int) Math.floor(y * 163), (int) Math.floor(z * 163), S + 10) - 0.5;
            return 255 - lamp << 24 | Noise3.scale(o, 1 + j * 0.10) & 0xFFFFFF;
        };
    }

    private static double step(double t) { return Math.round(Noise3.clamp(t) * 6) / 6.0; }
}
