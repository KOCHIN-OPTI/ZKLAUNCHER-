package zx.launcher.core;

import zx.launcher.util.Os;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Portadas por versión. No vienen dentro del launcher (son arte de Mojang): el usuario las importa desde su propia
 * carpeta o .zip, donde cada carpeta se llama como el rango de versiones (1.6-1.8, 1.12, 1.21.2-1.21.3, 26.1…).
 */
public final class Covers {
    private static final Pattern RANGE = Pattern.compile("\\d+(\\.\\d+)*(-\\d+(\\.\\d+)*)?");
    private static final Map<String, BufferedImage> MEM = new ConcurrentHashMap<String, BufferedImage>();

    private Covers() {}

    public static Path dir() { return Os.base().resolve("covers"); }

    private static boolean isImage(String n) {
        n = n.toLowerCase();
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
    }

    // ------------------------------------------------------------------ elegir carpeta según la versión
    /** "1.21.4-OptiFine_…" → [1,21,4]; null si no es una versión numérica (snapshots). */
    static int[] parse(String s) {
        if (s == null) return null;
        int cut = s.indexOf('-');
        if (cut >= 0) s = s.substring(0, cut);
        String[] p = s.trim().split("\\.");
        int[] v = new int[p.length];
        try {
            for (int i = 0; i < p.length; i++) v[i] = Integer.parseInt(p[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return v;
    }

    private static int cmp(int[] a, int[] b) {
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /** ¿La versión v entra en el rango «lo-hi»? hi cuenta con sus parches: 1.8 incluye 1.8.9. */
    static boolean inRange(int[] v, int[] lo, int[] hi) {
        if (cmp(v, lo) < 0) return false;
        int[] t = new int[hi.length];
        for (int i = 0; i < hi.length; i++) t[i] = i < v.length ? v[i] : 0;
        return cmp(t, hi) <= 0;
    }

    /** Elige la carpeta más específica que contiene la versión (1.21.4 gana sobre 1.21). */
    public static Path find(String mc) {
        int[] v = parse(mc);
        if (v == null || !Files.isDirectory(dir())) return null;
        Path best = null;
        int[] bestLo = null;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir())) {
            for (Path d : ds) {
                String n = d.getFileName().toString();
                if (!Files.isDirectory(d) || !RANGE.matcher(n).matches()) continue;
                String[] p = n.split("-");
                int[] lo = parse(p[0]), hi = parse(p.length > 1 ? p[1] : p[0]);
                if (lo == null || hi == null || !inRange(v, lo, hi)) continue;
                if (bestLo == null || cmp(lo, bestLo) > 0) { best = d; bestLo = lo; }
            }
        } catch (IOException ignored) { }
        return best;
    }

    // ------------------------------------------------------------------ imagen lista para mostrar
    /** Devuelve la portada (reducida a 1600 px de ancho como máximo) o null si no hay una para esa versión. Puede tardar. */
    public static BufferedImage image(String mc) {
        Path folder = find(mc);
        if (folder == null) return null;
        String key = folder.getFileName().toString();
        BufferedImage m = MEM.get(key);
        if (m != null) return m;
        try {
            Path src = null;
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(folder)) {
                for (Path f : ds) if (isImage(f.getFileName().toString())) { src = f; break; }
            }
            if (src == null) return null;
            Path cache = Os.base().resolve("cache").resolve("covers").resolve(key + ".jpg");
            BufferedImage img = null;
            if (Files.exists(cache) && Files.getLastModifiedTime(cache).toMillis() >= Files.getLastModifiedTime(src).toMillis()) img = ImageIO.read(cache.toFile());
            if (img == null) {
                BufferedImage big = ImageIO.read(src.toFile());
                if (big == null) return null;
                img = shrink(big, 1600);
                Files.createDirectories(cache.getParent());
                ImageIO.write(img, "jpg", cache.toFile());
            }
            if (MEM.size() > 5) MEM.clear();
            MEM.put(key, img);
            return img;
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    private static BufferedImage shrink(BufferedImage src, int maxW) {
        int w = Math.min(maxW, src.getWidth()), h = src.getHeight() * w / src.getWidth();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    // ------------------------------------------------------------------ importar desde .zip o carpeta
    /** Copia las imágenes de las carpetas con nombre de versión del .zip o carpeta elegidos. Devuelve cuántas importó. */
    public static int importFrom(Path src) throws IOException {
        int n = 0;
        if (Files.isDirectory(src)) {
            final int[] count = {0};
            final Path root = src;
            Files.walkFileTree(src, new SimpleFileVisitor<Path>() {
                @Override public FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes a) throws IOException {
                    String name = f.getFileName().toString();
                    if (!isImage(name)) return FileVisitResult.CONTINUE;
                    Path rel = root.getParent() == null ? root.relativize(f) : root.getParent().relativize(f);
                    String range = rangeIn(rel);
                    if (range != null) { copyOne(Files.newInputStream(f), range, name); count[0]++; }
                    return FileVisitResult.CONTINUE;
                }
            });
            n = count[0];
        } else {
            try (ZipInputStream z = new ZipInputStream(Files.newInputStream(src))) {
                ZipEntry e;
                while ((e = z.getNextEntry()) != null) {
                    if (e.isDirectory()) continue;
                    String[] parts = e.getName().replace('\\', '/').split("/");
                    String name = parts[parts.length - 1];
                    if (!isImage(name)) continue;
                    String range = null;
                    for (int i = parts.length - 2; i >= 0 && range == null; i--) if (RANGE.matcher(parts[i]).matches()) range = parts[i];
                    if (range != null) { copyOne(z, range, name); n++; }
                }
            }
        }
        MEM.clear();
        return n;
    }

    private static String rangeIn(Path rel) {
        for (int i = rel.getNameCount() - 2; i >= 0; i--) {
            String s = rel.getName(i).toString();
            if (RANGE.matcher(s).matches()) return s;
        }
        return null;
    }

    private static void copyOne(InputStream in, String range, String fileName) throws IOException {
        Path target = dir().resolve(range);
        Files.createDirectories(target);
        // una sola portada por carpeta: se reemplaza la anterior
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(target)) { for (Path old : ds) Files.deleteIfExists(old); }
        Path out = target.resolve(fileName.replaceAll("[\\\\/:*?\"<>|]", "_"));
        try { Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING); } finally { if (in != null && !(in instanceof ZipInputStream)) in.close(); }
    }
}
