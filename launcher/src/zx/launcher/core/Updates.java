package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.List;

/** Busca versiones nuevas en los Releases de GitHub y se actualiza a sí mismo. */
public final class Updates {
    public static final class Info {
        public String tag, version, notes, url, sha256, page;
        public long size;
    }

    private Updates() {}

    /** Devuelve la versión nueva, o null si ya tienes la última (o si esta copia es de desarrollo). */
    public static Info check(Settings st) throws IOException {
        if ("dev".equals(Version.current())) return null;
        String repo = Config.updateRepo(st);
        Map<String, Object> r = Json.map(Json.parse(Http.get("https://api.github.com/repos/" + repo + "/releases/latest", null)));
        String tag = Json.str(r, "tag_name");
        if (tag == null) return null;
        String v = tag.replaceFirst("^[vV]", "");
        if (!isNewer(v, Version.current())) return null;
        Info i = new Info();
        i.tag = tag; i.version = v; i.notes = Json.str(r, "body"); i.page = Json.str(r, "html_url");
        List<Object> assets = Json.list(r.get("assets"));
        if (assets != null) for (Object o : assets) {
            Map<String, Object> a = Json.map(o);
            if ("zxlauncher.jar".equals(Json.str(a, "name"))) {
                i.url = Json.str(a, "browser_download_url");
                i.size = Json.num(a, "size", 0);
                String d = Json.str(a, "digest");
                if (d != null && d.startsWith("sha256:")) i.sha256 = d.substring(7);
            }
        }
        if (i.url == null) throw new IOException("La versión " + tag + " no trae el archivo zxlauncher.jar.");
        return i;
    }

    /** Compara 1.10.0 con 1.9.2 número a número. */
    static boolean isNewer(String a, String b) {
        String[] x = a.split("[.\\-+]"), y = b.split("[.\\-+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = num(i < x.length ? x[i] : "0"), q = num(i < y.length ? y[i] : "0");
            if (p != q) return p > q;
        }
        return false;
    }

    private static int num(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    /** Ruta del .jar en ejecución, o null si se corre desde carpetas de clases (código fuente). */
    public static Path jarPath() {
        try {
            Path p = Paths.get(Updates.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(p) && p.toString().toLowerCase().endsWith(".jar") ? p : null;
        } catch (URISyntaxException | RuntimeException e) {
            return null;
        }
    }

    /** ¿Se puede reemplazar el .jar actual? */
    public static boolean canSelfUpdate() {
        Path p = jarPath();
        return p != null && Files.isWritable(p) && Files.isWritable(p.getParent());
    }

    /** Descarga el .jar nuevo junto al actual (zxlauncher.jar.new) y comprueba su SHA-256 si GitHub lo da. */
    public static Path download(Info i, Http.Listener l) throws IOException {
        Path cur = jarPath();
        Path neu = cur.resolveSibling(cur.getFileName() + ".new");
        Http.download(i.url, neu, null, l);
        if (i.sha256 != null && !i.sha256.equalsIgnoreCase(sha256(neu))) {
            Files.deleteIfExists(neu);
            throw new IOException("La descarga está dañada (SHA-256 no coincide). Inténtalo de nuevo.");
        }
        return neu;
    }

    private static String sha256(Path f) throws IOException {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            try (java.io.InputStream in = Files.newInputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Lanza el actualizador desde una copia temporal; después el launcher debe cerrarse (System.exit). */
    public static void applyAndRestart(Path neu) throws IOException {
        Path cur = jarPath();
        Path tmp = Files.createTempFile("zxlauncher-updater", ".jar");
        Files.copy(neu, tmp, StandardCopyOption.REPLACE_EXISTING);
        new ProcessBuilder(GameLauncher.javaExe(""), "-cp", tmp.toString(), "zx.launcher.core.Updater", cur.toString(), neu.toString(), GameLauncher.javaExe(""))
                .start();
    }
}
