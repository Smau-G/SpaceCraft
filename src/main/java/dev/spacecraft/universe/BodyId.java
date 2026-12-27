package dev.spacecraft.universe;

/**
 * Id estável: gen/x_y_z/i é um sistema, gen/x_y_z/i/3 é o planeta 3, gen/x_y_z/i/3/2 é a lua 2 dele
 * e gen/x_y_z/i/c1 é o cinturão 1. Só usa letras aceitas em ResourceLocation.
 */
public record BodyId(int x, int y, int z, int system, int planet, int moon, int belt) {
    public static String system(int x, int y, int z, int index) {
        return "gen/" + x + "_" + y + "_" + z + "/" + index;
    }

    public static BodyId parse(String id) {
        String[] p = id.split("/");
        String[] s = p.length >= 3 && p.length <= 5 && p[0].equals("gen") ? p[1].split("_") : new String[0];
        if (s.length != 3) throw new IllegalArgumentException("Id inválido: " + id);
        boolean belt = p.length == 4 && p[3].startsWith("c");
        return new BodyId(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(p[2]),
                p.length > 3 && !belt ? Integer.parseInt(p[3]) : 0, p.length > 4 ? Integer.parseInt(p[4]) : 0,
                belt ? Integer.parseInt(p[3].substring(1)) : 0);
    }
}
