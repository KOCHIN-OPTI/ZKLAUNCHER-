package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cara (8x8) de la skin del jugador, para usarla como foto de perfil.
 * Orden: skin de Ely.by (por apodo y por perfil), Mojang (solo cuentas offline) y, si no hay ninguna, una cara por defecto.
 */
public final class Skins {
    private static final Map<String, Long> MISSED = new ConcurrentHashMap<String, Long>();

    private Skins() {}

    /** Siempre devuelve una imagen: la skin real o la cara por defecto. Puede tardar (usa internet). */
    public static BufferedImage head(Account a) {
        BufferedImage h = real(a, true);
        return h != null ? h : defaultHead(a);
    }

    /** Lo que hay guardado, sin usar internet. */
    public static BufferedImage cached(Account a) {
        BufferedImage h = real(a, false);
        return h != null ? h : defaultHead(a);
    }

    private static BufferedImage real(Account a, boolean online) {
        String key = (a.isEly() ? "ely-" : "off-") + a.username.toLowerCase();
        try {
            Path f = Os.base().resolve("cache").resolve("skins").resolve(key + ".png");
            boolean have = Files.exists(f);
            boolean stale = !have || System.currentTimeMillis() - Files.getLastModifiedTime(f).toMillis() > 24L * 3600 * 1000;
            Long missed = MISSED.get(key);
            if (online && stale && (missed == null || System.currentTimeMillis() - missed > 10 * 60 * 1000)) {
                if (!fetch(a, f)) MISSED.put(key, System.currentTimeMillis());
                have = Files.exists(f);
            }
            if (!have) return null;
            BufferedImage skin = ImageIO.read(f.toFile());
            if (skin == null) { Files.deleteIfExists(f); return null; }
            return compose(skin);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean tryDownload(String url, Path dest) {
        try {
            Http.download(url, dest, null);
            if (ImageIO.read(dest.toFile()) != null) return true; // tiene que ser una imagen de verdad
            Files.deleteIfExists(dest);
        } catch (Exception ignored) { }
        return false;
    }

    private static boolean fetch(Account a, Path dest) {
        String n = a.username;
        if (tryDownload("https://skinsystem.ely.by/skins/" + n + ".png", dest)) return true;
        if (tryDownload("http://skinsystem.ely.by/skins/" + n + ".png", dest)) return true;
        try {
            if (a.isEly()) return fromProfile("https://authserver.ely.by/session/profile/" + a.uuid, dest);
            Object id = Json.map(Json.parse(Http.get("https://api.mojang.com/users/profiles/minecraft/" + n, null))).get("id");
            return fromProfile("https://sessionserver.mojang.com/session/minecraft/profile/" + id, dest);
        } catch (Exception e) {
            return false;
        }
    }

    /** Perfil estilo Yggdrasil: propiedades → «textures» (base64) → SKIN → url. */
    private static boolean fromProfile(String profileUrl, Path dest) throws Exception {
        Object props = Json.map(Json.parse(Http.get(profileUrl, null))).get("properties");
        for (Object o : Json.list(props)) {
            Map<String, Object> p = Json.map(o);
            if (!"textures".equals(Json.str(p, "name"))) continue;
            String json = new String(Base64.getDecoder().decode(Json.str(p, "value")), StandardCharsets.UTF_8);
            Map<String, Object> skin = Json.map(Json.map(Json.map(Json.parse(json)).get("textures")).get("SKIN"));
            String url = Json.str(skin, "url");
            return url != null && tryDownload(url, dest);
        }
        return false;
    }

    /** Cara + capa exterior (sombrero), compatible con skins de 64x32, 64x64 y HD. */
    private static BufferedImage compose(BufferedImage skin) {
        int f = Math.max(1, skin.getWidth() / 64), s = 8 * f;
        BufferedImage out = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(skin.getSubimage(8 * f, 8 * f, s, s), 0, 0, null);
        g.drawImage(skin.getSubimage(40 * f, 8 * f, s, s), 0, 0, null);
        g.dispose();
        return out;
    }

    // ------------------------------------------------------------------ cara por defecto
    private static volatile long lastExtract;

    /** Steve o Alex según el UUID, igual que el juego: UUID.hashCode() impar → Alex. */
    private static boolean isAlex(Account a) {
        try {
            long msb = Long.parseUnsignedLong(a.uuid.substring(0, 16), 16), lsb = Long.parseUnsignedLong(a.uuid.substring(16, 32), 16);
            long hilo = msb ^ lsb;
            int h = ((int) (hilo >> 32)) ^ (int) hilo; // = UUID.hashCode()
            return (h & 1) == 1;
        } catch (Exception e) {
            return (a.username.hashCode() & 1) == 1;
        }
    }

    /**
     * La cara por defecto sale de los archivos del propio juego: se extraen steve.png y alex.png del .jar de Minecraft
     * que el launcher ya descargó (no se incluyen imágenes de Mojang dentro del launcher). Si todavía no hay
     * ninguna versión descargada, se usa un dibujo propio.
     */
    static BufferedImage defaultHead(Account a) {
        boolean alex = isAlex(a);
        try {
            Path f = Os.base().resolve("cache").resolve("skins").resolve("default-" + (alex ? "alex" : "steve") + ".png");
            if (!Files.exists(f)) extractDefaults();
            if (Files.exists(f)) {
                BufferedImage skin = ImageIO.read(f.toFile());
                if (skin != null) return compose(skin);
            }
        } catch (Exception ignored) { }
        return drawnHead(alex);
    }

    private static synchronized void extractDefaults() {
        if (System.currentTimeMillis() - lastExtract < 30000) return;
        lastExtract = System.currentTimeMillis();
        Path vdir = Os.base().resolve("versions");
        if (!Files.isDirectory(vdir)) return;
        String[][] sets = {{"assets/minecraft/textures/entity/player/wide/steve.png", "assets/minecraft/textures/entity/steve.png"},
                           {"assets/minecraft/textures/entity/player/slim/alex.png", "assets/minecraft/textures/entity/alex.png"}};
        String[] names = {"steve", "alex"};
        try (java.nio.file.DirectoryStream<Path> ds = Files.newDirectoryStream(vdir)) {
            for (Path d : ds) {
                Path jar = d.resolve(d.getFileName() + ".jar");
                if (!Files.isRegularFile(jar)) continue;
                try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar.toFile())) {
                    for (int i = 0; i < 2; i++) {
                        Path out = Os.base().resolve("cache").resolve("skins").resolve("default-" + names[i] + ".png");
                        if (Files.exists(out)) continue;
                        for (String p : sets[i]) {
                            java.util.zip.ZipEntry e = z.getEntry(p);
                            if (e == null) continue;
                            Files.createDirectories(out.getParent());
                            try (java.io.InputStream in = z.getInputStream(e)) { Files.copy(in, out); }
                            break;
                        }
                    }
                } catch (Exception ignored) { }
                if (Files.exists(Os.base().resolve("cache").resolve("skins").resolve("default-steve.png"))
                        && Files.exists(Os.base().resolve("cache").resolve("skins").resolve("default-alex.png"))) return;
            }
        } catch (java.io.IOException ignored) { }
    }

    // Dibujo propio, solo si todavía no hay ningún Minecraft descargado.
    private static final String[] FACE_A = {
        "HHHHHHHH", "HHHHHHHH", "HSSSSSSH", "SWISSIWS", "SSSSSSSS", "SSSNNSSS", "SSMMMMSS", "SSSSSSSS"};
    private static final String[] FACE_B = {
        "HHHHHHHH", "HHHHHHHH", "HHSSSSHH", "HWISSIWH", "HSSSSSSH", "HSSNNSSH", "HSSMMSSH", "SSSSSSSS"};

    static BufferedImage drawnHead(boolean alex) {
        String[] face = alex ? FACE_B : FACE_A;
        int hair = alex ? 0xBE6E28 : 0x573C26, skin = alex ? 0xDEAA82 : 0xC68666, nose = alex ? 0xC48F6B : 0xA86F52;
        int mouth = alex ? 0xA0604A : 0x7A4632, iris = alex ? 0x3C823C : 0x3C3C96;
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                int c;
                switch (face[y].charAt(x)) {
                    case 'H': c = hair; break;
                    case 'W': c = 0xFFFFFF; break;
                    case 'I': c = iris; break;
                    case 'N': c = nose; break;
                    case 'M': c = mouth; break;
                    default: c = skin;
                }
                img.setRGB(x, y, 0xFF000000 | c);
            }
        return img;
    }
}
