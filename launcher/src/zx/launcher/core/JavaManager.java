package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Os;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Descarga automáticamente el Java (Temurin JRE de Adoptium) que necesita cada versión de Minecraft. */
public final class JavaManager {
    private static final int[] LTS = {8, 11, 17, 21, 25};

    private JavaManager() {}

    /** Menor Java LTS que cumple lo que pide Minecraft (p. ej. 16 → 17). */
    public static int pickMajor(int need) {
        for (int m : LTS) if (m >= need) return m;
        return need;
    }

    /** Ruta del ejecutable de Java a usar. Prioridad: el de la instancia, el global, el de ZXLauncher si coincide, o uno descargado. */
    public static String resolve(String instJava, String globalJava, int need, Installer.Progress pr) throws IOException {
        if (!instJava.trim().isEmpty()) return GameLauncher.javaExe(instJava.trim());
        if (!globalJava.trim().isEmpty()) return GameLauncher.javaExe(globalJava.trim());
        int major = pickMajor(need);
        if (Os.javaMajor() == major) return GameLauncher.javaExe("");
        return ensure(major, pr).toString();
    }

    public static Path ensure(int major, final Installer.Progress pr) throws IOException {
        Path rt = Os.base().resolve("runtime");
        Path dir = rt.resolve("java-" + major);
        Path exe = findJava(dir);
        if (exe != null) return exe;

        String os = Os.isWindows() ? "windows" : "osx".equals(Os.NAME) ? "mac" : "linux";
        String arch = "x86".equals(Os.ARCH) ? "x32" : "arm64".equals(Os.ARCH) ? "aarch64" : "x64";
        String url = "https://api.adoptium.net/v3/binary/latest/" + major + "/ga/" + os + "/" + arch + "/jre/hotspot/normal/eclipse";
        Path archive = rt.resolve("java-" + major + (Os.isWindows() ? ".zip" : ".tar.gz"));
        final int mj = major;
        try {
            Http.download(url, archive, null, new Http.Listener() {
                @Override public void bytes(long done, long total) {
                    pr.update("Descargando Java " + mj + "… " + (done / 1048576) + (total > 0 ? "/" + (total / 1048576) : "") + " MB",
                            total > 0 ? (double) done / total : 0);
                }
            });
        } catch (IOException e) {
            throw new IOException("No se pudo descargar Java " + major + " para " + os + "/" + arch
                    + " (puede que no exista para tu sistema). Indica un Java propio en la instalación o en Ajustes. " + e.getMessage());
        }
        pr.update("Instalando Java " + major + "…", 1);
        Path tmp = rt.resolve("java-" + major + ".partial");
        deleteTree(tmp);
        Files.createDirectories(tmp);
        if (Os.isWindows()) unzip(archive, tmp); else untar(archive, tmp);
        deleteTree(dir);
        Files.move(tmp, dir);
        Files.deleteIfExists(archive);
        exe = findJava(dir);
        if (exe == null) throw new IOException("El Java descargado no contiene bin/java.");
        return exe;
    }

    static Path findJava(Path dir) {
        if (!Files.isDirectory(dir)) return null;
        final String want = Os.isWindows() ? "javaw.exe" : "java";
        try (Stream<Path> s = Files.walk(dir, 6)) {
            List<Path> l = s.filter(p -> p.getFileName().toString().equals(want) && p.getParent() != null
                    && p.getParent().getFileName().toString().equals("bin")).collect(Collectors.toList());
            return l.isEmpty() ? null : l.get(0);
        } catch (IOException e) {
            return null;
        }
    }

    static void deleteTree(Path d) throws IOException {
        if (!Files.exists(d)) return;
        Files.walkFileTree(d, new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes a) throws IOException { Files.delete(f); return FileVisitResult.CONTINUE; }
            @Override public FileVisitResult postVisitDirectory(Path x, IOException e) throws IOException { Files.delete(x); return FileVisitResult.CONTINUE; }
        });
    }

    private static String stripTop(String name) {
        while (name.startsWith("./")) name = name.substring(2);
        int i = name.indexOf('/');
        return i < 0 ? "" : name.substring(i + 1);
    }

    static void unzip(Path zip, Path out) throws IOException {
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                String rel = stripTop(e.getName());
                if (rel.isEmpty()) continue;
                Path p = out.resolve(rel).normalize();
                if (!p.startsWith(out)) continue; // protección contra zip-slip
                if (e.isDirectory()) Files.createDirectories(p);
                else { Files.createDirectories(p.getParent()); Files.copy(z, p, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
    }

    // ------------------------------------------------------------ tar.gz (formato ustar/GNU/pax)
    static void untar(Path tgz, Path out) throws IOException {
        try (InputStream in = new GZIPInputStream(new BufferedInputStream(Files.newInputStream(tgz)))) {
            byte[] h = new byte[512];
            String longName = null;
            while (readBlock(in, h)) {
                boolean zero = true;
                for (byte b : h) if (b != 0) { zero = false; break; }
                if (zero) break;
                String name = cstr(h, 0, 100);
                String magic = cstr(h, 257, 5);
                String prefix = cstr(h, 345, 155);
                if (magic.equals("ustar") && !prefix.isEmpty()) name = prefix + "/" + name;
                long size = oct(h, 124, 12);
                int mode = (int) oct(h, 100, 8);
                char type = (char) (h[156] == 0 ? '0' : h[156]);
                long pad = ((size + 511) / 512) * 512 - size;

                if (type == 'L') { longName = new String(readN(in, size), StandardCharsets.UTF_8).replace("\0", "").trim(); skipN(in, pad); continue; }
                if (type == 'x') {
                    String pax = new String(readN(in, size), StandardCharsets.UTF_8);
                    skipN(in, pad);
                    for (String line : pax.split("\n")) {
                        int sp = line.indexOf(' ');
                        if (sp > 0 && line.substring(sp + 1).startsWith("path=")) longName = line.substring(sp + 6);
                    }
                    continue;
                }
                if (type == 'g') { skipN(in, size + pad); continue; }
                if (longName != null) { name = longName; longName = null; }

                String rel = stripTop(name);
                Path p = rel.isEmpty() ? null : out.resolve(rel).normalize();
                if (p == null || !p.startsWith(out)) { skipN(in, size + pad); continue; }
                if (type == '5') { Files.createDirectories(p); }
                else if (type == '2') {
                    try { Files.createDirectories(p.getParent()); Files.deleteIfExists(p); Files.createSymbolicLink(p, Paths.get(cstr(h, 157, 100))); }
                    catch (Exception ignored) { }
                } else if (type == '0') {
                    Files.createDirectories(p.getParent());
                    try (OutputStream o = Files.newOutputStream(p)) { copyN(in, o, size); }
                    if ((mode & 0111) != 0) p.toFile().setExecutable(true, false);
                    skipN(in, pad);
                    continue;
                }
                skipN(in, size + pad);
            }
        }
    }

    private static String cstr(byte[] b, int off, int len) {
        int e = off;
        while (e < off + len && b[e] != 0) e++;
        return new String(b, off, e - off, StandardCharsets.UTF_8);
    }

    private static long oct(byte[] b, int off, int len) {
        String s = cstr(b, off, len).trim();
        if (s.isEmpty()) return 0;
        try { return Long.parseLong(s, 8); } catch (NumberFormatException e) { return 0; }
    }

    private static boolean readBlock(InputStream in, byte[] buf) throws IOException {
        int n = 0;
        while (n < buf.length) {
            int r = in.read(buf, n, buf.length - n);
            if (r < 0) { if (n == 0) return false; throw new EOFException("tar truncado"); }
            n += r;
        }
        return true;
    }

    private static byte[] readN(InputStream in, long n) throws IOException {
        byte[] b = new byte[(int) n];
        int o = 0;
        while (o < b.length) { int r = in.read(b, o, b.length - o); if (r < 0) throw new EOFException(); o += r; }
        return b;
    }

    private static void skipN(InputStream in, long n) throws IOException {
        while (n > 0) {
            long s = in.skip(n);
            if (s <= 0) { if (in.read() < 0) throw new EOFException(); s = 1; }
            n -= s;
        }
    }

    private static void copyN(InputStream in, OutputStream out, long n) throws IOException {
        byte[] buf = new byte[65536];
        while (n > 0) {
            int r = in.read(buf, 0, (int) Math.min(buf.length, n));
            if (r < 0) throw new EOFException();
            out.write(buf, 0, r);
            n -= r;
        }
    }
}
