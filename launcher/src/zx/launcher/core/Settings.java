package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ajustes del launcher, guardados en settings.json dentro de la carpeta de datos. */
public final class Settings {
    private final Path file = Os.base().resolve("settings.json");
    private Map<String, Object> m = new LinkedHashMap<String, Object>();

    public Settings() { load(); }

    public synchronized void load() {
        try {
            if (Files.exists(file)) {
                Map<String, Object> x = Json.map(Json.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
                if (x != null) m = x;
            }
        } catch (Exception e) {
            // archivo dañado: se usan los valores por defecto
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, Json.write(m).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized String getString(String k, String def) { String v = Json.str(m, k); return v == null ? def : v; }
    public synchronized int getInt(String k, int def) { return (int) Json.num(m, k, def); }
    public synchronized boolean getBool(String k, boolean def) { return Json.bool(m, k, def); }
    public synchronized void set(String k, Object v) { m.put(k, v); }
}
