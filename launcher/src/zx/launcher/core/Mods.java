package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

/** Buscar e instalar mods desde Modrinth (sin clave) y CurseForge (necesita API key), con sus dependencias obligatorias. */
public final class Mods {
    public static final String MODRINTH = "Modrinth", CURSEFORGE = "CurseForge";
    public static final int PAGE = 20;
    private static final String MR = "https://api.modrinth.com/v2";
    private static final String CF = "https://api.curseforge.com/v1";

    public static final class Hit {
        public String source, id, slug, title, author = "", desc = "", icon, web;
        public long downloads;
        @Override public String toString() { return title; }
    }

    public static final class Installed {
        public String source, id, title, file;
        @Override public String toString() { return title + "   (" + file + ")"; }
    }

    private Mods() {}

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String nz(String s) { return s == null ? "" : s; }

    /** Cargadores cuyos mods sirven para el elegido (Quilt también ejecuta mods de Fabric). */
    static List<String> loaderList(String loader) throws IOException {
        if (Instance.FABRIC.equals(loader)) return Collections.singletonList("fabric");
        if (Instance.QUILT.equals(loader)) return Arrays.asList("quilt", "fabric");
        if (Instance.FORGE.equals(loader)) return Collections.singletonList("forge");
        if (Instance.NEOFORGE.equals(loader)) return Collections.singletonList("neoforge");
        throw new IOException("Esta instalación es Vanilla. Cámbiala a Fabric, Quilt, Forge o NeoForge en «Instalaciones» para usar mods.");
    }

    private static String jsonArr(List<String> l) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < l.size(); i++) { if (i > 0) b.append(','); b.append('"').append(l.get(i)).append('"'); }
        return b.append(']').toString();
    }

    private static int cfLoader(String loader) {
        return Instance.QUILT.equals(loader) ? 5 : Instance.FORGE.equals(loader) ? 1 : Instance.NEOFORGE.equals(loader) ? 6 : 4;
    }

    // =============================================================== búsqueda
    /** sort: relevance | downloads | recent. offset: para «cargar más». */
    public static List<Hit> search(String source, String q, String loader, String mc, String sort, int offset, Settings st) throws IOException {
        List<String> ld = loaderList(loader);
        List<Hit> out = new ArrayList<Hit>();
        if (MODRINTH.equals(source)) {
            StringBuilder cats = new StringBuilder();
            for (String l : ld) { if (cats.length() > 0) cats.append(','); cats.append("\"categories:").append(l).append('"'); }
            String facets = "[[\"project_type:mod\"],[\"versions:" + mc + "\"],[" + cats + "]]";
            String idx = "downloads".equals(sort) ? "downloads" : "recent".equals(sort) ? "updated" : "relevance";
            Map<String, Object> r = Json.map(Json.parse(Http.get(MR + "/search?limit=" + PAGE + "&offset=" + offset + "&index=" + idx
                    + "&query=" + enc(q) + "&facets=" + enc(facets), null)));
            List<Object> hits = Json.list(r == null ? null : r.get("hits"));
            if (hits != null) for (Object o : hits) {
                Map<String, Object> m = Json.map(o);
                Hit h = new Hit();
                h.source = MODRINTH; h.id = Json.str(m, "project_id"); h.slug = Json.str(m, "slug");
                h.title = Json.str(m, "title"); h.author = nz(Json.str(m, "author")); h.desc = nz(Json.str(m, "description"));
                h.downloads = Json.num(m, "downloads", 0);
                h.icon = Json.str(m, "icon_url");
                h.web = "https://modrinth.com/mod/" + h.slug;
                out.add(h);
            }
        } else {
            int sf = "downloads".equals(sort) ? 6 : "recent".equals(sort) ? 3 : 2;
            String url = CF + "/mods/search?gameId=432&classId=6&sortField=" + sf + "&sortOrder=desc&pageSize=" + PAGE + "&index=" + offset
                    + "&searchFilter=" + enc(q) + "&gameVersion=" + enc(mc) + "&modLoaderType=" + cfLoader(loader);
            Map<String, Object> r = Json.map(Json.parse(Http.getWith(url, cfHeaders(st))));
            List<Object> data = Json.list(r == null ? null : r.get("data"));
            if (data != null) for (Object o : data) {
                Map<String, Object> m = Json.map(o);
                Hit h = new Hit();
                h.source = CURSEFORGE; h.id = String.valueOf(Json.num(m, "id", 0)); h.slug = Json.str(m, "slug");
                h.title = Json.str(m, "name"); h.desc = nz(Json.str(m, "summary")); h.downloads = Json.num(m, "downloadCount", 0);
                List<Object> au = Json.list(m.get("authors"));
                if (au != null && !au.isEmpty()) h.author = nz(Json.str(Json.map(au.get(0)), "name"));
                h.icon = Json.str(Json.map(m.get("logo")), "thumbnailUrl");
                h.web = Json.str(Json.map(m.get("links")), "websiteUrl");
                out.add(h);
            }
        }
        return out;
    }

    private static Map<String, String> cfHeaders(Settings st) throws IOException {
        String k = Config.curseKey(st);
        if (k.isEmpty()) throw new IOException("CurseForge necesita una API key (Ajustes → Avanzado). Modrinth funciona sin clave.");
        Map<String, String> h = new HashMap<String, String>();
        h.put("x-api-key", k);
        h.put("Accept", "application/json");
        return h;
    }

    // =============================================================== instalación (con dependencias automáticas)
    /** Instala el mod y todas sus dependencias obligatorias. Devuelve los nombres instalados (el mod primero). */
    public static List<String> install(Hit h, Instance inst, String mc, Settings st, Consumer<String> log) throws IOException {
        Set<String> done = new HashSet<String>();
        List<String> names = new ArrayList<String>();
        if (MODRINTH.equals(h.source)) installModrinth(h.id, inst, mc, done, names, log, 0);
        else installCurse(h, inst, mc, st, done, names, log, 0);
        return names;
    }

    private static void installModrinth(String idOrSlug, Instance inst, String mc, Set<String> done, List<String> names, Consumer<String> log, int depth) throws IOException {
        Map<String, Object> proj = Json.map(Json.parse(Http.get(MR + "/project/" + enc(idOrSlug), null)));
        String pid = Json.str(proj, "id"), title = Json.str(proj, "title");
        if (pid == null || !done.add(pid)) return;
        for (Installed i : installed(inst)) if (MODRINTH.equals(i.source) && pid.equals(i.id)) { log.accept("Ya instalado: " + title); return; }

        List<String> ld = loaderList(inst.loader);
        String url = MR + "/project/" + pid + "/version?game_versions=" + enc(jsonArr(Collections.singletonList(mc))) + "&loaders=" + enc(jsonArr(ld));
        List<Object> vs = Json.list(Json.parse(Http.get(url, null)));
        if (vs == null || vs.isEmpty()) throw new IOException(title + " no tiene una versión para Minecraft " + mc + " con " + inst.loaderLabel() + ".");
        Map<String, Object> pick = Json.map(vs.get(0));
        for (Object o : vs) if ("release".equals(Json.str(Json.map(o), "version_type"))) { pick = Json.map(o); break; }

        Map<String, Object> file = null;
        List<Object> files = Json.list(pick.get("files"));
        if (files != null) for (Object o : files) { Map<String, Object> f = Json.map(o); if (file == null || Json.bool(f, "primary", false)) file = f; }
        if (file == null) throw new IOException(title + " no tiene archivos descargables.");
        String fname = Json.str(file, "filename");
        Http.download(Json.str(file, "url"), inst.modsDir().resolve(fname), Json.str(Json.map(file.get("hashes")), "sha1"));
        record(inst, MODRINTH, pid, title, fname);
        names.add(title);
        log.accept((depth == 0 ? "Instalado: " : "Dependencia instalada: ") + title + " (" + fname + ")");

        List<Object> deps = Json.list(pick.get("dependencies"));
        if (deps != null && depth < 6) for (Object o : deps) {
            Map<String, Object> d = Json.map(o);
            if (!"required".equals(Json.str(d, "dependency_type"))) continue;
            String dp = Json.str(d, "project_id");
            if (dp == null && Json.str(d, "version_id") != null) {
                // dependencia fijada a una versión concreta: se averigua a qué proyecto pertenece
                dp = Json.str(Json.map(Json.parse(Http.get(MR + "/version/" + enc(Json.str(d, "version_id")), null))), "project_id");
            }
            if (dp != null) installModrinth(dp, inst, mc, done, names, log, depth + 1);
        }
    }

    private static void installCurse(Hit h, Instance inst, String mc, Settings st, Set<String> done, List<String> names, Consumer<String> log, int depth) throws IOException {
        if (!done.add(h.id)) return;
        for (Installed i : installed(inst)) if (CURSEFORGE.equals(i.source) && h.id.equals(i.id)) { log.accept("Ya instalado: " + h.title); return; }
        Map<String, String> hd = cfHeaders(st);
        String url = CF + "/mods/" + h.id + "/files?gameVersion=" + enc(mc) + "&modLoaderType=" + cfLoader(inst.loader) + "&pageSize=20";
        List<Object> data = Json.list(Json.map(Json.parse(Http.getWith(url, hd))).get("data"));
        Map<String, Object> best = null;
        if (data != null) for (Object o : data) {
            Map<String, Object> f = Json.map(o);
            if (best == null) { best = f; continue; }
            boolean fr = Json.num(f, "releaseType", 3) == 1, br = Json.num(best, "releaseType", 3) == 1;
            String fd = String.valueOf(Json.str(f, "fileDate")), bd = String.valueOf(Json.str(best, "fileDate"));
            if ((fr && !br) || (fr == br && fd.compareTo(bd) > 0)) best = f;
        }
        if (best == null) throw new IOException(h.title + " no tiene una versión para Minecraft " + mc + " con " + inst.loaderLabel() + ".");
        String dl = Json.str(best, "downloadUrl");
        if (dl == null) throw new IOException("El autor de «" + h.title + "» no permite descargarlo desde launchers. Descárgalo manualmente en: " + h.web);
        String fname = Json.str(best, "fileName"), sha1 = null;
        List<Object> hs = Json.list(best.get("hashes"));
        if (hs != null) for (Object o : hs) if (Json.num(Json.map(o), "algo", 0) == 1) sha1 = Json.str(Json.map(o), "value");
        Http.download(dl, inst.modsDir().resolve(fname), sha1);
        record(inst, CURSEFORGE, h.id, h.title, fname);
        names.add(h.title);
        log.accept((depth == 0 ? "Instalado: " : "Dependencia instalada: ") + h.title + " (" + fname + ")");

        List<Object> deps = Json.list(best.get("dependencies"));
        if (deps != null && depth < 6) for (Object o : deps) {
            Map<String, Object> d = Json.map(o);
            if (Json.num(d, "relationType", 0) != 3) continue; // 3 = dependencia obligatoria
            String did = String.valueOf(Json.num(d, "modId", 0));
            Map<String, Object> dm = Json.map(Json.map(Json.parse(Http.getWith(CF + "/mods/" + did, hd))).get("data"));
            Hit dh = new Hit();
            dh.source = CURSEFORGE; dh.id = did; dh.title = Json.str(dm, "name");
            dh.web = Json.str(Json.map(dm.get("links")), "websiteUrl");
            installCurse(dh, inst, mc, st, done, names, log, depth + 1);
        }
    }

    /** Instala los mods de rendimiento. Los que no existan para esta versión se omiten. */
    public static void installPerformance(Instance inst, String mc, Consumer<String> log) {
        log.accept("Instalando mods de rendimiento…");
        Set<String> done = new HashSet<String>();
        List<String> names = new ArrayList<String>();
        for (String slug : Optimizer.perfMods(inst.loader)) {
            try { installModrinth(slug, inst, mc, done, names, log, 0); }
            catch (Exception e) { log.accept("Se omitió " + slug + ": " + e.getMessage()); }
        }
    }

    // =============================================================== registro de mods instalados
    private static Path recFile(Instance inst) { return inst.dir().resolve("zx-mods.json"); }

    private static List<Object> readRecords(Instance inst) {
        try {
            if (Files.exists(recFile(inst))) {
                List<Object> l = Json.list(Json.parse(new String(Files.readAllBytes(recFile(inst)), StandardCharsets.UTF_8)));
                if (l != null) return l;
            }
        } catch (Exception ignored) { }
        return new ArrayList<Object>();
    }

    private static synchronized void record(Instance inst, String source, String id, String title, String file) throws IOException {
        List<Object> l = readRecords(inst);
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("source", source); m.put("id", id); m.put("title", title); m.put("file", file);
        l.add(m);
        Files.createDirectories(inst.dir());
        Files.write(recFile(inst), Json.write(l).getBytes(StandardCharsets.UTF_8));
    }

    /** Mods registrados + cualquier .jar que el usuario haya copiado a mano a la carpeta mods. */
    public static List<Installed> installed(Instance inst) {
        List<Installed> out = new ArrayList<Installed>();
        Set<String> seen = new HashSet<String>();
        for (Object o : readRecords(inst)) {
            Map<String, Object> m = Json.map(o);
            String f = Json.str(m, "file");
            if (f == null || !Files.exists(inst.modsDir().resolve(f))) continue;
            Installed i = new Installed();
            i.source = Json.str(m, "source"); i.id = Json.str(m, "id"); i.title = Json.str(m, "title"); i.file = f;
            out.add(i); seen.add(f);
        }
        if (Files.isDirectory(inst.modsDir())) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(inst.modsDir(), "*.jar")) {
                for (Path p : ds) {
                    String f = p.getFileName().toString();
                    if (seen.contains(f)) continue;
                    Installed i = new Installed();
                    i.source = "manual"; i.id = ""; i.title = f.replaceFirst("\\.jar$", ""); i.file = f;
                    out.add(i);
                }
            } catch (IOException ignored) { }
        }
        return out;
    }

    public static synchronized void remove(Instance inst, Installed m) throws IOException {
        Files.deleteIfExists(inst.modsDir().resolve(m.file));
        List<Object> keep = new ArrayList<Object>();
        for (Object o : readRecords(inst)) if (!m.file.equals(Json.str(Json.map(o), "file"))) keep.add(o);
        Files.write(recFile(inst), Json.write(keep).getBytes(StandardCharsets.UTF_8));
    }
}
