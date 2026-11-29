package zx.launcher.core;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Versión del launcher: se lee de version.txt dentro del .jar (el flujo de GitHub la escribe a partir de la etiqueta). */
public final class Version {
    private static String v;

    private Version() {}

    public static synchronized String current() {
        if (v == null) {
            try (InputStream in = Version.class.getResourceAsStream("/version.txt")) {
                if (in != null) v = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).readLine();
            } catch (Exception ignored) { }
            v = v == null ? "" : v.trim();
            if (v.isEmpty()) v = "dev";
        }
        return v;
    }
}
