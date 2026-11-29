package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Una instalación (instancia): su versión, cargador de mods, memoria, Java y carpeta propia. */
public final class Instance {
    public static final String VANILLA = "vanilla", FABRIC = "fabric", QUILT = "quilt", FORGE = "forge", NEOFORGE = "neoforge";
    public static final String P_BALANCED = "balanced", P_SAVER = "saver", P_NONE = "none";

    public String id;
    public String name = "Minecraft";
    /** "latest" = siempre la última versión estable. */
    public String mcVersion = "latest";
    public String loader = VANILLA;
    public String loaderVersion = "";
    public String loaderProfileId = "";
    public String loaderMc = "";
    /** 0 = automática según la RAM del equipo. */
    public int ramMb = 0;
    /** Vacío = Java óptimo automático. */
    public String java = "";
    public String jvmArgs = "";
    public String profile = P_BALANCED;
    public boolean optimizeMods = false;
    public boolean modsOptimized = false;

    public Path dir() { return Os.base().resolve("instances").resolve(id); }
    public Path modsDir() { return dir().resolve("mods"); }

    public String loaderLabel() {
        return FABRIC.equals(loader) ? "Fabric" : QUILT.equals(loader) ? "Quilt" : FORGE.equals(loader) ? "Forge" : NEOFORGE.equals(loader) ? "NeoForge" : "Vanilla";
    }
    public String versionLabel() {
        if ("latest".equals(mcVersion)) return "Última versión";
        int k = mcVersion.indexOf("-OptiFine");
        return k > 0 ? mcVersion.substring(0, k) + " + OptiFine" : mcVersion;
    }
    public String subtitle() { return versionLabel() + "  ·  " + loaderLabel(); }

    @Override public String toString() { return name; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        m.put("mcVersion", mcVersion);
        m.put("loader", loader);
        m.put("loaderVersion", loaderVersion);
        m.put("loaderProfileId", loaderProfileId);
        m.put("loaderMc", loaderMc);
        m.put("ramMb", ramMb);
        m.put("java", java);
        m.put("jvmArgs", jvmArgs);
        m.put("profile", profile);
        m.put("optimizeMods", optimizeMods);
        m.put("modsOptimized", modsOptimized);
        return m;
    }

    public static Instance fromMap(String id, Map<String, Object> m) {
        Instance i = new Instance();
        i.id = id;
        String v;
        if ((v = Json.str(m, "name")) != null) i.name = v;
        if ((v = Json.str(m, "mcVersion")) != null) i.mcVersion = v;
        if ((v = Json.str(m, "loader")) != null) i.loader = v;
        if ((v = Json.str(m, "loaderVersion")) != null) i.loaderVersion = v;
        if ((v = Json.str(m, "loaderProfileId")) != null) i.loaderProfileId = v;
        if ((v = Json.str(m, "loaderMc")) != null) i.loaderMc = v;
        i.ramMb = (int) Json.num(m, "ramMb", 0);
        if ((v = Json.str(m, "java")) != null) i.java = v;
        if ((v = Json.str(m, "jvmArgs")) != null) i.jvmArgs = v;
        if ((v = Json.str(m, "profile")) != null) i.profile = v;
        i.optimizeMods = Json.bool(m, "optimizeMods", false);
        i.modsOptimized = Json.bool(m, "modsOptimized", false);
        return i;
    }
}
