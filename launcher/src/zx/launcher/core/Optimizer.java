package zx.launcher.core;

import zx.launcher.util.Os;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Memoria recomendada, flags de JVM por perfil y lista de mods de rendimiento. */
public final class Optimizer {
    /** Slugs de Modrinth: Sodium, Lithium, FerriteCore, ModernFix, ImmediatelyFast, Entity Culling. */
    public static final List<String> PERF_MODS = Arrays.asList("sodium", "lithium", "ferrite-core", "modernfix", "immediatelyfast", "entityculling");

    private Optimizer() {}

    /** Mods de rendimiento según el cargador (en Forge se usa Embeddium; los que no existan para la versión se omiten). */
    public static List<String> perfMods(String loader) {
        if (Instance.FORGE.equals(loader)) return Arrays.asList("embeddium", "ferrite-core", "modernfix", "immediatelyfast", "entityculling");
        if (Instance.NEOFORGE.equals(loader)) return Arrays.asList("sodium", "ferrite-core", "modernfix", "immediatelyfast", "entityculling");
        return PERF_MODS;
    }

    public static long totalRamMb() {
        try {
            Object bean = ManagementFactory.getOperatingSystemMXBean();
            Method m = Class.forName("com.sun.management.OperatingSystemMXBean").getMethod("getTotalPhysicalMemorySize");
            return ((Number) m.invoke(bean)).longValue() / (1024 * 1024);
        } catch (Throwable t) {
            return 4096;
        }
    }

    public static int autoRamMb() {
        long t = totalRamMb();
        int r = t <= 3072 ? 1024 : t <= 4096 ? 1536 : t <= 6144 ? 2048 : t <= 8192 ? 3072 : t <= 16384 ? 4096 : 6144;
        return "x86".equals(Os.ARCH) ? Math.min(r, 1400) : r;
    }

    public static List<String> flags(String profile) {
        List<String> f = new ArrayList<String>();
        if (Instance.P_NONE.equals(profile)) return f;
        f.add("-XX:+IgnoreUnrecognizedVMOptions"); // si el Java elegido no conoce un flag, lo ignora en vez de fallar
        f.add("-XX:+UnlockExperimentalVMOptions");
        f.add("-XX:+UseG1GC");
        f.add("-XX:+DisableExplicitGC");
        f.add("-XX:+PerfDisableSharedMem");
        if (Instance.P_SAVER.equals(profile)) {
            // PCs lentas o con poca RAM: pausas cortas y pocos hilos de recolección
            f.add("-XX:MaxGCPauseMillis=150");
            f.add("-XX:ParallelGCThreads=2");
            f.add("-XX:ConcGCThreads=1");
            f.add("-XX:+UseStringDeduplication");
        } else {
            f.addAll(Arrays.asList("-XX:+ParallelRefProcEnabled", "-XX:MaxGCPauseMillis=200", "-XX:G1NewSizePercent=30",
                    "-XX:G1MaxNewSizePercent=40", "-XX:G1HeapRegionSize=8M", "-XX:G1ReservePercent=20",
                    "-XX:G1HeapWastePercent=5", "-XX:G1MixedGCCountTarget=4", "-XX:InitiatingHeapOccupancyPercent=15",
                    "-XX:G1MixedGCLiveThresholdPercent=90", "-XX:G1RSetUpdatingPauseTimePercent=5",
                    "-XX:SurvivorRatio=32", "-XX:MaxTenuringThreshold=1"));
        }
        return f;
    }
}
