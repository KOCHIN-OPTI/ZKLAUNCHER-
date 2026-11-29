package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Arma el comando de Java a partir del JSON de la versión y lanza el juego. */
public final class GameLauncher {
    public static final String VERSION = Version.current();
    private static final Pattern VAR = Pattern.compile("\\$\\{(\\w+)}");

    /** Lo que decide la instancia: carpeta de juego, Java, RAM y argumentos extra de la JVM. */
    public static final class Options {
        public Path gameDir;
        public String javaExe;
        public int ramMb = 2048;
        public List<String> extraJvm = new ArrayList<String>();
    }

    private GameLauncher() {}

    public static Process launch(Map<String, Object> ver, Account acc, Options opts, Installer ins) throws IOException {
        Path base = Os.base();
        String id = Json.str(ver, "id"), jarId = Json.str(ver, "_jarId");
        Path clientJar = base.resolve("versions").resolve(jarId).resolve(jarId + ".jar");
        Path natives = base.resolve("versions").resolve(id).resolve("natives");
        Path gameDir = opts.gameDir;

        Files.createDirectories(gameDir);
        Path assetsRoot = base.resolve("assets");
        Path gameAssets = ins.prepareAssets(ver, gameDir);

        List<String> cpList = ins.classpath(ver);
        cpList.add(clientJar.toString());
        String cp = String.join(File.pathSeparator, cpList);

        Map<String, String> v = new HashMap<String, String>();
        Map<String, Object> ai = Json.map(ver.get("assetIndex"));
        v.put("auth_player_name", acc.username);
        v.put("version_name", id);
        v.put("game_directory", gameDir.toString());
        v.put("assets_root", assetsRoot.toString());
        v.put("assets_index_name", ai != null ? Json.str(ai, "id") : String.valueOf(ver.get("assets")));
        v.put("auth_uuid", acc.uuid);
        v.put("auth_access_token", acc.accessToken);
        v.put("auth_session", "token:" + acc.accessToken + ":" + acc.uuid);
        v.put("user_type", acc.isEly() ? "mojang" : "legacy");
        v.put("version_type", Json.str(ver, "type") == null ? "release" : Json.str(ver, "type"));
        v.put("user_properties", "{}");
        v.put("natives_directory", natives.toString());
        v.put("launcher_name", "ZXLauncher");
        v.put("launcher_version", VERSION);
        v.put("classpath", cp);
        v.put("classpath_separator", File.pathSeparator);
        v.put("library_directory", base.resolve("libraries").toString());
        v.put("game_assets", gameAssets.toString());
        v.put("clientid", "");
        v.put("auth_xuid", "");

        List<String> cmd = new ArrayList<String>();
        cmd.add(opts.javaExe);

        int ram = opts.ramMb;
        if ("x86".equals(Os.ARCH)) ram = Math.min(ram, 1400); // límite práctico de Java de 32 bits
        cmd.add("-Xmx" + ram + "M");
        cmd.add("-Xms" + Math.min(512, ram) + "M");
        cmd.addAll(opts.extraJvm);
        if (acc.isEly()) cmd.add("-javaagent:" + ins.ensureAuthlib() + "=ely.by");

        Map<String, Object> args = Json.map(ver.get("arguments"));
        List<String> jvm = new ArrayList<String>();
        if (args != null && args.get("jvm") != null) expand(args.get("jvm"), jvm);
        else {
            jvm.add("-Djava.library.path=${natives_directory}");
            jvm.add("-Dminecraft.launcher.brand=${launcher_name}");
            jvm.add("-Dminecraft.launcher.version=${launcher_version}");
            jvm.add("-cp");
            jvm.add("${classpath}");
        }
        for (String s : jvm) cmd.add(sub(s, v));

        Map<String, Object> lg = Json.map(ver.get("logging"));
        Map<String, Object> lc = lg == null ? null : Json.map(lg.get("client"));
        if (lc != null && Json.str(lc, "argument") != null && Json.map(lc.get("file")) != null) {
            Path lp = assetsRoot.resolve("log_configs").resolve(Json.str(Json.map(lc.get("file")), "id"));
            if (Files.exists(lp)) cmd.add(Json.str(lc, "argument").replace("${path}", lp.toString()));
        }

        cmd.add(Json.str(ver, "mainClass"));

        List<String> game = new ArrayList<String>();
        if (args != null && args.get("game") != null) expand(args.get("game"), game);
        else if (Json.str(ver, "minecraftArguments") != null)
            for (String s : Json.str(ver, "minecraftArguments").trim().split("\\s+")) game.add(s);
        for (String s : game) cmd.add(sub(s, v));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(gameDir.toFile());
        pb.redirectErrorStream(true);
        return pb.start();
    }

    private static void expand(Object o, List<String> out) {
        List<Object> l = Json.list(o);
        if (l == null) return;
        for (Object x : l) {
            if (x instanceof String) out.add((String) x);
            else if (x instanceof Map) {
                Map<String, Object> m = Json.map(x);
                if (!Rules.allowed(m.get("rules"))) continue;
                Object val = m.get("value");
                if (val instanceof String) out.add((String) val);
                else if (Json.list(val) != null) for (Object y : Json.list(val)) if (y instanceof String) out.add((String) y);
            }
        }
    }

    private static String sub(String s, Map<String, String> vars) {
        Matcher m = VAR.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String r = vars.get(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(r != null ? r : m.group()));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    static String javaExe(String custom) {
        Path home = custom.isEmpty() ? Paths.get(System.getProperty("java.home")) : Paths.get(custom);
        if (Files.isRegularFile(home)) return home.toString();
        String exe = Os.isWindows() ? "javaw.exe" : "java";
        String alt = Os.isWindows() ? "java.exe" : "java";
        Path[] cands = {home.resolve("bin").resolve(exe), home.resolve(exe), home.resolve("bin").resolve(alt), home.resolve(alt)};
        for (Path c : cands) if (Files.exists(c)) return c.toString();
        return cands[0].toString();
    }
}
