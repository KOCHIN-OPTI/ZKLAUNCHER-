package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Cargadores de mods. Fabric y Quilt: perfil descargado de sus APIs oficiales.
 * Forge y NeoForge: se descarga su instalador oficial y se ejecuta en modo silencioso (--installClient).
 */
public final class Loaders {
    private Loaders() {}

    /** Devuelve el id de versión a lanzar. Para Vanilla es la propia versión de Minecraft. */
    public static String ensure(Instance inst, String mc, String java, Installer.Progress pr, Consumer<String> log) throws IOException {
        if (Instance.VANILLA.equals(inst.loader)) return mc;
        Path known = Os.base().resolve("versions").resolve(inst.loaderProfileId).resolve(inst.loaderProfileId + ".json");
        if (!inst.loaderProfileId.isEmpty() && mc.equals(inst.loaderMc) && Files.exists(known)) return inst.loaderProfileId;
        if (Instance.FORGE.equals(inst.loader) || Instance.NEOFORGE.equals(inst.loader)) return installerBased(inst, mc, java, pr, log);
        return fabricLike(inst, mc);
    }

    // ------------------------------------------------------------------ Fabric / Quilt
    private static String fabricLike(Instance inst, String mc) throws IOException {
        String meta = Instance.FABRIC.equals(inst.loader)
                ? "https://meta.fabricmc.net/v2/versions/loader/" : "https://meta.quiltmc.org/v3/versions/loader/";
        List<Object> arr = Json.list(Json.parse(Http.get(meta + mc, null)));
        if (arr == null || arr.isEmpty()) throw new IOException(inst.loaderLabel() + " todavía no está disponible para Minecraft " + mc + ".");
        String lv = null;
        for (Object o : arr) {
            Map<String, Object> l = Json.map(Json.map(o) == null ? null : Json.map(o).get("loader"));
            if (l != null && Json.bool(l, "stable", true) && !Json.str(l, "version").contains("beta")) { lv = Json.str(l, "version"); break; }
        }
        if (lv == null) lv = Json.str(Json.map(Json.map(arr.get(0)).get("loader")), "version");
        String json = Http.get(meta + mc + "/" + lv + "/profile/json", null);
        String id = Json.str(Json.map(Json.parse(json)), "id");
        if (id == null) throw new IOException("Respuesta inválida del servidor de " + inst.loaderLabel());
        Path f = Os.base().resolve("versions").resolve(id).resolve(id + ".json");
        Files.createDirectories(f.getParent());
        Files.write(f, json.getBytes(StandardCharsets.UTF_8));
        inst.loaderProfileId = id;
        inst.loaderMc = mc;
        inst.loaderVersion = lv;
        return id;
    }

    // ------------------------------------------------------------------ Forge / NeoForge
    private static String installerBased(Instance inst, String mc, String java, Installer.Progress pr, Consumer<String> log) throws IOException {
        boolean forge = Instance.FORGE.equals(inst.loader);
        String v, url;
        if (forge) {
            v = forgeVersion(mc);
            url = "https://maven.minecraftforge.net/net/minecraftforge/forge/" + mc + "-" + v + "/forge-" + mc + "-" + v + "-installer.jar";
        } else {
            v = neoVersion(mc);
            url = "https://maven.neoforged.net/releases/net/neoforged/neoforge/" + v + "/neoforge-" + v + "-installer.jar";
        }
        Path base = Os.base();
        Path jar = base.resolve("runtime").resolve("installers").resolve(inst.loader + "-" + mc + "-" + v + "-installer.jar");
        if (!Files.exists(jar)) {
            pr.update("Descargando el instalador de " + inst.loaderLabel() + "…", 0);
            try { Http.download(url, jar, null); }
            catch (IOException e) { throw new IOException("No se pudo descargar el instalador de " + inst.loaderLabel() + " " + v + " para Minecraft " + mc + ". " + e.getMessage()); }
        }
        String id = versionIdFromInstaller(jar);
        Path vj = base.resolve("versions").resolve(id).resolve(id + ".json");
        if (!Files.exists(vj)) {
            pr.update("Instalando " + inst.loaderLabel() + " (la primera vez tarda unos minutos)…", 0.5);
            log.accept("Ejecutando el instalador oficial de " + inst.loaderLabel() + " " + v + "…");
            Path lp = base.resolve("launcher_profiles.json");
            if (!Files.exists(lp)) Files.write(lp, "{\"profiles\":{},\"version\":3}".getBytes(StandardCharsets.UTF_8));
            ProcessBuilder pb = new ProcessBuilder(java, "-Djava.awt.headless=true", "-jar", jar.toString(), "--installClient", base.toString());
            pb.directory(base.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) log.accept("[" + inst.loaderLabel() + "] " + line);
            }
            int code;
            try { code = p.waitFor(); } catch (InterruptedException e) { throw new IOException("Instalación interrumpida."); }
            if (code != 0 || !Files.exists(vj))
                throw new IOException("El instalador de " + inst.loaderLabel() + " falló (código " + code + "). Revisa la pestaña Consola.");
        }
        inst.loaderProfileId = id;
        inst.loaderMc = mc;
        inst.loaderVersion = v;
        return id;
    }

    /** El instalador trae un version.json con el id exacto de la versión que va a crear. */
    private static String versionIdFromInstaller(Path jar) throws IOException {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            ZipEntry e = z.getEntry("version.json");
            if (e == null) throw new IOException("El instalador no trae version.json.");
            try (InputStream in = z.getInputStream(e); ByteArrayOutputStream bo = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                String id = Json.str(Json.map(Json.parse(new String(bo.toByteArray(), StandardCharsets.UTF_8))), "id");
                if (id == null) throw new IOException("version.json sin id.");
                return id;
            }
        }
    }

    static String forgeVersion(String mc) throws IOException {
        Map<String, Object> top = Json.map(Json.parse(Http.get("https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json", null)));
        Map<String, Object> promos = Json.map(top == null ? null : top.get("promos"));
        String v = Json.str(promos, mc + "-recommended");
        if (v == null) v = Json.str(promos, mc + "-latest");
        if (v == null) throw new IOException("Forge todavía no está disponible para Minecraft " + mc + ". Elige otra versión en «Instalaciones».");
        return v;
    }

    static String neoVersion(String mc) throws IOException {
        String xml = Http.get("https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml", null);
        List<String> all = new ArrayList<String>();
        Matcher m = Pattern.compile("<version>([^<]+)</version>").matcher(xml);
        while (m.find()) all.add(m.group(1));
        String v = pickNeo(all, mc);
        if (v == null) throw new IOException("NeoForge todavía no está disponible para Minecraft " + mc + ". Elige otra versión en «Instalaciones».");
        return v;
    }

    /** 1.21.1 → 21.1.x ; 1.21 → 21.0.x ; versiones nuevas (26.1) → 26.1.x. Prefiere la última estable. */
    static String pickNeo(List<String> all, String mc) {
        String prefix;
        String[] p = mc.split("\\.");
        if (p.length >= 2 && p[0].equals("1")) prefix = p[1] + "." + (p.length > 2 ? p[2] : "0") + ".";
        else prefix = mc + ".";
        String best = null, bestAny = null;
        for (String v : all) {
            if (!v.startsWith(prefix)) continue;
            if (bestAny == null || cmp(v, bestAny) > 0) bestAny = v;
            if (!v.contains("-") && (best == null || cmp(v, best) > 0)) best = v;
        }
        return best != null ? best : bestAny;
    }

    private static int cmp(String a, String b) {
        String[] x = a.split("[.\\-]"), y = b.split("[.\\-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String s = i < x.length ? x[i] : "0", t = i < y.length ? y[i] : "0";
            int c;
            try { c = Integer.compare(Integer.parseInt(s), Integer.parseInt(t)); } catch (NumberFormatException e) { c = s.compareTo(t); }
            if (c != 0) return c;
        }
        return 0;
    }
}
