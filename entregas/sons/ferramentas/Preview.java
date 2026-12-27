import dev.spacecraft.music.*;
import java.io.*; import java.nio.*; import java.nio.file.*; import java.util.*;
public class Preview {
    public static void main(String[] a) throws Exception {
        String js = Files.readString(Path.of("bank.json")); Map<String, List<SampleBank.Zone>> z = new HashMap<>();
        var m = java.util.regex.Pattern.compile("\"(\\w+)\": \\[((?:\\[[^\\]]*\\](?:, )?)*)\\]").matcher(js);
        while (m.find()) { List<SampleBank.Zone> l = new ArrayList<>(); var n = java.util.regex.Pattern.compile("\\[(-?\\d+), (-?\\d+), (-?\\d+)\\]").matcher(m.group(2)); while (n.find()) l.add(new SampleBank.Zone(Integer.parseInt(n.group(1)), Integer.parseInt(n.group(2)), Integer.parseInt(n.group(3)))); z.put(m.group(1), l); }
        SampleBank bank = new SampleBank(z, (i, k) -> { try { byte[] b = Files.readAllBytes(Path.of("raw/" + i + "_" + k + ".pcm")); short[] s = new short[b.length / 2]; ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s); return s; } catch (IOException e) { throw new UncheckedIOException(e); } });
        // nome semente pressao vento temp gravidade perigo mar
        for (String arg : a) { String[] q = arg.split(","); Traits t = new Traits(Long.parseLong(q[1]), f(q[2]), f(q[3]), f(q[4]), f(q[5]), f(q[6]), q[7].equals("1"));
            Score s = Composer.compose(t); if (!s.equals(Composer.compose(t))) throw new AssertionError("nao repete"); long t0 = System.nanoTime(); Synth y = new Synth(s, bank); float[] L = new float[4096], R = new float[4096];
            try (var o = new BufferedOutputStream(new FileOutputStream("out_" + q[0] + ".f32"))) { ByteBuffer b = ByteBuffer.allocate(4096 * 8).order(ByteOrder.LITTLE_ENDIAN); int n; while ((n = y.render(L, R)) > 0) { b.clear(); for (int i = 0; i < n; i++) { b.putFloat(L[i]); b.putFloat(R[i]); } o.write(b.array(), 0, n * 8); } }
            double sec = (System.nanoTime() - t0) / 1e9; System.out.printf("%s | %s | %.0f s, %d notas, %.0fx tempo real%n", q[0], s.summary(), s.seconds(), s.notes().size(), s.seconds() / sec); }
    }
    static float f(String s) { return Float.parseFloat(s); }
}
