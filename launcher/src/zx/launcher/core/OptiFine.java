package zx.launcher.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OptiFine no permite redistribuirse ni descargarse automáticamente: el usuario baja el .jar de su página oficial
 * y el launcher se encarga del resto (con Forge lo copia a mods; en Vanilla ejecuta su instalador oficial).
 */
public final class OptiFine {
    public static final String PAGE = "https://optifine.net/downloads";
    private static final Pattern NAME = Pattern.compile("OptiFine_([0-9][0-9.]*)_(.+)\\.jar", Pattern.CASE_INSENSITIVE);

    private OptiFine() {}

    /** Devuelve {versión de Minecraft, edición} según el nombre del archivo, o null si no parece un OptiFine. */
    public static String[] inspect(Path jar) {
        Matcher m = NAME.matcher(jar.getFileName().toString());
        return m.matches() ? new String[]{m.group(1), m.group(2)} : null;
    }

    /** OptiFine como mod de Forge: se copia a la carpeta mods de la instalación. */
    public static void installForForge(Instance inst, Path jar) throws IOException {
        Files.createDirectories(inst.modsDir());
        Files.copy(jar, inst.modsDir().resolve(jar.getFileName()), StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * OptiFine en Vanilla: ejecuta el instalador oficial de OptiFine (ventana con botón «Install») en una carpeta
     * temporal y luego copia la versión resultante al launcher. Devuelve el id de versión creado.
     */
    public static String installVanilla(String mc, String java, Path jar, Consumer<String> log) throws IOException {
        Path base = zx.launcher.util.Os.base();
        Path sand = base.resolve("runtime").resolve("optifine-home");
        Path mcdir = "osx".equals(zx.launcher.util.Os.NAME) ? sand.resolve("Library").resolve("Application Support").resolve("minecraft") : sand.resolve(".minecraft");
        JavaManager.deleteTree(sand);
        Path vdir = mcdir.resolve("versions").resolve(mc);
        Files.createDirectories(vdir);
        Files.copy(base.resolve("versions").resolve(mc).resolve(mc + ".json"), vdir.resolve(mc + ".json"));
        Files.copy(base.resolve("versions").resolve(mc).resolve(mc + ".jar"), vdir.resolve(mc + ".jar"));
        Files.write(mcdir.resolve("launcher_profiles.json"), "{\"profiles\":{},\"version\":3}".getBytes(StandardCharsets.UTF_8));

        log.accept("Abriendo el instalador de OptiFine: pulsa «Install» y espera el mensaje de éxito.");
        ProcessBuilder pb = new ProcessBuilder(java, "-Duser.home=" + sand, "-jar", jar.toString());
        pb.environment().put("APPDATA", sand.toString());
        pb.directory(sand.toFile());
        pb.redirectErrorStream(true);
        Process p = pb.start();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) log.accept("[OptiFine] " + line);
        }
        try { p.waitFor(); } catch (InterruptedException e) { throw new IOException("Instalación interrumpida."); }

        String found = null;
        Path versions = mcdir.resolve("versions");
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(versions)) {
            for (Path d : ds) {
                String n = d.getFileName().toString();
                if (n.contains("OptiFine") && Files.exists(d.resolve(n + ".json"))) found = n;
            }
        }
        if (found == null) throw new IOException("No se detectó la instalación de OptiFine. En su instalador hay que pulsar «Install» y esperar el aviso de éxito.");
        copyTree(versions.resolve(found), base.resolve("versions").resolve(found));
        if (Files.isDirectory(mcdir.resolve("libraries"))) copyTree(mcdir.resolve("libraries"), base.resolve("libraries"));
        JavaManager.deleteTree(sand);
        return found;
    }

    private static void copyTree(final Path from, final Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult preVisitDirectory(Path d, java.nio.file.attribute.BasicFileAttributes a) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(d).toString()));
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes a) throws IOException {
                Files.copy(f, to.resolve(from.relativize(f).toString()), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
