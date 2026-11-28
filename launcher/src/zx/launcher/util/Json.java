package zx.launcher.util;

import java.util.*;

/** Parser/serializador JSON mínimo, sin dependencias externas. */
public final class Json {
    private final String s;
    private int p;

    private Json(String s) { this.s = s; }

    public static Object parse(String text) {
        Json j = new Json(text);
        Object v = j.val();
        j.ws();
        if (j.p != j.s.length()) throw j.err("texto extra");
        return v;
    }

    private RuntimeException err(String m) {
        return new IllegalArgumentException("JSON inválido (" + m + ") en la posición " + p);
    }

    private void ws() { while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++; }

    private void expect(char c) {
        ws();
        if (p >= s.length() || s.charAt(p) != c) throw err("se esperaba '" + c + "'");
        p++;
    }

    private Object val() {
        ws();
        if (p >= s.length()) throw err("fin inesperado");
        char c = s.charAt(p);
        if (c == '{') {
            p++;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            ws();
            if (s.charAt(p) == '}') { p++; return m; }
            while (true) {
                String k = str();
                expect(':');
                m.put(k, val());
                ws();
                char d = s.charAt(p++);
                if (d == '}') break;
                if (d != ',') throw err("se esperaba ',' o '}'");
            }
            return m;
        }
        if (c == '[') {
            p++;
            List<Object> l = new ArrayList<Object>();
            ws();
            if (s.charAt(p) == ']') { p++; return l; }
            while (true) {
                l.add(val());
                ws();
                char d = s.charAt(p++);
                if (d == ']') break;
                if (d != ',') throw err("se esperaba ',' o ']'");
            }
            return l;
        }
        if (c == '"') return str();
        if (s.startsWith("true", p)) { p += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p)) { p += 5; return Boolean.FALSE; }
        if (s.startsWith("null", p)) { p += 4; return null; }
        return num();
    }

    private String str() {
        expect('"');
        StringBuilder b = new StringBuilder();
        while (true) {
            if (p >= s.length()) throw err("cadena sin cerrar");
            char c = s.charAt(p++);
            if (c == '"') break;
            if (c == '\\') {
                char e = s.charAt(p++);
                switch (e) {
                    case 'n': b.append('\n'); break;
                    case 't': b.append('\t'); break;
                    case 'r': b.append('\r'); break;
                    case 'b': b.append('\b'); break;
                    case 'f': b.append('\f'); break;
                    case 'u': b.append((char) Integer.parseInt(s.substring(p, p + 4), 16)); p += 4; break;
                    default: b.append(e);
                }
            } else b.append(c);
        }
        return b.toString();
    }

    private Object num() {
        int st = p;
        while (p < s.length() && "+-0123456789.eE".indexOf(s.charAt(p)) >= 0) p++;
        String t = s.substring(st, p);
        if (t.isEmpty()) throw err("valor inesperado");
        if (t.indexOf('.') < 0 && t.indexOf('e') < 0 && t.indexOf('E') < 0) return Long.valueOf(t);
        return Double.valueOf(t);
    }

    // ---------- Serialización ----------
    public static String write(Object o) {
        StringBuilder b = new StringBuilder();
        w(b, o, 0);
        return b.toString();
    }

    private static void ind(StringBuilder b, int n) { for (int i = 0; i < n; i++) b.append("  "); }

    @SuppressWarnings("unchecked")
    private static void w(StringBuilder b, Object o, int d) {
        if (o == null) b.append("null");
        else if (o instanceof String) q(b, (String) o);
        else if (o instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) o;
            if (m.isEmpty()) { b.append("{}"); return; }
            b.append("{\n");
            int i = 0;
            for (Map.Entry<String, Object> e : m.entrySet()) {
                ind(b, d + 1); q(b, e.getKey()); b.append(": "); w(b, e.getValue(), d + 1);
                if (++i < m.size()) b.append(',');
                b.append('\n');
            }
            ind(b, d); b.append('}');
        } else if (o instanceof List) {
            List<Object> l = (List<Object>) o;
            if (l.isEmpty()) { b.append("[]"); return; }
            b.append("[\n");
            for (int i = 0; i < l.size(); i++) {
                ind(b, d + 1); w(b, l.get(i), d + 1);
                if (i < l.size() - 1) b.append(',');
                b.append('\n');
            }
            ind(b, d); b.append(']');
        } else b.append(o.toString());
    }

    private static void q(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        b.append('"');
    }

    // ---------- Ayudas de acceso ----------
    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(Object o) { return o instanceof Map ? (Map<String, Object>) o : null; }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Object o) { return o instanceof List ? (List<Object>) o : null; }

    public static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v instanceof String ? (String) v : null;
    }

    public static long num(Map<String, Object> m, String k, long def) {
        Object v = m == null ? null : m.get(k);
        return v instanceof Number ? ((Number) v).longValue() : def;
    }

    public static boolean bool(Map<String, Object> m, String k, boolean def) {
        Object v = m == null ? null : m.get(k);
        return v instanceof Boolean ? (Boolean) v : def;
    }
}
