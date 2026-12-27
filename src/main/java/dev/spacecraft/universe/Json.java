package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Leitor e escritor mínimo de JSON. No mod, pode ser trocado pelo Gson que vem com o jogo. */
public final class Json {
    private final Object value; // Map, List, String, Double, Boolean ou null
    private final String path;  // para o erro dizer onde foi

    private Json(Object value, String path) {
        this.value = value;
        this.path = path;
    }

    public static Json parse(String text, String name) {
        Parser p = new Parser(text, name);
        Object v = p.value();
        p.space();
        if (p.at != text.length()) throw p.error("sobrou texto");
        return new Json(v, name);
    }

    public boolean has(String key) {
        return value instanceof Map<?, ?> m && m.get(key) != null;
    }

    public Json get(String key) {
        if (!has(key)) throw new IllegalArgumentException("Falta " + path + "." + key);
        return new Json(((Map<?, ?>) value).get(key), path + "." + key);
    }

    public List<Json> list() {
        List<Json> out = new ArrayList<>();
        int i = 0;
        for (Object o : (List<?>) cast(List.class)) out.add(new Json(o, path + "[" + i++ + "]"));
        return out;
    }

    public Map<String, Json> map() {
        Map<String, Json> out = new LinkedHashMap<>();
        ((Map<?, ?>) cast(Map.class)).forEach((k, v) -> out.put((String) k, new Json(v, path + "." + k)));
        return out;
    }

    public String str() { return (String) cast(String.class); }
    public String str(String key) { return get(key).str(); }
    public double num() { return (Double) cast(Double.class); }
    public double num(String key) { return get(key).num(); }
    public boolean bool(String key) { return (Boolean) get(key).cast(Boolean.class); }
    public List<Json> list(String key) { return get(key).list(); }
    public List<String> strings() { return list().stream().map(Json::str).toList(); }
    public List<String> strings(String key) { return get(key).strings(); }

    public Range range() {
        List<Json> v = list();
        if (v.size() != 2) throw new IllegalArgumentException("Esperava [min, max] em " + path);
        return new Range(v.get(0).num(), v.get(1).num());
    }

    public Range range(String key) { return get(key).range(); }

    private Object cast(Class<?> type) {
        if (!type.isInstance(value)) throw new IllegalArgumentException("Esperava " + type.getSimpleName() + " em " + path);
        return value;
    }

    /** Escreve Map, List, String, Number, Boolean e null. Até a profundidade dada quebra linha. */
    public static String write(Object v, int breakDepth) {
        StringBuilder sb = new StringBuilder();
        write(sb, v, breakDepth, 0);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object v, int breaks, int depth) {
        if (v instanceof Map<?, ?> m) {
            sb.append('{');
            String sep = "";
            for (Map.Entry<?, ?> e : m.entrySet()) {
                sb.append(sep);
                if (depth < breaks) newline(sb, depth + 1);
                quote(sb, (String) e.getKey());
                sb.append(':');
                write(sb, e.getValue(), breaks, depth + 1);
                sep = ",";
            }
            sb.append('}');
        } else if (v instanceof List<?> l) {
            sb.append('[');
            String sep = "";
            for (Object o : l) {
                sb.append(sep);
                if (depth < breaks) newline(sb, depth + 1);
                write(sb, o, breaks, depth + 1);
                sep = ",";
            }
            sb.append(']');
        } else if (v instanceof Double d) {
            sb.append(d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString(d.longValue()) : d.toString());
        } else if (v instanceof String s) {
            quote(sb, s);
        } else {
            sb.append(v);
        }
    }

    private static void newline(StringBuilder sb, int depth) {
        sb.append('\n').append(" ".repeat(depth));
    }

    private static void quote(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 32) sb.append(' ');
            else sb.append(c);
        }
        sb.append('"');
    }

    private static final class Parser {
        private final String s, name;
        private int at;

        Parser(String s, String name) {
            this.s = s;
            this.name = name;
        }

        IllegalArgumentException error(String why) {
            return new IllegalArgumentException(name + ", posição " + at + ": " + why);
        }

        void space() {
            while (at < s.length() && Character.isWhitespace(s.charAt(at))) at++;
        }

        char peek() {
            space();
            if (at >= s.length()) throw error("fim inesperado");
            return s.charAt(at);
        }

        void expect(char c) {
            if (peek() != c) throw error("esperava " + c);
            at++;
        }

        boolean take(char c) {
            if (peek() != c) return false;
            at++;
            return true;
        }

        Object value() {
            char c = peek();
            if (c == '{') {
                at++;
                Map<String, Object> m = new LinkedHashMap<>();
                if (take('}')) return m;
                do {
                    peek();
                    String k = string();
                    expect(':');
                    m.put(k, value());
                } while (take(','));
                expect('}');
                return m;
            }
            if (c == '[') {
                at++;
                List<Object> l = new ArrayList<>();
                if (take(']')) return l;
                do l.add(value()); while (take(','));
                expect(']');
                return l;
            }
            if (c == '"') return string();
            if (word("true")) return Boolean.TRUE;
            if (word("false")) return Boolean.FALSE;
            if (word("null")) return null;
            int start = at;
            while (at < s.length() && "+-.eE0123456789".indexOf(s.charAt(at)) >= 0) at++;
            if (start == at) throw error("valor inválido");
            return Double.parseDouble(s.substring(start, at));
        }

        boolean word(String w) {
            if (!s.startsWith(w, at)) return false;
            at += w.length();
            return true;
        }

        String string() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (at >= s.length()) throw error("texto sem fim");
                char c = s.charAt(at++);
                if (c == '"') return sb.toString();
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = s.charAt(at++);
                switch (e) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        sb.append((char) Integer.parseInt(s.substring(at, at + 4), 16));
                        at += 4;
                    }
                    default -> sb.append(e);
                }
            }
        }
    }
}
