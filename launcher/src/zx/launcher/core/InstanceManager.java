package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Crea, guarda y elimina instancias en la carpeta instances/. */
public final class InstanceManager {
    private final Path root = Os.base().resolve("instances");

    public synchronized List<Instance> list() {
        List<Instance> out = new ArrayList<Instance>();
        if (Files.isDirectory(root)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(root)) {
                for (Path d : ds) {
                    Path f = d.resolve("instance.json");
                    if (!Files.exists(f)) continue;
                    try {
                        Map<String, Object> m = Json.map(Json.parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)));
                        if (m != null) out.add(Instance.fromMap(d.getFileName().toString(), m));
                    } catch (Exception ignored) { }
                }
            } catch (IOException ignored) { }
        }
        Collections.sort(out, new Comparator<Instance>() {
            @Override public int compare(Instance a, Instance b) { return a.name.compareToIgnoreCase(b.name); }
        });
        return out;
    }

    public synchronized Instance create(String name) {
        Instance i = new Instance();
        i.name = name;
        String base = slug(name), id = base;
        for (int n = 2; Files.exists(root.resolve(id)); n++) id = base + "-" + n;
        i.id = id;
        save(i);
        return i;
    }

    /** Crea la instancia "Minecraft" (última versión) si todavía no hay ninguna. */
    public synchronized void ensureDefault() {
        if (list().isEmpty()) create("Minecraft");
    }

    public synchronized void save(Instance i) {
        try {
            Files.createDirectories(i.dir());
            Files.write(i.dir().resolve("instance.json"), Json.write(i.toMap()).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized void delete(Instance i) throws IOException {
        Path d = i.dir();
        if (!Files.exists(d)) return;
        Files.walkFileTree(d, new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes a) throws IOException { Files.delete(f); return FileVisitResult.CONTINUE; }
            @Override public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException { Files.delete(dir); return FileVisitResult.CONTINUE; }
        });
    }

    static String slug(String s) {
        String r = s.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return r.isEmpty() ? "instancia" : r;
    }
}
