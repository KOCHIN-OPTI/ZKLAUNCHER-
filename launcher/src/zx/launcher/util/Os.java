package zx.launcher.util;

import java.nio.file.Path;
import java.nio.file.Paths;

/** Detección de sistema operativo, arquitectura y carpetas de datos. */
public final class Os {
    /** windows | linux | osx (mismos nombres que usa Mojang en sus reglas). */
    public static final String NAME;
    /** x86 (32 bits) | x86_64 | arm64 (mismos nombres que usa Mojang en sus reglas). */
    public static final String ARCH;

    static {
        String n = System.getProperty("os.name", "").toLowerCase();
        NAME = n.contains("win") ? "windows" : (n.contains("mac") || n.contains("darwin")) ? "osx" : "linux";
        String a = System.getProperty("os.arch", "").toLowerCase();
        ARCH = (a.equals("x86") || a.equals("i386") || a.equals("i686")) ? "x86"
                : (a.contains("aarch64") || a.contains("arm64")) ? "arm64" : "x86_64";
    }

    private Os() {}

    public static boolean isWindows() { return "windows".equals(NAME); }

    public static String version() { return System.getProperty("os.version", ""); }

    /** Windows 7, 8 y 8.1 reportan versión 6.x. */
    public static boolean isLegacyWindows() { return isWindows() && version().startsWith("6."); }

    /** Carpeta donde ZXLauncher guarda todo (versiones, librerías, assets, cuentas...). */
    public static Path base() {
        String home = System.getProperty("user.home");
        if (isWindows()) {
            String ad = System.getenv("APPDATA");
            return Paths.get(ad != null ? ad : home, ".zxlauncher");
        }
        if ("osx".equals(NAME)) return Paths.get(home, "Library", "Application Support", "zxlauncher");
        return Paths.get(home, ".zxlauncher");
    }

    /** Versión mayor de Java en la que corre el launcher (8, 11, 17, 21...). */
    public static int javaMajor() {
        String v = System.getProperty("java.specification.version", "8");
        if (v.startsWith("1.")) v = v.substring(2);
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return 8; }
    }
}
