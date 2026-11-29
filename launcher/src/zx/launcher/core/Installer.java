package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Descarga y prepara una versión: JSON, cliente, librerías, natives, assets y configuración de logs. */
public final class Installer {
    public interface Progress { void update(String msg, double fraction); }

    private static final String ASSETS_URL = "https://resources.download.minecraft.net/";
    private static final String LIBS_URL = "https://libraries.minecraft.net/";

    private final Path base = Os.base();
    private final Path libs = base.resolve("libraries");
    private final Path assets = base.resolve("assets");

    private static final class Dl {
        final String url; final Path dest; final String sha1; final long size;
        Dl(String url, Path dest, String sha1, long size) { this.url = url; this.dest = dest; this.sha1 = sha1; this.size = size; }
        boolean ok() {
            try { return Files.isRegularFile(dest) && (size <= 0 || Files.size(dest) == size); } catch (IOException e) { return false; }
        }
    }

    // ------------------------------------------------------------------ versión

    private Map<String, Object> loadJson(String id, String url, String sha1) throws IOException {
        Path f = base.resolve("versions").resolve(id).resolve(id + ".json");
        if (!Files.exists(f)) {
            if (url == null) throw new IOException("No se encontró la versión " + id + " (sin conexión y sin copia local).");
            Http.download(url, f, sha1);
        }
        return Json.map(Json.parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)));
    }

    /** Carga el JSON de la versión, resolviendo "inheritsFrom" (versiones tipo Fabric/Forge). */
    private Map<String, Object> resolve(String id, String url, String sha1) throws IOException {
        Map<String, Object> v = loadJson(id, url, sha1);
        String parent = Json.str(v, "inheritsFrom");
        if (parent == null) { v.put("_jarId", id); return v; }
        VersionManager.Entry pe = VersionManager.find(parent);
        Map<String, Object> p = resolve(parent, pe == null ? null : pe.url, pe == null ? null : pe.sha1);
        Map<String, Object> r = merge(p, v);
        r.put("_jarId", p.get("_jarId"));
        return r;
    }

    private Map<String, Object> merge(Map<String, Object> p, Map<String, Object> c) {
        Map<String, Object> r = new LinkedHashMap<String, Object>(p);
        for (Map.Entry<String, Object> e : c.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (k.equals("libraries") && Json.list(p.get(k)) != null && Json.list(v) != null) {
                List<Object> l = new ArrayList<Object>(Json.list(v));
                l.addAll(Json.list(p.get(k)));
                r.put(k, l);
            } else if (k.equals("arguments") && Json.map(p.get(k)) != null && Json.map(v) != null) {
                Map<String, Object> a = new LinkedHashMap<String, Object>(Json.map(p.get(k)));
                for (String t : new String[]{"game", "jvm"}) {
                    List<Object> l = new ArrayList<Object>();
                    if (Json.list(a.get(t)) != null) l.addAll(Json.list(a.get(t)));
                    if (Json.list(Json.map(v).get(t)) != null) l.addAll(Json.list(Json.map(v).get(t)));
                    a.put(t, l);
                }
                r.put(k, a);
            } else r.put(k, v);
        }
        r.remove("inheritsFrom");
        return r;
    }

    // ------------------------------------------------------------------ instalación

    public Map<String, Object> install(String id, Progress pr) throws Exception {
        pr.update("Obteniendo información de la versión…", 0);
        VersionManager.Entry e = VersionManager.find(id);
        Map<String, Object> ver = resolve(id, e == null ? null : e.url, e == null ? null : e.sha1);
        String jarId = Json.str(ver, "_jarId");
        List<Dl> tasks = new ArrayList<Dl>();

        // cliente
        Map<String, Object> client = Json.map(Json.map(ver.get("downloads")) == null ? null : Json.map(ver.get("downloads")).get("client"));
        Path clientJar = base.resolve("versions").resolve(jarId).resolve(jarId + ".jar");
        if (client != null) tasks.add(new Dl(Json.str(client, "url"), clientJar, Json.str(client, "sha1"), Json.num(client, "size", 0)));
        else if (!Files.exists(clientJar)) throw new IOException("Falta el .jar del cliente de " + jarId);

        // librerías
        List<Object> ls = Json.list(ver.get("libraries"));
        if (ls != null) for (Object o : ls) {
            Map<String, Object> lib = Json.map(o);
            if (lib != null && Rules.allowed(lib.get("rules"))) tasks.addAll(libDownloads(lib));
        }

        // configuración de logs (mitiga Log4Shell en versiones antiguas)
        Map<String, Object> lg = Json.map(ver.get("logging"));
        Map<String, Object> lc = lg == null ? null : Json.map(lg.get("client"));
        Map<String, Object> lf = lc == null ? null : Json.map(lc.get("file"));
        if (lf != null && Json.str(lf, "url") != null)
            tasks.add(new Dl(Json.str(lf, "url"), assets.resolve("log_configs").resolve(Json.str(lf, "id")), Json.str(lf, "sha1"), Json.num(lf, "size", 0)));

        // assets
        Map<String, Object> ai = Json.map(ver.get("assetIndex"));
        if (ai != null) {
            Path idx = assets.resolve("indexes").resolve(Json.str(ai, "id") + ".json");
            if (!Files.exists(idx)) Http.download(Json.str(ai, "url"), idx, Json.str(ai, "sha1"));
            Map<String, Object> index = Json.map(Json.parse(new String(Files.readAllBytes(idx), StandardCharsets.UTF_8)));
            Map<String, Object> objs = Json.map(index.get("objects"));
            Set<String> seen = new HashSet<String>();
            if (objs != null) for (Object o : objs.values()) {
                Map<String, Object> ob = Json.map(o);
                String h = Json.str(ob, "hash");
                if (h == null || !seen.add(h)) continue;
                String pre = h.substring(0, 2);
                tasks.add(new Dl(ASSETS_URL + pre + "/" + h, assets.resolve("objects").resolve(pre).resolve(h), h, Json.num(ob, "size", 0)));
            }
        }

        run(tasks, pr);
        pr.update("Preparando archivos…", 1);
        extractNatives(ver, base.resolve("versions").resolve(id).resolve("natives"));
        return ver;
    }

    private void run(List<Dl> all, final Progress pr) throws Exception {
        final List<Dl> todo = new ArrayList<Dl>();
        for (Dl d : all) if (!d.ok()) todo.add(d);
        if (todo.isEmpty()) return;
        ExecutorService ex = Executors.newFixedThreadPool(8);
        final AtomicInteger done = new AtomicInteger();
        List<Future<Object>> fs = new ArrayList<Future<Object>>();
        for (final Dl d : todo) {
            fs.add(ex.submit(() -> {
                Http.download(d.url, d.dest, d.sha1);
                int n = done.incrementAndGet();
                pr.update("Descargando archivos… " + n + "/" + todo.size(), (double) n / todo.size());
                return null;
            }));
        }
        try {
            for (Future<Object> f : fs) f.get();
        } catch (ExecutionException x) {
            if (x.getCause() instanceof Exception) throw (Exception) x.getCause();
            throw x;
        } finally {
            ex.shutdownNow();
        }
    }

    // ------------------------------------------------------------------ librerías

    static String mavenPath(String name) {
        String ext = "jar";
        int at = name.indexOf('@');
        if (at >= 0) { ext = name.substring(at + 1); name = name.substring(0, at); }
        String[] p = name.split(":");
        String c = p.length > 3 ? "-" + p[3] : "";
        return p[0].replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + p[1] + "-" + p[2] + c + "." + ext;
    }

    /** Clasificador de natives antiguo (natives-windows, natives-linux...) para este sistema. */
    private static String nativeClassifier(Map<String, Object> nat) {
        String c = Json.str(nat, Os.NAME);
        return c == null ? null : c.replace("${arch}", "x86".equals(Os.ARCH) ? "32" : "64");
    }

    private List<Dl> libDownloads(Map<String, Object> lib) {
        List<Dl> out = new ArrayList<Dl>();
        Map<String, Object> dl = Json.map(lib.get("downloads"));
        if (dl != null) {
            Map<String, Object> art = Json.map(dl.get("artifact"));
            if (art != null && Json.str(art, "url") != null && !Json.str(art, "url").isEmpty())
                out.add(new Dl(Json.str(art, "url"), libs.resolve(Json.str(art, "path")), Json.str(art, "sha1"), Json.num(art, "size", 0)));
            Map<String, Object> nat = Json.map(lib.get("natives"));
            Map<String, Object> cls = Json.map(dl.get("classifiers"));
            if (nat != null && cls != null) {
                String c = nativeClassifier(nat);
                Map<String, Object> a = c == null ? null : Json.map(cls.get(c));
                if (a != null) out.add(new Dl(Json.str(a, "url"), libs.resolve(Json.str(a, "path")), Json.str(a, "sha1"), Json.num(a, "size", 0)));
            }
        } else if (Json.str(lib, "name") != null) {
            String b = Json.str(lib, "url");
            if (b == null) b = LIBS_URL;
            if (!b.endsWith("/")) b += "/";
            String path = mavenPath(Json.str(lib, "name"));
            out.add(new Dl(b + path, libs.resolve(path), null, 0));
        }
        return out;
    }

    /** Rutas del classpath (librerías), sin el .jar del cliente. */
    public List<String> classpath(Map<String, Object> ver) {
        LinkedHashSet<String> cp = new LinkedHashSet<String>();
        List<Object> ls = Json.list(ver.get("libraries"));
        if (ls != null) for (Object o : ls) {
            Map<String, Object> lib = Json.map(o);
            if (lib == null || !Rules.allowed(lib.get("rules"))) continue;
            Map<String, Object> dl = Json.map(lib.get("downloads"));
            if (dl != null) {
                Map<String, Object> art = Json.map(dl.get("artifact"));
                if (art != null && Json.str(art, "path") != null) cp.add(libs.resolve(Json.str(art, "path")).toString());
            } else if (Json.str(lib, "name") != null) cp.add(libs.resolve(mavenPath(Json.str(lib, "name"))).toString());
        }
        return new ArrayList<String>(cp);
    }

    public void extractNatives(Map<String, Object> ver, Path dir) throws IOException {
        Files.createDirectories(dir);
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) { if (ds.iterator().hasNext()) return; }
        List<Object> ls = Json.list(ver.get("libraries"));
        if (ls == null) return;
        for (Object o : ls) {
            Map<String, Object> lib = Json.map(o);
            if (lib == null || !Rules.allowed(lib.get("rules"))) continue;
            Map<String, Object> nat = Json.map(lib.get("natives"));
            Map<String, Object> dl = Json.map(lib.get("downloads"));
            Map<String, Object> cls = dl == null ? null : Json.map(dl.get("classifiers"));
            if (nat == null || cls == null) continue;
            String c = nativeClassifier(nat);
            Map<String, Object> a = c == null ? null : Json.map(cls.get(c));
            if (a == null) continue;
            Path jar = libs.resolve(Json.str(a, "path"));
            if (!Files.exists(jar)) continue;
            List<Object> excl = Json.list(Json.map(lib.get("extract")) == null ? null : Json.map(lib.get("extract")).get("exclude"));
            try (ZipInputStream z = new ZipInputStream(Files.newInputStream(jar))) {
                ZipEntry ze;
                while ((ze = z.getNextEntry()) != null) {
                    String n = ze.getName();
                    if (ze.isDirectory() || n.startsWith("META-INF/")) continue;
                    boolean skip = false;
                    if (excl != null) for (Object x : excl) if (x instanceof String && n.startsWith((String) x)) skip = true;
                    if (skip) continue;
                    Path out = dir.resolve(n).normalize();
                    if (!out.startsWith(dir)) continue; // protección contra zip-slip
                    Files.createDirectories(out.getParent());
                    Files.copy(z, out, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    /** Para versiones muy antiguas (assets "virtual" o "map_to_resources"). */
    public Path prepareAssets(Map<String, Object> ver, Path gameDir) throws IOException {
        Map<String, Object> ai = Json.map(ver.get("assetIndex"));
        if (ai == null) return assets;
        String id = Json.str(ai, "id");
        Path idx = assets.resolve("indexes").resolve(id + ".json");
        if (!Files.exists(idx)) return assets;
        Map<String, Object> index = Json.map(Json.parse(new String(Files.readAllBytes(idx), StandardCharsets.UTF_8)));
        boolean virt = Json.bool(index, "virtual", false), res = Json.bool(index, "map_to_resources", false);
        if (!virt && !res) return assets;
        Path root = res ? gameDir.resolve("resources") : assets.resolve("virtual").resolve(id);
        Map<String, Object> objs = Json.map(index.get("objects"));
        if (objs != null) for (Map.Entry<String, Object> e : objs.entrySet()) {
            String h = Json.str(Json.map(e.getValue()), "hash");
            if (h == null) continue;
            Path src = assets.resolve("objects").resolve(h.substring(0, 2)).resolve(h);
            Path dst = root.resolve(e.getKey()).normalize();
            if (!dst.startsWith(root) || Files.exists(dst) || !Files.exists(src)) continue;
            Files.createDirectories(dst.getParent());
            Files.copy(src, dst);
        }
        return root;
    }

    /** Descarga (una sola vez) el agente authlib-injector, necesario para skins y sesiones de Ely.by. */
    public Path ensureAuthlib() throws IOException {
        Path f = base.resolve("runtime").resolve("authlib-injector.jar");
        if (Files.exists(f)) return f;
        Map<String, Object> j = Json.map(Json.parse(Http.get("https://authlib-injector.yushi.moe/artifact/latest.json", null)));
        String url = Json.str(j, "download_url");
        if (url == null) throw new IOException("No se pudo obtener authlib-injector.");
        Http.download(url, f, null);
        return f;
    }
}
