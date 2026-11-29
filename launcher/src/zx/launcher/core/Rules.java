package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Evaluación de las "rules" de los JSON de versión de Mojang (sistema, arquitectura, versión de SO). */
public final class Rules {
    private Rules() {}

    public static boolean allowed(Object rulesObj) {
        List<Object> rules = Json.list(rulesObj);
        if (rules == null || rules.isEmpty()) return true;
        boolean ok = false;
        for (Object o : rules) {
            Map<String, Object> r = Json.map(o);
            if (r == null || !matches(r)) continue;
            ok = "allow".equals(Json.str(r, "action"));
        }
        return ok;
    }

    private static boolean matches(Map<String, Object> r) {
        // Las reglas por "features" (demo, resolución personalizada...) no se activan.
        if (r.get("features") != null) return false;
        Map<String, Object> os = Json.map(r.get("os"));
        if (os == null) return true;
        String n = Json.str(os, "name");
        if (n != null && !n.equals(Os.NAME)) return false;
        String a = Json.str(os, "arch");
        if (a != null && !a.equals(Os.ARCH)) return false;
        String v = Json.str(os, "version");
        return v == null || Pattern.compile(v).matcher(Os.version()).find();
    }
}
