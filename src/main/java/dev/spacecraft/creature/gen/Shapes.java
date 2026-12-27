package dev.spacecraft.creature.gen;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** As pecas desenhadas em gen/shapes.txt: corpos, cabecas e dorsos, ainda no tamanho de fabrica. */
public final class Shapes {
    static final String FACES = "FBRLTD";

    /** Um retangulo pintado a mao numa face. */
    record Stamp(int face, int x, int y, int w, int h, char color) {}

    record Cube(float x, float y, float z, float w, float h, float d, char tint, List<Stamp> stamps) {}

    record Joint(String name, String parent, float[] at, float[] turn, List<Cube> cubes) {}

    /** Encaixe: head, top, side_right, side_left, tail, bottom. Os numeros depois da posicao dependem do tipo. */
    record Mount(String name, String parent, float[] v) {}

    record Part(String id, float width, float height, float length, List<Joint> joints, List<Mount> mounts) {}

    final Map<String, Part> bodies = new HashMap<>(), heads = new HashMap<>(), backs = new HashMap<>();

    public static Shapes read(Reader in) throws IOException {
        Shapes s = new Shapes();
        Part part = null;
        List<Joint> open = List.of();
        BufferedReader r = new BufferedReader(in);
        int n = 0;
        for (String line; (line = r.readLine()) != null; ) {
            n++;
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.trim().split("\\s+");
            try {
                switch (f[0]) {
                    case "@body" -> s.bodies.put(f[1], part = new Part(f[1], num(f, 2), num(f, 3), num(f, 4), new ArrayList<>(), new ArrayList<>()));
                    case "@head" -> s.heads.put(f[1], part = new Part(f[1], 8, 8, 8, new ArrayList<>(), new ArrayList<>()));
                    case "@back" -> s.backs.put(f[1], part = new Part(f[1], 10, 8, 16, new ArrayList<>(), new ArrayList<>()));
                    case "b" -> {
                        String parent = f[2].equals("-") ? null : f[2];
                        float[] at = nums(f, 3, 3), turn = nums(f, 6, 3);
                        open = new ArrayList<>();
                        if (f[1].contains("{}")) {
                            open.add(new Joint(side(f[1], "right"), side(parent, "right"), at, turn, new ArrayList<>()));
                            open.add(new Joint(side(f[1], "left"), side(parent, "left"), new float[] {-at[0], at[1], at[2]},
                                    new float[] {turn[0], -turn[1], -turn[2]}, new ArrayList<>()));
                        } else open.add(new Joint(f[1], parent, at, turn, new ArrayList<>()));
                        part.joints.addAll(open);
                    }
                    case "c" -> {
                        float[] v = nums(f, 1, 6);
                        char tint = f.length > 7 ? f[7].charAt(0) : 'm';
                        for (int i = 0; i < open.size(); i++)
                            open.get(i).cubes.add(new Cube(i == 0 ? v[0] : -v[0] - v[3], v[1], v[2], v[3], v[4], v[5], tint, new ArrayList<>()));
                    }
                    case "s" -> {
                        int face = FACES.indexOf(f[1]), x = (int) num(f, 2), y = (int) num(f, 3), w = (int) num(f, 4), h = (int) num(f, 5);
                        for (int i = 0; i < open.size(); i++) {
                            List<Cube> cubes = open.get(i).cubes;
                            Cube c = cubes.get(cubes.size() - 1);
                            // o lado esquerdo e o espelho: troca as laterais e inverte a face
                            int k = i == 0 ? face : face == 2 ? 3 : face == 3 ? 2 : face;
                            c.stamps.add(new Stamp(k, i == 0 ? x : Math.round(face == 2 || face == 3 ? c.d : c.w) - x - w, y, w, h, f[6].charAt(0)));
                        }
                    }
                    case "m" -> {
                        float[] v = nums(f, 3, f.length - 3);
                        if (f[1].contains("{}")) {
                            float[] m = v.clone();
                            m[0] = -m[0];
                            part.mounts.add(new Mount(side(f[1], "right"), side(f[2], "right"), v));
                            part.mounts.add(new Mount(side(f[1], "left"), side(f[2], "left"), m));
                        } else part.mounts.add(new Mount(f[1], f[2], v));
                    }
                    default -> throw new IOException("linha desconhecida");
                }
            } catch (RuntimeException e) {
                throw new IOException("shapes.txt, linha " + n + ": " + line, e);
            }
        }
        return s;
    }

    private static String side(String name, String side) { return name == null ? null : name.replace("{}", side); }

    private static float num(String[] f, int i) { return Float.parseFloat(f[i]); }

    private static float[] nums(String[] f, int from, int count) {
        float[] v = new float[count];
        for (int i = 0; i < count && from + i < f.length; i++) v[i] = num(f, from + i);
        return v;
    }
}
