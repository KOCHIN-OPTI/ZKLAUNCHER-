package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lista de versiones: manifiesto público de Mojang (con caché sin conexión) + versiones locales. */
public final class VersionManager {
    public static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    public static final class Entry {
        public String id, type, url, sha1;
        @Override public String toString() { return id; }
    }

    private static String latestRelease;

    private VersionManager() {}

    /** Última versión estable según el manifiesto (null si nunca se pudo cargar). */
    public static String latestRelease() {
        if (latestRelease == null) list(false);
        return latestRelease;
    }

    public static List<Entry> list(boolean allTypes) {
        Path cache = Os.base().resolve("version_manifest.json");
        Map<String, Object> man = null;
        try {
            String t = Http.get(MANIFEST, null);
            Files.createDirectories(cache.getParent());
            Files.write(cache, t.getBytes(StandardCharsets.UTF_8));
            man = Json.map(Json.parse(t));
        } catch (Exception e) {
            try {
                if (Files.exists(cache)) man = Json.map(Json.parse(new String(Files.readAllBytes(cache), StandardCharsets.UTF_8)));
            } catch (Exception ignored) { }
        }
        if (man != null && Json.map(man.get("latest")) != null) latestRelease = Json.str(Json.map(man.get("latest")), "release");
        List<Entry> out = new ArrayList<Entry>();
        Set<String> seen = new HashSet<String>();
        // versiones locales primero (modificadas o instaladas por el usuario)
        Path vdir = Os.base().resolve("versions");
        if (Files.isDirectory(vdir)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(vdir)) {
                for (Path d : ds) {
                    String id = d.getFileName().toString();
                    if (Files.exists(d.resolve(id + ".json"))) {
                        Entry e = new Entry();
                        e.id = id; e.type = "local";
                        out.add(e); seen.add(id);
                    }
                }
            } catch (Exception ignored) { }
        }
        List<Object> vs = man == null ? null : Json.list(man.get("versions"));
        if (vs != null) {
            for (Object o : vs) {
                Map<String, Object> v = Json.map(o);
                String id = Json.str(v, "id"), type = Json.str(v, "type");
                if (id == null || (!allTypes && !"release".equals(type))) continue;
                Entry e = new Entry();
                e.id = id; e.type = type; e.url = Json.str(v, "url"); e.sha1 = Json.str(v, "sha1");
                if (seen.add(id)) out.add(e);
                else for (Entry x : out) if (x.id.equals(id)) { x.url = e.url; x.sha1 = e.sha1; x.type = type; }
            }
        }
        return out;
    }

    public static Entry find(String id) {
        for (Entry e : list(true)) if (e.id.equals(id)) return e;
        return null;
    }
}
