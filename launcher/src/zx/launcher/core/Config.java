package zx.launcher.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Claves que van incluidas dentro del launcher (archivo zx.properties del .jar), para que el usuario
 * final nunca tenga que escribir ningún ID. En Ajustes → Avanzado se pueden sobrescribir.
 */
public final class Config {
    private static final Properties P = new Properties();

    static {
        try (InputStream in = Config.class.getResourceAsStream("/zx.properties")) {
            if (in != null) P.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            // sin configuración incluida
        }
    }

    private Config() {}

    private static String pick(String override, String bundled) {
        return override != null && !override.trim().isEmpty() ? override.trim() : bundled.trim();
    }

    public static String elyClientId(Settings st) { return pick(st.getString("elyClientId", ""), P.getProperty("ely.clientId", "")); }
    public static String elySecret(Settings st) { return pick(st.getString("elyClientSecret", ""), P.getProperty("ely.clientSecret", "")); }
    public static String updateRepo(Settings st) { return pick(st.getString("updateRepo", ""), P.getProperty("update.repo", "KOCHIN-OPTI/ZKLAUNCHER-")); }
    public static String curseKey(Settings st) { return pick(st.getString("curseKey", ""), P.getProperty("curseforge.apiKey", "")); }
}
